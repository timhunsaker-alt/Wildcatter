package dev.wildcatter.neoforge.gametest;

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

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.GasTurbineBlockEntity;
import dev.wildcatter.block.StorageTankBlockEntity;
import dev.wildcatter.block.TransformerBlock;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.fluid.Product;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * The transformer readout labels its volts (Tim, 2026-12-02): each side line to line (L-L), and on a wye side line to neutral (L-N) in
 * brackets after it; a delta-wye unit is named by its use, from the way power flows through it or, with none flowing, from where its
 * generators are.
 * <ul>
 * <li>{@code readout_gsu_ll_ln}: a gas turbine on its bus duct through its generator breaker to a 25 MVA GSU, a 138 kV yard breaker
 * and a 10 MVA unit with its 4.16 kV leads open. The GSU reads "generator step-up", its 13.8 kV delta L-L only and its 138 kV wye L-L
 * with L-N; the unloaded 10 MVA unit, fed from the line, reads "step-down".</li>
 * <li>{@code readout_step_down_ll_ln}: episode 7's dome: a genset, a unit substation backwards to 4.16 kV, a 10 MVA unit up to 138 kV, a
 * second 10 MVA unit (the GSU's block) down to 4.16 kV, a unit substation forwards, the dry-type and a heater. Power flows through
 * them: the first reads "step-up" (no generator straight on its low side), the second and the dry-type "step-down".</li>
 * <li>{@code readout_episode7_chain}: episode 7's chain. The 4.16 kV steam plant, the GSU (4.16 kV delta to 12.47 kV wye) against it, the
 * substation yard stepping 12.47 kV UP to 138 kV (in at its feeder breaker, out at its 138 kV breaker), a 10 MVA unit down to 4.16 kV and
 * a unit substation to 480 V. With no load, by where the generator is: the GSU generator step-up, the yard step-up (its generator is
 * behind the GSU), the 10 MVA unit step-down; and the same once a three-phase heater on the 480 V side draws power through them.</li>
 * </ul>
 */
final class ReadoutScenes {
	private ReadoutScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("readout_gsu_ll_ln", ReadoutScenes::gsu);
		scenes.put("readout_step_down_ll_ln", ReadoutScenes::stepDown);
		return scenes;
	}

	/** The scenes that need more room and time than a grid scene: episode 7's chain from a steam plant. */
	static Map<String, Consumer<GameTestHelper>> bigScenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("readout_episode7_chain", ReadoutScenes::episode7Chain);
		return scenes;
	}

	/** "A 13,8xx V L-L 0.0 A on the 13.8 kV side": the volts after "A " on the low side, in groups: L-L, then L-N or null. */
	private static double[] side(String readout, String prefix, Voltage voltage) {
		Matcher m = Pattern.compile(prefix + "([\\d,]+) V L-L(?: \\(([\\d,]+) V L-N\\))? [\\d.]+ A on the " + Pattern.quote(voltage.label()) + " side")
				.matcher(readout);
		if (!m.find()) {
			return null;
		}
		return new double[] {number(m.group(1)), m.group(2) == null ? Double.NaN : number(m.group(2))};
	}

	private static double number(String text) {
		return Double.parseDouble(text.replace(",", ""));
	}

	/** Line to line within 5 %, and line to neutral within 5 % (wye) or absent (delta). */
	private static boolean reads(double[] got, Voltage voltage, boolean wye) {
		return got != null && near(got[0], voltage.lineToLine(), 0.05) && (wye ? near(got[1], voltage.nominal(), 0.05) : Double.isNaN(got[1]));
	}

	// ---- readout_gsu_ll_ln --------------------------------------------------------------------------------------------------------------
	static void gsu(GameTestHelper helper) {
		String scene = "readout_gsu_ll_ln";
		floor(helper, -2, -10, 48, 24);
		place(helper, WildcatterBlocks.GAS_TURBINE, 20, U, 0, NORTH);          // x 20-23, z 0-9
		place(helper, WildcatterBlocks.GT_INLET_HOUSE, 20, U, -4, NORTH);      // x 20-23, z -4..-1
		place(helper, WildcatterBlocks.GT_GENERATOR, 24, U, 1, NORTH);         // x 24-27, z 1-6
		place(helper, WildcatterBlocks.GEN_BREAKER, 25, U, 7, NORTH);          // x 25-26, z 7-8
		place(helper, WildcatterBlocks.HRSG, 20, U, 10, NORTH);                // its exhaust
		place(helper, WildcatterBlocks.STOCK_TANK, 14, U, 4, NORTH);           // kerosene
		put(helper, "gas_line", 18, U, 6);
		put(helper, "gas_line", 19, U, 6);
		for (int x = 25; x <= 31; x++) {
			put(helper, "bus_duct_gen", x, U, 9);                               // the generator breaker's back to the GSU's throat
		}
		put(helper, "bus_duct_gen", 31, U, 8);
		place(helper, WildcatterBlocks.GSU_25, 31, U, 7, NORTH);               // x 29-33, z 4-7, its bushings over (31, 4)
		for (int h = 0; h <= 4; h++) {
			put(helper, "cable_hv", 31, U + h, 3);                              // a riser off the bushings' front face
		}
		for (int z = -3; z <= 2; z++) {
			put(helper, "cable_hv", 31, U, z);                                  // north to the yard breaker
		}
		place(helper, WildcatterBlocks.HV_BREAKER_3P, 32, U, -7, NORTH);       // x 32-33, z -7..1, the line through z -3
		put(helper, "cable_hv", 34, U, -3);
		put(helper, "cable_hv", 35, U, -3);
		for (int h = 0; h <= 4; h++) {
			put(helper, "cable_hv", 36, U + h, -3);                             // up to the 10 MVA unit's bushings
		}
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 40, U, -3, Direction.WEST);   // x 37-40, z -5..-1
		for (int x = 41; x <= 44; x++) {
			put(helper, "cable_mv", x, U, -3);                                  // its 4.16 kV leads, open-ended
		}
		genset(helper, 10, U, 2);                                              // station power: 480 V, and a unit substation backwards
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 14, U, 2, Direction.SOUTH);
		for (int x = 15; x <= 19; x++) {
			put(helper, "cable_mv", x, U, 2);                                   // 4.16 kV to the starter
		}
		entity(helper, 14, U, 4, StorageTankBlockEntity.class).testFill(Product.KEROSENE, 40_000);
		GasTurbineBlockEntity gt = entity(helper, 20, U, 0, GasTurbineBlockEntity.class);
		start(helper, 10, U, 2, () -> {
			gt.setWantRun(true);
			helper.runAfterDelay(200, () -> {
				gt.skipStartForTest();
				helper.runAfterDelay(200, () -> {
					String running = read(helper, 20, U, 0);
					String gsu = read(helper, 31, U, 7);
					String unit10 = read(helper, 40, U, -3);
					log(scene, "turbine " + running + " | GSU " + gsu + " | 10 MVA " + unit10);
					check(helper, running.contains("breaker CLOSED"), "the gas turbine should be on its bus: " + running);
					check(helper, gsu.startsWith("Delta-wye generator step-up (line side +30 degrees) " + Voltage.GENERATOR.label() + " delta / "
							+ Voltage.HIGH.label() + " wye"), "a generator on its low side: the GSU should read generator step-up: " + gsu);
					check(helper, reads(side(gsu, "A ", Voltage.GENERATOR), Voltage.GENERATOR, false),
							"its " + Voltage.GENERATOR.label() + " delta should read about " + Math.round(Voltage.GENERATOR.lineToLine()) + " V L-L and no L-N: " + gsu);
					check(helper, reads(side(gsu, ", ", Voltage.HIGH), Voltage.HIGH, true), "its " + Voltage.HIGH.label() + " wye should read about "
							+ Math.round(Voltage.HIGH.lineToLine()) + " V L-L (" + Math.round(Voltage.HIGH.nominal()) + " V L-N): " + gsu);
					check(helper, unit10.startsWith("Delta-wye step-down (line side"), "the 10 MVA unit, fed from the line, should read step-down: " + unit10);
					check(helper, reads(side(unit10, "A ", Voltage.MEDIUM), Voltage.MEDIUM, false), "its open " + Voltage.MEDIUM.label() + " delta should read about "
							+ Math.round(Voltage.MEDIUM.lineToLine()) + " V L-L: " + unit10);
					log(scene, "ok");
					helper.succeed();
				});
			});
		});
	}

	// ---- readout_step_down_ll_ln --------------------------------------------------------------------------------------------------------
	static void stepDown(GameTestHelper helper) {
		String scene = "readout_step_down_ll_ln";
		floor(helper, -2, -6, 36, 6);
		genset(helper, 6, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 10, U, 0, Direction.SOUTH);   // backwards: 480 V in at x 7, 4.16 kV out at x 11
		put(helper, "cable_mv", 11, U, 0);
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 12, U, 0, Direction.EAST);   // up to 138 kV, x 12-15, its bushings' face at x 16
		for (int y = U; y <= U + 4; y++) {
			put(helper, "cable_hv", 16, y, 0);
		}
		for (int x = 17; x <= 19; x++) {
			put(helper, "cable_hv", x, U, 0);
		}
		for (int y = U; y <= U + 4; y++) {
			put(helper, "cable_hv", 20, y, 0);
		}
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 24, U, 0, Direction.WEST);   // down to 4.16 kV, x 21-24, its delta out at x 25
		put(helper, "cable_mv", 25, U, 0);
		put(helper, "cable_mv", 26, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 27, U, 0, Direction.NORTH);   // forwards: 4.16 kV in at x 26, 480 V out at x 31
		helper.getLevel().setBlock(GridSceneKit.abs(helper, 31, U, 0),
				WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(TransformerBlock.FACING, Direction.WEST), 3);   // its delta west
		put(helper, "electric_heater", 32, U, 0);                                     // on its wye
		start(helper, 6, U, 0, () -> helper.runAfterDelay(60, () -> {
			String up = read(helper, 12, U, 0);
			String down = read(helper, 24, U, 0);
			String dry = read(helper, 31, U, 0);
			log(scene, "up " + up + " | down " + down + " | dry-type " + dry + " | heater " + read(helper, 32, U, 0));
			check(helper, up.startsWith("Delta-wye step-up (line side"), "fed through a unit substation, not by a generator, the first unit should read step-up: " + up);
			check(helper, down.startsWith("Delta-wye step-down (line side +30 degrees) " + Voltage.MEDIUM.label() + " delta / " + Voltage.HIGH.label() + " wye"),
					"the dome's unit, fed from the line, should read step-down: " + down);
			check(helper, reads(side(down, "A ", Voltage.MEDIUM), Voltage.MEDIUM, false), "its " + Voltage.MEDIUM.label() + " delta should read about "
					+ Math.round(Voltage.MEDIUM.lineToLine()) + " V L-L and no L-N: " + down);
			check(helper, down.matches(".*B [\\d,]+ V L-L [\\d.]+ A, C [\\d,]+ V L-L [\\d.]+ A, A .*"), "phases B and C should be listed, each L-L: " + down);
			check(helper, reads(side(down, ", ", Voltage.HIGH), Voltage.HIGH, true), "its " + Voltage.HIGH.label() + " wye should read about "
					+ Math.round(Voltage.HIGH.lineToLine()) + " V L-L (" + Math.round(Voltage.HIGH.nominal()) + " V L-N): " + down);
			check(helper, dry.startsWith("Delta-wye step-down transformer (high side +30 degrees) " + Voltage.LOW.label() + " wye / " + Voltage.INDUSTRIAL.label() + " delta"),
					"the dry-type should read step-down, its high side 30 degrees ahead: " + dry);
			check(helper, reads(side(dry, "A ", Voltage.LOW), Voltage.LOW, true), "its " + Voltage.LOW.label() + " wye should read L-L with L-N: " + dry);
			check(helper, reads(side(dry, ", ", Voltage.INDUSTRIAL), Voltage.INDUSTRIAL, false), "its " + Voltage.INDUSTRIAL.label() + " delta should read L-L only: " + dry);
			log(scene, "ok");
			helper.succeed();
		}));
	}

	// ---- readout_episode7_chain ---------------------------------------------------------------------------------------------------------
	/** The yard's power transformer's main cell (its yard faces north: 138 kV in at x TX - 7, 12.47 kV out at x TX + 10, both at z TZ). */
	private static final int TX = -4, TZ = 1;

	static void episode7Chain(GameTestHelper helper) {
		String scene = "readout_episode7_chain";
		floor(helper, -24, -5, 16, 8);
		// the plant round its generator at (10, 1, 0), as the Fabric steamPlant scene: generator x 10-12, z 0-1; feed pump x 10-11, z 2
		net.minecraft.core.BlockPos gen = GridSceneKit.abs(helper, 10, 1, 0);
		dev.wildcatter.block.SteamPlantLayout.layout().build(helper.getLevel(), gen, NORTH, 0);
		// the GSU against the generator's west end, its 12.47 kV bushings at x 7; cable down and west to the yard's feeder breaker
		place(helper, WildcatterBlocks.GSU_TRANSFORMER, 9, 1, 1, Direction.WEST);
		for (int y = 1; y <= 3; y++) {
			put(helper, "cable_dist", 7, y, 1);
		}
		put(helper, "cable_dist", 6, 1, 1);
		// the yard (docs/multiblocks/substation.md), x -10..5, z -3..5, built by its layout
		dev.wildcatter.block.SubstationLayout.layout().build(helper.getLevel(), GridSceneKit.abs(helper, TX, 1, TZ - 2), NORTH, 0);
		// 138 kV west out of its breaker, up to the 10 MVA unit's bushings (x -16..-13, facing east, bushings' face at x -12)
		put(helper, "cable_hv", TX - 7, 1, TZ);
		for (int y = 1; y <= 5; y++) {
			put(helper, "cable_hv", TX - 8, y, TZ);
		}
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, -16, 1, TZ, Direction.EAST);   // its 4.16 kV delta out at x -17
		put(helper, "cable_mv", -17, 1, TZ);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, -18, 1, TZ, Direction.SOUTH);   // forwards, x -21..-18: 4.16 kV in at x -17, 480 V out at x -22
		put(helper, "cable_industrial", -22, 1, TZ);
		// station service: a genset black-starts the feed pump, 480 V cable to its motor's terminal box (its own island)
		genset(helper, 8, 2, 6);
		put(helper, "cable_industrial", 9, 2, 6);
		put(helper, "cable_industrial", 10, 2, 6);
		for (int z = 6; z >= 3; z--) {
			put(helper, "cable_industrial", 10, 1, z);
		}
		helper.runAfterDelay(20, () -> {
			var plant = (dev.wildcatter.block.TurbineGeneratorBlockEntity) helper.getLevel().getBlockEntity(gen);
			((dev.wildcatter.block.SteamPlantPartBlockEntity) helper.getLevel().getBlockEntity(GridSceneKit.abs(helper, 9, 1, -3)))
					.insertFuel(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 64));
			plant.setWaterForTest(dev.wildcatter.Tuning.DRUM_WATER_KG * 0.48, dev.wildcatter.Tuning.HOTWELL_KG);
			plant.setWantRun(true);
			helper.runAfterDelay(100, () -> plant.setHeatForTest(0.99));
		});
		start(helper, 8, 2, 6, () -> waitRunning(helper, scene, 0));
	}

	/** Every 40 ticks until the plant runs with its breaker closed, then the readings with no load. */
	private static void waitRunning(GameTestHelper helper, String scene, int waited) {
		helper.runAfterDelay(40, () -> {
			String g = read(helper, 10, 1, 0);
			if (!(g.contains("RUNNING") && g.contains("breaker CLOSED"))) {
				check(helper, waited < 2000, "the plant should roll up and close its breaker: " + g + " | feed pump " + read(helper, 10, 1, 2));
				waitRunning(helper, scene, waited + 40);
				return;
			}
			helper.runAfterDelay(60, () -> {
				chainChecks(helper, scene, "no load");
				put(helper, "three_phase_heater", -23, 1, TZ);
				helper.runAfterDelay(80, () -> {
					String heater = read(helper, -23, 1, TZ);
					check(helper, heater.contains("running"), "the heater at the end of the chain should run: " + heater);
					chainChecks(helper, scene, "under load");
					log(scene, "ok");
					helper.succeed();
				});
			});
		});
	}

	private static void chainChecks(GameTestHelper helper, String scene, String when) {
		String gsu = read(helper, 9, 1, 1);
		String yard = read(helper, TX, 1, TZ - 2);
		String down = read(helper, -16, 1, TZ);
		log(scene, when + " | plant " + read(helper, 10, 1, 0) + " | GSU " + gsu + " | yard " + yard + " | 10 MVA " + down);
		check(helper, gsu.startsWith("Delta-wye generator step-up (line side +30 degrees) " + Voltage.MEDIUM.label() + " delta / " + Voltage.DISTRIBUTION.label() + " wye"),
				when + ", the GSU, its generator straight on its low side, should read generator step-up: " + gsu);
		check(helper, reads(side(gsu, "A ", Voltage.MEDIUM), Voltage.MEDIUM, false) && reads(side(gsu, ", ", Voltage.DISTRIBUTION), Voltage.DISTRIBUTION, true),
				when + ", the GSU should read 4.16 kV L-L and 12.47 kV L-L (L-N): " + gsu);
		check(helper, yard.contains("Delta-wye step-up power transformer (high side +30 degrees) " + Voltage.DISTRIBUTION.label() + " wye / " + Voltage.HIGH.label() + " delta"),
				when + ", the yard, fed through the GSU from its 12.47 kV side, should read step-up: " + yard);
		check(helper, reads(side(yard, "A ", Voltage.DISTRIBUTION), Voltage.DISTRIBUTION, true) && reads(side(yard, ", ", Voltage.HIGH), Voltage.HIGH, false),
				when + ", the yard should read 12.47 kV L-L (L-N) and 138 kV L-L: " + yard);
		check(helper, down.startsWith("Delta-wye step-down (line side +30 degrees) " + Voltage.MEDIUM.label() + " delta / " + Voltage.HIGH.label() + " wye"),
				when + ", the 10 MVA unit off the line should read step-down: " + down);
	}
}
