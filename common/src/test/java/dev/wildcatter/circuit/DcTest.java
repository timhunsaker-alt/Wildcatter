package dev.wildcatter.circuit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wildcatter.Tuning;
import dev.wildcatter.energy.Voltage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * The DC tier (docs/multiblocks/dc-bus.md) on a bare circuit: a 4.16 kV source, a rectifier's {@link DcSupply}, and fluorine cells
 * in series on its poles. Each step is one solve 4 ticks apart, as in the game.
 */
class DcTest {
	private static final BlockPos SOURCE = new BlockPos(0, 0, 0);
	private static final BlockPos RECTIFIER = new BlockPos(1, 0, 0);
	private static final double SIX_KA = 6000;

	/** What the circuit holds on the DC side. */
	private enum Load { CELLS, SHORT, OPEN }

	private static DcCell f2(int cells) {
		return new DcCell(cells, Tuning.F2_CELL_BACK_EMF, Tuning.F2_CELL_VOLTS, Tuning.F2_CELL_KA * 1000);
	}

	/** Runs the rectifier {@code seconds} on {@code load}; {@code faultMinus} grounds its - pole. */
	private static void run(DcSupply dc, DcCell cells, Load load, boolean faultMinus, double seconds) {
		run(dc, cells, load, faultMinus, seconds, SIX_KA);
	}

	private static void run(DcSupply dc, DcCell cells, Load load, boolean faultMinus, double seconds, double setpoint) {
		run(dc, cells, load, faultMinus, seconds, setpoint, null);
	}

	/** As above; {@code each} sees the rectifier after every solve. Like CircuitManager, a solve whose protection pass acts is solved again (up to 4 tries). */
	private static void run(DcSupply dc, DcCell cells, Load load, boolean faultMinus, double seconds, double setpoint, Runnable each) {
		ThreePhaseSource source = new ThreePhaseSource();
		for (double t = 0; t < seconds; t += 0.2) {
			Circuit circuit = null;
			for (int attempt = 0; attempt < 4; attempt++) {
				circuit = new Circuit();
				source.build(circuit, SOURCE, Voltage.MEDIUM, Voltage.MEDIUM.nominal(), 0.05);
				dc.build(circuit, RECTIFIER, java.util.List.of(Direction.WEST), true);
				cells.build(circuit, dc.plus(), dc.minus(), load == Load.CELLS);
				switch (load) {
					case CELLS -> { }
					case SHORT -> circuit.resistor(dc.plus(), dc.minus(), 1e-5);
					case OPEN -> { }
				}
				if (faultMinus) {
					circuit.resistor(dc.minus(), 0, Tuning.SHORT_CONTACT_OHMS);
				}
				assertTrue(circuit.solve());
				if (!dc.limit(circuit, setpoint, true)) {
					break;
				}
			}
			dc.apply(circuit, 4, setpoint, true);
			cells.apply(circuit, dc.plus(), dc.minus());
			if (each != null) {
				each.run();
			}
		}
	}

	@Test
	void itHoldsItsSetpointWhateverTheCellsInSeries() {
		for (int n : new int[] {1, 4, 12}) {
			DcSupply dc = new DcSupply(Voltage.MEDIUM);
			DcCell cells = f2(n);
			run(dc, cells, Load.CELLS, false, 60);
			assertEquals(SIX_KA, cells.amps(), SIX_KA * 0.01, n + " cells: 6 kA");
			assertEquals(n * Tuning.F2_CELL_VOLTS, cells.volts(), 0.05 * n, n + " cells: 9 V each");
			assertEquals(1.0, cells.share(), 0.01);
			assertTrue(dc.tripped().isEmpty(), "no trip while it climbs: " + dc.tripped());
		}
	}

