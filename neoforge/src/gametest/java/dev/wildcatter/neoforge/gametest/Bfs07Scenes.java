package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.entity;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.BrineWellheadBlock;
import dev.wildcatter.block.BrineWellheadBlockEntity;
import dev.wildcatter.block.GasTurbineBlockEntity;
import dev.wildcatter.block.InjectionPumpBlockEntity;
import dev.wildcatter.block.StorageCompressorBlockEntity;
import dev.wildcatter.block.StorageWellheadBlock;
import dev.wildcatter.block.StorageWellheadBlockEntity;
import dev.wildcatter.block.SwitchgearSectionBlockEntity;
import dev.wildcatter.block.TurbineGeneratorBlockEntity;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.fluid.Product;
import dev.wildcatter.ore.Ore;
import dev.wildcatter.ore.OreBlocks;
import dev.wildcatter.quest.QuestData;
import dev.wildcatter.quest.QuestTracker;
import dev.wildcatter.well.SaltDome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Built From Scratch, episode 7 "High voltage" (Refining and plastic, second half: DIST and HV, Combined cycle, the peaker; Oil and gas:
 * A storage cavern): the proof that what the episode films works in normal play.
 * <ul>
 * <li>{@code bfs07_scout}: the film world's seed ({@code Homestead}) read from the generator's own noise, no client: the overworld biome
 * and the terrain's base height over the ground round the gas well, and the grid salt domes near it with the biome at each centre (a dome
 * is drawn only where its centre is plains, swamp, mangrove or beach: ReservoirData.domeBiome). It logs a map; it checks that a dome with
 * no caprock pool stands within a cable's reach of the gas well.</li>
 * <li>{@code bfs07_recipes}: every grid the narration describes crafts what it says.</li>
 * <li>{@code bfs07_grid} (a long scene): the episode's whole build in normal play, laid out on flat ground. Episode six's steam plant
 * runs (its start skipped by hook: episode five filmed it) with its switchgear against the generator; its feeder's cable gets a branch to
 * episode five's GSU, which now steps its medium voltage up to distribution. The 138 kV yard is built without its relay panel (the
 * episode's "what goes wrong"): the power transformer reads NOT BUILT, needs a relay panel, and nothing passes it; with the panel it forms.
 * The combined cycle (the 16 MW gas turbine, its inlet house, generator and breaker; the HRSG in its stack's place; the 5 MW steam
 * turbine, its generator and breaker, the air-cooled condenser and the HRSG's feed pump) stands on a 13.8 kV bus with a 25 MVA GSU up to
 * 138 kV, cabled to the yard. Its station power is a unit auxiliary transformer on the 13.8 kV bus: with the turbine stopped, the steam
 * plant backfeeds it through the yard and the GSU, so the turbine's starter has medium voltage and a unit substation gives the condenser
 * fans and the feed pump the industrial tier. The turbine starts on pipeline gas (a stand-in source at the gas plant's spare rate),
 * purges, lights, runs up and synchronizes onto the live bus; the HRSG raises steam and the steam turbine synchronizes too. Last, the
 * storage cavern: a salt column, a cased hole, a brine wellhead with an injection pump (fresh water from a water pump on a small steam
 * set) and its brine to a disposal wellhead; the leach at the pump's full rate (the hours of it by hook, as the film skips them); the
 * storage wellhead swapped on, a 10 MVA power transformer on a branch of the 138 kV (the film's line to the dome: the nearest dome the world
 * draws with no oil in its caprock is about 550 m west) stepping down to medium voltage for the 1 MW storage compressor, started direct on
 * line, which debrines the cavern on the pipeline gas left over: CAVERN DRY. All four quests tick.</li>
 * </ul>
 */
final class Bfs07Scenes {
	private Bfs07Scenes() {
	}

	static Map<String, Consumer<GameTestHelper>> machineScenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs07_scout", Bfs07Scenes::scout);
		return out;
	}

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs07_recipes", Bfs07Scenes::recipes);
		return out;
	}

	static Map<String, Consumer<GameTestHelper>> longScenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs07_grid", Bfs07Scenes::grid);
		return out;
	}

	// ---- the film world read from its seed ------------------------------------------------------------------------------------------

	static final long SEED = "Homestead".hashCode();

	static void scout(GameTestHelper helper) {
		String scene = "bfs07_scout";
		var reg = helper.getLevel().registryAccess();
		Holder<NoiseGeneratorSettings> settings = reg.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		RandomState random = RandomState.create(reg.lookupOrThrow(Registries.NOISE), SEED, settings.value());
		MultiNoiseBiomeSource source = MultiNoiseBiomeSource.createFromPreset(
				reg.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		BiomeResolver biomes = source.createResolver(random.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED));
		NoiseBasedChunkGenerator gen = new NoiseBasedChunkGenerator(source, settings);
		LevelHeightAccessor height = LevelHeightAccessor.create(-64, 384);
		java.util.function.BiFunction<Integer, Integer, String> biome = (x, z) -> biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z))
				.unwrapKey().map(k -> k.identifier().getPath()).orElse("?");
		java.util.function.BiFunction<Integer, Integer, Integer> top = (x, z) -> gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, random) - 1;
		// the known points, to check the reading against the world the films built (base ground top 65, the gas well levelled at 63)
		log(scene, "seed " + SEED + " | base (-568, 940): top " + top.apply(-568, 940) + " " + biome.apply(-568, 940)
				+ " | gas well (-478, 980): top " + top.apply(-478, 980) + " " + biome.apply(-478, 980)
				+ " | river (-523, 940): top " + top.apply(-523, 940) + " " + biome.apply(-523, 940));
		// the domes within 400 blocks of the gas well
		StringBuilder near = new StringBuilder();
		boolean usable = false;
		for (int cx = -10; cx <= 4; cx++) {
			for (int cz = -1; cz <= 11; cz++) {
				SaltDome d = SaltDome.inCell(SEED, cx, cz);
				if (d == null) {
					continue;
				}
				double from = Math.hypot(d.centerX() + 478, d.centerZ() - 980);
				if (from > 1000) {
					continue;
				}
				String b = biome.apply(d.centerX(), d.centerZ());
				boolean drawn = dev.wildcatter.well.ReservoirData.domeBiome(biomes.getNoiseBiome(QuartPos.fromBlock(d.centerX()), QuartPos.fromBlock(64), QuartPos.fromBlock(d.centerZ())));
				near.append(String.format("%n  dome %d,%d at (%d, %d) %.0f from the well: r %d, crest %d, cap top %d, ground %d, %s%s, flanks %d, caprock pool %s",
						cx, cz, d.centerX(), d.centerZ(), from, d.radius(), d.crestY(), d.capTop(), top.apply(d.centerX(), d.centerZ()), b, drawn ? " (DRAWN)" : " (not drawn)",
						d.flanks().size(), d.caprockPool() != null));
				usable |= drawn && d.caprockPool() == null;
			}
		}
		log(scene, "domes:" + near);
		// a map round the well and the pad: every 4 blocks, the base height (digits mod 100) and the biome's first letter
		for (String what : new String[] {"height", "biome"}) {
			StringBuilder map = new StringBuilder("map of " + what + ", x -600..-400 west to east, z 920..1100 north to south, every 4 blocks:");
			for (int z = 920; z <= 1100; z += 4) {
				map.append(String.format("%n  z %4d ", z));
				for (int x = -600; x <= -400; x += 4) {
					if (what.equals("height")) {
						int h = top.apply(x, z);
						map.append(h < 63 ? "~~" : String.format("%02d", h % 100));
					} else {
						map.append(biome.apply(x, z).charAt(0));
					}
				}
			}
			log(scene, map.toString());
		}
		check(helper, usable, "a drawn dome with no caprock pool should lie within 1000 blocks of the gas well: " + near);
		log(scene, "ok");
		helper.succeed();
	}

	// ---- the episode's build ----------------------------------------------------------------------------------------------------------

	static final int U = 1;
	/** The quests done before episode 7: episodes 1 to 6. */
	static final String[] EARLIER = {"wood", "stone", "campfire", "iron", "copper", "steel", "field_manual", "steam", "lamp", "protection", "firebox", "plugs",
			"seismograph", "step_up", "rig", "gas_well", "oil_well", "lease", "crude", "engine_parts", "genset", "motor", "mcc", "plc", "poles", "pole_transformer", "padmount",
			"steam_plant", "substation", "switchgear", "crude_unit", "diesel", "gas_plant", "plastic", "cables", "casing_point", "leak_off_test", "choke_kill"};
	/** Pipeline gas, m3/s, at the turbine's fuel nozzle and at the storage compressor: the gas plant's spare after its own users (about 1 m3/s in all). */
	static final double GAS_TURBINE_GAS = 0.7, GAS_CAVERN = 0.3;
	/** Rock salt blocks leached before the storage wellhead goes on (the film skips the hours, with a card: ten minutes a block). */
	static final int CAVERN_BLOCKS = 3;

	// the combined cycle (as the gasTurbine client scene), its 13.8 kV bus, GSU and UAT
	static final int GTX = 20, GTZ = 0;
	// the 138 kV yard, its 138 kV breaker's main cell (H); the transformer (T) and the rest at the layout's places from it
	static final int HX = 32, HZ = -7;
	// the steam plant's generator (episode 5), its switchgear (episode 6: the main facing west on the generator, the feeder south of it)
	static final int GX = 60, GZ = 10;
	// the cavern: the hole's column
	static final int CX = 95, CZ = -25;

	private static boolean done(MinecraftServer server, ServerPlayer player, String quest) {
		return QuestData.get(server).of(player.getStringUUID()).done.contains("wildcatter:" + quest);
	}

	private static void carry(ServerPlayer player, String id, int n) {
		player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), n));
		QuestTracker.check(player);
	}

	private static TestGasSource.SourceEntity source(GameTestHelper helper, int x, int z, Product product, double rate) {
		helper.getLevel().setBlock(abs(helper, x, U, z), BuiltInRegistries.BLOCK.getValue(WildcatterNeoForgeGameTests.id("gas_source")).defaultBlockState(), 3);
		TestGasSource.SourceEntity src = (TestGasSource.SourceEntity) helper.getLevel().getBlockEntity(abs(helper, x, U, z));
		src.product = product;
		src.rate = rate;
		return src;
	}

	private static void line(GameTestHelper helper, String id, int[]... cells) {
		for (int[] c : cells) {
			put(helper, id, c[0], c[1], c[2]);
		}
	}

	/** Straight runs of {@code id} through the corners, at the corners' heights (each leg along one axis). */
	private static void run(GameTestHelper helper, String id, ConductorSize size, int[]... corners) {
		for (int i = 0; i + 1 < corners.length; i++) {
			int[] a = corners[i], b = corners[i + 1];
			int dx = Integer.signum(b[0] - a[0]), dy = Integer.signum(b[1] - a[1]), dz = Integer.signum(b[2] - a[2]);
			for (int x = a[0], y = a[1], z = a[2];; x += dx, y += dy, z += dz) {
				put(helper, id, x, y, z);
				if (size != null && helper.getLevel().getBlockEntity(abs(helper, x, y, z)) instanceof dev.wildcatter.block.MultiCableBlockEntity cable) {
					cable.setSize(size);
				}
				if (x == b[0] && y == b[1] && z == b[2]) {
					break;
				}
			}
		}
	}

	static void grid(GameTestHelper helper) {
		String scene = "bfs07_grid";
		MinecraftServer server = helper.getLevel().getServer();
		GridSceneKit.floor(helper, -2, -46, 110, 30);
		Direction north = Direction.NORTH;

		// ---- episode 6's steam plant and its switchgear -------------------------------------------------------------------------
		BlockPos gen = abs(helper, GX, U, GZ);
		dev.wildcatter.block.SteamPlantLayout.layout().build(helper.getLevel(), gen, north, 0);
		int fz = GZ + 3;   // episode 5's starting set and makeup pump south of the feed pump
		helper.setBlock(new BlockPos(GX, U, fz), WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(dev.wildcatter.block.TransformerBlock.FACING, north));
		helper.setBlock(new BlockPos(GX - 1, 0, fz + 1), WildcatterBlocks.FIREBOX);
		helper.setBlock(new BlockPos(GX - 1, U, fz + 1), WildcatterBlocks.BOILER);
		helper.setBlock(new BlockPos(GX, U, fz + 1), WildcatterBlocks.STEAM_TURBINE);
		helper.setBlock(new BlockPos(GX + 1, 0, fz + 1), Blocks.WATER);
		helper.setBlock(new BlockPos(GX + 1, U, fz + 1), WildcatterBlocks.PUMP);
		put(helper, "pipe", GX + 1, U, fz);
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_MAIN, GX - 3, U, GZ, Direction.WEST);
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_FEEDER, GX - 3, U, GZ + 1, Direction.WEST);
		// episode 7: the feeder's cable (episode 6 ran it east to the rig) gets a branch west to episode 5's GSU, set facing west
		run(helper, "cable_mv", null, new int[] {GX - 1, U + 3, GZ + 1}, new int[] {GX - 7, U + 3, GZ + 1}, new int[] {GX - 7, U, GZ + 1});
		place(helper, WildcatterBlocks.GSU_TRANSFORMER, GX - 8, U, GZ + 1, Direction.WEST);   // x 51-52, z 10-12; throat (53, 11); bushings (51, U+2, 11)

		// ---- the 138 kV yard, its relay panel left out (the mistake) -----------------------------------------------------------------
		int tx = HX + 6, tz = HZ + 2;
		place(helper, WildcatterBlocks.HV_BREAKER_3P, HX, U, HZ, north);           // x 32-33, z -7..1, the line through z -3
		place(helper, WildcatterBlocks.DISCONNECT_HV, HX + 2, U, HZ, north);
		place(helper, WildcatterBlocks.BUS_HV, HX + 4, U, HZ, north);
		place(helper, WildcatterBlocks.POWER_TRANSFORMER, tx, U, tz, north);
		place(helper, WildcatterBlocks.BUS_DIST, HX + 12, U, HZ + 3, north);
		place(helper, WildcatterBlocks.DISCONNECT_DIST, HX + 13, U, HZ + 3, north);
		place(helper, WildcatterBlocks.DIST_BREAKER_3P, HX + 14, U, HZ + 3, north); // x 46-47, z -4..-2: its east face at x 48, z -3
		// the distribution cable: east from the feeder breaker; a branch south to the steam plant's GSU; on east and north to the cavern
		int lz = HZ + 4;
		run(helper, "cable_dist", null, new int[] {HX + 16, U, lz}, new int[] {GX - 10, U, lz}, new int[] {GX - 10, U, GZ + 1}, new int[] {GX - 10, U + 2, GZ + 1});

		// ---- the combined cycle -------------------------------------------------------------------------------------------------------
		place(helper, WildcatterBlocks.GAS_TURBINE, GTX, U, GTZ, north);                  // x 20-23, z 0-9
		place(helper, WildcatterBlocks.GT_INLET_HOUSE, GTX, U, GTZ - 4, north);
		place(helper, WildcatterBlocks.GT_GENERATOR, GTX + 4, U, GTZ + 1, north);         // x 24-27, z 1-6
		place(helper, WildcatterBlocks.GEN_BREAKER, GTX + 5, U, GTZ + 7, north);          // x 25-26, z 7-8
		place(helper, WildcatterBlocks.HRSG, GTX, U, GTZ + 10, north);                    // x 20-24, z 10-21
		place(helper, WildcatterBlocks.STEAM_TURBINE_5, GTX - 3, U, GTZ + 15, north);     // x 17-19, z 15-20
		place(helper, WildcatterBlocks.ST_GENERATOR, GTX - 6, U, GTZ + 15, north);        // x 14-16, z 15-18
		place(helper, WildcatterBlocks.GEN_BREAKER, GTX - 6, U, GTZ + 19, north);         // x 14-15, z 19-20
		place(helper, WildcatterBlocks.AIR_COOLED_CONDENSER, GTX - 8, U, GTZ + 9, north); // x 12-17, z 9-14
		place(helper, WildcatterBlocks.HRSG_FEED_PUMP, GTX + 1, U, GTZ + 22, north);      // x 21-22, z 22-25
		place(helper, WildcatterBlocks.GSU_25, GTX + 11, U, GTZ + 7, north);              // x 29-33, z 4-7, bushings over (31, 4)
		place(helper, WildcatterBlocks.UNIT_AUX_TRANSFORMER, 37, U, 16, north);           // x 36-39, z 13-16, bushings over (37, 13)
		// the 13.8 kV bus duct: the turbine's breaker to the GSU; the steam turbine's breaker over the top; a branch up to the UAT
		run(helper, "bus_duct_gen", null, new int[] {25, U, 9}, new int[] {33, U, 9});
		put(helper, "bus_duct_gen", 31, U, 8);
		run(helper, "bus_duct_gen", null, new int[] {14, U, 21}, new int[] {14, U + 5, 21}, new int[] {14, U + 5, 22}, new int[] {34, U + 5, 22}, new int[] {34, U, 22},
				new int[] {34, U, 9});
		run(helper, "bus_duct_gen", null, new int[] {35, U, 13}, new int[] {35, U + 4, 13}, new int[] {37, U + 4, 13});
		// 138 kV: up off the GSU's bushings' front face, north to the yard's breaker
		run(helper, "cable_hv", null, new int[] {31, U + 4, 3}, new int[] {31, U, 3}, new int[] {31, U, HZ + 4});
		// station power: the UAT's 4.16 kV south and round to the turbine's starter; a branch to a unit substation for 480 V
		run(helper, "cable_mv", null, new int[] {37, U, 17}, new int[] {37, U, 27}, new int[] {8, U, 27}, new int[] {8, U, 2}, new int[] {19, U, 2});
		run(helper, "cable_mv", null, new int[] {7, U, 10}, new int[] {6, U, 10});
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 5, U, 10, Direction.SOUTH);      // x 2-5, z 9-10; 4.16 kV at (6, 10), 480 V at (1, 10)
		ConductorSize big = ConductorSize.KCMIL_500;
		run(helper, "cable_industrial", big, new int[] {1, U, 10}, new int[] {1, U + 1, 10}, new int[] {1, U + 1, 8}, new int[] {11, U + 1, 8}, new int[] {11, U, 8},
				new int[] {11, U, 9});
		run(helper, "cable_industrial", big, new int[] {10, U + 1, 9}, new int[] {10, U + 1, 22}, new int[] {20, U + 1, 22}, new int[] {20, U, 22});
		// pipeline gas to the fuel nozzle (the west face of the turbine's cell at z 6)
		TestGasSource.SourceEntity gtGas = source(helper, GTX - 2, GTZ + 6, Product.PIPELINE_GAS, GAS_TURBINE_GAS);
		put(helper, "gas_line", GTX - 1, U, GTZ + 6);

		// ---- the cavern ---------------------------------------------------------------------------------------------------------------
		for (int x = CX - 4; x <= CX + 4; x++) {
			for (int z = CZ - 4; z <= CZ + 4; z++) {
				for (int y = 1; y <= 10; y++) {
					helper.getLevel().setBlock(abs(helper, x, y, z), OreBlocks.block(Ore.HALITE).defaultBlockState(), 3);
				}
				for (int y = 11; y <= 12; y++) {
					helper.getLevel().setBlock(abs(helper, x, y, z), Blocks.CALCITE.defaultBlockState(), 3);
				}
			}
		}
		int hy = 14;   // the wellhead's height; the hole cased from y 9 up
		for (int y = 9; y < hy; y++) {
			put(helper, "casing", CX, y, CZ);
		}
		BlockPos headPos = abs(helper, CX, hy, CZ);
		helper.getLevel().setBlock(headPos, WildcatterBlocks.BRINE_WELLHEAD.defaultBlockState().setValue(BrineWellheadBlock.FACING, Direction.EAST), 3);
		run(helper, "gas_line", null, new int[] {CX + 1, hy, CZ}, new int[] {CX + 6, hy, CZ});
		helper.getLevel().setBlock(abs(helper, CX + 7, hy, CZ), WildcatterBlocks.DISPOSAL_WELLHEAD.defaultBlockState(), 3);
		place(helper, WildcatterBlocks.INJECTION_PUMP, CX - 6, U, CZ - 4, north);        // x 89-90, z -29..-24; discharge over z -26
		run(helper, "gas_line", null, new int[] {CX - 6, U + 1, CZ - 1}, new int[] {CX - 6, hy, CZ - 1}, new int[] {CX - 6, hy, CZ}, new int[] {CX - 1, hy, CZ});
		// fresh water: a water pump at the injection pump's back end, on a small steam set
		helper.setBlock(new BlockPos(CX - 6, 0, CZ + 3), Blocks.WATER);
		helper.setBlock(new BlockPos(CX - 6, U, CZ + 3), WildcatterBlocks.PUMP);
		put(helper, "pipe", CX - 6, U, CZ + 2);
		helper.setBlock(new BlockPos(CX - 7, U, CZ + 3), WildcatterBlocks.STEAM_TURBINE);
		helper.setBlock(new BlockPos(CX - 8, 0, CZ + 3), WildcatterBlocks.FIREBOX);
		helper.setBlock(new BlockPos(CX - 8, U, CZ + 3), WildcatterBlocks.BOILER);
		// high voltage to the dome (the film: an H-frame line from the GSU's riser; here cable), a 10 MVA power transformer stepping it down to
		// medium voltage; the compressor on its throat; a unit substation for 480 V
		run(helper, "cable_hv", null, new int[] {32, U + 4, 3}, new int[] {CX - 7, U + 4, 3}, new int[] {CX - 7, U + 4, CZ - 12});
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, CX - 3, U, CZ - 12, Direction.WEST);   // x 89-92, z -39..-35; 138 kV at (89, U+4, -37)
		run(helper, "cable_mv", null, new int[] {CX - 2, U, CZ - 12}, new int[] {CX - 2, U, CZ - 9}, new int[] {CX - 7, U, CZ - 9});
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, CX - 8, U, CZ - 9, Direction.SOUTH);  // x 84-87, z -35..-34; 480 V at (83, -34)
		run(helper, "cable_industrial", big, new int[] {CX - 12, U, CZ - 9}, new int[] {CX - 12, U, CZ - 6}, new int[] {CX - 6, U, CZ - 6}, new int[] {CX - 6, U, CZ - 5});
		InjectionPumpBlockEntity pump = entity(helper, CX - 6, U, CZ - 4, InjectionPumpBlockEntity.class);

		// ---- the player and the start -----------------------------------------------------------------------------------------------
		ServerPlayer player = QuestScenes.player(helper, 30, U, -12);
		var progress = QuestData.get(server).of(player.getStringUUID());
		for (String q : EARLIER) {
			progress.done.add("wildcatter:" + q);
		}
		QuestData.get(server).changed();
		TurbineGeneratorBlockEntity plant = (TurbineGeneratorBlockEntity) helper.getLevel().getBlockEntity(gen);
		GasTurbineBlockEntity gt = entity(helper, GTX, U, GTZ, GasTurbineBlockEntity.class);
		long[] mark = {0};
		int[] step = {0};
		helper.runAfterDelay(40, () -> {
			// episode 6's state: the plant hot and running on coal, its starting set lit (episode 5 filmed this start)
			((dev.wildcatter.block.SteamPlantPartBlockEntity) helper.getLevel().getBlockEntity(abs(helper, GX - 1, U, GZ - 3))).insertFuel(new ItemStack(Items.COAL, 64));
			entity(helper, GX - 1, 0, fz + 1, dev.wildcatter.block.FireboxBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 64));
			entity(helper, GX - 1, U, fz + 1, dev.wildcatter.block.BoilerBlockEntity.class).addWater(4000);
			plant.setWaterForTest(2000, 2000);
			plant.setHeatForTest(1.0);
			plant.pushButton();
			// the cavern's small steam set lit (coal, four buckets)
			entity(helper, CX - 8, 0, CZ + 3, dev.wildcatter.block.FireboxBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 64));
			entity(helper, CX - 8, U, CZ + 3, dev.wildcatter.block.BoilerBlockEntity.class).addWater(4000);
			dev.wildcatter.circuit.CircuitManager.markDirty(helper.getLevel());
			log(scene, "built | plant " + plant.formed() + " | yard " + read(helper, tx, U, tz) + " | gt " + read(helper, GTX, U, GTZ));
		});
		for (int t = 100; t <= 60000; t += 20) {
			final int at = t;
			helper.runAfterDelay(t, () -> {
				String g = read(helper, GX, U, GZ);
				if (at % 2000 == 0) {
					log(scene, at + " step " + step[0] + " | plant " + g + " | gt " + read(helper, GTX, U, GTZ) + " | st " + read(helper, GTX - 3, U, GTZ + 15)
							+ " | yard " + read(helper, tx, U, tz) + " | uat " + read(helper, 37, U, 16) + " | gsu5 " + read(helper, GX - 8, U, GZ + 1));
				}
				switch (step[0]) {
					case 0 -> {   // the plant up: close the main and the feeder (episode 6 left them closed; set here)
						if (g.contains("RUNNING")) {
							entity(helper, GX - 3, U, GZ, SwitchgearSectionBlockEntity.class).operate();
							SwitchgearSectionBlockEntity feeder = entity(helper, GX - 3, U, GZ + 1, SwitchgearSectionBlockEntity.class);
							feeder.setPickup(400);
							feeder.operate();
							mark[0] = at;
							step[0] = 1;
						} else {
							check(helper, at < 4000, "the steam plant should run: " + g);
						}
					}
					case 1 -> {   // the mistake: the yard without its relay panel
						if (at >= mark[0] + 200) {
							String yard = read(helper, tx, U, tz);
							String gsu5 = read(helper, GX - 8, U, GZ + 1);
							String uat = read(helper, 37, U, 16);
							log(scene, "the mistake | yard " + yard + " | GSU (episode 5) " + gsu5 + " | main " + read(helper, GX - 3, U, GZ) + " | feeder " + read(helper, GX - 3, U, GZ + 1)
									+ " | UAT " + uat);
							check(helper, yard.contains("NOT BUILT") && yard.contains("relay panel"), "without its relay panel the yard should name it: " + yard);
							place(helper, WildcatterBlocks.RELAY_PANEL, HX + 8, U, HZ, north);
							carry(player, "wildcatter:dist_wire_hot", 4);
							carry(player, "wildcatter:hv_wire_hot", 4);
							carry(player, "wildcatter:power_transformer", 1);
							check(helper, done(server, player, "high_voltage"), "four of each wire and the power transformer should finish DIST and HV");
							mark[0] = at;
							step[0] = 2;
						}
					}
					case 2 -> {   // formed: the steam plant backfeeds the 13.8 kV bus; the turbine's button
						String yard = read(helper, tx, U, tz);
						if (yard.contains("relays")) {
							log(scene, "formed | yard " + yard + " | 138 kV breaker " + read(helper, HX, U, HZ) + " | feeder breaker " + read(helper, HX + 14, U, HZ + 3)
									+ " | GSU 25 " + read(helper, 31, U, 7) + " | UAT " + read(helper, 37, U, 16) + " | unit sub " + read(helper, 5, U, 10) + " | plant " + g);
							gt.pushButton();
							mark[0] = at;
							step[0] = 3;
						} else {
							check(helper, at < mark[0] + 600, "with its relay panel the yard should form: " + yard);
						}
					}
					case 3 -> {   // the start: purge, light, run up, synchronize onto the live bus
						String s3 = read(helper, GTX, U, GTZ);
						if (at == mark[0] + 200) {
							log(scene, "starting | gt " + s3 + " | plant " + g + " | UAT " + read(helper, 37, U, 16));
							check(helper, s3.contains("PURGE"), "the starter should turn it on the UAT's backfed medium voltage: " + s3 + " | plant " + g);
						}
						if (s3.contains("breaker CLOSED")) {
							log(scene, "on line after " + (at - mark[0]) + " ticks | gt " + s3 + " | plant " + g + " | gas " + String.format("%.0f m3 taken", gtGas.taken));
							mark[0] = at;
							step[0] = 4;
						} else {
							check(helper, at < mark[0] + 6000, "the turbine should synchronize within five minutes: " + s3 + " | plant " + g);
						}
					}
					case 4 -> {   // the HRSG warms and the steam turbine joins
						String st = read(helper, GTX - 3, U, GTZ + 15);
						if (st.contains("breaker CLOSED")) {
							String s4 = read(helper, GTX, U, GTZ);
							log(scene, "combined cycle after " + (at - mark[0]) + " ticks | gt " + s4 + " | st " + st + " | hrsg " + read(helper, GTX, U, GTZ + 10)
									+ " | acc " + read(helper, GTX - 8, U, GTZ + 9) + " | feed pump " + read(helper, GTX + 1, U, GTZ + 22) + " | plant " + g);
							check(helper, read(helper, GTX - 8, U, GTZ + 9).contains("running"), "the condenser fans should run: " + read(helper, GTX - 8, U, GTZ + 9));
							carry(player, "wildcatter:gas_turbine", 1);
							carry(player, "wildcatter:hrsg", 1);
							carry(player, "wildcatter:steam_turbine_5", 1);
							check(helper, done(server, player, "combined_cycle"), "the three parts should finish Combined cycle");
							carry(player, "wildcatter:aero_turbine", 1);
							carry(player, "wildcatter:aero_generator", 1);
							check(helper, done(server, player, "peaker"), "the turbine and its generator should finish The aeroderivative peaker");
							carry(player, "wildcatter:sonar_tool", 1);
							carry(player, "wildcatter:storage_compressor", 1);
							player.teleportTo(abs(helper, CX, U, CZ - 8).getX() + 0.5, abs(helper, 0, U, 0).getY(), abs(helper, CX, U, CZ - 8).getZ() + 0.5);
							mark[0] = at;
							step[0] = 5;
						} else {
							check(helper, at < mark[0] + 6000, "the steam turbine should synchronize on the HRSG's steam: " + st + " | hrsg " + read(helper, GTX, U, GTZ + 10)
									+ " | acc " + read(helper, GTX - 8, U, GTZ + 9) + " | pump " + read(helper, GTX + 1, U, GTZ + 22));
						}
					}
					case 5 -> {   // the leach: the injection pump at its full rate, the brine to disposal
						var brine = (BrineWellheadBlockEntity) helper.getLevel().getBlockEntity(headPos);
						String p = pump.inspect().getString();
						java.util.regex.Matcher lps = java.util.regex.Pattern.compile("injecting ([0-9.]+) L/s").matcher(p);
						if (lps.find() && Double.parseDouble(lps.group(1)) > 9.0) {
							log(scene, "leaching | pump " + p + " | head " + brine.inspect().getString());
							check(helper, brine.toDisposal(), "with its brine to disposal it should leach at the pump's full rate: " + brine.inspect().getString());
							for (int k = 0; k < 40 && brine.blocks() < CAVERN_BLOCKS; k++) {   // the hours the film skips, by hook
								brine.testSalt(Ore.HALITE.kgPerBlock());
								brine.inject(helper.getLevel(), 1.0);
							}
							log(scene, "leached | " + brine.blocks() + " m3 | " + brine.inspect().getString());
							helper.getLevel().setBlock(headPos, WildcatterBlocks.STORAGE_WELLHEAD.defaultBlockState().setValue(StorageWellheadBlock.FACING, Direction.EAST), 3);
							run(helper, "gas_line", null, new int[] {CX, U, CZ - 6}, new int[] {CX, hy, CZ - 6}, new int[] {CX, hy, CZ - 1});
							place(helper, WildcatterBlocks.STORAGE_COMPRESSOR, CX - 1, U, CZ - 12, north);   // x 94-96, z -37..-32
							source(helper, CX, CZ - 14, Product.PIPELINE_GAS, GAS_CAVERN);
							put(helper, "gas_line", CX, U, CZ - 13);
							mark[0] = at;
							step[0] = 6;
						} else {
							check(helper, at < mark[0] + 2400, "the injection pump should inject at its full rate: " + p + " | water pump " + read(helper, CX - 6, U, CZ + 3));
						}
					}
					case 6 -> {   // INJECT: the compressor starts direct on line, debrining
						if (at == mark[0] + 40) {
							GridSceneKit.entity(helper, CX, hy, CZ, StorageWellheadBlockEntity.class).setMode(StorageWellheadBlockEntity.Mode.INJECT);
						}
						if (at == mark[0] + 400) {
							var comp = entity(helper, CX - 1, U, CZ - 12, StorageCompressorBlockEntity.class);
							log(scene, "compressor | " + read(helper, CX - 1, U, CZ - 12) + " | 10 MVA " + read(helper, CX - 3, U, CZ - 12) + " | gt " + read(helper, GTX, U, GTZ)
									+ " | head " + read(helper, CX, hy, CZ));
							check(helper, comp.motor().state() == dev.wildcatter.circuit.Motor.State.RUNNING, "the storage compressor should start and run: " + read(helper, CX - 1, U, CZ - 12)
									+ " | 10 MVA " + read(helper, CX - 3, U, CZ - 12));
						}
						var head = GridSceneKit.entity(helper, CX, hy, CZ, StorageWellheadBlockEntity.class);
						if (head.dry()) {
							log(scene, "dry after " + (at - mark[0]) + " ticks | head " + head.inspect().getString() + " | compressor " + read(helper, CX - 1, U, CZ - 12));
							check(helper, done(server, player, "storage_cavern"), "the cavern debrined dry should finish A storage cavern: " + progress.done);
							log(scene, "ok: quests " + progress.done);
							step[0] = 99;
							QuestScenes.leave(helper, player);
							helper.succeed();
						} else if (at > mark[0] + 400 && at % 1000 == 0) {
							log(scene, "debrining | " + head.inspect().getString() + " | compressor " + read(helper, CX - 1, U, CZ - 12));
						}
					}
					default -> {
					}
				}
				if (at == 60000 && step[0] < 99) {
					check(helper, false, "the scene should be done by now: step " + step[0]);
				}
			});
		}
	}

	// ---- recipes --------------------------------------------------------------------------------------------------------------------

	static void recipes(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		String st = "wildcatter:steel_ingot", tc = "wildcatter:turbine_casing", cs = "wildcatter:crankshaft", gl = "wildcatter:gas_line";
		Object[][] cases = {
				{"wildcatter:dist_wire_hot", Bfs04Scenes.grid(new String[] {"iic", "ccg", "r  "}, 'i', Items.IRON_INGOT, 'c', Items.COPPER_INGOT, 'g', Items.GOLD_INGOT, 'r', "minecraft:red_dye")},
				{"wildcatter:hv_wire_hot", Bfs04Scenes.grid(new String[] {"iii", "icc", "r  "}, 'i', Items.IRON_INGOT, 'c', Items.COPPER_INGOT, 'r', "minecraft:red_dye")},
				{"wildcatter:cable_dist", Bfs04Scenes.grid(new String[] {"php", "hnh", "pgp"}, 'p', "wildcatter:plastic_sheet", 'h', "wildcatter:dist_wire_hot",
						'n', "wildcatter:dist_wire_neutral", 'g', "wildcatter:ground_wire")},
				{"wildcatter:cable_hv", Bfs04Scenes.grid(new String[] {"php", "hnh", "pgp"}, 'p', "wildcatter:plastic_sheet", 'h', "wildcatter:hv_wire_hot",
						'n', "wildcatter:hv_wire_neutral", 'g', "wildcatter:ground_wire")},
				{"wildcatter:power_transformer", Bfs04Scenes.grid(new String[] {"sds", "tct", "sds"}, 's', st, 'd', Items.DIAMOND_BLOCK, 't', "wildcatter:substation_transformer_10",
						'c', "minecraft:copper_block")},
				{"wildcatter:gas_turbine", Bfs04Scenes.grid(new String[] {"bcb", "xtx", "bpb"}, 'b', Items.IRON_BLOCK, 'c', "minecraft:copper_block", 'x', cs, 't', tc, 'p', gl)},
				{"wildcatter:hrsg", Bfs04Scenes.grid(new String[] {"bpb", "bwb", "bfb"}, 'b', Items.IRON_BLOCK, 'p', "wildcatter:pipe", 'w', Items.WATER_BUCKET, 'f', Items.BLAST_FURNACE)},
				{"wildcatter:steam_turbine_5", Bfs04Scenes.grid(new String[] {"scs", "xtx", "sss"}, 's', st, 'c', "minecraft:copper_block", 'x', cs, 't', tc)},
				{"wildcatter:aero_turbine", Bfs04Scenes.grid(new String[] {"btb", "xgx", "bpb"}, 'b', Items.IRON_BLOCK, 't', tc, 'x', cs, 'g', "wildcatter:gas_turbine", 'p', gl)},
				{"wildcatter:aero_generator", Bfs04Scenes.grid(new String[] {"bcb", "cgc", "bcb"}, 'b', Items.IRON_BLOCK, 'c', "minecraft:copper_block", 'g', "wildcatter:gt_generator")},
				{"wildcatter:sonar_tool", Bfs04Scenes.grid(new String[] {" g ", "srs", " s "}, 'g', Items.GLASS_PANE, 's', st, 'r', Items.NOTE_BLOCK)},
				{"wildcatter:storage_compressor", Bfs04Scenes.grid(new String[] {"sps", "xmx", "sis"}, 's', st, 'p', gl, 'x', Items.PISTON, 'm', "minecraft:copper_block", 'i', Items.IRON_BLOCK)},
		};
		StringBuilder ok = new StringBuilder();
		for (Object[] c : cases) {
			var input = (net.minecraft.world.item.crafting.CraftingInput) c[1];
			var recipe = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, helper.getLevel());
			ItemStack out = recipe.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
			check(helper, out.is(BuiltInRegistries.ITEM.getValue(Identifier.parse((String) c[0]))), "the episode's grid for " + c[0] + " should craft it, not " + out);
			ok.append(c[0].toString().substring(11)).append(" x").append(out.getCount()).append(' ');
		}
		log("bfs07_recipes", "ok: " + ok);
		helper.succeed();
	}
}
