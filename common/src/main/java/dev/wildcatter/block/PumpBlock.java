package dev.wildcatter.block;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.item.PowerMeterItem;
import dev.wildcatter.safety.Shock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** An electric water pump. Put it against water, wire it for 110 V, and run pipes to the boilers. */
public class PumpBlock extends BaseEntityBlock implements PipeBlock.Nozzles, TerminalBox {
	/** Turned with a blueprint, so its port goes round with the pipes and cables laid to it. */
	@Override
	protected net.minecraft.world.level.block.state.BlockState rotate(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected net.minecraft.world.level.block.state.BlockState mirror(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** Real ports (docs/ports.md): the discharge, top centre of an end-suction pump; the suction is open to the water it stands in. */
	@Override
	public boolean nozzleAt(net.minecraft.world.level.BlockGetter level, BlockPos pos, BlockState state, net.minecraft.core.Direction face, PipeBlock.Kind kind) {
		return kind == PipeBlock.Kind.WATER && face == net.minecraft.core.Direction.UP;
	}

	/** The motor's conduit box, on its right side as you face its front (tools/models/starter_plant.py). */
	@Override
	public net.minecraft.core.Direction terminalFace(BlockState state) {
		return state.getValue(FACING).getClockWise();
	}

	@Override
	public net.minecraft.world.phys.Vec3 terminalBox(BlockState state) {
		return TerminalBox.turned(0.6, 0.28, 0.29, state.getValue(FACING));
	}

	/** Which way its motor end faces at true size (docs/multiblocks/building-gear.md). */
	public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction> FACING = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

	public PumpBlock(Properties properties) {
		super(properties.noOcclusion());   // its model is smaller than a cube: it must not hide its neighbours' faces
	}

	@Override
	protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PumpBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, WildcatterBlocks.PUMP_ENTITY, level.isClientSide() ? (l, p, st, be) -> dev.wildcatter.kinetic.RunningSound.clientTick(be) : PumpBlockEntity::tick);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, pos, player);
		return read != null ? read : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PumpBlockEntity pump) {
			if (!Shock.touch((ServerLevel) level, pos, player, this == WildcatterBlocks.PROCESS_WATER_PUMP ? Voltage.INDUSTRIAL : Voltage.LOW, pump.isLive())) {
				player.sendOverlayMessage(pump.inspect());
			}
		}
		return InteractionResult.SUCCESS;
	}
}
