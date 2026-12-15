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
import dev.wildcatter.block.StreetLightBlock;
import dev.wildcatter.block.StreetLightBlockEntity;
import dev.wildcatter.block.TransformerBlock;
import dev.wildcatter.energy.Voltage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The street light (docs/street-light.md; Tim, 2026-12-15), {@code street_light_photocontrol}: the 12.47 kV supply (a 500 kW set, a 480 V
 * pad-mount run backward), cable through the feeder's three-pole 12.47 kV breaker to a 25 kVA pole transformer hung on a 30 ft pole, and
 * a street light hung on the same pole fed from the 120/240 V secondary: leg A off the unit's back, the neutral off its bottom. At noon
 * it is off (photocontrol: daylight) with the standard's LOW voltage across it; at night (DECIDED S1 (a)) it is on, light 15, drawing 93
 * W at that voltage; with the feeder's breaker opened it goes dark; breaking the pole brings it down as an item. The world's clock is put
 * back as it was.
 */
final class StreetLightScenes {
	private StreetLightScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;
	/** The pole (its foot), the pole transformer, the street light and the feeder breaker's main cell. */
	private static final int[] POLE = {21, U, -1}, UNIT = {21, U, 0}, LIGHT = {22, U + 2, -1}, BREAKER = {15, U, -1};

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("street_light_photocontrol", StreetLightScenes::photocontrol);
		return scenes;
	}

	/** Sets the time of day on the level's own clock, keeping its day count. */
	static void timeOfDay(ServerLevel level, long tick) {
		long now = level.getDefaultClockTime();
		setClock(level, now - Math.floorMod(now, 24_000L) + tick);
	}

	static void setClock(ServerLevel level, long total) {
		level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().setTotalTicks(clock, total));
	}

	private static StreetLightBlockEntity light(GameTestHelper helper) {
		return entity(helper, LIGHT[0], LIGHT[1], LIGHT[2], StreetLightBlockEntity.class);
	}

	private static boolean lit(GameTestHelper helper) {
		BlockState s = helper.getLevel().getBlockState(abs(helper, LIGHT[0], LIGHT[1], LIGHT[2]));
		return s.hasProperty(StreetLightBlock.LIT) && s.getValue(StreetLightBlock.LIT);
	}

	private static final Pattern READ = Pattern.compile("Street light (\\d+) W, (\\d+) V, photocontrol: (dark|daylight), (ON|OFF).*");

	static void photocontrol(GameTestHelper helper) {
		String scene = "street_light_photocontrol";
		ServerLevel level = helper.getLevel();
		long clockBefore = level.getDefaultClockTime();
		floor(helper, -2, -6, 30, 8);
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.PADMOUNT_480, 11, U, 0, NORTH);   // run backward: 12.47 kV out at x 13
		for (int x = 13; x <= 14; x++) {
			put(helper, "cable_dist", x, U, 0);
		}
		place(helper, WildcatterBlocks.DIST_BREAKER_3P, BREAKER[0], BREAKER[1], BREAKER[2], NORTH);   // the feeder's breaker, terminals at z 0
		put(helper, "cable_dist", 17, U, 0);
		for (int x = 18; x <= 20; x++) {
			put(helper, "dist_wire_hot", x, U, 0);   // phase A off the cable's end into the unit's front
		}
		place(helper, WildcatterBlocks.WOOD_POLE_30, POLE[0], POLE[1], POLE[2], NORTH);
		level.setBlock(abs(helper, UNIT[0], UNIT[1], UNIT[2]), WildcatterBlocks.POLE_TRANSFORMER.defaultBlockState().setValue(TransformerBlock.FACING, Direction.WEST), 3);
		// the secondary: leg A off the unit's back (east) up to the light's south face; the neutral off its bottom round to its east face
		for (int y = U; y <= U + 2; y++) {
			put(helper, "wool_wire_hot", 22, y, 0);
		}
		int[][] neutral = {{21, U - 1, 0}, {22, U - 1, 0}, {23, U - 1, 0}, {23, U, 0}, {23, U + 1, 0}, {23, U + 2, 0}, {23, U + 2, -1}};
		for (int[] c : neutral) {
			put(helper, "wool_wire_neutral", c[0], c[1], c[2]);
		}
		level.setBlock(abs(helper, LIGHT[0], LIGHT[1], LIGHT[2]), WildcatterBlocks.STREET_LIGHT.defaultBlockState().setValue(StreetLightBlock.FACING, Direction.EAST), 3);
		double nominal = Voltage.LOW.nominal();
		timeOfDay(level, 6_000);   // noon
		start(helper, 10, U, 0, () -> helper.runAfterDelay(80, () -> {
			String noon = read(helper, LIGHT[0], LIGHT[1], LIGHT[2]);
			log(scene, "noon | " + noon + " | unit " + read(helper, UNIT[0], UNIT[1], UNIT[2]));
			Matcher m = READ.matcher(noon);
			check(helper, m.matches() && m.group(3).equals("daylight") && m.group(4).equals("OFF") && m.group(1).equals("0") && !lit(helper),
					"at noon the street light should be off, drawing nothing: " + noon);
			check(helper, Math.abs(Double.parseDouble(m.group(2)) - nominal) <= nominal * 0.05, "at noon it should still read the standard's " + Voltage.LOW.label() + " across it: " + noon);
			timeOfDay(level, 18_000);   // midnight
			helper.runAfterDelay(80, () -> {
				String night = read(helper, LIGHT[0], LIGHT[1], LIGHT[2]);
				BlockState s = level.getBlockState(abs(helper, LIGHT[0], LIGHT[1], LIGHT[2]));
				log(scene, "night | " + night + " | light " + s.getLightEmission() + " | unit " + read(helper, UNIT[0], UNIT[1], UNIT[2]));
				Matcher n = READ.matcher(night);
				check(helper, n.matches() && n.group(3).equals("dark") && n.group(4).equals("ON") && lit(helper) && s.getLightEmission() == 15,
						"at night the street light should be on, light 15: " + night);
				check(helper, Math.abs(light(helper).watts() - Tuning.STREET_LIGHT_WATTS) <= 1.0, "it should draw 93 W: " + night);
				check(helper, Math.abs(light(helper).volts() - nominal) <= nominal * 0.05, "at the standard's " + Voltage.LOW.label() + ": " + night);
				// the feeder's breaker opens
				entity(helper, BREAKER[0], BREAKER[1], BREAKER[2], BreakerBlockEntity.class).tripByRelay("test: the feeder opened");
				dev.wildcatter.circuit.CircuitManager.markDirty(level);
				helper.runAfterDelay(60, () -> {
					String open = read(helper, LIGHT[0], LIGHT[1], LIGHT[2]);
					log(scene, "breaker open | " + open + " | breaker " + read(helper, BREAKER[0], BREAKER[1], BREAKER[2]));
					check(helper, !lit(helper) && open.contains("photocontrol: dark, OFF") && light(helper).volts() < 1.0 && light(helper).watts() < 0.5,
							"with the feeder's breaker open the street light should be dark: " + open);
					// breaking the pole brings the light down as an item
					level.destroyBlock(abs(helper, POLE[0], POLE[1] + 2, POLE[2]), true);
					helper.runAfterDelay(20, () -> {
						BlockPos at = abs(helper, LIGHT[0], LIGHT[1], LIGHT[2]);
						int items = 0;
						for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(4))) {
							if (e.getItem().is(WildcatterBlocks.STREET_LIGHT.asItem())) {
								items += e.getItem().getCount();
							}
						}
						log(scene, "pole broken | " + level.getBlockState(at) + " | items " + items);
						check(helper, level.getBlockState(at).isAir() && items == 1, "the street light should come down with its pole as one item: " + level.getBlockState(at) + ", " + items);
						setClock(level, clockBefore + 600);   // the world's clock as it was, the scene's half minute on
						log(scene, "ok | " + noon + " | " + night + " | " + open);
						helper.succeed();
					});
				});
			});
		}));
	}
}
