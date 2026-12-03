package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterSounds;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.safety.Bondable;
import dev.wildcatter.safety.Grounding;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The small 120 V turbine-generator of the starter plant (a campfire boiler and this): its output sags as the current rises (it
 * has some resistance of its own), and it only draws as much steam from the boiler as the circuit is actually using. If the boiler
 * cannot keep up, the voltage falls: a brownout, not a blackout. Big power comes from the 1 MW steam plant (TurbineGeneratorBlockEntity).
 */
public class SteamTurbineBlockEntity extends BlockEntity implements CircuitPart, dev.wildcatter.circuit.Generator, Inspectable, Bondable, dev.wildcatter.kinetic.Sounding, dev.wildcatter.kinetic.Kinetic {
	/** A two-pole generator on the turbine's shaft: 120 f / 2 rpm (3,600 at 60 Hz). */
	private static final int POLES = 2;
	private final dev.wildcatter.kinetic.Spin spin = new dev.wildcatter.kinetic.Spin();
	private final dev.wildcatter.circuit.ThreePhaseSource phases = new dev.wildcatter.circuit.ThreePhaseSource();
	private double volts;
	private double amps;
	private double outWatts;
	/** What share of the demanded steam the boiler is managing to supply (1 = all of it). */
	private double satisfaction = 1.0;
	/** Ticks since it last had a load; the rotor keeps spinning for a second so the block doesn't flicker. */
	private int idleTicks = 100;
	/** Water condensed from the steam used, waiting to go out through the drain. */
	private double drainWater;
	private boolean drained;
	/** Frequency protection shut this generator down. */
	private boolean tripped;
	private double tripHertz;
	/** The frequency of its island, as of the last solve. */
	private double hertz = dev.wildcatter.energy.ElectricalStandard.active().hertz();
	/** A cooling tower on the drain's pipes is running. Without one the turbine needs more steam per joule. */
	private boolean cooled;
	/** Its load, output over rating, as the client last heard it (sent when it moves by more than 5 points): drives the exhaust plume. */
	private float shownLoad;

