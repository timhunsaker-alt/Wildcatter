package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.entity;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.BreakerBlockEntity;
import dev.wildcatter.block.FlareStackBlock;
import dev.wildcatter.block.FlareStackBlockEntity;
import dev.wildcatter.block.FloodlightBlock;
import dev.wildcatter.block.FloodlightBlockEntity;
import dev.wildcatter.block.SeparatorBlockEntity;
import dev.wildcatter.block.TransformerBlock;
import dev.wildcatter.energy.ElectricalStandard;
import dev.wildcatter.energy.Voltage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;

/**
 * The floodlight (docs/yard-light.md) and the flare's light (docs/yard-light-and-flare-light-plan.md; Tim, 2026-12-15).
 * <ul>
 * <li>{@code floodlight_photocontrol} (a batch of its own: it sets the clock): F1 on a pole, on the 120/240 V secondary of the street
 * light's scene (a 500 kW set, a 480 V pad-mount run backward, the feeder's 12.47 kV breaker, a 25 kVA pole transformer); F2 on the
 * floor beside a second set's 480 V three-phase cable (one phase and the neutral: 277 V); F3 on the floor touching both, the
 * secondary's hot and neutral and the cable's end. Off at noon; at night each lit at 187 W at its tier's line-to-neutral voltage, F3
 * on the 277 V side with the 120 V still across its other pair (the two systems never joined); the feeder's breaker opened, F1 goes
 * dark and F3 stays lit.</li>
 * <li>{@code floodlight_iec} (a batch of its own: it sets the world's standard): F2's set-up on an IEC world, 230 V, 187 W.</li>
 * <li>{@code floodlight_mounts}: on a pole's side it drops when the pole goes; on a block's side when that block goes; on a floor it
 * stays when a block beside it goes; with nothing to hold it, it cannot be placed.</li>
 * <li>{@code flare_light}: a separator's gas above three quarters to a flare stack: burning, its tip cell is LIT and gives 15 and lights
 * the cell above it; the gas stopped, the light goes with the flame; only the tip carries the light.</li>
 * </ul>
 */
final class FloodlightScenes {
	private FloodlightScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;
	private static final int[] POLE = {21, U, -1}, UNIT = {21, U, 0}, BREAKER = {15, U, -1};
	private static final int[] F1 = {22, U + 2, -1}, F2 = {17, U, 11}, F3 = {24, U, 0};
	private static final int SET2_Z = 10;

