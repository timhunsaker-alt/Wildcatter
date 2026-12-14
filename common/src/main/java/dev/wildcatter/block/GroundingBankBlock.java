package dev.wildcatter.block;

import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.item.PowerMeterItem;
import dev.wildcatter.multiblock.BigParts;
import dev.wildcatter.multiblock.Footprint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A grounding transformer for an ungrounded bus (Phase 24c, docs/multiblocks/grounding-bank.md), one item at its true size:
 * <ul>
 * <li>{@code grounding_bank_mv}, 2 x 2 x 1: a zig-zag tank (west) and its low-resistance neutral grounding resistor (east), 4.16 kV
 * (3.3 kV IEC), 400 A for 10 s. The phases come in on the top of the tank or the back of its bottom cell.</li>
 * <li>{@code hrg_480}, 1 x 2 x 1: a high-resistance grounding cabinet, 480 V (400 V IEC), 5 A, alarm only (DECIDED 11 (a)). The cable
 * comes in under it or at the back of its bottom cell; {@link #ALARM} lights its GROUND FAULT lamp.</li>
 * </ul>
 * Breaking any cell drops the one item and removes the whole unit (BigParts).
 */
public class GroundingBankBlock extends BigPartBlock {
	/** The cabinet's red GROUND FAULT light is on (its green NORMAL off). The bank has no lights and leaves it false. */
	public static final BooleanProperty ALARM = BooleanProperty.create("alarm");

	public static final Footprint BANK = Footprint.box(2, 2, 1, 0, 0);
	public static final Footprint CABINET = Footprint.box(1, 2, 1, 0, 0);

	private final boolean hrg;

	public GroundingBankBlock(Properties properties, boolean hrg) {
		super(properties, hrg ? CABINET : BANK, hrg ? "hrg_480" : "grounding_bank_mv");
		this.hrg = hrg;
		registerDefaultState(defaultBlockState().setValue(ALARM, false));
	}

	/** True for the 480 V high-resistance cabinet, false for the 4.16 kV low-resistance bank. */
	public boolean hrg() {
		return hrg;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ALARM);
	}

	@Override
	protected BlockEntity createMain(BlockPos pos, BlockState state) {
		return new GroundingBankBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		InteractionResult read = PowerMeterItem.readIfMeter(stack, level, BigParts.main(pos, state), player);
		return read != null ? read : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(BigParts.main(pos, state)) instanceof GroundingBankBlockEntity bank) {
			player.sendOverlayMessage(bank.inspect());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston) {
		CircuitManager.markDirty(level);
	}
}
