package dev.wildcatter.block;

import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.item.PowerMeterItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Ground detector lamps on a 480 V (400 V IEC) ungrounded system (Phase 24c, NEC 250.21(B); docs/multiblocks/grounding-bank.md): a
 * small wall enclosure with three lamps in a row, A, B and C, each from its phase to earth. Its back, against the wall, takes the
 * cable. Healthy, all three glow equally at about a third; a ground on one phase darkens its lamp and brightens the other two.
 * {@link #LAMP_A} to {@link #LAMP_C}: 0 dark, 1 dim, 2 bright.
 */
public class GroundDetectorBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final IntegerProperty LAMP_A = IntegerProperty.create("lamp_a", 0, 2);
	public static final IntegerProperty LAMP_B = IntegerProperty.create("lamp_b", 0, 2);
	public static final IntegerProperty LAMP_C = IntegerProperty.create("lamp_c", 0, 2);
	public static final IntegerProperty[] LAMPS = {LAMP_A, LAMP_B, LAMP_C};

	public GroundDetectorBlock(Properties properties) {
		super(properties.noOcclusion());
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LAMP_A, 0).setValue(LAMP_B, 0).setValue(LAMP_C, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LAMP_A, LAMP_B, LAMP_C);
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

	/** On the wall it was clicked on, facing out of it; clicked on a floor or ceiling, its front toward the player. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		Direction front = clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(FACING, front);
	}

	/** The enclosure, 0.45 wide, 0.3 high and 0.15 deep (proposed), its back flat on the wall at mid-height. */
	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case SOUTH -> Block.box(4.4, 5.6, 0, 11.6, 10.4, 2.4);
			case WEST -> Block.box(13.6, 5.6, 4.4, 16, 10.4, 11.6);
			case EAST -> Block.box(0, 5.6, 4.4, 2.4, 10.4, 11.6);
			default -> Block.box(4.4, 5.6, 13.6, 11.6, 10.4, 16);
		};
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, pos, player);
		return read != null ? read : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GroundDetectorBlockEntity detector) {
			player.sendOverlayMessage(detector.inspect());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
		CircuitManager.markDirty(level);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GroundDetectorBlockEntity(pos, state);
	}
}
