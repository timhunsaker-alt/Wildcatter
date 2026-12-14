package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.circuit.ZigZag;
import dev.wildcatter.control.ControlDevice;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.multiblock.BigPartEntity;
import dev.wildcatter.multiblock.BigParts;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The zig-zag and its neutral resistor (Phase 24c, docs/phase24c-build-plan.md), in the main cell of a {@link GroundingBankBlock}:
 * <ul>
 * <li>The 4.16 kV bank (3.3 kV IEC): resistor V_LN / 400 A (6.0 ohm, 4.76 ohm). Its neutral heats as I²t: 400 A for 10 s reaches the
 * limit, 12 A and under never does (3 % of the 10 s rating). At the limit the resistor opens, the bus floats again, and it closes
 * once cooled (10 minutes) (proposed).</li>
 * <li>The 480 V high-resistance cabinet (400 V IEC): resistor V_LN / 5 A (55.4 ohm, 46.2 ohm), rated continuous. At 0.5 A on its
 * neutral its alarm relay lights GROUND FAULT and sets its PLC point, and nothing trips (DECIDED 11 (a), Tim, 2026-12-14).</li>
 * </ul>
 * The resistor's ohms come from the world's standard, never a fixed number.
 */
public class GroundingBankBlockEntity extends BlockEntity implements CircuitPart, Inspectable, BigPartEntity, ControlDevice {
	private static final Conductor[] PHASES = {Conductor.A, Conductor.B, Conductor.C};

	private boolean grown;
	/** The bank's I²t heat, 0 to 1; at 1 its resistor opens. */
	private double duty;
	private boolean open;
	private double neutralAmps;
	private final double[] toEarth = new double[3];
	private boolean alarm;
	private ZigZag zigzag;

