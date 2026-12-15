package dev.wildcatter.client;

import java.util.function.LongSupplier;

/**
 * The clock the drawn moving parts read (docs/film-clock-and-street-light-plan.md, part 1; Tim, 2026-12-15): rotors, valve stems, a
 * tank's level, the rod banks and a rig's top drive ease and turn on it. Normally it is the wall clock ({@code System.nanoTime()}), as
 * it always was. While a film records it can install its own clock (film60: frames drawn x 1/60 s, so three frames a tick are exactly
 * one tick of game time), and the parts then keep step with the particles and the crane, which follow game ticks, however slowly the
 * take runs. Plain Java: no loader, no Minecraft.
 * <p>
 * The parts only use the time between two readings, so the clock is kept continuous: an installed clock starts where this one stands,
 * and when it is removed the wall clock picks up from where the film's ended (never jumping back).
 */
public final class RenderClock {
	private RenderClock() {
	}

	/** The film's clock: nanoseconds of film time since it was installed; null when no film records. */
	private static volatile LongSupplier film;
	/** Where the film's clock started, on this clock. */
	private static volatile long filmBase;
	/** Added to the wall clock: 0 until a film has run, then what keeps the clock continuous after it. */
	private static volatile long offset;
	/** The source of wall time, replaceable in a unit test. */
	private static LongSupplier wall = System::nanoTime;

	/** Now, in nanoseconds: the wall clock, or the film's while one is installed. */
	public static long nanos() {
		LongSupplier f = film;
		return f != null ? filmBase + f.getAsLong() : wall.getAsLong() + offset;
	}

	/** A film starts: from now on the clock reads {@code elapsedNanos} (film time since this call) on from where it stands. */
	public static synchronized void install(LongSupplier elapsedNanos) {
		long now = nanos();
		film = null;
		filmBase = now;
		film = elapsedNanos;
	}

	/** The film stops: the wall clock again, carried on from where the film's clock ended. */
	public static synchronized void remove() {
		LongSupplier f = film;
		if (f == null) {
			return;
		}
		long end = filmBase + f.getAsLong();
		film = null;
		offset = end - wall.getAsLong();   // the wall clock read on from the film's end
	}

	/** True while a film's clock is installed. */
	public static boolean filming() {
		return film != null;
	}

	/** Unit tests: the wall clock's source (null puts {@code System.nanoTime} back) and no film, no offset. */
	static synchronized void resetForTest(LongSupplier wallClock) {
		wall = wallClock != null ? wallClock : System::nanoTime;
		film = null;
		filmBase = 0;
		offset = 0;
	}
}
