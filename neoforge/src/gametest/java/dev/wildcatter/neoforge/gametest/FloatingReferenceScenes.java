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
import dev.wildcatter.block.CableBlock;
import dev.wildcatter.block.RectifierBlockEntity;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Voltage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Floating islands' voltage to earth (PhasorSolver's floating-island rule, docs/ELECTRICAL_MODEL.md, Solver; Tim, 2026-12-03). A
 * galvanically floating piece of grid sits where its own earth ties (the leak at every node, a ground, the DC detector) carry no net
 * current, not where round-off puts it:
 * <ul>
 * <li>{@code floating_bus_to_earth}: gsu_backfeed's layout without its relay panel. The bus duct on the GSU's ungrounded 13.8 kV delta
 * reads each phase at line-to-neutral to earth (it read "A 255188120 V" before), and the true line-to-line voltage.</li>
 * <li>{@code ungrounded_delta_ground_fault}: a 10 MVA unit stepping 138 kV down to its ungrounded 4.16 kV delta, a cable and a bare
 * wire of each phase off it (the same length, so the leak at every node leaves the delta balanced). Healthy, each phase reads line-to-neutral to earth; a bare ground conductor against the A wire puts A at earth
 * and B and C at the full line-to-line voltage, and nothing trips (no return path).</li>
 * <li>{@code dc_ground_detector}: a rectifier on an open 16 kA bus rises to 150 V; its detector's 10 kΩ from each pole to earth holds
 * the poles at ±75 V; a ground wire against the - bar is a ground fault on -, and puts + at the full 150 V.</li>
 * </ul>
 */
