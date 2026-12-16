package dev.wildcatter.block;

import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.energy.ElectricalStandard;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Thin wires for single- and split-phase runs (docs/thin-wires-plan.md; Tim, 2026-12-16). A {@code cable_lv}, {@code single_phase_cable}
 * or residential {@code branch_cable} carrying one hot or two is drawn as its conductors side by side in one flat row (DECIDED T4 (b)):
 * hot A, N, G, or hot A, N, hot B, G (the ground drawn, T3 (a)). Three phases keep the chunky cable.
 *
 * The models come from tools/thin_wires.py, with the same numbers as here: the strand is 1, 1.5, 2 or 2.5 px by gauge (T6 (a)); the
 * row lies along x on a north-south run and along z on an east-west or vertical one, so neighbouring cells meet strand to strand. The
 * outline and collision are the row's bounding box, at least 2 px thick (T7 (b)), and the junction box where three arms or more meet.
 */
public final class ThinWires {
	/** How a thin-capable cable is drawn: today's cable, or its conductors as thin wires. */
	public enum Look implements StringRepresentable {
		CABLE, ONE_HOT, TWO_HOTS;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** The strands in the row, in order (tools/thin_wires.py LOOKS); none for the cable. */
		public List<Conductor> strands() {
			return switch (this) {
				case CABLE -> List.of();
				case ONE_HOT -> List.of(Conductor.A, Conductor.N, Conductor.G);
				case TWO_HOTS -> List.of(Conductor.A, Conductor.N, Conductor.B, Conductor.G);
			};
		}

		/** What the readout calls it. */
		public String system() {
			return switch (this) {
				case CABLE -> "cable";
				case ONE_HOT -> "one hot and neutral";
				case TWO_HOTS -> "two hots and neutral";
			};
		}
	}

	/** A strand's width in pixels by gauge (DECIDED T6 (a)); a lone wire is drawn the same (WireShape). */
	public static final double[] STRAND = {1.0, 1.5, 2.0, 2.5};
	/** The thinnest outline (DECIDED T7 (b)): a strand of a pixel is hard to aim at. */
	public static final double MIN_OUTLINE = 2.0;
	private static final VoxelShape[][][] SHAPES = new VoxelShape[Look.values().length][4][64];
	private static final VoxelShape[][][] ALONG = new VoxelShape[Look.values().length][4][3];

	static {
		for (Look look : Look.values()) {
			if (look == Look.CABLE) {
				continue;
			}
			for (int g = 0; g < 4; g++) {
				for (int mask = 0; mask < 64; mask++) {
					SHAPES[look.ordinal()][g][mask] = build(look, g, mask);
				}
				for (Direction.Axis axis : Direction.Axis.values()) {
					int ends = axis == Direction.Axis.X ? bit(Direction.WEST) | bit(Direction.EAST)
							: axis == Direction.Axis.Y ? bit(Direction.DOWN) | bit(Direction.UP) : bit(Direction.NORTH) | bit(Direction.SOUTH);
					ALONG[look.ordinal()][g][axis.ordinal()] = build(look, g, ends);
				}
			}
		}
	}

	private ThinWires() {
	}

	private static int bit(Direction side) {
		return 1 << side.ordinal();
	}

	/** The centre of strand {@code i} of {@code n} across the row, in pixels from the cell's middle (tools/thin_wires.py offsets). */
	public static double offset(int i, int n, double w) {
		return -n * w / 2 + w * (i + 0.5);
	}

	/** The axis the row lies along on an arm toward {@code side}: x on a north-south arm, z on an east-west or vertical one. */
	public static Direction.Axis rowAxis(Direction side) {
		return side.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
	}

	/**
	 * Where strand {@code i}'s centre crosses the face toward {@code side}, in pixels (0-16) on the cell's face: the two coordinates
	 * across the arm, x then y then z with the arm's own axis left out. Two cells meet strand to strand when a face and its neighbour's
	 * opposite face give the same pair (ThinWiresTest).
	 */
	public static double[] faceCentre(Direction side, int i, int n, double w) {
		double[] c = {8, 8, 8};
		c[rowAxis(side).ordinal()] = 8 + offset(i, n, w);
		int a = side.getAxis().ordinal();
		double[] out = new double[2];
		int k = 0;
		for (int axis = 0; axis < 3; axis++) {
			if (axis != a) {
				out[k++] = c[axis];
			}
		}
		return out;
	}

	/** The outline of a thin run at its look, gauge and arms. */
	public static VoxelShape shape(Look look, ConductorSize.Gauge gauge, int mask) {
		return SHAPES[look.ordinal()][gauge.ordinal()][mask];
	}

	/** The outline of a branch cable's thin run along its axis. */
	public static VoxelShape along(Look look, ConductorSize.Gauge gauge, Direction.Axis axis) {
		return ALONG[look.ordinal()][gauge.ordinal()][axis.ordinal()];
	}

	private static VoxelShape build(Look look, int g, int mask) {
		int n = look.strands().size();
		double w = STRAND[g];
		double row = n * w;
		double t = Math.max(w, MIN_OUTLINE);
		int arms = Integer.bitCount(mask);
		VoxelShape shape = Shapes.empty();
		int drawn = mask == 0 ? bit(Direction.NORTH) | bit(Direction.SOUTH) : mask;
		for (Direction side : Direction.values()) {
			if ((drawn & bit(side)) == 0) {
				continue;
			}
			// from the face past the middle by half the row, so an end or a bend has its corner
			double[] lo = new double[3];
			double[] hi = new double[3];
			for (int k = 0; k < 3; k++) {
				lo[k] = 8 - t / 2;
				hi[k] = 8 + t / 2;
			}
			int r = rowAxis(side).ordinal();
			lo[r] = 8 - Math.max(row, MIN_OUTLINE) / 2;
			hi[r] = 8 + Math.max(row, MIN_OUTLINE) / 2;
			int a = side.getAxis().ordinal();
			if (side.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
				lo[a] = 8 - row / 2;
				hi[a] = 16;
			} else {
				lo[a] = 0;
				hi[a] = 8 + row / 2;
			}
			shape = Shapes.or(shape, Block.box(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]));
		}
		if (arms >= 3) {
			boolean tall = (mask & (bit(Direction.UP) | bit(Direction.DOWN))) != 0;
			double b = Math.max(4.0, row + 1);
			double h = tall ? b : Math.max(2.0, w + 1);
			shape = Shapes.or(shape, Block.box(8 - b / 2, 8 - h / 2, 8 - b / 2, 8 + b / 2, 8 + h / 2, 8 + b / 2));
		}
		return shape.optimize();
	}

	/**
	 * The look a run takes from which of its phase conductors are live (DECIDED T2 (b)): one hot, two hots on a split-phase (NA) world,
	 * otherwise the cable (three phases, or two on an IEC world, T8 (b)). Null when nothing is live: the look it had stays.
	 */
	public static Look fromLive(boolean a, boolean b, boolean c, ElectricalStandard standard) {
		int hots = (a ? 1 : 0) + (b ? 1 : 0) + (c ? 1 : 0);
		return fromCount(hots, standard);
	}

	private static Look fromCount(int hots, ElectricalStandard standard) {
		return switch (hots) {
			case 0 -> null;
			case 1 -> Look.ONE_HOT;
			case 2 -> standard.splitPhase() ? Look.TWO_HOTS : Look.CABLE;
			default -> Look.CABLE;
		};
	}
}
