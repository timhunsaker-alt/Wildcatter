package dev.wildcatter.solver;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AC steady-state circuit solver: modified nodal analysis with complex numbers (phasors, RMS values) at one frequency.
 * No Minecraft in here, so it is checked against textbook circuits on its own.
 *
 * Nothing in it is specific to three-phase: every conductor (A, B, C, N, G) is just a node, so balanced and unbalanced
 * three-phase, split-phase and single-phase circuits are all the same thing. A three-phase source is three sources
 * at 0, -120 and +120 degrees. Node 0 is the ground.
 *
 * Every source and transformer has a real impedance (as the real equipment does), so the equations are a plain
 * nodal admittance matrix. It is solved by banded LU after a reverse Cuthill-McKee reordering, which keeps wire networks
 * (long, thin, tree-like) close to linear in size. A 1,000-node network solves in a few milliseconds.
 */
public final class PhasorSolver {
	public static final int GROUND = 0;
	/**
	 * Every node's leak to ground: the earth reference of a floating piece of circuit (an ungrounded delta's bus, a dead busway's
	 * neutral), which sits where its leak and its own earth ties carry no net current. Below a bus's diagonal precision, so floating
	 * islands are anchored and shifted rather than left to it (see {@link #islands}).
	 */
	private static final double LEAK = 1e-12;
	/**
	 * An island is floating when its earth ties total less than this times its largest diagonal: √(machine ε), about 1.5e-8, a
	 * numerical bound (below it the tie's information is mostly lost on the diagonal), not a physical value.
	 */
	private static final double TAU = Math.sqrt(Math.ulp(1.0));
	/** The smallest impedance allowed: 1 nOhm, below a metre of a potline's aluminium bus (docs/multiblocks/dc-bus.md). */
	private static final double MIN_OHMS = 1e-9;

	private enum Kind { IMPEDANCE, INDUCTOR, CAPACITOR }

	private record Branch(Kind kind, int a, int b, double value, Complex z) {
	}

	private record Source(int plus, int minus, Complex emf, Complex z) {
	}

	/** An ideal transformer of ratio {@code tap} (V_A = tap x V_B at no load) with its series impedance on the A side. */
	private record Transformer(int aPlus, int aMinus, int bPlus, int bMinus, Complex tap, Complex z) {
	}

	private double frequency = 60.0;
	private int nodeCount = 1;
	private final List<Branch> branches = new ArrayList<>();
	private final List<Source> sources = new ArrayList<>();
	private final List<Transformer> transformers = new ArrayList<>();

	private Complex[] voltage;
	private Complex[] sourceCurrent;

	public void frequency(double hertz) {
		this.frequency = hertz;
	}

	public int node() {
		return nodeCount++;
	}

	public int nodes() {
		return nodeCount;
	}

	/** A general impedance between two nodes. Current is measured from {@code a} to {@code b}. Returns its id. */
	public int impedance(int a, int b, Complex z) {
		branches.add(new Branch(Kind.IMPEDANCE, a, b, 0, guard(z)));
		return branches.size() - 1;
	}

	public int resistor(int a, int b, double ohms) {
		return impedance(a, b, new Complex(Math.max(ohms, MIN_OHMS), 0));
	}

	/** An inductor of {@code henries}: its reactance follows the frequency. */
	public int inductor(int a, int b, double henries) {
		branches.add(new Branch(Kind.INDUCTOR, a, b, henries, Complex.ZERO));
		return branches.size() - 1;
	}

	/** A capacitor of {@code farads}: its reactance follows the frequency. */
	public int capacitor(int a, int b, double farads) {
		branches.add(new Branch(Kind.CAPACITOR, a, b, farads, Complex.ZERO));
		return branches.size() - 1;
	}

	/** A voltage source (a generator or a supply): {@code emf} behind its own internal impedance {@code z}. */
	public int source(int plus, int minus, Complex emf, Complex z) {
		sources.add(new Source(plus, minus, emf, guard(z)));
		return sources.size() - 1;
	}

