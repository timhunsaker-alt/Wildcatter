package dev.wildcatter.item;

import dev.wildcatter.block.PipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An 18 in heavy-duty pipe wrench (docs/wrench.md). Right-click a water, steel or slurry pipe, the air header or a valve on them:
 * the side under the crosshair takes a blind flange, or has it taken off. Pipe to pipe both pieces change (a spectacle blind).
 */
public class PipeWrenchItem extends Item {
	public PipeWrenchItem(Properties properties) {
		super(properties);
	}

	/**
	 * The side of a pipe or conductor under the crosshair: the arm that was hit (its offset from the cell's centre is largest along the
	 * arm), or on the core the face clicked.
	 */
	public static Direction sideHit(UseOnContext context) {
		BlockPos pos = context.getClickedPos();
		Vec3 d = context.getClickLocation().subtract(Vec3.atCenterOf(pos));
		double ax = Math.abs(d.x), ay = Math.abs(d.y), az = Math.abs(d.z);
		double most = Math.max(ax, Math.max(ay, az));
		if (most < 1e-4) {
			return context.getClickedFace();
		}
		if (ax == most && ax > ay + 1e-6 && ax > az + 1e-6) {
			return d.x > 0 ? Direction.EAST : Direction.WEST;
		}
		if (ay == most && ay > ax + 1e-6 && ay > az + 1e-6) {
			return d.y > 0 ? Direction.UP : Direction.DOWN;
		}
		if (az == most && az > ax + 1e-6 && az > ay + 1e-6) {
			return d.z > 0 ? Direction.SOUTH : Direction.NORTH;
		}
		return context.getClickedFace();
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (dev.wildcatter.block.RiserCableBlock.guarded(level.getBlockState(pos))) {
			// Phase 24b: the guard's straps unbolted, it comes off the whole riser and back to the player
			if (!level.isClientSide()) {
				dev.wildcatter.block.RiserCableBlock.clearOthers(level, pos);
				level.setBlock(pos, level.getBlockState(pos).setValue(dev.wildcatter.block.RiserCableBlock.GUARDED, dev.wildcatter.block.RiserCableBlock.Guard.NONE),
						net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
				net.minecraft.world.item.ItemStack guard = new net.minecraft.world.item.ItemStack(dev.wildcatter.WildcatterItems.RISER_GUARD);
				if (context.getPlayer() == null || !context.getPlayer().getInventory().add(guard)) {
					net.minecraft.world.level.block.Block.popResource(level, pos, guard);
				}
				if (context.getPlayer() != null) {
					context.getPlayer().sendOverlayMessage(Component.literal("Riser guard taken off."));
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (!(level.getBlockState(pos).getBlock() instanceof PipeBlock)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		String done = ((PipeBlock) level.getBlockState(pos).getBlock()).kind() == PipeBlock.Kind.NETWORK ? "Network cable unplugs: use the terminal screwdriver"
				: PipeBlock.toggleBlind(level, pos, sideHit(context));
		if (context.getPlayer() != null && !done.isEmpty()) {
			context.getPlayer().sendOverlayMessage(Component.literal(done));
		}
		return InteractionResult.SUCCESS;
	}
}
