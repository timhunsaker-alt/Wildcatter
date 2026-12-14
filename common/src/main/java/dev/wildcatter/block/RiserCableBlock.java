package dev.wildcatter.block;

import dev.wildcatter.energy.Voltage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Three-phase cable that can be run up a pole as a riser (Phase 24b): the 4.16 kV, 12.47 kV and 138 kV cables. Each cell can carry the
 * riser guard (a U-guard over the cable at the pole's foot, NESC Rule 239D: ground to 8 ft, three cells), drawn on the side away from
 * the pole: {@link #GUARDED} names the side its pole is on, or {@code none}. Appearance only (DECIDED 6 (b), Tim, 2026-12-14): the
 * cable is insulated and never shocks, guarded or not.
 */
public class RiserCableBlock extends MultiCableBlock {
	/** Where a fitted riser guard's pole is (the guard is strapped to it, over the cable), or none. */
	public enum Guard implements StringRepresentable {
		NONE, NORTH, EAST, SOUTH, WEST;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}

		public static Guard toward(Direction side) {
			return switch (side) {
				case NORTH -> NORTH;
				case EAST -> EAST;
				case SOUTH -> SOUTH;
				case WEST -> WEST;
				default -> NONE;
			};
		}
	}

	public static final EnumProperty<Guard> GUARDED = EnumProperty.create("guarded", Guard.class);
	/** A guard covers ground to 8 ft (2.44 m; NESC 239D): three cells. */
	public static final int GUARD_CELLS = 3;

	public RiserCableBlock(Properties properties, Voltage voltage) {
		super(properties, voltage, false);
		registerDefaultState(defaultBlockState().setValue(GUARDED, Guard.NONE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(GUARDED);
	}

	public static boolean guarded(BlockState state) {
		return state.getBlock() instanceof RiserCableBlock && state.getValue(GUARDED) != Guard.NONE;
	}

	/** The side of {@code pos} its pole is on, or null with no pole beside it. */
	public static Direction poleSide(BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (WoodPoleBlock.isPole(level.getBlockState(pos.relative(side)))) {
				return side;
			}
		}
		return null;
	}

	/**
	 * Why a guard cannot go on the riser at {@code pos} (the lowest of its three cells), or null if it can: three cells of one riser cable
	 * in a vertical run, at its foot, unguarded, with a pole beside the lowest.
	 */
	public static String whyNot(BlockGetter level, BlockPos pos) {
		BlockState bottom = level.getBlockState(pos);
		if (!(bottom.getBlock() instanceof RiserCableBlock)) {
			return "A riser guard goes on a 4.16 kV, 12.47 kV or 138 kV cable riser.";
		}
		if (level.getBlockState(pos.below()).getBlock() == bottom.getBlock()) {
			return "Fit the riser guard at the foot of the riser: right-click its lowest cable.";
		}
		for (int k = 0; k < GUARD_CELLS; k++) {
			BlockState there = level.getBlockState(pos.above(k));
			if (there.getBlock() != bottom.getBlock()) {
				return "A riser guard needs " + GUARD_CELLS + " cells of cable in a vertical run (ground to 8 ft); this run has " + k + ".";
			}
			if (guarded(there)) {
				return "This riser already has its guard.";
			}
		}
		if (poleSide(level, pos) == null) {
			return "A riser guard is strapped to a pole: the riser must run up beside one.";
		}
		return null;
	}

	/** Fits the guard on the three cells from {@code pos} up, on the side away from the pole. Call after {@link #whyNot}. */
	public static void fit(Level level, BlockPos pos) {
		Guard guard = Guard.toward(poleSide(level, pos));
		for (int k = 0; k < GUARD_CELLS; k++) {
			BlockState there = level.getBlockState(pos.above(k));
			level.setBlock(pos.above(k), there.setValue(GUARDED, guard), Block.UPDATE_CLIENTS);
		}
	}

	/** The guarded cells of the guard that covers {@code pos}: the run of guarded cells through it, at most three either way. */
	public static List<BlockPos> guardCells(BlockGetter level, BlockPos pos) {
		List<BlockPos> out = new ArrayList<>();
		for (int d : new int[] {-1, 1}) {
			for (int k = 1; k < GUARD_CELLS; k++) {
				BlockPos at = pos.above(d * k);
				if (!guarded(level.getBlockState(at))) {
					break;
				}
				out.add(at);
			}
		}
		return out;
	}

	/** Takes the guard off the cells of the one covering {@code pos} (not {@code pos} itself, which the caller handles). */
	public static void clearOthers(Level level, BlockPos pos) {
		for (BlockPos at : guardCells(level, pos)) {
			level.setBlock(at, level.getBlockState(at).setValue(GUARDED, Guard.NONE), Block.UPDATE_CLIENTS);
		}
	}
}
