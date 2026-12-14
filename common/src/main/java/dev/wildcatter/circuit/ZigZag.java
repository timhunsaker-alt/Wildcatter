package dev.wildcatter.circuit;

import dev.wildcatter.Tuning;

/**
 * A zig-zag grounding transformer and its neutral resistor (Phase 24c, docs/phase24c-build-plan.md): three cores, each with two 1:1
 * coils. Each phase's first coil is on its own core, its second on the next phase's core, reversed; the three second coils meet at the
 * neutral, and the neutral goes to earth through the resistor. Balanced phases drive no current through it: a core's two coils carry
 * two different phases' currents, which an ideal core forces equal, so only the zero-sequence current (the same in all three legs)
 * passes. A ground on one phase drives that current up all three legs to the neutral and through the resistor:
 * 3 I0 = 3 V_LN / (3 R + Z0), with Z0 the leakage impedance a phase.
 * <p>
 * Built from {@link Circuit#transformer} and {@link Circuit#earth} only, so the solver itself does not change. Each core also has its
 * magnetizing impedance across its first coil: an ideal core leaves the three cores' common flux free, a mode no current decides, so
 * the real core's exciting current fixes it (a few tenths of an amp, {@link Tuning#ZIGZAG_EXCITING_SHARE}).
 */
public final class ZigZag {
	/** The resistor's branch, or -1 while it is open; the neutral node. */
	public final int resistor;
	public final int neutral;

	private ZigZag(int resistor, int neutral) {
		this.resistor = resistor;
		this.neutral = neutral;
	}

	/**
	 * The zig-zag on the phase nodes {@code phase} (A, B, C), its neutral to earth through {@code ohms} (open if {@code closed} is false).
	 * {@code z0} is its zero-sequence impedance a phase, mostly reactance (its X/R that of a distribution transformer);
	 * {@code excitingOhms} the magnetizing impedance across each core.
	 */
	public static ZigZag build(Circuit circuit, int[] phase, double ohms, double z0, double excitingOhms, boolean closed) {
		int neutral = circuit.node();
		int[] mid = {circuit.node(), circuit.node(), circuit.node()};
		double xr = Tuning.TRANSFORMER_X_OVER_R;
		double x = z0 * xr / Math.sqrt(1 + xr * xr);   // |r + j x| = z0
		double r = x / xr;
		for (int k = 0; k < 3; k++) {
			// core k: phase k's first coil (phase k to its midpoint), and phase k + 1's second coil (its midpoint to the neutral), reversed
			circuit.transformer(phase[k], mid[k], neutral, mid[(k + 1) % 3], 1.0, r, x);
			circuit.impedance(phase[k], mid[k], 0, excitingOhms);
		}
		int resistor = closed ? circuit.earth(neutral, ohms) : -1;
		return new ZigZag(resistor, neutral);
	}

	/** After the solve: the neutral current, amps rms (0 while the resistor is open). */
	public double neutralAmps(Circuit circuit) {
		return resistor < 0 ? 0 : circuit.current(resistor);
	}
}
