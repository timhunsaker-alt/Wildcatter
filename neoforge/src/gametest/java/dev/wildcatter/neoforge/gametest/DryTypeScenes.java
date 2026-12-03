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

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.BoilerBlockEntity;
import dev.wildcatter.block.FireboxBlockEntity;
import dev.wildcatter.block.LoadBlock;
import dev.wildcatter.block.LoadBlockEntity;
import dev.wildcatter.block.TransformerBlock;
import dev.wildcatter.control.Measurable;
import dev.wildcatter.energy.Voltage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The dry-type as a delta-wye unit (Tim, 2026-12-02; docs/dry-type-transformer.md): INDUSTRIAL delta on its high side, the LOW tier's
 * grounded wye on its low side, which makes its own neutral (a separately derived system).
 * <ul>
 * <li>{@code dry_type_delta_makes_neutral}: episode 7's dome. A genset, a unit substation backwards to 4.16 kV, a 10 MVA unit up to 138 kV,
 * a 10 MVA unit down again (its 4.16 kV side an ungrounded delta), a unit substation forwards to 480 V, the dry-type and a heater. The
 * heater draws its full current and is lit; the dry-type reads its high side 30 degrees ahead.</li>
 * <li>{@code dry_type_delta_compact}: a steam set, a dry-type backwards and a second forwards: the ungrounded delta between them, and the
 * heater on the second's wye still draws current.</li>
 * <li>{@code dry_type_step_up_delta}: a steam set through a dry-type to a three-phase heater, which runs at its rating on the delta.</li>
 * <li>{@code dry_type_no_parallel}: a steam set through a dry-type tied onto a genset's bus at 0 degrees: the dry-type's side is 30 degrees
 * ahead, so current circulates and overloads it.</li>
 * </ul>
 */
final class DryTypeScenes {
	private DryTypeScenes() {
	}

