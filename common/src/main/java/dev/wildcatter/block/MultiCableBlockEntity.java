package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterComponents;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * One block of three-phase cable: five conductors (A, B, C, N, G), each a node with the tier's wire resistance. The ground
 * conductor is tied to earth at every piece, as a wire's G is. Each conductor heats on its own current; the hottest one decides
 * when the cable burns. A grounding clamp set (docs/multiblocks/gen-bus-protection.md) puts A, B and C to that ground here: on a
 * dead cable it keeps it at earth, on a live one it is a bolted fault.
 */
public class MultiCableBlockEntity extends BlockEntity implements CircuitPart, Inspectable, dev.wildcatter.control.Measurable, dev.wildcatter.safety.Groundable, Leads {
	/** A current transformer's reading: the largest phase. */
	@Override
	public double measure(Quantity quantity) {
		return quantity == Quantity.AMPS ? Math.max(amps(Conductor.A), Math.max(amps(Conductor.B), amps(Conductor.C))) : Double.NaN;
	}

	private static final Conductor[] CONDUCTORS = Conductor.values();
	private final int[] node = new int[CONDUCTORS.length];
	private final double[] volts = new double[CONDUCTORS.length];
	private final double[] amps = new double[CONDUCTORS.length];
	/** A fault's I²t against the conductor's short-circuit withstand (energy/FaultHeat). */
	private final dev.wildcatter.energy.FaultHeat faultHeat = new dev.wildcatter.energy.FaultHeat();
	/** 0 to 1: how close the hottest conductor is to burning out. */
	private double heat;
	private double lineVolts;
	private double hertz = dev.wildcatter.energy.ElectricalStandard.active().hertz();
	/** Null for a cable placed before sizes: it takes its tier's standard size. */
	private ConductorSize size;
	/** The sides whose leads are lifted off their terminals (docs/wrench.md), one bit per direction. */
	private int lifted;

	@Override
	public int liftedMask() {
		return lifted;
	}

	@Override
	public void setLiftedMask(int mask) {
		lifted = mask & 63;
		setChanged();
		CircuitManager.markDirty(level);
	}

	/** The same check the grounding clamp set makes (NFPA 70E's 50 V): on a live cable the screwdriver refuses. */
	@Override
	public boolean live() {
		return Math.abs(lineVolts) > Tuning.LIVE_WORK_VOLTS;
	}
	/** Protective grounds applied here, and their branches in the last build. */
	private boolean grounded;
	private int[] clamps = new int[0];
	/** The circuit {@link #clamps} index into. Another block's relay can ask about a circuit this one was not built into: a pass keeps its groups while the world changes. */
	private Circuit builtIn;
	/** The clamps' I²t against their rating (ASTM F855 grade 3), when they went on, and whether the last set burned off. */
	private final dev.wildcatter.circuit.ClampHeating clampHeat = new dev.wildcatter.circuit.ClampHeating();
	private long groundedAt;
	private boolean burnedOff;

