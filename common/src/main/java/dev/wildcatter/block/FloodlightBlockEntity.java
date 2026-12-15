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
 * The floodlight (docs/yard-light.md; Tim, 2026-12-15): a Lithonia RSXF2 LED flood, package P4, MVOLT driver (120-277 V). A
 * constant-power load of {@link Tuning#FLOODLIGHT_WATTS} at {@link Tuning#FLOODLIGHT_POWER_FACTOR} between a hot and the neutral,
 * its impedance sized from the voltage it measured last, as the street light's is.
 * <p>DECIDED Y2 (c): the driver takes either tier, so it has two separate node pairs, one for the LOW tier's hot and neutral and one
 * for one phase and the neutral of the INDUSTRIAL tier. A port meets only a conductor of its own tier, so the two systems are never
 * joined through it. It draws from one pair: the INDUSTRIAL pair while that is energised, otherwise the LOW pair.
 * <p>DECIDED Y3 (a): the street light's photocontrol (dark from {@link Tuning#NIGHT_FROM_TICK} to {@link Tuning#NIGHT_UNTIL_TICK}).
 * Lit only while energised and dark; unlit its contact is open and the voltage is still read across it.
 */
public class FloodlightBlockEntity extends BlockEntity implements CircuitPart, Inspectable {
	/** The two tiers it can run on, in the order it prefers them. */
	private static final Voltage[] TIERS = {Voltage.INDUSTRIAL, Voltage.LOW};
	private final int[] hot = {-1, -1};
	private final int[] neutral = {-1, -1};
	/** The voltage across each pair on the last solve. */
	private final double[] across = new double[2];
	private int branch = -1;
	/** The pair it draws from (index into TIERS), or -1. */
	private int drawing = -1;
	private double watts;
	private boolean dark;

	public FloodlightBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.FLOODLIGHT_ENTITY, pos, state);
	}

	public boolean dark() {
		return dark;
	}

	public double watts() {
		return watts;
	}

	/** The tier it runs on: the first energised one, or null. */
	public Voltage tier() {
		int k = chosen();
		return k < 0 ? null : TIERS[k];
	}

	/** The volts across the pair it runs on (or, unfed, the larger of the two). */
	public double volts() {
		int k = chosen();
		return k >= 0 ? across[k] : Math.max(across[0], across[1]);
	}

	/** The volts across the LOW pair (the INDUSTRIAL pair with {@code industrial}). */
	public double volts(boolean industrial) {
		return across[industrial ? 0 : 1];
	}

	private boolean energised(int k) {
		return across[k] > TIERS[k].nominal() * Tuning.BRIGHT_ABOVE;
	}

	private int chosen() {
		for (int k = 0; k < TIERS.length; k++) {
			if (energised(k)) {
				return k;
			}
		}
		return -1;
	}

	public boolean energised() {
		return chosen() >= 0;
	}

	public static void tick(Level level, BlockPos pos, BlockState state, FloodlightBlockEntity light) {
		if ((level.getGameTime() + pos.hashCode()) % Tuning.PHOTOCONTROL_CHECK_TICKS != 0) {
			return;
		}
		if (StreetLightBlockEntity.night(level) != light.dark) {
			light.dark = !light.dark;
			light.setChanged();
			CircuitManager.markDirty(level);
		}
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return voltage == Voltage.LOW || voltage == Voltage.INDUSTRIAL;
	}

	@Override
	public void build(Circuit circuit) {
		if (level != null) {
			dark = StreetLightBlockEntity.night(level);
		}
		int k = dark ? chosen() : -1;
		branch = -1;
		drawing = -1;
		for (int t = 0; t < TIERS.length; t++) {
			hot[t] = circuit.node();
			neutral[t] = circuit.node();
			if (t == k) {
				// constant power, sized from the voltage it saw last (the open-circuit voltage on the solve before it came on)
				double z = across[t] * across[t] / (Tuning.FLOODLIGHT_WATTS / Tuning.FLOODLIGHT_POWER_FACTOR);
				double pf = Tuning.FLOODLIGHT_POWER_FACTOR;
				branch = circuit.impedance(hot[t], neutral[t], z * pf, z * Math.sqrt(1 - pf * pf));
				drawing = t;
			} else {
				circuit.resistor(hot[t], neutral[t], 1e9);   // the contact open, or this pair not used: the voltage read across it
			}
			for (Direction face : Direction.values()) {
				circuit.hotPort(worldPosition, face, TIERS[t], hot[t], Tuning.CONTACT_OHMS / 2, false);
				circuit.port(worldPosition, face, Conductor.N, TIERS[t], neutral[t], Tuning.CONTACT_OHMS / 2, false);
			}
		}
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		Complex drawn = null;
		Complex v = null;
		for (int t = 0; t < TIERS.length; t++) {
			Complex here = circuit.acrossPhasor(hot[t], neutral[t]);
			across[t] = here.abs();
			if (t == drawing) {
				v = here;
			}
		}
		if (branch >= 0 && v != null) {
			drawn = circuit.currentPhasor(branch);
			watts = Math.abs(v.times(drawn.conjugate()).re());
		} else {
			watts = 0;
		}
		int want = dark ? chosen() : -1;
		if (want != drawing) {
			CircuitManager.markDirty(server);   // energised in the dark (or no longer, or on the other tier): solve again
		}
		boolean shown = want >= 0 && want == drawing;
		BlockState state = getBlockState();
		if (state.getValue(FloodlightBlock.LIT) != shown) {
			server.setBlock(worldPosition, state.setValue(FloodlightBlock.LIT, shown), 3);
		}
	}

	@Override
	public Component inspect() {
		Voltage tier = tier();
		String on = tier == null ? "" : " (" + tier.label() + " tier)";
		String state = String.format("Floodlight %.0f W, %.0f V%s, photocontrol: %s, %s", watts, volts(), on, dark ? "dark" : "daylight",
				getBlockState().getValue(FloodlightBlock.LIT) ? "ON" : "OFF");
		if (volts() < 1.0) {
			state += "; NO POWER: bring a hot and the neutral of the " + Voltage.LOW.label() + " secondary, or a phase and the neutral of the "
					+ Voltage.INDUSTRIAL.label() + " system, to it";
		} else if (tier == null) {
			state += "; too little voltage for its driver";
		}
		return Component.literal(state);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("dark", dark);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		dark = input.getBooleanOr("dark", false);
	}
}