	private static final int U = 2;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("dry_type_delta_makes_neutral", DryTypeScenes::makesNeutral);
		scenes.put("dry_type_delta_compact", DryTypeScenes::compact);
		scenes.put("dry_type_step_up_delta", DryTypeScenes::stepUp);
		scenes.put("dry_type_no_parallel", DryTypeScenes::noParallel);
		return scenes;
	}

	private static void dryType(GameTestHelper helper, int x, int y, int z, Direction front) {
		helper.getLevel().setBlock(GridSceneKit.abs(helper, x, y, z), WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(TransformerBlock.FACING, front), 3);
	}

	/** A steam set at (x, 1, z): the turbine, its boiler north of it on a firebox set into the floor, coal and water in. */
	private static void steamSet(GameTestHelper helper, int x, int z) {
		steamSet(helper, x, z, Direction.NORTH);
	}

	/** The same, the turbine facing {@code facing}: its terminal box is on its right side (docs/ports.md). */
	private static void steamSet(GameTestHelper helper, int x, int z, Direction facing) {
		helper.setBlock(new BlockPos(x, 0, z - 1), WildcatterBlocks.FIREBOX);
		entity(helper, x, 0, z - 1, FireboxBlockEntity.class).setItem(0, new ItemStack(Items.COAL_BLOCK, 64));
		helper.setBlock(new BlockPos(x, 1, z - 1), WildcatterBlocks.BOILER);
		entity(helper, x, 1, z - 1, BoilerBlockEntity.class).addWater(4000);
		helper.setBlock(new BlockPos(x, 1, z), WildcatterBlocks.STEAM_TURBINE.defaultBlockState().setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, facing));
	}

	private static double heaterAmps(GameTestHelper helper, int x, int y, int z) {
		return entity(helper, x, y, z, LoadBlockEntity.class).measure(Measurable.Quantity.AMPS);
	}

	private static boolean lit(GameTestHelper helper, int x, int y, int z) {
		return helper.getLevel().getBlockState(GridSceneKit.abs(helper, x, y, z)).getValue(LoadBlock.LIT);
	}

	/** The heater's full current on the LOW tier. */
	private static double heaterFullAmps() {
		return Tuning.HEATER_WATTS / Voltage.LOW.nominal();
	}

	// ---- dry_type_delta_makes_neutral ---------------------------------------------------------------------------------------------------
	static void makesNeutral(GameTestHelper helper) {
		String scene = "dry_type_delta_makes_neutral";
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
		dryType(helper, 31, U, 0, Direction.WEST);                                    // its delta west against the unit substation
		put(helper, "electric_heater", 32, U, 0);                                     // on its wye
		start(helper, 6, U, 0, () -> helper.runAfterDelay(60, () -> {
			String dry = read(helper, 31, U, 0);
			String heater = read(helper, 32, U, 0);
			double amps = heaterAmps(helper, 32, U, 0);
			log(scene, "dry-type " + dry + " | heater " + heater + " | down unit " + read(helper, 24, U, 0) + " | unit substation " + read(helper, 27, U, 0));
			check(helper, near(amps, heaterFullAmps(), 0.15), "behind the ungrounded delta the heater should draw its full " + String.format("%.1f", heaterFullAmps())
					+ " A on the dry-type's own neutral: " + heater + " | " + dry);
			check(helper, lit(helper, 32, U, 0), "the heater should be lit: " + heater);
			check(helper, dry.contains("Delta-wye step-down transformer (high side +30 degrees)") && dry.matches(".* V L-L [\\d.]+ A on the " + Voltage.INDUSTRIAL.label() + " side.*"),
					"the dry-type should read step-down, its high side 30 degrees ahead, line to line: " + dry);
			log(scene, "ok");
			helper.succeed();
		}));
	}

	// ---- dry_type_delta_compact ---------------------------------------------------------------------------------------------------------
	static void compact(GameTestHelper helper) {
		String scene = "dry_type_delta_compact";
		floor(helper, -2, -4, 10, 4);
		steamSet(helper, 2, 0);
		helper.runAfterDelay(220, () -> {   // once the boiler has steam: the switch closing
			dryType(helper, 3, 1, 0, Direction.EAST);   // backwards: its wye on the turbine, its delta east
			dryType(helper, 4, 1, 0, Direction.WEST);   // forwards: delta to delta, nothing grounded between them
			put(helper, "electric_heater", 5, 1, 0);
		});
		helper.runAfterDelay(320, () -> {
			String heater = read(helper, 5, 1, 0);
			double amps = heaterAmps(helper, 5, 1, 0);
			log(scene, "heater " + heater + " | up " + read(helper, 3, 1, 0) + " | down " + read(helper, 4, 1, 0) + " | turbine " + read(helper, 2, 1, 0));
			check(helper, near(amps, heaterFullAmps(), 0.15), "the heater on the second dry-type's wye should draw its full current: " + heater + " | " + read(helper, 4, 1, 0));
			check(helper, lit(helper, 5, 1, 0), "the heater should be lit: " + heater);
			log(scene, "ok");
			helper.succeed();
		});
	}

	// ---- dry_type_step_up_delta ---------------------------------------------------------------------------------------------------------
	static void stepUp(GameTestHelper helper) {
		String scene = "dry_type_step_up_delta";
		floor(helper, -2, -4, 10, 4);
		steamSet(helper, 2, 0);
		helper.runAfterDelay(220, () -> {
			dryType(helper, 3, 1, 0, Direction.EAST);   // its wye on the turbine, its delta east
			put(helper, "three_phase_heater", 4, 1, 0);
		});
		helper.runAfterDelay(320, () -> {
			String heater = read(helper, 4, 1, 0);
			java.util.regex.Matcher w = java.util.regex.Pattern.compile("C-A \\d+ V, (\\d+) W").matcher(heater);
			log(scene, "heater " + heater + " | dry-type " + read(helper, 3, 1, 0) + " | turbine " + read(helper, 2, 1, 0));
			check(helper, w.find() && near(Double.parseDouble(w.group(1)), Tuning.THREE_PHASE_HEATER_WATTS, 0.15) && heater.contains("running"),
					"the three-phase heater on the dry-type's delta should run at its rating: " + heater + " | " + read(helper, 3, 1, 0));
			log(scene, "ok");
			helper.succeed();
		});
	}

	// ---- dry_type_no_parallel -----------------------------------------------------------------------------------------------------------
	static void noParallel(GameTestHelper helper) {
		String scene = "dry_type_no_parallel";
		floor(helper, -2, -4, 14, 4);
		genset(helper, 2, 1, 2);                         // its 480 V terminal at (3, 1, 2)
		for (int x = 3; x <= 6; x++) {
			put(helper, "cable_industrial", x, 1, 2);
		}
		put(helper, "cable_industrial", 6, 1, 1);
		put(helper, "cable_industrial", 6, 1, 0);        // the bus north to the dry-type's front
		steamSet(helper, 8, 0, Direction.SOUTH);         // facing south: its terminal box on its west side, toward the dry-type
		start(helper, 2, 1, 2, () -> {                  // the genset closes on a dead bus: 0 degrees
			String bus = read(helper, 6, 1, 0);
			log(scene, "bus up | " + bus + " | turbine " + read(helper, 8, 1, 0));
			dryType(helper, 7, 1, 0, Direction.WEST);   // the switch closing: the steam set's wye, the dry-type's delta on the genset's bus
			watchOverload(helper, scene, 5);
		});
	}

	/** Every 5 ticks for 10 s (one task at a time: the framework's task list must not grow while it runs): OVERLOADED, or burned out. */
	private static void watchOverload(GameTestHelper helper, String scene, int at) {
		helper.runAfterDelay(5, () -> {
			String dry = read(helper, 7, 1, 0);
			boolean gone = !helper.getLevel().getBlockState(GridSceneKit.abs(helper, 7, 1, 0)).is(WildcatterBlocks.DRY_TYPE_TRANSFORMER);
			if (dry.contains("OVERLOADED") || gone) {
				log(scene, "overloaded at " + at + ": " + dry + " | turbine " + read(helper, 8, 1, 0) + " | set " + read(helper, 2, 1, 2));
				log(scene, "ok");
				helper.succeed();
			} else if (at >= 200) {
				check(helper, false, "a dry-type 30 degrees ahead of a 0 degree bus should circulate current and overload: " + dry + " | turbine " + read(helper, 8, 1, 0));
			} else {
				watchOverload(helper, scene, at + 5);
			}
		});
	}
}
