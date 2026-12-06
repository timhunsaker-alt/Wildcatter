package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.InsulatorBlock;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.item.SpoolItem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * NeoForge server scenes of the crossarm fix (2026-12-05): the three pins of one 40 ft pole's crossarm assembly (two on the arm, one on
 * the pole-top pin) stand in neighbouring cells but about 1 m apart, so they never short each other; bare pins of different poles that
 * touch still do.
 * <ul>
 * <li>{@code crossarm_three_phase_line}: a 500 kW set, a 480 V pad-mount run backward to 12.47 kV, insulated cable up the first pole
 * past its three pins (A, B, C), three bare spans of 30 m to the second pole, cable down to a pad-mount back to 480 V and a three-phase
 * heater: the heater runs on full line-to-line voltage.</li>
 * <li>{@code crossarm_neighbours_still_short}: the same line, and a third pole 3 m short of the second, its arm's east pin touching the
 * second pole's west pin (A). Strung as a C tap from the first pole, it is bare C against bare A: the line shorts and the heater
 * stops.</li>
 * </ul>
 */
final class CrossarmScenes {
	private CrossarmScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;
	private static final Conductor[] PHASES = {Conductor.A, Conductor.B, Conductor.C};
	/** The line's two poles. */
	private static final int P1 = 16, P2 = 46;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("crossarm_three_phase_line", CrossarmScenes::threePhaseLine);
		scenes.put("crossarm_neighbours_still_short", CrossarmScenes::neighboursStillShort);
		return scenes;
	}

	/** A 40 ft pole at (x, U, 0) with its arm across the line (along x) and three pins: A west, B on the pole top, C east. */
	static void pole(GameTestHelper helper, int x) {
		place(helper, WildcatterBlocks.WOOD_POLE_40, x, U, 0, NORTH);
		place(helper, WildcatterBlocks.CROSSARM_DIST, x - 1, U + 9, 0, NORTH);
		for (int k = 0; k < 3; k++) {
			InsulatorBlock ins = (InsulatorBlock) WildcatterBlocks.INSULATOR_DIST;
			InsulatorBlock.Mount mount = ins.mountAt(helper.getLevel(), GridSceneKit.abs(helper, x - 1 + k, U + 10, 0));
			check(helper, mount == (k == 1 ? InsulatorBlock.Mount.POLE_TOP : InsulatorBlock.Mount.ARM), "pin " + k + " of the pole at " + x + " should be on the "
					+ (k == 1 ? "pole top" : "arm") + ": " + mount);
			helper.getLevel().setBlock(GridSceneKit.abs(helper, x - 1 + k, U + 10, 0),
					ins.defaultBlockState().setValue(InsulatorBlock.MOUNT, mount).setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, PHASES[k]), 3);
		}
	}

	/** Insulated 12.47 kV cable up the south side (z 1) of the pole at x, from its foot, and along its top past the three pins. */
	static void riser(GameTestHelper helper, int x) {
		for (int y = U; y <= U + 10; y++) {
			put(helper, "cable_dist", x, y, 1);
		}
		put(helper, "cable_dist", x - 1, U + 10, 1);
		put(helper, "cable_dist", x + 1, U + 10, 1);
	}

	/**
	 * The line: the set at (10, U, 0), the pad-mount run backward at x 11-12 (12.47 kV out at x 13), cable along z 1 to the first pole's
	 * riser, spans to the second pole, its riser down, cable east to a pad-mount at x 50-51 (z 1) back to 480 V and a three-phase heater at
	 * x 53.
	 */
	static void line(GameTestHelper helper) {
		floor(helper, -2, -6, 58, 6);
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.PADMOUNT_480, 11, U, 0, Direction.EAST.getCounterClockWise());
		put(helper, "cable_dist", 13, U, 0);
		for (int x = 13; x < P1; x++) {
			put(helper, "cable_dist", x, U, 1);
		}
		for (int x : new int[] {P1, P2}) {
			pole(helper, x);
			riser(helper, x);
		}
		for (int k = 0; k < 3; k++) {
			SpoolItem.Result span = SpoolItem.connect(helper.getLevel(), GridSceneKit.abs(helper, P1 - 1 + k, U + 10, 0), GridSceneKit.abs(helper, P2 - 1 + k, U + 10, 0),
					Voltage.DISTRIBUTION, false, 1024);
			check(helper, span.ok(), "the 30 m span on " + PHASES[k] + " should string: " + span);
		}
		for (int x = P2 + 1; x <= 49; x++) {
			put(helper, "cable_dist", x, U, 1);
		}
		place(helper, WildcatterBlocks.PADMOUNT_480, 51, U, 1, Direction.EAST.getClockWise());
		put(helper, "cable_industrial", 52, U, 1);
		put(helper, "three_phase_heater", 53, U, 1);
	}

	static boolean fullVoltage(String heater) {
		return heater.contains("running") && heater.matches(".*A-B 4[5-9]\\d V, B-C 4[5-9]\\d V, C-A 4[5-9]\\d V.*");
	}

	// ---- crossarm_three_phase_line ----------------------------------------------------------------------------------------------------
	static void threePhaseLine(GameTestHelper helper) {
		line(helper);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			String heater = read(helper, 53, U, 1);
			String far = read(helper, P2, U + 10, 1);
			log("crossarm_three_phase_line", heater + " | far cable " + far + " | pin A " + read(helper, P2 - 1, U + 10, 0) + " | set " + read(helper, 10, U, 0));
			check(helper, far.matches(".*A to B 1[23]\\d{3} V.*"), "the line's far end should carry 12.47 kV line to line: " + far);
			check(helper, fullVoltage(heater), "the heater past the crossarm line should run on 480 V between each pair of phases: " + heater + " | far cable " + far);
			log("crossarm_three_phase_line", "ok");
			helper.succeed();
		}));
	}

	// ---- crossarm_neighbours_still_short ----------------------------------------------------------------------------------------------
	static void neighboursStillShort(GameTestHelper helper) {
		line(helper);
		int p3 = P2 - 3;   // its arm's pins at x 42 (A), 43 (B), 44 (C): its C touches the second pole's A at x 45
		pole(helper, p3);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			String before = read(helper, 53, U, 1);
			log("crossarm_neighbours_still_short", "before | " + before);
			check(helper, fullVoltage(before), "with the third pole's pins unstrung (not bare line) the heater should run: " + before);
			// a C tap from the first pole to the third: its east pin is now bare C, touching the second pole's bare A
			SpoolItem.Result tap = SpoolItem.connect(helper.getLevel(), GridSceneKit.abs(helper, P1 + 1, U + 10, 0), GridSceneKit.abs(helper, p3 + 1, U + 10, 0),
					Voltage.DISTRIBUTION, false, 1024);
			check(helper, tap.ok(), "the C tap should string: " + tap);
			helper.runAfterDelay(40, () -> {
				String after = read(helper, 53, U, 1);
				String set = read(helper, 10, U, 0);
				log("crossarm_neighbours_still_short", "shorted | " + after + " | pin " + read(helper, p3 + 1, U + 10, 0) + " | set " + set);
				check(helper, !fullVoltage(after), "bare C on one pole's arm touching bare A on the next pole's arm should short the line: " + after);
				log("crossarm_neighbours_still_short", "ok");
				helper.succeed();
			});
		}));
	}
}
