package dev.wildcatter.gametest;

import dev.wildcatter.Wildcatter;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.AttachedGear;
import dev.wildcatter.block.BreakerBlock;
import dev.wildcatter.block.MultiCableBlockEntity;
import dev.wildcatter.block.WireBlockEntity;
import dev.wildcatter.energy.ConductorSize;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wires, cables and pipes that read as connected (2026-11-27), for a look (run alone with WILDCATTER_ONLY=wireLook; the shots go to
 * $WILDCATTER_SHOTS, else run/screenshots): a turbine and a lamp on single-phase cable through a breaker; wire and cable of each
 * gauge side by side, each landing on a lamp; a pipe run into a boiler and a turbine; a receptacle with its plug; the later plants'
 * nozzles (Phase 25a).
 */
final class WireLookClientScenes {
	private final ClientGameTestContext context;
	private final TestServerContext server;
	private final int up;
	private final int z0;
	private final java.nio.file.Path out;

	WireLookClientScenes(ClientGameTestContext context, TestServerContext server, int y, int up, int z0) {
		this.context = context;
		this.server = server;
		this.up = up;
		this.z0 = z0;
		String dir = System.getenv("WILDCATTER_SHOTS");
		this.out = dir == null || dir.isBlank() ? null : java.nio.file.Path.of(dir);
	}

	private BlockPos at(int x, int dy, int z) {
		return new BlockPos(x, up + dy, z0 + z);
	}

	private void on(Consumer<ServerLevel> work) {
		server.computeOnServer(srv -> {
			work.accept(srv.overworld());
			return null;
		});
	}

	private void set(int x, int dy, int z, BlockState state) {
		on(level -> level.setBlock(at(x, dy, z), state, 3));
	}

	private BlockState block(String id) {
		return BuiltInRegistries.BLOCK.getValue(Wildcatter.id(id)).defaultBlockState();
	}

	private void put(String id, int x, int dy, int z) {
		set(x, dy, z, block(id));
	}

	private void sized(String id, ConductorSize size, int x, int dy, int z) {
		on(level -> {
			level.setBlock(at(x, dy, z), block(id), 3);
			if (level.getBlockEntity(at(x, dy, z)) instanceof WireBlockEntity wire) {
				wire.setSize(size);
			} else if (level.getBlockEntity(at(x, dy, z)) instanceof MultiCableBlockEntity cable) {
				cable.setSize(size);
			}
		});
	}

