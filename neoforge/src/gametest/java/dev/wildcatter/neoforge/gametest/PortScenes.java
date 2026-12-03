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
}
