package dev.wildcatter.circuit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wildcatter.Tuning;
import dev.wildcatter.solver.FrequencyIsland;
import org.junit.jupiter.api.Test;

/**
 * The land rig's power management against a 500 kW diesel set (the client test's landRig): it must hold the island up whether the
 * group is solved every interval or, under load, only every few intervals (2026-12-06: with 15 % shed a solve the set tripped on
 * under-frequency when the solves came 0.6 s apart).
 */
class DriveLoadLimitTest {
	private static final double NOMINAL = 60.0;
	private static final double LOW_HERTZ = 57.0;      // ElectricalStandard.NORTH_AMERICAN.generatorLowHertz()
	private static final double RATED = 500_000;
	private static final double DEMAND = 1_900_000;    // the rig drilling flat out: far more than the set
	private static final double OTHER = 10_000;        // the rest of the island

	/** The longest time the island stayed under the generators' low limit in {@code seconds}, solved every {@code ticks}. */
	private static double longestUnderLimit(int ticks, double seconds) {
		FrequencyIsland island = new FrequencyIsland(NOMINAL, Tuning.GOVERNOR_DROOP, Tuning.AGC_SECONDS);
		double dt = ticks / 20.0;
		double limit = 0;
		double under = 0;
		double longest = 0;
		for (double t = 0; t < seconds; t += dt) {
			double load = DEMAND * limit + OTHER;
			limit = DriveLoad.nextLimit(limit, island.hertz(), NOMINAL, Tuning.LAND_RIG_FREQUENCY_FLOOR, dt);
			island.step(dt, RATED, Tuning.INERTIA_GENSET, load);
			under = island.hertz() < LOW_HERTZ ? under + dt : 0;
			longest = Math.max(longest, under);
		}
		return longest;
	}

	@Test
	void holdsTheIslandUpAtEverySolveRate() {
		for (int ticks : new int[] {Tuning.SOLVE_INTERVAL, 8, 12, 16, 20, 40, 60}) {
			double under = longestUnderLimit(ticks, 180);
			assertTrue(under < Tuning.GENERATOR_TRIP_SECONDS,
					"solved every " + ticks + " ticks, the island should never stay under " + LOW_HERTZ + " Hz for " + Tuning.GENERATOR_TRIP_SECONDS + " s: " + under + " s");
		}
	}

	@Test
	void unchangedAtTheNormalInterval() {
		double dt = Tuning.SOLVE_INTERVAL / 20.0;
		double floor = NOMINAL * Tuning.LAND_RIG_FREQUENCY_FLOOR;
		assertEquals(0.5 * 0.85 - 0.02, DriveLoad.nextLimit(0.5, floor - 0.1, NOMINAL, Tuning.LAND_RIG_FREQUENCY_FLOOR, dt), 1e-12);
		assertEquals(0.5 + 0.1 * dt, DriveLoad.nextLimit(0.5, NOMINAL, NOMINAL, Tuning.LAND_RIG_FREQUENCY_FLOOR, dt), 1e-12);
		assertEquals(0.5, DriveLoad.nextLimit(0.5, floor + 0.05, NOMINAL, Tuning.LAND_RIG_FREQUENCY_FLOOR, dt), 1e-12);
	}

	@Test
	void shedsByTimeNotBySolves() {
		double floor = NOMINAL * Tuning.LAND_RIG_FREQUENCY_FLOOR;
		double dt = Tuning.SOLVE_INTERVAL / 20.0;
		double three = 0.8;
		for (int k = 0; k < 3; k++) {
			three = DriveLoad.nextLimit(three, floor - 0.1, NOMINAL, Tuning.LAND_RIG_FREQUENCY_FLOOR, dt);
		}
		assertEquals(three, DriveLoad.nextLimit(0.8, floor - 0.1, NOMINAL, Tuning.LAND_RIG_FREQUENCY_FLOOR, 3 * dt), 0.02,
				"one solve after three intervals should shed about what three solves do");
	}
}
