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

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.ConductorColours;
import dev.wildcatter.block.InsulatorBlock;
import dev.wildcatter.block.InsulatorBlockEntity;
import dev.wildcatter.block.LoadBlock;
import dev.wildcatter.block.MultiCableBlockEntity;
import dev.wildcatter.block.ServiceDrop;
import dev.wildcatter.block.ThinWires;
import dev.wildcatter.block.TransformerBlock;
import dev.wildcatter.block.WireShape;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.energy.ElectricalStandard;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.item.SpoolItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Thin wires and the triplex service drop (docs/thin-wires-plan.md, Tim 2026-12-16): drawing only, so these check the blockstates and
 * shapes the drawing follows, and that nothing electrical changed.
 * <ul>
 * <li>{@code thin_one_hot_turbine}: a campfire turbine's hot, through single-phase cable, on cable_lv lights a lamp: the run draws ONE_HOT in the world's colours;
 * the turbine taken away, the dead run keeps its look (DECIDED T2 (b)).</li>
 * <li>{@code thin_two_hots_split_phase}: cable_lv from a pole transformer's 120/240 V legs draws TWO_HOTS (NA) or the cable (IEC, T8 (b)).</li>
 * <li>{@code thin_three_phase_cable}: cable_lv on a dry-type's 208Y/120 V side, set thin beforehand, goes back to the chunky cable.</li>
 * <li>{@code thin_old_save_default}: what a block from an older save loads as (cable_lv and branch_cable the cable, single-phase cable
 * one hot), an unpowered run stays so, and the 480 V cables have no look at all (T1 (b)).</li>
 * <li>{@code thin_gauge}: the strand and the outline follow the gauge (T6 (a), T7 (b)): a thin run's outline is its strands' box, at
 * least 2 px.</li>
 * <li>{@code service_drop_bundle}: three low-tier spans (A, N, B) between the same two racks bundle as triplex; B parts and it is duplex;
 * the neutral parts and nothing is bundled; a C alongside means no bundle. Each span stays its own conductor.</li>
 * <li>{@code names_no_placeholder}: no block or item name of the mod shows a raw "%s", in either standard, and each wire block's name
 * gives its colour in that standard, as its item's does.</li>
 * <li>{@code insulator_colours}: insulators and cable terminations take the world's colours when placed, in either standard, and within
 * a second or a solve when an older save or a command set them otherwise; stepping one keeps them; and a survey from a world of the
 * other standard still stands (§9).</li>
 * </ul>
 */
final class ThinWireScenes {
	private ThinWireScenes() {
	}

