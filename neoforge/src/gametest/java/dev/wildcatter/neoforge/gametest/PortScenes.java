package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.entity;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.BoilerBlockEntity;
import dev.wildcatter.block.PipeBlock;
import dev.wildcatter.block.PumpBlock;
import dev.wildcatter.block.SteamTurbineBlock;
import dev.wildcatter.block.SteamTurbineBlockEntity;
import dev.wildcatter.block.WireShape;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Voltage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Real ports only (docs/ports.md, Tim 2026-12-02): {@code machine_ports}: a pipe on the pump's discharge (its top) fills a boiler and
 * one on its side does not; a cable on the turbine's terminal box face lands and one on another face does not; the readouts name the
 * ports; the injection pump's suction and discharge are on its main column only, where they are drawn.
 */
final class PortScenes {
	private PortScenes() {
	}

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("machine_ports", PortScenes::machinePorts);
		out.put("machine_port_faces", PortScenes::portFaces);
		out.put("slurry_nozzles", PortScenes::slurryNozzles);
		return out;
	}

	static void machinePorts(GameTestHelper helper) {
		for (int x = -1; x <= 8; x++) {
			for (int z = -1; z <= 7; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
		// the set (facing north, its terminal box on its east side) and its cable to a pump facing south (its box on its west side)
		WrenchScenes.starterSet(helper, 0);
		put(helper, "single_phase_cable", 2, 2, 0);
		put(helper, "single_phase_cable", 3, 2, 0);
		for (BlockPos stone : new BlockPos[] {new BlockPos(3, 1, 0), new BlockPos(5, 1, 0), new BlockPos(4, 1, -1), new BlockPos(4, 1, 1)}) {
			helper.setBlock(stone, Blocks.STONE);
		}
		helper.setBlock(4, 1, 0, Blocks.WATER);
		helper.setBlock(new BlockPos(4, 2, 0), WildcatterBlocks.PUMP.defaultBlockState().setValue(PumpBlock.FACING, Direction.SOUTH));
		// the discharge: up, then south to the first boiler's feed nozzle (a boiler facing east: its left, north, side)
		put(helper, "pipe", 4, 3, 0);
		put(helper, "pipe", 4, 3, 1);
		GridSceneKit.place(helper, WildcatterBlocks.BOILER, 4, 3, 2, Direction.EAST);
		// a pipe on the pump's east side (not a port) to the second boiler's feed nozzle (a boiler facing north: its west side)
		put(helper, "pipe", 5, 2, 0);
		GridSceneKit.place(helper, WildcatterBlocks.BOILER, 6, 2, 0, Direction.NORTH);
		// a second turbine: cable on its terminal face (east) and on its back (south)
		helper.setBlock(new BlockPos(1, 2, 4), WildcatterBlocks.STEAM_TURBINE.defaultBlockState().setValue(SteamTurbineBlock.FACING, Direction.NORTH));
		put(helper, "single_phase_cable", 2, 2, 4);
		put(helper, "single_phase_cable", 1, 2, 5);
		// an injection pump facing north (x 10-11, z 0-5): its suction and discharge only on its main column (x 10), where they are drawn
		for (int x = 10; x <= 11; x++) {
			for (int z = 0; z <= 5; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
		GridSceneKit.place(helper, dev.wildcatter.OilGasBlocks.INJECTION_PUMP, 10, 1, 0, Direction.NORTH);
		helper.runAfterDelay(5, () -> {
			dev.wildcatter.block.InjectionPumpBlockEntity injection = entity(helper, 10, 1, 0, dev.wildcatter.block.InjectionPumpBlockEntity.class);
			check(helper, injection.pipePort(GridSceneKit.abs(helper, 10, 1, 5), Direction.SOUTH, PipeBlock.Kind.GAS)
					&& !injection.pipePort(GridSceneKit.abs(helper, 11, 1, 5), Direction.SOUTH, PipeBlock.Kind.GAS),
					"the injection pump's suction is the back face of its main column's cell only, where its stub is drawn");
			check(helper, injection.pipePort(GridSceneKit.abs(helper, 10, 1, 3), Direction.UP, PipeBlock.Kind.GAS)
					&& !injection.pipePort(GridSceneKit.abs(helper, 11, 1, 3), Direction.UP, PipeBlock.Kind.GAS),
					"and its discharge the top of its main column's cell by the thrust chamber only");
			check(helper, PipeBlock.end(helper.getBlockState(new BlockPos(4, 3, 0)), Direction.DOWN) == PipeBlock.End.FLANGE, "the pipe on the pump's top meets its discharge flange");
			check(helper, PipeBlock.end(helper.getBlockState(new BlockPos(4, 3, 1)), Direction.SOUTH) == PipeBlock.End.FLANGE, "and the boiler's feed nozzle");
			BlockState side = helper.getBlockState(new BlockPos(5, 2, 0));
			check(helper, PipeBlock.end(side, Direction.WEST) == PipeBlock.End.NONE, "a pipe on the pump's side draws no arm to it: " + side);
			check(helper, PipeBlock.end(side, Direction.EAST) == PipeBlock.End.FLANGE, "but meets the second boiler's feed nozzle: " + side);
			BlockState landed = helper.getBlockState(new BlockPos(2, 2, 4));
			check(helper, landed.getValue(WireShape.ARMS.get(Direction.WEST)), "a cable on the turbine's terminal box face lands");
			check(helper, WireShape.terminals(helper.getLevel(), GridSceneKit.abs(helper, 2, 2, 4), landed) == 1 << Direction.WEST.ordinal(), "on its gland");
			check(helper, !helper.getBlockState(new BlockPos(1, 2, 5)).getValue(WireShape.ARMS.get(Direction.NORTH)), "a cable on the turbine's back does not");
			SteamTurbineBlockEntity turbine = entity(helper, 1, 2, 4, SteamTurbineBlockEntity.class);
			check(helper, turbine.hasPort(Direction.EAST, Conductor.A, Voltage.LOW) && !turbine.hasPort(Direction.SOUTH, Conductor.A, Voltage.LOW), "terminals on the box face only");
			String reading = read(helper, 1, 2, 4);
			check(helper, reading.endsWith("exhaust: west, terminal box: east"), "the turbine's readout names its ports: " + reading);
			String pump = read(helper, 4, 2, 0);
			check(helper, pump.endsWith("discharge: top, terminal box: west"), "the pump's readout names its ports: " + pump);
			String boiler = read(helper, 6, 2, 0);
			check(helper, boiler.endsWith("feedwater: west side of the bottom"), "the boiler's readout names its feed: " + boiler);
			helper.runAfterDelay(600, () -> {
				double first = entity(helper, 4, 3, 2, BoilerBlockEntity.class).waterLevel();
				double second = entity(helper, 6, 2, 0, BoilerBlockEntity.class).waterLevel();
				check(helper, first > 0.05, "the pump fills the boiler on its discharge: " + first + "; " + read(helper, 4, 2, 0));
				check(helper, second == 0, "and not the one piped to its side: " + second);
				log("machine_ports", "ok: " + first + " / " + second + " | " + read(helper, 4, 2, 0));
				helper.succeed();
			});
		});
	}

	/**
	 * Every face of every cell of one machine, set facing north, that a pipe of {@code kind} joins: "x,y,z face", from its main cell.
	 * With no kind, every outer face of the machine.
	 */
	private static String faces(GameTestHelper helper, String id, PipeBlock.Kind kind) {
		BlockPos main = GridSceneKit.abs(helper, 4, 12, 4);
		net.minecraft.world.level.block.Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(dev.wildcatter.Wildcatter.id(id));
		check(helper, block != Blocks.AIR, "no such block: " + id);
		if (block instanceof dev.wildcatter.multiblock.BigPart) {
			GridSceneKit.place(helper, block, 4, 12, 4, Direction.NORTH);
		} else {
			helper.getLevel().setBlock(main, block.defaultBlockState(), 3);   // a single block faces north as it comes
		}
		java.util.List<BlockPos> cells = new java.util.ArrayList<>();
		for (BlockPos at : BlockPos.betweenClosed(main.offset(-2, -1, -2), main.offset(16, 20, 16))) {
			BlockState state = helper.getLevel().getBlockState(at);
			if (state.getBlock() == block) {
				cells.add(at.immutable());
			}
		}
		java.util.List<String> out = new java.util.ArrayList<>();
		for (BlockPos cell : cells) {
			for (Direction face : Direction.values()) {
				if (!cells.contains(cell.relative(face)) && (kind == null || PipeBlock.port(helper.getLevel(), cell, face, kind))) {
					out.add((cell.getX() - main.getX()) + "," + (cell.getY() - main.getY()) + "," + (cell.getZ() - main.getZ()) + " " + face.getName());
				}
			}
		}
		for (BlockPos cell : cells) {
			helper.getLevel().setBlock(cell, Blocks.AIR.defaultBlockState(), 2 | 16);
		}
		java.util.Collections.sort(out);
		return String.join("; ", out);
	}

	/** Phase 24a (docs/ports.md): every machine that takes a pipe takes it on its real faces and no others. */
	static void portFaces(GameTestHelper helper) {
		PipeBlock.Kind gas = PipeBlock.Kind.GAS, water = PipeBlock.Kind.WATER;
		java.util.List<String> wrong = new java.util.ArrayList<>();
		java.util.function.BiConsumer<String, String> expect = (key, want) -> {
			String[] k = key.split(" ");
			String got = faces(helper, k[0], k[1].equals("water") ? water : k[1].equals("slurry") ? PipeBlock.Kind.SLURRY : gas);
			log("machine_port_faces", key + " = " + got);
			if ("*".equals(want)) {   // every outer face, as before real ports (pump water until 25b, an adjacency machine until 25c)
				want = faces(helper, k[0], null);
			}
			if (want != null && !want.equals(got)) {
				wrong.add(key + ": " + got + " (wanted " + want + ")");
			}
		};
		expect.accept("firebox gas", "0,0,0 south");
		expect.accept("firebox water", "");
		expect.accept("day_tank water", "0,0,0 east; 0,0,0 north; 0,0,0 south; 0,0,0 west");
		expect.accept("oil_wellhead gas", "0,0,0 north");
		expect.accept("gas_wellhead gas", "0,0,0 north");
		expect.accept("disposal_wellhead gas", "0,0,0 north");
		expect.accept("mud_tanks water", "0,0,11 west");
		expect.accept("mud_tanks gas", "0,0,10 west");   // the oil-mud diesel fill (Tim 2026-12-13)
		expect.accept("genset_gas_engine gas", "0,0,0 north");
		expect.accept("genset_gas_engine water", "");
		expect.accept("fuel_tank gas", "4,0,0 north");
		expect.accept("genset_diesel_engine gas", "");
		expect.accept("radiator gas", "");
		expect.accept("decant_tower gas", "0,0,0 north");
		expect.accept("decant_tower slurry", "0,0,0 north");
		expect.accept("decant_tower water", "0,0,0 down");
		expect.accept("boiler_burner gas", "0,0,0 north");
		expect.accept("boiler_burner water", "");
		for (String id : new String[] {"tower_basin water", "condenser water", "gas_compressor gas", "teg_dehydrator gas", "ngl_chiller gas",
				"refrigeration_compressor gas", "stabilizer gas", "lpg_bullet gas", "topping_column gas", "topping_heater gas", "topping_skid gas",
				"atmospheric_column gas", "crude_heater gas", "desalter gas", "crude_charge_pump gas", "side_strippers gas", "overhead_condenser gas",
				"cracking_furnace gas", "quench_tower gas", "cracked_gas_compressor gas", "cold_box gas", "polyethylene_reactor gas", "pelletizer gas",
				"gas_turbine gas", "aero_turbine gas", "filter_separator gas", "regulator_skid gas", "meter_building gas", "ultrasonic_meter_run gas",
				"pipeline_tap gas"}) {
			expect.accept(id, null);
		}
		// Phase 25a (docs/phase25-real-nozzles.md): one part of each later plant's block class. Steel and slurry pipe only at its
		// outlets and the inlet faces it draws on; pump water on any face of a part that uses it, as before (until 25b); a part found
		// by adjacency (the centrifuge) on any face, as before (until 25c).
		for (String[] want : PHASE_25A) {
			expect.accept(want[0], want[1]);
		}
		check(helper, wrong.isEmpty(), String.join(" | ", wrong));
		helper.succeed();
	}

	/** Phase 25a's expected faces: "id kind", then every face of every cell that joins it (filled from the first logged run, checked by hand). */
	private static final String[][] PHASE_25A = {
		{"converter gas", "0,0,0 north; 1,0,0 north; 2,0,0 north; 3,0,0 north; 4,0,0 north"},
		{"final_absorber gas", "0,0,2 south; 1,0,2 south; 2,0,2 south"},
		{"converter water", ""},
		{"leach_tank water", ""},
		{"final_absorber water", "*"},
		{"an_neutraliser gas", "0,0,2 south; 1,0,2 south; 2,0,0 east; 2,0,1 east; 2,0,2 east; 2,0,2 south"},
		{"digester gas", "0,0,0 north; 1,0,0 north; 2,0,0 north; 3,0,0 north; 4,0,0 east; 4,0,0 north; 4,0,1 east; 4,0,2 east; 4,0,3 east; 4,0,4 east"},
		{"digester slurry", "0,0,0 north; 1,0,0 north; 2,0,0 north; 3,0,0 north; 4,0,0 east; 4,0,0 north; 4,0,1 east; 4,0,2 east; 4,0,3 east; 4,0,4 east"},
		{"digester water", "*"},
		{"borax_dissolver gas", "2,0,0 east; 2,0,1 east; 2,0,2 east"},
		{"borax_dissolver water", "*"},
		{"tar_still gas", "0,0,0 north; 0,0,2 south; 1,0,0 north; 2,0,0 east; 2,0,0 north; 2,0,1 east; 2,0,2 east; 2,0,2 south"},
		{"chlorine_train gas", "0,0,0 north; 0,0,9 south; 1,0,0 north; 1,0,9 south; 2,0,0 north; 2,0,9 south; 3,0,0 north; 3,0,1 east; 3,0,9 south"},
		{"chlorine_train slurry", "3,0,1 east"},
		{"hf_column gas", "0,0,0 north; 0,0,1 south; 1,0,0 north; 1,0,1 south"},
		{"reduction_reactor gas", "2,0,0 east; 2,0,1 east; 2,0,2 east"},
		{"feed_station gas", "0,0,4 south; 1,0,4 south; 2,0,4 south"},
		{"centrifuge gas", "*"},
		{"moly_roaster gas", "1,0,2 south; 2,0,0 east; 2,0,1 east; 2,0,2 east"},
		{"helium_recovery_unit gas", "0,0,0 north; 1,0,0 north; 2,0,0 north"},
		{"spent_fuel_pool gas", "0,0,0 west; 0,0,1 west; 0,0,2 west; 0,0,3 west; 3,0,0 east; 3,0,1 east; 3,0,2 east; 3,0,3 east"},
		{"spent_fuel_pool water", "*"},
		{"leach_tank gas", "0,0,0 north; 0,0,7 south; 1,0,0 north; 1,0,7 south; 2,0,0 north; 2,0,7 south; 3,0,0 north; 3,0,7 south; 4,0,0 north; 4,0,7 south; 5,0,0 north; 5,0,7 south; 6,0,0 north; 6,0,7 south; 7,0,0 east; 7,0,0 north; 7,0,1 east; 7,0,2 east; 7,0,3 east; 7,0,4 east; 7,0,5 east; 7,0,6 east; 7,0,7 east; 7,0,7 south"},
		{"sag_mill water", "*"},
		{"sag_mill gas", "0,0,4 south; 1,0,4 south; 2,0,4 south; 3,0,4 south; 4,0,4 south; 5,0,4 south; 6,0,4 south"},
		{"barite_mill gas", "0,0,0 north; 1,0,0 north; 2,0,0 east; 2,0,0 north; 2,0,1 east; 2,0,2 east; 2,0,3 east"},
		{"chlorine_leach_reactor gas", "0,0,0 north; 1,0,0 north; 2,0,0 north"},
		{"storage_compressor gas", "0,0,0 north; 0,0,5 south; 1,0,0 north; 1,0,5 south; 2,0,0 north; 2,0,5 south"},
		{"storage_compressor slurry", ""},
		{"phosphoric_reactor gas", "0,0,0 north; 0,0,7 south; 1,0,0 north; 1,0,7 south; 2,0,0 north; 2,0,7 south; 3,0,0 north; 3,0,7 south; 4,0,0 north; 4,0,7 south; 5,0,0 north; 5,0,7 south; 6,0,0 north; 6,0,7 south; 7,0,0 north; 7,0,7 south"},
		{"phosphoric_reactor slurry", "0,0,0 north; 0,0,7 south; 1,0,0 north; 1,0,7 south; 2,0,0 north; 2,0,7 south; 3,0,0 north; 3,0,7 south; 4,0,0 north; 4,0,7 south; 5,0,0 north; 5,0,7 south; 6,0,0 north; 6,0,7 south; 7,0,0 north; 7,0,7 south"},
		{"fume_treatment_centre gas", "0,0,0 west"},
		{"rhr_heat_exchanger gas", "0,0,0 north; 0,0,1 south; 1,0,0 north; 1,0,1 south"},
		{"turbine_valve_chest gas", "0,3,0 up; 0,3,1 up; 0,3,2 up; 1,3,0 up; 1,3,1 up; 1,3,2 up; 2,3,0 up; 2,3,1 up; 2,3,2 up"},
		{"main_condenser gas", "0,0,0 north; 0,0,7 south; 1,0,0 north; 1,0,7 south; 2,0,0 north; 2,0,7 south; 3,0,0 north; 3,0,7 south; 4,0,0 north; 4,0,7 south; 5,0,0 north; 5,0,7 south"},
		{"natural_draft_tower gas", "0,2,0 up; 0,2,1 up; 0,2,2 up; 0,2,3 up; 1,2,0 up; 1,2,1 up; 1,2,2 up; 1,2,3 up; 2,2,0 up; 2,2,1 up; 2,2,2 up; 2,2,3 up; 3,2,0 up; 3,2,1 up; 3,2,2 up; 3,2,3 up"},
		{"natural_draft_tower water", "*"},
		{"ix_columns gas", "0,0,0 north; 0,0,3 south; 1,0,0 north; 1,0,3 south; 2,0,0 north; 2,0,3 south; 3,0,0 north; 3,0,3 south; 4,0,0 north; 4,0,3 south; 5,0,0 north; 5,0,3 south; 6,0,0 north; 6,0,3 south; 7,0,0 east; 7,0,0 north; 7,0,1 east; 7,0,2 east; 7,0,3 east; 7,0,3 south"},
		{"chlorinator gas", "2,0,0 east; 2,0,1 east; 2,0,2 east"},
		{"bess_container gas", ""},
		{"bess_container water", "*"},
		{"pressurizer_relief_tank gas", ""},
		{"cask_loading_station gas", ""},
	};

	/**
	 * Phase 25a's pipe kind fix (docs/phase25-real-nozzles.md, item 6): the 600 mm slurry pipe, which carries no gas, joins no gas
	 * nozzle or gas inlet (it joined any of them before); it still joins a slurry inlet, and steel pipe joins both.
	 */
	static void slurryNozzles(GameTestHelper helper) {
		for (int x = -1; x <= 18; x++) {
			for (int z = -1; z <= 18; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
		// a gas compressor: its suction (gas inlet, the north face of its front bottom cells) and its discharge (compressed gas)
		check(helper, faces(helper, "gas_compressor", PipeBlock.Kind.SLURRY).isEmpty(), "a slurry pipe joins none of the gas compressor's gas nozzles");
		check(helper, !faces(helper, "gas_compressor", PipeBlock.Kind.GAS).isEmpty(), "steel pipe joins the gas compressor's nozzles");
		// the acid plant's converter: burner gas in, SO3 gas out: no slurry face at all
		check(helper, faces(helper, "converter", PipeBlock.Kind.SLURRY).isEmpty(), "a slurry pipe joins none of the converter's gas nozzles");
		// the digester (alumina): bauxite slurry in at its north face; steam and caustic on its east face; both take a slurry pipe
		String slurry = faces(helper, "digester", PipeBlock.Kind.SLURRY), steel = faces(helper, "digester", PipeBlock.Kind.GAS);
		log("slurry_nozzles", "digester slurry = " + slurry + " | steel = " + steel);
		check(helper, !slurry.isEmpty() && slurry.equals(steel), "the digester's slurry and liquor faces take a slurry pipe as steel pipe: " + slurry + " / " + steel);
		// in the world: a slurry pipe against the gas compressor's suction draws no arm and is no port of it; steel pipe there does
		GridSceneKit.place(helper, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(dev.wildcatter.Wildcatter.id("gas_compressor")), 4, 1, 4, Direction.NORTH);
		put(helper, "slurry_pipe", 4, 1, 3);
		put(helper, "slurry_pipe", 4, 1, 2);
		BlockPos pipe = GridSceneKit.abs(helper, 4, 1, 3);
		check(helper, PipeBlock.end(helper.getLevel().getBlockState(pipe), Direction.SOUTH) == PipeBlock.End.NONE, "the slurry pipe draws no arm into the gas compressor's suction");
		check(helper, dev.wildcatter.block.Lines.line(helper.getLevel(), pipe).ports().isEmpty(), "the gas compressor is no port of the slurry run");
		put(helper, "gas_line", 4, 1, 3);
		put(helper, "gas_line", 4, 1, 2);
		check(helper, PipeBlock.end(helper.getLevel().getBlockState(pipe), Direction.SOUTH) != PipeBlock.End.NONE, "steel pipe draws its arm into the suction");
		check(helper, !dev.wildcatter.block.Lines.line(helper.getLevel(), pipe).ports().isEmpty(), "the gas compressor is a port of the steel run");
		// the readout names the ports, as the Phase 24a machines' do
		net.minecraft.world.level.block.entity.BlockEntity compressor = dev.wildcatter.multiblock.BigParts.entity(helper.getLevel(), GridSceneKit.abs(helper, 4, 1, 4));
		String named = dev.wildcatter.block.PipePorts.named(compressor, ((dev.wildcatter.energy.Inspectable) compressor).inspect()).getString();
		log("slurry_nozzles", named);
		check(helper, named.contains("ports: north inlet; south compressed gas"), "the gas compressor's readout names its ports: " + named);
		check(helper, dev.wildcatter.item.PowerMeterItem.reading((dev.wildcatter.energy.Inspectable) compressor).getString().equals(named), "a Power Meter names them too");
		log("slurry_nozzles", "ok");
		helper.succeed();
	}
}
