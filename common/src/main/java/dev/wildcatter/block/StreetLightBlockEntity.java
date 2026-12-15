package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.solver.Complex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The street light (docs/street-light.md; Tim, 2026-12-15): an LED cobrahead on a pipe arm, the Cooper Streetworks Archeon Large with its
 * PA3-90 light engine. A constant-power load of {@link Tuning#STREET_LIGHT_WATTS} at {@link Tuning#STREET_LIGHT_POWER_FACTOR} between the
 * LOW tier's hot and neutral, its impedance sized from the voltage it measured last (the standard's LOW voltage before its first solve),
 * as the drives' is. Its photocontrol (DECIDED S1 (a)) reads dark in the game's night, {@link Tuning#NIGHT_FROM_TICK} to
 * {@link Tuning#NIGHT_UNTIL_TICK} of the day; it is lit only while energised (more than {@link Tuning#BRIGHT_ABOVE} of the voltage) and
 * dark. Unlit, its contact is open: it draws nothing and the voltage is still read across it. Hung on a pole, it drops when the pole goes.
 */
public class StreetLightBlockEntity extends BlockEntity implements CircuitPart, Inspectable {
	private int hot = -1;
	private int neutral = -1;
	private int branch = -1;
	private double volts;
	private double amps;
	private double watts;
	/** What the photocontrol last read: true in the game's night. */
	private boolean dark;
	/** Latched once it has hung on a pole: it then falls when its pole goes. */
	private boolean hung;

	public StreetLightBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.STREET_LIGHT_ENTITY, pos, state);
	}

	/** DECIDED S1 (a): the time of day (on the dimension's own clock) is in the night, 13,000 to 23,000 ticks. */
	public static boolean night(Level level) {
		long time = Math.floorMod(level.getDefaultClockTime(), 24_000L);
		return time >= Tuning.NIGHT_FROM_TICK && time < Tuning.NIGHT_UNTIL_TICK;
	}

	public boolean hung() {
		return hung;
	}

	public boolean dark() {
		return dark;
	}

	public double volts() {
		return volts;
	}

	public double watts() {
		return watts;
	}

	/** More than half its voltage across it: the driver runs. */
	public boolean energised() {
		return volts > Voltage.LOW.nominal() * Tuning.BRIGHT_ABOVE;
	}

	/** The server tick: the photocontrol looks at the sky once a second, and a change is solved at once. */
	public static void tick(Level level, BlockPos pos, BlockState state, StreetLightBlockEntity light) {
		if ((level.getGameTime() + pos.hashCode()) % Tuning.PHOTOCONTROL_CHECK_TICKS != 0) {
			return;
		}
		if (night(level) != light.dark) {
			light.dark = !light.dark;
			light.setChanged();
			CircuitManager.markDirty(level);
		}
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return voltage == Voltage.LOW;
	}

	@Override
	public void build(Circuit circuit) {
		if (level != null) {
			if (!hung && WoodPoleBlock.poleBeside(level, worldPosition)) {
				hung = true;
				setChanged();
			}
			dark = night(level);
		}
		hot = circuit.node();
		neutral = circuit.node();
		branch = -1;
		if (dark && energised()) {
			// constant power: sized from the voltage it saw last (the open-circuit voltage on the solve before it came on)
			double z = volts * volts / (Tuning.STREET_LIGHT_WATTS / Tuning.STREET_LIGHT_POWER_FACTOR);
			double pf = Tuning.STREET_LIGHT_POWER_FACTOR;
			branch = circuit.impedance(hot, neutral, z * pf, z * Math.sqrt(1 - pf * pf));
		} else {
			circuit.resistor(hot, neutral, 1e9);   // the photocontrol's contact open, or the driver off: the voltage read across it
		}
		for (Direction face : Direction.values()) {
			circuit.hotPort(worldPosition, face, Voltage.LOW, hot, Tuning.CONTACT_OHMS / 2, false);
			circuit.port(worldPosition, face, Conductor.N, Voltage.LOW, neutral, Tuning.CONTACT_OHMS / 2, false);
		}
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		Complex v = circuit.acrossPhasor(hot, neutral);
		volts = v.abs();   // leg B runs the other way round, so only the size matters
		if (branch >= 0) {
			Complex i = circuit.currentPhasor(branch);
			amps = i.abs();
			watts = Math.abs(v.times(i.conjugate()).re());
		} else {
			amps = 0;
			watts = 0;
		}
		boolean wasLoaded = branch >= 0;
		boolean lit = dark && energised();
		if (lit != wasLoaded) {
			CircuitManager.markDirty(server);   // energised in the dark (or no longer): solve again with the driver on (or off)
		}
		BlockState state = getBlockState();
		boolean shown = lit && wasLoaded;
		if (state.getValue(StreetLightBlock.LIT) != shown) {
			server.setBlock(worldPosition, state.setValue(StreetLightBlock.LIT, shown), 3);
		}
	}

	@Override
	public Component inspect() {
		String state = String.format("Street light %.0f W, %.0f V, photocontrol: %s, %s", watts, volts, dark ? "dark" : "daylight",
				getBlockState().getValue(StreetLightBlock.LIT) ? "ON" : "OFF");
		if (volts < 1.0) {
			state += "; NO POWER: bring a hot and the neutral of the " + Voltage.LOW.label() + " secondary to it";
		} else if (!energised()) {
			state += "; too little voltage for its driver";
		}
		return Component.literal(state);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("hung", hung);
		output.putBoolean("dark", dark);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		hung = input.getBooleanOr("hung", false);
		dark = input.getBooleanOr("dark", false);
	}
}
