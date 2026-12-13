package dev.wildcatter.control;

import dev.wildcatter.block.PipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A valve in a run of pipe: it joins as a pipe does, and a run stops at one that is shut (docs/multiblocks/plc.md). */
public class ValveBlock extends PipeBlock implements EntityBlock {
	public enum Type {
		/** Air to move, a spring when air is lost; a positioner on 4-20 mA. */
		CONTROL,
		/** Air to open, a spring to close; a solenoid on a relay. */
		ON_OFF,
		/** A 480 V actuator: stays put on lost power. */
		MOTOR_OPERATED
	}

	private final Type type;

	public ValveBlock(Properties properties, Kind kind, Type type) {
		super(properties, kind);
		this.type = type;
	}

	public Type type() {
		return type;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ValveBlockEntity valve) {
			if (player.isShiftKeyDown()) {
				valve.toggleFailMode();
			} else {
				valve.hand();
			}
			player.sendOverlayMessage(valve.inspect());
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Which side of the valve its actuator, and so its terminal box, is on: the top on a level run, else a side at right angles to
	 * the pipe (north, east, south or west, the first with no end of pipe on it).
	 */
	public static net.minecraft.core.Direction actuatorFace(BlockState state) {
		if (dev.wildcatter.block.PipeBlock.joined(state, net.minecraft.core.Direction.UP) || dev.wildcatter.block.PipeBlock.joined(state, net.minecraft.core.Direction.DOWN)) {
			for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[] {net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.EAST,
					net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.WEST}) {
				if (!dev.wildcatter.block.PipeBlock.joined(state, side)) {
					return side;
				}
			}
		}
		return net.minecraft.core.Direction.UP;
	}

	/** When the pipe round it moves its actuator, the cables beside it look again. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block neighborBlock,
			net.minecraft.world.level.redstone.@Nullable Orientation orientation, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
		BlockState now = level.getBlockState(pos);
		if (type == Type.MOTOR_OPERATED && now.getBlock() == this && actuatorFace(now) != actuatorFace(state)) {
			level.updateNeighborsAt(pos, this);
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ValveBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() || type != dev.wildcatter.WildcatterBlocks.VALVE_ENTITY ? null : (l, p, s, e) -> ValveBlockEntity.tick(l, p, s, (ValveBlockEntity) e);
	}
}
