package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.air;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.entity;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.near;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterItems;
import dev.wildcatter.block.BrineSaturatorBlockEntity;
import dev.wildcatter.block.BrineTreatmentBlockEntity;
import dev.wildcatter.block.BrineWellheadBlock;
import dev.wildcatter.block.BrineWellheadBlockEntity;
import dev.wildcatter.block.CausticEvaporatorBlockEntity;
import dev.wildcatter.block.ChlorineFillerBlockEntity;
import dev.wildcatter.block.ChlorineTrainBlockEntity;
import dev.wildcatter.block.GasTurbineBlockEntity;
import dev.wildcatter.block.HclSynthesisBlockEntity;
import dev.wildcatter.block.InjectionPumpBlockEntity;
import dev.wildcatter.block.MembraneCellRoomBlockEntity;
import dev.wildcatter.block.RectifierBlockEntity;
import dev.wildcatter.block.StorageTankBlockEntity;
import dev.wildcatter.block.WaterUser;
import dev.wildcatter.fluid.ChlorAlkaliPlant;
import dev.wildcatter.fluid.Product;
import dev.wildcatter.ore.Ore;
import dev.wildcatter.ore.OreBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Phase 20's scenes (docs/multiblocks/chlor-alkali-plant.md, "Game tests"). Every part faces north at y 2, its main cell at its
 * north-west bottom corner; test sources stand in for liquid CO2, sulfuric acid and process steam.
 * <ul>
 * <li>{@code chlor_alkali}: a 45 MW aeroderivative through its GSU and a 138/12.47 kV substation transformer to the rectifier_mv against
 * the north end of the membrane cell room; the brine treatment between the saturator (rock salt) and the room; the chlorine train with a
 * chlorine filler against it, the caustic evaporator and the HCl unit. The rectifier reads about 161 V and 2.4 MW; about a tonne of
 * chlorine an hour; caustic, hydrogen, 50 % caustic and 32 % HCl flow; a ton container (near full by hook) fills; the train broken, WET
 * CHLORINE.</li>
 * <li>{@code brine_well}: a cased hole into a placed rock salt column, a brine wellhead, an injection pump on a diesel set given fresh
 * water: brine reaches a saturator, and (the salt brought near a block's worth by hook) the rock salt at the hole's bottom becomes water.</li>
 * </ul>
 */
final class ChemicalScenes {
	private ChemicalScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("chlor_alkali", ChemicalScenes::chlorAlkali);
		scenes.put("chlor_rectifier_power", ChemicalScenes::chlorRectifierPower);
		scenes.put("chlor_train_supplies", ChemicalScenes::chlorTrainSupplies);
		scenes.put("brine_well", ChemicalScenes::brineWell);
		scenes.put("ti_pigment", ChemicalScenes::tiPigment);
		scenes.put("lithium", ChemicalScenes::lithium);
		scenes.putAll(ConversionLargeScenes.scenes());   // 16b2, on the same peaker
		scenes.putAll(BessScenes.scenes());              // Phase 22: the cell plant and grid batteries
		return scenes;
	}

	// ---- helpers --------------------------------------------------------------------------------------------------------------------
	/** Straight runs of {@code id} at y U between the corners given, each run including both ends. */
	static void run(GameTestHelper helper, String id, int[]... corners) {
		for (int i = 0; i + 1 < corners.length; i++) {
			int[] a = corners[i];
			int[] b = corners[i + 1];
			int dx = Integer.signum(b[0] - a[0]);
			int dz = Integer.signum(b[1] - a[1]);
			for (int x = a[0], z = a[1];; x += dx, z += dz) {
				put(helper, id, x, U, z);
				if (id.equals("cable_industrial") && helper.getLevel().getBlockEntity(abs(helper, x, U, z)) instanceof dev.wildcatter.block.MultiCableBlockEntity cable) {
					cable.setSize(dev.wildcatter.energy.ConductorSize.KCMIL_500);
				}
				if (x == b[0] && z == b[1]) {
					break;
				}
			}
		}
		if (corners.length == 1) {
			put(helper, id, corners[0][0], U, corners[0][1]);
		}
	}

	static TestGasSource.SourceEntity source(GameTestHelper helper, int x, int z, Product product, double rate) {
		helper.getLevel().setBlock(abs(helper, x, U, z), BuiltInRegistries.BLOCK.getValue(WildcatterNeoForgeGameTests.id("gas_source")).defaultBlockState(), 3);
		TestGasSource.SourceEntity s = (TestGasSource.SourceEntity) helper.getLevel().getBlockEntity(abs(helper, x, U, z));
		s.product = product;
		s.rate = rate;
		return s;
	}

	/** A 500 kW set with a unit substation run backward off it: 4.16 kV out at (x+5, z). */
	static void mvSet(GameTestHelper helper, int x, int z) {
		genset(helper, x, U, z);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, x + 4, U, z, Direction.SOUTH);
	}

	static void water(GameTestHelper helper, int[]... at) {
		for (int[] p : at) {
			entity(helper, p[0], U, p[1], WaterUser.class).addWater(100_000);
		}
	}

	/** Polls {@code done} every 20 ticks for up to {@code max} ticks, topping up the water users, then runs {@code then}. */
	static void await(GameTestHelper helper, int max, int[][] wet, BooleanSupplier done, Runnable then) {
		water(helper, wet);
		if (max <= 0 || done.getAsBoolean()) {
			then.run();
			return;
		}
		helper.runAfterDelay(20, () -> await(helper, max - 20, wet, done, then));
	}

	/** The peaker of the ferroalloys scene, moved by (ox, oz): its 12.47 kV comes out of the substation transformer's throat at (ox+36, oz-5). */
	static GasTurbineBlockEntity peaker(GameTestHelper helper, int ox, int oz) {
		place(helper, WildcatterBlocks.AERO_TURBINE, ox + 20, U, oz, NORTH);
		place(helper, WildcatterBlocks.AERO_INLET_HOUSE, ox + 20, U, oz - 5, NORTH);
		place(helper, WildcatterBlocks.AERO_EXHAUST_STACK, ox + 20, U, oz + 14, NORTH);
		place(helper, WildcatterBlocks.AERO_GENERATOR, ox + 25, U, oz + 1, NORTH);
		place(helper, WildcatterBlocks.GEN_BREAKER_3000, ox + 26, U, oz + 8, NORTH);
		place(helper, WildcatterBlocks.GSU_60, ox + 36, U, oz + 8, NORTH);
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_60, ox + 36, U, oz - 6, NORTH);
		place(helper, WildcatterBlocks.STOCK_TANK, ox + 14, U, oz + 4, NORTH);
		put(helper, "gas_line", ox + 18, U, oz + 6);
		put(helper, "gas_line", ox + 19, U, oz + 6);
		for (int x = 26; x <= 37; x++) {
			put(helper, "bus_duct_gen", ox + x, U, oz + 10);
		}
		put(helper, "bus_duct_gen", ox + 36, U, oz + 9);
		for (int z = -10; z <= 4; z++) {
			put(helper, "cable_hv", ox + 36, U + 6, oz + z);
		}
		genset(helper, ox + 10, U, oz + 2);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, ox + 14, U, oz + 2, Direction.SOUTH);
		for (int x = 15; x <= 19; x++) {
			put(helper, "cable_mv", ox + x, U, oz + 2);
		}
		entity(helper, ox + 14, U, oz + 4, StorageTankBlockEntity.class).testFill(Product.KEROSENE, 40_000);
		return entity(helper, ox + 20, U, oz, GasTurbineBlockEntity.class);
	}

	/** Starts the peaker's station set, then the turbine, its start and ramp skipped; {@code then} once it carries load. */
	static void startPeaker(GameTestHelper helper, int ox, int oz, GasTurbineBlockEntity gt, Runnable then) {
		start(helper, ox + 10, U, oz + 2, () -> {
			gt.setWantRun(true);
			helper.runAfterDelay(200, () -> {
				gt.skipStartForTest(false);
				helper.runAfterDelay(100, () -> {
					gt.skipRampForTest();
					helper.runAfterDelay(100, then);
				});
			});
		});
	}

	/**
	 * The chlor_alkali plant: the peaker, the brine train, the room, the chlorine train and filler, the evaporator and the HCl unit, their
	 * supplies and feeds. {@code apart} false: the rectifier_mv against the room's north end, as the scene has always had it; true: the
	 * rectifier stands east of the room at (14, 7), x 14-16, z 7-10, its box (13, 7), joined to the room's terminals (east face, z 8) by
	 * 16 kA bus bars, - at y U and + at y U+2, along (17, 9), (17, 12), (10, 12), (10, 8).
	 */
	static GasTurbineBlockEntity chlorAlkaliPlant(GameTestHelper helper, boolean apart) {
		floor(helper, -42, -36, 20, 40);
		GasTurbineBlockEntity gt = peaker(helper, -40, -20);
		place(helper, WildcatterBlocks.BRINE_TREATMENT, 0, U, 0, NORTH);        // x 0-3, z 0-7, its box north (0, -1)
		place(helper, WildcatterBlocks.BRINE_SATURATOR, -4, U, 0, NORTH);       // x -4..-1, z 0-3, its box west (-5, 0)
		place(helper, WildcatterBlocks.MEMBRANE_CELL_ROOM, 4, U, 0, NORTH);     // x 4-9, z 0-15
		if (apart) {
			// 12.47 kV from the throat (-4, -25) east, then south along x 13 to the rectifier's box
			run(helper, "cable_dist", new int[] {-4, -25}, new int[] {13, -25}, new int[] {13, 7});
			place(helper, WildcatterBlocks.RECTIFIER_MV, 14, U, 7, NORTH);      // x 14-16, z 7-10; + (17, U+2, 9), - (17, U, 9)
			for (int dy : new int[] {0, 2}) {
				ConversionLargeScenes.bar(helper, dy, new int[] {17, 9}, new int[] {17, 12}, new int[] {10, 12}, new int[] {10, 8});
			}
		} else {
			// 12.47 kV from the throat (-4, -25) east, then south along x 3 to the rectifier's box
			run(helper, "cable_dist", new int[] {-4, -25}, new int[] {3, -25}, new int[] {3, -4});
			place(helper, WildcatterBlocks.RECTIFIER_MV, 4, U, -4, NORTH);      // x 4-6, z -4..-1, against the room's north end; box (3, -4)
		}
		place(helper, WildcatterBlocks.CHLORINE_TRAIN, 0, U, 18, NORTH);        // x 0-3, z 18-27; MV box (-1, 18), LV box (0, 17)
		place(helper, WildcatterBlocks.CHLORINE_FILLER, 0, U, 28, NORTH);       // x 0-2, z 28-30, against the train's south end; box (-1, 28)
		place(helper, WildcatterBlocks.CAUSTIC_EVAPORATOR, 11, U, 18, NORTH);   // x 11-13, z 18-20
		place(helper, WildcatterBlocks.STOCK_TANK, 11, U, 23, NORTH);           // x 11-14, z 23-26: the 50 % caustic
		place(helper, WildcatterBlocks.HCL_SYNTHESIS_UNIT, 6, U, 30, NORTH);    // x 6-7, z 30-31
		// pipe
		run(helper, "gas_line", new int[] {1, 8});
		source(helper, 1, 9, Product.CO2, 0.1);                                                   // liquid CO2 to the treatment
		run(helper, "gas_line", new int[] {4, 16}, new int[] {4, 17}, new int[] {3, 17});         // wet chlorine to the train
		run(helper, "gas_line", new int[] {4, 19});
		source(helper, 4, 20, Product.SULFURIC_ACID, 0.1);                                        // drying acid
		run(helper, "gas_line", new int[] {6, 16}, new int[] {6, 29});                            // hydrogen to the HCl unit
		run(helper, "gas_line", new int[] {3, 28}, new int[] {3, 33}, new int[] {8, 33}, new int[] {8, 31});   // dry chlorine to the HCl unit
		run(helper, "gas_line", new int[] {8, 16}, new int[] {8, 17}, new int[] {11, 17});        // 32 % caustic to the evaporator
		run(helper, "gas_line", new int[] {14, 19});
		source(helper, 15, 19, Product.PROCESS_STEAM, 1.0);                                       // steam to the evaporator
		run(helper, "gas_line", new int[] {12, 21}, new int[] {12, 22});                          // 50 % to its tank
		// power: A (480 V) the saturator and the treatment; B (480 V) the liquefier; C (4.16 kV) the compressor; D (480 V) the filler
		genset(helper, -10, U, -6);
		run(helper, "cable_industrial", new int[] {-9, -6}, new int[] {-9, 0}, new int[] {-5, 0});
		run(helper, "cable_industrial", new int[] {-9, -1}, new int[] {0, -1});
		genset(helper, -12, U, 12);
		run(helper, "cable_industrial", new int[] {-11, 12}, new int[] {0, 12}, new int[] {0, 17});
		mvSet(helper, -20, 26);
		run(helper, "cable_mv", new int[] {-15, 26}, new int[] {-15, 19}, new int[] {-1, 19}, new int[] {-1, 18});
		genset(helper, -8, U, 34);
		run(helper, "cable_industrial", new int[] {-7, 34}, new int[] {-7, 28}, new int[] {-1, 28});
		// feeds
		BrineSaturatorBlockEntity saturator = entity(helper, -4, U, 0, BrineSaturatorBlockEntity.class);
		saturator.slots().set(0, new ItemStack(OreBlocks.MINERALS.get(Ore.HALITE), 16));
		ChlorineFillerBlockEntity filler = entity(helper, 0, U, 28, ChlorineFillerBlockEntity.class);
		filler.slots().set(0, new ItemStack(WildcatterItems.EMPTY_TON_CONTAINER, 4));
		int[][] wet = {{-4, 0}, {6, 30}};
		water(helper, wet);
		return gt;
	}

	/** Starts the plant's four sets (the peaker is started by the scene). */
	static void startChlorAlkali(GameTestHelper helper) {
		start(helper, -10, U, -6, () -> { });
		start(helper, -12, U, 12, () -> { });
		start(helper, -20, U, 26, () -> { });
		start(helper, -8, U, 34, () -> { });
	}

	// ---- chlor_alkali ---------------------------------------------------------------------------------------------------------------
	static void chlorAlkali(GameTestHelper helper) {
		String scene = "chlor_alkali";
		GasTurbineBlockEntity gt = chlorAlkaliPlant(helper, false);
		int[][] wet = {{-4, 0}, {6, 30}};
		ChlorineFillerBlockEntity filler = entity(helper, 0, U, 28, ChlorineFillerBlockEntity.class);
		BrineTreatmentBlockEntity treatment = entity(helper, 0, U, 0, BrineTreatmentBlockEntity.class);
		MembraneCellRoomBlockEntity room = entity(helper, 4, U, 0, MembraneCellRoomBlockEntity.class);
		RectifierBlockEntity rectifier = entity(helper, 4, U, -4, RectifierBlockEntity.class);
		ChlorineTrainBlockEntity train = entity(helper, 0, U, 18, ChlorineTrainBlockEntity.class);
		CausticEvaporatorBlockEntity evaporator = entity(helper, 11, U, 18, CausticEvaporatorBlockEntity.class);
		HclSynthesisBlockEntity hcl = entity(helper, 6, U, 30, HclSynthesisBlockEntity.class);
		startChlorAlkali(helper);
		startPeaker(helper, -40, -20, gt, () -> await(helper, 1600, wet, () -> room.making() > 0.9 * ChlorAlkaliPlant.cl2Kgs() * 3600 && evaporator.making() > 0
				&& hcl.making() > 0 && train.liquefying() > 0, () -> {
			String chain = " | rectifier " + read(helper, 4, U, -4) + " | room " + read(helper, 4, U, 0) + " | treatment " + read(helper, 0, U, 0) + " | saturator "
					+ read(helper, -4, U, 0) + " | train " + read(helper, 0, U, 18) + " | evaporator " + read(helper, 11, U, 18) + " | hcl " + read(helper, 6, U, 30)
					+ " | filler " + read(helper, 0, U, 28) + " | gt " + read(helper, -20, U, -20);
			log(scene, "running:" + chain);
			double volts = rectifier.dc().volts();
			double mw = volts * rectifier.dc().amps() / 1e6;
			check(helper, near(volts, ChlorAlkaliPlant.dcVolts(), 0.05), "the rectifier should read about 161 V: " + volts + chain);
			check(helper, mw > 2.2 && mw < 2.6, "the rectifier should deliver about 2.4 MW: " + mw + chain);
			check(helper, near(room.making(), ChlorAlkaliPlant.cl2Kgs() * 3600, 0.10), "the room should make about a tonne of chlorine an hour: " + room.making() + chain);
			check(helper, treatment.making() > 0 && read(helper, 0, U, 0).contains("carbonate"), "the treatment should take the calcium out on CO2: " + chain);
			check(helper, evaporator.making() > 0, "the evaporator should make 50 % caustic: " + chain);
			check(helper, hcl.making() > 0 && read(helper, 6, U, 30).contains("32 % acid"), "the HCl unit should make 32 % acid: " + chain);
			check(helper, train.making() > 0, "the train should dry chlorine: " + chain);
			filler.addChlorine(Tuning.CL2_TON_KG - 3);
			await(helper, 400, wet, () -> filler.outCount() >= 1, () -> {
				String filled = read(helper, 0, U, 28);
				check(helper, filler.outCount() >= 1, "a ton container should fill from the liquefier: " + filled + " | train " + read(helper, 0, U, 18));
				log(scene, "filled: " + filled);
				helper.getLevel().destroyBlock(abs(helper, 0, U, 18), false);                    // the chlorine train broken
				await(helper, 200, wet, () -> read(helper, 4, U, 0).contains("WET CHLORINE"), () -> {
					String wetRead = read(helper, 4, U, 0);
					check(helper, wetRead.contains("WET CHLORINE"), "with the train gone the room should read WET CHLORINE: " + wetRead);
					log(scene, "ok: " + wetRead);
					helper.succeed();
				});
			});
		}));
	}

	// ---- chlor_rectifier_power (bfs08's chlor-alkali room, 2026-12-05) -----------------------------------------------------------------
	/**
	 * The rectifier_mv apart from the room on 16 kA bus bars, as episode 8 builds it, in both orders the films met:
	 * <ol>
	 * <li>win2's: the dial stepped to 14 kA with a - bar still out, so the rectifier stands at its 500 V open-circuit voltage; the bar laid,
	 * the room closes onto that (the films read 48 and 51 kA in the room, and 13 MW of AC wanted for 2.2 MW of DC);</li>
	 * <li>the Mac's: the run closed at the dial's 6 kA, then the dial stepped to 14 kA.</li>
	 * </ol>
	 * In both it should ramp, not step (a second on, well short of 14 kA: its 10 s soft start), never pass 1.25 x 14 kA, never drop out on
	 * AC undervoltage (win2 read "NO AC: UNDERVOLTAGE: 9286 V" as the inrush pulled the line down), settle at 14 kA, and its AC side take its
	 * DC watts / 0.97 at every solve (no more than its DC side delivers, no "POWER LIMITED").
	 */
	static void chlorRectifierPower(GameTestHelper helper) {
		String scene = "chlor_rectifier_power";
		GasTurbineBlockEntity gt = chlorAlkaliPlant(helper, true);
		int[][] wet = {{-4, 0}, {6, 30}};
		MembraneCellRoomBlockEntity room = entity(helper, 4, U, 0, MembraneCellRoomBlockEntity.class);
		RectifierBlockEntity rectifier = entity(helper, 14, U, 7, RectifierBlockEntity.class);
		helper.getLevel().destroyBlock(abs(helper, 13, U, 12), false);   // a - bar left out: the run open
		dial(helper, rectifier, 14_000);
		BooleanSupplier open = () -> rectifier.dc().volts() > 0.95 * rectifier.dc().maxVolts() && rectifier.dc().amps() < 1;
		startChlorAlkali(helper);
		startPeaker(helper, -40, -20, gt, () -> await(helper, 2000, wet, () -> open.getAsBoolean() && read(helper, 4, U, 0).contains("NO DC"), () -> {
			String before = " | rectifier " + read(helper, 14, U, 7) + " | room " + read(helper, 4, U, 0);
			log(scene, "A, open at 14 kA:" + before);
			check(helper, open.getAsBoolean() && read(helper, 4, U, 0).contains("NO DC"), "open, at 500 V, the room waiting on DC:" + before);
			put(helper, "dc_bus_16k", 13, U, 12);                              // A: the bar laid with the dial already at 14 kA
			closing(helper, scene, "A (win2's order: the run closed onto 500 V at 14 kA)", rectifier, room, 320, () -> {
				helper.getLevel().destroyBlock(abs(helper, 13, U, 12), false);
				dial(helper, rectifier, 6_000);
				await(helper, 400, wet, open, () -> {
					put(helper, "dc_bus_16k", 13, U, 12);                      // B: the run closed at 6 kA
					await(helper, 600, wet, () -> near(rectifier.dc().amps(), 6_000, 0.02), () -> {
						String at6 = " | rectifier " + read(helper, 14, U, 7);
						log(scene, "B, at 6 kA:" + at6);
						check(helper, near(rectifier.dc().amps(), 6_000, 0.02), "the run closed at 6 kA should hold 6 kA:" + at6);
						dial(helper, rectifier, 14_000);                       // then the dial stepped to 14 kA
						closing(helper, scene, "B (the Mac's order: the dial stepped to 14 kA on a closed run)", rectifier, room, 320, () -> {
							log(scene, "ok");
							helper.succeed();
						});
					});
				});
			});
		}));
	}

	/** Steps the rectifier's dial round to {@code amps}. */
	static void dial(GameTestHelper helper, RectifierBlockEntity rectifier, double amps) {
		for (int i = 0; i < 12 && Math.abs(rectifier.setpoint() - amps) > 1; i++) {
			rectifier.nextSetpoint();
		}
		check(helper, Math.abs(rectifier.setpoint() - amps) <= 1, "the dial should stand at " + amps + " A: " + rectifier.setpoint());
	}

	/**
	 * Watches the rectifier every tick for {@code ticks} ticks after its run closed or its dial stepped: a second in, still ramping (under
	 * 0.75 x its setpoint); never past 1.25 x its setpoint at the rectifier or in the room; never NO AC; its AC side never past its DC side's
	 * watts; then at its setpoint, its AC side at its DC watts / 0.97.
	 */
	static void closing(GameTestHelper helper, String scene, String what, RectifierBlockEntity rectifier, MembraneCellRoomBlockEntity room, int ticks, Runnable then) {
		double setpoint = rectifier.setpoint();
		double rated = setpoint * ChlorAlkaliPlant.dcVolts();   // the room's DC watts at the setpoint, at most (161 V is its volts at 15 kA)
		double[] most = {0, 0, 0, 0};   // DC amps, the room's amps, AC watts over the DC watts a solve could deliver, the worst AC/DC mismatch
		double[] atOneSecond = {-1};
		int[] tick = {0};
		boolean[] dropped = {false};
		sample(helper, ticks, () -> {
			if (tick[0]++ == 20) {
				atOneSecond[0] = rectifier.dc().amps();
			}
			dropped[0] |= rectifier.dc().ac().undervoltage();
			double dcWatts = rectifier.dc().volts() * rectifier.dc().amps();
			double acWatts = rectifier.dc().ac().watts();
			most[0] = Math.max(most[0], rectifier.dc().amps());
			most[1] = Math.max(most[1], room.electrolysis().amps());
			most[2] = Math.max(most[2], acWatts);
			if (dcWatts > 0.5 * rated) {
				most[3] = Math.max(most[3], Math.abs(acWatts * Tuning.RECTIFIER_EFFICIENCY / dcWatts - 1));
			}
		}, () -> {
			String after = " | rectifier " + read(helper, 14, U, 7) + " | room " + read(helper, 4, U, 0);
			log(scene, String.format("%s: %.0f A a second in; most %.0f A DC, %.0f A in the room, %.0f W AC; worst AC/DC mismatch %.3f; NO AC %s%s", what, atOneSecond[0],
					most[0], most[1], most[2], most[3], dropped[0], after));
			check(helper, atOneSecond[0] >= 0 && atOneSecond[0] < 0.75 * setpoint,
					String.format("%s: it should ramp up, not step: %.0f A a second in, against %.0f A%s", what, atOneSecond[0], setpoint, after));
			check(helper, !dropped[0], what + ": it should never drop out on AC undervoltage" + after);
			check(helper, most[0] < setpoint * Tuning.RECTIFIER_OVERCURRENT && most[1] < setpoint * Tuning.RECTIFIER_OVERCURRENT,
					String.format("%s: the current should stay under 1.25 x %.0f A: %.0f A at the rectifier, %.0f A in the room%s", what, setpoint, most[0], most[1], after));
			check(helper, most[2] < rated / Tuning.RECTIFIER_EFFICIENCY * 1.15,
					String.format("%s: its AC side should never take more than its DC side delivers: %.0f W, against about %.0f W of DC at the setpoint%s", what, most[2], rated, after));
			check(helper, most[3] < 0.15, String.format("%s: its AC side should follow its DC watts / 0.97 at every solve: worst mismatch %.3f%s", what, most[3], after));
			double dcNow = rectifier.dc().volts() * rectifier.dc().amps();
			check(helper, near(rectifier.dc().amps(), setpoint, 0.02), what + ": at its setpoint" + after);
			check(helper, near(rectifier.dc().ac().watts(), dcNow / Tuning.RECTIFIER_EFFICIENCY, 0.02) && !rectifier.dc().ac().limited(), what + ": its AC side at its DC watts / 0.97" + after);
			check(helper, rectifier.dc().tripped().isEmpty(), what + ": no trip" + after);
			then.run();
		});
	}

	/** Runs {@code each} every tick for {@code ticks} ticks, then {@code then}. */
	static void sample(GameTestHelper helper, int ticks, Runnable each, Runnable then) {
		each.run();
		if (ticks <= 0) {
			then.run();
			return;
		}
		helper.runAfterDelay(1, () -> sample(helper, ticks - 1, each, then));
	}

	// ---- chlor_train_supplies (bfs08's chlorine train, 2026-12-05) ---------------------------------------------------------------------
	/**
	 * The chlorine train's two supplies in its one main cell: the compressor's box (west face) on 4.16 kV, the liquefier's (north face) on
	 * 480 V, as episode 8 wires it: the 480 V comes over at rack height and drops onto the north box in the default cable (2 AWG, 115 A).
	 * Both boxes join, and the liquefier runs into the filler. Its 110 kW draws about 165 A, so that drop heats and burns open, and the
	 * liquefier reads NO POWER: the film's train had too small a cable on its liquefier, not a box left out.
	 */
	static void chlorTrainSupplies(GameTestHelper helper) {
		String scene = "chlor_train_supplies";
		floor(helper, -28, -14, 10, 16);
		place(helper, WildcatterBlocks.CHLORINE_TRAIN, 0, U, 0, NORTH);         // x 0-3, z 0-9; MV box (-1, 0), LV box (0, -1)
		place(helper, WildcatterBlocks.CHLORINE_FILLER, 0, U, 10, NORTH);       // x 0-2, z 10-12, against the train's south end
		run(helper, "gas_line", new int[] {2, -1});
		source(helper, 2, -2, Product.WET_CHLORINE, ChlorAlkaliPlant.cl2Kgs() * 1.1);                // wet chlorine to its front
		run(helper, "gas_line", new int[] {4, 1});
		source(helper, 5, 1, Product.SULFURIC_ACID, 0.1);                                           // drying acid
		mvSet(helper, -20, 0);                                                                       // 4.16 kV out at (-15, 0)
		run(helper, "cable_mv", new int[] {-15, 0}, new int[] {-1, 0});
		genset(helper, -12, U, -8);                                                                  // 480 V out at (-11, -8)
		for (int y = U; y <= U + 4; y++) {                                                           // up, over at rack height, and down onto the north box
			put(helper, "cable_industrial", -11, y, -8);
			put(helper, "cable_industrial", 0, y, -1);
		}
		for (int x = -10; x <= 0; x++) {
			put(helper, "cable_industrial", x, U + 4, -8);
		}
		for (int z = -7; z <= -2; z++) {
			put(helper, "cable_industrial", 0, U + 4, z);
		}
		ChlorineTrainBlockEntity train = entity(helper, 0, U, 0, ChlorineTrainBlockEntity.class);
		ChlorineFillerBlockEntity filler = entity(helper, 0, U, 10, ChlorineFillerBlockEntity.class);
		start(helper, -20, U, 0, () -> { });
		start(helper, -12, U, -8, () -> await(helper, 2000, new int[0][], () -> train.liquefying() > 0 && read(helper, 0, U, 0).contains("liquefier: running"), () -> {
			String chain = " | train " + read(helper, 0, U, 0) + " | drop " + read(helper, 0, U, -1) + " | filler " + read(helper, 0, U, 10);
			log(scene, "running:" + chain);
			check(helper, train.making() > 0 && read(helper, 0, U, 0).contains("chlorine compressor: running"), "the compressor (west box, 4.16 kV) should run: " + chain);
			check(helper, train.liquefying() > 0 && read(helper, 0, U, 0).contains("liquefier: running"), "the liquefier (north box, 480 V) should run into the filler: " + chain);
			check(helper, filler.liquidRoom() < 2 * Tuning.CL2_TON_KG, "the filler should take liquid chlorine: " + chain);
			// 162 A on 115 A is 1.41x: on the 120 s rule its heat heads for 2.0 against a burn at 1.8, so it burns in about 195 s from its
			// rating, 280 s from cold. The liquefier's start, past 6x, counts against its short-circuit withstand and no longer heats it first.
			await(helper, 7000, new int[0][], () -> helper.getLevel().getBlockState(abs(helper, 0, U, -1)).isAir(), () -> {
				String after = " | train " + read(helper, 0, U, 0) + " | filler " + read(helper, 0, U, 10);
				check(helper, helper.getLevel().getBlockState(abs(helper, 0, U, -1)).isAir(), "the 2 AWG drop should burn open under the liquefier's 165 A: " + after);
				helper.runAfterDelay(60, () -> {
					String burnt = read(helper, 0, U, 0);
					log(scene, "burnt: " + burnt);
					check(helper, burnt.contains("NO POWER"), "with its drop burnt, the liquefier should read NO POWER: " + burnt);
					log(scene, "ok");
					helper.succeed();
				});
			});
		}));
	}

	// ---- brine_well -----------------------------------------------------------------------------------------------------------------
	static void brineWell(GameTestHelper helper) {
		String scene = "brine_well";
		floor(helper, -14, -10, 14, 12);
		// the salt: a column of rock salt 5 x 5, y 1-5; the hole cased through y 6-7, the wellhead at y 8 facing east
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				for (int y = 1; y <= 5; y++) {
					helper.getLevel().setBlock(abs(helper, x, y, z), OreBlocks.block(Ore.HALITE).defaultBlockState(), 3);
				}
			}
		}
		put(helper, "casing", 0, 6, 0);
		put(helper, "casing", 0, 7, 0);
		helper.getLevel().setBlock(abs(helper, 0, 8, 0), WildcatterBlocks.BRINE_WELLHEAD.defaultBlockState().setValue(BrineWellheadBlock.FACING, Direction.EAST), 3);
		// brine: east from the wellhead, down and on to the saturator's north side
		for (int x = 1; x <= 6; x++) {
			put(helper, "gas_line", x, 8, 0);
		}
		for (int y = 2; y <= 7; y++) {
			put(helper, "gas_line", 6, y, 0);
		}
		put(helper, "gas_line", 6, 2, 1);
		put(helper, "gas_line", 6, 2, 2);
		place(helper, WildcatterBlocks.BRINE_SATURATOR, 5, U, 3, NORTH);        // x 5-8, z 3-6
		// fresh water: the injection pump's discharge (on top of its z 3 cells, here world z -1) to the wellhead's west
		place(helper, WildcatterBlocks.INJECTION_PUMP, -6, U, -4, NORTH);       // x -6..-5, z -4..1
		for (int y = 3; y <= 8; y++) {
			put(helper, "gas_line", -6, y, -1);
		}
		put(helper, "gas_line", -6, 8, 0);
		for (int x = -5; x <= -1; x++) {
			put(helper, "gas_line", x, 8, 0);
		}
		genset(helper, -10, U, -7);
		run(helper, "cable_industrial", new int[] {-9, -7}, new int[] {-6, -7}, new int[] {-6, -5});
		BrineWellheadBlockEntity head = (BrineWellheadBlockEntity) helper.getLevel().getBlockEntity(abs(helper, 0, 8, 0));
		InjectionPumpBlockEntity pump = entity(helper, -6, U, -4, InjectionPumpBlockEntity.class);
		BrineSaturatorBlockEntity saturator = entity(helper, 5, U, 3, BrineSaturatorBlockEntity.class);
		BlockPos bottom = abs(helper, 0, 5, 0);
		start(helper, -10, U, -7, () -> {
			head.testSalt(Ore.HALITE.kgPerBlock() - 20);
			feed(helper, pump, 600, () -> saturator.fromWell() > 0 && head.blocks() >= 1, () -> {
				String chain = " | head " + head.inspect().getString() + " | pump " + pump.inspect().getString() + " | saturator " + read(helper, 5, U, 3);
				log(scene, "running:" + chain);
				check(helper, saturator.fromWell() > 0, "brine should reach the saturator: " + chain);
				check(helper, helper.getLevel().getBlockState(bottom).is(Blocks.WATER), "the rock salt at the hole's bottom should be water: "
						+ helper.getLevel().getBlockState(bottom) + chain);
				log(scene, "ok");
				helper.succeed();
			});
		});
	}

	// ---- ti_pigment (20b) ------------------------------------------------------------------------------------------------------------
	static void tiPigment(GameTestHelper helper) {
		String scene = "ti_pigment";
		floor(helper, -28, -16, 16, 24);
		// the mineral separator: A with a hopper under its main cell puts out ilmenite and rutile; B with none only counts them, as before 20b
		place(helper, WildcatterBlocks.MINERAL_SEPARATOR, -16, U, -12, NORTH);   // x -16..-14, z -12..-7, box (-17, -12)
		place(helper, WildcatterBlocks.MINERAL_SEPARATOR, -16, U, -4, NORTH);    // x -16..-14, z -4..1, box (-17, -4)
		helper.getLevel().setBlock(abs(helper, -16, U - 1, -12), net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState(), 3);
		genset(helper, -22, U, -14);
		run(helper, "cable_industrial", new int[] {-21, -14}, new int[] {-21, -4}, new int[] {-17, -4});
		run(helper, "cable_industrial", new int[] {-21, -12}, new int[] {-17, -12});
		dev.wildcatter.block.ZrLineBlockEntity sepA = entity(helper, -16, U, -12, dev.wildcatter.block.ZrLineBlockEntity.class);
		dev.wildcatter.block.ZrLineBlockEntity sepB = entity(helper, -16, U, -4, dev.wildcatter.block.ZrLineBlockEntity.class);
		for (dev.wildcatter.block.ZrLineBlockEntity sep : new dev.wildcatter.block.ZrLineBlockEntity[] {sepA, sepB}) {
			sep.slots().set(0, new ItemStack(dev.wildcatter.ore.OreBlocks.MINERALS.get(Ore.HEAVY_MINERAL), 4));
		}
		sepA.testIlmeniteOut(Tuning.TI_MINERAL_ITEM_KG - 0.3);   // near an item, by hook
		start(helper, -22, U, -14, () -> { });
		place(helper, WildcatterBlocks.TI_CHLORINATOR, 0, U, 0, NORTH);        // x 0-3, z 0-3, box (-1, 0)
		place(helper, WildcatterBlocks.TICL4_PURIFICATION, 4, U, 0, NORTH);    // x 4-6, z 0-2, box north (4, -1)
		place(helper, WildcatterBlocks.TICL4_OXIDISER, 7, U, 0, NORTH);        // x 7-9, z 0-9
		place(helper, WildcatterBlocks.PIGMENT_FINISHING, 7, U, 10, NORTH);    // x 7-10, z 10-19, box (6, 10)
		place(helper, WildcatterBlocks.BAGGING_STATION, 8, U, 20, NORTH);      // x 8-9, z 20-21, box (7, 20)
		place(helper, WildcatterBlocks.VPSA_OXYGEN, 7, U, -7, NORTH);          // x 7-9, z -7..-2, box (6, -7)
		run(helper, "gas_line", new int[] {8, -1});                                                     // oxygen, VPSA to oxidiser
		run(helper, "gas_line", new int[] {10, 1});
		source(helper, 11, 1, Product.PIPELINE_GAS, 0.1);                                               // the preheaters' gas
		run(helper, "gas_line", new int[] {6, 9}, new int[] {6, 4}, new int[] {2, 4});                  // chlorine back to the chlorinator
		TestGasSource.SourceEntity makeup = source(helper, 2, 5, Product.CHLORINE, 0.2);                // the make-up, a test-filled supply
		run(helper, "gas_line", new int[] {11, 10});
		source(helper, 12, 10, Product.PROCESS_STEAM, 1.0);                                             // the micronizer's steam
		genset(helper, -6, U, -10);
		run(helper, "cable_industrial", new int[] {-5, -10}, new int[] {-5, -1}, new int[] {4, -1});
		run(helper, "cable_industrial", new int[] {-1, 0});
		run(helper, "cable_industrial", new int[] {-5, -8}, new int[] {6, -8}, new int[] {6, -7});
		genset(helper, -6, U, 14);
		run(helper, "cable_industrial", new int[] {-5, 14}, new int[] {-5, 10}, new int[] {6, 10});
		run(helper, "cable_industrial", new int[] {-5, 14}, new int[] {-5, 20}, new int[] {7, 20});
		dev.wildcatter.block.TiChlorinatorBlockEntity chlorinator = entity(helper, 0, U, 0, dev.wildcatter.block.TiChlorinatorBlockEntity.class);
		chlorinator.slots().set(0, new ItemStack(WildcatterItems.TI_SLAG_BAG, 8));
		chlorinator.slots().set(1, new ItemStack(WildcatterItems.MET_COKE, 64));
		check(helper, chlorinator.canPlaceItem(0, new ItemStack(WildcatterItems.RUTILE)), "the chlorinator should take rutile as its feed");
		dev.wildcatter.block.PigmentFinishingBlockEntity finishing = entity(helper, 7, U, 10, dev.wildcatter.block.PigmentFinishingBlockEntity.class);
		finishing.slots().set(0, new ItemStack(WildcatterItems.HYDRATE_BAG, 2));
		dev.wildcatter.block.BaggingStationBlockEntity bagger = entity(helper, 8, U, 20, dev.wildcatter.block.BaggingStationBlockEntity.class);
		bagger.slots().set(0, new ItemStack(WildcatterItems.EMPTY_BULK_BAG, 4));
		dev.wildcatter.block.TiCl4OxidiserBlockEntity oxidiser = entity(helper, 7, U, 0, dev.wildcatter.block.TiCl4OxidiserBlockEntity.class);
		int[][] wet = {};
		start(helper, -6, U, 14, () -> { });
		start(helper, -6, U, -10, () -> await(helper, 900, wet, () -> chlorinator.making() > 0 && oxidiser.returned() > 20, () -> {
			String chain = " | chlorinator " + read(helper, 0, U, 0) + " | purification " + read(helper, 4, U, 0) + " | oxidiser " + read(helper, 7, U, 0)
					+ " | finishing " + read(helper, 7, U, 10) + " | vpsa " + read(helper, 7, U, -7) + String.format(" | make-up taken %.0f kg", makeup.taken);
			log(scene, "running:" + chain);
			check(helper, near(chlorinator.chlorinating(), dev.wildcatter.fluid.TitaniumPigment.tio2Kgs() * 3600, 0.25), "the chlorinator should take about 250 kg/h of TiO2: " + chain);
			check(helper, read(helper, 7, U, 0).contains("TiCl4 in"), "TiCl4 should reach the oxidiser: " + chain);
			check(helper, oxidiser.returned() > 0, "chlorine should come back to the chlorinator: " + chain);
			check(helper, chlorinator.making() > 0, "the finishing should make pigment: " + chain);
			var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) helper.getLevel().getBlockEntity(abs(helper, -16, U - 1, -12));
			boolean ilmenite = false;
			for (int i = 0; i < hopper.getContainerSize(); i++) {
				ilmenite |= hopper.getItem(i).is(WildcatterItems.ILMENITE);
			}
			ilmenite |= sepA.slots().get(1).is(WildcatterItems.ILMENITE);
			String seps = " | separator A " + read(helper, -16, U, -12) + " | separator B " + read(helper, -16, U, -4);
			check(helper, ilmenite, "with a hopper under it the separator should put out ilmenite: " + seps);
			check(helper, sepB.ilmeniteCounted() > 0 && sepB.slots().get(1).isEmpty() && sepB.slots().get(2).isEmpty(),
					"without a hopper the separator should only count its ilmenite, as before: " + seps);
			log(scene, "separators:" + seps);
			finishing.testAddPigment(Tuning.BULK_BAG_KG);   // a bag's worth, by hook
			await(helper, 300, wet, () -> bagger.slots().stream().anyMatch(st -> st.is(WildcatterItems.TIO2_PIGMENT_BAG)), () -> {
				check(helper, bagger.slots().stream().anyMatch(st -> st.is(WildcatterItems.TIO2_PIGMENT_BAG)), "a bag of TiO2 should drop: " + read(helper, 8, U, 20));
				var dye = helper.getLevel().getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
						dev.wildcatter.Wildcatter.id("white_dye_from_tio2_pigment")));
				check(helper, dye.isPresent(), "the bag should craft into white dye");
				helper.getLevel().destroyBlock(abs(helper, 7, U, -7), false);                                // the oxygen unit broken
				await(helper, 300, wet, () -> read(helper, 7, U, 0).contains("NO OXYGEN"), () -> {
					String noO2 = read(helper, 7, U, 0);
					check(helper, noO2.contains("NO OXYGEN"), "with the VPSA unit gone the oxidiser should read NO OXYGEN: " + noO2);
					log(scene, "ok: " + noO2);
					helper.succeed();
				});
			});
		}));
	}

	// ---- lithium (20c) -------------------------------------------------------------------------------------------------------------
	/** A lined tailings cell, 7 x 7 and 3 high, its floor at y U-1 from (x0, z0); its feed column at (x0+3, z0-1), as PhosphateScenes.cell. */
	private static void cell(GameTestHelper helper, int x0, int z0) {
		for (int x = x0; x <= x0 + 6; x++) {
			for (int z = z0; z <= z0 + 6; z++) {
				put(helper, "cell_liner", x, U - 1, z);
				if (x == x0 || x == x0 + 6 || z == z0 || z == z0 + 6) {
					for (int y = U; y <= U + 2; y++) {
						put(helper, "cell_liner", x, y, z);
					}
				}
			}
		}
		int tx = x0 + 3;
		put(helper, "decant_tower", tx, U, z0 + 2);   // facing north: its spigot takes the line coming down in front of it
		for (int y = U; y <= U + 3; y++) {
			put(helper, "gas_line", tx, y, z0 - 1);
		}
		put(helper, "gas_line", tx, U + 3, z0);
		for (int y = U; y <= U + 3; y++) {
			put(helper, "gas_line", tx, y, z0 + 1);
		}
	}

	private static int count(dev.wildcatter.block.BaggingStationBlockEntity station, net.minecraft.world.item.Item item) {
		int n = 0;
		for (ItemStack st : station.slots()) {
			if (st.is(item)) {
				n += st.getCount();
			}
		}
		return n;
	}

	static void lithium(GameTestHelper helper) {
		String scene = "lithium";
		floor(helper, -12, -6, 40, 32);
		place(helper, WildcatterBlocks.LITHIUM_LEACH, 0, U, 0, NORTH);          // x 0-3, z 0-5, box north (0, -1)
		place(helper, WildcatterBlocks.ACID_ROAST_KILN, -3, U, 0, NORTH);       // x -3..-1, z 0-7, box north (-3, -1)
		place(helper, WildcatterBlocks.DECREPITATION_KILN, -6, U, 0, NORTH);    // x -6..-4, z 0-11, box west (-7, 0)
		place(helper, WildcatterBlocks.LIOH_CRYSTALLIZER, 4, U, 0, NORTH);      // x 4-6, z 0-3, box north (4, -1)
		place(helper, WildcatterBlocks.BAGGING_STATION, 6, U, -1, Direction.SOUTH);   // x 5-6, z -2..-1, against its north face: sodium sulfate; box (7, -1)
		place(helper, WildcatterBlocks.BAGGING_STATION, 8, U, 1, Direction.SOUTH);    // x 7-8, z 0-1, against its east face: LiOH; box (9, 1)
		place(helper, WildcatterBlocks.LITHIUM_CARBONATOR, 12, U, 6, NORTH);    // x 12-13, z 6-8, box west (11, 6)
		place(helper, WildcatterBlocks.BAGGING_STATION, 13, U, 10, Direction.SOUTH);  // x 12-13, z 9-10, against it: Li2CO3; box (14, 10)
		cell(helper, -2, 12);                                                   // x -2..4, z 12-18; feed column (1, 11)
		// pipe
		run(helper, "gas_line", new int[] {7, 3});
		TestGasSource.SourceEntity caustic = source(helper, 8, 3, Product.CAUSTIC_SODA, 2.0);           // 32 % caustic to the crystallizer
		run(helper, "gas_line", new int[] {5, 4});
		source(helper, 5, 5, Product.PROCESS_STEAM, 1.0);                                                // its steam
		run(helper, "gas_line", new int[] {3, 6});
		source(helper, 3, 7, Product.CO2, 0.1);                                                          // the leach's CO2
		run(helper, "gas_line", new int[] {0, 7});
		source(helper, 0, 8, Product.SULFURIC_ACID, 1.0);                                                // the roast's acid
		run(helper, "gas_line", new int[] {-3, 9}, new int[] {-3, 8}, new int[] {-2, 8});
		source(helper, -2, 9, Product.PIPELINE_GAS, 0.2);                                                // both kilns' gas
		put(helper, "gas_line", 1, U, 6);                                                                // the residue, up and south to the cell
		for (int z = 6; z <= 10; z++) {
			put(helper, "gas_line", 1, U + 1, z);
		}
		run(helper, "gas_line", new int[] {14, 6});
		source(helper, 15, 6, Product.CO2, 0.1);                                                         // the carbonator's CO2
		// power: A (480 V) the plant; B (480 V) the carbonator and its station
		genset(helper, -10, U, -4);
		run(helper, "cable_industrial", new int[] {-9, -4}, new int[] {-9, -1}, new int[] {4, -1});
		run(helper, "cable_industrial", new int[] {-7, 0});
		run(helper, "cable_industrial", new int[] {-9, -4}, new int[] {9, -4}, new int[] {9, 1});
		run(helper, "cable_industrial", new int[] {7, -4}, new int[] {7, -1});
		genset(helper, 8, U, 14);
		run(helper, "cable_industrial", new int[] {9, 14}, new int[] {11, 14}, new int[] {11, 6});
		run(helper, "cable_industrial", new int[] {11, 12}, new int[] {14, 12}, new int[] {14, 10});
		// the pot, on DC from a 4.16 kV rectifier at 6 kA by bus bars
		place(helper, WildcatterBlocks.POT, 30, U, 20, NORTH);                  // x 30-35, z 20-31: + in at (29, U+1, 25), - out at (36, U+1, 25)
		place(helper, WildcatterBlocks.RECTIFIER, 24, U, 22, NORTH);            // x 24-26, z 22-25: + (27, U+2, 24), - (27, U, 24); box (23, 22)
		for (int[] c : new int[][] {{27, 2, 24}, {27, 2, 25}, {28, 2, 25}, {29, 2, 25}, {29, 1, 25}}) {
			put(helper, "dc_bus_16k", c[0], U + c[1], c[2]);
		}
		for (int z = 18; z <= 24; z++) {
			put(helper, "dc_bus_16k", 27, U, z);
		}
		for (int x = 28; x <= 37; x++) {
			put(helper, "dc_bus_16k", x, U, 18);
		}
		for (int z = 19; z <= 25; z++) {
			put(helper, "dc_bus_16k", 37, U, z);
		}
		put(helper, "dc_bus_16k", 37, U + 1, 25);
		put(helper, "dc_bus_16k", 36, U + 1, 25);
		mvSet(helper, 14, 22);
		run(helper, "cable_mv", new int[] {19, 22}, new int[] {23, 22});
		// feeds
		entity(helper, -6, U, 0, dev.wildcatter.block.DecrepitationKilnBlockEntity.class).slots().set(0, new ItemStack(OreBlocks.MINERALS.get(Ore.SPODUMENE), 8));
		dev.wildcatter.block.LithiumLeachBlockEntity leach = entity(helper, 0, U, 0, dev.wildcatter.block.LithiumLeachBlockEntity.class);
		leach.slots().set(0, new ItemStack(WildcatterItems.QUICKLIME_BAG, 2));
		dev.wildcatter.block.LiohCrystallizerBlockEntity crystallizer = entity(helper, 4, U, 0, dev.wildcatter.block.LiohCrystallizerBlockEntity.class);
		dev.wildcatter.block.BaggingStationBlockEntity sulfate = entity(helper, 6, U, -1, dev.wildcatter.block.BaggingStationBlockEntity.class);
		dev.wildcatter.block.BaggingStationBlockEntity hydroxide = entity(helper, 8, U, 1, dev.wildcatter.block.BaggingStationBlockEntity.class);
		dev.wildcatter.block.BaggingStationBlockEntity carbonate = entity(helper, 13, U, 10, dev.wildcatter.block.BaggingStationBlockEntity.class);
		for (var st : new dev.wildcatter.block.BaggingStationBlockEntity[] {sulfate, hydroxide, carbonate}) {
			st.slots().set(0, new ItemStack(WildcatterItems.EMPTY_BULK_BAG, 4));
		}
		dev.wildcatter.block.LithiumCarbonatorBlockEntity carbonator = entity(helper, 12, U, 6, dev.wildcatter.block.LithiumCarbonatorBlockEntity.class);
		carbonator.slots().set(0, new ItemStack(WildcatterItems.LIOH_BAG, 2));
		dev.wildcatter.block.PotBlockEntity pot = entity(helper, 30, U, 20, dev.wildcatter.block.PotBlockEntity.class);
		int[][] wet = {};
		start(helper, 8, U, 14, () -> { });
		start(helper, 14, U, 22, () -> { });
		start(helper, -10, U, -4, () -> await(helper, 900, wet, () -> leach.making() > 0 && carbonator.making() > 0, () -> {
			String chain = " | leach " + read(helper, 0, U, 0) + " | roast " + read(helper, -3, U, 0) + " | kiln " + read(helper, -6, U, 0) + " | crystallizer "
					+ read(helper, 4, U, 0) + " | carbonator " + read(helper, 12, U, 6);
			log(scene, "running:" + chain);
			check(helper, near(leach.making(), dev.wildcatter.fluid.Lithium.liohKgs() * 3600, 0.15), "the plant should make about 500 kg/h of LiOH.H2O: " + leach.making() + chain);
			crystallizer.testAdd(Tuning.BULK_BAG_KG, Tuning.BULK_BAG_KG);                                 // brought near full by hook
			carbonator.testAdd(Tuning.BULK_BAG_KG);
			await(helper, 300, wet, () -> count(hydroxide, WildcatterItems.LIOH_BAG) >= 1 && count(sulfate, WildcatterItems.SODIUM_SULFATE_BAG) >= 1
					&& count(carbonate, WildcatterItems.LI2CO3_BAG) >= 1, () -> {
				String bags = " | LiOH station " + read(helper, 8, U, 1) + " | sulfate station " + read(helper, 6, U, -1) + " | carbonate station " + read(helper, 13, U, 10);
				check(helper, count(hydroxide, WildcatterItems.LIOH_BAG) >= 1, "a lithium hydroxide bag should drop at the east station" + bags);
				check(helper, count(sulfate, WildcatterItems.SODIUM_SULFATE_BAG) >= 1, "a sodium sulfate bag should drop at the north station" + bags);
				check(helper, count(carbonate, WildcatterItems.LI2CO3_BAG) >= 1, "the carbonator should fill a lithium carbonate bag" + bags);
				log(scene, "bags:" + bags);
				double before = pot.cellVolts();
				String potBefore = pot.inspect().getString();
				check(helper, before > 1.0, "the pot should be on DC: " + before + " | " + potBefore + " | rectifier " + read(helper, 24, U, 22));
				pot.slots().set(8, new ItemStack(WildcatterItems.LI2CO3_BAG));                               // the carbonate bag in its hopper
				await(helper, 200, wet, () -> pot.lithium() > 0 && before - pot.cellVolts() > 0.05, () -> {
					double after = pot.cellVolts();
					log(scene, String.format("pot %.3f V to %.3f V | %s", before, after, pot.inspect().getString()));
					check(helper, near(before - after, Tuning.POT_LITHIUM_VOLTS, 0.3), "lithium in its bath should lower the pot by about 0.1 V: " + before + " to " + after);
					air(helper, 7, U, 3);                                                                     // the caustic cut
					air(helper, 8, U, 3);
					await(helper, 200, wet, () -> read(helper, 0, U, 0).contains("NO CAUSTIC"), () -> {
						String noCaustic = read(helper, 0, U, 0);
						check(helper, noCaustic.contains("NO CAUSTIC"), "with the caustic cut the leach should read NO CAUSTIC: " + noCaustic);
						log(scene, "ok: " + noCaustic + String.format(" | caustic taken %.0f kg", caustic.taken));
						helper.succeed();
					});
				});
			});
		}));
	}

	/** Gives the pump fresh water each second, as a water pump on its suction would, until {@code done}. */
	private static void feed(GameTestHelper helper, InjectionPumpBlockEntity pump, int max, BooleanSupplier done, Runnable then) {
		pump.addWater(2_000);
		if (max <= 0 || done.getAsBoolean()) {
			then.run();
			return;
		}
		helper.runAfterDelay(20, () -> feed(helper, pump, max - 20, done, then));
	}
}