	public GroundingBankBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.GROUNDING_BANK_ENTITY, pos, state);
	}

	public boolean hrg() {
		return getBlockState().getBlock() instanceof GroundingBankBlock block && block.hrg();
	}

	/** The tier it grounds: MEDIUM for the bank, INDUSTRIAL for the cabinet. */
	public Voltage tier() {
		return hrg() ? Voltage.INDUSTRIAL : Voltage.MEDIUM;
	}

	/** The let-through current its resistor is sized for. */
	public double letThroughAmps() {
		return hrg() ? Tuning.HRG_AMPS : Tuning.GROUNDING_BANK_AMPS;
	}

	/** Its neutral resistor: the tier's line-to-neutral volts over the let-through current. */
	public double resistorOhms() {
		return tier().nominal() / letThroughAmps();
	}

	public double neutralAmps() {
		return neutralAmps;
	}

	/** The bank's resistor has opened on over-duty. */
	public boolean overheated() {
		return open;
	}

	/** 0 to 1: how far the bank's neutral is toward its 10 s limit. */
	public double duty() {
		return duty;
	}

	public boolean alarm() {
		return alarm;
	}

	private Direction facing() {
		return getBlockState().getValue(BigPartBlock.FACING);
	}

	/**
	 * Its terminals: the bank's on the top of its upper zig-zag cell and the back of its main cell; the cabinet's under it and at
	 * the back of its main cell.
	 */
	private List<Lines.Face> terminals() {
		Direction back = facing().getOpposite();
		return hrg() ? List.of(new Lines.Face(worldPosition, Direction.DOWN), new Lines.Face(worldPosition, back))
				: List.of(new Lines.Face(worldPosition.above(), Direction.UP), new Lines.Face(worldPosition, back));
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return hasPortAt(worldPosition, face, role, voltage);
	}

	@Override
	public boolean hasPortAt(BlockPos cell, Direction face, Conductor role, Voltage voltage) {
		return voltage == tier() && role != Conductor.N && terminals().contains(new Lines.Face(cell, face));
	}

	@Override
	public void build(Circuit circuit) {
		int[] phase = new int[3];
		for (int k = 0; k < 3; k++) {
			phase[k] = circuit.node();
		}
		int ground = circuit.node();
		circuit.ground(ground);
		double ohms = resistorOhms();
		zigzag = ZigZag.build(circuit, phase, ohms, Tuning.ZIGZAG_Z0_SHARE * ohms, Tuning.ZIGZAG_EXCITING_SHARE * ohms, !open);
		for (Lines.Face t : terminals()) {
			for (int k = 0; k < 3; k++) {
				circuit.port(t.cell(), t.side(), PHASES[k], tier(), phase[k], Tuning.CONTACT_OHMS / 2, false);
			}
			circuit.port(t.cell(), t.side(), Conductor.G, tier(), ground, Tuning.CONTACT_OHMS / 2, false);
		}
		this.phase = phase;
	}

	private int[] phase = new int[0];

	@Override
	public void apply(Circuit circuit, int ticks) {
		double dt = ticks / 20.0;
		neutralAmps = zigzag == null ? 0 : zigzag.neutralAmps(circuit);
		for (int k = 0; k < phase.length; k++) {
			toEarth[k] = circuit.voltage(phase[k]);
		}
		if (hrg()) {
			setAlarm(neutralAmps >= Tuning.HRG_ALARM_AMPS);
			return;
		}
		// the bank's neutral: I²t toward its 10 s limit above its continuous rating, cooling below it
		if (neutralAmps > Tuning.GROUNDING_BANK_CONTINUOUS_AMPS) {
			double perUnit = neutralAmps / Tuning.GROUNDING_BANK_AMPS;
			duty += perUnit * perUnit * dt / Tuning.GROUNDING_BANK_SECONDS;
		} else {
			duty = Math.max(0, duty - dt / Tuning.GROUNDING_BANK_COOL_SECONDS);
		}
		boolean wasOpen = open;
		if (!open && duty >= 1.0) {
			open = true;
			duty = 1.0;
		} else if (open && duty <= 0) {
			open = false;
		}
		if (open != wasOpen) {
			setChanged();
			if (level != null) {
				CircuitManager.markDirty(level);
			}
		}
	}

	private void setAlarm(boolean on) {
		if (alarm == on) {
			return;
		}
		alarm = on;
		setChanged();
		if (level == null || level.isClientSide()) {
			return;
		}
		BlockState main = getBlockState();
		for (BlockPos cell : BigParts.cells(worldPosition, main)) {
			BlockState there = level.getBlockState(cell);
			if (there.getBlock() == main.getBlock() && there.getValue(GroundingBankBlock.ALARM) != on) {
				level.setBlock(cell, there.setValue(GroundingBankBlock.ALARM, on), 2);
			}
		}
	}

	// ---- PLC: the cabinet's GROUND FAULT contact and its neutral ammeter (docs/multiblocks/grounding-bank.md) -------------------------
	@Override
	public String deviceName() {
		return hrg() ? "High-resistance grounding unit" : "Grounding bank";
	}

	@Override
	public List<Point> points() {
		return hrg() ? List.of(new Point("GROUND FAULT", false), new Point("NEUTRAL A 4-20 mA, 0-10 A", false, Signal.MA)) : List.of();
	}

	@Override
	public boolean readPoint(int point) {
		return hrg() && point == 0 && alarm;
	}

	@Override
	public void commandPoint(int point, boolean on, long gameTime) {
	}

	@Override
	public double readMa(int point) {
		return hrg() && point == 1 ? 4 + 16 * Math.min(1.0, neutralAmps / Tuning.HRG_METER_AMPS) : 0;
	}

	// ---- the readout ------------------------------------------------------------------------------------------------------------------
	@Override
	public Component inspect() {
		String ohms = String.format("%.1f Ω", resistorOhms());
		if (hrg()) {
			return Component.literal(String.format("High-resistance ground %s, %.0f A, %s: neutral %.1f A, %s", tier().label(), letThroughAmps(), ohms, neutralAmps,
					alarm ? "GROUND FAULT (alarm): find the ground; nothing trips" : "NORMAL"));
		}
		String state = open ? String.format("OVERHEATED: neutral open, the bus floats; it closes once cooled (%.0f s)", duty * Tuning.GROUNDING_BANK_COOL_SECONDS)
				: String.format("neutral %.1f A; duty %d %%", neutralAmps, Math.round(duty * 100));
		return Component.literal(String.format("Grounding bank %s, %.0f A %.0f s, %s: ", tier().label(), letThroughAmps(), Tuning.GROUNDING_BANK_SECONDS, ohms) + state);
	}

	// ---- saving -------------------------------------------------------------------------------------------------------------------
	@Override
	public boolean grown() {
		return grown;
	}

	@Override
	public void markGrown() {
		grown = true;
		setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("grown", grown);
		output.putDouble("duty", duty);
		output.putBoolean("open", open);
		output.putBoolean("alarm", alarm);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		grown = input.getBooleanOr("grown", false);
		duty = input.getDoubleOr("duty", 0);
		open = input.getBooleanOr("open", false);
		alarm = input.getBooleanOr("alarm", false);
	}
}
