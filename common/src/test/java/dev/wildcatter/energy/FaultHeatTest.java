package dev.wildcatter.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The short-circuit withstand (docs/phase4-conductors.md): IEEE 242 / ICEA P-32-382 adiabatic I²t, and where it takes over. */
class FaultHeatTest {
	@Test
	void fiveHundredKcmilXlpCopperWithstandsAbout1Point3E9() {
		// 0.0297 log10(484 / 324) x 500,000² = 1.29 x 10^9 A²s: 5.6 kA for about 41 s
		double w = ConductorSize.MV_500.insulatedWithstand();
		assertEquals(1.294e9, w, 0.005e9);
		assertEquals(41, FaultHeat.secondsToBurn(5632, w), 1);
	}

	@Test
	void twelveAwgThwnAndBareAcsr() {
		assertEquals(1.195e5, ConductorSize.AWG_12.insulatedWithstand(), 0.005e5);   // 75 C to 150 C
		assertEquals(Math.pow(0.0862 * 211_600, 2), ConductorSize.ACSR_PENGUIN.bareWithstand(), 1);
		assertEquals(0, ConductorSize.BUSWAY_800.insulatedWithstand());
		assertEquals(0, ConductorSize.BUS_DUCT_1200.insulatedWithstand());
		assertEquals(0, ConductorSize.AWG_12.bareWithstand());
	}

	@Test
	void theSplitIsAMotorsLockedRotorMultiple() {
		assertFalse(FaultHeat.isFault(6.0), "a motor's start is an overload, not a fault");
		assertTrue(FaultHeat.isFault(6.01));
	}

	@Test
	void aFaultAddsUpAndBurnsAtItsWithstandAndCoolsAfter() {
		double w = ConductorSize.MV_500.insulatedWithstand();
		FaultHeat f = new FaultHeat();
		double amps = 5632;
		double ratio = amps / ConductorSize.MV_500.amps();
		for (int i = 0; i < 5; i++) {
			assertFalse(f.step(amps, ratio, w, 0.2), "a second of a 5.6 kA fault leaves it whole");
		}
		double after = f.used();
		f.step(0, 0, w, 120);
		assertEquals(after / Math.E, f.used(), after * 0.01, "it cools on the 120 s time constant");
		boolean burnt = false;
		for (int i = 0; i < 300 && !burnt; i++) {
			burnt = f.step(amps, ratio, w, 0.2);
		}
		assertTrue(burnt, "held on, it burns at its withstand");
	}

	@Test
	void anOverloadDoesNotCount() {
		FaultHeat f = new FaultHeat();
		assertFalse(f.step(900, 2.0, ConductorSize.MV_500.insulatedWithstand(), 1000));
		assertEquals(0, f.used());
	}
}