	@Test
	void itStopsAtOneHundredFiftyVolts() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(20);   // 20 x 9 V = 180 V wanted
		run(dc, cells, Load.CELLS, false, 60);
		assertEquals(Tuning.RECTIFIER_MAX_DC_VOLTS, dc.emf(), 1e-6);
		assertTrue(cells.amps() < SIX_KA * 0.8, "short of its setpoint: " + cells.amps());
	}

	@Test
	void theDetectorSplitsThePolesAndNamesAFault() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(12);
		run(dc, cells, Load.CELLS, false, 40);
		assertEquals("", dc.groundFault());
		assertEquals(dc.volts() / 2, dc.plusToEarth(), 1.0, "+ at half the line voltage");
		run(dc, cells, Load.CELLS, true, 1);
		assertEquals("-", dc.groundFault());
		assertEquals(dc.volts(), dc.plusToEarth(), 1.0, "+ at the full line voltage with - at earth");
		assertTrue(dc.tripped().isEmpty(), "a ground fault alarms but does not trip");
	}

	@Test
	void openCircuitRisesToItsMaximum() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		run(dc, f2(1), Load.OPEN, false, 20);
		assertEquals(Tuning.RECTIFIER_MAX_DC_VOLTS, dc.volts(), 0.5);
	}

	@Test
	void aCellClosingOntoTheOpenCircuitVoltageDoesNotTripIt() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = new DcCell(Tuning.CA_CELLS, Tuning.CA_CELL_BACK_EMF, Tuning.CA_CELL_VOLTS, Tuning.CA_CELL_KA * 1000);
		run(dc, cells, Load.OPEN, false, 20);   // idle: up at 150 V
		run(dc, cells, Load.CELLS, false, 20);  // the 18.6 V cells close onto it
		assertTrue(dc.tripped().isEmpty(), "an inrush into cells is not a short: " + dc.tripped());
		assertEquals(SIX_KA, cells.amps(), SIX_KA * 0.01, "pulled back to its setpoint");
	}

	@Test
	void aShortTripsIt() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(12);
		run(dc, cells, Load.CELLS, false, 40);
		run(dc, cells, Load.SHORT, false, 1);
		assertTrue(dc.tripped().startsWith("DC overcurrent"), "tripped: " + dc.tripped());
		run(dc, cells, Load.CELLS, false, 1);
		assertEquals(0, cells.amps(), 1e-6, "it stays off until reset");
		dc.reset();
		run(dc, cells, Load.CELLS, false, 40);
		assertEquals(SIX_KA, cells.amps(), SIX_KA * 0.01, "back at 6 kA after a reset");
	}

	/** Its AC side takes its DC watts over its 97 % efficiency, once it has settled (the chlor-alkali room's rectifier read 1.0, 2026-12-05). */
	@Test
	void itsAcSideTakesItsDcWattsOverItsEfficiency() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(12);
		run(dc, cells, Load.CELLS, false, 60);
		double dcWatts = dc.volts() * dc.amps();
		assertEquals(SIX_KA, dc.amps(), SIX_KA * 0.01);
		assertEquals(dcWatts / Tuning.RECTIFIER_EFFICIENCY, dc.ac().watts(), dcWatts * 0.01, "AC " + dc.ac().describe() + " for DC " + dcWatts);
		assertTrue(!dc.ac().limited(), "a rectifier has no power management to hold it back: " + dc.ac().describe());
	}

	/** While it climbs, its AC side keeps up with its DC side: never half of it, as the drives' 10 %-a-second pickup held it (bfs08). */
	@Test
	void itsAcSideKeepsUpWhileItClimbs() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(12);
		double[] worst = {0};
		run(dc, cells, Load.CELLS, false, 30, SIX_KA, () -> {
			double dcWatts = dc.volts() * dc.amps();
			if (dcWatts > 50_000) {
				worst[0] = Math.max(worst[0], Math.abs(dc.ac().watts() * Tuning.RECTIFIER_EFFICIENCY / dcWatts - 1));
			}
		});
		assertTrue(worst[0] < 0.15, "AC within 15 % of DC / 0.97 on every solve of the climb: worst " + worst[0]);
	}

	/**
	 * A load closing onto its open-circuit voltage (bfs08: a burned bar replaced, the room at 48 kA and the AC at 13 MW for 2.2 MW of DC):
	 * its current limit holds it within the solve, and its soft start ramps it up to its setpoint over 10 s (no step); its AC side never takes
	 * more than its DC side can.
	 */
	@Test
	void aLoadClosingOntoItsOpenCircuitVoltageIsHeldAtItsSetpoint() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(12);
		run(dc, cells, Load.CELLS, false, 60);
		double rated = dc.volts() * dc.amps();
		run(dc, cells, Load.OPEN, false, 20);
		assertEquals(Tuning.RECTIFIER_MAX_DC_VOLTS, dc.volts(), 0.5, "open: up at its maximum");
		double[] most = {0, 0};
		run(dc, cells, Load.CELLS, false, 1, SIX_KA, () -> most[0] = Math.max(most[0], dc.amps()));
		assertTrue(most[0] < SIX_KA * 0.25, "a second after closing it is still ramping, not stepped to its setpoint: " + most[0]);
		run(dc, cells, Load.CELLS, false, 15, SIX_KA, () -> {
			most[0] = Math.max(most[0], dc.amps());
			most[1] = Math.max(most[1], dc.ac().watts());
		});
		assertTrue(most[0] < SIX_KA * Tuning.RECTIFIER_OVERCURRENT, "never past 1.25 x its setpoint: " + most[0]);
		assertTrue(most[1] < rated / Tuning.RECTIFIER_EFFICIENCY * 1.15, "AC never past its DC: " + most[1] + " W for " + rated + " W of DC");
		assertEquals(SIX_KA, cells.amps(), SIX_KA * 0.01, "at its setpoint");
		assertTrue(dc.tripped().isEmpty(), dc.tripped());
	}

	/**
	 * A cell that idles between batches (zirconium: a magnesium cell waiting on MgCl2 opens its circuit for a solve or a second) picks
	 * up near where it was: its soft start holds while the run is open, it does not start again from nothing.
	 */
	@Test
	void aCellIdleForAMomentPicksUpWhereItWas() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(12);
		run(dc, cells, Load.CELLS, false, 60);
		for (int batch = 0; batch < 10; batch++) {
			run(dc, cells, Load.OPEN, false, 1);
			run(dc, cells, Load.CELLS, false, 1);
		}
		assertTrue(cells.amps() > SIX_KA * 0.75, "a cell idle a second at a time still runs near its setpoint: " + cells.amps());
		for (int solve = 0; solve < 100; solve++) {   // on and off from solve to solve, as a magnesium cell on a slow MgCl2 feed
			run(dc, cells, solve % 2 == 0 ? Load.OPEN : Load.CELLS, false, 0.2);
		}
		assertTrue(cells.amps() > SIX_KA * 0.75, "a cell on and off from solve to solve still runs near its setpoint: " + cells.amps());
		assertTrue(dc.tripped().isEmpty(), dc.tripped());
	}

	/** A copper tankhouse on it (dc-bus.md, 2026-11-22): 72 cells at 0.30 V hold 20.5 kA at about 21.6 V, 443 kW, under its 2.4 MW. */
	@Test
	void itCarriesACopperTankhousesTwentyKiloamps() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = new DcCell(72, 0.05, 0.30, 20_500);
		run(dc, cells, Load.CELLS, false, 60, 20_500);
		assertEquals(20_500, cells.amps(), 20_500 * 0.01);
		assertEquals(21.6, cells.volts(), 0.5);
		assertTrue(dc.tripped().isEmpty(), "no trip: " + dc.tripped());
	}

	/** Above 16 kA its volts are held under its transformer's 2.4 MW: 96 V at 25 kA. */
	@Test
	void aboveSixteenKiloampsItsVoltsAreHeldUnderItsPower() {
		DcSupply dc = new DcSupply(Voltage.MEDIUM);
		DcCell cells = f2(20);   // 180 V wanted
		run(dc, cells, Load.CELLS, false, 60, 25_000);
		assertEquals(Tuning.RECTIFIER_MAX_DC_WATTS / 25_000, dc.emf(), 1e-6);
	}
}