	/** A source of {@code volts} (RMS) at {@code degrees}, with a purely resistive internal impedance. */
	public int source(int plus, int minus, double volts, double degrees, double internalOhms) {
		return source(plus, minus, Complex.polar(volts, degrees), new Complex(Math.max(internalOhms, MIN_OHMS), 0));
	}

	/**
	 * A transformer: V_A = {@code tap} x V_B with no load, losing {@code z} in series on the A side. A complex tap is a phase
	 * shift. Delta-Y banks are built from three of these wired in a delta and a star.
	 */
	public int transformer(int aPlus, int aMinus, int bPlus, int bMinus, Complex tap, Complex z) {
		transformers.add(new Transformer(aPlus, aMinus, bPlus, bMinus, tap, guard(z)));
		return transformers.size() - 1;
	}

	private static Complex guard(Complex z) {
		return z.abs() < MIN_OHMS ? new Complex(MIN_OHMS, 0) : z;
	}

	private Complex impedanceOf(Branch br) {
		double w = 2 * Math.PI * frequency;
		return switch (br.kind) {
			case IMPEDANCE -> br.z;
			case INDUCTOR -> new Complex(MIN_OHMS, w * br.value);
			case CAPACITOR -> new Complex(MIN_OHMS, -1.0 / (w * br.value));
		};
	}

	/** Solves the circuit. Returns false if the numbers fell apart (they should not). */
	public boolean solve() {
		int n = nodeCount - 1;
		if (n == 0) {
			voltage = new Complex[] {Complex.ZERO};
			sourceCurrent = new Complex[sources.size()];
			java.util.Arrays.fill(sourceCurrent, Complex.ZERO);
			return true;
		}

		// the sparsity pattern, for the ordering
		List<Set<Integer>> adjacent = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			adjacent.add(new HashSet<>());
		}
		for (Branch br : branches) {
			link(adjacent, br.a, br.b);
		}
		for (Source s : sources) {
			link(adjacent, s.plus, s.minus);
		}
		for (Transformer t : transformers) {
			int[] ts = {t.aPlus, t.aMinus, t.bPlus, t.bMinus};
			for (int i = 0; i < 4; i++) {
				for (int j = i + 1; j < 4; j++) {
					link(adjacent, ts[i], ts[j]);
				}
			}
		}
		int[] order = reverseCuthillMcKee(adjacent, n);   // order[k] = the node (minus one) placed at row k
		int[] place = new int[n];
		for (int k = 0; k < n; k++) {
			place[order[k]] = k;
		}
		int band = 0;
		for (int i = 0; i < n; i++) {
			for (int j : adjacent.get(i)) {
				band = Math.max(band, Math.abs(place[i] - place[j]));
			}
		}

		Banded m = new Banded(n, band);
		for (int i = 0; i < n; i++) {
			m.add(i, i, LEAK, 0);
		}
		for (Branch br : branches) {
			Complex y = Complex.ONE.dividedBy(impedanceOf(br));
			stampAdmittance(m, place, br.a, br.b, y);
		}
		for (Source s : sources) {
			Complex y = Complex.ONE.dividedBy(s.z);
			stampAdmittance(m, place, s.plus, s.minus, y);
			Complex inject = s.emf.times(y);               // Norton equivalent: the source current with its terminals shorted
			if (s.plus > 0) {
				m.addRhs(place[s.plus - 1], inject.re(), inject.im());
			}
			if (s.minus > 0) {
				m.addRhs(place[s.minus - 1], -inject.re(), -inject.im());
			}
		}
		for (Transformer t : transformers) {
			Complex y = Complex.ONE.dividedBy(t.z);
			Complex ia = y;                                 // I_A = y V_A - y t V_B
			Complex ib = t.tap.conjugate().times(y).negate();   // I_B = -conj(t) y V_A + |t|^2 y V_B
			Complex ab = y.times(t.tap).negate();
			Complex bb = y.times(t.tap.re() * t.tap.re() + t.tap.im() * t.tap.im());
			stampPorts(m, place, t, ia, ab, ib, bb);
		}

