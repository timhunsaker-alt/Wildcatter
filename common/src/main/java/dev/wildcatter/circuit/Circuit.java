package dev.wildcatter.circuit;

import dev.wildcatter.Tuning;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.solver.Complex;
import dev.wildcatter.solver.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The Minecraft side of a circuit: parts talk to it with block positions and directions, and it hands the work to
 * the pure {@link Network}. See there for the joining rules.
 */
public final class Circuit {
	private final Network network = new Network(Tuning.GROUND_TIE_OHMS, Tuning.SHORT_CONTACT_OHMS);
	private double hertz = dev.wildcatter.energy.ElectricalStandard.active().hertz();

	/** The frequency of the island this circuit is part of. */
	public double hertz() {
		return hertz;
	}

	public void setHertz(double hertz) {
		this.hertz = hertz;
		network.frequency(hertz);
	}

	private double machineWatts;

	/**
	 * What the island's machines (its generators that are not storage) delivered at the last solve, W (22b): a battery's peak shaver holds
	 * it under a limit. 0 on an island with no machine.
	 */
	public double machineWatts() {
		return machineWatts;
	}

	public void setMachineWatts(double watts) {
		machineWatts = watts;
	}

	private static Network.Cell cell(BlockPos pos) {
		return new Network.Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	public int node() {
		return network.node();
	}

	public int nodes() {
		return network.nodes();
	}

	public int resistor(int a, int b, double ohms) {
		return network.resistor(a, b, ohms);
	}

	/** An impedance of {@code ohms} resistance and {@code reactance} ohms at the circuit's frequency. */
	public int impedance(int a, int b, double ohms, double reactance) {
		return network.impedance(a, b, new Complex(ohms, reactance));
	}

	public int source(int plus, int minus, double volts) {
		return network.source(plus, minus, volts);
	}

	/** A source at an angle: a three-phase generator is three of these at 0, -120 and +120 degrees. */
	public int source(int plus, int minus, double volts, double degrees) {
		return network.source(plus, minus, volts, degrees);
	}

	public int transformer(int aPlus, int aMinus, int bPlus, int bMinus, double ratio) {
		return network.transformer(aPlus, aMinus, bPlus, bMinus, ratio);
	}

	/** A transformer with its leakage impedance, {@code ohms} + j {@code reactance} seen from winding A. */
	public int transformer(int aPlus, int aMinus, int bPlus, int bMinus, double ratio, double ohms, double reactance) {
		return network.transformer(aPlus, aMinus, bPlus, bMinus, ratio, new Complex(ohms, reactance));
	}

	/** Ties a node to earth through {@code ohms}: a grounding electrode's resistance to remote earth. Returns the branch. */
	public int earth(int node, double ohms) {
		return network.resistor(node, dev.wildcatter.solver.PhasorSolver.GROUND, ohms);
	}

	/** A path of {@code ohms} from {@code node} to the earth (a person's body across a live part and the ground). */
	public int toEarth(int node, double ohms) {
		return earth(node, ohms);
	}

	/** Bonds a node to the ground (0 V). Neutral conductors are tied to ground where the power comes in. */
	public void ground(int node) {
		network.ground(node);
	}

	/**
	 * Puts a terminal on {@code face} of the block at {@code pos}. {@code exposed} means bare metal that can touch
	 * the bare metal of a neighbour of the other role (a short circuit).
	 */
	public void port(BlockPos pos, Direction face, Conductor role, Voltage voltage, int node, double halfOhms, boolean exposed) {
		network.port(cell(pos), face.ordinal(), role.ordinal(), voltage.ordinal(), node, halfOhms, exposed);
	}

	/** The voltage key of the hidden bus inside a motor control center: only MCC sections join on it. */
	private static final int BUS = 64;

	/** A terminal on the internal bus of a motor control center, on a face where two sections touch. Nothing else joins it. */
	public void busPort(BlockPos pos, Direction face, Conductor conductor, int node) {
		network.port(cell(pos), face.ordinal(), conductor.ordinal(), BUS, node, Tuning.CONTACT_OHMS / 2, false);
	}

	/** The voltage key of the main bus inside a 4.16 kV switchgear lineup: only switchgear sections join on it. */
	private static final int SWITCHGEAR_BUS = 66;

	/** A terminal on a switchgear lineup's main bus, on a face where two sections touch. Nothing else joins it. */
	public void switchgearBusPort(BlockPos pos, Direction face, Conductor conductor, int node) {
		network.port(cell(pos), face.ordinal(), conductor.ordinal(), SWITCHGEAR_BUS, node, Tuning.CONTACT_OHMS / 2, false);
	}

	/** The voltage key of the bus inside a load centre or panelboard and its gutters: only those join on it. */
	private static final int PANEL_BUS = 67;

	/** A terminal on a panel's bus, on a face where the panel and a gutter, or two gutters, touch. Nothing else joins it. */
	public void panelBusPort(BlockPos pos, Direction face, Conductor conductor, int node) {
		network.port(cell(pos), face.ordinal(), conductor.ordinal(), PANEL_BUS, node, Tuning.CONTACT_OHMS / 2, false);
	}

	/**
	 * The role and voltage keys of DC (docs/multiblocks/dc-bus.md): a bus bar has no polarity of its own, its voltage is whatever
	 * the cells along it make it, so every DC terminal is the one role. Nothing AC joins it.
	 */
	private static final int DC_ROLE = 8;
	private static final int DC = 65;

	/** A DC terminal: a bus bar, a rectifier's or a cell's. {@code exposed}: bare bar, which shorts against bare bar of another run. */
	public void dcPort(BlockPos pos, Direction face, int node, double halfOhms, boolean exposed) {
		network.port(cell(pos), face.ordinal(), DC_ROLE, DC, node, halfOhms, exposed);
	}

	/** Signed DC volts from a node to earth. */
	public double dcVolts(int node) {
		return network.voltagePhasor(node).re();
	}

	/** Signed DC amps through a branch, from its first node to its second. */
	public double dcAmps(int branchId) {
		return network.currentPhasor(branchId).re();
	}

	/** Signed DC amps out of a source's + terminal. */
	public double dcSourceAmps(int sourceId) {
		return network.sourceCurrentPhasor(sourceId).re();
	}

	/** The phases of a hot conductor: a single-phase load or a single-pole breaker takes whichever one is on that face. */
	private static final int ANY_PHASE = (1 << Conductor.A.ordinal()) | (1 << Conductor.B.ordinal()) | (1 << Conductor.C.ordinal());

	/** A hot terminal that connects to whichever one phase (A, B or C) meets it on {@code face}, and never to two at once. */
	public void hotPort(BlockPos pos, Direction face, Voltage voltage, int node, double halfOhms, boolean exposed) {
		network.portAnyOf(cell(pos), face.ordinal(), ANY_PHASE, voltage.ordinal(), node, halfOhms, exposed);
	}

	/** An end a span or lead can attach to: a part's position and which of its terminals (0 for an insulator, 1 and 2 for a cutout's two). */
	private record End(BlockPos pos, int slot) {
	}

	private final java.util.Map<End, Integer> endpoints = new java.util.HashMap<>();
	private final java.util.List<Object[]> spans = new java.util.ArrayList<>();
	private final java.util.Map<java.util.List<End>, Integer> spanIds = new java.util.HashMap<>();

	/** A part says which node an overhead span attaches to. */
	public void publish(BlockPos pos, int node) {
		publish(pos, 0, node);
	}

	/** A part with more than one place to attach a lead (a fused cutout's line and load terminals) says each by its slot. */
	public void publish(BlockPos pos, int slot, int node) {
		endpoints.put(new End(pos.immutable(), slot), node);
	}

	/** An overhead span between two published endpoints, with the resistance of its length. */
	public void span(BlockPos a, BlockPos b, double ohms) {
		span(a, 0, b, 0, ohms);
	}

	/** A span or a lead between two published terminals. */
	public void span(BlockPos a, int slotA, BlockPos b, int slotB, double ohms) {
		spans.add(new Object[] {new End(a.immutable(), slotA), new End(b.immutable(), slotB), ohms});
	}

	/** After the solve: the amps through the span between two terminals, as it was declared; 0 if it was not joined. */
	public double spanCurrent(BlockPos a, int slotA, BlockPos b, int slotB) {
		Integer id = spanIds.get(java.util.List.of(new End(a, slotA), new End(b, slotB)));
		return id == null ? 0 : network.current(id);
	}

	public double spanCurrent(BlockPos a, BlockPos b) {
		return spanCurrent(a, 0, b, 0);
	}

	/** Joins the terminals of neighbouring parts and the ends of spans, then solves. */
	public boolean solve() {
		for (Object[] span : spans) {
			Integer a = endpoints.get((End) span[0]);
			Integer b = endpoints.get((End) span[1]);
			if (a != null && b != null) {
				spanIds.put(java.util.List.of((End) span[0], (End) span[1]), network.resistor(a, b, (Double) span[2]));
			}
		}
		return network.solve();
	}

	public double voltage(int node) {
		return network.voltage(node);
	}

	/** Volts across two nodes. */
	public double across(int plus, int minus) {
		return network.across(plus, minus);
	}

	public double current(int resistorId) {
		return network.current(resistorId);
	}

	public double sourceCurrent(int sourceId) {
		return network.sourceCurrent(sourceId);
	}

	/** Real power a source delivers, in watts. */
	public double sourceWatts(int sourceId) {
		return network.sourceWatts(sourceId);
	}

	/** Amps into a transformer's winding A (its high side). */
	public double transformerCurrent(int transformerId) {
		return network.transformerCurrent(transformerId);
	}

	/** Phasor amps into a transformer's winding A (its high side). */
	public Complex transformerCurrentPhasor(int transformerId) {
		return network.transformerCurrentPhasor(transformerId);
	}

	public Complex sourceCurrentPhasor(int sourceId) {
		return network.sourceCurrentPhasor(sourceId);
	}

	public Complex voltagePhasor(int node) {
		return network.voltagePhasor(node);
	}

	public Complex acrossPhasor(int plus, int minus) {
		return network.acrossPhasor(plus, minus);
	}

	public Complex currentPhasor(int branchId) {
		return network.currentPhasor(branchId);
	}

	private final java.util.Set<Integer> driveOutputs = new java.util.HashSet<>();

	/** A drive's inverter output terminal (docs/multiblocks/vfd.md): a motor wired to it starts at its drive's pace. */
	public void markDriveOutput(int node) {
		driveOutputs.add(node);
	}

	private final java.util.Map<Integer, Double> driveReferences = new java.util.HashMap<>();

	/** The speed a drive's output is heading for, 0 to 1. */
	public void markDriveReference(int node, double reference) {
		driveReferences.put(node, reference);
	}

	/** After the solve: the speed the drive feeding {@code node} is heading for; 1 if none set one. */
	public double driveReference(int node) {
		for (var entry : driveReferences.entrySet()) {
			if (network.reaches(node, java.util.Set.of(entry.getKey()))) {
				return entry.getValue();
			}
		}
		return 1.0;
	}

	/** After the solve: true if {@code node} is wired to a drive's output (through conductors, not ground or a transformer). */
	public boolean driveFed(int node) {
		return network.reaches(node, driveOutputs);
	}

	private final java.util.Set<Integer> softStartOutputs = new java.util.HashSet<>();

	/** A soft starter's motor terminal while it ramps (docs/multiblocks/soft-starter.md): its motor starts on reduced torque. */
	public void markSoftStart(int node) {
		softStartOutputs.add(node);
	}

	/** After the solve: true if {@code node} is wired to a ramping soft starter. */
	public boolean softStarted(int node) {
		return network.reaches(node, softStartOutputs);
	}

	private final java.util.Set<Integer> generatorTerminals = new java.util.HashSet<>();

	/** A running generator's terminal (ThreePhaseSource): a transformer whose side it reaches is fed by a generator. */
	public void markGenerator(int node) {
		generatorTerminals.add(node);
	}

	/** After the solve: true if {@code node} is wired to a running generator's terminal, not through a transformer or a source. */
	public boolean generatorReaches(int node) {
		return network.sameSection(node, generatorTerminals);
	}

	/**
	 * After the solve: true if {@code node} reaches a running generator's terminal by any path that does not pass through the
	 * transformers {@code skip} (other transformers are crossed).
	 */
	public boolean generatorReachesAcross(int node, java.util.Set<Integer> skip) {
		return network.reachesAcross(node, generatorTerminals, skip);
	}

	/** How much current is passing through a node: half the sum of everything flowing in and out of it. */
	public double through(int node) {
		return network.through(node);
	}

	/** As {@link #through(int)}, with the shunt branches in {@code together} counted as one: their phasor sum. */
	public double through(int node, int[] together) {
		return network.through(node, together);
	}
}
