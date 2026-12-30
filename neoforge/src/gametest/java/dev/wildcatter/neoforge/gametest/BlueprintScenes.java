package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.FloodlightBlock;
import dev.wildcatter.block.GroundDetectorBlock;
import dev.wildcatter.block.RiserCableBlock;
import dev.wildcatter.block.StreetLightBlock;
import dev.wildcatter.blueprint.Blueprint;
import dev.wildcatter.blueprint.Surveys;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Blueprints (docs/blueprints.md) of 0.12.0's new blocks, {@code blueprint_new_blocks}: a surveyed riser guard is not built for free (the site
 * gets plain cable, and stands whether or not its guard is fitted), a light or a ground detector's lamp stands lit or dark, and the lights,
 * terminations and ground detector turn with their blueprint, so a turned site's wall floodlight is still held by its wall.
 */
final class BlueprintScenes {
	private BlueprintScenes() {
	}

	private static final int U = 2;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("blueprint_new_blocks", BlueprintScenes::newBlocks);
		return scenes;
	}

	static void newBlocks(GameTestHelper helper) {
		floor(helper, -1, -1, 14, 10);
		var level = helper.getLevel();
		// surveyed: three guarded cells of riser, and a lit floodlight on the west face of a wall
		BlockState riser = WildcatterBlocks.CABLE_DIST.defaultBlockState();
		for (int k = 0; k < 3; k++) {
			level.setBlock(abs(helper, 0, U + k, 0), riser.setValue(RiserCableBlock.GUARDED, RiserCableBlock.Guard.NORTH), 2);
		}
		level.setBlock(abs(helper, 3, U, 2), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
		BlockState flood = WildcatterBlocks.FLOODLIGHT.defaultBlockState().setValue(FloodlightBlock.FACE, AttachFace.WALL)
				.setValue(FloodlightBlock.FACING, Direction.WEST).setValue(FloodlightBlock.LIT, true);
		level.setBlock(abs(helper, 2, U, 2), flood, 2);
		Blueprint surveyed = Surveys.record(level, "new blocks", abs(helper, 0, U, 0), abs(helper, 3, U + 2, 2));

		// built one quarter turn round, on clear ground
		Blueprint b = surveyed.turned(1);
		BlockState[] raw = Surveys.states(b);
		BlockState[] states = new BlockState[raw.length];
		for (int i = 0; i < raw.length; i++) {
			states[i] = Surveys.turned(raw[i], 1);
		}
		BlockPos origin = abs(helper, 7, U, 2);
		List<Blueprint.Lift> lifts = Surveys.lifts(b);
		for (Blueprint.Lift lift : lifts) {
			check(helper, Surveys.setLift(level, origin, b, states, lift), "every lift should set");
		}
		helper.runAfterDelay(10, () -> {
			int cables = 0, lights = 0;
			for (Blueprint.Block k : b.blocks()) {
				BlockPos at = origin.offset(k.x(), k.y(), k.z());
				BlockState there = level.getBlockState(at);
				check(helper, Surveys.blockStands(level, origin, k, states[k.state()]), "built, it should stand: " + there + " for " + states[k.state()]);
				if (there.getBlock() instanceof RiserCableBlock) {
					cables++;
					check(helper, !RiserCableBlock.guarded(there), "no riser guard should come with the site: " + there);
					check(helper, Surveys.standsAs(there.setValue(RiserCableBlock.GUARDED, RiserCableBlock.Guard.EAST), states[k.state()]), "with a guard fitted it still stands");
				}
				if (there.getBlock() instanceof FloodlightBlock) {
					lights++;
					check(helper, there.getValue(FloodlightBlock.FACING) == Direction.NORTH, "a west floodlight turned a quarter should face north: " + there);
					check(helper, level.getBlockState(at.relative(FloodlightBlock.support(there))).is(net.minecraft.world.level.block.Blocks.STONE), "its wall should be behind it");
					check(helper, !there.getValue(FloodlightBlock.LIT), "with no power it should be dark, though surveyed lit");
				}
			}
			check(helper, cables == 3 && lights == 1, "three cables and a floodlight should stand: " + cables + ", " + lights);
			for (BlockState s : new BlockState[] {WildcatterBlocks.STREET_LIGHT.defaultBlockState(), WildcatterBlocks.GROUND_DETECTOR_480.defaultBlockState(),
					WildcatterBlocks.TERMINATION_DIST.defaultBlockState()}) {
				BlockState east = s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
				check(helper, Surveys.turned(east, 1).getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.SOUTH, "it should turn with its blueprint: " + s);
			}
			BlockState street = WildcatterBlocks.STREET_LIGHT.defaultBlockState();
			check(helper, Surveys.standsAs(street.setValue(StreetLightBlock.LIT, true), street.setValue(StreetLightBlock.LIT, false)), "a street light stands lit or dark");
			BlockState lamps = WildcatterBlocks.GROUND_DETECTOR_480.defaultBlockState();
			check(helper, Surveys.standsAs(lamps.setValue(GroundDetectorBlock.LAMP_A, 0), lamps.setValue(GroundDetectorBlock.LAMP_A, 1)), "a ground detector stands whatever its lamps show");
			check(helper, !Surveys.standsAs(street.setValue(StreetLightBlock.FACING, Direction.EAST), street.setValue(StreetLightBlock.FACING, Direction.WEST)), "but not one facing another way");
			log("blueprint_new_blocks", "ok: " + lifts.size() + " lifts");
			helper.succeed();
		});
	}
}
