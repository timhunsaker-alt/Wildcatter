package dev.wildcatter.energy;

import dev.wildcatter.Tuning;

/**
 * A conductor's short-circuit heating (docs/phase4-conductors.md, "Short-circuit withstand"; Tim, 2026-12-06). Above
 * {@link Tuning#MOTOR_LOCKED_ROTOR_MULTIPLE} times its ampacity, which is more than any load draws, the current is a fault. The conductor
 * heats adiabatically: its I²t adds up against its withstand (IEEE Std 242 / ICEA P-32-382), and it burns when the total passes the limit.
 * At or under that multiple, {@link WireHeat}'s 120 s rule governs as before, and the I²t taken cools away on the same time constant.
 * Plain Java, so it is unit-tested.
 */
public final class FaultHeat {
	private double used;

	/** Insulated copper from {@code operatingC} to {@code shortCircuitC}: I²t = 0.0297 log10[(T2 + 234) / (T1 + 234)] A², A in cmil. */
	public static double insulatedCopper(double circularMils, double operatingC, double shortCircuitC) {
		return Tuning.CU_SHORT_K * Math.log10((shortCircuitC + Tuning.CU_SHORT_BASE_C) / (operatingC + Tuning.CU_SHORT_BASE_C)) * circularMils * circularMils;
	}

	/** Bare stranded ACSR to 645 C: I²t = (0.0862 A)², A the aluminium area in cmil. */
	public static double bareAcsr(double circularMils) {
		double k = Tuning.ACSR_SHORT_K * circularMils;
		return k * k;
	}

	/** True if {@code ratio} times the ampacity is a fault: more than a motor's locked-rotor multiple. */
	public static boolean isFault(double ratio) {
		return ratio > Tuning.MOTOR_LOCKED_ROTOR_MULTIPLE;
	}

	/** Seconds a conductor with {@code withstand} A²s carries {@code amps} from its rated temperature before it burns. */
	public static double secondsToBurn(double amps, double withstand) {
		return amps <= 0 ? Double.POSITIVE_INFINITY : withstand / (amps * amps);
	}

	/**
	 * Runs for {@code seconds}: in a fault ({@code withstand} > 0 and {@code ratio} past the split) the I²t adds up; otherwise what it has
	 * taken cools away. True once it has passed the withstand.
	 */
	public boolean step(double amps, double ratio, double withstand, double seconds) {
		if (withstand > 0 && isFault(ratio)) {
			used += amps * amps * seconds;
			return used >= withstand;
		}
		used *= Math.exp(-seconds / Tuning.WIRE_HEAT_SECONDS);
		return false;
	}

	/** The A²s taken so far. */
	public double used() {
		return used;
	}

	public void setUsed(double value) {
		used = Math.max(0, value);
	}

	/** For a readout: how much of its short-circuit withstand a fault has used, once it is more than a trace. */
	public String readout(double withstand) {
		if (withstand <= 0 || used < 0.01 * withstand) {
			return "";
		}
		return ", SHORT-CIRCUIT HEATING " + Math.round(Math.min(1, used / withstand) * 100) + "% of its I²t withstand";
	}
}
