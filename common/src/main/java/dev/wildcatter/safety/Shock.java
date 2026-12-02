package dev.wildcatter.safety;

import dev.wildcatter.WildcatterParticles;
import dev.wildcatter.WildcatterSounds;
import dev.wildcatter.Tuning;
import dev.wildcatter.energy.Voltage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Electric shocks: how hard, and what it looks and sounds like. */
public final class Shock {
	private Shock() {
	}

	public static float damage(Voltage voltage) {
		return switch (voltage) {
			case LOW -> Tuning.SHOCK_DAMAGE_LOW;
			case MEDIUM -> Tuning.SHOCK_DAMAGE_MEDIUM;
			case DISTRIBUTION -> Tuning.SHOCK_DAMAGE_DISTRIBUTION;
			case INDUSTRIAL -> Tuning.SHOCK_DAMAGE_INDUSTRIAL;
			case HIGH -> Tuning.SHOCK_DAMAGE_HIGH;
			case GENERATOR -> Tuning.SHOCK_DAMAGE_DISTRIBUTION;
		};
	}

	/** How far a bare live wire at this voltage reaches. */
	public static double reach(Voltage voltage) {
		return switch (voltage) {
			case LOW -> Tuning.BARE_REACH_LOW;
			case MEDIUM -> Tuning.BARE_REACH_MEDIUM;
			case DISTRIBUTION -> Tuning.BARE_REACH_DISTRIBUTION;
			case INDUSTRIAL -> Tuning.BARE_REACH_INDUSTRIAL;
			case HIGH -> Tuning.BARE_REACH_HIGH;
			case GENERATOR -> Tuning.BARE_REACH_DISTRIBUTION;
		};
	}

	public static double touchChance(Voltage voltage) {
		return switch (voltage) {
			case LOW -> Tuning.TOUCH_SHOCK_CHANCE_LOW;
			case MEDIUM -> Tuning.TOUCH_SHOCK_CHANCE_MEDIUM;
			case DISTRIBUTION -> Tuning.TOUCH_SHOCK_CHANCE_DISTRIBUTION;
			case INDUSTRIAL -> Tuning.TOUCH_SHOCK_CHANCE_INDUSTRIAL;
			case HIGH -> Tuning.TOUCH_SHOCK_CHANCE_HIGH;
			case GENERATOR -> Tuning.TOUCH_SHOCK_CHANCE_DISTRIBUTION;
		};
	}

	/** Shocks with whatever fraction of the full voltage is actually present. */
	public static void zap(ServerLevel level, LivingEntity victim, Voltage voltage, BlockPos source, double volts) {
		zap(level, victim, voltage, source, volts, null);
	}

	/**
	 * As {@link #zap(ServerLevel, LivingEntity, Voltage, BlockPos, double)}, with the point of the conductor nearest the victim (where an
	 * arc leaves the metal: on a bare wire's own shape, or along a span); null takes the point of {@code source}'s cell nearest the body.
	 */
	public static void zap(ServerLevel level, LivingEntity victim, Voltage voltage, BlockPos source, double volts, @Nullable Vec3 conductor) {
		zapScaled(level, victim, voltage, source, (float) Math.min(1.0, Math.abs(volts) / voltage.nominal()), conductor, true);
	}

	/**
	 * A DC shock (docs/multiblocks/dc-bus.md): nothing below 120 V, the ripple-free DC extra-low-voltage limit; above it the 480 V
	 * tier's shock at {@code volts} / 600 V, halved, as DC is a few times less dangerous than AC at the same current.
	 */
	public static void zapDc(ServerLevel level, LivingEntity victim, BlockPos source, double volts) {
		if (Math.abs(volts) < Tuning.DC_SHOCK_MIN_VOLTS) {
			return;
		}
		zapScaled(level, victim, Voltage.INDUSTRIAL, source, (float) (Math.min(1.0, Math.abs(volts) / Tuning.DC_SHOCK_FULL_VOLTS) * Tuning.DC_SHOCK_FACTOR), null, false);
	}

	/** Shocks {@code victim} at full strength. */
	public static void zap(ServerLevel level, LivingEntity victim, Voltage voltage, BlockPos source) {
		zapScaled(level, victim, voltage, source, 1.0F, null, true);
	}

