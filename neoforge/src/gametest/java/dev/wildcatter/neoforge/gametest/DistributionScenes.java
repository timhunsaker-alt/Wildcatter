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
import dev.wildcatter.block.InsulatorBlockEntity;
import dev.wildcatter.block.LoadBlock;
import dev.wildcatter.block.PanelBlockEntity;
import dev.wildcatter.block.PanelGutterBlockEntity;
import dev.wildcatter.block.TransformerBlock;
import dev.wildcatter.block.TransformerBlockEntity;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.item.SpoolItem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * NeoForge server scenes of the protection gap wave, group D: spans, 4.16 kV spans, leads, pole hardware, the house's earth and the
 * flashover. Helpers in {@link GridSceneKit}. The scenes build at y {@link #U} on a stone floor and start a 500 kW diesel set.
 * <ul>
 * <li>{@code span_burns}: a 12.47 kV span and a lead to a pole transformer feed two heaters; with the span's ampacity shrunk (a test
 * hook) the span heats, burns down and the heaters go dark; breaking the far pole brings its pole transformer down with it.</li>
 * <li>{@code mv_span_flashover}: a 4.16 kV span strung from an MV spool carries 2.4 kV to neutral and, through a lead, lights a 4.16 kV
 * pole unit's heater; a second span to a 1 kV insulator flashes over, and its arc shatters it. The pole unit fires the quest book's
 * pole_transformer_energised.</li>
 * <li>{@code house_earth}: a service with a ground rod at its load centre reads SERVICE (bonded and earthed); with the service
 * neutral cut the lamp stays lit through the earth; with the rod gone too it goes dark.</li>
 * <li>{@code big_radial_grid_solves}: one radial 480 V grid past the old 8,000-node cap: the set feeds a trunk of cable with 24 branches
 * off it (a comb, no loops) and a three-phase heater at the far end of the last branch; a riser at the trunk's end feeds a second comb
 * two blocks above, on the same footprint. The group is solved, not skipped: the heater runs at its rating, and the median of five
 * consecutive solves stays under 15 ms (a regression guard: one group is never split by the tick's 10 ms budget) (Tim, 2026-12-02; cap 12,000 nodes; docs/grid-performance.md).</li>
 * <li>{@code pole_unit_burnout_arc}: a pole transformer feeding two heaters, its rating shrunk (a test hook) so the load is many times
 * it: it heats and burns out by IEEE C57.109, and as it fails its internal fault arcs: the arc flash's light shows beside it for a
 * few ticks and the unit is gone.</li>
 * </ul>
 */
final class DistributionScenes {
	private DistributionScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("span_burns", DistributionScenes::spanBurns);
		scenes.put("mv_span_flashover", DistributionScenes::mvSpanFlashover);
		scenes.put("house_earth", DistributionScenes::houseEarth);
		scenes.put("big_radial_grid_solves", DistributionScenes::bigRadialGrid);
		scenes.put("pole_unit_burnout_arc", DistributionScenes::poleUnitBurnoutArc);
		return scenes;
	}

	// ---- helpers ------------------------------------------------------------------------------------------------------------------------
	private static void set(GameTestHelper helper, BlockState state, int x, int y, int z) {
		helper.getLevel().setBlock(abs(helper, x, y, z), state, 3);
	}

	private static void insulator(GameTestHelper helper, Block block, int x, int y, int z, Conductor conductor) {
		InsulatorBlock insulator = (InsulatorBlock) block;
		InsulatorBlock.Mount mount = insulator.mountAt(helper.getLevel(), abs(helper, x, y, z));
		check(helper, mount != null, "nothing holds an insulator at " + x + ", " + y + ", " + z);
		set(helper, insulator.defaultBlockState().setValue(InsulatorBlock.MOUNT, mount).setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, conductor), x, y, z);
	}

	private static void poleUnit(GameTestHelper helper, Block block, int x, int y, int z, Direction facing) {
		set(helper, block.defaultBlockState().setValue(TransformerBlock.FACING, facing), x, y, z);
	}

	private static boolean lit(GameTestHelper helper, int x, int y, int z) {
		BlockState state = helper.getLevel().getBlockState(abs(helper, x, y, z));
		return state.hasProperty(LoadBlock.LIT) && state.getValue(LoadBlock.LIT);
	}

	private static boolean air(GameTestHelper helper, int x, int y, int z) {
		return helper.getLevel().getBlockState(abs(helper, x, y, z)).isAir();
	}

	/** The 12.47 kV supply: the set at (10, U, 0), a 480 V pad-mount at x 11-12 run backward, 12.47 kV out at x 13. */
	private static void distributionSupply(GameTestHelper helper) {
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.PADMOUNT_480, 11, U, 0, NORTH);
	}

	// ---- span_burns -----------------------------------------------------------------------------------------------------------------
	static void spanBurns(GameTestHelper helper) {
		floor(helper, -2, -6, 40, 8);
		distributionSupply(helper);
		put(helper, "dist_wire_hot", 13, U, 0);
		for (int y = U; y <= U + 10; y++) {
			put(helper, "dist_wire_hot", 14, y, 0);    // the riser up the near pole to its pole-top pin
		}
		place(helper, WildcatterBlocks.WOOD_POLE_40, 15, U, 0, NORTH);
		place(helper, WildcatterBlocks.WOOD_POLE_40, 35, U, 0, NORTH);
		insulator(helper, WildcatterBlocks.INSULATOR_DIST, 15, U + 10, 0, Conductor.A);
		insulator(helper, WildcatterBlocks.INSULATOR_DIST, 35, U + 10, 0, Conductor.A);
		// the pole transformer hangs on the far pole's south side, its back to the pole; two heaters on its low side
		poleUnit(helper, WildcatterBlocks.POLE_TRANSFORMER, 35, U + 6, 1, Direction.SOUTH);
		put(helper, "electric_heater", 35, U + 5, 1);   // its bottom: leg A
		put(helper, "electric_heater", 34, U + 6, 1);   // its west side: leg B
		BlockPos near = abs(helper, 15, U + 10, 0);
		BlockPos far = abs(helper, 35, U + 10, 0);
		BlockPos unit = abs(helper, 35, U + 6, 1);
		SpoolItem.Result span = SpoolItem.connect(helper.getLevel(), near, far, Voltage.DISTRIBUTION, false, 1024, ConductorSize.ACSR_SPARROW);
		check(helper, span.ok() && span.length() == 20, "a 20 m span of #2 ACSR should string: " + span);
		SpoolItem.Result lead = SpoolItem.connectLead(helper.getLevel(), far, unit, Voltage.DISTRIBUTION, false, 64, ConductorSize.ACSR_SPARROW);
		check(helper, lead.ok(), "a lead from the far insulator down to the pole transformer's H1 should string: " + lead);
		SpoolItem.Result tooLong = SpoolItem.connectLead(helper.getLevel(), near, unit, Voltage.DISTRIBUTION, false, 64, ConductorSize.ACSR_SPARROW);
		check(helper, !tooLong.ok(), "a second lead, 20 m long, to a unit that has its lead should be refused: " + tooLong);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(80, () -> {
			String farRead = read(helper, 35, U + 10, 0);
			String unitRead = read(helper, 35, U + 6, 1);
			log("span_burns", "carrying | " + farRead + " | " + unitRead);
			check(helper, farRead.contains("1 span") && farRead.matches(".*\\b7[0-2]\\d\\d V.*"), "the far insulator should hold about 7.2 kV: " + farRead);
			check(helper, lit(helper, 35, U + 5, 1) && lit(helper, 34, U + 6, 1), "the heaters should run through the span, the lead and the pole unit: " + unitRead);
			// the span's #2 ACSR is rated 180 A; shrunk to 0.06 A its 3 kW load is about 7 x: it heats and parts in about half a minute
			// only this scene's insulators: the other grid scenes run beside it in the same world
			InsulatorBlockEntity.testAmpacity = new InsulatorBlockEntity.TestAmpacity(
					net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(abs(helper, -2, U - 1, -6), abs(helper, 40, U + 12, 8)), 0.06 / 180.0);
			helper.runAfterDelay(900, () -> {
				InsulatorBlockEntity.testAmpacity = null;
				String burnt = read(helper, 15, U + 10, 0);
				log("span_burns", "burnt | " + burnt + " | " + read(helper, 35, U + 10, 0));
				check(helper, burnt.contains("no spans"), "the overloaded span should have burnt down: " + burnt);
				check(helper, !lit(helper, 35, U + 5, 1) && !lit(helper, 34, U + 6, 1), "with the span down the heaters should be dark");
				// breaking the far pole: its insulator and the pole transformer hung on it come down
				helper.getLevel().destroyBlock(abs(helper, 35, U + 2, 0), true);
				helper.runAfterDelay(20, () -> {
					check(helper, air(helper, 35, U + 6, 1), "the pole transformer should fall with its pole");
					check(helper, air(helper, 35, U + 10, 0), "the insulator should fall with its pole");
					log("span_burns", "ok: " + span.message() + " | " + lead.message() + " | " + burnt);
					helper.succeed();
				});
			});
		}));
	}

	// ---- mv_span_flashover --------------------------------------------------------------------------------------------------------
	static void mvSpanFlashover(GameTestHelper helper) {
		floor(helper, -2, -6, 42, 24);
		genset(helper, 10, U, 0);
		// a unit substation run backward: 480 V in on its side, 4.16 kV out at x 15 (as the client scenes' inlineTransformer)
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 14, U, 0, Direction.SOUTH);
		put(helper, "cable_mv", 15, U, 0);
		for (int y = U; y <= U + 10; y++) {
			put(helper, "cable_mv", 16, y, 0);         // the riser: its A joins the pole-top insulator's A
		}
		place(helper, WildcatterBlocks.WOOD_POLE_40, 17, U, 0, NORTH);
		place(helper, WildcatterBlocks.WOOD_POLE_40, 37, U, 0, NORTH);
		place(helper, WildcatterBlocks.WOOD_POLE_40, 17, U, 18, NORTH);
		insulator(helper, WildcatterBlocks.INSULATOR_DIST, 17, U + 10, 0, Conductor.A);
		insulator(helper, WildcatterBlocks.INSULATOR_DIST, 37, U + 10, 0, Conductor.A);
		poleUnit(helper, WildcatterBlocks.POLE_TRANSFORMER_MV, 37, U + 6, 1, Direction.SOUTH);
		put(helper, "electric_lamp", 37, U + 5, 1);
		BlockPos near = abs(helper, 17, U + 10, 0);
		BlockPos far = abs(helper, 37, U + 10, 0);
		check(helper, WildcatterItems.SPOOL_MV instanceof SpoolItem s && s.tier() == Voltage.MEDIUM, "there should be a 4.16 kV conductor spool");
		SpoolItem.Result span = SpoolItem.connect(helper.getLevel(), near, far, Voltage.MEDIUM, false, 1024, ConductorSize.ACSR_RAVEN);
		check(helper, span.ok(), "a 4.16 kV span of 1/0 ACSR should string: " + span);
		SpoolItem.Result lead = SpoolItem.connectLead(helper.getLevel(), far, abs(helper, 37, U + 6, 1), Voltage.MEDIUM, false, 64, ConductorSize.ACSR_RAVEN);
		check(helper, lead.ok(), "a 4.16 kV lead down to the pole unit should string: " + lead);
		SpoolItem.Result wrong = SpoolItem.connectLead(helper.getLevel(), far, abs(helper, 37, U + 6, 1), Voltage.DISTRIBUTION, false, 64, ConductorSize.ACSR_RAVEN);
		check(helper, !wrong.ok(), "a 12.47 kV lead should not land on a 4.16 kV unit: " + wrong);
		net.minecraft.server.level.ServerPlayer watcher = QuestScenes.player(helper, 30, U, 12);   // the quest book: within 64 blocks of the pole unit
		start(helper, 10, U, 0, () -> helper.runAfterDelay(80, () -> {
			String farRead = read(helper, 37, U + 10, 0);
			log("mv_span_flashover", "carrying | " + farRead + " | " + read(helper, 37, U + 6, 1));
			check(helper, farRead.contains("4.16 kV") && farRead.matches(".*\\b2[34]\\d\\d V.*"), "the far insulator should hold about 2.4 kV to neutral: " + farRead);
			check(helper, lit(helper, 37, U + 5, 1), "the lamp should light through the 4.16 kV span, the lead and the pole unit: " + read(helper, 37, U + 6, 1));
			check(helper, QuestScenes.reached(helper.getLevel().getServer(), watcher, dev.wildcatter.quest.Milestones.POLE_TRANSFORMER_ENERGISED),
					"the energised pole unit should fire pole_transformer_energised (0.10.2): " + read(helper, 37, U + 6, 1));
			QuestScenes.leave(helper, watcher);
			// a span on to a 1 kV insulator: the 4.16 kV line flashes over it to earth, and its arc shatters the porcelain
			insulator(helper, WildcatterBlocks.INSULATOR_LV, 17, U + 10, 18, Conductor.A);
			SpoolItem.Result under = SpoolItem.connect(helper.getLevel(), near, abs(helper, 17, U + 10, 18), Voltage.MEDIUM, false, 1024, ConductorSize.ACSR_RAVEN);
			check(helper, under.ok(), "a span can be strung to an under-rated insulator: " + under);
			CircuitManager.markDirty(helper.getLevel());
			String[] flashing = {""};
			helper.runAfterDelay(2, () -> flashing[0] = read(helper, 17, U + 10, 18));
			helper.runAfterDelay(200, () -> {
				log("mv_span_flashover", "flashover | " + flashing[0] + " | now " + read(helper, 17, U + 10, 18) + " | " + read(helper, 10, U, 0));
				check(helper, air(helper, 17, U + 10, 18), "the under-rated insulator's arc should have shattered it: " + read(helper, 17, U + 10, 18));
				log("mv_span_flashover", "ok: " + span.message() + " | " + lead.message() + " | " + farRead);
				helper.succeed();
			});
		}));
	}

	// ---- pole_unit_burnout_arc ----------------------------------------------------------------------------------------------------
	static void poleUnitBurnoutArc(GameTestHelper helper) {
		floor(helper, -2, -6, 40, 8);
		distributionSupply(helper);
		put(helper, "dist_wire_hot", 13, U, 0);
		for (int y = U; y <= U + 10; y++) {
			put(helper, "dist_wire_hot", 14, y, 0);
		}
		place(helper, WildcatterBlocks.WOOD_POLE_40, 15, U, 0, NORTH);
		insulator(helper, WildcatterBlocks.INSULATOR_DIST, 15, U + 10, 0, Conductor.A);
		poleUnit(helper, WildcatterBlocks.POLE_TRANSFORMER, 15, U + 6, 1, Direction.SOUTH);
		put(helper, "electric_heater", 15, U + 5, 1);   // its bottom: leg A
		put(helper, "electric_heater", 14, U + 6, 1);   // its west side: leg B
		BlockPos top = abs(helper, 15, U + 10, 0);
		BlockPos unit = abs(helper, 15, U + 6, 1);
		SpoolItem.Result lead = SpoolItem.connectLead(helper.getLevel(), top, unit, Voltage.DISTRIBUTION, false, 64, ConductorSize.ACSR_SPARROW);
		check(helper, lead.ok(), "a lead from the pole-top insulator down to the pole transformer's H1 should string: " + lead);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(80, () -> {
			check(helper, lit(helper, 15, U + 5, 1) && lit(helper, 14, U + 6, 1), "the heaters should run through the pole unit: " + read(helper, 15, U + 6, 1));
			// the 25 kVA unit's rating shrunk to 300 VA: the heaters' 3 kW is about 10 x it, (I² - 1)·t reaches 1,250 pu²·s in about 13 s
			// on this unit alone: the scenes run side by side, and the static hook would shrink span_burns' unit too
			check(helper, helper.getLevel().getBlockEntity(unit) instanceof TransformerBlockEntity, "the pole unit should have its block entity");
			((TransformerBlockEntity) helper.getLevel().getBlockEntity(unit)).rateForTest(300.0);
			boolean[] arc = {false};
			int[] gone = {-1};
			watchBurnout(helper, unit, arc, gone, 0);
		}));
	}

	/** Each tick: did the arc's light show beside the unit, and is the unit gone; the arc's light stays only a few ticks. */
	private static void watchBurnout(GameTestHelper helper, BlockPos unit, boolean[] arc, int[] gone, int t) {
		for (Direction d : new Direction[] {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
			if (helper.getLevel().getBlockState(unit.relative(d)).is(Blocks.LIGHT)) {
				arc[0] = true;
			}
		}
		if (gone[0] < 0 && helper.getLevel().getBlockState(unit).isAir()) {
			gone[0] = t;
		}
		if (gone[0] >= 0 && t >= gone[0] + 20 || t > 1200) {
			log("pole_unit_burnout_arc", "burnt out at tick " + gone[0] + " after the overload, arc light seen: " + arc[0]);
			check(helper, gone[0] >= 0, "the overloaded pole unit should have burnt out within a minute");
			check(helper, arc[0], "its burnout should fire the arc flash (its light beside the unit)");
			check(helper, !lit(helper, 15, U + 5, 1) && !lit(helper, 14, U + 6, 1), "with the unit gone the heaters should be dark");
			helper.succeed();
			return;
		}
		helper.runAfterDelay(1, () -> watchBurnout(helper, unit, arc, gone, t + 1));
	}

	// ---- house_earth ---------------------------------------------------------------------------------------------------------------
	static void houseEarth(GameTestHelper helper) {
		floor(helper, -2, -6, 30, 10);
		distributionSupply(helper);
		for (int x = 13; x <= 15; x++) {
			put(helper, "dist_wire_hot", x, U, 0);
		}
		place(helper, WildcatterBlocks.WOOD_POLE_40, 16, U, -1, NORTH);
		poleUnit(helper, WildcatterBlocks.POLE_TRANSFORMER, 16, U, 0, Direction.WEST);   // the feeder into its front (west)
		// the service: leg A off its back (east), the neutral off its bottom, into a cable that takes both
		for (int x = 17; x <= 20; x++) {
			put(helper, "wool_wire_hot", x, U, 0);
		}
		for (int x = 16; x <= 21; x++) {
			put(helper, "wool_wire_neutral", x, U - 1, 0);
		}
		int[][] feed = {{21, U, 0}, {22, U, 0}, {23, U, 0}, {24, U, 0}, {24, U, 1}, {24, U, 2}, {24, U, 3}, {24, U, 4}, {24, U, 5}, {24, U, 6}, {24, U + 1, 6}, {23, U + 1, 6}, {22, U + 1, 6}};
		for (int[] c : feed) {
			put(helper, "cable_lv", c[0], c[1], c[2]);
		}
		place(helper, WildcatterBlocks.LOAD_CENTRE, 22, U, 6, NORTH);        // fed on its top face
		place(helper, WildcatterBlocks.PANEL_GUTTER, 21, U, 6, NORTH);       // space on its west: phase A
		set(helper, dev.wildcatter.WildcatterBlocks.BRANCH_CABLE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.Z), 21, U, 5);
		set(helper, dev.wildcatter.WildcatterBlocks.BRANCH_CABLE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, Direction.Axis.Z), 21, U, 4);
		put(helper, "electric_lamp", 21, U, 3);
		put(helper, "ground_rod", 22, U - 1, 6);                            // the grounding electrode under the panel, in the earth
		PanelGutterBlockEntity gutter = (PanelGutterBlockEntity) helper.getLevel().getBlockEntity(abs(helper, 21, U, 6));
		String refused = gutter.install(WildcatterItems.BRANCH_BREAKERS.get("branch_breaker_1p_20"));
		check(helper, refused == null, "a 20 A breaker should clip in: " + refused);
		gutter.setClosed(true);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			PanelBlockEntity panel = (PanelBlockEntity) helper.getLevel().getBlockEntity(abs(helper, 22, U, 6));
			String bonded = panel.inspect().getString();
			log("house_earth", "bonded | " + bonded + " | " + read(helper, 21, U, 3));
			check(helper, bonded.contains("SERVICE: neutral bonded"), "the load centre with a rod should be the bonded, earthed service: " + bonded);
			check(helper, lit(helper, 21, U, 3), "the house lamp should light: " + read(helper, 21, U, 3));
			// an open neutral on the service: the lamp's current comes home through the rod and the earth
			helper.getLevel().setBlock(abs(helper, 18, U - 1, 0), Blocks.AIR.defaultBlockState(), 3);
			CircuitManager.markDirty(helper.getLevel());
			helper.runAfterDelay(40, () -> {
				String open = panel.inspect().getString();
				log("house_earth", "open neutral | " + open + " | " + read(helper, 21, U, 3));
				check(helper, lit(helper, 21, U, 3) && panel.electrodeAmps() > 0.2, "with the neutral cut the lamp should stay lit through the earth: " + open + " | " + read(helper, 21, U, 3));
				helper.getLevel().setBlock(abs(helper, 22, U - 1, 6), Blocks.AIR.defaultBlockState(), 3);
				CircuitManager.markDirty(helper.getLevel());
				helper.runAfterDelay(40, () -> {
					String none = panel.inspect().getString();
					log("house_earth", "no rod | " + none + " | " + read(helper, 21, U, 3));
					check(helper, !lit(helper, 21, U, 3) && none.contains("not earthed"), "with no neutral and no rod the lamp should go dark: " + none + " | " + read(helper, 21, U, 3));
					log("house_earth", "ok: " + bonded + " | " + open);
					helper.succeed();
				});
			});
		}));
	}

	// ---- big_radial_grid_solves ------------------------------------------------------------------------------------------------------
	/** The cap before the second raise (2026-12-02): a group this big was not simulated. */
	private static final int OLD_NODE_CAP = 8000;
	private static final int BRANCHES = 24;
	private static final int BRANCH_LENGTH = 44;
	/** The upper comb's branches: shorter, so the whole grid is about 9,000 nodes (one solve in game costs about 1 µs a node). */
	private static final int UPPER_BRANCH_LENGTH = 27;
	/** The budget check takes the median of this many consecutive solves (coordinator, 2026-12-02). */
	private static final int SOLVES = 5;
	/**
	 * The limit on that median: a regression guard, not the tick budget. The per-tick budget (Tuning.SOLVE_BUDGET_NANOS, 10 ms) defers
	 * other groups to the next tick but never splits one group, so a single 9,000-node group may take more than 10 ms by design. In game a
	 * solve costs about 1 µs a node (8.6-11.0 ms medians here on the Mac, single solves up to 16.6 ms); 15 ms catches a real slowdown, such as 2x, without failing on
	 * the normal spread (coordinator, 2026-12-02). GitHub's shared runners are slower and vary more (medians of 15 to 38 ms, 2026-12): 60 ms there
	 * (Tim, 2026-12-30), so its build still fails on a blow-up; the real guard is the run on the Mac.
	 */
	private static final long SOLVE_LIMIT_NANOS = System.getenv("GITHUB_ACTIONS") != null ? 60_000_000L : 15_000_000L;

	static void bigRadialGrid(GameTestHelper helper) {
		String scene = "big_radial_grid_solves";
		int last = 13 + 2 * (BRANCHES - 1);             // the last branch's x
		floor(helper, -2, -6, last + 3, BRANCH_LENGTH + 3);
		genset(helper, 10, U, 0);                        // its 480 V terminal at x 11
		for (int x = 11; x <= last; x++) {
			put(helper, "cable_industrial", x, U, 0);     // the trunk
		}
		for (int b = 0; b < BRANCHES; b++) {
			for (int z = 1; z <= BRANCH_LENGTH; z++) {
				put(helper, "cable_industrial", 13 + 2 * b, U, z);   // a branch every second cell, so no two touch: radial
			}
		}
		int riser = last + 2;                            // past the last branch, so the riser touches nothing else
		for (int x = last + 1; x <= riser; x++) {
			put(helper, "cable_industrial", x, U, 0);     // the trunk runs on to the riser
		}
		put(helper, "cable_industrial", riser, U + 1, 0);
		for (int x = 13; x <= riser; x++) {
			put(helper, "cable_industrial", x, U + 2, 0); // the upper trunk, back over the lower one (an air gap between them)
		}
		for (int b = 0; b < BRANCHES; b++) {
			for (int z = 1; z <= UPPER_BRANCH_LENGTH; z++) {
				put(helper, "cable_industrial", 13 + 2 * b, U + 2, z);   // the upper comb: still no loops
			}
		}
		int hz = BRANCH_LENGTH + 1;
		put(helper, "three_phase_heater", last, U, hz);  // at the far end of the last branch
		CircuitManager.watchPos = abs(helper, last, U, hz);
		CircuitManager.watchNodes = 0;
		CircuitManager.watchSkipped = false;
		CircuitManager.watchNanos = 0;
		CircuitManager.watchHistory.clear();
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			int nodes = CircuitManager.watchNodes;
			boolean skipped = CircuitManager.watchSkipped;
			java.util.List<Long> history = new java.util.ArrayList<>(CircuitManager.watchHistory);
			java.util.List<Long> lastFive = history.subList(Math.max(0, history.size() - SOLVES), history.size());
			String times = lastFive.stream().map(n -> String.format("%.2f", n / 1e6)).collect(java.util.stream.Collectors.joining(", "));
			java.util.List<Long> sorted = lastFive.stream().sorted().toList();
			long median = sorted.isEmpty() ? Long.MAX_VALUE : sorted.get(sorted.size() / 2);
			double ms = median / 1e6;
			dev.wildcatter.block.ThreePhaseHeaterBlockEntity heater = (dev.wildcatter.block.ThreePhaseHeaterBlockEntity) helper.getLevel().getBlockEntity(abs(helper, last, U, hz));
			String reading = read(helper, last, U, hz);
			log(scene, nodes + " nodes, last " + SOLVES + " solves " + times + " ms, median " + String.format("%.2f", ms) + " ms (cap " + dev.wildcatter.Tuning.MAX_CIRCUIT_NODES + "); heater " + reading);
			CircuitManager.watchPos = null;
			check(helper, nodes > OLD_NODE_CAP && nodes <= dev.wildcatter.Tuning.MAX_CIRCUIT_NODES,
					"the grid should be one group past the old " + OLD_NODE_CAP + "-node cap and inside the new one: " + nodes + " nodes");
			check(helper, !skipped, "the group should be simulated, not skipped as over the cap: " + nodes + " nodes");
			check(helper, lit(helper, last, U, hz), "the heater at the far end should run: " + reading);
			double volts = Voltage.INDUSTRIAL.lineToLine();
			check(helper, GridSceneKit.near(heater.watts(), dev.wildcatter.Tuning.THREE_PHASE_HEATER_WATTS, 0.2),
					"the heater should draw about its rating at " + String.format("%.0f", volts) + " V line to line: " + reading);
			check(helper, lastFive.size() == SOLVES, "the grid should have been solved at least " + SOLVES + " times: " + history.size());
			// the median of five consecutive solves, against SOLVE_LIMIT_NANOS: robust to one slow tick (a GC pause) without hiding a real slowdown
			check(helper, median < SOLVE_LIMIT_NANOS, "a solve of the radial grid should stay under " + SOLVE_LIMIT_NANOS / 1_000_000 + " ms (median of the last " + SOLVES + "): " + times + " ms");
			clearScene(helper, -2, -6, last + 3, BRANCH_LENGTH + 3, 0, U + 4);
			log(scene, "ok: " + nodes + " nodes, median " + String.format("%.2f", ms) + " ms (" + times + "), heater " + String.format("%.0f", heater.watts()) + " W");
			helper.succeed();
		}));
	}

	/** Takes the scene down before it succeeds (as OilfieldScenes does): everything between the corners back to air. */
	private static void clearScene(GameTestHelper helper, int x1, int z1, int x2, int z2, int y1, int y2) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = x1; x <= x2; x++) {
			for (int z = z1; z <= z2; z++) {
				for (int y = y1; y <= y2; y++) {
					at.set(abs(helper, x, y, z));
					if (!helper.getLevel().getBlockState(at).isAir()) {
						helper.getLevel().removeBlockEntity(at);
						helper.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
					}
				}
			}
		}
	}
}
