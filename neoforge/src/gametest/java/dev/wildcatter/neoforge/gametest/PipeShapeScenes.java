package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;

import dev.wildcatter.block.PipeBlock;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * {@code pipe_shapes}: every state of every pipe block has the shape its joined sides give, worked out here box by box, and the states
 * with the same sides share one shape. The game asks for every state's shape many times while it loads, so a shape built on each call
 * costs minutes of loading.
 */
final class PipeShapeScenes {
	private PipeShapeScenes() {
	}

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("pipe_shapes", PipeShapeScenes::pipeShapes);
		return out;
	}

	private static void pipeShapes(GameTestHelper helper) {
		List<String> pipes = new ArrayList<>();
		int states = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!(block instanceof PipeBlock pipe)) {
				continue;
			}
			String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
			pipes.add(name);
			boolean big = name.equals("slurry_pipe") || name.equals("air_header");
			VoxelShape[] shared = new VoxelShape[64];
			for (BlockState state : pipe.getStateDefinition().getPossibleStates()) {
				states++;
				int mask = 0;
				for (Direction side : Direction.values()) {
					mask |= PipeBlock.joined(state, side) ? 1 << side.ordinal() : 0;
				}
				VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
				if (shared[mask] == null) {
					VoxelShape want = built(big, mask);
					check(helper, !Shapes.joinIsNotEmpty(shape, want, BooleanOp.NOT_SAME) && shape.toAabbs().equals(want.toAabbs()),
							name + " joined on sides " + mask + " should be " + want.toAabbs() + ", is " + shape.toAabbs());
					shared[mask] = shape;
				}
				check(helper, shape == shared[mask], name + " should share one shape among its states joined on sides " + mask + ": " + state);
			}
			Map<VoxelShape, Boolean> each = new IdentityHashMap<>();
			for (VoxelShape shape : shared) {
				each.put(shape, true);
			}
			check(helper, each.size() == 64 && !each.containsKey(null), name + " should have a shape for each of 64 sets of sides: " + each.size());
		}
		check(helper, pipes.containsAll(List.of("pipe", "gas_line", "slurry_pipe", "air_header")) && states == pipes.size() * 4096, "pipe blocks of 4,096 states each: " + states + " in " + pipes);
		log("pipe_shapes", "ok: " + states + " states of " + pipes.size() + " pipe blocks: " + pipes);
		helper.succeed();
	}

	/** A 4-pixel (or the 600 mm pipe's 10-pixel) core with an arm to the block's edge on each joined side, in the order of the sides. */
	private static VoxelShape built(boolean big, int mask) {
		int a = big ? 3 : 6, b = 16 - a;
		VoxelShape shape = Block.box(a, a, a, b, b, b);
		for (Direction side : Direction.values()) {
			if ((mask & 1 << side.ordinal()) != 0) {
				shape = Shapes.or(shape, switch (side) {
					case NORTH -> Block.box(a, a, 0, b, b, a);
					case SOUTH -> Block.box(a, a, b, b, b, 16);
					case WEST -> Block.box(0, a, a, a, b, b);
					case EAST -> Block.box(b, a, a, 16, b, b);
					case DOWN -> Block.box(a, 0, a, b, a, b);
					case UP -> Block.box(a, b, a, b, 16, b);
				});
			}
		}
		return shape;
	}
}