	public MultiCableBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.MULTI_CABLE_ENTITY, pos, state);
	}

	private MultiCableBlock block() {
		return (MultiCableBlock) getBlockState().getBlock();
	}

	private Voltage voltage() {
		return block().voltage();
	}

	private ConductorSize.Kind kind() {
		return block().busway() ? ConductorSize.Kind.BUSWAY : ConductorSize.Kind.CABLE;
	}

	public ConductorSize size() {
		return ConductorSize.orStandard(size, voltage(), kind());
	}

	/** Test hook: sets the conductor size. */
	public void setSize(ConductorSize value) {
		size = value;
		setChanged();
		syncGauge();
		CircuitManager.markDirty(level);
	}

	/** Keeps the drawn thickness in step with the size (a cable from before gauges, or one given a size by a command or a test). */
	private void syncGauge() {
		if (level == null || level.isClientSide() || block().busway()) {
			return;
		}
		BlockState state = level.getBlockState(worldPosition);   // the world's: a block entity's own copy can lag its arms
		if (state.getBlock() == getBlockState().getBlock() && state.hasProperty(WireShape.GAUGE) && state.getValue(WireShape.GAUGE) != size().gauge()) {
			level.setBlock(worldPosition, state.setValue(WireShape.GAUGE, size().gauge()), 2);
		}
	}

	/**
	 * A thin-capable cable takes its look from which of its hots are live after this solve (docs/thin-wires-plan.md, DECIDED T2 (b)),
	 * and its colours from the world's standard (T5 (c)). A hot is live past half its tier's volts to ground; with none live it keeps
	 * the look it had, so a run switched off still looks as it did. Single-phase cable is always one hot. Drawing only: no electrical
	 * change.
	 */
	private void syncLook() {
		if (level == null || level.isClientSide() || !block().thin()) {
			return;
		}
		BlockState state = level.getBlockState(worldPosition);
		if (state.getBlock() != getBlockState().getBlock() || !state.hasProperty(WireShape.LOOK)) {
			return;
		}
		BlockState next = WireShape.colours(state);
		if (!block().singlePhase()) {
			double live = Tuning.THIN_LIVE_SHARE * voltage().nominal();
			ThinWires.Look look = ThinWires.fromLive(volts[Conductor.A.ordinal()] > live, volts[Conductor.B.ordinal()] > live,
					volts[Conductor.C.ordinal()] > live, dev.wildcatter.energy.ElectricalStandard.active());
			if (look != null) {
				next = next.setValue(WireShape.LOOK, look);
			}
		}
		if (next != state) {
			level.setBlock(worldPosition, next, 2);
		}
	}

	/** The undersized warning for its most loaded conductor's present current, or empty (ConductorSize#undersized). */
	public String undersized() {
		double worst = 0;
		for (Conductor conductor : block().conductors()) {
			worst = Math.max(worst, amps[conductor.ordinal()]);
		}
		return size().undersized(worst);
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return voltage == voltage() && block().conductors().contains(role) && block().joins(getBlockState(), face) && !lifted(face);
	}

	@Override
	public void build(Circuit circuit) {
		double half = size().ohmsPerMeter() / 2.0;   // one block is a metre
		for (Conductor conductor : block().conductors()) {
			int k = conductor.ordinal();
			node[k] = circuit.node();
			if (conductor == Conductor.G) {
				circuit.ground(node[k]);
			}
			for (Direction face : Direction.values()) {
				if (block().joins(getBlockState(), face) && !lifted(face)) {
					circuit.port(worldPosition, face, conductor, voltage(), node[k], half, false);
				}
			}
		}
		clamps = new int[0];
		builtIn = circuit;
		if (grounded) {
			int g = node[Conductor.G.ordinal()];
			clamps = block().singlePhase() ? new int[] {circuit.resistor(node[Conductor.A.ordinal()], g, Tuning.GROUNDING_SET_OHMS)}
					: new int[] {circuit.resistor(node[Conductor.A.ordinal()], g, Tuning.GROUNDING_SET_OHMS),
					circuit.resistor(node[Conductor.B.ordinal()], g, Tuning.GROUNDING_SET_OHMS), circuit.resistor(node[Conductor.C.ordinal()], g, Tuning.GROUNDING_SET_OHMS)};
		}
	}

	@Override
	public boolean grounded() {
		return grounded;
	}

	/** Puts the grounding clamps on or takes them off; on a live cable putting them on is a bolted fault, and it flashes. */
	@Override
	public void setGrounded(boolean on) {
		if (on && !grounded && level instanceof ServerLevel server && live()) {
			dev.wildcatter.safety.ArcFlash.at(server, worldPosition);
			faulting = true;
		}
		if (on && !grounded) {
			clampHeat.reset();
			burnedOff = false;
			groundedAt = level == null ? 0 : level.getGameTime();
		}
		grounded = on;
		setChanged();
		if (level != null) {
			CircuitManager.markDirty(level);
		}
	}

	/** The current through the grounds, the largest phase's, in this solve: what flows into a fault here. */
	public double groundAmps(Circuit circuit) {
		if (builtIn != circuit) {
			return 0;
		}
		double most = 0;
		for (int clamp : clamps) {
			most = Math.max(most, circuit.current(clamp));
		}
		return most;
	}

	/** Each solve, faulted or not, the clamps see the fault current, so a fault cleared before the final solve still heats them. */
	@Override
	public boolean protect(Circuit circuit, int ticks) {
		if (clamps.length > 0) {
			clampHeat.seen(groundAmps(circuit));
		}
		return false;
	}

	/** True if the last set of clamps on it burned off (their I²t past the cluster's rating). */
	public boolean burnedOff() {
		return burnedOff;
	}

	/** 0 to 1 and over: how much of the clamps' I²t rating the fault has used. */
	public double clampHeating() {
		return clampHeat.share();
	}

	/** True while fault current runs through the clamps: each time it starts (a breaker closing onto them) they flash again. */
	private boolean faulting;

	@Override
	public void apply(Circuit circuit, int ticks) {
		hertz = circuit.hertz();
		boolean fault = clamps.length > 0 && groundAmps(circuit) > Tuning.CLAMP_FLASH_AMPS;
		if (fault && !faulting && level instanceof ServerLevel server) {
			dev.wildcatter.safety.ArcFlash.at(server, worldPosition);
		}
		faulting = fault;
		if (clamps.length > 0 && level != null) {
			double seconds = Math.min(ticks, Math.max(0, level.getGameTime() - groundedAt)) / 20.0;
			if (clampHeat.step(groundAmps(circuit), seconds, Tuning.FAULT_CLEARING_CYCLES / hertz)) {
				burnOff();
			}
		}
		syncGauge();
		double worst = 0;
		for (Conductor conductor : block().conductors()) {
			int k = conductor.ordinal();
			volts[k] = circuit.voltage(node[k]);
			amps[k] = circuit.through(node[k], clamps);   // the grounding set's three clamps as one branch: their currents cancel on G
			worst = Math.max(worst, amps[k]);
		}
		syncLook();
		lineVolts = block().singlePhase() ? circuit.across(node[Conductor.A.ordinal()], node[Conductor.N.ordinal()])
				: circuit.across(node[Conductor.A.ordinal()], node[Conductor.B.ordinal()]);
		double ratio = worst / size().amps();
		// past a motor's locked-rotor multiple of its ampacity a fault: its I²t against its short-circuit withstand; otherwise the 120 s rule
		double withstand = size().insulatedWithstand();
		boolean burnt;
		if (withstand > 0 && dev.wildcatter.energy.FaultHeat.isFault(ratio)) {
			burnt = faultHeat.step(worst, ratio, withstand, ticks / 20.0);
		} else {
			faultHeat.step(worst, ratio, withstand, ticks / 20.0);
			heat = dev.wildcatter.energy.WireHeat.step(heat, ratio, ticks / 20.0);
			burnt = dev.wildcatter.energy.WireHeat.burnt(heat);
		}
		if (burnt && level instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.02);
			server.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.6F);
			server.destroyBlock(worldPosition, false);
			CircuitManager.markDirty(server);
		}
	}

	/** The clamps have carried more I²t than their rating: the cables melt open at the ferrules and the grounds are gone. */
	private void burnOff() {
		grounded = false;
		burnedOff = true;
		clamps = new int[0];
		if (level instanceof ServerLevel server) {
			server.playSound(null, worldPosition, dev.wildcatter.WildcatterSounds.FLASHOVER, SoundSource.BLOCKS, 1.5F, 0.7F);
			server.sendParticles(ParticleTypes.LAVA, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.1);
			server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.02);
			CircuitManager.markDirty(server);
		}
		setChanged();
	}

	/** Volts to earth on one conductor after the last solve, for the game test. */
	public double volts(Conductor conductor) {
		return volts[conductor.ordinal()];
	}

	/** Current on one conductor, for the game test and the meter. */
	public double amps(Conductor conductor) {
		return amps[conductor.ordinal()];
	}

	@Override
	public Component inspect() {
		Component reading = reading();
		if (RiserCableBlock.guarded(getBlockState())) {
			reading = Component.literal(reading.getString() + "; riser guard fitted");
		}
		return lifted == 0 ? reading : Component.literal(reading.getString() + "; " + notLanded());
	}

	/** Phase 24b: a guarded cell going (broken, burnt or replaced) gives the riser guard back and takes it off the rest of the riser. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (RiserCableBlock.guarded(state) && level instanceof ServerLevel server) {
			RiserCableBlock.clearOthers(server, pos);
			net.minecraft.world.level.block.Block.popResource(server, pos, new net.minecraft.world.item.ItemStack(dev.wildcatter.WildcatterItems.RISER_GUARD));
		}
	}

	private Component reading() {
		String warning = undersized().isEmpty() ? "" : undersized() + ". ";
		if (block().singlePhase()) {
			return Component.literal(warning + "Single-phase cable (" + voltage().label() + ", " + size().label() + ", hot, neutral and ground, insulated): "
					+ (grounded ? "GROUNDED (protective grounds applied), " : "") + (burnedOff ? "UNGROUNDED: the grounding clamps BURNED OFF, " : "")
					+ String.format("hot %.0f V %.1f A, neutral %.1f A, hot to neutral %.0f V; %.0f A per conductor allowed%s, %.1f Hz", volts[Conductor.A.ordinal()],
							amps[Conductor.A.ordinal()], amps[Conductor.N.ordinal()], lineVolts, size().amps(), dev.wildcatter.energy.WireHeat.readout(heat) + faultHeat.readout(size().insulatedWithstand()), hertz));
		}
		StringBuilder text = new StringBuilder(warning + (block().busway() ? "Busway (" : "Three-phase cable (") + voltage().label() + ", " + size().label() + ", insulated): "
				+ (grounded ? (clampHeat.share() > 0.01 ? String.format("GROUNDED (protective grounds applied, %.0f%% of their I²t used), ", clampHeat.share() * 100)
						: "GROUNDED (protective grounds applied), ") : "")
				+ (burnedOff ? "UNGROUNDED: the grounding clamps BURNED OFF (the fault outlasted their rating), " : ""));
		for (Conductor conductor : new Conductor[] {Conductor.A, Conductor.B, Conductor.C}) {
			int k = conductor.ordinal();
			text.append(String.format("%s %.0f V %.1f A, ", conductor.name(), volts[k], amps[k]));
		}
		text.append(String.format("N %.1f A, A to B %.0f V; %.0f A per conductor allowed%s, %.1f Hz", amps[Conductor.N.ordinal()],
				lineVolts, size().amps(), dev.wildcatter.energy.WireHeat.readout(heat) + faultHeat.readout(size().insulatedWithstand()), hertz));
		return Component.literal(text.toString());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putDouble("heat", heat);
		output.putDouble("faultI2t", faultHeat.used());
		output.putBoolean("grounded", grounded);
		output.putBoolean("burnedOff", burnedOff);
		if (lifted != 0) {
			output.putInt("lifted", lifted);
		}
		if (size != null) {
			output.putString("size", size.getSerializedName());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		heat = input.getDoubleOr("heat", 0);
		faultHeat.setUsed(input.getDoubleOr("faultI2t", 0));
		grounded = input.getBooleanOr("grounded", false);
		burnedOff = input.getBooleanOr("burnedOff", false);
		lifted = input.getIntOr("lifted", 0) & 63;
		size = ConductorSize.byId(input.getStringOr("size", ""));
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		ConductorSize carried = components.get(WildcatterComponents.CONDUCTOR_SIZE);
		if (carried != null) {
			size = carried;
		}
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(WildcatterComponents.CONDUCTOR_SIZE, size());
	}
}
