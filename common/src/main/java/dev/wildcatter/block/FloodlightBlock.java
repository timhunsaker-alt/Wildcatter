package dev.wildcatter.block;

import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.item.PowerMeterItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The floodlight (docs/yard-light.md; Tim, 2026-12-15): a Lithonia RSXF2 LED flood, P4. DECIDED Y4 (a): it bolts onto a wood pole's
 * side (the round-pole tilt arm) or onto any sturdy face of a solid block by its steel yoke (a wall, a ceiling, a floor, a steel
 * member), and drops when what holds it goes. {@code face} is where it is fixed (floor, wall, ceiling), {@code facing} the way it aims:
 * on a wall, away from the wall. Fed like the electric lamp, on the LOW or the INDUSTRIAL tier (DECIDED Y2 (c)).
 */
public class FloodlightBlock extends BaseEntityBlock {
	public static final EnumProperty<AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final VoxelShape FLOOR = Block.box(1, 0, 1, 15, 12, 15);
	private static final VoxelShape CEILING = Block.box(1, 4, 1, 15, 16, 15);
	/** On a wall, by the way it aims (the wall behind it). */
	private static final VoxelShape[] WALL = new VoxelShape[4];

	static {
		WALL[Direction.NORTH.get2DDataValue()] = Block.box(1, 3, 3, 15, 13, 16);
		WALL[Direction.SOUTH.get2DDataValue()] = Block.box(1, 3, 0, 15, 13, 13);
		WALL[Direction.WEST.get2DDataValue()] = Block.box(3, 3, 1, 16, 13, 15);
		WALL[Direction.EAST.get2DDataValue()] = Block.box(0, 3, 1, 13, 13, 15);
	}

	public FloodlightBlock(Properties properties) {
		super(properties.noOcclusion());
		registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.WALL).setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACE, FACING, LIT);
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

	/** The side of its cell it is fixed to: down on a floor, up on a ceiling, behind it on a wall. */
	public static Direction support(BlockState state) {
		return switch (state.getValue(FACE)) {
			case FLOOR -> Direction.DOWN;
			case CEILING -> Direction.UP;
			default -> state.getValue(FACING).getOpposite();
		};
	}

	/** A wood pole beside it on a wall, or a sturdy face of the block it is fixed to. */
	public static boolean held(LevelReader level, BlockPos pos, BlockState state) {
		Direction side = support(state);
		BlockPos at = pos.relative(side);
		BlockState there = level.getBlockState(at);
		if (side.getAxis().isHorizontal() && WoodPoleBlock.isPole(there)) {
			return true;
		}
		return there.isFaceSturdy(level, at, side.getOpposite());
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		BlockState state = switch (clicked) {
			case UP -> defaultBlockState().setValue(FACE, AttachFace.FLOOR).setValue(FACING, context.getHorizontalDirection());
			case DOWN -> defaultBlockState().setValue(FACE, AttachFace.CEILING).setValue(FACING, context.getHorizontalDirection());
			default -> defaultBlockState().setValue(FACE, AttachFace.WALL).setValue(FACING, clicked);
		};
		return held(context.getLevel(), context.getClickedPos(), state) ? state : null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return held(level, pos, state);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		// what holds it has gone: it comes down on the next tick and drops (a pole or a big part taken down suppresses the drops of a
		// shape update, so it is not simply replaced with air here)
		if (direction == support(state) && !held(level, pos, state)) {
			ticks.scheduleTick(pos, this, 1);
		}
		return state;
	}

	@Override
	protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, RandomSource random) {
		if (!held(level, pos, state)) {
			level.destroyBlock(pos, true);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
		CircuitManager.markDirty(level);
		if (!level.isClientSide() && !held(level, pos, state)) {
			level.destroyBlock(pos, true);   // a pole taken down without a shape update still brings it down
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACE)) {
			case FLOOR -> FLOOR;
			case CEILING -> CEILING;
			default -> WALL[state.getValue(FACING).get2DDataValue()];
		};
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, pos, player);
		return read != null ? read : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FloodlightBlockEntity light) {
			player.sendOverlayMessage(light.inspect());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FloodlightBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, dev.wildcatter.WildcatterBlocks.FLOODLIGHT_ENTITY, FloodlightBlockEntity::tick);
	}
}
