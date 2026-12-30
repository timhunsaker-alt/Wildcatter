package dev.wildcatter.item;

import dev.wildcatter.WildcatterItems;
import dev.wildcatter.energy.Inspectable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Right-click any machine or cable to read out what it holds and how fast it is passing power on. */
public class PowerMeterItem extends Item {
	public PowerMeterItem(Properties properties) {
		super(properties);
	}

	/**
	 * Called by machines first when someone right-clicks them: if it is the meter, read the machine out (and never
	 * shock the person or flip the switch). Returns null if the item is not the meter.
	 */
	public static InteractionResult readIfMeter(ItemStack stack, Level level, BlockPos pos, Player player) {
		if (!stack.is(WildcatterItems.POWER_METER)) {
			return null;
		}
		// any cell of a big part reads the whole machine: the rig's or the pumpjack's terminal box, where the power lands, read nothing
		// before (Built From Scratch ep 3: the click was taken and no readout sent)
		if (!level.isClientSide() && dev.wildcatter.multiblock.BigParts.entity(level, pos) instanceof Inspectable machine) {
			player.sendOverlayMessage(reading(machine));
		}
		return InteractionResult.SUCCESS;
	}

	/** The machine's readout, with its pipe ports named where it has them, as an empty hand reads it (docs/ports.md). */
	public static net.minecraft.network.chat.Component reading(Inspectable machine) {
		return machine instanceof net.minecraft.world.level.block.entity.BlockEntity entity
				? dev.wildcatter.block.PipePorts.named(entity, machine.inspect()) : machine.inspect();
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		// Sneaking with an item in hand, the game skips the block's own use and comes straight here, so the meter's sneak-click settings
		// (the switchgear's pickup, a relay cabinet's, an MCC bucket's, a soft starter's, a transfer switch's) never reached the block:
		// hand the click to the block first, and read only if it takes nothing (Built From Scratch ep 6: the pickup could not be raised).
		if (context.getPlayer() != null && context.getPlayer().isSecondaryUseActive()) {
			net.minecraft.world.level.block.state.BlockState state = context.getLevel().getBlockState(context.getClickedPos());
			net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(context.getClickLocation(), context.getClickedFace(),
					context.getClickedPos(), context.isInside());
			InteractionResult taken = state.useItemOn(context.getItemInHand(), context.getLevel(), context.getPlayer(), context.getHand(), hit);
			if (taken.consumesAction()) {
				return taken;
			}
		}
		// any cell of a big part reads the whole machine (its main cell's entity)
		if (dev.wildcatter.multiblock.BigParts.entity(context.getLevel(), context.getClickedPos()) instanceof Inspectable machine) {
			if (!context.getLevel().isClientSide() && context.getPlayer() != null) {
				context.getPlayer().sendOverlayMessage(reading(machine));
			}
			return InteractionResult.SUCCESS;
		}
		// 19b, with the contamination rule: a plain block reads its contamination
		if (dev.wildcatter.Rules.reactorContamination() && context.getLevel() instanceof net.minecraft.server.level.ServerLevel level && context.getPlayer() != null) {
			context.getPlayer().sendOverlayMessage(net.minecraft.network.chat.Component.literal(dev.wildcatter.radiation.Contamination.reading(level, context.getClickedPos())));
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