final class FloatingReferenceScenes {
	private FloatingReferenceScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;
	private static final Pattern PHASES = Pattern.compile("A (\\d+) V [\\d.]+ A, B (\\d+) V [\\d.]+ A, C (\\d+) V [\\d.]+ A, .*A to B (\\d+) V");

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("floating_bus_to_earth", FloatingReferenceScenes::floatingBus);
		scenes.put("ungrounded_delta_ground_fault", FloatingReferenceScenes::deltaGroundFault);
		scenes.put("dc_ground_detector", FloatingReferenceScenes::dcGroundDetector);
		return scenes;
	}

	/** A three-phase cable's readout as {A, B, C to earth, A to B}, or null. */
	private static double[] phases(String text) {
		Matcher m = PHASES.matcher(text);
		return m.find() ? new double[] {Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3)), Double.parseDouble(m.group(4))} : null;
	}

	/** A bare single-conductor 4.16 kV wire of {@code role} (a G one is earth at every piece). */
	private static void mvWire(GameTestHelper helper, int x, int y, int z, Conductor role) {
		helper.getLevel().setBlock(GridSceneKit.abs(helper, x, y, z), WildcatterBlocks.MV_WIRE_HOT.defaultBlockState().setValue(CableBlock.CONDUCTOR, role), 3);
	}

	/** The genset at (6, U, 0), a unit substation backwards to 4.16 kV and a 10 MVA unit up to 138 kV, its riser at x 16. */
	private static void stationTo138(GameTestHelper helper) {
		genset(helper, 6, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 10, U, 0, Direction.SOUTH);   // 480 V in at x 7, 4.16 kV out at x 11
		put(helper, "cable_mv", 11, U, 0);
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 12, U, 0, Direction.EAST);   // x 12-15, a step-up
		for (int h = 0; h <= 4; h++) {
			put(helper, "cable_hv", 16, U + h, 0);
		}
	}

	// ---- floating_bus_to_earth ----------------------------------------------------------------------------------------------------------
	static void floatingBus(GameTestHelper helper) {
		String scene = "floating_bus_to_earth";
		floor(helper, -2, -6, 36, 6);
		stationTo138(helper);
		for (int x = 17; x <= 23; x++) {
			put(helper, "cable_hv", x, U, 0);
		}
		for (int h = 0; h <= 4; h++) {
			put(helper, "cable_hv", 24, U + h, 0);                              // to the GSU's bushings
		}
		place(helper, WildcatterBlocks.GSU_25, 28, U, 0, Direction.WEST);      // x 25-28, z -2..2, its 13.8 kV delta east
		for (int x = 29; x <= 32; x++) {
			put(helper, "bus_duct_gen", x, U, 0);
		}
		start(helper, 6, U, 0, () -> helper.runAfterDelay(40, () -> {
			String bus = read(helper, 32, U, 0);
			log(scene, "bus | " + bus + " | GSU " + read(helper, 28, U, 0));
			double[] v = phases(bus);
			double lineToLine = Voltage.GENERATOR.lineToLine();
			double toEarth = Voltage.GENERATOR.nominal();
			check(helper, v != null, "the bus duct should read its three phases: " + bus);
			for (int k = 0; k < 3; k++) {
				check(helper, near(v[k], toEarth, 0.03), "each phase of the floating delta should sit at about " + Math.round(toEarth) + " V to earth: " + bus);
			}
			check(helper, near(v[3], lineToLine, 0.03), "A to B should be the delta's " + Math.round(lineToLine) + " V: " + bus);
			log(scene, "ok");
			helper.succeed();
		}));
	}

	// ---- ungrounded_delta_ground_fault --------------------------------------------------------------------------------------------------
	static void deltaGroundFault(GameTestHelper helper) {
		String scene = "ungrounded_delta_ground_fault";
		floor(helper, -2, -7, 34, 7);
		stationTo138(helper);
		for (int x = 17; x <= 19; x++) {
			put(helper, "cable_hv", x, U, 0);
		}
		for (int h = 0; h <= 4; h++) {
			put(helper, "cable_hv", 20, U + h, 0);
		}
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 24, U, 0, Direction.WEST);   // down to 4.16 kV, x 21-24, its delta out at x 25
		for (int x = 25; x <= 27; x++) {
			put(helper, "cable_mv", x, U, 0);
		}
		for (int i = 1; i <= 4; i++) {
			// a bare wire of each phase off the cable, the same length, none touching another: the delta's leak to earth stays balanced
			mvWire(helper, 27 + i, U, 0, Conductor.A);
			mvWire(helper, 26, U, -i, Conductor.B);
			mvWire(helper, 26, U, i, Conductor.C);
		}
		start(helper, 6, U, 0, () -> helper.runAfterDelay(40, () -> {
			String healthy = read(helper, 26, U, 0);
			double lineToLine = Voltage.MEDIUM.lineToLine();
			double toEarth = Voltage.MEDIUM.nominal();
			double[] v = phases(healthy);
			log(scene, "healthy | " + healthy + " | wire " + read(helper, 30, U, 0));
			check(helper, v != null, "the cable should read its three phases: " + healthy);
			for (int k = 0; k < 3; k++) {
				check(helper, near(v[k], toEarth, 0.03), "healthy, each phase of the ungrounded delta should sit at about " + Math.round(toEarth) + " V to earth: " + healthy);
			}
			// the bare green conductor beside the bare A wire: phase A to earth
			mvWire(helper, 30, U, 1, Conductor.G);
			helper.runAfterDelay(20, () -> {
				String fault = read(helper, 26, U, 0);
				double[] f = phases(fault);
				log(scene, "A to earth | " + fault + " | wire " + read(helper, 30, U, 0) + " | down unit " + read(helper, 24, U, 0) + " | " + read(helper, 6, U, 0));
				check(helper, f != null, "the cable should read its three phases: " + fault);
				check(helper, f[0] < toEarth * 0.05, "phase A should be at earth: " + fault);
				check(helper, near(f[1], lineToLine, 0.03) && near(f[2], lineToLine, 0.03), "B and C should rise to the full " + Math.round(lineToLine) + " V to earth: " + fault);
				check(helper, near(f[3], lineToLine, 0.03), "the line-to-line voltage should not change: " + fault);
				check(helper, read(helper, 6, U, 0).contains("breaker CLOSED"), "one ground on an ungrounded system has no return path: nothing trips: " + read(helper, 6, U, 0));
				log(scene, "ok");
				helper.succeed();
			});
		}));
	}

	// ---- dc_ground_detector -------------------------------------------------------------------------------------------------------------
	static void dcGroundDetector(GameTestHelper helper) {
		String scene = "dc_ground_detector";
		floor(helper, -2, -6, 32, 8);
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 14, U, 0, Direction.SOUTH);   // 4.16 kV out at x 15
		for (int x = 15; x <= 17; x++) {
			put(helper, "cable_mv", x, U, 0);
		}
		place(helper, WildcatterBlocks.RECTIFIER, 18, U, 0, NORTH);   // x 18-20, z 0-3, its box west at x 17, + and - east at z 2
		for (int x = 21; x <= 28; x++) {
			put(helper, "dc_bus_16k", x, U + 2, 2);   // +
			put(helper, "dc_bus_16k", x, U, 2);       // -
		}
		RectifierBlockEntity rectifier = entity(helper, 18, U, 0, RectifierBlockEntity.class);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(300, () -> {   // open, it rises at 15 V/s to its 150 V
			String healthy = read(helper, 18, U, 0);
			double line = rectifier.dc().volts();
			double plus = rectifier.dc().plusToEarth();
			double minus = rectifier.dc().minusToEarth();
			log(scene, "healthy | " + healthy + " | + bar " + read(helper, 24, U + 2, 2) + " | - bar " + read(helper, 24, U, 2) + String.format(" | + %.3f V, - %.3f V", plus, minus));
			check(helper, line > 140 && healthy.contains("ground OK"), "open, the rectifier should stand near 150 V, ground OK: " + healthy);
			check(helper, Math.abs(plus - line / 2) < line * 0.01 && Math.abs(minus + line / 2) < line * 0.01,
					"the detector's two 10 kΩ should hold the poles at ±" + Math.round(line / 2) + " V: + " + plus + ", - " + minus);
			check(helper, read(helper, 24, U + 2, 2).contains(String.format("%+.0f V to ground", plus)), "the + bar should read the + pole: " + read(helper, 24, U + 2, 2));
			put(helper, "ground_wire", 24, U, 3);   // against the - bar
			helper.runAfterDelay(40, () -> {
				String fault = read(helper, 18, U, 0);
				double faultPlus = rectifier.dc().plusToEarth();
				double faultLine = rectifier.dc().volts();
				log(scene, "- grounded | " + fault + " | + bar " + read(helper, 24, U + 2, 2) + " | - bar " + read(helper, 24, U, 2));
				check(helper, fault.contains("GROUND FAULT on -") && !fault.contains("TRIPPED"), "the detector should name the - pole and alarm only: " + fault);
				check(helper, Math.abs(faultPlus - faultLine) < faultLine * 0.01, "with - at earth, + should be at the full " + Math.round(faultLine) + " V: " + faultPlus);
				log(scene, "ok");
				helper.succeed();
			});
		}));
	}
}
