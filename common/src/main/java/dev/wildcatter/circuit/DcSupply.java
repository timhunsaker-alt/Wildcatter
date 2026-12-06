package dev.wildcatter.circuit;

import dev.wildcatter.Tuning;
import dev.wildcatter.energy.Voltage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * A rectifier's DC side (docs/multiblocks/dc-bus.md): an EMF behind its internal resistance, which it moves each solve toward
 * the voltage that drives its setpoint current, as a potline rectifier's tap changer and saturable reactors hold the line current.
 * A diode bridge cannot drive current backward, so it is off while its EMF is below the load's own voltage. The ground-fault
 * detector's two balancing resistors hold the ungrounded system to earth. Its AC side is a constant-power {@link DriveLoad}
 * taking the DC watts it will deliver on the coming solve over its efficiency, at once (no pickup ramp): what it measured, moved by
 * the EMF step it has just chosen along the load's slope. Its current limit acts within the solve ({@link #limit}): a load closing
 * onto its open-circuit voltage is held to its soft-start current before anything sees the inrush, as phase control does in a few cycles.
 * Its soft start ramps the current it allows from nothing up to its setpoint over {@link Tuning#RECTIFIER_SOFT_START_SECONDS} whenever
 * its DC run closes, and toward a raised setpoint at the same pace: it never steps its full setpoint onto a closing circuit.
 */
public final class DcSupply {
	private final DriveLoad ac;
	private final double maxVolts;
	private final double ohms;
	private final double ramp;
	private final double efficiency;
	/** Its transformer's DC power: its EMF is held under this over its setpoint (infinite for a rectifier rated by its volts alone). */
	private final double maxWatts;
	private int plus;
	private int minus;
	private int branch = -1;
	private double emf;
	private double lastEmf = Double.NaN;
	private double lastAmps;
	private double amps;
	private double volts;
	private double plusToEarth;
	private double minusToEarth;
	/** The DC watts it expects to deliver on the coming solve: its AC side takes this over its efficiency. */
	private double dcWatts;
	/** Within one solve: the EMF and current of the attempt before, while its current limit is pulling an inrush back (NaN when not). */
	private double probeEmf = Double.NaN;
	private double probeAmps;
	/** Its soft start: the current it allows on the coming solve, ramping up to its setpoint; held while its run is open, back to one step once it has been open 10 s. */
	private double allowed;
	private double openSeconds;   // how long its run has carried nothing, while it is on
	private double overSeconds;
	private String trip = "";

	/** The 10b1 rectifier: 4.16 kV in, up to 150 V. */
	public DcSupply(Voltage acVoltage) {
		this(acVoltage, Tuning.RECTIFIER_MAX_DC_VOLTS, Tuning.RECTIFIER_DC_OHMS, Tuning.RECTIFIER_RAMP_VOLTS_PER_S, Tuning.RECTIFIER_EFFICIENCY, Tuning.RECTIFIER_MAX_DC_WATTS);
	}

	/** A rectifier of its own size: its AC tier, its maximum DC volts, its internal resistance, its ramp in V/s and its efficiency. */
	public DcSupply(Voltage acVoltage, double maxVolts, double ohms, double ramp, double efficiency) {
		this(acVoltage, maxVolts, ohms, ramp, efficiency, Double.POSITIVE_INFINITY);
	}

	/** As above, with its transformer's DC power: above maxWatts / maxVolts amps its volts are held under that power (dc-bus.md, 2026-11-22). */
	public DcSupply(Voltage acVoltage, double maxVolts, double ohms, double ramp, double efficiency, double maxWatts) {
		this.maxWatts = maxWatts;
		this.ac = new DriveLoad(acVoltage, Tuning.RECTIFIER_POWER_FACTOR, 0, false);
		this.maxVolts = maxVolts;
		this.ohms = ohms;
		this.ramp = ramp;
		this.efficiency = efficiency;
	}

	public double maxVolts() {
		return maxVolts;
	}

	public DriveLoad ac() {
		return ac;
	}

	public int plus() {
		return plus;
	}

	public int minus() {
		return minus;
	}

	/** Builds the AC front end on {@code acFaces} of {@code pos}, and the DC poles. {@code on}: started and not tripped. */
	public void build(Circuit circuit, BlockPos pos, java.util.List<Direction> acFaces, boolean on) {
		ac.setDemand(on ? dcWatts / efficiency : 0);
		ac.build(circuit, pos, acFaces);
		plus = circuit.node();
		minus = circuit.node();
		circuit.resistor(plus, 0, Tuning.DC_DETECTOR_OHMS);
		circuit.resistor(minus, 0, Tuning.DC_DETECTOR_OHMS);
		branch = -1;
		if (on && tripped().isEmpty() && emf > 0) {
			int inside = circuit.node();
			circuit.source(inside, minus, emf);
			branch = circuit.resistor(inside, plus, ohms);
		}
	}

	/**
	 * Its current limit, called in the protection pass of every attempt at a solve: if the solve has it far over the current its soft start
	 * allows (a load closing onto its open-circuit voltage: then one step of its setpoint) it pulls its EMF back and returns true, and the
	 * group is solved again. The first cut takes the load as a plain resistance; after that the two attempts give the line's own slope, so
	 * the third lands on that current. A bolted short (its terminals collapsed, past twice its setpoint) is left for {@link #apply} to trip.
	 */
	public boolean limit(Circuit circuit, double setpoint, boolean on) {
		if (!on || !trip.isEmpty() || branch < 0 || emf <= 0 || setpoint <= 0) {
			return false;
		}
		double i = circuit.dcAmps(branch);
		double v = circuit.dcVolts(plus) - circuit.dcVolts(minus);
		boolean probing = !Double.isNaN(probeEmf);
		if (!probing && i > setpoint * Tuning.RECTIFIER_OVERCURRENT_INSTANT && v < emf * Tuning.RECTIFIER_SHORT_VOLTS) {
			return false;   // a bolted short: apply trips it
		}
		double target = target(setpoint);
		if (probing ? Math.abs(i - target) <= target * Tuning.RECTIFIER_LIMIT_BAND : i <= target * Tuning.RECTIFIER_OVERCURRENT) {
			return false;
		}
		double next = probing && Math.abs(i - probeAmps) > 1 ? emf + (target - i) * (emf - probeEmf) / (i - probeAmps) : emf * target / i;
		next = Math.max(0, Math.min(ceiling(setpoint), next));
		if (Math.abs(next - emf) < 1e-6) {
			return false;
		}
		probeEmf = emf;
		probeAmps = i;
		emf = next;
		dcWatts = Math.max(0, (emf - ohms * target) * target);
		return true;
	}

	/**
	 * A unit of a yard whose share rises because another unit dropped out (the line's own current unchanged, so its AC line takes no new
	 * load): while it is carrying current its soft start lets it take up {@code amps} at once.
	 */
	public void allowAtLeast(double amps) {
		if (this.amps >= 1) {
			allowed = Math.max(allowed, amps);
		}
	}

	/** The current it allows on the coming solve: its soft start's, never more than its setpoint, never less than one step of it. */
	private double target(double setpoint) {
		return Math.min(setpoint, Math.max(allowed, softStep(setpoint, Tuning.SOLVE_INTERVAL / 20.0)));
	}

	private static double softStep(double setpoint, double seconds) {
		return setpoint * seconds / Tuning.RECTIFIER_SOFT_START_SECONDS;
	}

	private double ceiling(double setpoint) {
		return Math.min(maxVolts, maxWatts / Math.max(1, setpoint));
	}

	/** Reads the solve and regulates toward {@code setpoint} amps. */
	public void apply(Circuit circuit, int ticks, double setpoint, boolean on) {
		ac.apply(circuit, ticks);
		double seconds = ticks / 20.0;
		plusToEarth = circuit.dcVolts(plus);
		minusToEarth = circuit.dcVolts(minus);
		volts = plusToEarth - minusToEarth;
		amps = branch < 0 ? 0 : circuit.dcAmps(branch);
		double held = probeEmf;
		probeEmf = Double.NaN;
		dcWatts = 0;   // what it will deliver on the coming solve; its own losses are in its efficiency
		if (!on || !trip.isEmpty() || ac.undervoltage()) {
			allowed = 0;
			openSeconds = 0;
			emf = 0;
			lastEmf = Double.NaN;
			dcWatts = 0;
			overSeconds = 0;
			return;
		}
		// protection: a bolted short (its terminals collapsed) trips it at once, a lasting overcurrent after a second. A cell closing
		// onto its open-circuit voltage is not one: its current limit (limit) has already held it to its soft start's current
		if (amps > setpoint * Tuning.RECTIFIER_OVERCURRENT_INSTANT && volts < emf * Tuning.RECTIFIER_SHORT_VOLTS) {
			tripOn(amps);
			return;
		}
		overSeconds = amps > setpoint * Tuning.RECTIFIER_OVERCURRENT ? overSeconds + seconds : 0;
		if (overSeconds >= Tuning.RECTIFIER_OVERCURRENT_SECONDS) {
			tripOn(amps);
			return;
		}
		// the soft start: flowing, it allows a step more each solve, up to its setpoint. Nothing flowing, it holds what it allowed for as
		// long as its ramp takes, so a cell idle between batches (a magnesium cell waiting on MgCl2, on and off from solve to solve) picks
		// up where it was; a run open longer (a bar burned and replaced) starts again from nothing
		openSeconds = amps < 1 ? openSeconds + seconds : 0;
		if (openSeconds >= Tuning.RECTIFIER_SOFT_START_SECONDS) {
			allowed = 0;
		} else if (amps >= 1) {
			allowed = Math.min(setpoint, allowed + softStep(setpoint, seconds));
		}
		double target = target(setpoint);
		double step = ramp * seconds;
		double next;
		double slope = ohms * 2;   // until two readings give the load's own slope
		if (!Double.isNaN(held)) {
			lastEmf = held;   // its current limit acted this solve: its last two attempts are on this very line
			lastAmps = probeAmps;
		}
		if (amps < 1) {
			// not conducting: the load stands at its own voltage, so start from there and climb
			next = Math.max(emf, volts) + step;
		} else {
			if (!Double.isNaN(lastEmf) && Math.abs(amps - lastAmps) > 1) {
				slope = Math.max(ohms, Math.min(1.0, (emf - lastEmf) / (amps - lastAmps)));
			}
			next = emf + Math.min(step, slope * (target - amps));   // up at the tap changer's pace, down at once
		}
		lastEmf = emf;
		lastAmps = amps;
		next = Math.max(0, Math.min(ceiling(setpoint), next));
		if (amps >= 1) {
			// the coming solve: the current moves along the load's slope by the EMF step, and the volts are the EMF behind its resistance
			double coming = Math.max(0, amps + (next - emf) / slope);
			dcWatts = Math.max(0, (next - ohms * coming) * coming);
		}
		emf = next;
	}

	private void tripOn(double at) {
		trip = String.format("DC overcurrent %.1f kA", at / 1000);
		emf = 0;
		lastEmf = Double.NaN;
		dcWatts = 0;
		overSeconds = 0;
	}

	/** Empty when healthy, else why it tripped. */
	public String tripped() {
		return trip;
	}

	public void reset() {
		trip = "";
	}

	/** For the game test and the operator: opens its breaker as a trip would. */
	public void trip(String why) {
		trip = why;
		emf = 0;
		lastEmf = Double.NaN;
		dcWatts = 0;
		overSeconds = 0;
	}

	public double amps() {
		return amps;
	}

	public double volts() {
		return volts;
	}

	public double emf() {
		return emf;
	}

	public double plusToEarth() {
		return plusToEarth;
	}

	public double minusToEarth() {
		return minusToEarth;
	}

	/** The ground-fault detector: "" when healthy, "+" or "-" for the pole that has gone to earth. */
	public String groundFault() {
		if (Math.abs(volts) < 1) {
			return "";
		}
		double share = plusToEarth / volts;   // the + pole's share of the line voltage, a half when healthy
		return share < Tuning.DC_DETECTOR_ALARM ? "+" : share > 1 - Tuning.DC_DETECTOR_ALARM ? "-" : "";
	}

	public void save(net.minecraft.world.level.storage.ValueOutput output) {
		output.putDouble("dc_emf", emf);
		output.putDouble("dc_watts", dcWatts);
		output.putString("dc_trip", trip);
	}

	public void load(net.minecraft.world.level.storage.ValueInput input) {
		emf = input.getDoubleOr("dc_emf", 0);
		dcWatts = input.getDoubleOr("dc_watts", 0);
		trip = input.getStringOr("dc_trip", "");
	}
}
