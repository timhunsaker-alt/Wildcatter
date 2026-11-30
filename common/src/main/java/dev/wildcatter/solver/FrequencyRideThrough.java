package dev.wildcatter.solver;

/**
 * A generator's over-frequency protection (81O), set to IEEE 1547-2018's default over-frequency trip settings for a distributed
 * generator (Table 19/20, Categories I-III; Tim, 2026-11-30): OF1, at or above 61.2 Hz for 300 s; OF2, at or above 62.0 Hz for
 * 0.16 s. Each stage's timer runs while the frequency is at or above its setting and resets below it, as a definite-time relay does.
 * Why this standard: the sets and plants here (0.5 to a few MW) are distributed generators on a distribution or plant system, which is
 * what 1547 is written for; NERC PRC-024's curve (instant at 61.8 Hz) is for bulk-system units, and a governor's 4 % droop alone takes
 * a set past 61.8 Hz when it throws off most of its load, before secondary control pulls it back. A 50 Hz island uses the same
 * settings scaled to 50 Hz (51.0 Hz for 300 s, 51.67 Hz for 0.16 s).
 */
public final class FrequencyRideThrough {
	public static final double OF1_HZ = 61.2, OF1_SECONDS = 300.0, OF2_HZ = 62.0, OF2_SECONDS = 0.16;
	private final double nominal;
	private double of1, of2;

	public FrequencyRideThrough(double nominal) {
		this.nominal = nominal;
	}

	/** Seconds a unit stays on line held at {@code hertz} on a {@code nominal} island: 0.16 at OF2, 300 at OF1, infinity below. */
	public static double allowedSeconds(double hertz, double nominal) {
		double f = hertz * 60.0 / nominal;
		return f >= OF2_HZ ? OF2_SECONDS : f >= OF1_HZ ? OF1_SECONDS : Double.POSITIVE_INFINITY;
	}

	/** One step of {@code dt} seconds at {@code hertz}; true once either stage trips. */
	public boolean step(double dt, double hertz) {
		double f = hertz * 60.0 / nominal;
		of1 = f >= OF1_HZ ? of1 + dt : 0;
		of2 = f >= OF2_HZ ? of2 + dt : 0;
		return of1 >= OF1_SECONDS || of2 >= OF2_SECONDS;
	}
}