	/**
	 * Shocks {@code victim}: damage (doubled when wet). Below 4.16 kV (and on DC) a crack of sparks and a sting of sound. From the medium
	 * tier up, a shock that lands is an arc across the air gap ({@link #arcs}): a jagged channel of light from the conductor to the body, and
	 * at the body the arc flash's bang, glare and light ({@link ArcFlash#at}, smaller at the lower tiers) and the arc blast's boom
	 * ({@link #arcBlast}); from the distribution tier up it
	 * sets the victim alight ({@link #ignites}), unless they are wet. Creative players are skipped.
	 */
	private static void zapScaled(ServerLevel level, LivingEntity victim, Voltage voltage, BlockPos source, float fraction, @Nullable Vec3 conductor,
			boolean ac) {
		if (victim instanceof Player player && (player.isCreative() || player.isSpectator())) {
			return;
		}
		BodyContact.touched(level, source);   // the body is a path to earth: a GFCI upstream sees it
		boolean wet = victim.isInWaterOrRain();
		float amount = damage(voltage) * fraction * (wet ? Tuning.WET_SHOCK_MULTIPLIER : 1.0F);
		boolean landed = victim.hurtServer(level, level.damageSources().lightningBolt(), amount);
		if (ac && landed && arcs(voltage)) {
			Vec3 chest = new Vec3(victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ());
			Vec3 from = conductor != null ? conductor : nearest(new AABB(source), chest);
			arcChannel(level, from, chest);
			ArcFlash.at(level, BlockPos.containing(chest), arcScale(voltage));
			arcBlast(level, BlockPos.containing(chest), voltage);
			if (ignites(voltage) && !wet) {
				victim.igniteForSeconds(Tuning.ARC_IGNITE_SECONDS);
			}
			return;
		}
		Vec3 at = Vec3.atCenterOf(source);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 12, 0.3, 0.3, 0.3, 0.2);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + 1.0, victim.getZ(), 8, 0.3, 0.5, 0.3, 0.2);
		level.playSound(null, source, WildcatterSounds.ZAP, SoundSource.BLOCKS, 0.9F, 1.0F);
	}

	/** From 4.16 kV up a shock is an arc across the gap; below it (110 V, 480 V) the current only flows by contact. By tier, not by volts. */
	public static boolean arcs(Voltage voltage) {
		return switch (voltage) {
			case MEDIUM, DISTRIBUTION, HIGH, GENERATOR -> true;
			case LOW, INDUSTRIAL -> false;
		};
	}

	/** From the distribution tier up the arc's heat sets clothing alight (NFPA 70E: arc flash ignites clothing). */
	public static boolean ignites(Voltage voltage) {
		return switch (voltage) {
			case DISTRIBUTION, HIGH, GENERATOR -> true;
			case LOW, INDUSTRIAL, MEDIUM -> false;
		};
	}

	/** How big the arc's flash and bang are, 0 to 1, by tier. */
	static float arcScale(Voltage voltage) {
		return switch (voltage) {
			case MEDIUM -> Tuning.ARC_SCALE_MEDIUM;
			case DISTRIBUTION, GENERATOR -> Tuning.ARC_SCALE_DISTRIBUTION;
			case HIGH -> 1.0F;
			case LOW, INDUSTRIAL -> 0.0F;
		};
	}

	/** Where the last arc blasts played, newest last (test hook: the scenes check a 138 kV shock booms and a 480 V one does not). */
	public static final java.util.Deque<BlockPos> BLASTS = new java.util.concurrent.ConcurrentLinkedDeque<>();

	/**
	 * The arc blast (IEEE 1584, NFPA 70E: an arc's pressure wave, a bang far over 140 dB up close): from the distribution tier up, a
	 * sharp crack (the vanilla lightning impact) and a thunder-like boom under the arc flash's own crack; at 4.16 kV a single short bang.
	 * Louder (heard further) the higher the tier.
	 */
	private static void arcBlast(ServerLevel level, BlockPos at, Voltage voltage) {
		float scale = arcScale(voltage);
		BLASTS.addLast(at.immutable());
		while (BLASTS.size() > 64) {
			BLASTS.pollFirst();
		}
		if (ignites(voltage)) {
			level.playSound(null, at, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, Tuning.ARC_BLAST_CRACK_VOLUME * scale, Tuning.ARC_BLAST_CRACK_PITCH);
			level.playSound(null, at, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, Tuning.ARC_BLAST_BOOM_VOLUME * scale, Tuning.ARC_BLAST_BOOM_PITCH);
		} else {
			level.playSound(null, at, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, Tuning.ARC_BLAST_BANG_VOLUME_MEDIUM, Tuning.ARC_BLAST_BANG_PITCH_MEDIUM);
		}
	}

	/** The arc's channel: a jagged line of light, {@link Tuning#ARC_CHANNEL_POINTS_PER_BLOCK} points a block, each pushed a little aside. */
	private static void arcChannel(ServerLevel level, Vec3 from, Vec3 to) {
		double length = from.distanceTo(to);
		int points = Math.max(2, (int) Math.ceil(length * Tuning.ARC_CHANNEL_POINTS_PER_BLOCK));
		var random = level.getRandom();
		for (int i = 0; i <= points; i++) {
			Vec3 p = from.lerp(to, i / (double) points);
			double j = i == 0 || i == points ? 0 : Tuning.ARC_JITTER;
			level.sendParticles(WildcatterParticles.ARC_CHANNEL, true, true, p.x + (random.nextDouble() - 0.5) * 2 * j, p.y + (random.nextDouble() - 0.5) * 2 * j,
					p.z + (random.nextDouble() - 0.5) * 2 * j, 1, 0, 0, 0, 0);
		}
	}

	/** The point of {@code box} nearest {@code to}. */
	public static Vec3 nearest(AABB box, Vec3 to) {
		return new Vec3(Math.clamp(to.x, box.minX, box.maxX), Math.clamp(to.y, box.minY, box.maxY), Math.clamp(to.z, box.minZ, box.maxZ));
	}

	/**
	 * A player touches a machine. If it is live and has no ground connection, it may bite.
	 * Returns true if it did.
	 */
	public static boolean touch(ServerLevel level, BlockPos machine, Player player, Voltage voltage, boolean live) {
		if (!live || Grounding.isGrounded(level, machine)) {
			return false;
		}
		if (level.getRandom().nextDouble() >= touchChance(voltage)) {
			return false;
		}
		zap(level, player, voltage, machine);
		return true;
	}
}
