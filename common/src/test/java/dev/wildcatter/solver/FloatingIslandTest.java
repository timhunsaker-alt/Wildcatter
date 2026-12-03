package dev.wildcatter.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Galvanically floating islands: their voltage to earth is set by their own earth ties (the equal leak at every node, a body, a
 * DC ground detector, a bus's PTs), never by round-off. The case is the bus duct on a GSU's ungrounded delta: a 138 kV grounded
 * wye feeds a 13.8 kV delta, whose bus pieces are a few µΩ or less (docs/ELECTRICAL_MODEL.md, Solver).
 */
class FloatingIslandTest {
	private static final double LL = 13_800;
	private static final double LN = LL / Math.sqrt(3);
	private static final double PRIMARY = 138_000;
	private static final double[] DEGREES = {0, -120, 120};
	private static final double[] BUS_OHMS = {0, 1e-6, 1e-8, 1e-9};
	private static final int PIECES = 6;

	/** A 138 kV grounded wye (three sources to earth) into three single-phase units, wye on 138 kV, delta on 13.8 kV, and a bus run off each corner. */
	private static final class Delta {
		final PhasorSolver s = new PhasorSolver();
		final int[] end = new int[3];

		Delta(double busOhms) {
			int[] hv = new int[3];
			int[] corner = new int[3];
			for (int k = 0; k < 3; k++) {
				hv[k] = s.node();
				corner[k] = s.node();
				s.source(hv[k], PhasorSolver.GROUND, Complex.polar(PRIMARY / Math.sqrt(3), DEGREES[k]), new Complex(0.05, 0.5));
			}
			for (int k = 0; k < 3; k++) {
				// winding k across corners k and k + 1: 79.7 kV to 13.8 kV, its leakage seen from the 138 kV side
				s.transformer(hv[k], PhasorSolver.GROUND, corner[k], corner[(k + 1) % 3], new Complex(PRIMARY / Math.sqrt(3) / LL, 0), new Complex(0.5, 60));
			}
			for (int k = 0; k < 3; k++) {
				int at = corner[k];
				for (int i = 0; i < PIECES; i++) {
					int next = s.node();
					s.resistor(at, next, busOhms);
					at = next;
				}
				end[k] = at;
			}
		}

		double toEarth(int k) {
			return s.voltage(end[k]).abs();
		}

		double lineToLine(int k) {
			return s.across(end[k], end[(k + 1) % 3]).abs();
		}
	}

	@Test
	void anUngroundedDeltaSitsAtItsLineToNeutralVoltsToEarth() {
		for (double ohms : BUS_OHMS) {
			Delta d = new Delta(ohms);
			assertTrue(d.s.solve());
			for (int k = 0; k < 3; k++) {
				assertEquals(LL, d.lineToLine(k), LL * 1e-3, "L-L, phase " + k + ", bus pieces of " + ohms + " ohms");
				assertEquals(LN, d.toEarth(k), LN * 1e-3, "to earth, phase " + k + ", bus pieces of " + ohms + " ohms");
			}
		}
	}

	/** A ground on one phase of an ungrounded delta: that phase goes to earth and the other two rise to the full line-to-line voltage. */
	@Test
	void aGroundOnAnUngroundedDelta() {
		for (double ohms : BUS_OHMS) {
			for (double fault : new double[] {1e-3, 1, 1_000}) {
				Delta d = new Delta(ohms);
				d.s.resistor(d.end[0], PhasorSolver.GROUND, fault);
				assertTrue(d.s.solve());
				String where = "bus pieces of " + ohms + " ohms, a ground of " + fault + " ohms";
				assertEquals(0, d.toEarth(0), 1.0, "the faulted phase, " + where);
				assertEquals(LL, d.toEarth(1), LL * 1e-3, "phase B, " + where);
				assertEquals(LL, d.toEarth(2), LL * 1e-3, "phase C, " + where);
				assertEquals(LL, d.lineToLine(1), LL * 1e-3, "B to C, " + where);
			}
		}
	}

	/** The potline's DC ground detector: 10 kΩ from each pole to earth holds the poles at ±V/2; a ground on one pole puts the other at V. */
	@Test
	void aDcGroundDetectorHoldsThePolesAtHalfVolts() {
		for (double ohms : new double[] {0, 1e-6, 5e-6, 1e-8}) {
			for (boolean grounded : new boolean[] {false, true}) {
				PhasorSolver s = new PhasorSolver();
				int pos = s.node();
				int neg = s.node();
				s.source(pos, neg, Complex.polar(150, 0), new Complex(1e-6, 0));
				s.resistor(pos, PhasorSolver.GROUND, 10_000);
				s.resistor(neg, PhasorSolver.GROUND, 10_000);
				int p = pos;
				int n = neg;
				for (int i = 0; i < 10; i++) {
					int np = s.node();
					int nn = s.node();
					s.resistor(p, np, ohms);
					s.resistor(n, nn, ohms);
					p = np;
					n = nn;
				}
				s.resistor(p, n, 0.1);   // the cells, 1,500 A
				if (grounded) {
					s.resistor(n, PhasorSolver.GROUND, 0.01);   // a ground wire on the negative bar
				}
				assertTrue(s.solve());
				double volts = s.across(pos, neg).re();
				String where = "bus pieces of " + ohms + " ohms" + (grounded ? ", negative grounded" : "");
				assertEquals(150, volts, 0.5, where);
				if (grounded) {
					assertEquals(volts, s.voltage(pos).re(), 0.5, "the positive pole, " + where);
				} else {
					assertEquals(volts / 2, s.voltage(pos).re(), 1e-3, "the positive pole, " + where);
					assertEquals(-volts / 2, s.voltage(neg).re(), 1e-3, "the negative pole, " + where);
				}
				assertEquals(0, s.voltage(pos).im(), 1e-6, where);
			}
		}
	}

	/** A generator bus's wye-grounded PTs (1 MΩ a phase) reference it to earth at line-to-neutral, also with one of the three unequal. */
	@Test
	void aBusReferencedByItsPts() {
		for (double ohms : BUS_OHMS) {
			Delta d = new Delta(ohms);
			for (int k = 0; k < 3; k++) {
				d.s.resistor(d.end[k], PhasorSolver.GROUND, 1e6);
			}
			assertTrue(d.s.solve());
			for (int k = 0; k < 3; k++) {
				assertEquals(LN, d.toEarth(k), LN * 1e-3, "phase " + k + ", bus pieces of " + ohms + " ohms");
			}
			Delta u = new Delta(ohms);
			u.s.resistor(u.end[0], PhasorSolver.GROUND, 1e6);
			u.s.resistor(u.end[1], PhasorSolver.GROUND, 2e6);   // a PT with half the admittance
			assertTrue(u.s.solve());
			Complex[] expected = unequalTies(u, 1e-6, 0.5e-6);
			for (int k = 0; k < 2; k++) {
				assertEquals(expected[k].abs(), u.toEarth(k), LN * 1e-3, "unequal PTs, phase " + k + ", bus pieces of " + ohms + " ohms");
			}
		}
	}

	/**
	 * One tie on phase A and a tie of half its admittance on phase B: the island's own KCL puts its neutral at -(a + b/2) / 1.5, whatever
	 * the ties' size (the solved line-to-line voltages carry the load they put on the delta). Sweeping their size across the
	 * floating-island threshold must give that answer on both sides of it, so the solve has no step there.
	 */
	@Test
	void continuousAcrossTheThreshold() {
		for (double ohms : new double[] {1e-6, 1e-8}) {
			for (double tie = 0.01; tie < 1e7; tie *= 1.25) {
				Delta d = new Delta(ohms);
				d.s.resistor(d.end[0], PhasorSolver.GROUND, tie);
				d.s.resistor(d.end[1], PhasorSolver.GROUND, 2 * tie);
				assertTrue(d.s.solve());
				Complex[] expected = unequalTies(d, 1 / tie, 0.5 / tie);
				String where = "ties of " + tie + " and " + 2 * tie + " ohms, bus pieces of " + ohms + " ohms";
				for (int k = 0; k < 3; k++) {
					assertEquals(expected[k].abs(), d.toEarth(k), 0.5, "phase " + k + ", " + where);
				}
			}
		}
	}

	/** The solver's leak to ground at every node (PhasorSolver.LEAK): each phase of a Delta has its corner and its bus pieces. */
	private static final double PHASE_LEAK = 1e-12 * (PIECES + 1);

	/**
	 * The voltages to earth of an island tied by {@code ya} on phase A and {@code yb} on phase B (and the leak on all three), from its
	 * solved line-to-line voltages.
	 */
	private static Complex[] unequalTies(Delta d, double ya, double yb) {
		Complex ab = d.s.across(d.end[0], d.end[1]);
		Complex cb = d.s.across(d.end[2], d.end[1]);
		// relative to B: A = ab, B = 0, C = cb; earth current yA (ab + x) + yB x + yC (cb + x) = 0
		double yA = ya + PHASE_LEAK;
		double yB = yb + PHASE_LEAK;
		double yC = PHASE_LEAK;
		Complex x = ab.times(yA).plus(cb.times(yC)).times(-1 / (yA + yB + yC));
		return new Complex[] {ab.plus(x), x, cb.plus(x)};
	}
}
