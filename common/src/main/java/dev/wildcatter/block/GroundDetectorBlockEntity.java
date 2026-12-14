package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.control.ControlDevice;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The three lamps of a {@link GroundDetectorBlock} (Phase 24c): each a 25 W lamp rated at the tier's line-to-line volts (480 V, 400 V
 * IEC), wired from its phase to earth, so 9,216 ohm at 480 V. They are also the system's earth reference: on an ungrounded system
 * they hold each phase at its line-to-neutral volts. Brightness is (V / V_LL)²: about a third at 277 V, dark at 0, full at 480 V.
 * Its PLC point GROUND FAULT (DECIDED 10 (a)) is on while one lamp is below half the other two's mean volts (proposed).
 */
public class GroundDetectorBlockEntity extends BlockEntity implements CircuitPart, Inspectable, ControlDevice {
	private static final Conductor[] PHASES = {Conductor.A, Conductor.B, Conductor.C};

	private final int[] phase = new int[3];
	private final double[] volts = new double[3];
	private int grounded = -1;

	public GroundDetectorBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.GROUND_DETECTOR_ENTITY, pos, state);
	}

	public static Voltage tier() {
		return Voltage.INDUSTRIAL;
	}

	/** Each lamp's resistance: its rated volts (the tier's line-to-line) squared over its watts. */
	public static double lampOhms() {
		double v = tier().lineToLine();
		return v * v / Tuning.GROUND_LAMP_WATTS;
	}

	private Direction back() {
		return getBlockState().getValue(GroundDetectorBlock.FACING).getOpposite();
	}

	/** Each phase's volts to earth at the last solve. */
	public double volts(int k) {
		return volts[k];
	}

	/** A lamp's brightness, 0 to 1 (and over 1 on an overvoltage): (V / V_LL)². */
	public double brightness(int k) {
		double r = volts[k] / tier().lineToLine();
		return r * r;
	}

	/** The faulted phase (0 A, 1 B, 2 C), or -1 with none. */
	public int groundedPhase() {
		return grounded;
	}

	public boolean groundFault() {
		return grounded >= 0;
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return face == back() && voltage == tier() && role != Conductor.N;
	}

	@Override
	public void build(Circuit circuit) {
		int ground = circuit.node();
		circuit.ground(ground);
		for (int k = 0; k < 3; k++) {
			phase[k] = circuit.node();
			circuit.earth(phase[k], lampOhms());
			circuit.port(worldPosition, back(), PHASES[k], tier(), phase[k], Tuning.CONTACT_OHMS / 2, false);
		}
		circuit.port(worldPosition, back(), Conductor.G, tier(), ground, Tuning.CONTACT_OHMS / 2, false);
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		for (int k = 0; k < 3; k++) {
			volts[k] = circuit.voltage(phase[k]);
		}
		int found = -1;
		for (int k = 0; k < 3; k++) {
			double others = (volts[(k + 1) % 3] + volts[(k + 2) % 3]) / 2;
			if (others > tier().nominal() * 0.1 && volts[k] < Tuning.GROUND_LAMP_ALARM * others && (found < 0 || volts[k] < volts[found])) {
				found = k;
			}
		}
		if (found != grounded) {
			grounded = found;
			setChanged();
		}
		if (level != null && !level.isClientSide()) {
			BlockState state = getBlockState();
			BlockState lit = state;
			for (int k = 0; k < 3; k++) {
				lit = lit.setValue(GroundDetectorBlock.LAMPS[k], level(brightness(k)));
			}
			if (lit != state) {
				level.setBlock(worldPosition, lit, 2);
			}
		}
	}

	/** The lamp's look: dark under a tenth, bright from 0.6 (proposed thresholds for the three looks). */
	private static int level(double brightness) {
		return brightness < 0.1 ? 0 : brightness < 0.6 ? 1 : 2;
	}

	private static String word(int level) {
		return level == 0 ? "dark" : level == 1 ? "dim" : "bright";
	}

	@Override
	public Component inspect() {
		StringBuilder text = new StringBuilder(String.format("Ground detector %s: ", tier().label()));
		String names = "ABC";
		for (int k = 0; k < 3; k++) {
			text.append(String.format("%s%c %,.0f V %s", k == 0 ? "" : ", ", names.charAt(k), volts[k], word(level(brightness(k)))));
		}
		boolean dead = volts[0] + volts[1] + volts[2] < tier().nominal() * 0.1;
		text.append(dead ? ": NO SUPPLY" : grounded >= 0 ? ": GROUND on " + names.charAt(grounded) : ": no ground");
		return Component.literal(text.toString());
	}

	// ---- PLC --------------------------------------------------------------------------------------------------------------------------
	@Override
	public String deviceName() {
		return "Ground detector";
	}

	@Override
	public List<Point> points() {
		return List.of(new Point("GROUND FAULT", false));
	}

	@Override
	public boolean readPoint(int point) {
		return point == 0 && grounded >= 0;
	}

	@Override
	public void commandPoint(int point, boolean on, long gameTime) {
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("grounded", grounded);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		grounded = input.getIntOr("grounded", -1);
	}
}