	public SteamTurbineBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.STEAM_TURBINE_ENTITY, pos, state);
	}

	public double watts() {
		return Math.max(0, outWatts);
	}

	/** True if there is voltage on its terminals to bite with. */
	public boolean isLive() {
		return volts > Tuning.SHOCK_MIN_VOLTS;
	}

	public Voltage voltage() {
		return Voltage.LOW;
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return face == boxFace() && voltage == voltage();
	}

	/** The generator's terminal box face: real ports only (docs/ports.md). */
	private Direction boxFace() {
		return ((SteamTurbineBlock) getBlockState().getBlock()).terminalFace(getBlockState());
	}

	@Override
	public void build(Circuit circuit) {
		// three phases, each able to carry the full rating on its own (a small single-phase set); the governor and frequency limit the total
		// the same per-unit impedance at any rating: a 90 kW fired set sags no more at full load than the 2 kW campfire set
		phases.build(circuit, List.of(worldPosition), List.of(boxFace()), voltage(), tripped ? 0 : voltage().nominal() * satisfaction,
				Tuning.TURBINE_INTERNAL_OHMS * campfireWatts() / ratedWatts());
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		volts = phases.volts(circuit);
		amps = phases.amps(circuit);
		outWatts = phases.watts(circuit);
		hertz = circuit.hertz();
	}

	/** Every tick: take the steam the circuit is using this tick from the boilers touching it. */
	public static void tick(Level level, BlockPos pos, BlockState state, SteamTurbineBlockEntity turbine) {
		long phase = level.getGameTime() + pos.hashCode();

		// below a watt is the solver's leak to earth on an open circuit (a hot wire with no way back), not a load: the set idles, draws
		// no steam and does not count as generating (Built From Scratch ep 2)
		double watts = turbine.watts() < Tuning.TURBINE_NO_LOAD_WATTS ? 0 : turbine.watts();
		double joules = watts / 20.0;
		double perSteam = Tuning.JOULES_PER_STEAM * (turbine.cooled ? 1.0 : Tuning.UNCOOLED_EFFICIENCY);
		int wanted = (int) Math.ceil(joules / perSteam);
		double share = 1.0;
		if (wanted > 0) {
			int got = turbine.draw(level, wanted);
			turbine.drainWater = Math.min(Tuning.DRAIN_TANK, turbine.drainWater + got * Tuning.CONDENSATE_RETURN / Tuning.STEAM_PER_WATER);
			share = Math.min(1.0, got / (joules / perSteam));
			turbine.idleTicks = 0;
		} else {
			turbine.idleTicks = Math.min(turbine.idleTicks + 1, 100);
		}
		turbine.satisfaction += (share - turbine.satisfaction) * Tuning.TURBINE_STEAM_SMOOTHING;

		if (phase % Tuning.PLUMBING_INTERVAL == 0) {
			turbine.drain(level);
		}
		if (phase % 20 == 0 || !turbine.firedChecked) {
			turbine.firedChecked = true;
			boolean fired = turbine.findFired(level);
			if (fired != turbine.fired) {
				turbine.fired = fired;   // its rating and impedance change: solve again
				CircuitManager.markDirty(level);
			}
		}

		boolean running = turbine.idleTicks < 20;
		if (running && !turbine.tripped && watts > 0) {
			dev.wildcatter.quest.QuestEvents.milestone(level, pos, dev.wildcatter.quest.Milestones.STEAM_TURBINE_GENERATING);   // Phase 21: the quest book
		}
		if (state.getValue(SteamTurbineBlock.RUNNING) != running) {
			level.setBlock(pos, state.setValue(SteamTurbineBlock.RUNNING, running), 3);
		}
		// the shaft runs at the island's frequency while it makes power, and coasts down when it stops
		float target = running && !turbine.tripped ? (float) (120 * turbine.hertz / POLES) : 0;
		float rpm = turbine.spin.rpm() + (target - turbine.spin.rpm()) * 0.05F;
		turbine.spin.setRpm(Math.abs(rpm - target) < 5 ? target : rpm);
		float load = running && !turbine.tripped ? (float) Math.min(1.0, watts / turbine.ratedWatts()) : 0F;
		boolean loadMoved = Math.abs(load - turbine.shownLoad) > 0.05F || (load == 0F) != (turbine.shownLoad == 0F);
		if (loadMoved) {
			turbine.shownLoad = load;
		}
		if (turbine.spin.needsSync() || loadMoved) {
			turbine.spin.markSynced();
			level.sendBlockUpdated(pos, state, state, 3);
		}
	}

	/**
	 * Client side (docs/kinetics-and-sound.md): the running sound, and while it makes power the spent steam blowing out of the open
	 * end of its exhaust nozzle (on its left side, the face's centre: tools/models/starter_plant.py; docs/ports.md): as much as its load passes, times its
	 * shaft speed (so it builds as the set spins up).
	 */
	public static void clientTick(Level level, BlockPos pos, BlockState state, SteamTurbineBlockEntity turbine) {
		dev.wildcatter.kinetic.RunningSound.clientTick(turbine);
		if (!state.getValue(SteamTurbineBlock.RUNNING) || turbine.tripped) {
			return;
		}
		float speed = Math.min(1F, turbine.spin.rpm() / (float) (120 * dev.wildcatter.energy.ElectricalStandard.active().hertz() / POLES));
		net.minecraft.util.RandomSource random = level.getRandom();
		float flow = speed * (0.15F + 0.85F * turbine.shownLoad);   // a little steam idling, the rest with load
		if (speed <= 0.05F || random.nextFloat() > 0.1F + 0.8F * flow) {
			return;
		}
		Direction facing = turbine.facing();
		double[] at = GensetPartBlockEntity.turned(-0.03, 0.5, facing), out = GensetPartBlockEntity.turned(-0.5, 0.5, facing);
		double dx = out[0] - 0.5, dz = out[1] - 0.5, push = 0.06 + 0.14 * flow;   // it blows out and, hot and light, billows up
		double x = pos.getX() + at[0], y = pos.getY() + 0.5, z = pos.getZ() + at[1];
		level.addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD, x, y, z,
				dx * push + (random.nextDouble() - 0.5) * 0.02, 0.06 + random.nextDouble() * 0.05, dz * push + (random.nextDouble() - 0.5) * 0.02);
		if (random.nextFloat() < 0.6F * flow) {
			level.addParticle(net.minecraft.core.particles.ParticleTypes.WHITE_SMOKE, x + dx * 0.5, y + 0.3, z + dz * 0.5, dx * 0.02, 0.08, dz * 0.02);
		}
	}

	// ---- moving parts: the coupling between turbine and generator, and the flyball governor geared 10 to 1 off the shaft -------
	@Override
	public java.util.List<Rotor> rotors() {
		dev.wildcatter.kinetic.RotorBlock rotor = (dev.wildcatter.kinetic.RotorBlock) WildcatterBlocks.ROTOR;
		return java.util.List.of(
				new Rotor(rotor.part(dev.wildcatter.kinetic.RotorBlock.Part.STARTER_COUPLING), new org.joml.Vector3f(0.5F, 0.25F, 0.5F), Direction.Axis.Z, 1.0F),
				new Rotor(rotor.part(dev.wildcatter.kinetic.RotorBlock.Part.FLYBALL_GOVERNOR), new org.joml.Vector3f(0.5F, 0.42F, 0.91F), Direction.Axis.Y, 0.1F));
	}

	/** Its load as the client last heard it, 0 to 1. */
	public float shownLoad() {
		return shownLoad;
	}

	@Override
	public Direction facing() {
		return getBlockState().getValue(SteamTurbineBlock.FACING);
	}

	@Override
	public dev.wildcatter.kinetic.Spin spin() {
		return spin;
	}

	@Override
	public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
		return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putFloat("rpm", spin.rpm());
		tag.putFloat("load", shownLoad);
		return tag;
	}

	/**
	 * The drain: a pipe touching the turbine carries the condensed steam back
	 * to the boilers on the same run of pipe. With no pipe the water just spills away, so the boiler slowly dries out.
	 */
	private void drain(Level level) {
		List<BlockPos> cells = List.of(worldPosition);
		Set<BlockPos> pipes = Plumbing.network(level, cells);
		drained = !pipes.isEmpty();
		cooled = false;
		for (TowerBasinBlockEntity basin : Plumbing.machines(level, cells, pipes, false, TowerBasinBlockEntity.class)) {
			cooled |= basin.cooling();
		}
		if (drainWater >= 1) {
			if (drained) {
				drainWater -= Plumbing.deliver(Plumbing.boilers(level, cells, pipes, false), (int) drainWater);
			} else {
				drainWater = 0;   // it just spills
			}
		}
	}

	/** Takes steam from every boiler touching this turbine. */
	private int draw(Level level, int wanted) {
		int got = 0;
		for (Direction side : Direction.values()) {
			if (got < wanted && dev.wildcatter.multiblock.BigParts.entity(level, worldPosition.relative(side)) instanceof BoilerBlockEntity boiler) {
				got += boiler.takeSteam(wanted - got);
			}
		}
		return got;
	}

	@Override
	public Component inspect() {
		return Component.literal(inspectText().getString() + frequencyText() + "; exhaust: " + PipeBlock.faceName(SteamTurbineBlock.exhaustFace(getBlockState()))
				+ ", terminal box: " + PipeBlock.faceName(boxFace()));
	}


	// ---- Generator: the island's frequency, and frequency protection ----------------------------------------------------
	@Override
	public double ratedWatts() {
		return fired ? Tuning.FIREBOX_TURBINE_WATTS : campfireWatts();
	}

	/** A turbine on a campfire boiler: one campfire's steam, 2 kW. */
	private static double campfireWatts() {
		return Tuning.BOILER_STEAM_PER_TICK * Tuning.JOULES_PER_STEAM * 20.0;
	}

	/** True if a boiler it touches stands on a firebox: it is rated by that fire (Tim, 2026-11-14; docs/dry-type-transformer.md). */
	private boolean fired;
	private boolean firedChecked;

	private boolean findFired(Level level) {
		for (Direction side : Direction.values()) {
			BlockPos at = worldPosition.relative(side);
			if (dev.wildcatter.multiblock.BigParts.entity(level, at) instanceof BoilerBlockEntity boiler
					&& BoilerBlockEntity.fireboxFired(level, boiler.getBlockPos())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public double inertiaSeconds() {
		return Tuning.INERTIA_STEAM;
	}

	@Override
	public double deliveredWatts() {
		return outWatts;   // signed: a machine being driven by the others counts against them
	}

	@Override
	public boolean online() {
		return !tripped;
	}

	@Override
	public void tripOnFrequency(double frequency) {
		tripped = true;
		tripHertz = frequency;
		setChanged();
	}

	public boolean isTripped() {
		return tripped;
	}

	/** Right-click after a trip: it starts up again. */
	public void resetTrip() {
		tripped = false;
		setChanged();
		CircuitManager.markDirty(level);
	}

	private String frequencyText() {
		return tripped ? String.format(", TRIPPED on frequency (%.1f Hz): fix the overload, then right-click to restart", tripHertz) : String.format(", %.1f Hz", hertz);
	}

	private Component inspectText() {
		String earth = level != null && Grounding.isGrounded(level, worldPosition) ? "grounded" : "UNGROUNDED, touching it can shock you";
		String drain = (drained ? ", drain connected" : ", no drain pipe (condensate is lost)")
				+ (cooled ? ", condensate cooled" : ", NO COOLING TOWER (needs " + Math.round(100 / Tuning.UNCOOLED_EFFICIENCY - 100) + "% more steam)");
		String starved = satisfaction < 0.98 ? ", STARVED of steam (" + Math.round(satisfaction * 100) + "%)" : "";
		return Component.literal("Steam turbine (" + Voltage.LOW.label() + ", " + Math.round(ratedWatts() / 1000) + " kW" + (fired ? " on a firebox" : "") + "): "
				+ String.format("%.0f V, %.1f A, %.0f W", volts, amps, watts()) + starved + drain + "; " + earth);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putDouble("satisfaction", satisfaction);
		output.putBoolean("tripped", tripped);
		output.putFloat("rpm", spin.rpm());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		satisfaction = input.getDoubleOr("satisfaction", 1.0);
		tripped = input.getBooleanOr("tripped", false);
		spin.setRpm(input.getFloatOr("rpm", 0));
		shownLoad = input.getFloatOr("load", 0);
	}

	@Override
	public net.minecraft.sounds.SoundEvent loop() {
		return getBlockState().getValue(SteamTurbineBlock.RUNNING) ? WildcatterSounds.TURBINE_WHINE : null;
	}

	@Override
	public float soundPitch() {
		return 1.4F;   // a small machine sings higher
	}

	@Override
	public float soundVolume() {
		return 0.35F;
	}
}
