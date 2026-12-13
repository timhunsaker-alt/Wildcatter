package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.entity;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterItems;
import dev.wildcatter.block.BoilerBlockEntity;
import dev.wildcatter.block.FireboxBlock;
import dev.wildcatter.block.Leads;
import dev.wildcatter.block.Lines;
import dev.wildcatter.block.LoadBlock;
import dev.wildcatter.block.MultiCableBlockEntity;
import dev.wildcatter.block.PipeBlock;
import dev.wildcatter.block.PumpBlock;
import dev.wildcatter.block.SteamTurbineBlock;
import dev.wildcatter.block.WireBlockEntity;
import dev.wildcatter.block.WireShape;
import dev.wildcatter.fluid.Product;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The pipe wrench and the terminal screwdriver (docs/wrench.md, Tim 2026-12-02):
 * <ul>
 * <li>{@code wrench_pipe_blind}: steel pipe carrying gas past two fireboxes; one side blinded with the wrench: only the other fires;</li>
 * <li>{@code wrench_flare_run}: two products on one run read BLOCKED; a blind between them leaves two clean runs (the viewers' case);</li>
 * <li>{@code wrench_water_blind}: a pump's pipe past two boilers' feed nozzles, one blinded: only the other fills;</li>
 * <li>{@code wrench_cable_lifted}: a cable past two lamps, one lead lifted while dead: only the other lights; on the live cable the
 * screwdriver refuses;</li>
 * <li>{@code wrench_cap_and_unplug}: the wrench caps instrument tubing, the screwdriver unplugs a network port; each draws and names it;</li>
 * <li>{@code wrench_persists}: a blind survives a neighbour update; a lifted mask survives a save and load.</li>
 * </ul>
 */
final class WrenchScenes {
	private WrenchScenes() {
	}

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("wrench_pipe_blind", WrenchScenes::pipeBlind);
		out.put("wrench_flare_run", WrenchScenes::flareRun);
		out.put("wrench_water_blind", WrenchScenes::waterBlind);
		out.put("wrench_cable_lifted", WrenchScenes::cableLifted);
		out.put("wrench_persists", WrenchScenes::persists);
		out.put("wrench_cap_and_unplug", WrenchScenes::capAndUnplug);
		return out;
	}

	private static void ground(GameTestHelper helper, int x2, int z2) {
		for (int x = -1; x <= x2; x++) {
			for (int z = -1; z <= z2; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
	}

	/** Uses {@code tool} on the block at (x, y, z), the hit {@code toward} that side of its centre (on the arm there). */
	static String use(GameTestHelper helper, Player player, Item tool, int x, int y, int z, Direction toward) {
		BlockPos pos = abs(helper, x, y, z);
		Vec3 at = Vec3.atCenterOf(pos).add(toward.getStepX() * 0.4, toward.getStepY() * 0.4, toward.getStepZ() * 0.4);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
		var result = player.getMainHandItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, player.getMainHandItem(),
				new BlockHitResult(at, toward, pos, false)));
		check(helper, result.consumesAction(), "using " + tool + " on " + x + ", " + y + ", " + z + ": " + result);
		return "";
	}

	private static TestGasSource.SourceEntity source(GameTestHelper helper, int x, int y, int z, Product product) {
		helper.getLevel().setBlock(abs(helper, x, y, z), BuiltInRegistries.BLOCK.getValue(WildcatterNeoForgeGameTests.id("gas_source")).defaultBlockState(), 3);
		TestGasSource.SourceEntity s = (TestGasSource.SourceEntity) helper.getLevel().getBlockEntity(abs(helper, x, y, z));
		s.product = product;
		return s;
	}

	private static boolean lit(GameTestHelper helper, int x, int y, int z) {
		return helper.getBlockState(new BlockPos(x, y, z)).getValue(FireboxBlock.LIT);
	}

	/** Gas on steel pipe along z = 0; fireboxes (each under a boiler with water) south of it at x 2 and 4; the second blinded. */
	static void pipeBlind(GameTestHelper helper) {
		ground(helper, 7, 3);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		source(helper, 0, 1, 0, Product.GAS);
		for (int x = 1; x <= 5; x++) {
			put(helper, "gas_line", x, 1, 0);
		}
		for (int x : new int[] {2, 4}) {
			helper.setBlock(new BlockPos(x, 1, 1), WildcatterBlocks.FIREBOX.defaultBlockState().setValue(dev.wildcatter.block.FireboxBlock.FACING, Direction.SOUTH));   // its gas inlet (the back) to the run
		}
		helper.runAfterDelay(3, () -> {
			// blinded before the boilers go on, so neither firebox has wanted heat (or taken gas) yet
			use(helper, player, WildcatterItems.PIPE_WRENCH, 4, 1, 0, Direction.SOUTH);
			BlockState pipe = helper.getBlockState(new BlockPos(4, 1, 0));
			check(helper, PipeBlock.end(pipe, Direction.SOUTH) == PipeBlock.End.BLIND, "the wrench blinds the pipe's side toward the second firebox: " + pipe);
			check(helper, PipeBlock.end(pipe, Direction.EAST) == PipeBlock.End.PIPE && PipeBlock.end(pipe, Direction.WEST) == PipeBlock.End.PIPE, "the run itself stays joined: " + pipe);
			check(helper, PipeBlock.blinds(pipe).equals("blind: south"), "the readout names the blind: " + PipeBlock.blinds(pipe));
			for (int x : new int[] {2, 4}) {
				helper.setBlock(x, 2, 1, WildcatterBlocks.BOILER);
				entity(helper, x, 2, 1, BoilerBlockEntity.class).addWater(4000);
			}
			helper.runAfterDelay(300, () -> {
				check(helper, lit(helper, 2, 1, 1), "the open firebox fires on the run's gas");
				check(helper, !lit(helper, 4, 1, 1), "the blinded firebox gets no gas");
				use(helper, player, WildcatterItems.PIPE_WRENCH, 4, 1, 0, Direction.SOUTH);
				check(helper, PipeBlock.end(helper.getBlockState(new BlockPos(4, 1, 0)), Direction.SOUTH) == PipeBlock.End.FLANGE, "the wrench again takes the blind off: back to its flange");
				helper.runAfterDelay(200, () -> {
					check(helper, lit(helper, 4, 1, 1), "with the blind off the second firebox fires too");
					log("wrench_pipe_blind", "ok");
					helper.succeed();
				});
			});
		});
	}

	/** Gas at one end of a run and pipeline gas at the other: BLOCKED; a blind on the joint in the middle: two clean runs. */
	static void flareRun(GameTestHelper helper) {
		ground(helper, 7, 2);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		source(helper, 0, 1, 0, Product.GAS);
		source(helper, 5, 1, 0, Product.PIPELINE_GAS);
		for (int x = 1; x <= 4; x++) {
			put(helper, "gas_line", x, 1, 0);
		}
		helper.runAfterDelay(5, () -> {
			Lines.Line before = Lines.line(helper.getLevel(), abs(helper, 1, 1, 0));
			check(helper, before.run().blocked(), "two products on one run read BLOCKED: " + before.run().describe());
			use(helper, player, WildcatterItems.PIPE_WRENCH, 2, 1, 0, Direction.EAST);
			check(helper, PipeBlock.blind(helper.getBlockState(new BlockPos(2, 1, 0)), Direction.EAST)
					&& PipeBlock.blind(helper.getBlockState(new BlockPos(3, 1, 0)), Direction.WEST), "pipe to pipe, both lengths take the blind");
			Lines.Line west = Lines.line(helper.getLevel(), abs(helper, 1, 1, 0));
			Lines.Line east = Lines.line(helper.getLevel(), abs(helper, 4, 1, 0));
			check(helper, !west.run().blocked() && west.run().product() == Product.GAS && west.pipes().size() == 2, "west of the blind: gas alone: " + west.run().describe());
			check(helper, !east.run().blocked() && east.run().product() == Product.PIPELINE_GAS && east.pipes().size() == 2, "east of the blind: pipeline gas alone: " + east.run().describe());
			String reading = ((PipeBlock) WildcatterBlocks.GAS_LINE).readout(helper.getLevel(), abs(helper, 2, 1, 0));
			check(helper, !reading.contains("BLOCKED"), "the meter no longer reads BLOCKED: " + reading);
			log("wrench_flare_run", "ok: " + west.run().describe() + " | " + east.run().describe());
			helper.succeed();
		});
	}

	/** A 120 V campfire set at (0, 2, z) and its turbine at (1, 2, z) facing north, the terminal box on its east (right) side. */
	static void starterSet(GameTestHelper helper, int z) {
		helper.setBlock(0, 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		helper.setBlock(0, 2, z, WildcatterBlocks.BOILER);
		entity(helper, 0, 2, z, BoilerBlockEntity.class).addWater(4000);
		helper.setBlock(new BlockPos(1, 2, z), WildcatterBlocks.STEAM_TURBINE.defaultBlockState().setValue(SteamTurbineBlock.FACING, Direction.NORTH));
	}

	/**
	 * The set's cable east to a pump facing south (its terminal box on its west side) standing in water; its discharge up into a pipe
	 * along z = 0 at y 3, past two boilers facing east whose feed nozzles (their north, left, sides) touch it. The second is blinded.
	 */
	static void waterBlind(GameTestHelper helper) {
		ground(helper, 10, 3);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		starterSet(helper, 0);
		put(helper, "single_phase_cable", 2, 2, 0);
		put(helper, "single_phase_cable", 3, 2, 0);
		for (BlockPos stone : new BlockPos[] {new BlockPos(3, 1, 0), new BlockPos(5, 1, 0), new BlockPos(4, 1, -1), new BlockPos(4, 1, 1)}) {
			helper.setBlock(stone, Blocks.STONE);
		}
		helper.setBlock(4, 1, 0, Blocks.WATER);
		helper.setBlock(new BlockPos(4, 2, 0), WildcatterBlocks.PUMP.defaultBlockState().setValue(PumpBlock.FACING, Direction.SOUTH));
		for (int x = 4; x <= 9; x++) {
			put(helper, "pipe", x, 3, 0);
		}
		GridSceneKit.place(helper, WildcatterBlocks.BOILER, 6, 3, 1, Direction.EAST);
		GridSceneKit.place(helper, WildcatterBlocks.BOILER, 8, 3, 1, Direction.EAST);
		helper.runAfterDelay(5, () -> {
			use(helper, player, WildcatterItems.PIPE_WRENCH, 8, 3, 0, Direction.SOUTH);
			check(helper, PipeBlock.blind(helper.getBlockState(new BlockPos(8, 3, 0)), Direction.SOUTH), "the pipe is blinded toward the second boiler");
			helper.runAfterDelay(600, () -> {
				double first = entity(helper, 6, 3, 1, BoilerBlockEntity.class).waterLevel();
				double second = entity(helper, 8, 3, 1, BoilerBlockEntity.class).waterLevel();
				check(helper, first > 0.05, "the open boiler fills from the pump: " + first + "; pump " + GridSceneKit.read(helper, 4, 2, 0));
				check(helper, second == 0, "the blinded boiler takes no water: " + second);
				log("wrench_water_blind", "ok: " + first + " / " + second);
				helper.succeed();
			});
		});
	}

	/** The set's single-phase cable east along z = 0, lamps south of it at x 3 and 5; the lead to the second lifted before steam. */
	static void cableLifted(GameTestHelper helper) {
		ground(helper, 8, 3);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		for (int x = 2; x <= 6; x++) {
			put(helper, "single_phase_cable", x, 2, 0);
		}
		helper.setBlock(3, 2, 1, WildcatterBlocks.ELECTRIC_LAMP);
		helper.setBlock(5, 2, 1, WildcatterBlocks.ELECTRIC_LAMP);
		helper.runAfterDelay(3, () -> {
			use(helper, player, WildcatterItems.TERMINAL_SCREWDRIVER, 5, 2, 0, Direction.SOUTH);
			MultiCableBlockEntity cable = helper.getBlockEntity(new BlockPos(5, 2, 0), MultiCableBlockEntity.class);
			check(helper, cable.lifted(Direction.SOUTH), "the screwdriver lifts the dead lead to the second lamp");
			check(helper, !helper.getBlockState(new BlockPos(5, 2, 0)).getValue(WireShape.ARMS.get(Direction.SOUTH)), "a lifted lead has no arm");
			check(helper, cable.inspect().getString().endsWith("not landed: south"), "the readout says so: " + cable.inspect().getString());
			starterSet(helper, 0);   // the set goes on once the lead is lifted
			helper.succeedWhen(() -> {
				check(helper, helper.getBlockState(new BlockPos(3, 2, 1)).getValue(LoadBlock.LIT), "the landed lamp lights: " + GridSceneKit.read(helper, 3, 2, 0));
				check(helper, !helper.getBlockState(new BlockPos(5, 2, 1)).getValue(LoadBlock.LIT), "the lifted lamp stays dark");
				check(helper, cable.live(), "the cable is live now: " + cable.inspect().getString());
				use(helper, player, WildcatterItems.TERMINAL_SCREWDRIVER, 5, 2, 0, Direction.SOUTH);
				check(helper, cable.lifted(Direction.SOUTH), "on a live cable the screwdriver refuses: the lead stays lifted");
				MultiCableBlockEntity first = helper.getBlockEntity(new BlockPos(3, 2, 0), MultiCableBlockEntity.class);
				use(helper, player, WildcatterItems.TERMINAL_SCREWDRIVER, 3, 2, 0, Direction.SOUTH);
				check(helper, !first.lifted(Direction.SOUTH), "nor will it lift a live lead");
				check(helper, Leads.toggle(helper.getLevel(), abs(helper, 3, 2, 0), Direction.SOUTH).equals("Live: de-energise it first"), "and it says why");
				log("wrench_cable_lifted", "ok");
			});
		});
	}

	/** A blind on two steel pipes survives a neighbour update; a wire's lifted lead survives a save and load, and so does its arm. */
	static void persists(GameTestHelper helper) {
		ground(helper, 5, 3);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		put(helper, "gas_line", 1, 1, 1);
		put(helper, "gas_line", 2, 1, 1);
		put(helper, "wire_hot", 1, 1, 3);
		put(helper, "wire_hot", 2, 1, 3);
		helper.runAfterDelay(3, () -> {
			use(helper, player, WildcatterItems.PIPE_WRENCH, 1, 1, 1, Direction.EAST);
			helper.setBlock(1, 2, 1, Blocks.STONE);   // neighbour updates on both pipes
			helper.setBlock(2, 2, 1, Blocks.STONE);
			put(helper, "gas_line", 3, 1, 1);
			use(helper, player, WildcatterItems.TERMINAL_SCREWDRIVER, 1, 1, 3, Direction.EAST);
			helper.runAfterDelay(3, () -> {
				check(helper, PipeBlock.blind(helper.getBlockState(new BlockPos(1, 1, 1)), Direction.EAST)
						&& PipeBlock.blind(helper.getBlockState(new BlockPos(2, 1, 1)), Direction.WEST), "the blind stays through neighbour updates");
				check(helper, PipeBlock.end(helper.getBlockState(new BlockPos(2, 1, 1)), Direction.EAST) == PipeBlock.End.PIPE, "and the run past it still joins");
				WireBlockEntity wire = helper.getBlockEntity(new BlockPos(1, 1, 3), WireBlockEntity.class);
				WireBlockEntity next = helper.getBlockEntity(new BlockPos(2, 1, 3), WireBlockEntity.class);
				check(helper, wire.lifted(Direction.EAST) && next.lifted(Direction.WEST), "wire to wire both leads lift");
				check(helper, !helper.getBlockState(new BlockPos(1, 1, 3)).getValue(WireShape.ARMS.get(Direction.EAST)), "and the arm goes");
				var registries = helper.getLevel().registryAccess();
				net.minecraft.nbt.CompoundTag saved = wire.saveWithFullMetadata(registries);
				BlockEntity loaded = BlockEntity.loadStatic(wire.getBlockPos(), wire.getBlockState(), saved, registries);
				check(helper, loaded instanceof WireBlockEntity back && back.liftedMask() == wire.liftedMask() && back.lifted(Direction.EAST),
						"the lifted mask survives a save and load: " + saved);
				log("wrench_persists", "ok");
				helper.succeed();
			});
		});
	}

	/** Push-fit runs (docs/wrench.md, Phase 24a): a tube cap on instrument tubing, a port unplugged on network cable. */
	static void capAndUnplug(GameTestHelper helper) {
		ground(helper, 6, 4);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		put(helper, "air_tubing", 1, 1, 1);
		put(helper, "air_tubing", 2, 1, 1);
		put(helper, "control_valve", 3, 1, 1);
		put(helper, "network_cable", 1, 1, 3);
		put(helper, "network_cable", 2, 1, 3);
		helper.runAfterDelay(3, () -> {
			BlockPos tube = new BlockPos(2, 1, 1), cable = new BlockPos(1, 1, 3);
			check(helper, PipeBlock.end(helper.getBlockState(tube), Direction.EAST) != PipeBlock.End.NONE, "tubing draws to an air-actuated valve: " + helper.getBlockState(tube));
			use(helper, player, WildcatterItems.PIPE_WRENCH, 1, 1, 1, Direction.EAST);
			check(helper, PipeBlock.blind(helper.getBlockState(new BlockPos(1, 1, 1)), Direction.EAST) && PipeBlock.blind(helper.getBlockState(tube), Direction.WEST),
					"the wrench caps both ends of the joint");
			use(helper, player, WildcatterItems.PIPE_WRENCH, 1, 1, 3, Direction.EAST);
			check(helper, !PipeBlock.blind(helper.getBlockState(cable), Direction.EAST), "the wrench leaves network cable alone");
			use(helper, player, WildcatterItems.TERMINAL_SCREWDRIVER, 1, 1, 3, Direction.EAST);
			check(helper, PipeBlock.blind(helper.getBlockState(cable), Direction.EAST), "the screwdriver unplugs it");
			check(helper, PipeBlock.blinds(helper.getBlockState(cable)).equals("unplugged: east"), PipeBlock.blinds(helper.getBlockState(cable)));
			use(helper, player, WildcatterItems.TERMINAL_SCREWDRIVER, 1, 1, 3, Direction.EAST);
			check(helper, !PipeBlock.blind(helper.getBlockState(cable), Direction.EAST), "and plugs it back");
			log("wrench_cap_and_unplug", "ok");
			helper.succeed();
		});
	}
}
