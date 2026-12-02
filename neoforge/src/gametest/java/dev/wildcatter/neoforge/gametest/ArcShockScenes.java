package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.safety.Shock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Shocks as arcs (safety/Shock, 2026-12-01). Each zombie wears an iron helmet so daylight cannot set it alight (vanilla): any fire is
 * the arc's.
 * <ul>
 * <li>{@code arc_shock_high}: a 138 kV bare wire (a genset, a unit substation to 4.16 kV, the 10 MVA unit to 138 kV); a zombie two blocks
 * from it takes the shock: the arc flash's light appears beside it and is gone within a few ticks, and it burns about
 * ARC_IGNITE_SECONDS.</li>
 * <li>{@code arc_shock_wet}: the same wire, the zombie standing in water: double damage (it dies at once) and no fire.</li>
 * <li>{@code low_shock_no_arc}: a 480 V bare wire off the genset shocks a zombie against it, and a 120 V shock (Shock.zap at the low
 * tier) another: sparks only, no arc light, no fire.</li>
 * </ul>
 */
final class ArcShockScenes {
	private ArcShockScenes() {
	}

	private static final int U = 2;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("arc_shock_high", h -> highScene(h, false));
		scenes.put("arc_shock_wet", h -> highScene(h, true));
		scenes.put("low_shock_no_arc", ArcShockScenes::lowShockNoArc);
		return scenes;
	}

	private static Zombie zombie(GameTestHelper helper, int x, int y, int z) {
		Zombie zombie = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(x, y, z));
		zombie.setNoAi(true);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		return zombie;
	}

	/** An arc blast played within 3 blocks of {@code at} (Shock.BLASTS). */
	private static boolean blastNear(BlockPos at) {
		return Shock.BLASTS.stream().anyMatch(p -> p.distManhattan(at) <= 3);
	}

	/** Any light block within 2 of {@code at}. */
	private static boolean light(GameTestHelper helper, BlockPos at) {
		for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -2, -2), at.offset(2, 2, 2))) {
			if (helper.getLevel().getBlockState(p).is(Blocks.LIGHT)) {
				return true;
			}
		}
		return false;
	}

	/** The 138 kV supply as the overhead line's scene has it, and a bare phase A wire east along z 0 from x 17 to x 26. */
	private static void highWire(GameTestHelper helper) {
		genset(helper, 6, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 10, U, 0, Direction.SOUTH);   // 480 V to 4.16 kV, x 7-10, out at x 11
		put(helper, "cable_mv", 11, U, 0);
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 12, U, 0, Direction.EAST);   // 4.16 to 138 kV, its bushings' face at x 16
		for (int y = U + 1; y <= U + 4; y++) {
			put(helper, "cable_hv", 16, y, 0);
		}
		put(helper, "cable_hv", 16, U, 0);
		for (int x = 17; x <= 26; x++) {
			put(helper, "hv_wire_hot", x, U, 0);
		}
	}

	static void highScene(GameTestHelper helper, boolean wet) {
		String name = wet ? "arc_shock_wet" : "arc_shock_high";
		floor(helper, -2, -8, 30, 8);
		highWire(helper);
		start(helper, 6, U, 0, () -> helper.runAfterDelay(60, () -> {
			String wire = read(helper, 24, U, 0);
			log(name, "wire before | " + wire);
			check(helper, wire.matches(".*\\): 7\\d,?\\d\\d\\d V.*"), "the bare wire should be live at about 79.7 kV to neutral: " + wire);
			if (wet) {
				for (int x = 22; x <= 24; x++) {
					for (int z = 2; z <= 4; z++) {
						helper.getLevel().setBlock(abs(helper, x, U - 1, z), Blocks.WATER.defaultBlockState(), 3);
						helper.getLevel().setBlock(abs(helper, x, 0, z), Blocks.STONE.defaultBlockState(), 3);
					}
				}
			}
			Zombie zombie = zombie(helper, 23, wet ? U - 1 : U, 3);   // two to three blocks from the wire, inside its 4-block reach
			watch(helper, name, wet, zombie, 0, new int[] {-1, -1}, new float[] {zombie.getHealth(), 0, 0});
		}));
	}

	/** Each tick for 4 s: the hit (health drop), the light's tick and its end, and the zombie's fire. */
	private static void watch(GameTestHelper helper, String name, boolean wet, Zombie zombie, int t, int[] seen, float[] hp) {
		BlockPos at = zombie.blockPosition();
		boolean lit = light(helper, at) || light(helper, at.above());
		if (seen[0] < 0 && zombie.getHealth() < hp[0]) {
			seen[0] = t;
			hp[1] = hp[0] - zombie.getHealth();
			hp[2] = zombie.getRemainingFireTicks();
			log(name, "hit at tick " + t + ": " + hp[1] + " damage, health " + zombie.getHealth() + ", fire ticks " + zombie.getRemainingFireTicks()
					+ ", wet " + zombie.isInWaterOrRain() + ", light " + lit);
		}
		if (seen[0] >= 0 && lit && seen[1] < 0) {
			seen[1] = t;   // the light's first tick
		}
		if (seen[0] >= 0 && t > seen[0] + 8 || t > 200) {
			boolean stillLit = light(helper, at) || light(helper, at.above());
			log(name, "after | hit " + seen[0] + ", light first " + seen[1] + ", light now " + stillLit + ", fire ticks at the hit " + hp[2]
					+ ", damage " + hp[1] + ", alive " + zombie.isAlive());
			check(helper, seen[0] >= 0, "the zombie near the live 138 kV wire should be shocked");
			check(helper, seen[1] >= 0 && seen[1] <= seen[0] + 1, "the arc flash's light should appear beside the zombie at the shock");
			check(helper, !stillLit, "the arc's light should be gone within a few ticks");
			check(helper, blastNear(zombie.blockPosition()), "the 138 kV arc should play its arc blast (crack and boom) at the zombie");
			if (wet) {
				check(helper, hp[1] >= Tuning.SHOCK_DAMAGE_HIGH * 0.9, "wet, the shock's damage should double (the zombie dies at once): " + hp[1]);
				check(helper, hp[2] <= 0, "wet, the arc should not set the zombie alight: " + hp[2]);
			} else {
				check(helper, hp[1] < Tuning.SHOCK_DAMAGE_HIGH && hp[1] > Tuning.SHOCK_DAMAGE_HIGH * 0.9, "dry, about the full 138 kV shock (less its armour): " + hp[1]);
				check(helper, Math.abs(hp[2] - Tuning.ARC_IGNITE_SECONDS * 20) <= 2, "the arc should set the zombie alight for about " + Tuning.ARC_IGNITE_SECONDS + " s: " + hp[2]);
			}
			helper.succeed();
			return;
		}
		helper.runAfterDelay(1, () -> watch(helper, name, wet, zombie, t + 1, seen, hp));
	}

	/** Each tick for 2 s: any arc light near either zombie; then the verdict. */
	private static void lowWatch(GameTestHelper helper, Zombie a, Zombie b, int t, float startA, boolean[] lit) {
		lit[0] |= light(helper, a.blockPosition()) || light(helper, b.blockPosition());
		if (t < 40) {
			helper.runAfterDelay(1, () -> lowWatch(helper, a, b, t + 1, startA, lit));
			return;
		}
		log("low_shock_no_arc", "480 V zombie health " + a.getHealth() + " (fire " + a.getRemainingFireTicks() + "), 120 V zombie health "
				+ b.getHealth() + " (fire " + b.getRemainingFireTicks() + "), any arc light " + lit[0]);
		check(helper, a.getHealth() < startA && b.getHealth() < b.getMaxHealth(), "both zombies should be shocked");
		check(helper, !lit[0], "a 480 V or 120 V shock should draw no arc (no arc light)");
		check(helper, !blastNear(a.blockPosition()) && !blastNear(b.blockPosition()), "a 480 V or 120 V shock should make no arc blast");
		check(helper, a.getRemainingFireTicks() <= 0 && b.getRemainingFireTicks() <= 0, "a 480 V or 120 V shock should set nothing alight");
		helper.succeed();
	}

	static void lowShockNoArc(GameTestHelper helper) {
		floor(helper, -2, -8, 20, 8);
		genset(helper, 10, U, 0);
		for (int x = 11; x <= 15; x++) {
			put(helper, "industrial_wire_hot", x, U, 0);   // bare 480 V off the set's terminal
		}
		start(helper, 10, U, 0, () -> helper.runAfterDelay(40, () -> {
			String wire = read(helper, 14, U, 0);
			log("low_shock_no_arc", "480 V wire | " + wire);
			Zombie a = zombie(helper, 14, U, 1);
			BlockPos ap = abs(helper, 14, U, 1);
			a.setPos(ap.getX() + 0.5, ap.getY(), ap.getZ() + 0.05);   // against the 480 V wire: within its 0.5-block reach
			Zombie b = zombie(helper, 4, U, 6);
			Shock.zap(helper.getLevel(), b, Voltage.LOW, abs(helper, 4, U, 5));   // a 120 V shock, as a bare 120 V wire gives
			lowWatch(helper, a, b, 0, a.getHealth(), new boolean[] {false});
		}));
	}
}
