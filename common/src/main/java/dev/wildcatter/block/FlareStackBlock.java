package dev.wildcatter.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The lease's flare stack (docs/multiblocks/lease.md) with its light (docs/yard-light-and-flare-light-plan.md; Tim, 2026-12-15): a
 * burning flare lights its surroundings at night. DECIDED F2 (a): only the tip cell, the top of the column, is set {@link #LIT} while
 * the flare burns; DECIDED F1 (a): it then gives {@link dev.wildcatter.Tuning#FLARE_LIGHT}, whatever the flow. Only the flare's own
 * states carry the property: the separator's and the tanks' are unchanged.
 */
public class FlareStackBlock extends LeasePartBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public FlareStackBlock(Properties properties) {
		super(properties, Part.FLARE_STACK);
		registerDefaultState(defaultBlockState().setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT);
	}
}