	/** Scenes in the plain grid batch. */
	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("floodlight_mounts", FloodlightScenes::mounts);
		scenes.put("flare_light", FloodlightScenes::flareLight);
		return scenes;
	}

	/** Scenes each in a batch of their own (the clock, the standard). */
	static Map<String, Consumer<GameTestHelper>> ownBatch() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("floodlight_photocontrol", FloodlightScenes::photocontrol);
		scenes.put("floodlight_iec", FloodlightScenes::iec);
		return scenes;
	}

	private static final Pattern READ = Pattern.compile("Floodlight (\\d+) W, (\\d+) V(?: \\((.+) tier\\))?, photocontrol: (dark|daylight), (ON|OFF).*");

	private static FloodlightBlockEntity light(GameTestHelper helper, int[] at) {
		return entity(helper, at[0], at[1], at[2], FloodlightBlockEntity.class);
	}

	private static boolean lit(GameTestHelper helper, int[] at) {
		BlockState s = helper.getLevel().getBlockState(abs(helper, at[0], at[1], at[2]));
		return s.hasProperty(FloodlightBlock.LIT) && s.getValue(FloodlightBlock.LIT);
	}

	private static String readout(GameTestHelper helper, int[] at) {
		return read(helper, at[0], at[1], at[2]);
	}

	private static void floodlight(GameTestHelper helper, int[] at, AttachFace face, Direction facing) {
		helper.getLevel().setBlock(abs(helper, at[0], at[1], at[2]), WildcatterBlocks.FLOODLIGHT.defaultBlockState()
				.setValue(FloodlightBlock.FACE, face).setValue(FloodlightBlock.FACING, facing), 3);
	}

	private static boolean near(double got, double want) {
		return Math.abs(got - want) <= want * 0.05;
	}

	/** The 480 V set at (10, U, z) and three-phase cable from its terminal east along z to x 25, then north along x 25 to z 0. */
	private static void secondSet(GameTestHelper helper, int z, boolean toF3) {
		genset(helper, 10, U, z);
		for (int x = 11; x <= (toF3 ? 25 : 16); x++) {
			put(helper, "cable_industrial", x, U, z);
		}
		if (toF3) {
			for (int k = z - 1; k >= 0; k--) {
				put(helper, "cable_industrial", 25, U, k);
			}
		}
	}

	// ---- floodlight_photocontrol ------------------------------------------------------------------------------------------------
	static void photocontrol(GameTestHelper helper) {
		String scene = "floodlight_photocontrol";
		ServerLevel level = helper.getLevel();
		long clockBefore = level.getDefaultClockTime();
		floor(helper, -6, -6, 30, 18);
		// the 120/240 V secondary, as the street light's scene
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.PADMOUNT_480, 11, U, 0, NORTH);   // run backward: 12.47 kV out at x 13
		for (int x = 13; x <= 14; x++) {
			put(helper, "cable_dist", x, U, 0);
		}
		place(helper, WildcatterBlocks.DIST_BREAKER_3P, BREAKER[0], BREAKER[1], BREAKER[2], NORTH);
		put(helper, "cable_dist", 17, U, 0);
		for (int x = 18; x <= 20; x++) {
			put(helper, "dist_wire_hot", x, U, 0);
		}
		place(helper, WildcatterBlocks.WOOD_POLE_30, POLE[0], POLE[1], POLE[2], NORTH);
		level.setBlock(abs(helper, UNIT[0], UNIT[1], UNIT[2]), WildcatterBlocks.POLE_TRANSFORMER.defaultBlockState().setValue(TransformerBlock.FACING, Direction.WEST), 3);
		for (int y = U; y <= U + 2; y++) {
			put(helper, "wool_wire_hot", 22, y, 0);   // leg A off the unit's back, up to F1's south face
		}
		int[][] neutral = {{21, U - 1, 0}, {22, U - 1, 0}, {23, U - 1, 0}, {23, U, 0}, {23, U + 1, 0}, {23, U + 2, 0}, {23, U + 2, -1}};
		for (int[] c : neutral) {
			put(helper, "wool_wire_neutral", c[0], c[1], c[2]);   // the neutral round to F1's east face, past F3's west face
		}
		for (int[] c : new int[][] {{22, U, 1}, {23, U, 1}, {24, U, 1}}) {
			put(helper, "wool_wire_hot", c[0], c[1], c[2]);   // leg A on to F3's south face
		}
		floodlight(helper, F1, AttachFace.WALL, Direction.EAST);   // on the pole (west of it), aiming east
		// the 277 V side: a second set's cable past F2's north face and on to F3's east face
		secondSet(helper, SET2_Z, true);
		helper.getLevel().setBlock(abs(helper, F2[0], F2[1] - 1, F2[2]), Blocks.STONE.defaultBlockState(), 3);
		floodlight(helper, F2, AttachFace.FLOOR, Direction.SOUTH);
		helper.getLevel().setBlock(abs(helper, F3[0], F3[1] - 1, F3[2]), Blocks.STONE.defaultBlockState(), 3);
		floodlight(helper, F3, AttachFace.FLOOR, Direction.NORTH);
		double low = Voltage.LOW.nominal(), ind = Voltage.INDUSTRIAL.nominal();
		StreetLightScenes.timeOfDay(level, 6_000);   // noon
		start(helper, 10, U, 0, () -> start(helper, 10, U, SET2_Z, () -> helper.runAfterDelay(80, () -> {
			String n1 = readout(helper, F1), n2 = readout(helper, F2), n3 = readout(helper, F3);
			log(scene, "noon | F1 " + n1 + " | F2 " + n2 + " | F3 " + n3);
			for (String r : List.of(n1, n2, n3)) {
				Matcher m = READ.matcher(r);
				check(helper, m.matches() && m.group(4).equals("daylight") && m.group(5).equals("OFF") && m.group(1).equals("0"), "at noon a floodlight should be off, drawing nothing: " + r);
			}
			check(helper, !lit(helper, F1) && !lit(helper, F2) && !lit(helper, F3), "no floodlight should be lit at noon");
			check(helper, near(light(helper, F1).volts(false), low), "at noon F1 should read the standard's " + Voltage.LOW.label() + ": " + n1);
			check(helper, near(light(helper, F2).volts(true), ind), "at noon F2 should read the " + Voltage.INDUSTRIAL.label() + " system's line to neutral: " + n2);
			check(helper, near(light(helper, F3).volts(true), ind) && near(light(helper, F3).volts(false), low), "F3 should read both systems apart: " + n3);
			StreetLightScenes.timeOfDay(level, 18_000);   // midnight
			helper.runAfterDelay(100, () -> {
				String m1 = readout(helper, F1), m2 = readout(helper, F2), m3 = readout(helper, F3);
				int emission = level.getBlockState(abs(helper, F1[0], F1[1], F1[2])).getLightEmission();
				log(scene, "night | F1 " + m1 + " | F2 " + m2 + " | F3 " + m3 + " | light " + emission + " | unit " + read(helper, UNIT[0], UNIT[1], UNIT[2]));
				check(helper, lit(helper, F1) && lit(helper, F2) && lit(helper, F3) && emission == 15, "at night every floodlight should be on, light 15: " + m1 + " | " + m2 + " | " + m3);
				for (int[] at : new int[][] {F1, F2, F3}) {
					check(helper, Math.abs(light(helper, at).watts() - Tuning.FLOODLIGHT_WATTS) <= 2.0, "each floodlight should draw 187 W: " + readout(helper, at));
				}
				check(helper, light(helper, F1).tier() == Voltage.LOW && near(light(helper, F1).volts(), low), "F1 should run on the " + Voltage.LOW.label() + " secondary: " + m1);
				check(helper, light(helper, F2).tier() == Voltage.INDUSTRIAL && near(light(helper, F2).volts(), ind), "F2 should run on the " + Voltage.INDUSTRIAL.label() + " system's phase to neutral: " + m2);
				check(helper, light(helper, F3).tier() == Voltage.INDUSTRIAL && near(light(helper, F3).volts(), ind) && near(light(helper, F3).volts(false), low),
						"F3 should run on the " + Voltage.INDUSTRIAL.label() + " side, the two systems kept apart: " + m3 + " (low pair " + light(helper, F3).volts(false) + " V)");
				check(helper, m3.contains("(" + Voltage.INDUSTRIAL.label() + " tier)"), "F3's readout should say which system it runs on: " + m3);
				entity(helper, BREAKER[0], BREAKER[1], BREAKER[2], BreakerBlockEntity.class).tripByRelay("test: the feeder opened");
				dev.wildcatter.circuit.CircuitManager.markDirty(level);
				helper.runAfterDelay(60, () -> {
					String o1 = readout(helper, F1), o3 = readout(helper, F3);
					log(scene, "breaker open | F1 " + o1 + " | F3 " + o3);
					check(helper, !lit(helper, F1) && o1.contains("photocontrol: dark, OFF") && light(helper, F1).volts() < 1.0 && light(helper, F1).watts() < 0.5,
							"with the feeder's breaker open F1 should be dark: " + o1);
					check(helper, lit(helper, F3) && light(helper, F3).volts(false) < 1.0 && Math.abs(light(helper, F3).watts() - Tuning.FLOODLIGHT_WATTS) <= 2.0,
							"F3 should stay lit on the " + Voltage.INDUSTRIAL.label() + " side: " + o3);
					StreetLightScenes.setClock(level, clockBefore + 900);
					log(scene, "ok | " + m1 + " | " + m2 + " | " + m3 + " | " + o3);
					helper.succeed();
				});
			});
		})));
	}

	// ---- floodlight_iec ---------------------------------------------------------------------------------------------------------
	static void iec(GameTestHelper helper) {
		String scene = "floodlight_iec";
		ServerLevel level = helper.getLevel();
		long clockBefore = level.getDefaultClockTime();
		ElectricalStandard before = ElectricalStandard.active();
		ElectricalStandard.setActive(ElectricalStandard.IEC);
		floor(helper, -6, -6, 20, 14);
		secondSet(helper, 0, false);
		int[] f = {17, U, 1};
		helper.getLevel().setBlock(abs(helper, f[0], f[1] - 1, f[2]), Blocks.STONE.defaultBlockState(), 3);
		put(helper, "cable_industrial", 17, U, 0);   // the cable's end beside the light
		floodlight(helper, f, AttachFace.FLOOR, Direction.SOUTH);
		StreetLightScenes.timeOfDay(level, 18_000);
		double ind = Voltage.INDUSTRIAL.nominal();
		start(helper, 10, U, 0, () -> helper.runAfterDelay(100, () -> {
			String r = readout(helper, f);
			log(scene, "night | " + r + " | standard " + ElectricalStandard.active());
			boolean ok = lit(helper, f) && light(helper, f).tier() == Voltage.INDUSTRIAL && near(light(helper, f).volts(), ind)
					&& Math.abs(light(helper, f).watts() - Tuning.FLOODLIGHT_WATTS) <= 2.0 && r.contains("(" + Voltage.INDUSTRIAL.label() + " tier)");
			String label = Voltage.INDUSTRIAL.label();
			ElectricalStandard.setActive(before);
			StreetLightScenes.setClock(level, clockBefore + 600);
			check(helper, ok, "on an IEC world the floodlight should run at 187 W on the " + label + " system's phase to neutral (" + Math.round(ind) + " V): " + r);
			log(scene, "ok | " + r);
			helper.succeed();
		}));
	}

	// ---- floodlight_mounts ------------------------------------------------------------------------------------------------------
	private static int items(GameTestHelper helper, int[] at) {
		int n = 0;
		for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs(helper, at[0], at[1], at[2])).inflate(4))) {
			if (e.getItem().is(WildcatterBlocks.FLOODLIGHT.asItem())) {
				n += e.getItem().getCount();
			}
		}
		return n;
	}

	static void mounts(GameTestHelper helper) {
		String scene = "floodlight_mounts";
		ServerLevel level = helper.getLevel();
		floor(helper, -2, -4, 24, 4);
		int[] onPole = {3, U + 2, 0}, onWall = {10, U + 1, 0}, onFloor = {17, 1, 0};
		place(helper, WildcatterBlocks.WOOD_POLE_30, 2, U, 0, NORTH);
		floodlight(helper, onPole, AttachFace.WALL, Direction.EAST);
		helper.getLevel().setBlock(abs(helper, 9, U + 1, 0), Blocks.STONE.defaultBlockState(), 3);
		floodlight(helper, onWall, AttachFace.WALL, Direction.EAST);
		floodlight(helper, onFloor, AttachFace.FLOOR, Direction.NORTH);
		helper.getLevel().setBlock(abs(helper, 18, 1, 0), Blocks.STONE.defaultBlockState(), 3);   // a block beside the floor one
		BlockState loose = WildcatterBlocks.FLOODLIGHT.defaultBlockState().setValue(FloodlightBlock.FACE, AttachFace.WALL).setValue(FloodlightBlock.FACING, Direction.EAST);
		boolean heldInAir = FloodlightBlock.held(level, abs(helper, 3, U + 2, 3), loose);
		boolean heldOnPole = FloodlightBlock.held(level, abs(helper, onPole[0], onPole[1], onPole[2]), level.getBlockState(abs(helper, onPole[0], onPole[1], onPole[2])));
		helper.runAfterDelay(20, () -> {
			check(helper, !heldInAir && heldOnPole, "a floodlight should need a pole or a sturdy face to hold it: air " + heldInAir + ", pole " + heldOnPole);
			level.destroyBlock(abs(helper, 2, U + 2, 0), true);          // the pole goes
			level.destroyBlock(abs(helper, 9, U + 1, 0), false);         // the wall block goes
			level.destroyBlock(abs(helper, 18, 1, 0), false);            // the block beside the floor one goes
			helper.runAfterDelay(20, () -> {
				boolean poleGone = level.getBlockState(abs(helper, onPole[0], onPole[1], onPole[2])).isAir();
				boolean wallGone = level.getBlockState(abs(helper, onWall[0], onWall[1], onWall[2])).isAir();
				boolean floorStays = level.getBlockState(abs(helper, onFloor[0], onFloor[1], onFloor[2])).is(WildcatterBlocks.FLOODLIGHT);
				int a = items(helper, onPole), b = items(helper, onWall);
				log(scene, "pole gone " + poleGone + " (" + a + " item) | wall gone " + wallGone + " (" + b + " item) | floor stays " + floorStays);
				check(helper, poleGone && a == 1, "the floodlight on the pole should come down with it as one item: " + poleGone + ", " + a);
				check(helper, wallGone && b == 1, "the floodlight on the wall should come down with its block as one item: " + wallGone + ", " + b);
				check(helper, floorStays, "the floodlight on the floor should stay when a block beside it goes");
				log(scene, "ok");
				helper.succeed();
			});
		});
	}

	// ---- flare_light ------------------------------------------------------------------------------------------------------------
	static void flareLight(GameTestHelper helper) {
		String scene = "flare_light";
		ServerLevel level = helper.getLevel();
		floor(helper, -2, -2, 6, 10);
		place(helper, WildcatterBlocks.SEPARATOR, 0, U, 0, NORTH);   // x 0-1, z 0-3; its gas nozzle on top of the back cells
		for (int[] c : new int[][] {{0, U + 2, 3}, {0, U + 2, 4}, {0, U + 2, 5}, {0, U + 1, 5}, {0, U, 5}}) {
			put(helper, "gas_line", c[0], c[1], c[2]);
		}
		place(helper, WildcatterBlocks.FLARE_STACK, 0, U, 6, NORTH);   // its bottom cell's north face on the line
		SeparatorBlockEntity sep = entity(helper, 0, U, 0, SeparatorBlockEntity.class);
		FlareStackBlockEntity flare = entity(helper, 0, U, 6, FlareStackBlockEntity.class);
		BlockPos tip = flare.tip();
		boolean[] feeding = {true};
		for (int t = 10; t <= 200; t += 4) {
			helper.runAfterDelay(t, () -> {
				if (feeding[0]) {
					sep.testGas(Tuning.SEPARATOR_GAS_HOLD);   // its gas side full: the back-pressure valve to the flare open
				}
			});
		}
		helper.runAfterDelay(160, () -> {
			BlockState tipState = level.getBlockState(tip);
			int block = level.getBrightness(LightLayer.BLOCK, tip.above());
			String r = read(helper, 0, U, 6);
			log(scene, "burning | " + r + " | tip " + tipState + " | emission " + tipState.getLightEmission() + " | block light above the tip " + block);
			check(helper, flare.burning(), "the flare should burn the separator's excess gas: " + r);
			check(helper, tipState.getBlock() instanceof FlareStackBlock && tipState.getValue(FlareStackBlock.LIT) && tipState.getLightEmission() == Tuning.FLARE_LIGHT,
					"its tip cell should be lit, light " + Tuning.FLARE_LIGHT + ": " + tipState);
			check(helper, block >= Tuning.FLARE_LIGHT - 1, "the cell above the tip should be lit by it: " + block);
			for (int y = 0; y < FlareStackBlockEntity.TIP; y++) {
				BlockState s = level.getBlockState(abs(helper, 0, U + y, 6));
				check(helper, !s.getValue(FlareStackBlock.LIT) && s.getLightEmission() == 0, "only the tip should carry the light: cell " + y + " " + s);
			}
			check(helper, !level.getBlockState(abs(helper, 0, U, 0)).hasProperty(FlareStackBlock.LIT), "the separator's states should not have the flare's light");
			feeding[0] = false;
			helper.runAfterDelay(120, () -> {
				BlockState after = level.getBlockState(tip);
				String r2 = read(helper, 0, U, 6);
				log(scene, "gas stopped | " + r2 + " | tip " + after);
				check(helper, !flare.burning() && !after.getValue(FlareStackBlock.LIT) && after.getLightEmission() == 0, "with the gas stopped the flame and its light should go: " + r2 + ", " + after);
				log(scene, "ok | " + r);
				helper.succeed();
			});
		});
	}
}
