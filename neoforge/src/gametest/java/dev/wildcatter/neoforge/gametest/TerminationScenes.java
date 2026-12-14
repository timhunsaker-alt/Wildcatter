package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterItems;
import dev.wildcatter.block.InsulatorBlock;
import dev.wildcatter.block.RiserCableBlock;
import dev.wildcatter.block.TerminationBlock;
import dev.wildcatter.block.WireShape;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.item.SpoolItem;
import dev.wildcatter.multiblock.BigParts;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Phase 24b, cable terminations and the riser guard (docs/phase24b-build-plan.md, Tim, 2026-12-14):
 * <ul>
 * <li>{@code termination_hv_line}: the 138 kV yard (a genset, the unit substation to 4.16 kV, the 10 MVA unit to 138 kV), cable_hv along
 * the ground and up three risers to three {@code termination_hv} under an H-frame's strings, a lead from each string down to its lug
 * (DECIDED 13 (a)), a 20-block span to a second H-frame, down the same way to the 10 MVA unit back to 4.16 kV, the unit substation and a
 * three-phase heater: the heater runs on full voltage and each termination reads its phase, about 79.7 kV to earth.</li>
 * <li>{@code termination_dist_line}: the 12.47 kV crossarm line (CrossarmScenes) with three {@code termination_dist} hung on each pole
 * over their risers and leads to the pins: the heater runs; each termination reads its phase at about 7.2 kV to earth.</li>
 * <li>{@code termination_legacy_joins} (DECIDED 5 (a)): the old way still works: cable against the pins (the crossarm line) runs the
 * heater, and a 138 kV cable end against a bare jumper makes it live.</li>
 * <li>{@code termination_wrong_face}: cable touching a termination's side or top does not join (no arm, no volts); the cable under it
 * does. The 138 kV column has terminals on its base's bottom and its top's top only, and breaking its top cell takes both.</li>
 * <li>{@code riser_guard_fits}: on the 12.47 kV line the guard fits the three cells at a riser's foot (on the pole's side), the heater is
 * unchanged, the pipe wrench gives it back, and breaking a guarded cell drops it and clears the rest; above the foot, or on a run of
 * two cells, it refuses.</li>
 * </ul>
 */
final class TerminationScenes {
	private TerminationScenes() {
	}

