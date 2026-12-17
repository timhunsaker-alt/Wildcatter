package dev.wildcatter.block;

import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.item.PowerMeterItem;
import dev.wildcatter.multiblock.BigParts;
import dev.wildcatter.multiblock.Footprint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * The 138 kV (132 kV IEC) outdoor cable termination: a composite-insulator termination of the 123-145 kV class (IEC 60840; NKT TD
 * 123-145, about 1.955 m), one phase (Phase 24b, docs/multiblocks/terminations.md). One item placed upright fills a 1 x 2 x 1 column of
 * two distinct parts: the base (cable entry, stress-cone housing and mounting plate; the main cell) and the insulator body with its
 * top lug. It stands on what is below it; breaking either cell drops the one item and removes both (BigParts). Right-click with an
 * empty hand to step its phase; sneak to read it.
 */
public class TerminationColumnBlock extends BigPartBlock {
	public static final Footprint COLUMN = Footprint.box(1, 2, 1, 0, 0);

	public TerminationColumnBlock(Properties properties) {
		super(properties, COLUMN, "termination_hv");
		registerDefaultState(defaultBlockState().setValue(TerminationBlock.CONDUCTOR, Conductor.A));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TerminationBlock.CONDUCTOR, WireShape.COLOURS);   // COLOURS: its phase tape in the world's standard (docs/thin-wires-plan.md §9)
	}

	@Override
	public BlockState placementState(BlockPlaceContext context) {
		return WireShape.colours(super.placementState(context));
	}

	@Override
	protected BlockEntity createMain(BlockPos pos, BlockState state) {
		return new TerminationBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, BigParts.main(pos, state), player);
		return read != null ? read : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return TerminationBlock.stepPhase(level, pos, player);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
		CircuitManager.markDirty(level);
	}
}
