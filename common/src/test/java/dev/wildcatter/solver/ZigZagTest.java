package dev.wildcatter.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wildcatter.Tuning;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.ZigZag;
import dev.wildcatter.energy.ElectricalStandard;
import dev.wildcatter.energy.Voltage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The zig-zag grounding bank (Phase 24c, docs/phase24c-build-plan.md), built from three 1:1 transformers and a neutral resistor
 * (circuit/ZigZag): on an ungrounded supply (a wye whose star point floats) it carries no neutral current while the phases are
 * balanced and holds each phase at its line-to-neutral volts to earth; a ground on one phase drives 3 I0 = 3 V_LN / (3 R + Z0) through
 * its resistor, an equal third of it up each leg.
 */
class ZigZagTest {
	@AfterEach
	void restore() {
		ElectricalStandard.setActive(ElectricalStandard.NORTH_AMERICAN);
	}

	/** A floating three-phase supply at the MEDIUM tier with the bank on its phases. */
	private static final class Bus {
		final Circuit c = new Circuit();
		final int[] phase = new int[3];
		final double vln = Voltage.MEDIUM.nominal();
		final double ohms = vln / Tuning.GROUNDING_BANK_AMPS;
		final double z0 = Tuning.ZIGZAG_Z0_SHARE * ohms;
		final ZigZag bank;

		Bus() {
			int star = c.node();   // not grounded: an ungrounded delta's equivalent
			double[] degrees = {0, -120, 120};
			for (int k = 0; k < 3; k++) {
				phase[k] = c.node();
				c.source(phase[k], star, vln, degrees[k]);
			}
			bank = ZigZag.build(c, phase, ohms, z0, Tuning.ZIGZAG_EXCITING_SHARE * ohms, true);
		}

		/** The textbook fault current, its Z0 as built: mostly reactance, |Z0| = z0. */
		double expected(double faultOhms) {
			double xr = Tuning.TRANSFORMER_X_OVER_R;
			double x = z0 * xr / Math.sqrt(1 + xr * xr);
			Complex total = new Complex(3 * ohms + 3 * faultOhms + x / xr, x);
			return 3 * vln / total.abs();
		}
	}

	@Test
	void balancedPhasesDriveNoNeutralCurrent() {
		Bus b = new Bus();
		assertTrue(b.c.solve());
		assertEquals(0, b.bank.neutralAmps(b.c), 1e-3, "balanced: no current in the neutral");
		for (int k = 0; k < 3; k++) {
			assertEquals(b.vln, b.c.voltagePhasor(b.phase[k]).abs(), b.vln * 1e-3, "each phase at its line-to-neutral volts to earth, phase " + k);
		}
	}

	@Test
	void aGroundDrivesThreeI0ThroughTheResistor() {
		for (double fault : new double[] {1e-3, 0.02, 1.0}) {
			Bus b = new Bus();
			int f = b.c.earth(b.phase[0], fault);
			assertTrue(b.c.solve());
			double neutral = b.bank.neutralAmps(b.c);
			assertEquals(b.expected(fault), neutral, b.expected(fault) * 2e-3, "3 I0 = 3 V_LN / (3 R + Z0 + 3 R_fault), fault " + fault + " ohm");
			assertEquals(neutral, b.c.current(f), neutral * 2e-3, "the ground carries what the neutral does");
		}
	}

	@Test
	void fourHundredAmpsAt416AndAt33Kv() {
		for (ElectricalStandard standard : ElectricalStandard.values()) {
			ElectricalStandard.setActive(standard);
			Bus b = new Bus();
			b.c.earth(b.phase[1], 1e-3);
			assertTrue(b.c.solve());
			double neutral = b.bank.neutralAmps(b.c);
			assertEquals(Tuning.GROUNDING_BANK_AMPS, neutral, Tuning.GROUNDING_BANK_AMPS * 0.01, standard + ": a bolted ground lets about 400 A through");
		}
		ElectricalStandard.setActive(ElectricalStandard.NORTH_AMERICAN);
		assertEquals(6.0, Voltage.MEDIUM.nominal() / Tuning.GROUNDING_BANK_AMPS, 0.01, "4.16 kV: a 6.0 ohm resistor");
		ElectricalStandard.setActive(ElectricalStandard.IEC);
		assertEquals(4.76, Voltage.MEDIUM.nominal() / Tuning.GROUNDING_BANK_AMPS, 0.01, "3.3 kV: a 4.76 ohm resistor");
	}

	@Test
	void anOpenResistorLetsTheBusFloat() {
		Bus b = new Bus();
		ZigZag open = ZigZag.build(new Circuit(), new int[] {1, 2, 3}, 1, 1, 1000, false);
		assertEquals(-1, open.resistor);
		Circuit c = new Circuit();
		int star = c.node();
		int[] phase = new int[3];
		double[] degrees = {0, -120, 120};
		for (int k = 0; k < 3; k++) {
			phase[k] = c.node();
			c.source(phase[k], star, b.vln, degrees[k]);
		}
		ZigZag.build(c, phase, b.ohms, b.z0, Tuning.ZIGZAG_EXCITING_SHARE * b.ohms, false);
		c.earth(phase[0], 1e-3);
		assertTrue(c.solve());
		assertEquals(0, c.voltagePhasor(phase[0]).abs(), 1.0, "the faulted phase at earth");
		assertEquals(Voltage.MEDIUM.lineToLine(), c.voltagePhasor(phase[1]).abs(), Voltage.MEDIUM.lineToLine() * 1e-3, "an open neutral: B at the full line-to-line volts");
	}
}
