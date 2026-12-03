package dev.wildcatter.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A wire or cable whose lead on a side can be lifted off its terminal with the terminal screwdriver (docs/wrench.md). A lifted side
 * has no arm, no lug or gland, and no connection: {@code hasPort} and {@code build} skip it. The mask is saved as "lifted".
 */
public interface Leads {
	/** One bit per {@link Direction#ordinal()}. */
	int liftedMask();

	void setLiftedMask(int mask);

	/** True if the piece reads more than {@link dev.wildcatter.Tuning#LIVE_WORK_VOLTS}: the screwdriver refuses it. */
	boolean live();

	default boolean lifted(Direction side) {
		return (liftedMask() & 1 << side.ordinal()) != 0;
	}

	/** The sides lifted, for a readout: "not landed: north, east", or empty. */
	default String notLanded() {
		java.util.List<String> sides = new java.util.ArrayList<>();
		for (Direction side : Direction.values()) {
			if (lifted(side)) {
				sides.add(side.getName());
			}
		}
		return sides.isEmpty() ? "" : "not landed: " + String.join(", ", sides);
	}

	/** True if the side of the piece at {@code pos} (in the world, not a cached copy) has a lead lifted. */
	static boolean liftedAt(net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
		return level.getBlockEntity(pos) instanceof Leads leads && leads.lifted(side);
	}

	/**
	 * The terminal screwdriver on {@code side} of the wire or cable at {@code pos}: lifts a landed lead, or lands a lifted one. Wire to
	 * wire or cable to cable, both pieces change together. Refuses a live piece. Returns what was done, or empty if it is not a lead.
	 */
	static String toggle(Level level, BlockPos pos, Direction side) {
		if (!(level.getBlockEntity(pos) instanceof Leads leads)) {
			return "";
		}
		BlockPos nextPos = pos.relative(side);
		Leads other = level.getBlockEntity(nextPos) instanceof Leads l ? l : null;
		if (leads.live() || other != null && other.live()) {
			return "Live: de-energise it first";
		}
		BlockState state = level.getBlockState(pos);
		boolean lift;
		if (leads.lifted(side)) {
			lift = false;
		} else if (state.hasProperty(WireShape.ARMS.get(side)) && state.getValue(WireShape.ARMS.get(side))) {
			lift = true;
		} else {
			return "Nothing lands on the " + side.getName() + " side";
		}
		set(leads, side, lift);
		if (other != null && (lift || other.lifted(side.getOpposite()))) {
			set(other, side.getOpposite(), lift);
		}
		refresh(level, pos);
		if (other != null) {
			refresh(level, nextPos);
		}
		dev.wildcatter.circuit.CircuitManager.markDirty(level);
		return lift ? "Lead lifted: " + side.getName() + " is not landed" : "Lead landed: " + side.getName();
	}

	private static void set(Leads leads, Direction side, boolean lift) {
		int bit = 1 << side.ordinal();
		leads.setLiftedMask(lift ? leads.liftedMask() | bit : leads.liftedMask() & ~bit);
	}

	/** Redraws the arms of the wire or cable at {@code pos}. */
	static void refresh(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		BlockState updated = state.getBlock() instanceof CableBlock wire ? wire.withArms(state, level, pos)
				: state.getBlock() instanceof MultiCableBlock cable ? cable.withArms(state, level, pos) : state;
		if (updated != state) {
			level.setBlock(pos, updated, net.minecraft.world.level.block.Block.UPDATE_ALL);
		}
	}
}
