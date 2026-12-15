package dev.wildcatter.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wildcatter.kinetic.Spin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Part 1 of docs/film-clock-and-street-light-plan.md: rotors turn on {@link RenderClock}, which a film can drive. */
class RenderClockTest {
	private static final long FRAME = 1_000_000_000L / 60;
	private long wall = 5_000_000_000L;
	private long frames;

	@AfterEach
	void reset() {
		RenderClock.resetForTest(null);
	}

	/** Drives a spin over {@code seconds} of the clock in 1/60 s frames; returns the degrees it turned (unwrapped). */
	private static double turn(Spin spin, float divisor, int frameCount, java.util.function.LongSupplier now, Runnable step) {
		double total = 0;
		float last = spin.angle(now.getAsLong(), divisor);
		for (int k = 0; k < frameCount; k++) {
			step.run();
			float a = spin.angle(now.getAsLong(), divisor);
			total += ((a - last) % 360 + 360) % 360;
			last = a;
		}
		return total;
	}

	@Test
	void spinTurnsRpmOver60TurnsASecondOfAFakeClock() {
		RenderClock.resetForTest(() -> wall);
		Spin spin = new Spin();
		spin.setRpm(9.0F);   // the pumpjack, at its real speed (divisor 1)
		double degrees = turn(spin, 1.0F, 600, RenderClock::nanos, () -> wall += FRAME);   // 10 s of the clock
		assertEquals(9.0 / 60.0 * 10 * 360, degrees, 0.5, "9 rpm is 0.15 turns a second: 1.5 turns in 10 s");
	}

	@Test
	void aFilmClockDrivesTheSpinWhateverTheWallClockDoes() {
		RenderClock.resetForTest(() -> wall);
		RenderClock.install(() -> frames * FRAME);
		assertTrue(RenderClock.filming());
		Spin spin = new Spin();
		spin.setRpm(9.0F);
		// a slow take: each film frame takes 0.1 s of the wall clock; one stroke (1/9 min) is 400 frames of film
		double degrees = turn(spin, 1.0F, 400, RenderClock::nanos, () -> {
			frames++;
			wall += 100_000_000L;
		});
		assertEquals(360.0, degrees, 0.5, "one stroke at 9 SPM is 400 film frames, however slow the take");
	}

	@Test
	void theClockStaysContinuousAcrossAFilm() {
		RenderClock.resetForTest(() -> wall);
		long before = RenderClock.nanos();
		assertEquals(wall, before, "no film: the wall clock");
		RenderClock.install(() -> frames * FRAME);
		assertEquals(before, RenderClock.nanos(), "the film's clock starts where the wall clock stood");
		frames = 60;
		wall += 10_000_000_000L;   // ten seconds of wall clock, one of film
		long filmEnd = RenderClock.nanos();
		assertEquals(before + 60 * FRAME, filmEnd);
		RenderClock.remove();
		assertFalse(RenderClock.filming());
		assertEquals(filmEnd, RenderClock.nanos(), "the wall clock picks up where the film's ended");
		wall += 1_000_000L;
		assertEquals(filmEnd + 1_000_000L, RenderClock.nanos(), "then runs at the wall clock's pace");
	}
}
