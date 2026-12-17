package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterItems;
import dev.wildcatter.block.GensetControlPanelBlockEntity;
import dev.wildcatter.block.GensetPartBlockEntity;
import dev.wildcatter.block.GensetSkid;
import dev.wildcatter.quest.QuestData;
import dev.wildcatter.quest.QuestTracker;
import dev.wildcatter.well.Reservoir;
import dev.wildcatter.well.ReservoirData;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * Built From Scratch, episode 6 "Crude to plastic" (refining and plastic, cables, then the land rig on the close deep field): the proof
 * that what the episode films works in normal play.
 * <ul>
 * <li>{@code bfs06_plastic} (a long scene): the gas plant and the cracker before there is any cable. Three-phase cable needs plastic, so
 * until the first sheets come off the pelletizer every motor is fed by busway (copper bar in a steel case, no plastic) at 480 V, and
 * each 4.16 kV motor by a unit substation run backward with its medium-voltage end against the motor's box. The gas plant (compressor,
 * dehydrator, chiller with its refrigeration compressor, stabilizer) runs on the diesel set from the Diesel quest; the cracker
 * (furnace, quench tower, cracked-gas compressor, cold box with its refrigeration compressor, polyethylene reactor and pelletizer) on a
 * second gas set running on the plant's own pipeline gas. The stabilizer's LPG goes to the cracker's bullet; the pipeline gas fires the
 * furnace from the start and the cold box's fuel gas joins it; the excess goes to a flare. The furnace's water comes from a 120 V pump
 * on a small steam set, as at the steam plant. Gas plant and Plastic finish in normal play.</li>
 * <li>{@code bfs06_crude_unit} (a long scene): the topping unit at the oil lease (as the client test's toppingUnit) fed from the lease's
 * stock tank, its skid's 480 V box against a dry-type's industrial side, a small steam set behind it, as episode three's rig and the
 * steam plant's starting set; each cut to its own stock tank. Crude unit ticks on its first output; once the diesel tank holds a
 * bucket's 1,000 L (about 35 minutes) the bucket is filled at the tank and poured into a diesel set's fuel tank, the set started:
 * Diesel.</li>
 * <li>{@code bfs06_kiln}: the medium-voltage switchgear set to work with cable: a 4.16 kV source (a gas set's backward unit substation,
 * standing in for the steam plant's generator) on cable_mv into the main's incoming terminal, the feeder's cable up out of its top to
 * a unit substation, and 480 V cable to the lime kiln's blower and its bagging station. The kiln on pipeline gas and limestone by a
 * hopper, the world's fastProduction on at 50:1: four quicklime bags in about 12 minutes, made into oilwell cement.</li>
 * <li>{@code bfs06_land_rig} (a very long scene, a new world's oilfield rules on): the land rig over a deep gas field, its drive house
 * on 4.16 kV cable from a unit substation run backward off a 500 kW set (the steam plant's switchgear in the film), its 480 V parts (the
 * mud hopper, the BOP accumulator) on cable from a diesel set; water by a 120 V pump on a small steam set; the choke manifold, the
 * mud-gas separator, the flare and the remote choke panel (no 120 V on it: its choke moves by hand at 2 % a second). Everything as a
 * player does it: the top drive clicked in, the console clicked to drill and to stop 8 m above the field's top (from the seismograph's
 * DEEP ECHO), the joints and cement racked, SET CASING (Casing point), 3 m more and the LOT (Leak-off test), the mud weighted to
 * 12.8 ppg by barite bags through the hopper, drilled into the field: a KICK, shut in at the console, weighted to the kill weight, then
 * the kill on the panel, the pump brought up and the choke worked by its lever to hold the schedule: WELL DEAD (Choke kill).</li>
 * </ul>
 */
final class Bfs06Scenes {
	private Bfs06Scenes() {
	}

	/** The land rig's scene: in a batch whose world has a new world's oilfield rules on (OilfieldFollowOnScenes.RULES). */
	static Map<String, Consumer<GameTestHelper>> rigScenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs06_land_rig", Bfs06Scenes::landRig);
		out.put("bfs06_plant_rig", Bfs06Scenes::plantRig);
		return out;
	}

	static Map<String, Consumer<GameTestHelper>> longScenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs06_plastic", Bfs06Scenes::plastic);
		out.put("bfs06_crude_unit", Bfs06Scenes::crudeUnit);
		out.put("bfs06_kiln", Bfs06Scenes::kiln);
		out.put("power_meter_sneak_pickup", Bfs06Scenes::meterSneakPickup);
		out.put("overfrequency_ride_through", Bfs06Scenes::overFrequencyRideThrough);
		out.put("sales_gas_surplus", Bfs06Scenes::salesGasSurplus);   // the sales line's receipt station takes only the plant's surplus
		return out;
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	private static boolean done(MinecraftServer server, ServerPlayer player, String quest) {
		return QuestData.get(server).of(player.getStringUUID()).done.contains("wildcatter:" + quest);
	}

	private static void earlier(MinecraftServer server, ServerPlayer player, String... quests) {
		var p = QuestData.get(server).of(player.getStringUUID());
		for (String q : quests) {
			p.done.add("wildcatter:" + q);
		}
		QuestData.get(server).changed();
	}

	private static void carry(ServerPlayer player, String id, int n) {
		player.getInventory().add(new ItemStack(item(id), n));
		QuestTracker.check(player);
	}

	static final String[] EARLIER = {"wood", "stone", "campfire", "iron", "copper", "steel", "field_manual", "steam", "lamp", "protection", "firebox", "plugs",
			"seismograph", "step_up", "rig", "gas_well", "oil_well", "lease", "crude", "engine_parts", "genset", "motor", "mcc", "plc", "poles", "pole_transformer", "padmount",
			"steam_plant", "substation", "switchgear"};

	private static void line(GameTestHelper helper, String id, int[][] cells) {
		for (int[] c : cells) {
			put(helper, id, c[0], c[1], c[2]);
		}
	}

	private static void runX(GameTestHelper helper, String id, int x1, int x2, int y, int z) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			put(helper, id, x, y, z);
		}
	}

	private static void runZ(GameTestHelper helper, String id, int x, int y, int z1, int z2) {
		for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
			put(helper, id, x, y, z);
		}
	}

	private static void runY(GameTestHelper helper, String id, int x, int y1, int y2, int z) {
		for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
			put(helper, id, x, y, z);
		}
	}

	/** A seed whose shallow gas field lies under {@code at}. */
	static long gasSeed(BlockPos at) {
		for (long s = 1; s < 3_000_000; s++) {
			Reservoir f = Reservoir.at(s, at.getX(), at.getZ(), d -> false);
			if (f != null && f.units() > 100_000 && f.kind() == Reservoir.Kind.GAS && !f.deep()) {
				return s;
			}
		}
		return -1;
	}

	// ---- the crude unit at the lease ---------------------------------------------------------------------------------------------
	static final int[] DSET = {4, 1, 16};   // the Diesel quest's set, facing north

	static int litres(String readout) {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:diesel|LPG|gasoline|crude) ([\\d,]+) L").matcher(readout);
		return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : 0;
	}

	static void crudeUnit(GameTestHelper helper) {
		String scene = "bfs06_crude_unit";
		MinecraftServer server = helper.getLevel().getServer();
		GridSceneKit.floor(helper, -2, -8, 24, 20);
		place(helper, WildcatterBlocks.STOCK_TANK, 12, 1, -5, Direction.NORTH);                // the lease's crude tank, x 12-15, z-5..-2
		place(helper, WildcatterBlocks.TOPPING_SKID, 12, 1, 1, Direction.NORTH);               // x 12-14, z 1..4; its box west of (12, 1)
		place(helper, WildcatterBlocks.TOPPING_COLUMN, 14, 1, 5, Direction.NORTH);             // x 14-15, z 5..6
		place(helper, WildcatterBlocks.TOPPING_HEATER, 16, 1, 6, Direction.NORTH);             // x 16-17, z 6..7
		int[][] tanks = {{6, 1, 5}, {19, 1, 2}, {14, 1, 10}, {10, 1, 10}};                       // gasoline, kerosene, diesel, residue
		for (int[] t : tanks) {
			place(helper, WildcatterBlocks.STOCK_TANK, t[0], t[1], t[2], Direction.NORTH);
		}
		line(helper, "gas_line", new int[][] {{13, 1, -1}, {13, 1, 0}});                          // crude to the skid's suction
		line(helper, "gas_line", new int[][] {{12, 1, 5}, {11, 1, 5}, {10, 1, 5}});              // gasoline off the skid
		line(helper, "gas_line", new int[][] {{16, 1, 5}, {17, 1, 5}, {18, 1, 5}});              // kerosene off the column's east
		line(helper, "gas_line", new int[][] {{15, 1, 7}, {15, 1, 8}, {15, 1, 9}});              // diesel off its south
		line(helper, "gas_line", new int[][] {{13, 1, 6}, {13, 1, 7}, {13, 1, 8}, {13, 1, 9}});  // residue off its west
		// the skid's power: a dry-type, its industrial side (front) east against the skid's box; the small set's turbine behind it
		helper.setBlock(new BlockPos(11, 1, 1), WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(dev.wildcatter.block.TransformerBlock.FACING, Direction.EAST));
		helper.setBlock(new BlockPos(9, 0, 1), WildcatterBlocks.FIREBOX);
		helper.setBlock(new BlockPos(9, 1, 1), WildcatterBlocks.BOILER);
		helper.setBlock(new BlockPos(10, 1, 1), WildcatterBlocks.STEAM_TURBINE);
		helper.setBlock(new BlockPos(11, 0, 2), WildcatterBlocks.GROUND_ROD);
		// the set's makeup water: a 120 V pump in a hole of water against the dry-type's north (120 V) side, facing east so its terminal
		// box is on its south side; its discharge, on top, piped over to the boiler's feed nozzle (its west side). Real ports only
		// (docs/ports.md): the pump stood against the turbine and its pipe touched the boiler's north side.
		helper.setBlock(new BlockPos(11, 0, 0), Blocks.WATER);
		helper.setBlock(new BlockPos(11, 1, 0), WildcatterBlocks.PUMP.defaultBlockState().setValue(dev.wildcatter.block.PumpBlock.FACING, Direction.EAST));
		line(helper, "pipe", new int[][] {{11, 2, 0}, {10, 2, 0}, {9, 2, 0}, {8, 2, 0}, {8, 2, 1}, {8, 1, 1}});
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, DSET[0], DSET[1], DSET[2]), Direction.NORTH, false);
		ServerPlayer player = QuestScenes.player(helper, 8, 1, 14);
		earlier(server, player, EARLIER);
		BlockPos crudeTank = GridSceneKit.abs(helper, 12, 1, -5);
		int[] step = {0};
		helper.runAfterDelay(20, () -> {
			// the lease's tank, filled by its pumpjack since episode three (about 2 L/s)
			((dev.wildcatter.block.StorageTankBlockEntity) helper.getLevel().getBlockEntity(crudeTank)).testFill(dev.wildcatter.fluid.Product.CRUDE, 20_000);
			GridSceneKit.entity(helper, 9, 0, 1, dev.wildcatter.block.FireboxBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 64));
			GridSceneKit.entity(helper, 9, 1, 1, dev.wildcatter.block.BoilerBlockEntity.class).addWater(4000);
		});
		for (int t = 100; t <= 60000; t += 100) {
			final int at = t;
			helper.runAfterDelay(t, () -> {
				String unit = read(helper, 14, 1, 5);
				String dieselTank = read(helper, 14, 1, 10);
				if (at % 2000 == 0 || at <= 600) {
					log(scene, at + " | column " + unit + " | skid " + read(helper, 12, 1, 1) + " | heater " + read(helper, 16, 1, 6) + " | dry-type " + read(helper, 11, 1, 1)
							+ " | turbine " + read(helper, 10, 1, 1) + " | pump " + read(helper, 11, 1, 0) + " | boiler " + read(helper, 9, 1, 1) + " | firebox " + read(helper, 9, 0, 1) + " | gasoline " + read(helper, 6, 1, 5) + " | kerosene " + read(helper, 19, 1, 2) + " | diesel " + dieselTank
							+ " | residue " + read(helper, 10, 1, 10) + " | crude " + read(helper, 12, 1, -5));
				}
				switch (step[0]) {
					case 0 -> {
						if (unit.contains("refining")) {
							carry(player, "wildcatter:topping_column", 1);
							log(scene, "refining at " + at + " | " + unit);
							check(helper, done(server, player, "crude_unit"), "the column carried and its first output should finish Crude unit");
							step[0] = 1;
						}
					}
					case 1 -> {
						if (litres(dieselTank) >= Tuning.DIESEL_BUCKET_UNITS) {
							log(scene, "a bucket's diesel at " + at + " (" + String.format(java.util.Locale.ROOT, "%.1f", at / 1200.0) + " min) | " + dieselTank);
							ItemStack bucket = new ItemStack(Items.BUCKET);
							player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bucket);
							((dev.wildcatter.block.StorageTankBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 14, 1, 10))).bucket(bucket, player, net.minecraft.world.InteractionHand.MAIN_HAND);
							ItemStack held = player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND);
							log(scene, "in hand " + held + " | inventory diesel buckets " + player.getInventory().countItem(WildcatterItems.DIESEL_BUCKET));
							QuestTracker.check(player);
							carry(player, "wildcatter:genset_diesel_engine", 1);
							// the bucket poured into the set's fuel tank (its base cell), and the set started
							BlockPos base = GensetSkid.base(GridSceneKit.abs(helper, DSET[0], DSET[1], DSET[2]), Direction.NORTH, false);
							check(helper, held.is(WildcatterItems.DIESEL_BUCKET), "the bucket should fill with diesel at the tank: " + held);
							ItemStack full = held;
							player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, full);
							net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(base), Direction.UP, base, false);
							helper.getLevel().getBlockState(base).useItemOn(full, helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
							log(scene, "set after the bucket | " + read(helper, DSET[0], DSET[1], DSET[2]));
							GridSceneKit.gensetPanel(helper, DSET[0], DSET[1], DSET[2]).setWantRun(true);
							step[0] = 2;
						}
					}
					case 2 -> {
						String set = read(helper, DSET[0], DSET[1], DSET[2]);
						if (set.contains("RUNNING") && done(server, player, "diesel")) {
							log(scene, "diesel set running at " + at + ", Diesel done | " + set);
							QuestScenes.leave(helper, player);
							step[0] = 99;
							helper.getLevel().setBlock(GridSceneKit.abs(helper, 33, 1, 6), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);   // shut in again
							helper.succeed();
						}
					}
					default -> {
					}
				}
				if (at == 60000 && step[0] < 99) {
					check(helper, false, "step " + step[0] + ": " + unit + " | diesel " + dieselTank);
				}
			});
		}
	}

	// ---- the switchgear, cable and the lime kiln ------------------------------------------------------------------------------------
	static void kiln(GameTestHelper helper) {
		String scene = "bfs06_kiln";
		MinecraftServer server = helper.getLevel().getServer();
		GridSceneKit.floor(helper, -30, -10, 8, 8);
		// the 4.16 kV source: a gas set (on a test gas source) and its backward unit substation, cable_mv to the main's back
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, -25, 1, -3), Direction.NORTH, true);   // engine x -30..-27
		TestGasSource.SourceEntity fuel = OilfieldFollowOnScenes.source(helper, -30, 1, -5, dev.wildcatter.fluid.Product.PIPELINE_GAS, 1.0);
		put(helper, "gas_line", -30, 1, -4);   // the engine's gas inlet, north of its west end
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, -21, 1, -2, Direction.SOUTH);        // x -24..-21, z -3..-2: 480 V west against the panel
		runX(helper, "cable_mv", -20, -12, 1, -2);
		put(helper, "cable_mv", -12, 1, -3);
		// the lineup facing north: the main at x -12, a feeder at x -11 (z -6..-4); the main's incoming terminal the back of its bottom back cell
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_MAIN, -12, 1, -6, Direction.NORTH);
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_FEEDER, -11, 1, -6, Direction.NORTH);
		// the feeder's cable out of the top of its top back cell, over and down to a unit substation's 4.16 kV end
		runZ(helper, "cable_mv", -11, 4, -4, 0);
		put(helper, "cable_mv", -10, 4, 0);
		runY(helper, "cable_mv", -10, 1, 3, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, -9, 1, 0, Direction.NORTH);          // x -9..-6, z 0..1: 4.16 kV west, 480 V east of (-6, 0)
		runX(helper, "cable_industrial", -5, -1, 1, 0);
		runZ(helper, "cable_industrial", -1, 1, 1, 3);
		// the kiln (x 0-2, z 0-2, 14 high), its blower's box west of its main cell; the bagging station against its south face
		place(helper, WildcatterBlocks.LIME_KILN, 0, 1, 0, Direction.NORTH);
		place(helper, WildcatterBlocks.BAGGING_STATION, 0, 1, 3, Direction.NORTH);
		helper.setBlock(new BlockPos(0, 0, 3), Blocks.HOPPER);   // the full bags drop into it
		helper.setBlock(new BlockPos(0, 5, 3), Blocks.HOPPER);   // empty bulk bags on top
		helper.setBlock(new BlockPos(1, 15, 1), Blocks.HOPPER);  // limestone on top of the kiln
		TestGasSource.SourceEntity gas = OilfieldFollowOnScenes.source(helper, 4, 1, 1, dev.wildcatter.fluid.Product.PIPELINE_GAS, 1.0);
		put(helper, "gas_line", 3, 1, 1);
		ServerPlayer player = QuestScenes.player(helper, -3, 1, 6);
		earlier(server, player, EARLIER);
		int[] step = {0};
		long[] mark = {0};
		helper.runAfterDelay(20, () -> {
			GridSceneKit.gensetPanel(helper, -25, 1, -3).setWantRun(true);
			((HopperBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 0, 5, 3))).setItem(0, new ItemStack(WildcatterItems.EMPTY_BULK_BAG, 4));
			HopperBlockEntity lime = (HopperBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 1, 15, 1));
			for (int i = 0; i < 5; i++) {
				lime.setItem(i, new ItemStack(dev.wildcatter.ore.OreBlocks.MINERALS.get(dev.wildcatter.ore.Ore.LIMESTONE), 64));
			}
		});
		for (int t = 100; t <= 40000; t += 20) {
			final int at = t;
			helper.runAfterDelay(t, () -> {
				// the main and the feeder closed, as a player racks them in and closes them on their fronts
				String main = read(helper, -12, 1, -6), feeder = read(helper, -11, 1, -6);
				int bags = helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 0, 0, 3)) instanceof HopperBlockEntity h
						? java.util.stream.IntStream.range(0, h.getContainerSize()).map(i -> h.getItem(i).is(WildcatterItems.EMPTY_BULK_BAG) ? 0 : h.getItem(i).getCount()).sum() : -1;
				if (at % 2000 == 0 || at <= 400 && at % 100 == 0) {
					log(scene, at + " | step " + step[0] + " | set " + read(helper, -25, 1, -3) + " | main " + main + " | feeder " + feeder + " | sub " + read(helper, -9, 1, 0)
							+ " | kiln " + read(helper, 0, 1, 0) + " | bagging " + read(helper, 0, 1, 3) + " | bags " + bags);
				}
				switch (step[0]) {
					case 0 -> {
						if (at == 400) {
							closeSwitchgear(helper, -12, 1, -6);
							closeSwitchgear(helper, -11, 1, -6);
							step[0] = 1;
						}
					}
					case 1 -> {
						if (read(helper, 0, 1, 0).toLowerCase(java.util.Locale.ROOT).contains("burning") || read(helper, 0, 1, 0).contains("kg/h")) {
							dev.wildcatter.Rules.set(dev.wildcatter.Rules.Rule.FAST_PRODUCTION, true);
							dev.wildcatter.TimeScale.set(50);
							log(scene, "kiln running; fastProduction on at 50:1 at " + at + " | " + read(helper, 0, 1, 0));
							mark[0] = at;
							step[0] = 2;
						}
					}
					case 2 -> {
						if (bags >= 4) {
							log(scene, "4 quicklime bags after " + (at - mark[0]) + " ticks (" + String.format(java.util.Locale.ROOT, "%.1f", (at - mark[0]) / 1200.0) + " min) | " + read(helper, 0, 1, 0));
							dev.wildcatter.Rules.set(dev.wildcatter.Rules.Rule.FAST_PRODUCTION, false);
							dev.wildcatter.TimeScale.set(1);
							QuestScenes.leave(helper, player);
							step[0] = 99;
							helper.succeed();
						}
					}
					default -> {
					}
				}
				if (at == 40000 && step[0] < 99) {
					dev.wildcatter.Rules.set(dev.wildcatter.Rules.Rule.FAST_PRODUCTION, false);
					dev.wildcatter.TimeScale.set(1);
					check(helper, false, "step " + step[0] + ": kiln " + read(helper, 0, 1, 0) + " | feeder " + feeder + " | main " + main);
				}
			});
		}
	}

	/** A switchgear section racked in and closed, as a player works its front (right-clicks until it reads CLOSED). */
	static void closeSwitchgear(GameTestHelper helper, int x, int y, int z) {
		BlockPos at = GridSceneKit.abs(helper, x, y, z);
		var state = helper.getLevel().getBlockState(at);
		net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), Direction.NORTH, at, false);
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		for (int i = 0; i < 6 && !read(helper, x, y, z).contains("CLOSED"); i++) {
			state.useWithoutItem(helper.getLevel(), p, hit);
		}
		log("bfs06_kiln", "switchgear " + x + " | " + read(helper, x, y, z));
		QuestScenes.leave(helper, p);
	}

	// ---- the land rig -----------------------------------------------------------------------------------------------------------
	/** A seed that puts a deep gas field under the middle of the hole's deep cell, and its test region. */
	static ReservoirData.TestRegion deepGas(GameTestHelper helper, BlockPos hole, Reservoir[] field) {
		BlockPos o = GridSceneKit.abs(helper, 0, 0, 0);
		int dx = Math.floorDiv(hole.getX(), Tuning.DEEP_FIELD_CELL) * Tuning.DEEP_FIELD_CELL + Tuning.DEEP_FIELD_CELL / 2 - hole.getX();
		int dz = Math.floorDiv(hole.getZ(), Tuning.DEEP_FIELD_CELL) * Tuning.DEEP_FIELD_CELL + Tuning.DEEP_FIELD_CELL / 2 - hole.getZ();
		long seed = -1;
		for (long s = 1; s < 3_000_000 && seed < 0; s++) {
			Reservoir f = Reservoir.at(s, hole.getX() + dx, hole.getZ() + dz);
			if (f != null && f.deep() && f.kind() == Reservoir.Kind.GAS) {
				seed = s;
			}
		}
		check(helper, seed >= 0, "no seed puts a deep gas field under the rig");
		ReservoirData.TestRegion region = new ReservoirData.TestRegion(o.getX() - 20, o.getZ() - 30, o.getX() + 70, o.getZ() + 30, seed, dx, dz);
		ReservoirData.TEST_REGIONS.add(region);
		field[0] = Reservoir.at(seed, hole.getX() + dx, hole.getZ() + dz);
		return region;
	}

	// ---- over-frequency ride-through (Tim, 2026-11-30: NERC PRC-024-2) -------------------------------------------------------------------

	/**
	 * {@code overfrequency_ride_through}: the generators' 81O (FrequencyRideThrough: IEEE 1547-2018, OF2 at 2 s) on the island model the
	 * game runs (FrequencyIsland, the governor droop and secondary control from Tuning). A plant and a set throwing off most of their load
	 * (a land rig stopping) overshoot past 61.5 Hz for longer than the old rule's 1 s and ride through; a 500 kW set alone throwing off all of
	 * its load overspeeds past 62.0 Hz and still trips (OF2).
	 * Held at 61.5 Hz a unit trips after 300 s (OF1); at 62.1 Hz after 2 s (OF2); a 50 Hz island scales the settings.
	 */
	static void overFrequencyRideThrough(GameTestHelper helper) {
		String scene = "overfrequency_ride_through";
		double dt = 0.05;
		double a612 = dev.wildcatter.solver.FrequencyRideThrough.allowedSeconds(61.2, 60), a619 = dev.wildcatter.solver.FrequencyRideThrough.allowedSeconds(61.19, 60),
				a62 = dev.wildcatter.solver.FrequencyRideThrough.allowedSeconds(62.0, 60), e51 = dev.wildcatter.solver.FrequencyRideThrough.allowedSeconds(51.0, 50),
				e509 = dev.wildcatter.solver.FrequencyRideThrough.allowedSeconds(50.99, 50);
		log(scene, String.format(java.util.Locale.ROOT, "settings: 61.19 Hz %s, 61.2 Hz %.0f s, 62.0 Hz %.2f s; 50 Hz island: 50.99 Hz %s, 51.0 Hz %.0f s", a619, a612, a62, e509, e51));
		check(helper, Double.isInfinite(a619) && a612 == 300 && a62 == 2.0 && Double.isInfinite(e509) && e51 == 300, "IEEE 1547's OF1 and OF2 should hold");
		String[] cases = {"plant and set, 1.8 MW to 0.2 MW", "a 500 kW set alone, full load to none"};
		double[][] mw = {{2.0e6, (1.0e6 * Tuning.INERTIA_GENSET + 1.0e6 * Tuning.INERTIA_STEAM) / 2.0e6, 0.9, 0.1}, {0.5e6, Tuning.INERTIA_GENSET, 1.0, 0.0}};
		for (int c = 0; c < 2; c++) {
			var island = new dev.wildcatter.solver.FrequencyIsland(60, Tuning.GOVERNOR_DROOP, Tuning.AGC_SECONDS);
			var relay = new dev.wildcatter.solver.FrequencyRideThrough(60);
			double over = 0, peak = 0, above = 0;
			boolean old = false, tripped = false;
			for (int i = 0; i < 1200; i++) {
				island.step(dt, mw[c][0], mw[c][1], mw[c][0] * mw[c][2]);
			}
			for (int i = 0; i < 12000 && !tripped; i++) {   // ten minutes after the load is thrown off
				island.step(dt, mw[c][0], mw[c][1], mw[c][0] * mw[c][3]);
				double hz = island.hertz();
				peak = Math.max(peak, hz);
				above += hz >= 61.2 ? dt : 0;
				over = hz > 61.5 ? over + dt : 0;
				old |= over >= 1.0;
				tripped = relay.step(dt, hz);
			}
			log(scene, String.format(java.util.Locale.ROOT, "%s: peak %.2f Hz, %.1f s at or above 61.2 Hz, the old rule %s, 1547 %s, back to %.2f Hz", cases[c], peak, above,
					old ? "TRIPS" : "rides through", tripped ? "TRIPS" : "rides through", island.hertz()));
			if (c == 0) {
				check(helper, !tripped, cases[c] + " should ride through: peak " + peak);
			} else {
				check(helper, tripped && peak >= 62.0, cases[c] + " overspeeds past 62 Hz and should still trip (OF2): peak " + peak);
			}
		}
		var held = new dev.wildcatter.solver.FrequencyRideThrough(60);
		double t = 0;
		while (!held.step(dt, 61.5) && t < 400) {
			t += dt;
		}
		var extreme = new dev.wildcatter.solver.FrequencyRideThrough(60);
		int steps = 1;
		while (!extreme.step(dt, 62.1) && steps < 200) {
			steps++;
		}
		log(scene, String.format(java.util.Locale.ROOT, "held at 61.5 Hz: trips after %.1f s; at 62.1 Hz after %.2f s", t, steps * dt));
		check(helper, t > 295 && t < 305, "held at 61.5 Hz it should trip after 300 s: " + t);
		check(helper, steps * dt >= 1.95 && steps * dt <= 2.05 + 1e-9, "at 62.1 Hz it should trip after 2 s (OF2): " + steps * dt);
		helper.succeed();
	}

	// ---- the Power Meter's sneak-click reaches the block (the fix found filming episode 6) -------------------------------------------------

	/**
	 * {@code power_meter_sneak_pickup}: a player sneaking with the Power Meter, through the game's own use path (which skips a block's use
	 * when sneaking with an item in hand), steps a switchgear section's 51 pickup: 100 A, then 200 A, then 400 A; unsneaked, the same click
	 * on its bottom cell reads it and changes nothing.
	 */
	static void meterSneakPickup(GameTestHelper helper) {
		String scene = "power_meter_sneak_pickup";
		GridSceneKit.floor(helper, 0, 0, 6, 6);
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_FEEDER, 2, 1, 2, Direction.NORTH);
		BlockPos at = GridSceneKit.abs(helper, 2, 1, 2);
		var section = (dev.wildcatter.block.SwitchgearSectionBlockEntity) helper.getLevel().getBlockEntity(at);
		ServerPlayer p = helper.makeMockServerPlayerInLevel();
		p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(WildcatterItems.POWER_METER));
		net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), Direction.NORTH, at, false);
		String before = read(helper, 2, 1, 2);
		p.gameMode.useItemOn(p, helper.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
		String plain = read(helper, 2, 1, 2);
		p.setShiftKeyDown(true);
		p.gameMode.useItemOn(p, helper.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
		String once = read(helper, 2, 1, 2);
		p.gameMode.useItemOn(p, helper.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
		String twice = read(helper, 2, 1, 2);
		log(scene, "before " + before + " | plain " + plain + " | once " + once + " | twice " + twice);
		check(helper, before.contains("pickup 100 A") && plain.contains("pickup 100 A"), "a plain click with the meter should read the section, not step it: " + plain);
		check(helper, once.contains("pickup 200 A"), "one sneak-click with the meter should step the pickup to 200 A: " + once);
		check(helper, twice.contains("pickup 400 A"), "a second sneak-click should step it to 400 A: " + twice);
		QuestScenes.leave(helper, p);
		helper.succeed();
	}

	// ---- the rig on the steam plant alone, then with a gas set beside it (Tim, 2026-11-30, option 1) --------------------------------------

	/**
	 * {@code bfs06_plant_rig}: the film's own layout (world x + 490, y - 63, z - 958). Episode five's steam plant (its starting set lit)
	 * on the lineup (main and feeder facing west, the main's incoming terminal on the generator), its feeder's cable over the plant to
	 * the land rig's drive house over a deep gas field. The rig asks more than the plant's 750 kW (uncooled): on the plant alone it
	 * drills slower, through two connections and on into the third stand, and takes nothing off line (docs/multiblocks/land-rig.md).
	 * Then the plant is shut down by hand and a 1 MW gas set put beside it, its unit substation run backward, its 4.16 kV cable joined
	 * onto the feeder's cable; the feeder's 51 pickup raised to 200 A and the main's to 400 A (above the feeder's); the plant lit and
	 * closed in again: the rig draws more than the plant alone could give, drills to its casing point and runs casing with no trip.
	 * <p>
	 * Until 2026-12-17 the first part waited for the rig to trip the plant, as the episode films it: its load jumped as the second
	 * connection ended (55 to 56 m, about 55 Hz, every run). That was the fault {@code rig_own_set} shows on a smaller set.
	 */
	static void plantRig(GameTestHelper helper) {
		String scene = "bfs06_plant_rig";
		MinecraftServer server = helper.getLevel().getServer();
		GridSceneKit.floor(helper, 0, 0, 60, 40);
		for (int x = 0; x <= 60; x++) {
			for (int z = 0; z <= 40; z++) {
				for (int y = 1; y <= 14; y++) {
					helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
				}
			}
		}
		final int gx = 10, gz = 10;
		BlockPos gen = GridSceneKit.abs(helper, gx, 1, gz);
		dev.wildcatter.block.SteamPlantLayout.layout().build(helper.getLevel(), gen, Direction.NORTH, 0);
		var plant = (dev.wildcatter.block.TurbineGeneratorBlockEntity) helper.getLevel().getBlockEntity(gen);
		// the starting set south of the feed pump, as episode five built it
		int fz = gz + 3;
		helper.setBlock(new BlockPos(gx, 1, fz), WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(dev.wildcatter.block.TransformerBlock.FACING, Direction.NORTH));
		helper.setBlock(new BlockPos(gx - 1, 0, fz + 1), WildcatterBlocks.FIREBOX);
		helper.setBlock(new BlockPos(gx - 1, 1, fz + 1), WildcatterBlocks.BOILER);
		// real ports only (docs/ports.md, as Bfs05Scenes): the pump against the dry-type's east side, facing south (its box west), its
		// discharge on top beside the condenser; the turbine facing west, its box north against the dry-type's back
		helper.setBlock(new BlockPos(gx + 1, 0, fz), Blocks.WATER);
		helper.setBlock(new BlockPos(gx + 1, 1, fz), WildcatterBlocks.PUMP.defaultBlockState().setValue(dev.wildcatter.block.PumpBlock.FACING, Direction.SOUTH));
		put(helper, "pipe", gx + 1, 2, fz);
		helper.setBlock(new BlockPos(gx, 1, fz + 1), WildcatterBlocks.STEAM_TURBINE.defaultBlockState().setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, Direction.WEST));
		// the lineup facing west: the main against the generator's terminal, the feeder south of it; the feeder's cable up out of its top
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_MAIN, 7, 1, 10, Direction.WEST);
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_FEEDER, 7, 1, 11, Direction.WEST);
		runX(helper, "cable_mv", 9, 35, 4, 11);
		runZ(helper, "cable_mv", 35, 4, 12, 32);
		put(helper, "cable_mv", 36, 4, 32);
		runY(helper, "cable_mv", 36, 1, 3, 32);
		// the land rig over the hole at (43, 25), its drive house at (37, 32) against the cable's end
		BlockPos hole = GridSceneKit.abs(helper, 43, 1, 25);
		Reservoir[] field = new Reservoir[1];
		ReservoirData.TestRegion region = deepGas(helper, hole, field);
		place(helper, WildcatterBlocks.RIG_SUBSTRUCTURE, 39, 1, 21, Direction.NORTH);
		place(helper, WildcatterBlocks.RIG_MAST, 42, 7, 24, Direction.NORTH);
		place(helper, WildcatterBlocks.RIG_DRAWWORKS, 40, 7, 27, Direction.NORTH);
		place(helper, WildcatterBlocks.MUD_TANKS, 49, 1, 20, Direction.NORTH);
		place(helper, WildcatterBlocks.MUD_PUMP, 53, 1, 21, Direction.NORTH);
		place(helper, WildcatterBlocks.MUD_PUMP, 53, 1, 25, Direction.NORTH);
		place(helper, WildcatterBlocks.RIG_DRIVE_HOUSE, 37, 1, 32, Direction.NORTH);
		place(helper, WildcatterBlocks.BOP_ACCUMULATOR, 31, 1, 13, Direction.NORTH);
		place(helper, WildcatterBlocks.BOP_STACK, 43, 2, 25, Direction.NORTH);
		var rig = GridSceneKit.entity(helper, 39, 1, 21, dev.wildcatter.block.RigSubstructureBlockEntity.class);
		ServerPlayer player = QuestScenes.player(helper, 20, 1, 30);
		earlier(server, player, EARLIER);
		earlier(server, player, "crude_unit", "diesel", "gas_plant", "plastic", "cables");
		int target = hole.getY() - field[0].topY() - 8;
		int alone = 2 * Tuning.LAND_RIG_STAND_BLOCKS + Tuning.LAND_RIG_STAND_BLOCKS / 2;   // on the plant alone: two stands, then half of the third
		check(helper, target > alone + 2 * Tuning.LAND_RIG_STAND_BLOCKS, "the casing point should leave two stands and more to drill with the gas set: " + target + " m");
		log(scene, "deep field top y " + field[0].topY() + ": casing point at " + target + " m");
		int[] step = {0};
		int[] trips = {0};
		long[] mark = {0};
		double[] peak = {0, 0};
		Runnable care = () -> {   // the plant kept in coal and its starting set in coal and water, as a player keeps them through the waits
			var fb = GridSceneKit.entity(helper, gx - 1, 0, fz + 1, dev.wildcatter.block.FireboxBlockEntity.class);
			if (fb.getItem(0).getCount() < 32) {
				fb.setItem(0, new ItemStack(Items.COAL, 64));
			}
			GridSceneKit.entity(helper, gx - 1, 1, fz + 1, dev.wildcatter.block.BoilerBlockEntity.class).addWater(4000);
			((dev.wildcatter.block.SteamPlantPartBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, gx - 1, 1, gz - 3))).insertFuel(new ItemStack(Items.COAL, 16));
		};
		helper.runAfterDelay(20, () -> {
			care.run();
			plant.pushButton();
		});
		for (int t = 40; t <= 160000; t += 20) {
			final int at = t;
			helper.runAfterDelay(t, () -> {
				String g = read(helper, gx, 1, gz), main = read(helper, 7, 1, 10), feeder = read(helper, 7, 1, 11), now = read(helper, 39, 1, 21);
				java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) kW of (\\d+) kW wanted").matcher(now);
				if (m.find()) {
					peak[0] = Math.max(peak[0], Double.parseDouble(m.group(1)));
					peak[1] = Math.max(peak[1], Double.parseDouble(m.group(2)));
				}
				if (at % 2000 == 0) {
					care.run();
					log(scene, at + " | step " + step[0] + " | depth " + rig.depthNow() + " | plant " + g + " | main " + main + " | feeder " + feeder + " | rig " + now
							+ (step[0] >= 3 ? " | set " + read(helper, 18, 1, 15) : "") + " | peak " + peak[0] + " of " + peak[1] + " kW");
				}
				switch (step[0]) {
					case 0 -> {   // the plant up, the lineup closed, drilling on the plant alone
						if (g.contains("RUNNING")) {
							closeSwitchgear(helper, 7, 1, 10);
							closeSwitchgear(helper, 7, 1, 11);
							check(helper, rig.formed() && rig.installTopDrive(), "the rig should be built: " + now);
							rig.testWater(45_000);
							rig.toggle();
							log(scene, "drilling on the plant alone at " + at + " | " + rig.inspect().getString());
							mark[0] = at;
							step[0] = 1;
						}
					}
					case 1 -> {   // the plant alone is short of what the rig wants: it drills slower and takes nothing off line
						long took = at - mark[0];
						String how = " after " + took + " ticks at " + rig.depthNow() + " m, peak " + peak[0] + " of " + peak[1] + " kW | plant " + g
								+ " | main " + main + " | feeder " + feeder + " | rig " + now;
						boolean off = g.contains("TRIPPED") || main.contains("TRIPPED") || feeder.contains("TRIPPED") || (took > 200 && now.contains("UNDERVOLTAGE"));
						check(helper, !off, "the rig should drill slower on the plant alone, not take it off line:" + how);
						check(helper, took <= 20000, "the rig should have drilled " + alone + " m on the plant alone:" + how);   // by simulation 3,700 to 6,000 ticks
						if (rig.depthNow() >= alone) {
							check(helper, now.contains("POWER LIMITED"), "the rig should be held to what the plant can give:" + how);
							log(scene, "on the plant alone it drilled on" + how);
							plant.pushButton();   // shut down by hand for the work on the rig's cable
							step[0] = 2;
						}
					}
					case 2 -> {   // the second source: a 1 MW gas set beside the plant, its unit substation backward, its cable onto the feeder's
						GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, 18, 1, 15), Direction.NORTH, true);   // x 12..18, z 15..16
						OilfieldFollowOnScenes.source(helper, 12, 1, 14, dev.wildcatter.fluid.Product.GAS, 1.0);        // the separator's gas, in the film (south of the condenser)
						put(helper, "gas_line", 13, 1, 14);                                                              // the engine's gas inlet (x 13)
						place(helper, WildcatterBlocks.UNIT_SUBSTATION, 22, 1, 16, Direction.SOUTH);                     // x 19..22, z 15..16: 480 V west on the panel
						runY(helper, "cable_mv", 23, 1, 4, 16);
						runZ(helper, "cable_mv", 23, 4, 12, 15);                                                       // onto the feeder's cable at (23, 4, 11)
						((dev.wildcatter.block.SwitchgearSectionBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 7, 1, 11))).setPickup(200);
						((dev.wildcatter.block.SwitchgearSectionBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 7, 1, 10))).setPickup(400);
						GridSceneKit.gensetPanel(helper, 18, 1, 15).setWantRun(true);
						dev.wildcatter.circuit.CircuitManager.markDirty(helper.getLevel());
						log(scene, "the gas set beside the plant at " + at + " | set " + read(helper, 18, 1, 15) + " | sub " + read(helper, 22, 1, 16) + " | main " + read(helper, 7, 1, 10)
								+ " | feeder " + read(helper, 7, 1, 11));
						mark[0] = at;
						step[0] = 3;
					}
					case 3 -> {   // the starting set restarted if it tripped, the plant lit again, the set started, the lineup closed again
						String small = read(helper, gx, 1, fz + 1);
						if (small.contains("TRIPPED")) {
							GridSceneKit.entity(helper, gx, 1, fz + 1, dev.wildcatter.block.SteamTurbineBlockEntity.class).resetTrip();
							log(scene, "the starting set restarted at " + at + " | " + small);
						}
						if (g.contains("TRIPPED")) {
							plant.pushButton();
						} else if (g.contains("COLD")) {
							plant.pushButton();
						}
						if (read(helper, 18, 1, 15).contains("STOPPED: right-click to start")) {
							GridSceneKit.gensetPanel(helper, 18, 1, 15).setWantRun(true);
						}
						if (g.contains("RUNNING") && read(helper, 18, 1, 15).contains("RUNNING")) {
							closeSwitchgear(helper, 7, 1, 10);
							closeSwitchgear(helper, 7, 1, 11);
							peak[0] = 0;
							peak[1] = 0;
							log(scene, "both up at " + at + " | plant " + g + " | set " + read(helper, 18, 1, 15) + " | rig " + read(helper, 39, 1, 21));
							mark[0] = at;
							step[0] = 4;
						}
					}
					case 4 -> {   // drilling on to the casing point: no trip allowed now
						if (g.contains("TRIPPED") || main.contains("TRIPPED") || feeder.contains("TRIPPED") || read(helper, 18, 1, 15).contains("TRIPPED")) {
							trips[0]++;
							check(helper, false, "with the gas set beside it nothing should trip: plant " + g + " | main " + main + " | feeder " + feeder + " | set "
									+ read(helper, 18, 1, 15) + " | rig " + now + " | peak " + peak[0] + " of " + peak[1]);
						}
						if (rig.depthNow() >= target) {
							check(helper, peak[0] > Tuning.PLANT_WATTS / 1000, "with the gas set beside it the rig should draw more than the plant alone could give: peak " + peak[0]
									+ " of " + peak[1] + " kW | rig " + now);   // by simulation 1,190 kW or more, and 806 at most on the plant alone
							log(scene, "casing point " + rig.depthNow() + " m after " + (at - mark[0]) + " ticks | " + rig.toggle().getString() + " | peak " + peak[0] + " of " + peak[1]);
							step[0] = 5;
						}
					}
					case 5 -> {   // casing run: its load steps (the casing's weight on and off the hook) must not trip anything either
						if (rig.phase() == dev.wildcatter.block.RigSubstructureBlockEntity.Phase.IDLE) {
							rig.rackUp(new ItemStack(WildcatterItems.CASING_JOINT, rig.jointsNeeded()));
							rig.rackUp(new ItemStack(WildcatterItems.OILWELL_CEMENT, Tuning.CASING_CEMENT_BAGS));
							log(scene, "casing | " + rig.consoleCasing(helper.getLevel()).getString());
							mark[0] = at;
							step[0] = 6;
						}
					}
					case 6 -> {
						if (g.contains("TRIPPED") || main.contains("TRIPPED") || feeder.contains("TRIPPED") || read(helper, 18, 1, 15).contains("TRIPPED")) {
							check(helper, false, "running casing nothing should trip: plant " + g + " | main " + main + " | feeder " + feeder + " | set " + read(helper, 18, 1, 15)
									+ " | rig " + now);
						}
						if (rig.shoeDepth() > 0 && rig.phase() == dev.wildcatter.block.RigSubstructureBlockEntity.Phase.IDLE) {
							log(scene, "ok: casing set after " + (at - mark[0]) + " ticks | peak " + peak[0] + " of " + peak[1] + " kW | plant " + g + " | set " + read(helper, 18, 1, 15)
									+ " | casing_point " + done(server, player, "casing_point"));
							step[0] = 99;
							ReservoirData.TEST_REGIONS.remove(region);
							QuestScenes.leave(helper, player);
							helper.succeed();
						}
					}
					default -> {
					}
				}
				if (at == 160000 && step[0] < 99) {
					check(helper, false, "the scene should be done: step " + step[0] + " | plant " + g + " | rig " + now);
				}
			});
		}
	}

	/** Holds the choke where the schedule wants it by its lever (jog), as a player at the panel does: the target as OilfieldFollowOnScenes.operate. */
	static void handChoke(dev.wildcatter.block.RigSubstructureBlockEntity rig, boolean pumpUp) {
		var panel = rig.panel();
		var well = rig.well();
		if (panel == null || well == null) {
			return;
		}
		double spm = (panel.readMa(5) - 4) / 16 * 60;
		double choke = (panel.readMa(1) - 4) / 16;
		double next;
		if (!panel.pumpOn()) {
			next = rig.killNote().startsWith("kill mud all round") || rig.killNote().startsWith("FLOW CHECK") ? 1.0 : 0.0;
		} else if (pumpUp || spm < Tuning.SCR_SPM - 1e-6) {
			double r = Math.min(1, (spm + Tuning.PUMP_SPM_PER_S * 3 / 20) / Tuning.SCR_SPM);
			next = r * Math.sqrt(Tuning.CHOKE_K_PSI / Math.max(1, rig.killSheet().sicp()));
		} else {
			double dpp = (panel.readMa(2) - 4) / 16 * 1000;
			double err = dpp - rig.schedulePsi();
			next = choke * Math.max(1 / 1.03, Math.min(1.03, Math.exp(0.02 * err * 0.15)));
		}
		panel.jog(next > choke + 0.004 ? 1 : next < choke - 0.004 ? -1 : 0);
	}

	static void landRig(GameTestHelper helper) {
		String scene = "bfs06_land_rig";
		MinecraftServer server = helper.getLevel().getServer();
		int y = 1;
		BlockPos hole = GridSceneKit.abs(helper, 30, y, 0);
		Reservoir[] field = new Reservoir[1];
		ReservoirData.TestRegion region = deepGas(helper, hole, field);
		GridSceneKit.floor(helper, -4, -16, 52, 18);
		// the rig (OilfieldScenes.landRig's layout, hole at (30, 0)): its drive house on 4.16 kV cable from a gas set's backward unit substation
		dev.wildcatter.block.RigSubstructureBlockEntity rig = OilfieldScenes.landRig(helper, y);
		place(helper, WildcatterBlocks.BOP_ACCUMULATOR, 18, y, -12, Direction.NORTH);
		place(helper, WildcatterBlocks.BOP_STACK, 30, y + 1, 0, Direction.NORTH);
		OilfieldFollowOnScenes.chokeSystem(helper, y, true);
		// the mud hopper against the tanks' east face, facing south (x 39-40, z 3-5), its box east of its main cell; a hopper on top
		place(helper, WildcatterBlocks.MUD_HOPPER, 40, y, 5, Direction.SOUTH);
		helper.setBlock(new BlockPos(40, 4, 5), Blocks.HOPPER);
		// the 480 V parts on cable from a diesel set east of the pumps: the hopper's box (41, 5), the accumulator's (17, -12)
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, 46, y, 7), Direction.NORTH, false);   // x 40-46, z 7..8; terminal x 47
		line(helper, "cable_industrial", new int[][] {{47, 1, 7}, {47, 1, 6}, {47, 1, 5}});
		runX(helper, "cable_industrial", 41, 46, 1, 5);
		runZ(helper, "cable_industrial", 47, 1, -14, 4);
		runX(helper, "cable_industrial", 17, 46, 1, -14);
		runZ(helper, "cable_industrial", 17, 1, -13, -12);
		// the tanks' water: a 120 V pump in water south of the tanks, on a small steam set
		helper.setBlock(new BlockPos(37, 0, 8), Blocks.WATER);
		// real ports only (docs/ports.md): the pump faces north (its box east), the turbine faces south (its box west, against the
		// pump's); the pump's discharge, on top, over and down into the old pipe north of it
		helper.setBlock(new BlockPos(37, 1, 8), WildcatterBlocks.PUMP.defaultBlockState().setValue(dev.wildcatter.block.PumpBlock.FACING, Direction.NORTH));
		line(helper, "pipe", new int[][] {{37, 2, 8}, {37, 2, 7}, {37, 1, 7},
				{37, 0, 7}, {36, 0, 7}, {35, 0, 7}, {35, 0, 6}, {35, 1, 6}});   // under the drive house's corner to the suction, on the tanks' west side
		helper.setBlock(new BlockPos(38, 1, 8), WildcatterBlocks.STEAM_TURBINE.defaultBlockState().setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, Direction.SOUTH));
		helper.setBlock(new BlockPos(39, 0, 8), WildcatterBlocks.FIREBOX);
		helper.setBlock(new BlockPos(39, 1, 8), WildcatterBlocks.BOILER);
		ServerPlayer player = QuestScenes.player(helper, 20, 1, 12);
		earlier(server, player, EARLIER);
		earlier(server, player, "crude_unit", "diesel", "gas_plant", "plastic", "cables");
		int target = hole.getY() - field[0].topY() - 8;   // 8 m above the field's top: the casing point
		log(scene, "deep gas field top y " + field[0].topY() + " under the hole at y " + hole.getY() + ": casing point at " + target + " m");
		int[] step = {0};
		long[] mark = {0};
		boolean[] pumpUp = {true};
		helper.runAfterDelay(20, () -> {
			GridSceneKit.entity(helper, 39, 0, 8, dev.wildcatter.block.FireboxBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 64));
			GridSceneKit.entity(helper, 39, 1, 8, dev.wildcatter.block.BoilerBlockEntity.class).addWater(4000);
			((GensetPartBlockEntity) helper.getLevel().getBlockEntity(GensetSkid.base(GridSceneKit.abs(helper, 46, y, 7), Direction.NORTH, false))).setFuel(1000);
			GridSceneKit.gensetPanel(helper, 46, y, 7).setWantRun(true);
			((GensetPartBlockEntity) helper.getLevel().getBlockEntity(GensetSkid.base(GridSceneKit.abs(helper, 10, y, 7), Direction.NORTH, false))).setFuel(2000);
			GridSceneKit.gensetPanel(helper, 10, y, 7).setWantRun(true);
		});
		helper.runAfterDelay(400, () -> {
			// the top drive clicked into the mast; the rig's parts carried for the quest
			check(helper, rig.formed() && rig.installTopDrive(), "the rig should be built: " + read(helper, 26, y, -4));
			carry(player, "wildcatter:rig_substructure", 1);
			carry(player, "wildcatter:lime_kiln", 1);
			carry(player, "wildcatter:casing_joint", 16);   // a stack: the quest asks for 4, the casing run takes the rack's
			log(scene, "rig formed | " + read(helper, 26, y, -4) + " | set " + read(helper, 10, y, 7) + " | diesel " + read(helper, 46, y, 7) + " | tanks " + read(helper, 36, y, -5));
			rig.toggle();   // the console: drill
		});
		for (int t = 420; t <= 160000; t++) {
			final int at = t;
			helper.runAfterDelay(t, () -> {
				if (step[0] >= 7 && step[0] < 99) {
					handChoke(rig, pumpUp[0]);
				}
				if (at % 20 != 0) {
					return;
				}
				String now = read(helper, 26, y, -4);
				for (int[] set : new int[][] {{10, y, 7}, {46, y, 7}}) {   // a set tripped (a load thrown off it): the player resets and starts it, as its readout asks
					if (read(helper, set[0], set[1], set[2]).contains("TRIPPED")) {
						// no hand reset since the over-frequency ride-through (Tim, 2026-11-30): a set tripping now fails the scene
						check(helper, false, "no set should trip (over-frequency now rides through): " + read(helper, set[0], set[1], set[2]) + " | rig " + now);
					} else if (read(helper, set[0], set[1], set[2]).contains("STOPPED")) {
						GridSceneKit.gensetPanel(helper, set[0], set[1], set[2]).pushButton();
					}
				}
				if (at % 2000 == 0) {   // the sets topped up with diesel, as a player keeps them going
					for (int[] set : new int[][] {{10, y, 7}, {46, y, 7}}) {
						((GensetPartBlockEntity) helper.getLevel().getBlockEntity(GensetSkid.base(GridSceneKit.abs(helper, set[0], set[1], set[2]), Direction.NORTH, false))).setFuel(2000);
					}
				}
				java.util.regex.Matcher water = java.util.regex.Pattern.compile("mud water (\\d+) of 60").matcher(now);
				if (water.find() && Integer.parseInt(water.group(1)) >= 45 && helper.getBlockState(new BlockPos(37, 1, 7)).getBlock() != Blocks.AIR) {
					// tanks at 45 m3: the pipe from the water pump taken out, so the drilling draws them down and the barite has room
					helper.setBlock(new BlockPos(37, 1, 7), Blocks.AIR);
					helper.setBlock(new BlockPos(37, 2, 7), Blocks.AIR);   // the re-routed discharge's elbow (docs/ports.md) touches the tanks too
					log(scene, "water pump's pipe out at " + at + " | " + now);
				}
				if (at % 2000 == 0) {
					log(scene, at + " | step " + step[0] + " | depth " + rig.depthNow() + " | " + now + " | panel " + read(helper, 33, y + 6, -3) + " | hopper " + read(helper, 40, y, 5)
							+ " | accumulator " + read(helper, 18, y, -12) + " | set " + read(helper, 10, y, 7));
				}
				switch (step[0]) {
					case 0 -> {   // drilling to the casing point, then stop
						if (rig.depthNow() >= target) {
							log(scene, "at the casing point " + rig.depthNow() + " m at " + at + " | " + rig.toggle().getString());
							step[0] = 1;
						}
					}
					case 1 -> {   // the joints and cement racked by hand, SET CASING
						if (rig.phase() == dev.wildcatter.block.RigSubstructureBlockEntity.Phase.IDLE) {
							int joints = rig.jointsNeeded();
							rig.rackUp(new ItemStack(WildcatterItems.CASING_JOINT, joints));
							rig.rackUp(new ItemStack(WildcatterItems.OILWELL_CEMENT, Tuning.CASING_CEMENT_BAGS));
							log(scene, "racked " + joints + " joints, 4 bags | " + rig.consoleCasing(helper.getLevel()).getString());
							mark[0] = at;
							step[0] = 2;
						}
					}
					case 2 -> {
						if (rig.shoeDepth() > 0 && rig.phase() == dev.wildcatter.block.RigSubstructureBlockEntity.Phase.IDLE) {
							log(scene, "casing set after " + (at - mark[0]) + " ticks | " + now + " | casing_point " + done(server, player, "casing_point"));
							rig.toggle();
							step[0] = 3;
						}
					}
					case 3 -> {   // 3 m of new hole, stop, the LOT
						if (rig.depthNow() >= rig.shoeDepth() + Tuning.LOT_NEW_HOLE_M) {
							rig.toggle();
							step[0] = 4;
						}
					}
					case 4 -> {
						if (rig.phase() == dev.wildcatter.block.RigSubstructureBlockEntity.Phase.IDLE) {
							log(scene, "LOT | " + rig.consoleCasing(helper.getLevel()).getString() + " | leak_off_test " + done(server, player, "leak_off_test"));
							// the mud weighted to 12.8 ppg before drilling in: barite bags through the hopper, a bag a minute
							carry(player, "wildcatter:barite_mill", 1);
							mark[0] = at;
							step[0] = 5;
						}
					}
					case 5 -> {   // keep the hopper fed until 12.8 ppg, then drill in
						feedBarite(helper);
						if (rig.mudPpg() >= 12.8) {
							clearBarite(helper);
							log(scene, "weighted to " + String.format("%.2f", rig.mudPpg()) + " ppg in " + (at - mark[0]) + " ticks | " + now);
							rig.toggle();
							step[0] = 6;
						}
					}
					case 6 -> {   // the kick, shut in at the console
						if (rig.phase() == dev.wildcatter.block.RigSubstructureBlockEntity.Phase.KICK) {
							log(scene, "KICK at " + at + " | " + now);
							String shut = rig.shutIn(helper.getLevel()).getString();
							var sheet = rig.killSheet();
							log(scene, "shut in | " + shut + (sheet == null ? "" : String.format(" | kill sheet SIDPP %.1f SICP %.1f KMW %.2f ICP %.1f FCP %.1f, MAASP %.1f",
									sheet.sidpp(), sheet.sicp(), sheet.kmw(), sheet.icp(), sheet.fcp(), rig.maasp())));
							mark[0] = at;
							step[0] = 65;
						}
					}
					case 65 -> {   // weighted to the kill weight, then the pump up on the panel
						feedBarite(helper);
						var sheet = rig.killSheet();
						if (sheet != null && rig.mudPpg() >= sheet.kmw() - 1e-6) {
							clearBarite(helper);
							log(scene, "kill weight " + String.format("%.2f", rig.mudPpg()) + " after " + (at - mark[0]) + " ticks shut in | " + now);
							carry(player, "wildcatter:choke_manifold", 1);
							carry(player, "wildcatter:remote_choke_panel", 1);
							log(scene, rig.panel().pump(true));
							pumpUp[0] = true;
							mark[0] = at;
							step[0] = 7;
						}
					}
					case 7 -> {
						var well = rig.well();
						if (well == null) {
							log(scene, "WELL DEAD at " + at + " (" + (at - mark[0]) + " ticks of kill) | " + now);
							step[0] = 8;
						} else {
							if (rig.panel() != null && rig.panel().pumpOn() && well.spm() >= Tuning.SCR_SPM - 1e-6) {
								pumpUp[0] = false;
							}
							if (rig.panel() != null && !rig.panel().pumpOn() && well.strokes() < 1) {   // a second kick: start again
								log(scene, "second kick, starting again | " + now);
								rig.panel().pump(true);
								pumpUp[0] = true;
							}
							var s = rig.killSheet();
							if (rig.panel().pumpOn() && s != null && well.strokes() > s.strokesCirculation() + 5 && !well.gasInHole() && well.lightestPpg() + 0.05 >= rig.killWeight() - 1e-6) {
								log(scene, "kill mud round | " + rig.panel().pump(false));
							}
							if (at % 600 == 0) {
								log(scene, "killing | " + rig.killNote() + " | DPP " + String.format("%.0f", well.dppGauge()) + " schedule " + String.format("%.0f", rig.schedulePsi())
										+ " casing " + String.format("%.0f", well.casingPsi()) + " choke " + String.format("%.2f", well.choke()) + " spm " + String.format("%.0f", well.spm()));
							}
						}
					}
					case 8 -> {
						if (done(server, player, "choke_kill") && done(server, player, "casing_point") && done(server, player, "leak_off_test")) {
							log(scene, "ok: quests " + QuestData.get(server).of(player.getStringUUID()).done);
							ReservoirData.TEST_REGIONS.remove(region);
							QuestScenes.leave(helper, player);
							step[0] = 99;
							helper.succeed();
						}
					}
					default -> {
					}
				}
				if (at == 160000 && step[0] < 99) {
					ReservoirData.TEST_REGIONS.remove(region);
					var pr = QuestData.get(server).of(player.getStringUUID());
					log(scene, "done " + pr.done + " | milestones " + pr.milestones);
					check(helper, false, "step " + step[0] + ": " + now);
				}
			});
		}
	}

	/** The bags left in the hopper and the mud hopper taken back out, the weight reached. */
	static void clearBarite(GameTestHelper helper) {
		if (helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 40, 4, 5)) instanceof HopperBlockEntity h) {
			h.clearContent();
		}
		if (dev.wildcatter.multiblock.BigParts.entity(helper.getLevel(), GridSceneKit.abs(helper, 40, 1, 5)) instanceof dev.wildcatter.block.MudHopperBlockEntity m) {
			m.slots().clear();
		}
	}

	/** Keeps a stack of barite bags in the hopper on the mud hopper, as a player tops it up. */
	static void feedBarite(GameTestHelper helper) {
		if (helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 40, 4, 5)) instanceof HopperBlockEntity h && h.getItem(0).isEmpty()) {
			h.setItem(0, new ItemStack(WildcatterItems.BARITE_BAG, 16));
		}
	}

	// ---- the gas plant and the cracker on busway ------------------------------------------------------------------------------------
	// The gas plant's row (as the client test's gasPlant, parts facing west, flowing east) at z ZG; the cracker's (as its cracker) at ZC.
	static final int ZG = 14, ZC = 38;
	/** The gas set's panel (the plant's, the cold box's refrigeration and the reactor's power) and the diesel set's (the two 4.16 kV motors of the cracker), both facing north, skids to the west. */
	static final int[] GAS2 = {16, 1, ZG + 3}, DIESEL = {17, 1, ZC + 6}, GAS3 = {32, 1, ZC + 8};

	static int pelletizerSheets(GameTestHelper helper) {
		return helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 34, 0, ZC)) instanceof HopperBlockEntity h
				? java.util.stream.IntStream.range(0, h.getContainerSize()).map(i -> h.getItem(i).is(WildcatterItems.PLASTIC_SHEET) ? h.getItem(i).getCount() : 0).sum() : -1;
	}

	static void plastic(GameTestHelper helper) {
		String scene = "bfs06_plastic";
		MinecraftServer server = helper.getLevel().getServer();
		BlockPos treeAbs = GridSceneKit.abs(helper, 8, 1, ZG);
		int dx = Math.floorDiv(treeAbs.getX(), Tuning.FIELD_CELL) * Tuning.FIELD_CELL + Tuning.FIELD_CELL / 2 - treeAbs.getX();
		int dz = Math.floorDiv(treeAbs.getZ(), Tuning.FIELD_CELL) * Tuning.FIELD_CELL + Tuning.FIELD_CELL / 2 - treeAbs.getZ();
		long seed = gasSeed(treeAbs.offset(dx, 0, dz));
		check(helper, seed > 0, "no seed puts a gas field under the tree");
		ReservoirData.TestRegion region = new ReservoirData.TestRegion(treeAbs.getX() - 2, treeAbs.getZ() - 5, treeAbs.getX() + 2, treeAbs.getZ() + 2, seed, dx, dz);
		ReservoirData.TEST_REGIONS.add(region);
		GridSceneKit.floor(helper, -2, -2, 52, ZC + 14);
		// ---- the gas plant: the tree, the separator, compressor, dehydrator, chiller and its refrigeration compressor, stabilizer
		place(helper, WildcatterBlocks.GAS_WELLHEAD, 8, 1, ZG, Direction.EAST);
		place(helper, WildcatterBlocks.SEPARATOR, 10, 1, ZG, Direction.WEST);                 // x 10-13, z-1..z
		place(helper, WildcatterBlocks.GAS_COMPRESSOR, 18, 1, ZG, Direction.WEST);            // x 18-26, z-3..z; its 4.16 kV box under (22, z)
		place(helper, WildcatterBlocks.TEG_DEHYDRATOR, 28, 1, ZG - 1, Direction.WEST);        // x 28-32
		place(helper, WildcatterBlocks.NGL_CHILLER, 34, 1, ZG - 1, Direction.WEST);           // x 34-40, z-3..z-1
		place(helper, WildcatterBlocks.REFRIGERATION_COMPRESSOR, 34, 1, ZG + 2, Direction.WEST);   // x 34-39, z..z+2; its box south of (34, z+2)
		place(helper, WildcatterBlocks.STABILIZER, 43, 1, ZG - 3, Direction.NORTH);           // x 43-44, z-3..z-2
		place(helper, WildcatterBlocks.STOCK_TANK, 43, 1, ZG + 2, Direction.NORTH);           // natural gasoline
		put(helper, "gas_line", 9, 1, ZG);                                                     // the tree to the separator
		// the second well on the same field (the episode-four rig's strike), on the same inlet: one well's 0.97 m3/s is not enough for
		// the compressor and the set both
		place(helper, WildcatterBlocks.GAS_WELLHEAD, 8, 1, ZG - 3, Direction.EAST);
		line(helper, "gas_line", new int[][] {{9, 1, ZG - 3}, {9, 1, ZG - 2}, {9, 1, ZG - 1}});
		runX(helper, "gas_line", 13, 16, 3, ZG);                                               // separator gas off the top...
		line(helper, "gas_line", new int[][] {{16, 2, ZG}, {16, 1, ZG}, {17, 1, ZG}});         // ...to the compressor's suction
		put(helper, "gas_line", 27, 1, ZG - 1);                                                // compressor to dehydrator
		put(helper, "gas_line", 33, 1, ZG - 1);                                                // dehydrator to chiller
		line(helper, "gas_line", new int[][] {{41, 1, ZG - 2}, {41, 1, ZG - 3}, {41, 1, ZG - 4}, {42, 1, ZG - 4}, {43, 1, ZG - 4}});   // Y-grade
		runZ(helper, "gas_line", 43, 1, ZG - 1, ZG + 1);                                       // natural gasoline to the tank
		put(helper, "gas_line", 14, 2, ZG - 1);                                                // the separator's liquid: condensate, held
		// the pipeline gas, out of the chiller's back upper layer: north to a flare, and south to the cracker (its furnace, the gas set)
		line(helper, "gas_line", new int[][] {{41, 2, ZG - 1}, {41, 3, ZG - 1}});
		runZ(helper, "gas_line", 41, 3, ZG - 8, ZG - 2);
		line(helper, "gas_line", new int[][] {{41, 2, ZG - 8}, {41, 1, ZG - 8}});
		place(helper, WildcatterBlocks.FLARE_STACK, 41, 1, ZG - 9, Direction.NORTH);
		runZ(helper, "gas_line", 41, 2, ZG, ZC - 12);
		runX(helper, "gas_line", 28, 40, 2, ZC - 12);
		line(helper, "gas_line", new int[][] {{28, 3, ZC - 12}, {28, 4, ZC - 12}});
		runZ(helper, "gas_line", 28, 4, ZC - 11, ZC - 5);
		// the LPG off the stabilizer's east face, round the tank, south to the cracker's bullet
		runX(helper, "gas_line", 45, 48, 1, ZG - 3);
		runZ(helper, "gas_line", 48, 1, ZG - 2, ZC - 9);
		runX(helper, "gas_line", 13, 47, 1, ZC - 9);
		// the gas plant's power: the diesel set; busway from its terminals east along z+5; a unit substation run backward, its
		// 4.16 kV end up against the compressor's box, its 480 V end on the busway; the busway on to the refrigeration compressor's box
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, GAS2[0], GAS2[1], GAS2[2]), Direction.NORTH, true);   // engine x 11-14
		line(helper, "gas_line", new int[][] {{14, 3, ZG + 1}, {14, 3, ZG + 2}, {13, 3, ZG + 2}, {12, 3, ZG + 2}, {11, 3, ZG + 2}, {11, 2, ZG + 2}, {11, 1, ZG + 2}});   // separator gas to its engine
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 22, 1, ZG + 1, Direction.EAST);      // x 21-22, z+1..z+4
		runZ(helper, "busway_industrial", 17, 1, ZG + 3, ZG + 5);
		runX(helper, "busway_industrial", 18, 34, 1, ZG + 5);
		runZ(helper, "busway_industrial", 34, 1, ZG + 3, ZG + 4);

		// ---- the cracker (as the client test's, facing west, flowing east)
		place(helper, WildcatterBlocks.LPG_BULLET, 2, 1, ZC - 6, Direction.WEST);            // x 2-13, z-8..z-6
		place(helper, WildcatterBlocks.CRACKING_FURNACE, 6, 1, ZC, Direction.WEST);          // x 6-11, z-3..z
		place(helper, WildcatterBlocks.QUENCH_TOWER, 13, 1, ZC, Direction.WEST);
		place(helper, WildcatterBlocks.CRACKED_GAS_COMPRESSOR, 16, 1, ZC, Direction.WEST);   // x 16-23; its box under (20, z)
		place(helper, WildcatterBlocks.COLD_BOX, 25, 1, ZC, Direction.WEST);
		place(helper, WildcatterBlocks.REFRIGERATION_COMPRESSOR, 25, 1, ZC + 3, Direction.WEST);   // x 25-30, z+1..z+3; box (25, z+4)
		place(helper, WildcatterBlocks.POLYETHYLENE_REACTOR, 31, 1, ZC, Direction.WEST);     // box (31, z+1)
		place(helper, WildcatterBlocks.PELLETIZER, 34, 1, ZC, Direction.WEST);               // x 34-39, z-1..z; box (34, z+1)
		helper.setBlock(new BlockPos(34, 0, ZC), Blocks.HOPPER);                              // under the pelletizer's main cell, its bin
		line(helper, "gas_line", new int[][] {{2, 1, ZC - 5}, {3, 1, ZC - 5}, {4, 1, ZC - 5}, {5, 1, ZC - 5}, {5, 1, ZC - 4}, {5, 1, ZC - 3}});   // LPG feed
		put(helper, "gas_line", 12, 1, ZC);                                                   // furnace to quench
		put(helper, "gas_line", 15, 1, ZC);                                                   // quench to compressor
		put(helper, "gas_line", 24, 1, ZC);                                                   // compressor to cold box
		runZ(helper, "gas_line", 28, 1, ZC - 6, ZC - 2);                                      // the cold box's LPG back to the bullet...
		runX(helper, "gas_line", 14, 27, 1, ZC - 6);                                          // ...into its east end
		line(helper, "gas_line", new int[][] {{28, 2, ZC - 1}, {29, 2, ZC - 1}, {30, 2, ZC - 1}, {30, 1, ZC - 1}});   // ethylene to the reactor
		line(helper, "gas_line", new int[][] {{28, 3, ZC}, {28, 4, ZC}, {28, 4, ZC - 1}, {28, 4, ZC - 2}, {28, 4, ZC - 3}, {28, 4, ZC - 4}});   // fuel gas back over...
		runX(helper, "gas_line", 10, 27, 4, ZC - 4);
		line(helper, "gas_line", new int[][] {{10, 3, ZC - 4}, {10, 2, ZC - 4}, {10, 1, ZC - 4}});   // ...to the furnace's north side
		// the furnace's water: a 120 V pump in water, on a small steam set (boiler on a firebox, the turbine against the pump)
		// real ports only (docs/ports.md): the pump faces south (its box west, against the turbine's east box); its discharge, on top,
		// over and down into the old pipe north of it
		line(helper, "pipe", new int[][] {{9, 2, ZC + 2}, {9, 2, ZC + 1}, {9, 1, ZC + 1}});
		helper.setBlock(new BlockPos(9, 0, ZC + 2), Blocks.WATER);
		helper.setBlock(new BlockPos(9, 1, ZC + 2), WildcatterBlocks.PUMP.defaultBlockState().setValue(dev.wildcatter.block.PumpBlock.FACING, Direction.SOUTH));
		helper.setBlock(new BlockPos(7, 0, ZC + 2), WildcatterBlocks.FIREBOX);
		helper.setBlock(new BlockPos(7, 1, ZC + 2), WildcatterBlocks.BOILER);
		helper.setBlock(new BlockPos(8, 1, ZC + 2), WildcatterBlocks.STEAM_TURBINE);
		// the cracker's power: the gas set south of it; busway along z+5; unit substations run backward against the compressor's and the
		// pelletizer's boxes; busway to the refrigeration compressor's and the reactor's boxes
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 20, 1, ZC + 1, Direction.EAST);      // x 19-20, z+1..z+4: the cracked-gas compressor's
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, DIESEL[0], DIESEL[1], DIESEL[2]), Direction.NORTH, false);   // x 11-17, z+6..z+7
		runX(helper, "busway_industrial", 18, 31, 1, ZC + 6);       // the diesel's: the cracked-gas compressor's unit substation and the reactor
		put(helper, "busway_industrial", 20, 1, ZC + 5);
		runZ(helper, "busway_industrial", 31, 1, ZC + 1, ZC + 5);
		// a second gas set, on the plant's pipeline gas (a branch off the fuel-gas line over the cold box): the pelletizer's unit
		// substation and, overhead, the cold box's refrigeration compressor
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, GAS3[0], GAS3[1], GAS3[2]), Direction.NORTH, true);   // x 26-32, z+8..z+9; engine x 27-30
		runZ(helper, "gas_line", 28, 4, ZC + 1, ZC + 3);
		runZ(helper, "gas_line", 28, 5, ZC + 3, ZC + 7);
		line(helper, "gas_line", new int[][] {{27, 5, ZC + 7}, {27, 4, ZC + 7}, {27, 3, ZC + 7}, {27, 2, ZC + 7}, {27, 1, ZC + 7}});   // down to the engine's gas inlet (x 27)
		line(helper, "busway_industrial", new int[][] {{33, 1, ZC + 8}, {33, 1, ZC + 7}, {33, 1, ZC + 6}, {34, 1, ZC + 6}, {34, 1, ZC + 5}});
		runY(helper, "busway_industrial", 33, 2, 4, ZC + 6);
		runX(helper, "busway_industrial", 25, 32, 4, ZC + 6);
		put(helper, "busway_industrial", 25, 4, ZC + 5);
		runY(helper, "busway_industrial", 25, 1, 4, ZC + 4);
		ServerPlayer player = QuestScenes.player(helper, 26, 1, ZC - 14);
		earlier(server, player, EARLIER);
		earlier(server, player, "crude_unit", "diesel");
		GensetPartBlockEntity diesel = (GensetPartBlockEntity) helper.getLevel().getBlockEntity(GensetSkid.base(GridSceneKit.abs(helper, DIESEL[0], DIESEL[1], DIESEL[2]), Direction.NORTH, false));
		StringBuilder skid = new StringBuilder();
		for (BlockPos c : BlockPos.betweenClosed(GridSceneKit.abs(helper, 14, 0, ZC + 3), GridSceneKit.abs(helper, 26, 2, ZC + 14))) {
			if (helper.getLevel().getBlockEntity(c) instanceof GensetPartBlockEntity || helper.getLevel().getBlockEntity(c) instanceof GensetControlPanelBlockEntity) {
				skid.append(helper.relativePos(c).toShortString()).append("; ");
			}
		}
		log(scene, "diesel skid cells " + skid);
		GensetControlPanelBlockEntity dieselPanel = GridSceneKit.gensetPanel(helper, DIESEL[0], DIESEL[1], DIESEL[2]);
		GensetControlPanelBlockEntity gasPanel = GridSceneKit.gensetPanel(helper, GAS2[0], GAS2[1], GAS2[2]);
		GensetControlPanelBlockEntity gas3Panel = GridSceneKit.gensetPanel(helper, GAS3[0], GAS3[1], GAS3[2]);
		int[] step = {0};
		long[] mark = {0};
		helper.runAfterDelay(40, () -> {
			gasPanel.setWantRun(true);
			// the small steam set for the furnace's water: coal in the firebox, four buckets in the boiler
			GridSceneKit.entity(helper, 7, 0, ZC + 2, dev.wildcatter.block.FireboxBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 32));
			GridSceneKit.entity(helper, 7, 1, ZC + 2, dev.wildcatter.block.BoilerBlockEntity.class).addWater(4000);
			log(scene, "gas set started | " + read(helper, GAS2[0], GAS2[1], GAS2[2]));
		});
		for (int t = 700; t <= 700; t += 20) {
			final int at = t;
			helper.runAfterDelay(t, () -> log(scene, "early " + at + " | gas set 3 " + read(helper, GAS3[0], GAS3[1], GAS3[2]) + " | bus " + read(helper, 33, 1, ZC + 7)
					+ " | refr2 " + read(helper, 26, 1, ZC + 2) + " | pel " + read(helper, 34, 1, ZC) + " | subC " + read(helper, 34, 1, ZC + 1) + " | busup " + read(helper, 25, 2, ZC + 4)));
		}
		for (int t = 100; t <= 60000; t += 100) {
			final int at = t;
			helper.runAfterDelay(t, () -> {
				String comp = read(helper, 20, 1, ZG);
				String chill = read(helper, 36, 1, ZG - 1);
				if (at % 1000 == 0 || at <= 1200) {
					log(scene, at + " | tree " + read(helper, 8, 1, ZG) + " | tree2 " + read(helper, 8, 1, ZG - 3) + " | sep " + read(helper, 11, 1, ZG) + " | diesel " + read(helper, DIESEL[0], DIESEL[1], DIESEL[2]) + " | comp " + comp + " | unit sub " + read(helper, 22, 1, ZG + 1)
							+ " | dehy " + read(helper, 30, 1, ZG - 1) + " | chill " + chill + " | refr " + read(helper, 35, 1, ZG + 1) + " | stab " + read(helper, 43, 1, ZG - 3)
							+ " | bullet " + read(helper, 3, 1, ZC - 7) + " | gas set " + read(helper, GAS2[0], GAS2[1], GAS2[2]) + " | gas set 3 " + read(helper, GAS3[0], GAS3[1], GAS3[2]) + " | furnace " + read(helper, 6, 1, ZC)
							+ " | quench " + read(helper, 13, 1, ZC) + " | cgc " + read(helper, 18, 1, ZC) + " | cold " + read(helper, 25, 1, ZC)
							+ " | refr2 " + read(helper, 26, 1, ZC + 2) + " | reactor " + read(helper, 31, 1, ZC) + " | pelletizer " + read(helper, 34, 1, ZC)
							+ " | pump " + read(helper, 9, 1, ZC + 2) + " | sheets " + pelletizerSheets(helper));
				}
				switch (step[0]) {
					case 0 -> {
						if (chill.contains("chilling") && done(server, player, "gas_plant") == false) {
							for (String id : new String[] {"gas_compressor", "teg_dehydrator", "ngl_chiller", "refrigeration_compressor", "stabilizer"}) {
								carry(player, "wildcatter:" + id, 1);
							}
						}
						if (done(server, player, "gas_plant")) {
							log(scene, "Gas plant done at " + at + " | comp " + comp + " | chill " + chill);
							step[0] = 1;
						}
					}
					case 1 -> {
						String bullet = read(helper, 3, 1, ZC - 7);
						java.util.regex.Matcher lpg = java.util.regex.Pattern.compile("LPG (\\d+) L").matcher(bullet);
						int litres = lpg.find() ? Integer.parseInt(lpg.group(1)) : 0;
						if (mark[0] == 0 && litres >= 150) {   // the cracker waits for a start of LPG in its bullet
							log(scene, "bullet at " + litres + " L at " + at);
							diesel.setFuel(1000);   // the Diesel quest's bucket on its tank
							dieselPanel.setWantRun(true);
							gas3Panel.setWantRun(true);
							mark[0] = 1;
						}
						if (read(helper, DIESEL[0], DIESEL[1], DIESEL[2]).contains("RUNNING")) {
							log(scene, "diesel set running at " + at + " | bullet " + bullet);
							mark[0] = at;
							step[0] = 2;
						}
					}
					case 2 -> {
						if (mark[0] > 1 && at == mark[0] + 300) {
							// the pelletizer's unit substation set last, the cracked-gas compressor up to speed first: one start at a time
							place(helper, WildcatterBlocks.UNIT_SUBSTATION, 34, 1, ZC + 1, Direction.EAST);   // x 33-34, z+1..z+4
							log(scene, "pelletizer's unit substation set at " + at + " | diesel " + read(helper, DIESEL[0], DIESEL[1], DIESEL[2]));
						}
						int sheets = pelletizerSheets(helper);
						if (sheets >= 16) {
							for (String id : new String[] {"cracking_furnace", "quench_tower", "cracked_gas_compressor", "cold_box", "polyethylene_reactor", "pelletizer"}) {
								carry(player, "wildcatter:" + id, 1);
							}
							carry(player, "wildcatter:plastic_sheet", 16);
							log(scene, "16 sheets at " + at + " (" + (at - mark[0]) + " ticks after the gas set) | quests " + QuestData.get(server).of(player.getStringUUID()).done);
							check(helper, done(server, player, "plastic"), "the cracker's 16 sheets should finish Plastic");
							carry(player, "wildcatter:cable_industrial", 4);
							check(helper, done(server, player, "cables"), "four cables should finish Cables");
							ReservoirData.TEST_REGIONS.remove(region);
							QuestScenes.leave(helper, player);
							step[0] = 99;
							helper.succeed();
						}
					}
					default -> {
					}
				}
				if (at == 60000 && step[0] < 99) {
					ReservoirData.TEST_REGIONS.remove(region);
					check(helper, false, "step " + step[0] + ": the cracker should have made 16 sheets by now: " + read(helper, 34, 1, ZC));
				}
			});
		}
	}

	// ---- sales_gas_surplus ------------------------------------------------------------------------------------------------------------

	/**
	 * The receipt meter station takes only the plant's surplus (Tim, 2026-12-01): a gas plant (as bfs06_plastic's: two wells, the separator,
	 * compressor, dehydrator, chiller and its refrigeration, the stabilizer, on a gas set of its own) makes about 0.93 m3/s of pipeline gas
	 * onto one run, which feeds a 1 MW gas set carrying heaters and a receipt station (its building on the RTU's battery). The set must run on
	 * through it all, and the receipt station must book gas: the surplus over what the set burns, never the set's share.
	 */
	static void salesGasSurplus(GameTestHelper helper) {
		String scene = "sales_gas_surplus";
		BlockPos treeAbs = GridSceneKit.abs(helper, 8, 1, ZG);
		int dx = Math.floorDiv(treeAbs.getX(), Tuning.FIELD_CELL) * Tuning.FIELD_CELL + Tuning.FIELD_CELL / 2 - treeAbs.getX();
		int dz = Math.floorDiv(treeAbs.getZ(), Tuning.FIELD_CELL) * Tuning.FIELD_CELL + Tuning.FIELD_CELL / 2 - treeAbs.getZ();
		long seed = gasSeed(treeAbs.offset(dx, 0, dz));
		check(helper, seed > 0, "no seed puts a gas field under the tree");
		ReservoirData.TestRegion region = new ReservoirData.TestRegion(treeAbs.getX() - 2, treeAbs.getZ() - 5, treeAbs.getX() + 2, treeAbs.getZ() + 2, seed, dx, dz);
		ReservoirData.TEST_REGIONS.add(region);
		GridSceneKit.floor(helper, -2, -4, 56, ZG + 8);
		// the gas plant, as bfs06_plastic's
		place(helper, WildcatterBlocks.GAS_WELLHEAD, 8, 1, ZG, Direction.EAST);
		place(helper, WildcatterBlocks.SEPARATOR, 10, 1, ZG, Direction.WEST);
		place(helper, WildcatterBlocks.GAS_COMPRESSOR, 18, 1, ZG, Direction.WEST);
		place(helper, WildcatterBlocks.TEG_DEHYDRATOR, 28, 1, ZG - 1, Direction.WEST);
		place(helper, WildcatterBlocks.NGL_CHILLER, 34, 1, ZG - 1, Direction.WEST);
		place(helper, WildcatterBlocks.REFRIGERATION_COMPRESSOR, 34, 1, ZG + 2, Direction.WEST);
		place(helper, WildcatterBlocks.STABILIZER, 43, 1, ZG - 3, Direction.NORTH);
		place(helper, WildcatterBlocks.STOCK_TANK, 43, 1, ZG + 2, Direction.NORTH);
		put(helper, "gas_line", 9, 1, ZG);
		place(helper, WildcatterBlocks.GAS_WELLHEAD, 8, 1, ZG - 3, Direction.EAST);
		line(helper, "gas_line", new int[][] {{9, 1, ZG - 3}, {9, 1, ZG - 2}, {9, 1, ZG - 1}});
		runX(helper, "gas_line", 13, 16, 3, ZG);
		line(helper, "gas_line", new int[][] {{16, 2, ZG}, {16, 1, ZG}, {17, 1, ZG}});
		put(helper, "gas_line", 27, 1, ZG - 1);
		put(helper, "gas_line", 33, 1, ZG - 1);
		line(helper, "gas_line", new int[][] {{41, 1, ZG - 2}, {41, 1, ZG - 3}, {41, 1, ZG - 4}, {42, 1, ZG - 4}, {43, 1, ZG - 4}});
		runZ(helper, "gas_line", 43, 1, ZG - 1, ZG + 1);
		put(helper, "gas_line", 14, 2, ZG - 1);
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, GAS2[0], GAS2[1], GAS2[2]), Direction.NORTH, true);
		line(helper, "gas_line", new int[][] {{14, 3, ZG + 1}, {14, 3, ZG + 2}, {13, 3, ZG + 2}, {12, 3, ZG + 2}, {11, 3, ZG + 2}, {11, 2, ZG + 2}, {11, 1, ZG + 2}});
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 22, 1, ZG + 1, Direction.EAST);
		runZ(helper, "busway_industrial", 17, 1, ZG + 3, ZG + 5);
		runX(helper, "busway_industrial", 18, 34, 1, ZG + 5);
		runZ(helper, "busway_industrial", 34, 1, ZG + 3, ZG + 4);
		// the pipeline gas header: out of the chiller's back upper layer, north at y 3 to z -2, west to the receipt station's filter inlet;
		// a branch east at z 3 to a 1 MW gas set's engine
		line(helper, "gas_line", new int[][] {{41, 2, ZG - 1}, {41, 3, ZG - 1}});
		runZ(helper, "gas_line", 41, 3, -2, ZG - 2);
		runX(helper, "gas_line", 33, 40, 3, -2);
		line(helper, "gas_line", new int[][] {{33, 2, -2}, {33, 1, -2}});
		// the receipt station, facing north: building x 29-31 z -1..2, meter run x 32 z -1..6, filter separator x 33-34 z -1..0, tap x 33 z 6
		place(helper, WildcatterBlocks.METER_BUILDING, 29, 1, -1, Direction.NORTH);
		place(helper, WildcatterBlocks.ULTRASONIC_METER_RUN, 32, 1, -1, Direction.NORTH);
		place(helper, WildcatterBlocks.FILTER_SEPARATOR, 33, 1, -1, Direction.NORTH);
		// its pipeline tap is set later (step 1): until then the station is NOT BUILT and books nothing (the line's account is the world's,
		// and the sales_gas scene drains it while it runs)
		// the 1 MW gas set on the header (panel x 50, engine x 45-48, z 4-5; its fuel at the engine's gas inlet, north of x 45), heaters on it
		runX(helper, "gas_line", 42, 45, 3, 3);
		line(helper, "gas_line", new int[][] {{45, 2, 3}, {45, 1, 3}});
		GensetSkid.build(helper.getLevel(), GridSceneKit.abs(helper, 50, 1, 4), Direction.NORTH, true);
		// its load: 22 heaters of 15 kW on 500 kcmil cable, about a third of the set
		for (int x = 51; x <= 62; x++) {
			put(helper, "cable_industrial", x, 1, 4);
			if (helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, x, 1, 4)) instanceof dev.wildcatter.block.MultiCableBlockEntity c) {
				c.setSize(dev.wildcatter.energy.ConductorSize.KCMIL_500);
			}
			if (x >= 52) {
				put(helper, "three_phase_heater", x, 1, 5);
				put(helper, "three_phase_heater", x, 1, 3);
			}
		}
		MinecraftServer server = helper.getLevel().getServer();
		dev.wildcatter.block.MeterBuildingBlockEntity receipt = (dev.wildcatter.block.MeterBuildingBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 29, 1, -1));
		GensetControlPanelBlockEntity gasPanel = GridSceneKit.gensetPanel(helper, GAS2[0], GAS2[1], GAS2[2]);
		GensetControlPanelBlockEntity setPanel = GridSceneKit.gensetPanel(helper, 50, 1, 4);
		helper.runAfterDelay(40, () -> gasPanel.setWantRun(true));
		int[] step = {0};
		long[] mark = {0};
		double[] booked = {0};
		for (int t = 100; t <= 30000; t += 100) {
			final int at = t;
			helper.runAfterDelay(t, () -> {
				String chill = read(helper, 36, 1, ZG - 1), set = read(helper, 50, 1, 4), r = read(helper, 29, 1, -1);
				if (at % 1000 == 0) {
					log(scene, at + " | chill " + chill + " | set " + set + " | receipt " + r);
				}
				switch (step[0]) {
					case 0 -> {   // the plant up and chilling: the set started on its pipeline gas
						if (chill.contains("chilling") && !set.contains("RUNNING") && !set.contains("cranking")) {
							setPanel.setWantRun(true);   // the set first, on the plant's gas alone
						}
						if (at >= 3000 && set.contains("RUNNING")) {
							place(helper, WildcatterBlocks.PIPELINE_TAP, 33, 1, 6, Direction.NORTH);   // the receipt station on the same run
							mark[0] = at;
							step[0] = 1;
						} else {
							check(helper, at < 12000, "the gas plant should chill and the set run: " + chill + " | set " + set + " | comp " + read(helper, 20, 1, ZG)
									+ " | gas set " + read(helper, GAS2[0], GAS2[1], GAS2[2]));
						}
					}
					case 1 -> {   // the set runs on and the receipt books the surplus
						if (at >= mark[0] + 600) {
							check(helper, set.contains("RUNNING") && set.contains("breaker CLOSED") && !set.contains("NO GAS") && !set.contains("OUT OF"),
									"the gas set should keep running with the receipt station on its run: " + set + " | receipt " + r);
						}
						if (at == mark[0] + 600) {
							booked[0] = receipt.lifetimeM3();
						}
						if (at >= mark[0] + 4600) {
							double got = receipt.lifetimeM3() - booked[0];
							check(helper, got > 0 && r.contains("RECEIPT"), "the receipt station should book the plant's surplus: " + got + " m3 | " + r);
							check(helper, got / 200.0 < 0.93, "it should book less than the plant makes (the set's share is the set's): " + got / 200.0 + " m3/s");
							log(scene, "ok: in 200 s the receipt booked " + String.format(java.util.Locale.ROOT, "%.0f m3 (%.2f m3/s)", got, got / 200.0) + " | set " + set + " | receipt " + r);
							step[0] = 99;
							helper.succeed();
						}
					}
					default -> {
					}
				}
			});
		}
	}
}
