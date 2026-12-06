package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.Tuning;
import dev.wildcatter.block.MultiCableBlockEntity;
import dev.wildcatter.energy.ConductorSize;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * A sustained overload still burns cable on the 120 s rule (docs/phase4-conductors.md, "Short-circuit withstand"; 2026-12-06). A 500 kW
 * diesel set feeds six 15 kW three-phase heaters through 10 AWG cable (30 A): about 108 A, 3.6 x its ampacity. That is under a motor's
 * locked-rotor multiple, so it is an overload, not a fault, and the first cell burns open in the time WireHeat gives from cold (about
 * 18 s), not on its short-circuit withstand.
 */
final class CableHeatScenes {
	private CableHeatScenes() {
	}

	private static final int U = 2;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("cable_overload_still_burns", CableHeatScenes::overload);
		return scenes;
	}

	static void overload(GameTestHelper helper) {
		String scene = "cable_overload_still_burns";
		floor(helper, -8, -6, 16, 8);
		genset(helper, 0, U, 0);
		for (int x = 1; x <= 7; x++) {
			put(helper, "cable_industrial", x, U, 0);
			if (helper.getLevel().getBlockEntity(abs(helper, x, U, 0)) instanceof MultiCableBlockEntity cable) {
				cable.setSize(ConductorSize.AWG_10);
			}
		}
		for (int x = 2; x <= 7; x++) {
			put(helper, "three_phase_heater", x, U, 1);
		}
		start(helper, 0, U, 0, () -> {
			long t0 = helper.getLevel().getGameTime();
			String first = read(helper, 1, U, 0);
			Matcher m = Pattern.compile("A [\\d.]+ V ([\\d.]+) A").matcher(first);
			double amps = m.find() ? Double.parseDouble(m.group(1)) : Double.NaN;
			double ratio = amps / ConductorSize.AWG_10.amps();
			double expected = -Tuning.WIRE_HEAT_SECONDS * Math.log(1 - Tuning.WIRE_BURN_RISE / (ratio * ratio));   // from cold
			log(scene, String.format("loaded | %.1f A, %.2f x its ampacity: WireHeat burns it in %.1f s from cold | %s", amps, ratio, expected, first));
			check(helper, ratio > 1.5 && ratio < Tuning.MOTOR_LOCKED_ROTOR_MULTIPLE, "the cable should be overloaded, under the fault split: " + first);
			watch(helper, t0, amps, expected, new String[] {""});
		});
	}

	/** Every 10 ticks, one callback at a time, until the first cell is gone or a minute has passed. */
	private static void watch(GameTestHelper helper, long t0, double amps, double expected, String[] last) {
		String scene = "cable_overload_still_burns";
		double seconds = (helper.getLevel().getGameTime() - t0) / 20.0;
		boolean gone = !(helper.getLevel().getBlockEntity(abs(helper, 1, U, 0)) instanceof MultiCableBlockEntity);
		if (gone) {
			log(scene, String.format("burned open after %.1f s (WireHeat %.1f s from cold); just before: %s", seconds, expected, last[0]));
			check(helper, last[0].contains("HEATING") && !last[0].contains("SHORT-CIRCUIT"), "it should heat on the overload rule: " + last[0]);
			check(helper, Math.abs(seconds - expected) < 0.25 * expected + 1, String.format("it should burn in about %.1f s, not %.1f s", expected, seconds));
			log(scene, "ok");
			helper.succeed();
			return;
		}
		if (seconds > 60) {
			check(helper, false, "the overloaded cable should have burned within a minute: " + last[0]);
		}
		last[0] = read(helper, 1, U, 0);
		helper.runAfterDelay(10, () -> watch(helper, t0, amps, expected, last));
	}
}
