package dev.wildcatter.item;

import dev.wildcatter.block.RiserCableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A riser guard (Phase 24b, docs/multiblocks/terminations.md): the U-guard strapped to a pole over a cable riser at its foot (NESC Rule
 * 239D: vertical cable within 8 ft of the ground is covered; 8 ft, 2.44 m, three cells). Right-click the lowest cable of a riser beside a
 * pole: it fits over the three cells from there up, on the side away from the pole. Breaking a guarded cell, or the pipe wrench on one,
 * gives it back. Appearance only (DECIDED 6 (b), Tim, 2026-12-14): the cable is insulated and never shocks.
 */
public class RiserGuardItem extends Item {
	public RiserGuardItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (!(level.getBlockState(pos).getBlock() instanceof dev.wildcatter.block.MultiCableBlock)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		String why = RiserCableBlock.whyNot(level, pos);
		Player player = context.getPlayer();
		if (why == null) {
			RiserCableBlock.fit(level, pos);
			if (player != null && !player.getAbilities().instabuild) {
				context.getItemInHand().shrink(1);
			}
		}
		if (player != null) {
			player.sendOverlayMessage(Component.literal(why != null ? why : "Riser guard fitted: the cable is covered from the ground to 8 ft (2.44 m)."));
		}
		return InteractionResult.SUCCESS;
	}
}
