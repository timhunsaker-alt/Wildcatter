package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Built From Scratch, episode 8 "Acid, salt and coke" (Chemicals and metals, first half: the scintillometer, the acid plant, Frasch
 * sulfur, chlor-alkali, coke ovens, ammonia; Oil and gas: oil mud): the proof that what the episode films works in normal play.
 * <ul>
 * <li>{@code bfs08_recipes}: every grid the narration describes crafts what it says.</li>
 * <li>{@code bfs08_bus_bar} (a machine scene): the episode's "what goes wrong", in normal play. The cell room laid as ChemicalScenes'
 * chlor_alkali, but its 12.47 kV rectifier set clear of the room, on DC bus bars from its east face (+ over -) to the room's terminals.
 * The - run has one 4 kA bar (the quest's item) in it; the rectifier's dial stepped to 14 kA; the 4 kA bar burns open, the room reads
 * NO DC. A 16 kA bar in its place: the room makes chlorine.</li>
 * </ul>
 */
final class Bfs08Scenes {
	private Bfs08Scenes() {
	}

	static Map<String, Consumer<GameTestHelper>> machineScenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs08_bus_bar", Bfs08Scenes::busBar);
		out.put("bfs08_works_gas", Bfs08Scenes::worksGas);
		out.put("bfs08_dryer_reformer", Bfs08Scenes::dryerReformer);
		return out;
	}

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs08_recipes", Bfs08Scenes::recipes);
		return out;
	}

	static void recipes(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		String st = "wildcatter:steel_ingot", gl = "wildcatter:gas_line";
		Object[][] cases = {
				{"wildcatter:scintillometer", Bfs04Scenes.grid(new String[] {"igi", "rcr", "iii"}, 'i', Items.IRON_INGOT, 'g', Items.GLASS, 'r', Items.REDSTONE, 'c', Items.AMETHYST_SHARD)},
				{"wildcatter:sulfur_furnace", Bfs04Scenes.grid(new String[] {"bbb", "pfb", "bbb"}, 'b', Items.BRICKS, 'p', gl, 'f', Items.BLAST_FURNACE)},
				{"wildcatter:converter", Bfs04Scenes.grid(new String[] {"bpb", "bvb", "bpb"}, 'b', Items.IRON_BLOCK, 'p', gl, 'v', Items.LAPIS_BLOCK)},
				{"wildcatter:coke_oven_battery", Bfs04Scenes.grid(new String[] {"bbb", "bfb", "bbb"}, 'b', Items.BRICKS, 'f', Items.BLAST_FURNACE)},
				{"wildcatter:ammonia_converter", Bfs04Scenes.grid(new String[] {"sps", "ifi", "sis"}, 's', st, 'p', gl, 'i', Items.IRON_BLOCK, 'f', Items.BLAST_FURNACE)},
				{"wildcatter:lpg_bullet", Bfs04Scenes.grid(new String[] {"iii", "ipi", "iii"}, 'i', Items.IRON_BLOCK, 'p', gl)},
				{"wildcatter:membrane_cell_room", Bfs04Scenes.grid(new String[] {"sps", "cic", "scs"}, 's', st, 'p', gl, 'c', "minecraft:copper_block", 'i', Items.IRON_BLOCK)},
				{"wildcatter:rectifier_mv", Bfs04Scenes.grid(new String[] {"scs", "crc", "sis"}, 's', st, 'c', "minecraft:copper_block", 'r', Items.REDSTONE_BLOCK, 'i', Items.IRON_BLOCK)},
				{"wildcatter:dc_bus_4k", Bfs04Scenes.grid(new String[] {"ccc", "b b", "   "}, 'c', Items.COPPER_INGOT, 'b', Items.BRICK)},
				{"wildcatter:dc_bus_16k", Bfs04Scenes.grid(new String[] {"ccc", "b b", "   "}, 'c', "minecraft:copper_block", 'b', Items.BRICK)},
				{"wildcatter:calcium_chloride_unit", Bfs04Scenes.grid(new String[] {"shs", "pcp", "sxs"}, 's', st, 'h', Items.HOPPER, 'p', gl, 'c', Items.CAULDRON, 'x', Items.PISTON)},
				{"wildcatter:bentonite_dryer", Bfs04Scenes.grid(new String[] {"shs", "bpb", "sxs"}, 's', st, 'h', Items.HOPPER, 'b', Items.BRICKS, 'p', gl, 'x', Items.BLAST_FURNACE)},
				{"wildcatter:frasch_wellhead", Bfs04Scenes.grid(new String[] {"ppp", "svs", " s "}, 'p', gl, 's', st, 'v', Items.LEVER)},
		};
		StringBuilder ok = new StringBuilder();
		for (Object[] c : cases) {
			var input = (net.minecraft.world.item.crafting.CraftingInput) c[1];
			var recipe = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, helper.getLevel());
			ItemStack out = recipe.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
			check(helper, out.is(BuiltInRegistries.ITEM.getValue(Identifier.parse((String) c[0]))), "the episode's grid for " + c[0] + " should craft it, not " + out);
			ok.append(c[0].toString().substring(11)).append(" x").append(out.getCount()).append(' ');
		}
		log("bfs08_recipes", "ok: " + ok);
		helper.succeed();
	}

	private static final int U = 2;

	static void busBar(GameTestHelper helper) {
		String scene = "bfs08_bus_bar";
		GridSceneKit.floor(helper, -42, -36, 20, 40);
		dev.wildcatter.block.GasTurbineBlockEntity gt = ChemicalScenes.peaker(helper, -40, -20);
		ChemicalScenes.run(helper, "cable_dist", new int[] {-4, -25}, new int[] {10, -25}, new int[] {10, 4});   // to the rectifier's box (west of its main cell)
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.BRINE_TREATMENT, 0, U, 0, net.minecraft.core.Direction.NORTH);
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.BRINE_SATURATOR, -4, U, 0, net.minecraft.core.Direction.NORTH);
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.MEMBRANE_CELL_ROOM, 4, U, 0, net.minecraft.core.Direction.NORTH);   // x 4-9, z 0-15
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.RECTIFIER_MV, 11, U, 4, net.minecraft.core.Direction.NORTH);         // x 11-13, z 4-7: clear of the room
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.CHLORINE_TRAIN, 0, U, 18, net.minecraft.core.Direction.NORTH);
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.STOCK_TANK, 11, U, 18, net.minecraft.core.Direction.NORTH);            // the 32 % caustic
		ChemicalScenes.run(helper, "gas_line", new int[] {1, 8});
		ChemicalScenes.source(helper, 1, 9, dev.wildcatter.fluid.Product.CO2, 0.1);
		ChemicalScenes.run(helper, "gas_line", new int[] {4, 16}, new int[] {4, 17}, new int[] {3, 17});        // wet chlorine to the train
		ChemicalScenes.run(helper, "gas_line", new int[] {4, 19});
		ChemicalScenes.source(helper, 4, 20, dev.wildcatter.fluid.Product.SULFURIC_ACID, 0.1);                   // drying acid
		ChemicalScenes.run(helper, "gas_line", new int[] {8, 16}, new int[] {8, 17}, new int[] {11, 17});       // caustic to its tank
		// DC: + at U+2 over - at U, from the rectifier's east face (its (2, y, 2): x 14, z 6) round to the room's terminals (x 10, z 8)
		int[][] bus = {{14, 6}, {14, 7}, {14, 8}, {13, 8}, {12, 8}, {11, 8}, {10, 8}};
		for (int[] c : bus) {
			GridSceneKit.put(helper, "dc_bus_16k", c[0], U + 2, c[1]);
			GridSceneKit.put(helper, c[0] == 12 ? "dc_bus_4k" : "dc_bus_16k", c[0], U, c[1]);   // the 4 kA bar in the - run
		}
		// power for the plant's motors, as chlor_alkali's
		GridSceneKit.genset(helper, -10, U, -6);
		ChemicalScenes.run(helper, "cable_industrial", new int[] {-9, -6}, new int[] {-9, 0}, new int[] {-5, 0});
		ChemicalScenes.run(helper, "cable_industrial", new int[] {-9, -1}, new int[] {0, -1});
		GridSceneKit.genset(helper, -12, U, 12);
		ChemicalScenes.run(helper, "cable_industrial", new int[] {-11, 12}, new int[] {0, 12}, new int[] {0, 17});
		ChemicalScenes.mvSet(helper, -20, 26);
		ChemicalScenes.run(helper, "cable_mv", new int[] {-15, 26}, new int[] {-15, 19}, new int[] {-1, 19}, new int[] {-1, 18});
		var saturator = GridSceneKit.entity(helper, -4, U, 0, dev.wildcatter.block.BrineSaturatorBlockEntity.class);
		saturator.slots().set(0, new ItemStack(dev.wildcatter.ore.OreBlocks.MINERALS.get(dev.wildcatter.ore.Ore.HALITE), 16));
		int[][] wet = {{-4, 0}};
		ChemicalScenes.water(helper, wet);
		var room = GridSceneKit.entity(helper, 4, U, 0, dev.wildcatter.block.MembraneCellRoomBlockEntity.class);
		var rect = GridSceneKit.entity(helper, 11, U, 4, dev.wildcatter.block.RectifierBlockEntity.class);
		while (rect.setpoint() < 13_900) {   // the dial stepped up to 14 kA (1, 2, 2.8, 4, 6, 8, 10, 12, 14, 16)
			rect.nextSetpoint();
		}
		GridSceneKit.start(helper, -10, U, -6, () -> { });
		GridSceneKit.start(helper, -12, U, 12, () -> { });
		GridSceneKit.start(helper, -20, U, 26, () -> { });
		net.minecraft.core.BlockPos weak = GridSceneKit.abs(helper, 12, U, 8);
		ChemicalScenes.startPeaker(helper, -40, -20, gt, () -> ChemicalScenes.await(helper, 1600, wet,
				() -> !helper.getLevel().getBlockState(weak).is(dev.wildcatter.WildcatterBlocks.DC_BUS_4K), () -> {
					String burned = "bar " + helper.getLevel().getBlockState(weak) + " | rectifier " + read(helper, 11, U, 4) + " | room " + read(helper, 4, U, 0);
					log(scene, "the 4 kA bar: " + burned);
					check(helper, !helper.getLevel().getBlockState(weak).is(dev.wildcatter.WildcatterBlocks.DC_BUS_4K), "the 4 kA bar should burn open at 14 kA: " + burned);
					GridSceneKit.put(helper, "dc_bus_16k", 12, U, 8);   // the 16 kA bar in its place
					ChemicalScenes.await(helper, 1600, wet, () -> room.making() > 0.5 * dev.wildcatter.fluid.ChlorAlkaliPlant.cl2Kgs() * 3600, () -> {
						String ok = "rectifier " + read(helper, 11, U, 4) + " | room " + read(helper, 4, U, 0) + " | bar " + read(helper, 12, U, 8);
						log(scene, "with the 16 kA bar: " + ok);
						check(helper, room.making() > 0.5 * dev.wildcatter.fluid.ChlorAlkaliPlant.cl2Kgs() * 3600, "with the 16 kA bar the room should make chlorine: " + ok);
						helper.succeed();
					});
				}));
	}

	private static String read(GameTestHelper helper, int x, int y, int z) {
		return GridSceneKit.read(helper, x, y, z);
	}

	/**
	 * The works' gas as the film lays it (Bfs08Episode.utilities and acidPlace), in miniature: the delivery meter station (building, meter
	 * run, regulator skid, tap; DELIVERY, on its RTU battery), the line's account funded, the spine of gas line off the skid's outlet (the
	 * south face of its back bottom cell) up 3, east 14, south 2, the branch east 6 and down to the start-up row along the north side of a
	 * sulfur melter facing west, sulfur in the melter's hopper. Passes when the melter melts on start-up gas.
	 */
	static void worksGas(GameTestHelper helper) {
		String scene = "bfs08_works_gas";
		GridSceneKit.floor(helper, -2, -2, 40, 16);
		var north = net.minecraft.core.Direction.NORTH;
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.METER_BUILDING, 0, U, 0, north);
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.ULTRASONIC_METER_RUN, 3, U, 0, north);
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.REGULATOR_SKID, 4, U, 0, north);
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.PIPELINE_TAP, 4, U, 7, north);
		var station = GridSceneKit.entity(helper, 0, U, 0, dev.wildcatter.block.MeterBuildingBlockEntity.class);
		station.setMode(dev.wildcatter.block.MeterBuildingBlockEntity.Mode.DELIVERY);
		dev.wildcatter.block.SalesGasLine.get(helper.getLevel()).receive(20_000);
		// the spine and the branch, cell by cell as utilities() and acidPlace() lay them (the station at the works' K(-8, 1, -2))
		int[][] gas = {{5, 0, 5}, {5, 1, 5}, {5, 2, 5}, {5, 3, 5}};
		for (int[] c : gas) {
			GridSceneKit.put(helper, "gas_line", c[0], U + c[1], c[2]);
		}
		for (int x = 6; x <= 19; x++) {
			GridSceneKit.put(helper, "gas_line", x, U + 3, 5);
		}
		for (int z = 6; z <= 9; z++) {
			GridSceneKit.put(helper, "gas_line", 19, U + 3, z);   // on down the spine past the branch
		}
		for (int x = 20; x <= 25; x++) {
			GridSceneKit.put(helper, "gas_line", x, U + 3, 7);    // the branch east at z 7
		}
		GridSceneKit.put(helper, "gas_line", 25, U + 2, 7);
		GridSceneKit.put(helper, "gas_line", 25, U + 1, 7);
		for (int x = 25; x <= 33; x++) {
			GridSceneKit.put(helper, "gas_line", x, U, 7);          // the start-up row along the melter's north side
		}
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.SULFUR_MELTER, 26, U, 11, net.minecraft.core.Direction.WEST);   // x 26-33, z 8-11
		helper.getLevel().setBlock(GridSceneKit.abs(helper, 27, U + 3, 8), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
		if (helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 27, U + 3, 8)) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
			h.setItem(0, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("wildcatter:sulfur")), 4));
		}
		// the reformer on the same spine, as the film's ammonia branch: on along the spine, east at z 12, down onto its east face
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.STEAM_REFORMER, 30, U, 13, north);   // x 30-32, z 13-16
		for (int z = 10; z <= 12; z++) {
			GridSceneKit.put(helper, "gas_line", 19, U + 3, z);
		}
		for (int x = 20; x <= 33; x++) {
			GridSceneKit.put(helper, "gas_line", x, U + 3, 12);
		}
		GridSceneKit.put(helper, "gas_line", 33, U + 2, 12);
		GridSceneKit.put(helper, "gas_line", 33, U + 1, 12);
		GridSceneKit.put(helper, "gas_line", 33, U, 12);
		GridSceneKit.put(helper, "gas_line", 33, U, 13);
		GridSceneKit.entity(helper, 30, U, 13, dev.wildcatter.block.WaterUser.class).addWater(100_000);
		helper.runAfterDelay(200, () -> {
			String reformer = read(helper, 30, U, 13);
			log(scene, "reformer on the station's gas: " + reformer + " | skid " + read(helper, 4, U, 0) + " | station " + read(helper, 0, U, 0));
			int fromSkid = dev.wildcatter.block.Plumbing.network(helper.getLevel(), java.util.List.of(GridSceneKit.abs(helper, 5, U, 4)), dev.wildcatter.block.PipeBlock.Kind.GAS).size();
			int fromMelter = dev.wildcatter.block.Plumbing.network(helper.getLevel(), java.util.List.of(GridSceneKit.abs(helper, 26, U, 8)), dev.wildcatter.block.PipeBlock.Kind.GAS).size();
			String melter = read(helper, 26, U, 11), skid = read(helper, 4, U, 0), st = read(helper, 0, U, 0);
			String outlet = String.valueOf(helper.getLevel().getBlockState(GridSceneKit.abs(helper, 5, U, 5)));
			log(scene, "gas network from the skid's back cell " + fromSkid + " pipes, from the melter's north-west cell " + fromMelter + " | outlet " + outlet + " | melter " + melter
					+ " | skid " + skid + " | station " + st);
			// melted on the station's gas: either melting now, or its first molten sulfur held with nowhere to go (no furnace here)
			check(helper, !reformer.contains("NO FUEL"), "the reformer should burn the station's gas: " + reformer + " | skid " + skid);
			check(helper, melter.contains("start-up gas") || melter.contains("nowhere to go"), "the melter should melt on the station's gas: " + melter + " | skid " + skid + " | networks " + fromSkid + " / " + fromMelter);
			helper.succeed();
		});
	}

	/**
	 * The film's bentonite dryer and steam reformer hook-ups in miniature: a 480 V set's cable onto the dryer's box (the west face of its
	 * main cell, facing north), pipeline gas onto its burner (the east face of its bottom cells); the reformer facing north with its gas
	 * coming down a riser onto the east face of its north-east bottom cell, as the film lays both. Passes when the dryer has power and
	 * the reformer has fuel.
	 */
	static void dryerReformer(GameTestHelper helper) {
		String scene = "bfs08_dryer_reformer";
		GridSceneKit.floor(helper, -8, -4, 32, 20);
		var north = net.minecraft.core.Direction.NORTH;
		GridSceneKit.genset(helper, 0, U, 0);                                                       // panel (0, 0), its 480 V east at (1, 0)
		for (int x = 1; x <= 10; x++) {
			GridSceneKit.put(helper, "cable_industrial", x, U, 0);
		}
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.BENTONITE_DRYER, 11, U, 0, north);   // x 11-13, z 0-7; box (10, 0)
		ChemicalScenes.source(helper, 15, 2, dev.wildcatter.fluid.Product.PIPELINE_GAS, 1.0);
		GridSceneKit.put(helper, "gas_line", 14, U, 2);                                              // onto the burner, the dryer's east face
		var dryer = GridSceneKit.entity(helper, 11, U, 0, dev.wildcatter.block.MudMillBlockEntity.class);
		dryer.slots().set(0, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("wildcatter:bentonite")), 4));
		GridSceneKit.place(helper, dev.wildcatter.WildcatterBlocks.STEAM_REFORMER, 20, U, 10, north);   // x 20-22, z 10-13
		for (int y = 1; y <= 5; y++) {
			GridSceneKit.put(helper, "gas_line", 23, U + y, 9);                                       // the riser down from the rack
		}
		GridSceneKit.put(helper, "gas_line", 23, U, 9);
		GridSceneKit.put(helper, "gas_line", 23, U, 10);                                             // onto the reformer's east face
		ChemicalScenes.source(helper, 23, 8, dev.wildcatter.fluid.Product.PIPELINE_GAS, 1.0);       // at the riser's foot side
		GridSceneKit.entity(helper, 20, U, 10, dev.wildcatter.block.WaterUser.class).addWater(100_000);
		GridSceneKit.start(helper, 0, U, 0, () -> helper.runAfterDelay(200, () -> {
			String d = read(helper, 11, U, 0), r = read(helper, 20, U, 10), set = read(helper, 0, U, 0);
			log(scene, "dryer " + d + " | reformer " + r + " | set " + set);
			check(helper, !d.contains("NO POWER"), "the dryer should have its 480 V on the west face of its main cell: " + d);
			check(helper, !r.contains("NO FUEL"), "the reformer should have gas on its east face: " + r);
			helper.succeed();
		}));
	}
}