	private static final int U = 2;
	private static final Conductor[] PHASES = {Conductor.A, Conductor.B, Conductor.C};
	/** The 12.47 kV line's two poles (CrossarmScenes). */
	private static final int P1 = 16, P2 = 46;
	/** The 138 kV line's H-frames, and the strings' z: B at -4, A at 0, C at 4. */
	private static final int F1 = 20, F2 = 40;
	private static final int[] STRING_Z = {0, -4, 4};
	/** The 138 kV terminations' base row: their lugs 4 under the strings. */
	private static final int HV_BASE = U + 13;
	private static final int DIST_TOP = U + 7;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("termination_hv_line", TerminationScenes::hvLine);
		scenes.put("termination_dist_line", TerminationScenes::distLine);
		scenes.put("termination_legacy_joins", TerminationScenes::legacyJoins);
		scenes.put("termination_wrong_face", TerminationScenes::wrongFace);
		scenes.put("riser_guard_fits", TerminationScenes::guardFits);
		return scenes;
	}

	// ---- building blocks ------------------------------------------------------------------------------------------------------------
	/** A 138 kV termination column with its base at (x, y, z), carrying {@code phase}. */
	static void column(GameTestHelper helper, int x, int y, int z, Conductor phase) {
		BlockPos main = abs(helper, x, y, z);
		BlockState state = WildcatterBlocks.TERMINATION_HV.defaultBlockState().setValue(TerminationBlock.CONDUCTOR, phase);
		helper.getLevel().setBlock(main, state, 3);
		BigParts.grow(helper.getLevel(), main, state);
	}

	/** A cold-shrink termination at (x, y, z) facing {@code facing} (away from its pole), carrying {@code phase}. */
	static void coldShrink(GameTestHelper helper, int x, int y, int z, Direction facing, Conductor phase) {
		helper.getLevel().setBlock(abs(helper, x, y, z), WildcatterBlocks.TERMINATION_DIST.defaultBlockState()
				.setValue(TerminationBlock.FACING, facing).setValue(TerminationBlock.CONDUCTOR, phase), 3);
	}

	/** A lead from the insulator at {@code ins} down to the termination cell {@code end} (any cell of it), with the spool's standard size. */
	static void lead(GameTestHelper helper, int[] ins, int[] end, Voltage tier) {
		SpoolItem.Result r = SpoolItem.connectLead(helper.getLevel(), abs(helper, ins[0], ins[1], ins[2]), abs(helper, end[0], end[1], end[2]), tier, false, 1024,
				ConductorSize.standard(tier, ConductorSize.Kind.WIRE));
		check(helper, r.ok(), "the lead from " + java.util.Arrays.toString(ins) + " to the termination at " + java.util.Arrays.toString(end) + " should string: " + r);
	}

	/** A 138 kV H-frame at x {@code px} across a line along x (the Fabric client's hFrame): strings B at z -4, A at 0, C at 4, 18 up. */
	static void hFrame(GameTestHelper helper, int px) {
		place(helper, WildcatterBlocks.WOOD_POLE_75, px, U, -2, Direction.NORTH);
		place(helper, WildcatterBlocks.WOOD_POLE_75, px, U, 2, Direction.NORTH);
		place(helper, WildcatterBlocks.CROSSBEAM_138, px, U + 19, 0, Direction.EAST);
		place(helper, WildcatterBlocks.X_BRACE_138, px, U + 15, 0, Direction.EAST);
		InsulatorBlock ins = (InsulatorBlock) WildcatterBlocks.INSULATOR_HV;
		for (int k = 0; k < 3; k++) {
			BlockPos at = abs(helper, px, U + 18, STRING_Z[k]);
			InsulatorBlock.Mount mount = ins.mountAt(helper.getLevel(), at);
			helper.getLevel().setBlock(at, ins.defaultBlockState().setValue(InsulatorBlock.MOUNT, mount).setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, PHASES[k]), 3);
		}
	}

	/**
	 * The riser at an H-frame: cable_hv along the ground at x {@code rx} under the three strings (z -4 to 4), up three columns to three
	 * terminations (base HV_BASE), a lead from each string at x {@code px} to its lug.
	 */
	static void hvRiser(GameTestHelper helper, int rx, int px) {
		for (int z = -4; z <= 4; z++) {
			put(helper, "cable_hv", rx, U, z);
		}
		for (int k = 0; k < 3; k++) {
			for (int y = U + 1; y < HV_BASE; y++) {
				put(helper, "cable_hv", rx, y, STRING_Z[k]);
			}
			column(helper, rx, HV_BASE, STRING_Z[k], PHASES[k]);
		}
		for (int k = 0; k < 3; k++) {
			lead(helper, new int[] {px, U + 18, STRING_Z[k]}, new int[] {rx, HV_BASE + 1, STRING_Z[k]}, Voltage.HIGH);
		}
	}

	/** The 138 kV line with terminations at both ends: up at x 21 under the first frame, down at x 39 under the second, a heater at x 56. */
	static void hvLineBuild(GameTestHelper helper) {
		floor(helper, -2, -8, 58, 8);
		genset(helper, 6, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 10, U, 0, Direction.SOUTH);   // 480 V to 4.16 kV, x 7-10, out at x 11
		put(helper, "cable_mv", 11, U, 0);
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 12, U, 0, Direction.EAST);   // 4.16 to 138 kV, its bushings' face at x 16
		for (int y = U; y <= U + 4; y++) {
			put(helper, "cable_hv", 16, y, 0);
		}
		for (int x = 17; x <= 20; x++) {
			put(helper, "cable_hv", x, U, 0);
		}
		hFrame(helper, F1);
		hFrame(helper, F2);
		hvRiser(helper, F1 + 1, F1);
		for (int k = 0; k < 3; k++) {
			SpoolItem.Result span = SpoolItem.connect(helper.getLevel(), abs(helper, F1, U + 18, STRING_Z[k]), abs(helper, F2, U + 18, STRING_Z[k]), Voltage.HIGH, false, 1024);
			check(helper, span.ok(), "the 138 kV span on " + PHASES[k] + " should string: " + span);
		}
		hvRiser(helper, F2 - 1, F2);
		for (int x = F2; x <= 43; x++) {
			put(helper, "cable_hv", x, U, 0);
		}
		for (int y = U; y <= U + 4; y++) {
			put(helper, "cable_hv", 44, y, 0);
		}
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 48, U, 0, Direction.WEST);   // down to 4.16 kV, x 45-48, its delta out at x 49
		put(helper, "cable_mv", 49, U, 0);
		put(helper, "cable_mv", 50, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 51, U, 0, Direction.NORTH);   // forwards: 4.16 kV in at x 50, 480 V out at x 55
		put(helper, "cable_industrial", 55, U, 0);
		put(helper, "three_phase_heater", 56, U, 0);
	}

	/** Each of the three terminations at x {@code rx} reads its phase and a voltage to earth matching {@code volts}. */
	static void phasesRead(GameTestHelper helper, String scene, int[][] cells, String volts) {
		for (int k = 0; k < 3; k++) {
			String t = read(helper, cells[k][0], cells[k][1], cells[k][2]);
			log(scene, "termination " + PHASES[k] + " | " + t);
			check(helper, t.matches("Cable termination .*, phase " + PHASES[k].name() + ": " + volts + " kV to earth, (?!0\\.00 )[\\d.]+ A; lead to the .*"),
					"the termination of phase " + PHASES[k].name() + " should read its phase, about " + volts + " kV to earth and its current: " + t);
		}
	}

	// ---- termination_hv_line ------------------------------------------------------------------------------------------------------
	static void hvLine(GameTestHelper helper) {
		String scene = "termination_hv_line";
		hvLineBuild(helper);
		start(helper, 6, U, 0, () -> helper.runAfterDelay(60, () -> {
			String heater = read(helper, 56, U, 0);
			log(scene, "heater " + heater + " | down unit " + read(helper, 48, U, 0) + " | string A " + read(helper, F2, U + 18, 0));
			check(helper, CrossarmScenes.fullVoltage(heater), "the heater past the terminated 138 kV line should run on full voltage: " + heater);
			int[][] near = new int[3][], far = new int[3][];
			for (int k = 0; k < 3; k++) {
				near[k] = new int[] {F1 + 1, HV_BASE + 1, STRING_Z[k]};   // the upper cell reads the column
				far[k] = new int[] {F2 - 1, HV_BASE, STRING_Z[k]};
			}
			phasesRead(helper, scene, near, "7\\d\\.\\d");
			phasesRead(helper, scene, far, "7\\d\\.\\d");
			log(scene, "ok");
			helper.succeed();
		}));
	}

	// ---- termination_dist_line ----------------------------------------------------------------------------------------------------
	/**
	 * Cable up a 12.47 kV pole at x to three cold-shrink terminations: a row along z 1 at the foot (x-1 to x+1), A's riser up the pole's west
	 * side and C's its east (z 0), B's its south (z 1), the terminations 3 under the pins on their risers, a lead from each pin.
	 */
	static void distRiser(GameTestHelper helper, int x) {
		for (int dx = -1; dx <= 1; dx++) {
			put(helper, "cable_dist", x + dx, U, 1);
		}
		int[][] col = {{x - 1, 0}, {x, 1}, {x + 1, 0}};
		Direction[] away = {Direction.WEST, Direction.SOUTH, Direction.EAST};
		for (int k = 0; k < 3; k++) {
			for (int y = U; y < DIST_TOP; y++) {
				put(helper, "cable_dist", col[k][0], y, col[k][1]);
			}
			coldShrink(helper, col[k][0], DIST_TOP, col[k][1], away[k], PHASES[k]);
		}
		for (int k = 0; k < 3; k++) {
			lead(helper, new int[] {x - 1 + k, U + 10, 0}, new int[] {col[k][0], DIST_TOP, col[k][1]}, Voltage.DISTRIBUTION);
		}
	}

	/** The crossarm line (CrossarmScenes.line) with terminations up and down its poles instead of cable against the pins. */
	static void distLineBuild(GameTestHelper helper) {
		floor(helper, -2, -6, 58, 6);
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.PADMOUNT_480, 11, U, 0, Direction.EAST.getCounterClockWise());
		put(helper, "cable_dist", 13, U, 0);
		for (int x = 13; x < P1; x++) {
			put(helper, "cable_dist", x, U, 1);
		}
		for (int x : new int[] {P1, P2}) {
			CrossarmScenes.pole(helper, x);
			distRiser(helper, x);
		}
		for (int k = 0; k < 3; k++) {
			SpoolItem.Result span = SpoolItem.connect(helper.getLevel(), abs(helper, P1 - 1 + k, U + 10, 0), abs(helper, P2 - 1 + k, U + 10, 0),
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

	static void distLine(GameTestHelper helper) {
		String scene = "termination_dist_line";
		distLineBuild(helper);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			String heater = read(helper, 53, U, 1);
			log(scene, "heater " + heater + " | far pin A " + read(helper, P2 - 1, U + 10, 0));
			check(helper, CrossarmScenes.fullVoltage(heater), "the heater past the terminated 12.47 kV line should run on full voltage: " + heater);
			for (int x : new int[] {P1, P2}) {
				int[][] cells = {{x - 1, DIST_TOP, 0}, {x, DIST_TOP, 1}, {x + 1, DIST_TOP, 0}};
				phasesRead(helper, scene, cells, "7\\.\\d");
			}
			log(scene, "ok");
			helper.succeed();
		}));
	}

	// ---- termination_legacy_joins ---------------------------------------------------------------------------------------------------
	static void legacyJoins(GameTestHelper helper) {
		String scene = "termination_legacy_joins";
		CrossarmScenes.line(helper);   // cable along the pole tops against the pins, as before 24b
		floor(helper, -2, 8, 30, 16);
		int z = 12;
		genset(helper, 6, U, z);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 10, U, z, Direction.SOUTH);
		put(helper, "cable_mv", 11, U, z);
		place(helper, WildcatterBlocks.SUBSTATION_TRANSFORMER_10, 12, U, z, Direction.EAST);
		for (int y = U; y <= U + 4; y++) {
			put(helper, "cable_hv", 16, y, z);
		}
		for (int x = 17; x <= 20; x++) {
			put(helper, "hv_wire_hot", x, U, z);   // a bare jumper straight off the cable's end, as before 24b
		}
		start(helper, 6, U, z, () -> {});
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			String heater = read(helper, 53, U, 1);
			String jumper = read(helper, 19, U, z);
			log(scene, "pins: heater " + heater + " | jumper " + jumper);
			check(helper, CrossarmScenes.fullVoltage(heater), "cable against the pins should still carry the line to the heater (5 (a)): " + heater);
			check(helper, jumper.matches(".*\\): 7\\d,?\\d\\d\\d V.*"), "a bare jumper against the 138 kV cable's end should still be live (5 (a)): " + jumper);
			log(scene, "ok");
			helper.succeed();
		}));
	}

	// ---- termination_wrong_face -----------------------------------------------------------------------------------------------------
	private static boolean arm(GameTestHelper helper, int x, int y, int z, Direction side) {
		BlockState s = helper.getLevel().getBlockState(abs(helper, x, y, z));
		return s.getValue(WireShape.ARMS.get(side));
	}

	static void wrongFace(GameTestHelper helper) {
		String scene = "termination_wrong_face";
		floor(helper, -2, -6, 30, 6);
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.PADMOUNT_480, 11, U, 0, Direction.EAST.getCounterClockWise());   // 12.47 kV out at x 13
		for (int y = U; y <= U + 2; y++) {
			put(helper, "cable_dist", 13, y, 0);
		}
		put(helper, "cable_dist", 14, U + 2, 0);                         // on the termination's top
		coldShrink(helper, 14, U + 1, 0, Direction.EAST, Conductor.A);   // the cable at x 13 against its west side
		// the 138 kV column, alone: terminals on its base's bottom and its top's top only
		column(helper, 20, U, 4, Conductor.B);
		BlockPos base = abs(helper, 20, U, 4), top = abs(helper, 20, U + 1, 4);
		check(helper, CircuitPart.portAt(helper.getLevel(), base, Direction.DOWN, Conductor.B, Voltage.HIGH), "the column should take cable under its base");
		check(helper, CircuitPart.portAt(helper.getLevel(), top, Direction.UP, Conductor.B, Voltage.HIGH), "the column should take the line on its top");
		for (Direction side : Direction.Plane.HORIZONTAL) {
			check(helper, !CircuitPart.portAt(helper.getLevel(), base, side, Conductor.B, Voltage.HIGH) && !CircuitPart.portAt(helper.getLevel(), top, side, Conductor.B, Voltage.HIGH),
					"the column should take nothing on its " + side + " side");
		}
		check(helper, !CircuitPart.portAt(helper.getLevel(), base, Direction.DOWN, Conductor.A, Voltage.HIGH), "the column carries B only");
		start(helper, 10, U, 0, () -> helper.runAfterDelay(40, () -> {
			String t = read(helper, 14, U + 1, 0);
			log(scene, "side and top | " + t + " | side cable " + read(helper, 13, U + 1, 0));
			check(helper, !arm(helper, 13, U + 1, 0, Direction.EAST) && !arm(helper, 14, U + 2, 0, Direction.DOWN),
					"cable against a termination's side or top should grow no arm to it");
			check(helper, !t.contains(" kV to earth"), "cable against a termination's side or top should not feed it: " + t);
			put(helper, "cable_dist", 14, U, 0);   // the cable under it
			helper.runAfterDelay(40, () -> {
				String fed = read(helper, 14, U + 1, 0);
				log(scene, "bottom | " + fed);
				check(helper, arm(helper, 14, U, 0, Direction.UP), "the cable under the termination should grow an arm up to it");
				check(helper, fed.matches("Cable termination .*, phase A: 7\\.\\d kV to earth.*"), "cable under the termination should feed it: " + fed);
				// breaking the column's top cell takes both cells and drops the one item
				helper.getLevel().destroyBlock(top, true);
				helper.runAfterDelay(5, () -> {
					int items = 0;
					for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(3))) {
						if (e.getItem().is(WildcatterBlocks.TERMINATION_HV.asItem())) {
							items += e.getItem().getCount();
						}
					}
					log(scene, "column broken | base " + helper.getLevel().getBlockState(base) + " | items " + items);
					check(helper, helper.getLevel().getBlockState(base).isAir() && helper.getLevel().getBlockState(top).isAir() && items == 1,
							"breaking the column's top cell should remove both cells and drop one termination: " + helper.getLevel().getBlockState(base) + ", " + items);
					log(scene, "ok");
					helper.succeed();
				});
			});
		}));
	}

	// ---- riser_guard_fits -----------------------------------------------------------------------------------------------------------
	private static boolean guarded(GameTestHelper helper, int x, int y, int z) {
		return RiserCableBlock.guarded(helper.getLevel().getBlockState(abs(helper, x, y, z)));
	}

	static void guardFits(GameTestHelper helper) {
		String scene = "riser_guard_fits";
		distLineBuild(helper);
		// a run of two cells, off the line
		put(helper, "cable_dist", 30, U, 4);
		put(helper, "cable_dist", 30, U + 1, 4);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			String before = read(helper, 53, U, 1);
			check(helper, CrossarmScenes.fullVoltage(before), "the line should run before the guard: " + before);
			String above = RiserCableBlock.whyNot(helper.getLevel(), abs(helper, P1, U + 1, 1));
			String two = RiserCableBlock.whyNot(helper.getLevel(), abs(helper, 30, U, 4));
			log(scene, "refusals | above the foot: " + above + " | two cells: " + two);
			check(helper, above != null && above.contains("foot"), "above the riser's foot the guard should refuse: " + above);
			check(helper, two != null && two.contains("has 2"), "on a run of two cells the guard should refuse: " + two);
			// the player fits it on B's riser foot, beside the pole
			var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
			BlockPos foot = abs(helper, P1, U, 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WildcatterItems.RISER_GUARD));
			player.getMainHandItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, player.getMainHandItem(),
					new BlockHitResult(Vec3.atCenterOf(foot), Direction.SOUTH, foot, false)));
			BlockState s = helper.getLevel().getBlockState(foot);
			log(scene, "fitted | " + s + " | " + read(helper, P1, U + 1, 1));
			check(helper, guarded(helper, P1, U, 1) && guarded(helper, P1, U + 1, 1) && guarded(helper, P1, U + 2, 1) && !guarded(helper, P1, U + 3, 1),
					"the guard should fit the riser's three foot cells and no more");
			check(helper, s.getValue(RiserCableBlock.GUARDED) == RiserCableBlock.Guard.NORTH, "the guard should be on the pole's side (north of the riser): " + s);
			check(helper, player.getMainHandItem().isEmpty(), "fitting it should use the guard: " + player.getMainHandItem());
			check(helper, read(helper, P1, U + 1, 1).contains("riser guard fitted"), "a guarded cable should say so: " + read(helper, P1, U + 1, 1));
			helper.runAfterDelay(40, () -> {
				String after = read(helper, 53, U, 1);
				log(scene, "heater with the guard | " + after);
				check(helper, CrossarmScenes.fullVoltage(after), "the guard should change nothing on the line: " + after);
				// the pipe wrench takes it off, back to the player
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WildcatterItems.PIPE_WRENCH));
				BlockPos mid = abs(helper, P1, U + 2, 1);
				player.getMainHandItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, player.getMainHandItem(),
						new BlockHitResult(Vec3.atCenterOf(mid), Direction.SOUTH, mid, false)));
				check(helper, !guarded(helper, P1, U, 1) && !guarded(helper, P1, U + 1, 1) && !guarded(helper, P1, U + 2, 1), "the wrench should take the guard off all three cells");
				check(helper, player.getInventory().countItem(WildcatterItems.RISER_GUARD) == 1, "the wrench should give the guard back");
				// fitted again, then a guarded cell broken: the guard drops and the rest of it comes off
				check(helper, RiserCableBlock.whyNot(helper.getLevel(), foot) == null, "the guard should fit again");
				RiserCableBlock.fit(helper.getLevel(), foot);
				helper.getLevel().destroyBlock(abs(helper, P1, U + 1, 1), false);
				helper.runAfterDelay(5, () -> {
					int guards = 0;
					for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(foot).inflate(4))) {
						if (e.getItem().is(WildcatterItems.RISER_GUARD)) {
							guards += e.getItem().getCount();
						}
					}
					log(scene, "broken | guards dropped " + guards + " | foot " + helper.getLevel().getBlockState(foot));
					check(helper, guards == 1, "breaking a guarded cell should drop the guard: " + guards);
					check(helper, !guarded(helper, P1, U, 1) && !guarded(helper, P1, U + 2, 1), "breaking a guarded cell should take the guard off the rest");
					log(scene, "ok");
					helper.succeed();
				});
			});
		}));
	}
}