	private static final int U = 1;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("thin_one_hot_turbine", ThinWireScenes::oneHot);
		out.put("thin_two_hots_split_phase", ThinWireScenes::twoHots);
		out.put("thin_three_phase_cable", ThinWireScenes::threePhase);
		out.put("thin_old_save_default", ThinWireScenes::oldSave);
		out.put("thin_gauge", ThinWireScenes::gauge);
		out.put("service_drop_bundle", ThinWireScenes::serviceDrop);
		out.put("names_no_placeholder", ThinWireScenes::names);
		out.put("insulator_colours", ThinWireScenes::insulatorColours);
		return out;
	}

	private static BlockState at(GameTestHelper helper, int x, int y, int z) {
		return helper.getLevel().getBlockState(abs(helper, x, y, z));
	}

	private static ThinWires.Look look(GameTestHelper helper, int x, int y, int z) {
		return WireShape.look(at(helper, x, y, z));
	}

	private static void state(GameTestHelper helper, String text, int x, int y, int z) {
		try {
			helper.getLevel().setBlock(abs(helper, x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState(), 3);
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalArgumentException(text, e);
		}
	}

	private static ConductorColours.Colours expectedColours() {
		return ConductorColours.Colours.active();
	}

	// ---- names_no_placeholder --------------------------------------------------------------------------------------------------------
	private static final java.util.regex.Pattern PLACEHOLDER = java.util.regex.Pattern.compile("%(\\d+\\$)?[a-zA-Z]");

	/** Every name as the game asks for it: a crane's lift text, a blueprint's tooltip and a look-at tooltip all read {@code Block#getName}. */
	static void names(GameTestHelper helper) {
		ElectricalStandard world = ElectricalStandard.active();
		try {
			for (ElectricalStandard standard : ElectricalStandard.values()) {
				ElectricalStandard.setActive(standard);   // and back before this tick ends: nothing else runs in between
				ConductorColours.Colours colours = ConductorColours.Colours.of(standard);
				int blocks = 0, wires = 0, items = 0;
				for (net.minecraft.world.level.block.Block block : BuiltInRegistries.BLOCK) {
					if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(dev.wildcatter.Wildcatter.MOD_ID)) {
						continue;
					}
					blocks++;
					String name = block.getName().getString();
					check(helper, !PLACEHOLDER.matcher(name).find(), standard + ": a block's name shows a raw placeholder: " + name);
					if (block instanceof dev.wildcatter.block.CableBlock) {
						wires++;
						String colour = ConductorColours.name(colours, dev.wildcatter.block.CableBlock.conductorOf(block.defaultBlockState()));
						check(helper, name.contains(", " + colour + " ("), standard + ": a wire's name should give its colour, " + colour + ": " + name);
						String item = new net.minecraft.world.item.ItemStack(block).getHoverName().getString();
						check(helper, item.startsWith(name + ", "), standard + ": its item should be named the same, with its size: " + name + " | " + item);
					}
				}
				for (net.minecraft.world.item.Item item : BuiltInRegistries.ITEM) {
					if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(dev.wildcatter.Wildcatter.MOD_ID)) {
						items++;
						String name = new net.minecraft.world.item.ItemStack(item).getHoverName().getString();
						check(helper, !PLACEHOLDER.matcher(name).find(), standard + ": an item's name shows a raw placeholder: " + name);
					}
				}
				log("names_no_placeholder", standard + ": " + blocks + " blocks (" + wires + " wires) and " + items + " items, no raw placeholder; "
						+ WildcatterBlocks.WIRE_HOT.getName().getString() + ", " + WildcatterBlocks.WIRE_NEUTRAL.getName().getString());
				check(helper, wires == 22, "the 22 wires and lines should all be checked: " + wires);
				String hot = WildcatterBlocks.WIRE_HOT.getName().getString();
				check(helper, hot.equals(standard == ElectricalStandard.IEC ? "Bare Wire, brown (LV)" : "Bare Wire, black (LV)"), standard + ": the bare hot's name: " + hot);
			}
		} finally {
			ElectricalStandard.setActive(world);
		}
		helper.succeed();
	}

	// ---- insulator_colours -----------------------------------------------------------------------------------------------------------
	private static BlockState placed(GameTestHelper helper, net.minecraft.world.level.block.Block block, BlockPos on) {
		var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(on), Direction.UP, on, false);
		var context = new net.minecraft.world.item.context.BlockPlaceContext(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND,
				new net.minecraft.world.item.ItemStack(block), hit);
		return block.getStateForPlacement(context);
	}

	static void insulatorColours(GameTestHelper helper) {
		floor(helper, 0, 0, 14, 6);
		var level = helper.getLevel();
		put(helper, "pole", 2, 1, 2);
		// placed from its item, in each standard
		ElectricalStandard world = ElectricalStandard.active();
		try {
			for (ElectricalStandard standard : ElectricalStandard.values()) {
				ElectricalStandard.setActive(standard);   // and back before this tick ends
				ConductorColours.Colours want = ConductorColours.Colours.of(standard);
				BlockState pin = placed(helper, WildcatterBlocks.INSULATOR_DIST, abs(helper, 2, 1, 2));
				check(helper, pin != null && pin.getValue(WireShape.COLOURS) == want, standard + ": a placed insulator's cap: " + pin);
				BlockState cold = placed(helper, WildcatterBlocks.TERMINATION_DIST, abs(helper, 6, 0, 2));
				check(helper, cold != null && cold.getValue(WireShape.COLOURS) == want, standard + ": a placed cold-shrink termination's tape: " + cold);
				BlockState column = placed(helper, WildcatterBlocks.TERMINATION_HV, abs(helper, 10, 0, 2));
				check(helper, column != null && column.getValue(WireShape.COLOURS) == want, standard + ": a placed 138 kV termination's tape: " + column);
			}
		} finally {
			ElectricalStandard.setActive(world);
		}
		// set with the other standard's colours, as a command or a save from before can leave them
		ConductorColours.Colours other = expectedColours() == ConductorColours.Colours.NA ? ConductorColours.Colours.IEC : ConductorColours.Colours.NA;
		BlockPos pin = abs(helper, 2, 2, 2);
		level.setBlock(pin, WildcatterBlocks.INSULATOR_DIST.defaultBlockState().setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, Conductor.B).setValue(WireShape.COLOURS, other), 3);
		put(helper, "cable_dist", 6, 1, 2);
		BlockPos cold = abs(helper, 6, 2, 2);
		level.setBlock(cold, WildcatterBlocks.TERMINATION_DIST.defaultBlockState().setValue(WireShape.COLOURS, other), 3);
		put(helper, "cable_hv", 10, 1, 2);
		BlockPos column = abs(helper, 10, 2, 2);
		BlockState columnState = WildcatterBlocks.TERMINATION_HV.defaultBlockState().setValue(WireShape.COLOURS, other);
		level.setBlock(column, columnState, 3);
		dev.wildcatter.multiblock.BigParts.grow(level, column, columnState);
		helper.runAfterDelay(40, () -> {
			for (BlockPos at : List.of(pin, cold, column, column.above())) {
				BlockState there = level.getBlockState(at);
				log("insulator_colours", there.toString());
				check(helper, there.hasProperty(WireShape.COLOURS) && there.getValue(WireShape.COLOURS) == expectedColours(), "it should take the world's colours: " + there);
			}
			// stepped with an empty hand: the next conductor, in the same colours
			var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
			for (BlockPos at : List.of(pin, cold, column)) {
				level.getBlockState(at).useWithoutItem(level, player, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), Direction.UP, at, false));
			}
			check(helper, level.getBlockState(pin).getValue(dev.wildcatter.block.CableBlock.CONDUCTOR) == Conductor.C
					&& level.getBlockState(cold).getValue(dev.wildcatter.block.TerminationBlock.CONDUCTOR) == Conductor.B
					&& level.getBlockState(column).getValue(dev.wildcatter.block.TerminationBlock.CONDUCTOR) == Conductor.B, "an empty hand should step each to its next conductor");
			for (BlockPos at : List.of(pin, cold, column, column.above())) {
				check(helper, level.getBlockState(at).getValue(WireShape.COLOURS) == expectedColours(), "stepped, it keeps the world's colours: " + level.getBlockState(at));
			}
			// a survey taken in a world of the other standard, or of a live thin run, still stands; another conductor's does not
			BlockState there = level.getBlockState(pin);
			check(helper, dev.wildcatter.blueprint.Surveys.standsAs(there, there.setValue(WireShape.COLOURS, other)), "an insulator surveyed in the other standard should stand");
			check(helper, !dev.wildcatter.blueprint.Surveys.standsAs(there, there.setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, Conductor.A)), "one on another conductor should not");
			BlockState cable = WildcatterBlocks.CABLE_LV.defaultBlockState();
			check(helper, dev.wildcatter.blueprint.Surveys.standsAs(cable, cable.setValue(WireShape.COLOURS, ConductorColours.Colours.IEC).setValue(WireShape.LOOK, ThinWires.Look.ONE_HOT)),
					"a thin cable surveyed live in an IEC world should stand dead in a North American one");
			helper.succeed();
		});
	}

	// ---- thin_one_hot_turbine --------------------------------------------------------------------------------------------------------
	static void oneHot(GameTestHelper helper) {
		floor(helper, -1, -2, 8, 3);
		helper.setBlock(0, 1, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		helper.setBlock(0, 2, 0, WildcatterBlocks.BOILER);
		helper.setBlock(1, 2, 0, WildcatterBlocks.STEAM_TURBINE);
		helper.getBlockEntity(new BlockPos(0, 2, 0), dev.wildcatter.block.BoilerBlockEntity.class).addWater(4000);
		// the turbine is a small three-phase set (208Y/120 V): single-phase cable off its box passes only the hot A and the neutral on
		put(helper, "single_phase_cable", 2, 2, 0);
		for (int x = 3; x <= 4; x++) {
			put(helper, "cable_lv", x, 2, 0);
		}
		helper.setBlock(5, 2, 0, WildcatterBlocks.ELECTRIC_LAMP);
		helper.runAfterDelay(200, () -> {
			MultiCableBlockEntity cable = entity(helper, 3, 2, 0, MultiCableBlockEntity.class);
			String readout = read(helper, 3, 2, 0);
			log("thin_one_hot_turbine", "lit " + at(helper, 5, 2, 0).getValue(LoadBlock.LIT) + " | " + at(helper, 3, 2, 0) + " | " + readout);
			check(helper, at(helper, 5, 2, 0).getValue(LoadBlock.LIT), "the lamp should light on cable_lv's hot and neutral: " + readout);
			check(helper, cable.amps(Conductor.A) > 0.2 && Math.abs(cable.amps(Conductor.N) - cable.amps(Conductor.A)) < 0.05,
					"its current goes out on A and back on N, as before: " + readout);
			for (int x = 2; x <= 4; x++) {   // the single-phase cable, and cable_lv on its one hot
				check(helper, look(helper, x, 2, 0) == ThinWires.Look.ONE_HOT, "one live hot: cable_lv at x " + x + " should draw ONE_HOT: " + at(helper, x, 2, 0));
				check(helper, at(helper, x, 2, 0).getValue(WireShape.COLOURS) == expectedColours(), "in the world's colours: " + at(helper, x, 2, 0));
			}
			// the source taken away: dead, it keeps the look it had
			helper.setBlock(1, 2, 0, Blocks.AIR);
			helper.runAfterDelay(60, () -> {
				MultiCableBlockEntity dead = entity(helper, 3, 2, 0, MultiCableBlockEntity.class);
				log("thin_one_hot_turbine", "dead | A " + dead.volts(Conductor.A) + " V | " + at(helper, 3, 2, 0));
				check(helper, dead.volts(Conductor.A) < 1.0, "with the turbine gone the run should be dead: " + dead.volts(Conductor.A));
				check(helper, look(helper, 3, 2, 0) == ThinWires.Look.ONE_HOT, "a dead run keeps its look: " + at(helper, 3, 2, 0));
				helper.succeed();
			});
		});
	}

	// ---- thin_two_hots_split_phase ---------------------------------------------------------------------------------------------------
	/** A genset, a 480 V pad-mount run backward to 12.47 kV, a 25 kVA pole unit, and cable_lv on its 120/240 V legs (PanelScenes' feed). */
	static void twoHots(GameTestHelper helper) {
		floor(helper, 0, -4, 24, 6);
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.PADMOUNT_480, 11, U, 0, Direction.NORTH);
		for (int x = 13; x <= 15; x++) {
			put(helper, "dist_wire_hot", x, U, 0);
		}
		put(helper, "pole", 16, U, -1);
		state(helper, "wildcatter:pole_transformer[facing=west]", 16, U, 0);
		put(helper, "cable_lv", 17, U, 0);
		put(helper, "cable_lv", 16, U, 1);
		put(helper, "cable_lv", 17, U, 1);
		for (int x = 18; x <= 21; x++) {
			put(helper, "cable_lv", x, U, 1);
		}
		put(helper, "electric_heater", 22, U, 1);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			MultiCableBlockEntity run = entity(helper, 20, U, 1, MultiCableBlockEntity.class);
			String readout = read(helper, 20, U, 1);
			log("thin_two_hots_split_phase", at(helper, 20, U, 1) + " | A " + run.volts(Conductor.A) + " B " + run.volts(Conductor.B) + " C " + run.volts(Conductor.C) + " | " + readout);
			double live = dev.wildcatter.Tuning.THIN_LIVE_SHARE * Voltage.LOW.nominal();
			check(helper, run.volts(Conductor.A) > live && run.volts(Conductor.B) > live && !(run.volts(Conductor.C) > live),
					"the pole unit's legs A and B should be live, C dead: " + readout);
			ThinWires.Look want = ElectricalStandard.active().splitPhase() ? ThinWires.Look.TWO_HOTS : ThinWires.Look.CABLE;
			for (int x = 18; x <= 21; x++) {
				check(helper, look(helper, x, U, 1) == want, "120/240 V on cable_lv should draw " + want + " at x " + x + ": " + at(helper, x, U, 1));
			}
			helper.succeed();
		}));
	}

	// ---- thin_three_phase_cable ------------------------------------------------------------------------------------------------------
	static void threePhase(GameTestHelper helper) {
		floor(helper, 0, -4, 20, 4);
		genset(helper, 10, U, 0);
		helper.getLevel().setBlock(abs(helper, 11, U, 0), WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(TransformerBlock.FACING, Direction.WEST), 3);
		for (int x = 12; x <= 15; x++) {
			// set thin by hand first: the solve must bring it back to the cable
			put(helper, "cable_lv", x, U, 0);
			helper.getLevel().setBlock(abs(helper, x, U, 0), at(helper, x, U, 0).setValue(WireShape.LOOK, ThinWires.Look.ONE_HOT), 3);
		}
		put(helper, "cable_lv", 16, U, 0);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(60, () -> {
			MultiCableBlockEntity run = entity(helper, 14, U, 0, MultiCableBlockEntity.class);
			String readout = read(helper, 14, U, 0);
			log("thin_three_phase_cable", at(helper, 14, U, 0) + " | A " + run.volts(Conductor.A) + " B " + run.volts(Conductor.B) + " C " + run.volts(Conductor.C) + " | " + readout);
			double live = dev.wildcatter.Tuning.THIN_LIVE_SHARE * Voltage.LOW.nominal();
			check(helper, run.volts(Conductor.A) > live && run.volts(Conductor.B) > live && run.volts(Conductor.C) > live,
					"the dry-type's 208Y/120 V side should put three live phases on the cable: " + readout);
			for (int x = 12; x <= 16; x++) {
				check(helper, look(helper, x, U, 0) == ThinWires.Look.CABLE, "three phases should draw the chunky cable at x " + x + ": " + at(helper, x, U, 0));
			}
			helper.succeed();
		}));
	}

	// ---- thin_old_save_default -------------------------------------------------------------------------------------------------------
	static void oldSave(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 4);
		// a block saved before thin wires has no look: it loads as the block's default
		check(helper, WireShape.look(WildcatterBlocks.CABLE_LV.defaultBlockState()) == ThinWires.Look.CABLE, "cable_lv should default to the cable");
		check(helper, WireShape.look(WildcatterBlocks.BRANCH_CABLE.defaultBlockState()) == ThinWires.Look.CABLE, "branch_cable should default to the cable");
		check(helper, WireShape.look(WildcatterBlocks.SINGLE_PHASE_CABLE.defaultBlockState()) == ThinWires.Look.ONE_HOT, "single-phase cable is always one hot");
		check(helper, WildcatterBlocks.CABLE_LV.defaultBlockState().getValue(WireShape.COLOURS) == ConductorColours.Colours.NA, "the colours default to NEC");
		// the 480 V cables are never thin (T1 (b)), nor busway or the medium-voltage cables
		for (String id : List.of("cable_industrial", "branch_cable_industrial", "busway", "cable_mv")) {
			BlockState s = BuiltInRegistries.BLOCK.getValue(dev.wildcatter.Wildcatter.id(id)).defaultBlockState();
			check(helper, !s.hasProperty(WireShape.LOOK), id + " should have no look");
		}
		put(helper, "cable_lv", 2, 1, 2);
		put(helper, "cable_lv", 3, 1, 2);
		state(helper, "wildcatter:branch_cable[axis=x]", 4, 1, 2);
		helper.runAfterDelay(60, () -> {
			log("thin_old_save_default", at(helper, 2, 1, 2) + " | " + at(helper, 4, 1, 2));
			check(helper, look(helper, 2, 1, 2) == ThinWires.Look.CABLE && look(helper, 4, 1, 2) == ThinWires.Look.CABLE,
					"a run that was never live keeps the cable: " + at(helper, 2, 1, 2) + " | " + at(helper, 4, 1, 2));
			check(helper, at(helper, 2, 1, 2).getValue(WireShape.COLOURS) == expectedColours(), "placed, it takes the world's colours: " + at(helper, 2, 1, 2));
			helper.succeed();
		});
	}

	// ---- thin_gauge ------------------------------------------------------------------------------------------------------------------
	static void gauge(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 4);
		put(helper, "single_phase_cable", 2, 1, 2);
		put(helper, "wire_hot", 5, 1, 2);
		helper.runAfterDelay(5, () -> {
			MultiCableBlockEntity cable = entity(helper, 2, 1, 2, MultiCableBlockEntity.class);
			StringBuilder seen = new StringBuilder();
			for (ConductorSize size : new ConductorSize[] {ConductorSize.AWG_12, ConductorSize.AWG_2, ConductorSize.AWG_4_0, ConductorSize.KCMIL_500}) {
				cable.setSize(size);
				BlockState s = at(helper, 2, 1, 2);
				int g = size.gauge().ordinal();
				check(helper, s.getValue(WireShape.GAUGE) == size.gauge(), size + " should draw at its gauge: " + s);
				double w = ThinWires.STRAND[g];
				AABB box = s.getShape(helper.getLevel(), abs(helper, 2, 1, 2)).bounds();
				// a lone piece runs north-south: its row across x (three strands), a strand high
				double across = Math.max(3 * w, ThinWires.MIN_OUTLINE) / 16.0;
				double high = Math.max(w, ThinWires.MIN_OUTLINE) / 16.0;
				seen.append(size).append(' ').append(box).append(" | ");
				check(helper, Math.abs(box.getXsize() - across) < 1e-6 && Math.abs(box.getYsize() - high) < 1e-6 && Math.abs(box.getZsize() - 1.0) < 1e-6,
						size + ": the outline should be the strands' box, at least 2 px: " + box + " want " + across + " x " + high);
				check(helper, s.getCollisionShape(helper.getLevel(), abs(helper, 2, 1, 2)).bounds().equals(box), "the collision should match the outline");
			}
			// a lone wire: 1 px at 12 AWG, its outline 2 px
			BlockState wire = at(helper, 5, 1, 2);
			AABB wireBox = wire.getShape(helper.getLevel(), abs(helper, 5, 1, 2)).bounds();
			log("thin_gauge", seen + "wire " + wireBox);
			check(helper, Math.abs(wireBox.getYsize() - 2 / 16.0) < 1e-6, "a 12 AWG wire's outline should be 2 px: " + wireBox);
			helper.succeed();
		});
	}

	// ---- service_drop_bundle ---------------------------------------------------------------------------------------------------------
	private static void rack(GameTestHelper helper, int x, int z, Conductor conductor) {
		put(helper, "pole", x, U, z);
		BlockState ins = WildcatterBlocks.INSULATOR_LV.defaultBlockState().setValue(InsulatorBlock.MOUNT, InsulatorBlock.Mount.LEGACY)
				.setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, conductor);
		helper.getLevel().setBlock(abs(helper, x, U + 1, z), ins, 3);
	}

	static void serviceDrop(GameTestHelper helper) {
		floor(helper, 0, -3, 16, 6);
		int[] zs = {-1, 0, 1};
		Conductor[] drop = {Conductor.A, Conductor.N, Conductor.B};
		for (int k = 0; k < 3; k++) {
			rack(helper, 2, zs[k], drop[k]);
			rack(helper, 14, zs[k], drop[k]);
		}
		// a three-phase line beside it, far enough not to count, and a C span that does
		rack(helper, 2, 5, Conductor.C);
		rack(helper, 14, 5, Conductor.C);
		helper.runAfterDelay(5, () -> {
			for (int k = 0; k < 3; k++) {
				SpoolItem.Result r = SpoolItem.connect(helper.getLevel(), abs(helper, 2, U + 1, zs[k]), abs(helper, 14, U + 1, zs[k]), Voltage.LOW, true, 1024);
				check(helper, r.ok(), drop[k] + " span should string: " + r);
			}
			SpoolItem.Result far = SpoolItem.connect(helper.getLevel(), abs(helper, 2, U + 1, 5), abs(helper, 14, U + 1, 5), Voltage.LOW, true, 1024);
			check(helper, far.ok(), "the C span 5 blocks off should string: " + far);
			BlockPos n1 = abs(helper, 2, U + 1, 0);
			BlockPos n2 = abs(helper, 14, U + 1, 0);
			BlockPos a1 = abs(helper, 2, U + 1, -1);
			BlockPos a2 = abs(helper, 14, U + 1, -1);
			BlockPos b1 = abs(helper, 2, U + 1, 1);
			BlockPos b2 = abs(helper, 14, U + 1, 1);
			int low = Voltage.LOW.ordinal();
			var level = helper.getLevel();
			List<ServiceDrop.Run> triplex = ServiceDrop.hots(level, n1, n2, low);
			log("service_drop_bundle", "triplex " + triplex.size() + " | A bundled " + ServiceDrop.bundled(level, Conductor.A, a1, a2, low));
			check(helper, triplex.size() == 2 && triplex.get(0).conductor() == Conductor.A && triplex.get(1).conductor() == Conductor.B,
					"A, N and B between the same racks should bundle as triplex: " + triplex.size());
			check(helper, ServiceDrop.bundled(level, Conductor.A, a1, a2, low) && ServiceDrop.bundled(level, Conductor.B, b2, b1, low),
					"both hots should be drawn in the neutral's bundle");
			// a second circuit's A on the same racks: drawn once in the bundle, once on its own, and never left out
			rack(helper, 2, -2, Conductor.A);
			rack(helper, 14, -2, Conductor.A);
			BlockPos a3 = abs(helper, 2, U + 1, -2);
			BlockPos a4 = abs(helper, 14, U + 1, -2);
			SpoolItem.Result second = SpoolItem.connect(level, a3, a4, Voltage.LOW, true, 1024);
			check(helper, second.ok(), "the second circuit's A should string: " + second);
			check(helper, ServiceDrop.bundled(level, Conductor.A, a1, a2, low) != ServiceDrop.bundled(level, Conductor.A, a3, a4, low),
					"of two A spans beside one neutral, exactly one should be drawn in its bundle");
			check(helper, ServiceDrop.hots(level, n1, n2, low).size() == 2, "the bundle still winds one A and one B");
			entity(helper, 2, U + 1, -2, InsulatorBlockEntity.class).removeSpanTo(a4);
			entity(helper, 14, U + 1, -2, InsulatorBlockEntity.class).removeSpanTo(a3);
			// each span is still its own conductor, on its own insulators
			for (int k = 0; k < 3; k++) {
				InsulatorBlockEntity e = entity(helper, 2, U + 1, zs[k], InsulatorBlockEntity.class);
				check(helper, e.spanCount() == 1 && e.conductor() == drop[k], "the " + drop[k] + " insulator keeps its one span: " + e.spanCount());
			}
			// B parts (as a burnt span does: gone from both ends): duplex
			entity(helper, 2, U + 1, 1, InsulatorBlockEntity.class).removeSpanTo(b2);
			entity(helper, 14, U + 1, 1, InsulatorBlockEntity.class).removeSpanTo(b1);
			List<ServiceDrop.Run> duplex = ServiceDrop.hots(level, n1, n2, low);
			check(helper, duplex.size() == 1 && duplex.get(0).conductor() == Conductor.A, "with B parted the bundle should be duplex, A alone: " + duplex.size());
			// the neutral parts: the hot is drawn on its own
			entity(helper, 2, U + 1, 0, InsulatorBlockEntity.class).removeSpanTo(n2);
			entity(helper, 14, U + 1, 0, InsulatorBlockEntity.class).removeSpanTo(n1);
			check(helper, !ServiceDrop.bundled(level, Conductor.A, a1, a2, low), "with the neutral parted, A should be drawn on its own");
			// a C alongside: three-phase, never bundled
			SpoolItem.Result n = SpoolItem.connect(level, n1, n2, Voltage.LOW, true, 1024);
			check(helper, n.ok(), "the neutral should string again: " + n);
			check(helper, ServiceDrop.hots(level, n1, n2, low).size() == 1, "strung again, duplex again");
			rack(helper, 2, 2, Conductor.C);
			rack(helper, 14, 2, Conductor.C);
			SpoolItem.Result c = SpoolItem.connect(level, abs(helper, 2, U + 1, 2), abs(helper, 14, U + 1, 2), Voltage.LOW, true, 1024);
			check(helper, c.ok(), "the near C span should string: " + c);
			check(helper, ServiceDrop.hots(level, n1, n2, low).isEmpty(), "with a C span alongside it is a three-phase line: no bundle");
			log("service_drop_bundle", "ok");
			helper.succeed();
		});
	}
}
