package dev.wildcatter.item;

import dev.wildcatter.block.Leads;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * An insulated electrician's terminal screwdriver (IEC 60900; docs/wrench.md). Right-click a wire or cable: the lead on the side under
 * the crosshair is lifted off its terminal, or landed again. Wire to wire or cable to cable both pieces change. It refuses a live
 * lead: de-energise it first.
 */
public class TerminalScrewdriverItem extends Item {
	public TerminalScrewdriverItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		boolean network = level.getBlockState(pos).getBlock() instanceof dev.wildcatter.block.PipeBlock pipe && pipe.kind() == dev.wildcatter.block.PipeBlock.Kind.NETWORK;
		if (!network && !(level.getBlockEntity(pos) instanceof Leads)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		String done = network ? dev.wildcatter.block.PipeBlock.toggleBlind(level, pos, PipeWrenchItem.sideHit(context))
				: Leads.toggle(level, pos, PipeWrenchItem.sideHit(context));
		if (context.getPlayer() != null && !done.isEmpty()) {
			context.getPlayer().sendOverlayMessage(Component.literal(done));
		}
		return InteractionResult.SUCCESS;
	}
}
