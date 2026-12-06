package dev.wildcatter.solver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One connected group of electrical parts as a circuit, with no knowledge of Minecraft. Parts add nodes and
 * components, and place terminals (ports) on the faces of cells in a 3D grid; {@link #solve} joins the terminals of
 * neighbouring cells and solves everything with {@link PhasorSolver} (AC phasors at one frequency).
 *
 * Joining rules: two ports face each other across a cell edge and have the same voltage key. Same role key: they are
 * joined through the resistance of the wire. Different role keys: they only touch if both are bare metal, and then
 * it is a short circuit. A port can also take any one of several roles (a single-phase load takes whichever phase is
 * there): it joins the first matching port across that edge and no other, so it never bridges two phases.
 *
 * Faces are numbered 0 to 5 in the order DOWN, UP, NORTH, SOUTH, WEST, EAST, so the opposite of face {@code f} is {@code f ^ 1}.
 */
public final class Network {
	private static final int[] DX = {0, 0, 0, 0, -1, 1};
	private static final int[] DY = {-1, 1, 0, 0, 0, 0};
	private static final int[] DZ = {0, 0, -1, 1, 0, 0};

	/** A position in the grid. */
	public record Cell(int x, int y, int z) implements Comparable<Cell> {
		Cell relative(int face) {
			return new Cell(x + DX[face], y + DY[face], z + DZ[face]);
		}

		@Override
		public int compareTo(Cell o) {
			int c = Integer.compare(x, o.x);
			if (c == 0) {
				c = Integer.compare(y, o.y);
			}
			return c != 0 ? c : Integer.compare(z, o.z);
		}
	}

	/** One terminal on one face of a cell. {@code roles} is a bit mask of the role keys it takes. {@code halfOhms} is this side's share of the resistance of a joint. */
	private record Port(Cell cell, int face, int roles, int voltage, int node, double halfOhms, boolean exposed) {
		boolean anyOf() {
			return Integer.bitCount(roles) > 1;
		}
	}

	/**
	 * The internal impedance of an ideal source and the series impedance of an ideal transformer: small enough to be ideal, big enough
	 * to solve. A part that rates its volts with a source in series takes it out of its own resistance (a potline cell).
	 */
	public static final double IDEAL_OHMS = 1e-6;

	private final PhasorSolver solver = new PhasorSolver();
	private final Map<Cell, List<Port>> ports = new HashMap<>();
	private final Map<Integer, List<Integer>> resistorsAt = new HashMap<>();
	private final List<Integer> groundTies = new ArrayList<>();
	private final double groundTieOhms;
	private final double shortContactOhms;

	public Network(double groundTieOhms, double shortContactOhms) {
		this.groundTieOhms = groundTieOhms;
		this.shortContactOhms = shortContactOhms;
	}

	public int node() {
		return solver.node();
	}

	public int nodes() {
		return solver.nodes();
	}

	public int resistor(int a, int b, double ohms) {
		return branch(a, b, solver.resistor(a, b, ohms));
	}

	/** An inductor: its reactance follows the frequency (motor windings). */
	public int inductor(int a, int b, double henries) {
		return branch(a, b, solver.inductor(a, b, henries));
	}

	/** A general impedance (ohms resistance and reactance at the circuit's frequency). */
	public int impedance(int a, int b, Complex z) {
		return branch(a, b, solver.impedance(a, b, z));
	}

	private final Map<Integer, List<Integer>> neighbours = new HashMap<>();

	private int branch(int a, int b, int id) {
		sections = null;
		resistorsAt.computeIfAbsent(a, k -> new ArrayList<>()).add(id);
		resistorsAt.computeIfAbsent(b, k -> new ArrayList<>()).add(id);
		neighbours.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
		neighbours.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
		return id;
	}

	/**
	 * True if {@code from} reaches one of {@code targets} through resistors and impedances alone: not through the ground, a
	 * source or a transformer. Asked after {@link #solve}, when the terminals are joined.
	 */
	public boolean reaches(int from, java.util.Set<Integer> targets) {
		if (targets.isEmpty()) {
			return false;
		}
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		queue.add(from);
		seen.add(from);
		while (!queue.isEmpty()) {
			int node = queue.poll();
			if (targets.contains(node)) {
				return true;
			}
			for (int next : neighbours.getOrDefault(node, List.of())) {
				if (next != PhasorSolver.GROUND && seen.add(next)) {
					queue.add(next);
				}
			}
		}
		return false;
	}

	/** The frequency the circuit is solved at. */
	public void frequency(double hertz) {
		solver.frequency(hertz);
	}

	/** An ideal source of {@code volts} (RMS) at 0 degrees. */
	public int source(int plus, int minus, double volts) {
		return source(plus, minus, volts, 0);
	}

	/** An ideal source of {@code volts} (RMS) at {@code degrees}: three of them at 0, -120 and +120 make a three-phase supply. */
	public int source(int plus, int minus, double volts, double degrees) {
		return solver.source(plus, minus, volts, degrees, IDEAL_OHMS);
	}

	/** An ideal transformer: the voltage across winding A is {@code ratio} times the voltage across winding B. */
	public int transformer(int aPlus, int aMinus, int bPlus, int bMinus, double ratio) {
		return transformer(aPlus, aMinus, bPlus, bMinus, ratio, Complex.ZERO);
	}

	/** A transformer with its leakage impedance {@code z} (ohms, seen from winding A). */
	public int transformer(int aPlus, int aMinus, int bPlus, int bMinus, double ratio, Complex z) {
		int id = solver.transformer(aPlus, aMinus, bPlus, bMinus, new Complex(ratio, 0), z.abs() < IDEAL_OHMS ? new Complex(IDEAL_OHMS, 0) : z);
		transformerNodes.add(new int[] {id, aPlus, aMinus, bPlus, bMinus});
		sections = null;
		return id;
	}

	/** Each transformer's id and its four winding nodes, for {@link #reachesAcross}. */
	private final List<int[]> transformerNodes = new ArrayList<>();
	/** The section (joined by resistors and impedances alone) of each node, worked out once after the solve; null until then. */
	private int[] sections;
	/** Each section's transformer windings to other sections, made with {@link #sections}. */
	private Map<Integer, List<int[]>> links;

	private int find(int[] parent, int n) {
		while (parent[n] != n) {
			parent[n] = parent[parent[n]];
			n = parent[n];
		}
		return n;
	}

	/** Labels every node with its section: nodes joined through resistors and impedances alone, not through the ground. */
	private int[] sections() {
		if (sections == null) {
			int[] parent = new int[nodes() + 1];
			for (int n = 0; n < parent.length; n++) {
				parent[n] = n;
			}
			for (Map.Entry<Integer, List<Integer>> e : neighbours.entrySet()) {
				int a = e.getKey();
				if (a == PhasorSolver.GROUND || a >= parent.length) {
					continue;
				}
				for (int b : e.getValue()) {
					if (b != PhasorSolver.GROUND && b < parent.length) {
						parent[find(parent, a)] = find(parent, b);
					}
				}
			}
			for (int n = 0; n < parent.length; n++) {
				parent[n] = find(parent, n);
			}
			sections = parent;
			links = new HashMap<>();
			for (int[] t : transformerNodes) {
				for (int i = 1; i < 5; i++) {
					for (int j = 1; j < 5; j++) {
						if (i != j && t[i] != PhasorSolver.GROUND && t[j] != PhasorSolver.GROUND && parent[t[i]] != parent[t[j]]) {
							links.computeIfAbsent(parent[t[i]], k -> new ArrayList<>()).add(new int[] {t[0], parent[t[j]]});
						}
					}
				}
			}
		}
		return sections;
	}

	/** True if {@code from} is in the same section as one of {@code targets}: joined through resistors and impedances alone. */
	public boolean sameSection(int from, java.util.Set<Integer> targets) {
		int[] section = sections();
		for (int t : targets) {
			if (t > PhasorSolver.GROUND && t < section.length && section[t] == section[from]) {
				return true;
			}
		}
		return false;
	}

	/**
	 * True if {@code from} reaches one of {@code targets} through resistors, impedances and the windings of any transformer but those in
	 * {@code skip}: not through the ground or a source. Asked after {@link #solve}, when the terminals are joined. It walks sections, not
	 * nodes: one labelling a solve, then a few steps a question.
	 */
	public boolean reachesAcross(int from, java.util.Set<Integer> targets, java.util.Set<Integer> skip) {
		if (targets.isEmpty()) {
			return false;
		}
		int[] section = sections();
		java.util.Set<Integer> wanted = new java.util.HashSet<>();
		for (int t : targets) {
			if (t > PhasorSolver.GROUND && t < section.length) {
				wanted.add(section[t]);
			}
		}
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		queue.add(section[from]);
		seen.add(section[from]);
		while (!queue.isEmpty()) {
			int here = queue.poll();
			if (wanted.contains(here)) {
				return true;
			}
			for (int[] link : links.getOrDefault(here, List.of())) {   // {transformer id, the section on its other side}
				if (!skip.contains(link[0]) && seen.add(link[1])) {
					queue.add(link[1]);
				}
			}
		}
		return false;
	}

	/** Bonds a node to the ground (0 V). */
	public void ground(int node) {
		groundTies.add(resistor(node, PhasorSolver.GROUND, groundTieOhms));
	}

	/** Puts a terminal on {@code face} of {@code cell}. {@code exposed} means bare metal that can short against bare metal of another role. */
	public void port(Cell cell, int face, int role, int voltage, int node, double halfOhms, boolean exposed) {
		portAnyOf(cell, face, 1 << role, voltage, node, halfOhms, exposed);
	}

	/** A terminal that takes any one of the roles in the bit mask {@code roles}: it joins the first one it finds across the edge. */
	public void portAnyOf(Cell cell, int face, int roles, int voltage, int node, double halfOhms, boolean exposed) {
		ports.computeIfAbsent(cell, k -> new ArrayList<>()).add(new Port(cell, face, roles, voltage, node, halfOhms, exposed));
	}

	/** Joins the terminals of neighbouring cells, then solves. */
	public boolean solve() {
		for (Map.Entry<Cell, List<Port>> entry : ports.entrySet()) {
			Cell cell = entry.getKey();
			for (int face = 0; face < 6; face++) {
				Cell neighbour = cell.relative(face);
				if (cell.compareTo(neighbour) >= 0) {
					continue; // each pair of faces is joined once, from the lower position
				}
				List<Port> there = ports.get(neighbour);
				if (there == null) {
					continue;
				}
				java.util.Set<Port> used = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
				for (Port p : entry.getValue()) {
					if (p.face != face) {
						continue;
					}
					for (Port q : there) {
						if (q.face != (face ^ 1) || q.voltage != p.voltage) {
							continue;
						}
						if ((q.roles & p.roles) != 0) {
							if ((p.anyOf() && used.contains(p)) || (q.anyOf() && used.contains(q))) {
								continue;
							}
							used.add(p);
							used.add(q);
							resistor(p.node, q.node, p.halfOhms + q.halfOhms);
						} else if (p.exposed && q.exposed) {
							resistor(p.node, q.node, shortContactOhms);
						}
					}
				}
			}
		}
		return solver.solve();
	}

	/** Volts at a node (the size of the phasor). */
	public double voltage(int node) {
		return solver.voltage(node).abs();
	}

	public Complex voltagePhasor(int node) {
		return solver.voltage(node);
	}

	/** Volts across two nodes (the size of the phasor difference). */
	public double across(int plus, int minus) {
		return solver.across(plus, minus).abs();
	}

	public Complex acrossPhasor(int plus, int minus) {
		return solver.across(plus, minus);
	}

	/** Amps through a branch (the size of the phasor). */
	public double current(int branchId) {
		return solver.current(branchId).abs();
	}

	public Complex currentPhasor(int branchId) {
		return solver.current(branchId);
	}

	/** Amps out of a source (the size of the phasor). */
	public double sourceCurrent(int sourceId) {
		return solver.sourceCurrent(sourceId).abs();
	}

	/** Amps into winding A of a transformer (the size of the phasor). */
	public double transformerCurrent(int transformerId) {
		return solver.transformerCurrentA(transformerId).abs();
	}

	/** Phasor current into winding A's + terminal of a transformer. */
	public Complex transformerCurrentPhasor(int transformerId) {
		return solver.transformerCurrentA(transformerId);
	}

	public Complex sourceCurrentPhasor(int sourceId) {
		return solver.sourceCurrent(sourceId);
	}

	/** Real power a source delivers, in watts (negative if it is being driven). */
	public double sourceWatts(int sourceId) {
		return solver.sourcePower(sourceId).re();
	}

	/** How much current is passing through a node: half the sum of everything flowing in and out of it. */
	/**
	 * As {@link #through(int)}, with the branches in {@code together} (a set of shunts, such as the three clamps of a grounding set) taken
	 * as one branch: their phasor sum, oriented as declared. At the clamps' common node their currents meet 120 degrees apart and
	 * cancel, so summing their magnitudes would read 1.5 times the phase current there.
	 */
	public double through(int node, int[] together) {
		double sum = 0;
		Complex joint = Complex.ZERO;
		boolean any = false;
		for (int id : resistorsAt.getOrDefault(node, List.of())) {
			if (groundTies.contains(id)) {
				continue;
			}
			boolean grouped = false;
			for (int t : together) {
				grouped |= t == id;
			}
			if (grouped) {
				joint = joint.plus(solver.current(id));
				any = true;
			} else {
				sum += solver.current(id).abs();
			}
		}
		return (sum + (any ? joint.abs() : 0)) / 2.0;
	}

	public double through(int node) {
		double sum = 0;
		for (int id : resistorsAt.getOrDefault(node, List.of())) {
			if (!groundTies.contains(id)) {
				sum += solver.current(id).abs();
			}
		}
		return sum / 2.0;
	}
}