	/** From (x, dy, z) (the eyes there), looking at (tx, tdy, tz); positions in the scene's cells, their corners. */
	private void shot(String name, double x, double dy, double z, double tx, double tdy, double tz) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f", x, up + dy - 1.62, z0 + z, tx, up + tdy - 1.62, z0 + tz));   // facing aims from the feet: the same line, an eye height lower
		context.waitTicks(40);
		TestScreenshotOptions options = TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix();
		context.takeScreenshot(out == null ? options : options.withDestinationDir(out));
	}

	void run() {
		server.runCommand("time set noon");
		server.runCommand("gamerule advance_time false");
		server.runCommand("effect give @p minecraft:night_vision 900 0 true");
		server.runCommand("tp @p 6 " + (up + 3) + " " + (z0 + 4));
		context.waitTicks(20);
		for (int z = -4; z <= 58; z += 6) {
			server.runCommand("fill -6 " + (up - 1) + " " + (z0 + z) + " 30 " + (up + (z >= 38 ? 16 : 8)) + " " + (z0 + z + 5) + " minecraft:air");
			server.runCommand("fill -6 " + (up - 1) + " " + (z0 + z) + " 30 " + (up - 1) + " " + (z0 + z + 5) + " minecraft:smooth_stone");
		}
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("gamemode spectator @p");   // a free camera: no hand, no hotbar, and it can stand close
		lamp();
		gauges();
		pipes();
		plug();
		ports();
		plantNozzles();
		server.runCommand("gamemode creative @p");
	}

	/** A campfire boiler, its turbine, single-phase cable through a breaker to a lamp. */
	private void lamp() {
		set(0, 0, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		put("boiler", 0, 1, 0);
		put("steam_turbine", 1, 1, 0);
		on(level -> ((dev.wildcatter.block.BoilerBlockEntity) level.getBlockEntity(at(0, 1, 0))).addWater(4000));
		put("single_phase_cable", 2, 1, 0);
		set(3, 1, 0, WildcatterBlocks.BREAKER.defaultBlockState().setValue(BreakerBlock.FACING, Direction.EAST));
		put("single_phase_cable", 4, 1, 0);
		put("single_phase_cable", 5, 1, 0);
		context.waitTicks(10);
		// set by commands, each piece still reaches back to the one before it (onPlace's neighbour update)
		boolean reached = server.computeOnServer(srv -> srv.overworld().getBlockState(at(4, 1, 0)).getValue(dev.wildcatter.block.WireShape.ARMS.get(Direction.EAST)));
		if (!reached) {
			throw new AssertionError("a cable set beside another should give the older one its arm toward it");
		}
		put("single_phase_cable", 5, 0, 0);
		set(6, 0, 0, WildcatterBlocks.ELECTRIC_LAMP.defaultBlockState().setValue(AttachedGear.ATTACH, Direction.DOWN));
		context.waitTicks(100);
		boolean lit = server.computeOnServer(srv -> srv.overworld().getBlockState(at(6, 0, 0)).getValue(dev.wildcatter.block.LoadBlock.LIT));
		if (!lit) {
			throw new AssertionError("the lamp should light on single-phase cable through the breaker");
		}
		System.out.println("[wire-look] lamp lit on single-phase cable");
		shot("wire-look-turbine-lamp", 3.5, 3.2, 4.5, 3.5, 1.0, 0.5);
		shot("wire-look-turbine-lamp-close", 3.3, 2.3, 1.9, 2.0, 1.45, 0.5);
	}

	/** Each gauge of wire (12, 6, 4/0 AWG, 500 kcmil), then of three-phase and single-phase cable, every run landing on a lamp. */
	private void gauges() {
		int z = 6;
		ConductorSize[] sizes = {ConductorSize.AWG_12, ConductorSize.AWG_6, ConductorSize.AWG_4_0, ConductorSize.KCMIL_500};
		for (int i = 0; i < 4; i++) {
			for (int x = 0; x < 4; x++) {
				sized("wire_hot", sizes[i], x, 0, z + 2 * i);
				sized("cable_lv", sizes[i], x + 6, 0, z + 2 * i);
				sized("single_phase_cable", sizes[i], x + 12, 0, z + 2 * i);
			}
			set(4, 0, z + 2 * i, WildcatterBlocks.ELECTRIC_LAMP.defaultBlockState().setValue(AttachedGear.ATTACH, Direction.DOWN));
			set(10, 0, z + 2 * i, WildcatterBlocks.ELECTRIC_LAMP.defaultBlockState().setValue(AttachedGear.ATTACH, Direction.DOWN));
			set(16, 0, z + 2 * i, WildcatterBlocks.ELECTRIC_LAMP.defaultBlockState().setValue(AttachedGear.ATTACH, Direction.DOWN));
		}
		context.waitTicks(20);
		// thin cable (docs/thin-wires-plan.md): the same gauges set to each thin look by hand (unpowered, a run keeps the look it is given)
		for (int i = 0; i < 4; i++) {
			int row = z + 2 * i;
			for (int x = 0; x < 4; x++) {
				int xx = x;
				on(level -> {
					BlockPos one = at(xx + 18, 0, row);
					BlockPos two = at(xx + 24, 0, row);
					level.setBlock(one, block("cable_lv"), 3);
					level.setBlock(two, block("cable_lv"), 3);
				});
				sized("cable_lv", sizes[i], x + 18, 0, row);
				sized("cable_lv", sizes[i], x + 24, 0, row);
			}
			for (int x = 0; x < 4; x++) {
				int xx = x;
				on(level -> {
					level.setBlock(at(xx + 18, 0, row), level.getBlockState(at(xx + 18, 0, row)).setValue(dev.wildcatter.block.WireShape.LOOK, dev.wildcatter.block.ThinWires.Look.ONE_HOT), 2);
					level.setBlock(at(xx + 24, 0, row), level.getBlockState(at(xx + 24, 0, row)).setValue(dev.wildcatter.block.WireShape.LOOK, dev.wildcatter.block.ThinWires.Look.TWO_HOTS), 2);
				});
			}
		}
		context.waitTicks(20);
		shot("wire-look-gauges-wire", 2.5, 2.2, z + 9.5, 2.5, 0.3, z + 3.5);
		shot("wire-look-gauges-cable", 8.5, 2.2, z + 9.5, 8.5, 0.3, z + 3.5);
		shot("wire-look-gauges-single", 14.5, 2.2, z + 9.5, 14.5, 0.3, z + 3.5);
		shot("wire-look-gauges-one-hot", 19.5, 2.2, z + 9.5, 19.5, 0.3, z + 3.5);
		shot("wire-look-gauges-two-hots", 25.5, 2.2, z + 9.5, 25.5, 0.3, z + 3.5);
	}

	/**
	 * A water pipe from the turbine's exhaust (its left, west, side), round two elbows, to the boiler's feed nozzle (its left, west,
	 * side: real ports only, docs/ports.md); and a steel gas line into a firebox.
	 */
	private void pipes() {
		int z = 16;
		put("boiler", 0, 0, z);
		put("steam_turbine", 3, 0, z);
		put("pipe", -1, 0, z);
		put("pipe", -1, 0, z + 1);
		put("pipe", 0, 0, z + 1);
		put("pipe", 1, 0, z + 1);
		put("pipe", 2, 0, z + 1);
		put("pipe", 2, 0, z);
		put("firebox", 5, 0, z);
		for (int k = 1; k <= 3; k++) {
			put("gas_line", 5, 0, z + k);
		}
		put("gas_line", 6, 0, z + 3);
		put("gas_line", 7, 0, z + 3);
		context.waitTicks(20);
		shot("wire-look-pipes", 2.0, 2.0, z + 5.0, 2.0, 0.4, z + 1.5);
		shot("wire-look-gas-line", 7.0, 2.0, z + 6.0, 6.0, 0.4, z + 2.0);
	}

	/**
	 * Real ports and the pipe wrench (docs/ports.md, docs/wrench.md): a campfire set whose single-phase cable leaves the turbine's terminal
	 * box (a conduit to the box) for the pump's box; the pump's discharge, on its top, piped to a second boiler's feed nozzle; and a
	 * steel tee with a blind on its branch.
	 */
	private void ports() {
		int z = 32;
		set(0, 0, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		put("boiler", 0, 1, z);
		set(1, 1, z, block("steam_turbine").setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, Direction.NORTH));
		on(level -> ((dev.wildcatter.block.BoilerBlockEntity) level.getBlockEntity(at(0, 1, z))).addWater(4000));
		for (int[] c : new int[][] {{3, 0, z}, {5, 0, z}, {4, 0, z - 1}, {4, 0, z + 1}}) {
			set(c[0], c[1], c[2], Blocks.STONE.defaultBlockState());
		}
		set(4, 0, z, Blocks.WATER.defaultBlockState());
		put("single_phase_cable", 2, 1, z);
		put("single_phase_cable", 3, 1, z);
		set(4, 1, z, block("pump").setValue(dev.wildcatter.block.PumpBlock.FACING, Direction.SOUTH));
		put("pipe", 4, 2, z);
		put("pipe", 4, 2, z + 1);
		put("pipe", 4, 2, z + 2);
		put("pipe", 4, 1, z + 2);
		set(5, 1, z + 2, block("boiler").setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		for (int x = 8; x <= 10; x++) {
			put("gas_line", x, 0, z);
		}
		put("gas_line", 9, 0, z + 1);
		put("gas_line", 9, 0, z + 2);
		context.waitTicks(10);
		String blind = server.computeOnServer(srv -> dev.wildcatter.block.PipeBlock.toggleBlind(srv.overworld(), at(9, 0, z), Direction.SOUTH));
		if (!blind.startsWith("Blind on")) {
			throw new AssertionError("the wrench should blind the tee's branch: " + blind);
		}
		context.waitTicks(200);
		double water = server.computeOnServer(srv -> ((dev.wildcatter.block.BoilerBlockEntity) dev.wildcatter.multiblock.BigParts.entity(srv.overworld(), at(5, 1, z + 2))).waterLevel());
		if (water <= 0) {
			throw new AssertionError("the pump's discharge should fill the second boiler: "
					+ server.computeOnServer(srv -> ((dev.wildcatter.block.PumpBlockEntity) srv.overworld().getBlockEntity(at(4, 1, z))).inspect().getString()));
		}
		System.out.println("[wire-look] ports: the pump on the turbine's terminal box filled the boiler (" + water + "); " + blind);
		shot("ports-pump-turbine", 3.0, 3.4, z + 4.5, 2.5, 1.0, z + 0.8);
		shot("ports-terminal-box-close", 2.6, 2.0, z + 1.8, 1.8, 1.3, z + 0.5);
		shot("ports-blind-tee", 9.5, 1.6, z + 3.6, 9.5, 0.4, z + 1.0);
	}

	/** Places a big part facing north with its main cell at (x, dy, z), and grows it. */
	private void part(String id, int x, int dy, int z) {
		on(level -> {
			BlockState state = block(id);
			if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
				state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
			}
			level.setBlock(at(x, dy, z), state, 3);
			dev.wildcatter.multiblock.BigParts.grow(level, at(x, dy, z), state);
		});
	}

	private dev.wildcatter.block.PipeBlock.End end(int x, int dy, int z, Direction side) {
		return server.computeOnServer(srv -> dev.wildcatter.block.PipeBlock.end(srv.overworld().getBlockState(at(x, dy, z)), side));
	}

	/**
	 * Phase 25a (docs/phase25-real-nozzles.md): the later plants' parts draw arms at their real nozzles. The acid plant's converter
	 * (facing north) with steel pipe on its burner gas inlet (the north face of its bottom front cells), and one against its west
	 * shell, which draws no arm; the alumina digester with 600 mm slurry pipe on its bauxite slurry inlet (north) and steel pipe on its
	 * steam and caustic inlet (east).
	 */
	private void plantNozzles() {
		int z = 46;
		part("converter", 0, 0, z);
		for (int k = 1; k <= 3; k++) {
			put("gas_line", 2, 0, z - k);
		}
		put("gas_line", -1, 0, z + 2);
		put("gas_line", -2, 0, z + 2);
		part("digester", 8, 0, z);
		for (int k = 1; k <= 3; k++) {
			put("slurry_pipe", 10, 0, z - k);
		}
		put("gas_line", 13, 0, z + 2);
		put("gas_line", 14, 0, z + 2);
		context.waitTicks(20);
		if (end(2, 0, z - 1, Direction.SOUTH) == dev.wildcatter.block.PipeBlock.End.NONE) {
			throw new AssertionError("steel pipe should draw its arm into the converter's burner gas inlet");
		}
		if (end(-1, 0, z + 2, Direction.EAST) != dev.wildcatter.block.PipeBlock.End.NONE) {
			throw new AssertionError("a pipe against the converter's shell should draw no arm");
		}
		if (end(10, 0, z - 1, Direction.SOUTH) == dev.wildcatter.block.PipeBlock.End.NONE) {
			throw new AssertionError("the slurry pipe should draw its arm into the digester's slurry inlet");
		}
		if (end(13, 0, z + 2, Direction.WEST) == dev.wildcatter.block.PipeBlock.End.NONE) {
			throw new AssertionError("steel pipe should draw its arm into the digester's steam and caustic inlet");
		}
		System.out.println("[wire-look] plant nozzles: arms drawn to the converter's and the digester's inlets, none to the shell");
		shot("ports-plant-nozzles", 6.0, 7.0, z - 9.0, 6.0, 1.0, z + 1.0);
		shot("ports-converter-inlet", 4.5, 2.2, z - 4.0, 2.0, 0.5, z);
		shot("ports-digester-inlets", 15.5, 2.5, z - 3.0, 11.0, 0.5, z + 1.0);
	}

	/** A receptacle on a wall, fed by wire, and its plug adapter set against it. */
	private void plug() {
		int z = 26;
		for (int x = 0; x <= 4; x++) {
			for (int dy = 0; dy <= 2; dy++) {
				set(x, dy, z - 1, Blocks.STONE_BRICKS.defaultBlockState());
			}
		}
		set(2, 0, z, block("receptacle_nema_5_15").setValue(AttachedGear.ATTACH, Direction.NORTH));
		put("single_phase_cable", 2, 2, z);   // single-phase cable down the wall into the box's top
		put("single_phase_cable", 2, 1, z);
		set(2, 0, z + 1, block("plug_nema_5_15").setValue(AttachedGear.ATTACH, Direction.NORTH));
		context.waitTicks(20);
		shot("wire-look-plug", 4.0, 2.0, z + 2.8, 2.5, 0.6, z + 0.2);
		shot("wire-look-plug-close", 3.4, 0.9, z + 1.5, 2.5, 0.4, z + 0.1);
	}
}
