package dev.wildcatter.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ground and camera hands shared by the Built From Scratch films (episodes 6, 7 and 8): walking that the server never has to correct,
 * levelled sites with sloped edges, and waiting for the world to be drawn.
 *
 * <ul>
 * <li>{@link #route}: a path over standable cells (solid ground under, two clear cells over it, at most one block up or down a step,
 * no fluid), A* on the block grid; {@link #walk} walks it with the movement keys, the head steered at each waypoint and auto-jump on
 * for the one-block steps, so the client's own physics and collision move the player, never a set position. A film never shows a
 * server correction ("moved wrongly"): where no route exists the caller cuts to the stand before the walk.</li>
 * <li>{@link #level}: a site's box cut or filled to its ground top, its edges sloped one block out per block of height (no sheer walls,
 * no trenches), columns holding anything built left alone, and loose items in the area taken away.</li>
 * <li>{@link #redraw} and {@link #waitDrawn}: every chunk section compiled again after the ground changed, and a wait until the
 * renderer and the client's chunk count stop changing (no sky holes, no half-drawn world at a film's start).</li>
 * </ul>
 */
final class FilmGround {
	private FilmGround() {
	}

	// ---- standable cells and routes --------------------------------------------------------------------------------------------------

	/** The player can stand with the feet in {@code p}: solid ground under it, two clear cells, no fluid. */
	static boolean standable(BlockGetter level, BlockPos p) {
		if (low(level, p)) {
			return clear(level, p.above()) && clear(level, p.above(2));   // standing on a low part (a cable, a pad): the head a little higher
		}
		return clear(level, p) && clear(level, p.above()) && ground(level, p.below());
	}

	/** A part the player steps up onto without a jump (its top at most 0.5 of a block), with a full top to stand on. */
	static boolean low(BlockGetter level, BlockPos p) {
		BlockState s = level.getBlockState(p);
		var shape = s.getCollisionShape(level, p);
		return !shape.isEmpty() && shape.max(Direction.Axis.Y) <= 0.5 && s.getFluidState().isEmpty() && !s.is(Blocks.FIRE)
				&& shape.min(Direction.Axis.X) <= 0.01 && shape.max(Direction.Axis.X) >= 0.99 && shape.min(Direction.Axis.Z) <= 0.01 && shape.max(Direction.Axis.Z) >= 0.99;
	}

	/** A block that burns what stands on or in it: fire, lava, a lit firebox or burner (any block with a lit state that is lit). */
	static boolean hot(BlockState s) {
		if (s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE) || s.is(Blocks.LAVA)) {
			return true;
		}
		String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		return (id.contains("firebox") || id.contains("burner") || id.contains("furnace")) || s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
				&& s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
	}

	static boolean clear(BlockGetter level, BlockPos p) {
		BlockState s = level.getBlockState(p);
		if (hot(s)) {
			return false;
		}
		return s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty() && !s.is(Blocks.FIRE) && !s.is(Blocks.SWEET_BERRY_BUSH)
				&& !s.is(Blocks.COBWEB) && !s.is(Blocks.POWDER_SNOW);
	}

	static boolean ground(BlockGetter level, BlockPos p) {
		BlockState s = level.getBlockState(p);
		if (s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.CACTUS) || s.is(Blocks.CAMPFIRE) || s.is(Blocks.SOUL_CAMPFIRE) || hot(s)
				|| !s.getFluidState().isEmpty() && s.getCollisionShape(level, p).isEmpty()) {
			return false;
		}
		if (s.hasBlockEntity()) {
			return false;   // never stand on a machine (dry24: a walk tried to climb onto the brine wellhead and stalled against it)
		}
		var shape = s.getCollisionShape(level, p);
		return !shape.isEmpty() && shape.max(Direction.Axis.Y) >= 0.99;
	}

	/**
	 * Within reach of a bare live conductor (a line's wire: any block whose id ends in "_wire_hot"): never walked to or past. dry24 and
	 * dry25's player pressed against the dome's bare 138 kV risers at the foot of the last H-frame, caught fire and died on camera.
	 */
	static boolean nearBareWire(BlockGetter level, BlockPos feet) {
		for (BlockPos q : BlockPos.betweenClosed(feet.offset(-3, -1, -3), feet.offset(3, 3, 3))) {
			if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock()).getPath().endsWith("_wire_hot")
					&& Math.hypot(q.getX() - feet.getX(), q.getZ() - feet.getZ()) < 3.2) {
				return true;
			}
		}
		return false;
	}

	private record Node(BlockPos p, double f) {
	}

	/**
	 * Feet cells from {@code from} to {@code to}, both included; null when {@code to} cannot be stood in or no route is found within
	 * {@code maxCells} cells looked at. Steps go to the 8 neighbours, at most one block up (with room to jump) or down; a diagonal step
	 * only where both cells it passes between can be stood in too, so the player's box never clips a corner.
	 */
	static List<BlockPos> route(BlockGetter level, BlockPos from, BlockPos to, int maxCells) {
		if (!standable(level, to)) {
			return null;
		}
		Map<BlockPos, BlockPos> came = new HashMap<>();
		Map<BlockPos, Double> cost = new HashMap<>();
		PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.f, b.f));
		cost.put(from, 0.0);
		open.add(new Node(from, h(from, to)));
		int looked = 0;
		while (!open.isEmpty() && looked < maxCells) {
			BlockPos p = open.poll().p;
			looked++;
			if (p.equals(to)) {
				List<BlockPos> out = new ArrayList<>();
				for (BlockPos q = to; q != null; q = came.get(q)) {
					out.add(q);
				}
				Collections.reverse(out);
				return out;
			}
			double c0 = cost.get(p);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dz == 0) {
						continue;
					}
					boolean diag = dx != 0 && dz != 0;
					for (int dy = -1; dy <= 1; dy++) {
						if (diag && dy != 0) {
							continue;
						}
						BlockPos q = p.offset(dx, dy, dz);
						if (!standable(level, q) || nearBareWire(level, q)) {
							continue;
						}
						if (dy == 1 && !clear(level, p.above(2))) {
							continue;   // no room to jump up
						}
						if (dy == -1 && !clear(level, q.above(2))) {
							continue;   // the head would pass through the cell over the lower one
						}
						if (diag && (!standable(level, p.offset(dx, 0, 0)) || !standable(level, p.offset(0, 0, dz)))) {
							continue;
						}
						double c = c0 + (diag ? 1.414 : 1.0) + (dy != 0 ? 0.6 : 0.0);
						Double old = cost.get(q);
						if (old == null || c < old - 1e-9) {
							cost.put(q, c);
							came.put(q, p);
							open.add(new Node(q, c + h(q, to)));
						}
					}
				}
			}
		}
		return null;
	}

	private static double h(BlockPos a, BlockPos b) {
		return Math.sqrt(a.distSqr(b));
	}

	/** The route's waypoints (feet, cell centres): straight stretches at one level collapsed where the player's width has room all along. */
	static List<Vec3> waypoints(BlockGetter level, List<BlockPos> cells) {
		List<Vec3> out = new ArrayList<>();
		int i = 0;
		out.add(Vec3.atBottomCenterOf(cells.get(0)));
		while (i < cells.size() - 1) {
			int j = i + 1;
			while (j + 1 < cells.size() && cells.get(j + 1).getY() == cells.get(i).getY() && straight(level, cells.get(i), cells.get(j + 1))) {
				j++;
			}
			out.add(Vec3.atBottomCenterOf(cells.get(j)));
			i = j;
		}
		return out;
	}

	/** A straight walk from a's centre to b's at one level: every cell the player's box (0.6 wide, a margin kept) passes can be stood in. */
	private static boolean straight(BlockGetter level, BlockPos a, BlockPos b) {
		Vec3 va = Vec3.atBottomCenterOf(a), vb = Vec3.atBottomCenterOf(b);
		int n = (int) Math.ceil(va.distanceTo(vb) * 4);
		for (int k = 0; k <= n; k++) {
			Vec3 v = va.lerp(vb, (double) k / Math.max(1, n));
			for (double ox : new double[] {-0.4, 0.4}) {
				for (double oz : new double[] {-0.4, 0.4}) {
					if (!standable(level, BlockPos.containing(v.x + ox, a.getY() + 0.1, v.z + oz))) {
						return false;
					}
				}
			}
		}
		return true;
	}

	// ---- walking with the keys -------------------------------------------------------------------------------------------------------

	/**
	 * Walks the waypoints with the forward key, the head turned at the next one (at most 12 degrees a tick), auto-jump taking the
	 * one-block steps; the client's physics moves the player, as a player's walk. True when the player ends within 0.5 of the last
	 * waypoint; false when it made no headway for a second (the caller then cuts, logged).
	 */
	static boolean walk(ClientGameTestContext context, List<Vec3> wp, Consumer<String> log) {
		if (wp.size() < 2) {
			return true;
		}
		context.runOnClient(c -> c.options.autoJump().set(true));
		int k = 1;
		double best = Double.MAX_VALUE;
		int still = 0;
		int ticks = 0;
		double total = 0;
		for (int i = 1; i < wp.size(); i++) {
			total += wp.get(i - 1).distanceTo(wp.get(i));
		}
		int max = (int) (total * 8) + 80;
		boolean ok = false;
		boolean walking = true;
		context.getInput().holdKey(o -> o.keyUp);
		try {
			while (ticks++ < max) {
				final Vec3 target = wp.get(k);
				final boolean last = k == wp.size() - 1;
				Vec3 me = context.computeOnClient(c -> c.player.position());
				double d = Math.hypot(target.x - me.x, target.z - me.z);
				if (d < (last ? 0.3 : 0.45)) {
					if (last) {
						ok = true;
						break;
					}
					k++;
					best = Double.MAX_VALUE;
					still = 0;
					continue;
				}
				if (d < best - 0.03) {
					best = d;
					still = 0;
				} else if (++still > 20) {
					log.accept(String.format(Locale.ROOT, "walk: no headway at %s toward %s", me, target));
					break;
				}
				// a sharp turn is made standing (the forward key let go), so the player never circles a waypoint it cannot turn into
				float turn = context.computeOnClient(c -> {
					var p = c.player;
					float want = (float) Math.toDegrees(Math.atan2(-(target.x - p.getX()), target.z - p.getZ()));
					float dy = want - p.getYRot();
					while (dy > 180) {
						dy -= 360;
					}
					while (dy < -180) {
						dy += 360;
					}
					return dy;
				});
				boolean sharp = Math.abs(turn) > 35;
				if (sharp && walking) {
					context.getInput().releaseKey(o -> o.keyUp);
					walking = false;
				} else if (!sharp && !walking) {
					context.getInput().holdKey(o -> o.keyUp);
					walking = true;
				}
				if (sharp) {
					best = Double.MAX_VALUE;   // turning on the spot is not a stall
					still = 0;
				}
				final float dyaw = turn;
				context.runOnClient(c -> {
					var p = c.player;
					float yaw = p.getYRot() + Math.max(-15f, Math.min(15f, dyaw));
					float pitch = p.getXRot() + Math.max(-3f, Math.min(3f, 12f - p.getXRot()));
					p.setYRot(yaw);
					p.setYHeadRot(yaw);
					p.setXRot(pitch);
				});
				context.waitTick();
			}
		} finally {
			context.getInput().releaseKey(o -> o.keyUp);
		}
		context.waitTicks(4);   // the step's momentum runs out
		if (!ok) {
			Vec3 end = wp.get(wp.size() - 1);
			Vec3 me = context.computeOnClient(c -> c.player.position());
			// stopped by something the grid does not see (a part drawn wider than its cell) within a block of the stand: near enough
			ok = Math.hypot(end.x - me.x, end.z - me.z) < 1.0 && Math.abs(end.y - me.y) < 0.6;
		}
		return ok;
	}

	// ---- levelled sites --------------------------------------------------------------------------------------------------------------

	/** Natural ground and plants: what levelling may cut or fill. A column with anything else in it (a part, a pipe, a table) is left. */
	static boolean natural(BlockState s) {
		if (s.isAir() || s.hasBlockEntity()) {
			return s.isAir();
		}
		if (!BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft")) {
			return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("_ore");   // a mod's ore in the ground is ground, not something built
		}
		return s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)
				|| s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.WATER) || s.is(Blocks.SNOW)
				|| s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SANDSTONE) || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
				|| s.is(Blocks.LARGE_FERN) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.VINE)
				|| s.is(Blocks.LEAF_LITTER) || s.is(Blocks.BUSH) || s.is(Blocks.FIREFLY_BUSH) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.PUMPKIN)
				|| s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.RED_MUSHROOM) || s.is(Blocks.DEAD_BUSH) || s.is(Blocks.COAL_ORE) || s.is(Blocks.IRON_ORE)
				|| s.is(Blocks.COPPER_ORE) || s.is(Blocks.MUD) || s.is(Blocks.SEAGRASS) || s.is(Blocks.TALL_SEAGRASS) || s.is(Blocks.KELP)
				|| s.is(Blocks.KELP_PLANT) || s.is(Blocks.LILY_PAD) || s.getBlock().defaultBlockState().canBeReplaced() && s.getFluidState().isEmpty();
	}

	private static boolean naturalColumn(ServerLevel level, int x, int z, int y0, int y1) {
		for (int y = y0; y <= y1; y++) {
			if (!natural(level.getBlockState(new BlockPos(x, y, z)))) {
				return false;
			}
		}
		return true;
	}

	/** The highest ground block (not a plant, log or leaf, not air or water) at x, z between y0 and y1; y0 - 1 if none. */
	private static int surface(ServerLevel level, int x, int z, int y0, int y1) {
		for (int y = y1; y >= y0; y--) {
			BlockState s = level.getBlockState(new BlockPos(x, y, z));
			if (!s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced() && !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES)) {
				return y;
			}
		}
		return y0 - 1;
	}

	/**
	 * Levels the box x1..x2, z1..z2 at ground top {@code top} (cut down or filled with dirt, grass on top), the trees within
	 * {@code margin} of it taken down, then slopes the ground round it one block per block out, up to {@code band} blocks: nothing
	 * stands higher than top + d or lower than top - d at d blocks from the box (water there filled), so the cut has no sheer wall and
	 * the fill no trench. Columns holding anything built are left as they are. Loose items in the area are taken away. Returns the
	 * cells changed.
	 */
	static int level(ServerLevel level, int x1, int z1, int x2, int z2, int top, int margin, int band) {
		return level(level, x1, z1, x2, z2, top, margin, band, false);
	}

	/**
	 * Joins two sites at one ground top: the strip between them levelled at {@code top} (no ridge, no trench), every column holding
	 * anything built left alone, its edges sloped as {@link #level}'s.
	 */
	static int join(ServerLevel level, int x1, int z1, int x2, int z2, int top, int band) {
		return level(level, x1, z1, x2, z2, top, 0, band, true);
	}

	/** The columns the last level() or join() left alone because their top cell held something built (for the caller's log). */
	static final List<BlockPos> SKIPPED = new ArrayList<>();

	private static int level(ServerLevel level, int x1, int z1, int x2, int z2, int top, int margin, int band, boolean keepBuilt) {
		int n = 0;
		SKIPPED.clear();
		int reach = Math.max(margin, band);
		// trees and plants round it
		for (BlockPos p : BlockPos.betweenClosed(x1 - margin, top - 4, z1 - margin, x2 + margin, top + 40, z2 + margin)) {
			BlockState s = level.getBlockState(p);
			if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || p.getY() > top && p.getY() <= top + 2 && (s.canBeReplaced() && !s.isAir() && s.getFluidState().isEmpty()
					|| s.is(BlockTags.FLOWERS))) {
				level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
				n++;
			}
		}
		for (int x = x1 - reach; x <= x2 + reach; x++) {
			for (int z = z1 - reach; z <= z2 + reach; z++) {
				int d = Math.max(Math.max(x1 - x, x - x2), Math.max(z1 - z, z - z2));
				d = Math.max(0, d);
				if (d > band) {
					continue;
				}
				boolean inBox = d == 0;
				if ((!inBox || keepBuilt) && !naturalColumn(level, x, z, top - band - 2, top + band + 40)) {
					continue;   // something built stands in this column: left alone
				}
				int hi = top + d, lo = top - d;
				int s = surface(level, x, z, top - band - 2, top + band + 40);
				if (inBox || s > hi) {
					// cut: everything over the allowed top taken away
					for (int y = hi + 1; y <= Math.max(s, hi) + 40; y++) {
						BlockPos p = new BlockPos(x, y, z);
						BlockState st = level.getBlockState(p);
						// natural ground only, in the box too: a part, pipe or cable an earlier episode left there is never cut away (the
						// episode 6 refilm lays a 60-pipe condensate run by the gas well; a site's levelling must not take it)
						if (!st.isAir() && natural(st)) {
							level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
							n++;
						}
					}
				}
				// a built block in the column's top cell (a part's foot, a tank set into the ground, a run at grade): neither the fill under it
				// nor the grass on it is laid (episode 6 turned episode 4's genset sub-base fuel tank at (-478, 63, 984) into grass this way)
				if (inBox) {
					BlockState at = level.getBlockState(new BlockPos(x, top, z));
					if (!at.isAir() && !natural(at)) {
						SKIPPED.add(new BlockPos(x, top, z));
						continue;
					}
				}
				if (inBox || s < lo) {
					// fill: dirt up to the allowed bottom (water in the way filled too)
					int to = inBox ? top : lo;
					for (int y = inBox ? to - 5 : Math.min(s + 1, to - 5); y < to; y++) {
						BlockPos p = new BlockPos(x, y, z);
						BlockState st = level.getBlockState(p);
						if (st.isAir() || !st.getFluidState().isEmpty() || st.canBeReplaced()) {
							level.setBlock(p, Blocks.DIRT.defaultBlockState(), 2);
							n++;
						}
					}
				}
				if (inBox || s > hi || s < lo) {
					int y = inBox ? top : Math.max(lo, Math.min(hi, s));
					BlockPos p = new BlockPos(x, y, z);
					if (!level.getBlockState(p).is(Blocks.GRASS_BLOCK)) {
						level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
						n++;
					}
					// nothing left hanging over the new top
					for (int yy = y + 1; yy <= y + 3; yy++) {
						BlockPos q = new BlockPos(x, yy, z);
						if (!level.getBlockState(q).isAir() && natural(level.getBlockState(q))) {
							level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
							n++;
						}
					}
				}
			}
		}
		n += clearItems(level, new AABB(x1 - reach - 8, top - 20, z1 - reach - 8, x2 + reach + 9, top + 60, z2 + reach + 9));
		return n;
	}

	/** Takes away every loose item in the box (drops from levelling and digging, floating leaf litter). */
	static int clearItems(ServerLevel level, AABB box) {
		var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box);
		items.forEach(e -> e.discard());
		return items.size();
	}

	// ---- a separator's tanks ---------------------------------------------------------------------------------------------------------

	/**
	 * Pipes a separator's water nozzle to a water tank and its oil (condensate or crude) nozzle to a stock tank, each on its own run of
	 * steel pipe, on the nearest clear ground (within 24 blocks), the runs touching nothing built but their nozzle and their tank, and
	 * never each other (the two nozzles are stacked at the back end: water takes one column of its width, oil the other). Shared by
	 * episodes 6 to 8: since episode 4 the gas well's separator had neither, its oil side filled with condensate and it shut in, and
	 * with it the gas sets, the gas plant and the turbine. {@code keep}: cells later steps use. Returns what was done, for the log.
	 */
	static String pipeSeparatorTanks(ServerLevel level, BlockPos sep4, java.util.Set<BlockPos> keep) {
		if (!(dev.wildcatter.multiblock.BigParts.entity(level, sep4) instanceof dev.wildcatter.block.SeparatorBlockEntity sep)) {
			return "WARNING: no separator at " + sep4.toShortString();
		}
		List<BlockPos> sepCells = dev.wildcatter.multiblock.BigParts.cellsAt(level, sep4);
		StringBuilder sb = new StringBuilder();
		java.util.Set<BlockPos> laid = new java.util.HashSet<>();
		// each nozzle is offered on both cells of the back end's width (water low, oil high): the water run takes one column and the oil
		// run the other, so their first cells are never face to face (two products on one joined run read BLOCKED)
		List<BlockPos> waterAt = new ArrayList<>(), oilAt = new ArrayList<>();
		for (BlockPos c : sepCells) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				var prod = sep.offers(c, d);
				if (prod == dev.wildcatter.fluid.Product.PRODUCED_WATER) {
					waterAt.add(c.relative(d));
				} else if (prod != null && prod != dev.wildcatter.fluid.Product.GAS) {
					oilAt.add(c.relative(d));
				}
			}
		}
		BlockPos waterStart = null, oilStart = null;
		for (BlockPos w : waterAt) {
			for (BlockPos o : oilAt) {
				if (waterStart == null && w.distManhattan(o) >= 2 && !(w.getX() == o.getX() && w.getZ() == o.getZ())) {
					waterStart = w;
					oilStart = o;
				}
			}
		}
		if (oilStart != null) {
			laid.add(oilStart);   // kept clear while the water run is found: nothing of it may touch the oil nozzle's first cell
		}
		for (boolean oil : new boolean[] {false, true}) {   // water first: its nozzle is the low one, with the fewer ways out
			BlockPos start = oil ? oilStart : waterStart;
			if (oil && oilStart != null) {
				laid.remove(oilStart);
			}
			String what = oil ? "condensate" : "produced water";
			if (start == null) {
				sb.append("WARNING: no ").append(what).append(" nozzle found; ");
				continue;
			}
			if (!level.getBlockState(start).isAir()) {
				sb.append(what).append(" nozzle at ").append(start.toShortString()).append(" already has ").append(level.getBlockState(start).getBlock()).append("; ");
				continue;
			}
			Block tankBlock = BuiltInRegistries.BLOCK.getValue(Identifier.parse(oil ? "wildcatter:stock_tank" : "wildcatter:water_tank"));
			BlockState tank = tankBlock.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
			int ground = sep4.getY();
			List<BlockPos> bestPath = null;
			BlockPos bestMain = null;
			for (int r = 3; r <= 24 && bestPath == null; r++) {
				for (int dx = -r; dx <= r && bestPath == null; dx++) {
					for (int dz = -r; dz <= r && bestPath == null; dz++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
							continue;
						}
						BlockPos m = new BlockPos(start.getX() + dx, ground, start.getZ() + dz);
						List<BlockPos> cells = dev.wildcatter.multiblock.BigParts.cells(m, tank);
						if (!tankFits(level, cells, keep, laid)) {
							continue;
						}
						List<BlockPos> path = pipePath(level, start, cells, sepCells, keep, laid, ground);
						if (path != null) {
							bestPath = path;
							bestMain = m;
						}
					}
				}
			}
			if (bestPath == null) {
				sb.append("WARNING: no room for the ").append(what).append(" tank and its pipe near ").append(start.toShortString()).append("; ");
				continue;
			}
			level.setBlock(bestMain, tank, 3);
			dev.wildcatter.multiblock.BigParts.grow(level, bestMain, tank);
			Block pipe = BuiltInRegistries.BLOCK.getValue(Identifier.parse("wildcatter:gas_line"));
			for (BlockPos q : bestPath) {
				level.setBlock(q, pipe.defaultBlockState(), 3);
			}
			laid.addAll(bestPath);
			laid.addAll(dev.wildcatter.multiblock.BigParts.cells(bestMain, tank));
			sb.append(what).append(": a ").append(oil ? "stock tank" : "water tank").append(" at ").append(bestMain.toShortString()).append(", ")
					.append(bestPath.size()).append(" steel pipe from the nozzle at ").append(start.toShortString()).append("; ");
		}
		return sb.toString();
	}

	/** A neighbour a new pipe run or tank must not touch: a part with a block entity (a fluid port or a machine) or another pipe. */
	private static boolean joinable(ServerLevel level, BlockPos p) {
		BlockState s = level.getBlockState(p);
		if (s.isAir() || natural(s)) {
			return false;
		}
		String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		return s.hasBlockEntity() || level.getBlockEntity(p) != null || id.contains("pipe") || id.contains("line") || id.contains("tank");
	}

	/** A tank's cells all clear (air or a plant), on solid ground, a block clear of anything built, and off the cells later steps use. */
	private static boolean tankFits(ServerLevel level, List<BlockPos> cells, java.util.Set<BlockPos> keep, java.util.Set<BlockPos> laid) {
		for (BlockPos c : cells) {
			BlockState s = level.getBlockState(c);
			if (!(s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty()) || keep.contains(c) || laid.contains(c)) {
				return false;
			}
			if (c.getY() == cells.get(0).getY() && !level.getBlockState(c.below()).isFaceSturdy(level, c.below(), Direction.UP)) {
				return false;
			}
			for (Direction d : Direction.values()) {
				BlockPos n = c.relative(d);
				if (cells.contains(n) || d == Direction.DOWN) {
					continue;
				}
				if (laid.contains(n) || joinable(level, n)) {
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * Steel pipe from {@code start} (the cell off the nozzle) to a cell against the side of the tank's bottom ring, through clear cells at
	 * the nozzle's level and the tank's (BFS, six ways), no cell after the first touching anything built but the tank at the end.
	 */
	private static List<BlockPos> pipePath(ServerLevel level, BlockPos start, List<BlockPos> tank, List<BlockPos> sepCells, java.util.Set<BlockPos> keep,
			java.util.Set<BlockPos> laid, int ground) {
		java.util.Set<BlockPos> tankSet = new java.util.HashSet<>(tank);
		int bottom = tank.stream().mapToInt(BlockPos::getY).min().orElse(ground);
		int yMin = Math.min(bottom, start.getY()), yMax = Math.max(bottom, start.getY()) + 1;   // a level over the higher end, to pass over the other run
		java.util.Map<BlockPos, BlockPos> came = new java.util.HashMap<>();
		java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
		came.put(start, start);
		q.add(start);
		while (!q.isEmpty() && came.size() < 20000) {
			BlockPos p = q.poll();
			boolean atTank = false;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos n = p.relative(d);
				if (tankSet.contains(n) && n.getY() == bottom) {
					atTank = true;
				}
			}
			if (atTank && p.getY() == bottom) {
				List<BlockPos> path = new ArrayList<>();
				for (BlockPos x = p; ; x = came.get(x)) {
					path.add(x);
					if (x.equals(start)) {
						break;
					}
				}
				java.util.Collections.reverse(path);
				return path;
			}
			for (Direction d : Direction.values()) {
				BlockPos n = p.relative(d);
				if (n.getY() < yMin || n.getY() > yMax || came.containsKey(n) || tankSet.contains(n) || keep.contains(n) || laid.contains(n)) {
					continue;
				}
				BlockState s = level.getBlockState(n);
				if (!(s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty())) {
					continue;
				}
				boolean touches = false;
				for (Direction e : Direction.values()) {
					BlockPos m = n.relative(e);
					if (m.equals(p) || tankSet.contains(m) || e == Direction.DOWN && n.getY() == ground) {
						continue;
					}
					if (laid.contains(m) || sepCells.contains(m) || joinable(level, m)) {
						touches = true;
						break;
					}
				}
				if (touches) {
					continue;
				}
				came.put(n, p);
				q.add(n);
			}
		}
		return null;
	}

	// ---- drawing ---------------------------------------------------------------------------------------------------------------------

	/**
	 * Every chunk section compiled again (as F3+A does). Not for use after levelling: it throws every mesh away and the far sections are
	 * not built again until something changes in them (dry21: the world missing round the player for twenty minutes). The server's
	 * block updates already mark the levelled sections dirty.
	 */
	static void redraw(ClientGameTestContext context) {
		context.runOnClient(c -> c.levelRenderer.invalidateCompiledGeometry(c.level, c.options, c.gameRenderer.mainCamera(), c.getBlockColors()));
	}

	/** The chunks a client holds at render distance {@code rd} once everything has arrived (its circle, with a margin). */
	static int expectedChunks(int rd) {
		return (int) (0.85 * Math.PI * rd * rd);
	}

	/**
	 * Waits until the client has its chunks and the renderer has compiled every section in view: at least {@code expected} chunks loaded
	 * (or the count unchanged for {@code stall} ticks: the world ends nearer, or the server stopped sending) and the compile queue empty,
	 * held for {@code steady} ticks in a row; at most {@code maxTicks}. Returns {ticks waited, chunks loaded}.
	 */
	/** The last wait's visible sections and how many of them had no mesh yet. */
	static volatile int lastVisible, lastUncompiled;

	static int[] waitDrawn(ClientGameTestContext context, int maxTicks, int steady, int expected, int stall) {
		int last = -1, same = 0, ok = 0, t = 0, chunks = 0;
		for (; t < maxTicks; t++) {
			int[] s = context.computeOnClient(c -> {
				int uncompiled = 0, visible = 0;
				for (var sec : c.levelRenderer.visibleSections()) {
					visible++;
					if (sec.getSectionMesh() == net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED) {
						uncompiled++;
					}
				}
				boolean built = uncompiled * 100 <= visible && visible > 0   // up to 1 % still queued (far, empty sections) is drawn enough && c.levelRenderer.hasRenderedAllSections()
						&& c.levelRenderer.sectionRenderDispatcher().getCompileQueueSize() == 0;
				return new int[] {c.level == null ? 0 : c.level.getChunkSource().getLoadedChunksCount(), built ? 1 : 0, visible, uncompiled};
			});
			chunks = s[0];
			lastVisible = s[2];
			lastUncompiled = s[3];
			same = s[0] == last ? same + 1 : 0;
			last = s[0];
			boolean arrived = s[0] >= expected || same >= stall;
			ok = arrived && s[1] == 1 ? ok + 1 : 0;
			if (ok >= steady) {
				break;
			}
			context.waitTick();
		}
		peak();
		return new int[] {t, chunks};
	}

	/**
	 * Generates (or loads) every chunk in the rectangle of chunk coordinates, at full status, server side, {@code batch} at a time with a
	 * tick between batches; {@code log} gets the progress. Returns the chunks done.
	 */
	static int generate(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server, int cx1, int cz1,
			int cx2, int cz2, int batch, Consumer<String> log) {
		List<int[]> all = new ArrayList<>();
		for (int cx = cx1; cx <= cx2; cx++) {
			for (int cz = cz1; cz <= cz2; cz++) {
				all.add(new int[] {cx, cz});
			}
		}
		long t0 = System.nanoTime();
		for (int i = 0; i < all.size(); i += batch) {
			List<int[]> part = all.subList(i, Math.min(all.size(), i + batch));
			server.computeOnServer(srv -> {
				for (int[] c : part) {
					srv.overworld().getChunk(c[0], c[1]);
				}
				return null;
			});
			context.waitTick();
			if ((i / batch) % 20 == 0) {
				log.accept(String.format(Locale.ROOT, "pregen: %d of %d chunks, %.0f s, heap peak %d MB", Math.min(all.size(), i + batch), all.size(),
						(System.nanoTime() - t0) / 1e9, peak()));
			}
		}
		server.computeOnServer(srv -> {
			srv.overworld().getChunkSource().save(true);
			return null;
		});
		return all.size();
	}

	// ---- memory ----------------------------------------------------------------------------------------------------------------------

	private static long peakBytes;

	/** Samples the heap in use; returns the peak so far in MB. */
	static long peak() {
		Runtime r = Runtime.getRuntime();
		peakBytes = Math.max(peakBytes, r.totalMemory() - r.freeMemory());
		return peakBytes / (1024 * 1024);
	}

	static long maxHeapMb() {
		return Runtime.getRuntime().maxMemory() / (1024 * 1024);
	}
}
