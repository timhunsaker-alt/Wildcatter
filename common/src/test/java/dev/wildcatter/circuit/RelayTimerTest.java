package dev.wildcatter.circuit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wildcatter.Tuning;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Relay timers count only time since the solve that first showed the fault, however long that solve was put off. */
class RelayTimerTest {
	@Test
	void theSolveThatShowsTheFaultCountsNoTime() {
		RelayTimer t = new RelayTimer();
		t.step(false, 0.2);
		t.step(true, 0.6);                              // 0.6 s since the last solve, all of it before the fault was solved
		assertEquals(0, t.seconds());
		assertFalse(t.reached(0.5));
		t.step(true, 0.2);
		t.step(true, 0.2);
		assertFalse(t.reached(0.5));
		assertFalse(t.reaches(0.5, 0.05));
		assertTrue(t.reaches(0.5, 0.1), "the solve 0.5 s after it");
		t.step(true, 0.1);
		assertTrue(t.reached(0.5), "0.2 + 0.2 + 0.1 s, rounding or not");
	}

	@Test
	void itStartsOverWhenTheFaultGoes() {
		RelayTimer t = new RelayTimer();
		t.step(true, 0.2);
		t.step(true, 0.4);
		t.step(false, 0.2);
		assertEquals(0, t.seconds());
		assertFalse(t.reaches(0.1, 5));
		t.step(true, 0.4);
		assertEquals(0, t.seconds(), "the new fault's first solve counts nothing either");
		t.step(true, 0.1);
		t.reset();
		assertFalse(t.reaches(0, 5));
	}

	/** At any tick of the solve cadence, and after a solve put off for up to 2 s, 51N trips no sooner than 0.5 s and one cadence after it at most. */
	@Test
	void groundFaultTripsAfterItsFullDelayWheneverItFalls() {
		for (int fault = 1; fault <= Tuning.SOLVE_INTERVAL; fault++) {
			for (int putOff = 0; putOff <= 40; putOff++) {
				RelayTimer t = new RelayTimer();
				int last = 0;
				int first = fault + putOff;                // the solve that shows the fault
				t.step(false, 0);
				int tick = first;
				while (true) {
					t.step(true, (tick - last) / 20.0);
					last = tick;
					if (t.reached(Tuning.RELAY_51N_SECONDS)) {
						break;
					}
					tick = (tick / Tuning.SOLVE_INTERVAL + 1) * Tuning.SOLVE_INTERVAL;
				}
				double seconds = (tick - first) / 20.0;
				assertTrue(seconds >= Tuning.RELAY_51N_SECONDS - 1e-9 && seconds < Tuning.RELAY_51N_SECONDS + Tuning.SOLVE_INTERVAL / 20.0,
						"fault at tick " + fault + ", put off " + putOff + ": tripped after " + seconds + " s");
			}
		}
	}

	/** The same through a solve pass that runs out of budget: the deferred group is told the whole wait, and the relay counts none of it. */
	@Test
	void aDeferredSolveDoesNotTripAnInverseTimeElement() {
		List<Integer> ticks = new ArrayList<>();
		SolvePass<Long> pass = new SolvePass<>(List.of(1L, 2L), 104, 4, g -> g, Map.of(1L, 100L, 2L, 100L));
		for (long now = 104; !pass.done(); now++) {
			long at = now;
			pass.run(now, 10, () -> 0, (g, n) -> {
				if (g == 2L) {
					ticks.add(n);
				}
			}, g -> g == 2L && at < 140);                  // group 2 is put off for 36 ticks
		}
		assertEquals(List.of(40), ticks, "the deferred group's solve covers the ticks it waited");
		RelaySettings.Element feeder = new RelaySettings.Element();
		BusProtection.TimeElement generator = new BusProtection.TimeElement(true);
		double waited = ticks.get(0) / 20.0;
		double toTrip = RelaySettings.Curve.MI.seconds(20, 0.5);
		assertTrue(toTrip < waited, "long enough to have tripped it: " + toTrip);
		assertFalse(feeder.step(90, 100, RelaySettings.Curve.MI, 0.5, 0.2));
		assertFalse(feeder.step(2000, 100, RelaySettings.Curve.MI, 0.5, waited), "the fault was not there while the solve waited");
		assertEquals(0, feeder.progress());
		assertFalse(feeder.step(2000, 100, RelaySettings.Curve.MI, 0.5, toTrip * 0.9));
		assertTrue(feeder.step(2000, 100, RelaySettings.Curve.MI, 0.5, toTrip * 0.2));
		assertFalse(generator.step(2000, 100, 1, waited));
		assertEquals(0, generator.progress());
	}

