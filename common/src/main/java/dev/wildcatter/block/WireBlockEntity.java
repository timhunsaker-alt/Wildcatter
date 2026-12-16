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
import dev.wildcatter.safety.Shock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * One block of wire: a node in the circuit with a little resistance. It remembers how hot it has been and, if it is
 * wrapped in wool, how worn the wool is.
 */
public class WireBlockEntity extends BlockEntity implements CircuitPart, Inspectable, Leads {
	private int node;
	private double volts;
	private double amps;
	/** 0 to 1: how far the wool insulation is worn. */
	private double wear;
	/** 0 to 1: how close the copper is to burning out. */
	private double heat;
	private double hertz = dev.wildcatter.energy.ElectricalStandard.active().hertz();
	/** Null for a wire placed before sizes: it takes its tier's standard size. */
	private ConductorSize size;
	/** The sides whose lead is lifted off its terminal (docs/wrench.md), one bit per direction. */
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

	@Override
	public boolean live() {
		return Math.abs(volts) > Tuning.LIVE_WORK_VOLTS;
	}

	public WireBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.WIRE_ENTITY, pos, state);
	}

	private CableBlock block() {
		return (CableBlock) getBlockState().getBlock();
	}

	public ConductorSize size() {
		return ConductorSize.orStandard(size, block().voltage(), ConductorSize.Kind.WIRE);
	}

	/** Test hook: sets the conductor size. */
	public void setSize(ConductorSize value) {
		size = value;
		setChanged();
		syncGauge();
		CircuitManager.markDirty(level);
	}

	/** Keeps the drawn thickness in step with the size (a wire from before gauges, or one given a size by a command or a test). */
	private void syncGauge() {
		if (level == null || level.isClientSide()) {
			return;
		}
		BlockState state = level.getBlockState(worldPosition);   // the world's: a block entity's own copy can lag its arms
		if (state.getBlock() == getBlockState().getBlock() && state.hasProperty(WireShape.GAUGE)) {
			// its band in the world's standard's colours too (docs/thin-wires-plan.md, DECIDED T5 (c)): a wire from an older save is
			// drawn in NEC colours until its first solve
			BlockState next = WireShape.colours(state.setValue(WireShape.GAUGE, size().gauge()));
			if (next != state) {
				level.setBlock(worldPosition, next, 2);
			}
		}
	}

	/** The undersized warning for the present current, or empty (ConductorSize#undersized). */
	public String undersized() {
		return size().undersized(amps);
	}

	private String metal() {
		return size().family() == ConductorSize.Family.ACSR ? "aluminium" : "copper";
	}

	/** One block is a metre of conductor. */
	private double ohms() {
		return size().ohmsPerMeter();
	}

	private double ampacity() {
		return size().amps();
	}

	private final dev.wildcatter.energy.FaultHeat faultHeat = new dev.wildcatter.energy.FaultHeat();

	/**
	 * Its short-circuit withstand, A²s (docs/phase4-conductors.md): plastic building wire as THWN copper; bare ACSR to 645 C. 0 for wool,
	 * bare copper and covered ACSR, which keep the 120 s rule at every current (the source gives no withstand for them).
	 */
	private double withstand() {
		if (block().plastic()) {
			return size().family() == dev.wildcatter.energy.ConductorSize.Family.BUILDING ? size().insulatedWithstand() : 0;
		}
		return block().wool() ? 0 : size().bareWithstand();
	}

	/** Bare copper, because there is no insulation or because it has worn through. */
	public boolean exposed() {
		return block().plastic() ? false : !block().wool() || wear >= 1.0;
	}

	/** Test hook and repair: sets how worn the insulation is. */
	public void setWear(double value) {
		wear = Math.max(0, Math.min(1, value));
		setChanged();
		syncStage();
	}

	public double wear() {
		return wear;
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return role == getBlockState().getValue(CableBlock.CONDUCTOR) && voltage == block().voltage() && !lifted(face);
	}

	@Override
	public void build(Circuit circuit) {
		node = circuit.node();
		CableBlock block = block();
		Conductor conductor = getBlockState().getValue(CableBlock.CONDUCTOR);
		if (conductor == Conductor.G) {
			circuit.ground(node);   // the ground conductor is the earth: tied to it at every piece
		} else if (level != null && dev.wildcatter.safety.BodyContact.on(level, worldPosition)) {
			circuit.toEarth(node, Tuning.BODY_OHMS);   // someone across it and the ground: current to earth, which a GFCI sees
		}
		for (Direction face : Direction.values()) {
			if (!lifted(face)) {
				circuit.port(worldPosition, face, conductor, block.voltage(), node, ohms() / 2.0, exposed());
			}
		}
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		if (level == null) {
			return;
		}
		syncGauge();
		hertz = circuit.hertz();
		volts = circuit.voltage(node);
		amps = circuit.through(node);
		double ratio = amps / ampacity();

		// Heat: its temperature follows the square of its current over a couple of minutes (energy/WireHeat); past a motor's locked-rotor
		// multiple of its ampacity it is a fault, and its I²t runs against its short-circuit withstand (energy/FaultHeat)
		double withstand = withstand();
		boolean burnt;
		if (withstand > 0 && dev.wildcatter.energy.FaultHeat.isFault(ratio)) {
			burnt = faultHeat.step(amps, ratio, withstand, ticks / 20.0);
		} else {
			faultHeat.step(amps, ratio, withstand, ticks / 20.0);
			heat = dev.wildcatter.energy.WireHeat.step(heat, ratio, ticks / 20.0);
			burnt = dev.wildcatter.energy.WireHeat.burnt(heat);
		}
		if (burnt && level instanceof ServerLevel server) {
			burnOut(server);
			return;
		}

		// Wool wears out with time, with current, and with weather.
		if (block().wool() && wear < 1.0) {
			boolean wet = level.isRainingAt(worldPosition.above()) || !level.getFluidState(worldPosition).isEmpty();
			wear += ticks / Tuning.WOOL_LIFE_TICKS * (1.0 + Tuning.WOOL_LOAD_WEAR * ratio * ratio) * (wet ? Tuning.WOOL_WET_WEAR : 1.0);
			wear = Math.min(1.0, wear);
			setChanged();
			syncStage();
		}
	}

	private void burnOut(ServerLevel server) {
		Vec3Helper.smoke(server, worldPosition);
		server.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.6F);
		server.destroyBlock(worldPosition, false);
		CircuitManager.markDirty(server);
	}

	/** Keeps the block's look (how frayed the wool is) in step with the wear. */
	private void syncStage() {
		if (level == null || !block().wool()) {
			return;
		}
		int stage = wear >= 1.0 ? Tuning.WEAR_STAGES : (int) (wear * Tuning.WEAR_STAGES);
		BlockState state = level.getBlockState(worldPosition);   // the world's: a block entity's own copy can lag its arms
		if (!state.hasProperty(CableBlock.WEAR)) {
			return;
		}
		if (state.getValue(CableBlock.WEAR) != stage) {
			level.setBlock(worldPosition, state.setValue(CableBlock.WEAR, stage), 2);
			CircuitManager.markDirty(level);
		}
	}

	/** Runs every tick: bare wire with voltage on it shocks whatever is near it. */
	public static void tick(Level level, BlockPos pos, BlockState state, WireBlockEntity wire) {
		if (!(level instanceof ServerLevel server) || level.getGameTime() % Tuning.SHOCK_INTERVAL != 0
				|| !wire.exposed() || Math.abs(wire.volts) < Tuning.SHOCK_MIN_VOLTS) {
			return;
		}
		Voltage voltage = wire.block().voltage();
		// Measured from the wire itself (its thin core and arms), not from the whole block.
		double reach = Shock.reach(voltage);
		List<AABB> bare = WireShape.of(state).toAabbs().stream().map(box -> box.move(pos)).toList();
		List<AABB> metal = bare.stream().map(box -> box.inflate(reach)).toList();
		AABB search = new AABB(pos).inflate(reach);
		for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, search, e -> e.isAlive() && !e.isSpectator())) {
			if (metal.stream().anyMatch(zone -> zone.intersects(victim.getBoundingBox()))) {
				// the shock comes from the piece of the run nearest the body, and its arc leaves the metal at that piece's nearest point
				net.minecraft.world.phys.Vec3 chest = victim.position().add(0, victim.getBbHeight() * 0.6, 0);
				net.minecraft.world.phys.Vec3 from = nearestPoint(bare, chest);
				if (closerNeighbour(server, pos, state, chest, from.distanceToSqr(chest))) {
					continue;
				}
				Shock.zap(server, victim, voltage, pos, wire.volts, from);
			}
		}
	}

	private static net.minecraft.world.phys.Vec3 nearestPoint(List<AABB> boxes, net.minecraft.world.phys.Vec3 to) {
		net.minecraft.world.phys.Vec3 best = null;
		for (AABB box : boxes) {
			net.minecraft.world.phys.Vec3 p = Shock.nearest(box, to);
			if (best == null || p.distanceToSqr(to) < best.distanceToSqr(to)) {
				best = p;
			}
		}
		return best != null ? best : net.minecraft.world.phys.Vec3.atCenterOf(BlockPos.ZERO);
	}

	/** True if a bare live piece of the same wire next to this one is nearer the body (a tie goes to the lower position): it shocks instead. */
	private static boolean closerNeighbour(ServerLevel level, BlockPos pos, BlockState state, net.minecraft.world.phys.Vec3 chest, double mine) {
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
			BlockPos n = pos.relative(d);
			BlockState ns = level.getBlockState(n);
			if (ns.getBlock() != state.getBlock() || !(level.getBlockEntity(n) instanceof WireBlockEntity other) || !other.exposed()
					|| Math.abs(other.volts) < Tuning.SHOCK_MIN_VOLTS) {
				continue;
			}
			double theirs = nearestPoint(WireShape.of(ns).toAabbs().stream().map(box -> box.move(n)).toList(), chest).distanceToSqr(chest);
			if (theirs < mine - 1e-9 || Math.abs(theirs - mine) <= 1e-9 && n.asLong() < pos.asLong()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public Component inspect() {
		CableBlock block = block();
		String insulation = block.plastic() ? "plastic insulated, safe to touch"
				: !block.wool() ? "bare " + metal() + ", live to the touch"
				: wear >= 1.0 ? "wool worn OUT, bare " + metal() : "wool " + Math.round(wear * 100) + "% worn";
		return Component.literal((undersized().isEmpty() ? "" : undersized() + ". ") + getBlockState().getValue(CableBlock.CONDUCTOR).label() + " wire (" + block.voltage().label() + (block.voltage() == Voltage.LOW ? "" : ", " + fmt(block.voltage().nominal()) + " V to neutral") + ", " + size().label() + ", " + insulation + "): "
				+ fmt(volts) + " V, " + fmt(amps) + " A of " + fmt(ampacity()) + " A allowed"
				+ (dev.wildcatter.energy.WireHeat.readout(heat) + faultHeat.readout(withstand())) + String.format(", %.1f Hz", hertz) + (lifted == 0 ? "" : "; " + notLanded()));
	}

	private static String fmt(double value) {
		return Math.abs(value) >= 100 ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putDouble("wear", wear);
		output.putDouble("heat", heat);
		output.putDouble("faultI2t", faultHeat.used());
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
		wear = input.getDoubleOr("wear", 0);
		heat = input.getDoubleOr("heat", 0);
		faultHeat.setUsed(input.getDoubleOr("faultI2t", 0));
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

	/** Smoke where a wire burned. */
	private static final class Vec3Helper {
		static void smoke(ServerLevel level, BlockPos pos) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.02);
		}
	}
}
