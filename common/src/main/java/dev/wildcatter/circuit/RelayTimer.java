package dev.wildcatter.circuit;

/**
 * A relay's time delay (51N's definite time, 50's operate time, 62BF): it runs while its condition holds, from the solve that first
 * shows it. The seconds a solve is given are those since the last one, and the circuit may have changed at any moment in them: a fault
 * placed between two solves, or before a solve the tick budget put off, must not be timed from before it began, nor one a breaker has
 * cleared from after it went. So time counts only between two solves that both show the condition. Plain Java, so it is unit-tested
 * without Minecraft.
 */
public final class RelayTimer {
	/** Ticks added up as seconds miss a limit by rounding alone. */
	private static final double ROUNDING = 1e-9;

	private boolean running;
	private double seconds;

	/** After a solve: whether it shows the condition, and the seconds since the last solve. Gone for one solve, it starts over. */
	public void step(boolean holds, double since) {
		seconds = holds && running ? seconds + since : 0;
		running = holds;
	}

	/** It has run for {@code limit} seconds. */
	public boolean reached(double limit) {
		return running && seconds >= limit - ROUNDING;
	}

	/** Asked before this solve's {@link #step}: whether the {@code since} seconds up to this solve bring it to {@code limit}. */
	public boolean reaches(double limit, double since) {
		return running && seconds + since >= limit - ROUNDING;
	}

	public double seconds() {
		return seconds;
	}

	public void reset() {
		running = false;
		seconds = 0;
	}
}
