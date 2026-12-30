package dev.wildcatter.block;

import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.item.PowerMeterItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The 12.47 kV (11 kV IEC) cold-shrink outdoor cable termination, IEEE 48 Class 1, 15 kV, four skirts (3M QT-II), one phase (Phase 24b,
 * docs/multiblocks/terminations.md). One block hung on a wood pole's side as the fused cutout is, facing away from the pole; it drops
 * when its pole goes. The cable comes up beneath it; the lead from the pin lands on its top lug. Right-click with an empty hand to step
 * its phase (A, B, C), as a bare wire's; sneak to read it.
 */
public class TerminationBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** The one phase it carries: A, B or C, chosen as the bare wires choose theirs. */
	public static final EnumProperty<Conductor> CONDUCTOR = EnumProperty.create("conductor", Conductor.class, Conductor.A, Conductor.B, Conductor.C);
	private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 14, 11);

	public TerminationBlock(Properties properties) {
		super(properties.noOcclusion());
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CONDUCTOR, Conductor.A));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, CONDUCTOR, WireShape.COLOURS);   // COLOURS: its phase tape in the world's standard (docs/thin-wires-plan.md §9)
	}

	/** Turned with a blueprint, so it keeps to what holds or feeds it. */
	@Override
	protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** Facing away from the pole beside it (its bracket on the pole), or the way the player looks if there is none. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction facing = context.getHorizontalDirection();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (WoodPoleBlock.isPole(context.getLevel().getBlockState(context.getClickedPos().relative(side)))) {
				facing = side.getOpposite();
				break;
			}
		}
		return WireShape.colours(defaultBlockState().setValue(FACING, facing));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, pos, player);
		return read != null ? read : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return stepPhase(level, pos, player);
	}

	/**
	 * Empty hand: the next phase (A, B, C) on every cell of the termination, unless a lead is on it (take it down first, as an insulator
	 * asks); sneaking, its readout.
	 */
	static InteractionResult stepPhase(Level level, BlockPos pos, Player player) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide() || !(dev.wildcatter.multiblock.BigParts.entity(level, pos) instanceof TerminationBlockEntity end)) {
			return InteractionResult.SUCCESS;
		}
		if (player.isShiftKeyDown()) {
			player.sendOverlayMessage(end.inspect());
		} else if (!end.leadsIn().isEmpty()) {
			player.sendOverlayMessage(Component.literal("Take its lead down before changing its phase. ").append(end.inspect()));
		} else {
			Conductor next = switch (end.phase()) {
				case A -> Conductor.B;
				case B -> Conductor.C;
				default -> Conductor.A;
			};
			for (BlockPos cell : dev.wildcatter.multiblock.BigParts.cellsAt(level, pos)) {
				BlockState there = level.getBlockState(cell);
				if (there.hasProperty(CONDUCTOR)) {
					level.setBlock(cell, there.setValue(CONDUCTOR, next), 3);
				}
			}
			CircuitManager.markDirty(level);
			player.sendOverlayMessage(Component.literal(ConductorColours.marked(next)));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
		CircuitManager.markDirty(level);
		// hung on a pole, it comes down with it
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TerminationBlockEntity end && end.hung() && !WoodPoleBlock.poleBeside(level, pos)) {
			level.destroyBlock(pos, true);
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TerminationBlockEntity(pos, state);
	}
}
