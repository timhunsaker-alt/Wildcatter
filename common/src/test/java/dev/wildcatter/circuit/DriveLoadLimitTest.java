package dev.wildcatter.circuit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wildcatter.Tuning;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.solver.FrequencyIsland;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * The land rig's power management against a 500 kW diesel set (the client test's landRig): it must hold the island up whether the
 * group is solved every interval or, under load, only every few intervals (2026-12-06: with 15 % shed a solve the set tripped on
 * under-frequency when the solves came 0.6 s apart). And when the rig wants more power, its drives carry on at the power they had
 * and climb from there (2026-12-17: the share of the demand stayed, so the load jumped with the demand and the set tripped).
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

	/** The drives on a 4.16 kV line whose island is one set of {@code rated} watts: what they draw moves the frequency they see. */
	private static final class OnASet {
		private static final BlockPos SOURCE = new BlockPos(0, 0, 0);
		private static final BlockPos HOUSE = new BlockPos(1, 0, 0);
		final DriveLoad load = new DriveLoad(Voltage.MEDIUM);
		final ThreePhaseSource source = new ThreePhaseSource();
		final FrequencyIsland island = new FrequencyIsland(NOMINAL, Tuning.GOVERNOR_DROOP, Tuning.AGC_SECONDS);
		final double rated;
		double lowest = NOMINAL;
		double most = 0;

		OnASet(double rated) {
			this.rated = rated;
		}

		/** One solve, as the game does it: the circuit at the island's frequency, then the island moved by what the drives drew. */
		void solve() {
			Circuit circuit = new Circuit();
			circuit.setHertz(island.hertz());
			source.build(circuit, SOURCE, Voltage.MEDIUM, Voltage.MEDIUM.nominal(), 0.01);
			load.build(circuit, HOUSE, List.of(Direction.WEST));
			assertTrue(circuit.solve());
			load.apply(circuit, Tuning.SOLVE_INTERVAL);
			island.step(Tuning.SOLVE_INTERVAL / 20.0, rated, Tuning.INERTIA_GENSET, load.watts() + OTHER);
			lowest = Math.min(lowest, island.hertz());
			most = Math.max(most, load.watts());
		}

		void run(double seconds) {
			for (double t = 0; t < seconds; t += Tuning.SOLVE_INTERVAL / 20.0) {
				solve();
			}
		}
	}

	/**
	 * The rig wanting {@code from} for two minutes, then {@code to} for another, on {@code rated} watts of sets: what it drew just before
	 * and just after the step. {@code lowest} and {@code most} count from the step.
	 */
	private static OnASet step(double rated, double from, double to, boolean keepingPower, double[] before, double[] after) {
		OnASet rig = new OnASet(rated);
		rig.load.setDemand(from);
		rig.run(120);
		before[0] = rig.load.watts();
		if (keepingPower) {
			rig.load.setDemandKeepingPower(to);
		} else {
			rig.load.setDemand(to);
		}
		rig.lowest = NOMINAL;
		rig.most = 0;
		rig.solve();
		after[0] = rig.load.watts();
		rig.run(60);
		return rig;
	}

	private static final double IDLE = Tuning.LAND_RIG_IDLE_WATTS;
	private static final double CONNECTION = Tuning.LAND_RIG_CONNECTION_WATTS;
	private static final double DRILLING = Tuning.LAND_RIG_DRILL_WATTS;
	/** What one solve's pick-up adds, 10 % a second of the demand. */
	private static final double ONE_PICK_UP = 0.1 * DRILLING * Tuning.SOLVE_INTERVAL / 20.0;
	/** Sets enough for the rig at full power many times over: the frequency hardly moves. */
	private static final double PLENTY = 100_000_000;

	@Test
	void theRigCarriesOnAtThePowerItHadWhenItWantsMore() {
		double[] before = new double[1];
		double[] after = new double[1];
		for (double from : new double[] {IDLE, CONNECTION}) {
			OnASet rig = step(RATED, from, DRILLING, true, before, after);
			assertTrue(before[0] > 0.5 * Math.min(from, RATED), "it should be drawing before the step from " + from + " W: " + before[0]);
			assertTrue(Math.abs(after[0] - before[0]) <= ONE_PICK_UP, "from " + from + " W wanted it should carry on at the power it had: " + before[0] + " then " + after[0]);
			assertTrue(rig.lowest > LOW_HERTZ, "from " + from + " W wanted the set should stay over " + LOW_HERTZ + " Hz: " + rig.lowest);
			assertTrue(rig.most > before[0] + 2 * ONE_PICK_UP, "and it should climb from there: " + before[0] + ", at most " + rig.most);
		}
	}

	@Test
	void aLoadThatOnlySetsItsDemandStepsWithIt() {   // the crane, the header house, the converter and the rectifiers: as before
		double[] before = new double[1];
		double[] after = new double[1];
		for (double from : new double[] {IDLE, CONNECTION}) {
			OnASet drives = step(RATED, from, DRILLING, false, before, after);
			assertEquals(DRILLING / from, after[0] / before[0], 0.1 * DRILLING / from, "its share should stay, so the power steps with the demand: " + before[0] + " then " + after[0]);
			assertTrue(drives.lowest < LOW_HERTZ, "the step that tripped the rig's set: " + drives.lowest + " Hz");
		}
	}

	@Test
	void theRigKeepsItsPowerWhenItWantsLessUpToTheWholeOfIt() {
		double[] before = new double[1];
		double[] after = new double[1];
		step(RATED, DRILLING, CONNECTION, true, before, after);   // a stand drilled: the set gives less than either wants
		assertTrue(before[0] < CONNECTION, "the set should be what limits it: " + before[0]);
		assertTrue(Math.abs(after[0] - before[0]) <= ONE_PICK_UP, "into a connection it should keep the power it had: " + before[0] + " then " + after[0]);
		step(RATED, DRILLING, IDLE, true, before, after);         // drilling stopped: never more than the rig wants
		assertTrue(before[0] > IDLE, "drilling it should draw more than idling: " + before[0]);
		assertEquals(IDLE, after[0], 0.02 * IDLE, "stopped it should draw the whole of its idle load and no more");
	}

	@Test
	void fullShareIsTheCapOnAPlantWithPowerToSpare() {
		OnASet rig = new OnASet(PLENTY);
		rig.load.setDemandKeepingPower(DRILLING);
		rig.run(15);
		assertEquals(DRILLING, rig.load.watts(), 0.02 * DRILLING, "all it wants");
		rig.load.setDemandKeepingPower(CONNECTION);
		rig.run(1);
		assertEquals(CONNECTION, rig.load.watts(), 0.02 * CONNECTION, "a connection's whole load and no more");
		rig.load.setDemandKeepingPower(DRILLING);
		rig.solve();
		assertEquals(CONNECTION, rig.load.watts(), 0.02 * CONNECTION, "it carries on from there");
		rig.run(5);
		assertTrue(rig.load.limited(), "and climbs 10 % a second: 5.5 s to full power");
		rig.run(1);
		assertEquals(DRILLING, rig.load.watts(), 0.02 * DRILLING, "back at full power");
	}

	@Test
	void fromNoDemandTheShareStaysAsBefore() {
		OnASet keeping = new OnASet(PLENTY);
		OnASet plain = new OnASet(PLENTY);
		for (OnASet rig : List.of(keeping, plain)) {
			rig.load.setDemandKeepingPower(0);
			rig.run(15);   // the limit climbs with nothing to draw
			assertEquals(0, rig.load.watts(), 1e-9);
		}
		keeping.load.setDemandKeepingPower(DRILLING);
		plain.load.setDemand(DRILLING);
		keeping.solve();
		plain.solve();
		assertEquals(plain.load.watts(), keeping.load.watts(), 1e-6);
		assertEquals(DRILLING, keeping.load.watts(), 0.02 * DRILLING, "no power to carry on at: it takes its demand at once, as it always did");
	}
}