		Islands islands = islands(m, place);
		if (!m.factor()) {
			return false;
		}
		double[] vr = new double[nodeCount];   // by node, node 0 the ground
		double[] vi = new double[nodeCount];
		m.back(m.rr, m.ri, place, vr, vi);
		if (islands.floating) {
			islands.shift(vr, vi);
			if (islands.explicitTies) {
				// one step of refinement on the same factors: the residual of the true equations (the leak at every node, no anchor)
				double[] rr = new double[n];
				double[] ri = new double[n];
				residual(vr, vi, islands, place, rr, ri);
				double[] dr = new double[nodeCount];
				double[] di = new double[nodeCount];
				m.solveInto(rr, ri, place, dr, di);
				for (int node = 1; node < nodeCount; node++) {
					vr[node] += dr[node];
					vi[node] += di[node];
				}
				islands.shift(vr, vi);
			}
		}
		voltage = new Complex[nodeCount];
		voltage[0] = Complex.ZERO;
		for (int node = 1; node < nodeCount; node++) {
			voltage[node] = new Complex(vr[node], vi[node]);
		}
		sourceCurrent = new Complex[sources.size()];
		for (int k = 0; k < sources.size(); k++) {
			Source s = sources.get(k);
			sourceCurrent[k] = s.emf.minus(voltage[s.plus].minus(voltage[s.minus])).dividedBy(s.z);
		}
		return true;
	}

	/**
	 * The galvanic islands: nodes joined by branches, sources and each winding's own two terminals, never across a transformer or
	 * through the ground. A floating island (no source or winding terminal on the ground, and earth ties (its leak included) below
	 * {@link #TAU} times its largest diagonal) has a common mode that the stamped matrix cannot see: next to bus conductances of 1e6 S
	 * and more, the leak is below the diagonal's precision and the island's last pivot is round-off. Each such island gets an anchor
	 * on its stiffest node's diagonal (inside the band, so the solve costs the same); after the solve it is shifted as a whole so that
	 * its own earth ties carry no net current, which is the exact answer of the leak model.
	 */
	private Islands islands(Banded m, int[] place) {
		int[] parent = new int[nodeCount];
		for (int i = 0; i < nodeCount; i++) {
			parent[i] = i;
		}
		for (Branch br : branches) {
			union(parent, br.a, br.b);
		}
		for (Source s : sources) {
			union(parent, s.plus, s.minus);
		}
		for (Transformer t : transformers) {
			union(parent, t.aPlus, t.aMinus);
			union(parent, t.bPlus, t.bMinus);
		}
		int[] island = new int[nodeCount];   // by node: its island, 0 for the ground's
		int count = 0;
		int[] idOfRoot = new int[nodeCount];
		for (int node = 1; node < nodeCount; node++) {
			int root = find(parent, node);
			if (idOfRoot[root] == 0) {
				idOfRoot[root] = ++count;
			}
			island[node] = idOfRoot[root];
		}
		Islands is = new Islands(island, count);
		for (Source s : sources) {
			groundedEnd(is, s.plus, s.minus);
		}
		for (Transformer t : transformers) {
			groundedEnd(is, t.aPlus, t.aMinus);
			groundedEnd(is, t.bPlus, t.bMinus);
		}
		int open = 0;   // islands not hard-grounded: the only ones that can float
		for (int k = 1; k <= count; k++) {
			if (!is.hard[k]) {
				open++;
			}
		}
		if (open == 0) {
			return is;
		}
		for (int node = 1; node < nodeCount; node++) {
			int k = island[node];
			if (is.hard[k]) {
				continue;
			}
			is.size[k]++;
			double d = m.diagonalSquared(place[node - 1]);
			if (d > is.stiffest[k]) {
				is.stiffest[k] = d;
				is.anchorNode[k] = node;
			}
		}
		for (int k = 1; k <= count; k++) {
			is.stiffest[k] = Math.sqrt(is.stiffest[k]);
		}
		for (Branch br : branches) {
			int node = br.a == GROUND ? br.b : br.b == GROUND ? br.a : GROUND;
			if (node != GROUND && !is.hard[island[node]]) {   // a hard-grounded island's ties do not decide anything here
				Complex y = Complex.ONE.dividedBy(impedanceOf(br));
				int k = island[node];
				is.tieRe[k] += y.re();
				is.tieIm[k] += y.im();
				is.tieAbs[k] += y.abs();
				is.ties[k]++;
			}
		}
		for (int k = 1; k <= count; k++) {
			double total = is.tieAbs[k] + is.size[k] * LEAK;
			if (!is.hard[k] && total < TAU * is.stiffest[k]) {
				is.isFloating[k] = true;
				is.floating = true;
				is.explicitTies |= is.ties[k] > 0;
				m.add(place[is.anchorNode[k] - 1], place[is.anchorNode[k] - 1], is.stiffest[k], 0);
			}
		}
		if (is.floating) {
			is.tieNodes = new ArrayList<>();
			is.tieAdmittance = new ArrayList<>();
			for (Branch br : branches) {
				int node = br.a == GROUND ? br.b : br.b == GROUND ? br.a : GROUND;
				if (node != GROUND && is.isFloating[island[node]]) {
					is.tieNodes.add(node);
					is.tieAdmittance.add(Complex.ONE.dividedBy(impedanceOf(br)));
				}
			}
		}
		return is;
	}

	private static int find(int[] parent, int node) {
		while (parent[node] != node) {
			parent[node] = parent[parent[node]];
			node = parent[node];
		}
		return node;
	}

	private static void union(int[] parent, int a, int b) {
		if (a != GROUND && b != GROUND) {
			parent[find(parent, a)] = find(parent, b);
		}
	}

	/** A source or a winding with one terminal on the ground holds the other terminal's island to earth. */
	private static void groundedEnd(Islands is, int plus, int minus) {
		if (plus == GROUND && minus != GROUND) {
			is.hard[is.island[minus]] = true;
		} else if (minus == GROUND && plus != GROUND) {
			is.hard[is.island[plus]] = true;
		}
	}

	/** The islands of one solve, indexed 1..count. */
	private static final class Islands {
		final int[] island;
		final boolean[] hard;
		final int[] size;
		final double[] stiffest;
		final int[] anchorNode;
		final double[] tieRe;
		final double[] tieIm;
		final double[] tieAbs;
		final int[] ties;
		final boolean[] isFloating;
		boolean floating;
		boolean explicitTies;
		List<Integer> tieNodes;
		List<Complex> tieAdmittance;

		Islands(int[] island, int count) {
			this.island = island;
			hard = new boolean[count + 1];
			size = new int[count + 1];
			stiffest = new double[count + 1];
			anchorNode = new int[count + 1];
			tieRe = new double[count + 1];
			tieIm = new double[count + 1];
			tieAbs = new double[count + 1];
			ties = new int[count + 1];
			isFloating = new boolean[count + 1];
		}

		/** Moves each floating island by c = -Σ y V / Σ y over its earth ties (the leak at each node and its explicit ties), so they carry no net current. */
		void shift(double[] vr, double[] vi) {
			int count = size.length - 1;
			double[] nr = new double[count + 1];
			double[] ni = new double[count + 1];
			for (int node = 1; node < vr.length; node++) {
				int k = island[node];
				if (isFloating[k]) {
					nr[k] += LEAK * vr[node];
					ni[k] += LEAK * vi[node];
				}
			}
			for (int e = 0; e < tieNodes.size(); e++) {
				int node = tieNodes.get(e);
				Complex y = tieAdmittance.get(e);
				int k = island[node];
				nr[k] += y.re() * vr[node] - y.im() * vi[node];
				ni[k] += y.re() * vi[node] + y.im() * vr[node];
			}
			double[] cr = new double[count + 1];
			double[] ci = new double[count + 1];
			for (int k = 1; k <= count; k++) {
				if (!isFloating[k]) {
					continue;
				}
				double dr = tieRe[k] + size[k] * LEAK;
				double di = tieIm[k];
				double dm = dr * dr + di * di;
				if (!(dm > 1e-300) || !Double.isFinite(dm)) {
					continue;   // the guard: ties that cancel (an inductive and a capacitive tie in resonance) set no reference
				}
				double sr = -(nr[k] * dr + ni[k] * di) / dm;
				double si = -(ni[k] * dr - nr[k] * di) / dm;
				if (Double.isFinite(sr) && Double.isFinite(si)) {
					cr[k] = sr;
					ci[k] = si;
				}
			}
			for (int node = 1; node < vr.length; node++) {
				int k = island[node];
				if (isFloating[k]) {
					vr[node] += cr[k];
					vi[node] += ci[k];
				}
			}
		}
	}

	/**
	 * The current left over at each node of the floating islands with explicit ties, b - Y V, from the components themselves (so the
	 * leak counts in full and the anchor not at all), in matrix row order. Rows of other islands are left at zero.
	 */
	private void residual(double[] vr, double[] vi, Islands is, int[] place, double[] rr, double[] ri) {
		int nodes = vr.length;
		double[] qr = new double[nodes];
		double[] qi = new double[nodes];
		for (int node = 1; node < nodes; node++) {
			qr[node] -= LEAK * vr[node];
			qi[node] -= LEAK * vi[node];
		}
		for (Branch br : branches) {
			Complex y = Complex.ONE.dividedBy(impedanceOf(br));
			flow(qr, qi, br.a, br.b, y, vr[br.a] - vr[br.b], vi[br.a] - vi[br.b], 0, 0);
		}
		for (Source s : sources) {
			Complex y = Complex.ONE.dividedBy(s.z);
			Complex inject = s.emf.times(y);
			flow(qr, qi, s.plus, s.minus, y, vr[s.plus] - vr[s.minus], vi[s.plus] - vi[s.minus], inject.re(), inject.im());
		}
		for (Transformer t : transformers) {
			Complex va = new Complex(vr[t.aPlus] - vr[t.aMinus], vi[t.aPlus] - vi[t.aMinus]);
			Complex vb = new Complex(vr[t.bPlus] - vr[t.bMinus], vi[t.bPlus] - vi[t.bMinus]);
			Complex ia = va.minus(t.tap.times(vb)).dividedBy(t.z);
			Complex ib = ia.times(t.tap.conjugate()).negate();
			qr[t.aPlus] -= ia.re();
			qi[t.aPlus] -= ia.im();
			qr[t.aMinus] += ia.re();
			qi[t.aMinus] += ia.im();
			qr[t.bPlus] -= ib.re();
			qi[t.bPlus] -= ib.im();
			qr[t.bMinus] += ib.re();
			qi[t.bMinus] += ib.im();
		}
		for (int node = 1; node < nodes; node++) {
			int k = is.island[node];
			if (is.isFloating[k] && is.ties[k] > 0) {
				rr[place[node - 1]] = qr[node];
				ri[place[node - 1]] = qi[node];
			}
		}
	}

	/** Current {@code inject} pushed into {@code a} and out of {@code b}, less what flows from a to b through {@code y} at volts (dr, di). */
	private static void flow(double[] qr, double[] qi, int a, int b, Complex y, double dr, double di, double injectRe, double injectIm) {
		double ir = injectRe - (y.re() * dr - y.im() * di);
		double ii = injectIm - (y.re() * di + y.im() * dr);
		qr[a] += ir;
		qi[a] += ii;
		qr[b] -= ir;
		qi[b] -= ii;
	}

	private static void link(List<Set<Integer>> adjacent, int a, int b) {
		if (a > 0 && b > 0 && a != b) {
			adjacent.get(a - 1).add(b - 1);
			adjacent.get(b - 1).add(a - 1);
		}
	}

	private static void stampAdmittance(Banded m, int[] place, int a, int b, Complex y) {
		if (a > 0) {
			m.add(place[a - 1], place[a - 1], y.re(), y.im());
		}
		if (b > 0) {
			m.add(place[b - 1], place[b - 1], y.re(), y.im());
		}
		if (a > 0 && b > 0) {
			m.add(place[a - 1], place[b - 1], -y.re(), -y.im());
			m.add(place[b - 1], place[a - 1], -y.re(), -y.im());
		}
	}

	/** Current into a winding's + terminal (and out of its - terminal) = ca x V_A + cb x V_B. */
	private static void stampPorts(Banded m, int[] place, Transformer t, Complex aa, Complex ab, Complex ba, Complex bb) {
		int[] rows = {t.aPlus, t.aMinus, t.bPlus, t.bMinus};
		double[] sign = {1, -1, 1, -1};
		for (int r = 0; r < 4; r++) {
			if (rows[r] == 0) {
				continue;
			}
			Complex ca = r < 2 ? aa : ba;
			Complex cb = r < 2 ? ab : bb;
			int row = place[rows[r] - 1];
			if (t.aPlus > 0) {
				m.add(row, place[t.aPlus - 1], sign[r] * ca.re(), sign[r] * ca.im());
			}
			if (t.aMinus > 0) {
				m.add(row, place[t.aMinus - 1], -sign[r] * ca.re(), -sign[r] * ca.im());
			}
			if (t.bPlus > 0) {
				m.add(row, place[t.bPlus - 1], sign[r] * cb.re(), sign[r] * cb.im());
			}
			if (t.bMinus > 0) {
				m.add(row, place[t.bMinus - 1], -sign[r] * cb.re(), -sign[r] * cb.im());
			}
		}
	}

	private static int[] reverseCuthillMcKee(List<Set<Integer>> adjacent, int n) {
		int[] degree = new int[n];
		for (int i = 0; i < n; i++) {
			degree[i] = adjacent.get(i).size();
		}
		boolean[] seen = new boolean[n];
		int[] order = new int[n];
		int count = 0;
		while (count < n) {
			int start = -1;
			for (int i = 0; i < n; i++) {
				if (!seen[i] && (start < 0 || degree[i] < degree[start])) {
					start = i;
				}
			}
			int head = count;
			order[count++] = start;
			seen[start] = true;
			while (head < count) {
				int here = order[head++];
				List<Integer> next = new ArrayList<>();
				for (int j : adjacent.get(here)) {
					if (!seen[j]) {
						seen[j] = true;
						next.add(j);
					}
				}
				next.sort((p, q) -> Integer.compare(degree[p], degree[q]));
				for (int j : next) {
					order[count++] = j;
				}
			}
		}
		for (int i = 0, j = n - 1; i < j; i++, j--) {
			int swap = order[i];
			order[i] = order[j];
			order[j] = swap;
		}
		return order;
	}

	/** A complex banded matrix with its right-hand side, solved in place by LU without pivoting (the matrix is a diagonally strong admittance matrix). */
	private static final class Banded {
		private final int n;
		private final int band;
		private final int width;
		private final double[] re;
		private final double[] im;
		private final double[] rr;
		private final double[] ri;

		Banded(int n, int band) {
			this.n = n;
			this.band = band;
			this.width = 2 * band + 1;
			this.re = new double[n * width];
			this.im = new double[n * width];
			this.rr = new double[n];
			this.ri = new double[n];
		}

		void add(int row, int col, double r, double i) {
			int at = row * width + (col - row + band);
			re[at] += r;
			im[at] += i;
		}

		void addRhs(int row, double r, double i) {
			rr[row] += r;
			ri[row] += i;
		}

		/** The squared size of a diagonal entry as stamped. */
		double diagonalSquared(int row) {
			int d = row * width + band;
			return re[d] * re[d] + im[d] * im[d];
		}

		/**
		 * LU in place: U above and on the diagonal, L's multipliers below it (its unit diagonal not stored). The stamped right-hand side
		 * is carried through at the same time, so {@link #back} finishes its solve; {@link #solveInto} solves any other one.
		 */
		boolean factor() {
			for (int k = 0; k < n; k++) {
				int kk = k * width + band;
				double pr = re[kk];
				double pi = im[kk];
				double pm = pr * pr + pi * pi;
				if (pm < 1e-60) {
					// a zero pivot that the floating-island anchor did not cover: the leak goes back
					re[kk] = pr = LEAK;
					im[kk] = pi = 0;
					pm = pr * pr;
				}
				int last = Math.min(n - 1, k + band);
				for (int i = k + 1; i <= last; i++) {
					int ik = i * width + (k - i + band);
					double ar = re[ik];
					double ai = im[ik];
					if (ar == 0 && ai == 0) {
						continue;
					}
					double fr = (ar * pr + ai * pi) / pm;
					double fi = (ai * pr - ar * pi) / pm;
					re[ik] = fr;   // the multiplier, kept for a later right-hand side
					im[ik] = fi;
					for (int j = k + 1; j <= last; j++) {
						int ij = i * width + (j - i + band);
						int kj = k * width + (j - k + band);
						re[ij] -= fr * re[kj] - fi * im[kj];
						im[ij] -= fr * im[kj] + fi * re[kj];
					}
					rr[i] -= fr * rr[k] - fi * ri[k];   // the stamped right-hand side, eliminated as it goes
					ri[i] -= fr * ri[k] + fi * rr[k];
				}
			}
			return true;
		}

		/** Solves the factored matrix for another right-hand side in row order ({@code br}, {@code bi}, left as they are) into node order. */
		void solveInto(double[] br, double[] bi, int[] place, double[] outR, double[] outI) {
			double[] xr = br.clone();
			double[] xi = bi.clone();
			for (int k = 0; k < n; k++) {   // forward: L y = b
				double yr = xr[k];
				double yi = xi[k];
				if (yr == 0 && yi == 0) {
					continue;
				}
				int last = Math.min(n - 1, k + band);
				for (int i = k + 1; i <= last; i++) {
					int ik = i * width + (k - i + band);
					double fr = re[ik];
					double fi = im[ik];
					if (fr == 0 && fi == 0) {
						continue;
					}
					xr[i] -= fr * yr - fi * yi;
					xi[i] -= fr * yi + fi * yr;
				}
			}
			back(xr, xi, place, outR, outI);
		}

		/** Back substitution, U x = y, in place on ({@code xr}, {@code xi}) in row order, the answer copied out in node order. */
		void back(double[] xr, double[] xi, int[] place, double[] outR, double[] outI) {
			for (int row = n - 1; row >= 0; row--) {
				double sr = xr[row];
				double si = xi[row];
				int last = Math.min(n - 1, row + band);
				for (int j = row + 1; j <= last; j++) {
					int rj = row * width + (j - row + band);
					sr -= re[rj] * xr[j] - im[rj] * xi[j];
					si -= re[rj] * xi[j] + im[rj] * xr[j];
				}
				int d = row * width + band;
				double dm = re[d] * re[d] + im[d] * im[d];
				xr[row] = (sr * re[d] + si * im[d]) / dm;
				xi[row] = (si * re[d] - sr * im[d]) / dm;
			}
			for (int node = 1; node <= n; node++) {
				outR[node] = xr[place[node - 1]];
				outI[node] = xi[place[node - 1]];
			}
		}
	}

	/** Phasor volts at a node. */
	public Complex voltage(int node) {
		return voltage[node];
	}

	/** Phasor volts across two nodes. */
	public Complex across(int plus, int minus) {
		return voltage[plus].minus(voltage[minus]);
	}

	/** Phasor current through a branch from its {@code a} end to its {@code b} end. */
	public Complex current(int branchId) {
		Branch br = branches.get(branchId);
		return voltage[br.a].minus(voltage[br.b]).dividedBy(impedanceOf(br));
	}

	/** Phasor current a source pushes out of its + terminal into the circuit. */
	public Complex sourceCurrent(int sourceId) {
		return sourceCurrent[sourceId];
	}

	/** Phasor current into winding A's + terminal of a transformer, and out of its - terminal. */
	public Complex transformerCurrentA(int transformerId) {
		Transformer t = transformers.get(transformerId);
		Complex va = voltage[t.aPlus].minus(voltage[t.aMinus]);
		Complex vb = voltage[t.bPlus].minus(voltage[t.bMinus]);
		return va.minus(t.tap.times(vb)).dividedBy(t.z);
	}

	/** Phasor current into winding B's + terminal of a transformer, and out of its - terminal. */
	public Complex transformerCurrentB(int transformerId) {
		return transformerCurrentA(transformerId).times(transformers.get(transformerId).tap.conjugate()).negate();
	}

	/** Complex power a source delivers, in VA: S = V I*. Real part is watts, imaginary part is vars. */
	public Complex sourcePower(int sourceId) {
		Source s = sources.get(sourceId);
		return voltage[s.plus].minus(voltage[s.minus]).times(sourceCurrent[sourceId].conjugate());
	}
}