	/** The stator trip is coordinated with the feeders' 51s: it counts the same way, and cools the same way. */
	@Test
	void theStatorTripCountsFromTheSolveThatShowsTheFault() {
		StatorHeating stator = new StatorHeating();
		double[] load = {50, 50, 50};
		double[] fault = {590, 590, 590};                 // 5.9 x the 100 A rating
		double toTrip = Tuning.STATOR_I2T_SECONDS / (5.9 * 5.9 - 1);
		assertFalse(stator.step(load, 100, 0.2));
		assertFalse(stator.step(fault, 100, toTrip * 2), "the fault was not there for those seconds");
		assertEquals(0, stator.level());
		assertFalse(stator.step(fault, 100, toTrip * 0.95));
		assertTrue(stator.step(fault, 100, toTrip * 0.1));
		stator.reset();
		assertFalse(stator.step(fault, 100, toTrip * 2));
		assertFalse(stator.step(fault, 100, toTrip * 0.5));
		assertEquals(0.5, stator.level(), 1e-9);
		stator.step(load, 100, Tuning.STATOR_COOL_SECONDS * 0.5);
		assertEquals(0, stator.level(), 1e-9);
	}

	/**
	 * A feeder's relay clears the fault just before the stator would trip, and the next solve is put off: the fault was gone for that time,
	 * so the generator stays on if the load that is left is within its rating. Left a little over it, it trips only once that load's own
	 * heat makes up the rest.
	 */
	@Test
	void aFaultAlreadyClearedDoesNotTripTheStator() {
		double[] fault = {590, 590, 590};                 // 5.9 x the 100 A rating: trips after 1.11 s
		double toTrip = Tuning.STATOR_I2T_SECONDS / (5.9 * 5.9 - 1);
		for (double left : new double[] {0, 0.5, 1.0, 1.1, 1.3}) {
			double[] load = {left * 100, left * 100, left * 100};
			for (int cleared = 1; cleared / 20.0 < toTrip; cleared++) {
				for (int putOff = 1; putOff <= 40; putOff++) {
					StatorHeating stator = new StatorHeating();
					String when = "cleared after " + cleared + " ticks, solved " + putOff + " later, leaving " + left + " x";
					assertFalse(stator.step(fault, 100, 0.2));
					assertFalse(stator.step(fault, 100, cleared / 20.0), when);
					double before = stator.level();
					boolean tripped = stator.step(load, 100, putOff / 20.0);
					if (left > 1) {
						double own = before + (left * left - 1) * putOff / 20.0 / Tuning.STATOR_I2T_SECONDS;
						assertEquals(own, stator.level(), 1e-9, when);
						assertEquals(own >= 1, tripped, when);
					} else {
						assertTrue(stator.level() < before, when + ": it cools");
						assertFalse(tripped, when);
					}
				}
			}
		}
	}

	/** The same for the inverse-time relays behind it, left with a load over their pickup: they run at that load's rate, not the fault's. */
	@Test
	void aFaultAlreadyClearedDoesNotTripABackupRelay() {
		RelaySettings.Element feeder = new RelaySettings.Element();
		BusProtection.TimeElement generator = new BusProtection.TimeElement(true);
		double fast = RelaySettings.Curve.MI.seconds(20, 1);
		double slow = RelaySettings.Curve.MI.seconds(1.5, 1);
		feeder.step(2000, 100, RelaySettings.Curve.MI, 1, 0.2);
		assertFalse(feeder.step(2000, 100, RelaySettings.Curve.MI, 1, fast * 0.9));
		assertFalse(feeder.step(150, 100, RelaySettings.Curve.MI, 1, fast * 0.5), "a device nearer the fault had cleared it");
		assertEquals(0.9 + fast * 0.5 / slow, feeder.progress(), 1e-9);
		fast = BusProtection.veryInverseSeconds(20, 1);
		slow = BusProtection.veryInverseSeconds(1.5, 1);
		generator.step(2000, 100, 1, 0.2);
		assertFalse(generator.step(2000, 100, 1, fast * 0.9));
		assertFalse(generator.step(150, 100, 1, fast * 0.5), "a device nearer the fault had cleared it");
		assertEquals(0.9 + fast * 0.5 / slow, generator.progress(), 1e-9);
	}

	/** A load a little over pickup, then a fault: the time before the fault runs at the load's rate, not the fault's. */
	@Test
	void timeBeforeAChangeRunsAtTheCurrentThatFlowedThen() {
		RelaySettings.Element e = new RelaySettings.Element();
		double slow = RelaySettings.Curve.VI.seconds(1.5, 1);
		double fast = RelaySettings.Curve.VI.seconds(20, 1);
		e.step(150, 100, RelaySettings.Curve.VI, 1, 0.2);
		assertFalse(e.step(2000, 100, RelaySettings.Curve.VI, 1, fast * 1.1), "the fault has only just been solved");
		assertEquals(fast * 1.1 / slow, e.progress(), 1e-9);
		assertTrue(e.step(2000, 100, RelaySettings.Curve.VI, 1, fast));
		e.reset();
		assertFalse(e.step(2000, 100, RelaySettings.Curve.VI, 1, fast * 2), "after a reset it starts over");
	}
}
