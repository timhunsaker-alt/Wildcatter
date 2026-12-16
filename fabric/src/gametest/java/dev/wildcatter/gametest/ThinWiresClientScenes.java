package dev.wildcatter.gametest;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.ServiceDrop;
import dev.wildcatter.block.ThinWires;
import dev.wildcatter.block.WireShape;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Voltage;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Thin wires and the triplex service drop (docs/thin-wires-plan.md, Tim 2026-12-16), for a look at noon (run alone with
 * WILDCATTER_ONLY=thinWires; the shots go to $WILDCATTER_SHOTS, else run/screenshots).
 *
 * A campfire turbine's 120 V, stepped up through a pad-mount run backward to 12.47 kV, a fused cutout and a 25 kVA pole transformer; from
 * its 120/240 V legs a service drop of three spans (hot A, neutral, hot B) strung 28 m to the house pole, drawn as one twisted triplex
 * bundle. At the house the three come down and feed a 240 V run of cable_lv (two hots). Beside it a 120 V run (one hot: single-phase
 * cable off a second turbine's box, then cable_lv) and a 208Y/120 V run (three phases: cable_lv straight off a third turbine) run side
 * by side with the same tee, bends up and down, and lamps at their ends. Then B's span is cut, and the bundle becomes duplex.
 */
final class ThinWiresClientScenes {
	private final ClientGameTestContext context;
	private final TestServerContext server;
	private final int y;
	private final int up;
	private final int z;
	private final java.nio.file.Path out;

	ThinWiresClientScenes(ClientGameTestContext context, TestServerContext server, int y, int up, int z) {
		this.context = context;
		this.server = server;
		this.y = y;
		this.up = up;
		this.z = z;
		String dir = System.getenv("WILDCATTER_SHOTS");
		this.out = dir == null || dir.isBlank() ? null : java.nio.file.Path.of(dir);
	}

	private void on(Consumer<ServerLevel> work) {
		server.computeOnServer(srv -> {
			work.accept(srv.overworld());
			return null;
		});
	}

	private void put(int x, int yy, int zz, String block) {
		server.runCommand("setblock " + x + " " + yy + " " + zz + " " + block);
	}

	private void placeBig(Block block, BlockPos main, Direction facing) {
		on(level -> {
			BlockState state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
			level.setBlock(main, state, 3);
			dev.wildcatter.multiblock.BigParts.grow(level, main, state);
		});
	}

	private void insulator(BlockPos at, Conductor conductor) {
		String why = server.computeOnServer(srv -> {
			dev.wildcatter.block.InsulatorBlock insulator = (dev.wildcatter.block.InsulatorBlock) WildcatterBlocks.INSULATOR_LV;
			dev.wildcatter.block.InsulatorBlock.Mount mount = insulator.mountAt(srv.overworld(), at);
			if (mount == null) {
				return "nothing holds an insulator at " + at.toShortString();
			}
			srv.overworld().setBlock(at, insulator.defaultBlockState().setValue(dev.wildcatter.block.InsulatorBlock.MOUNT, mount)
					.setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, conductor), 3);
			return "";
		});
		check(why.isEmpty(), why);
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private BlockState state(int x, int yy, int zz) {
		return server.computeOnServer(srv -> srv.overworld().getBlockState(new BlockPos(x, yy, zz)));
	}

	private ThinWires.Look look(int x, int yy, int zz) {
		return WireShape.look(state(x, yy, zz));
	}

	private boolean lit(int x, int yy, int zz) {
		BlockState s = state(x, yy, zz);
		return s.hasProperty(dev.wildcatter.block.LoadBlock.LIT) && s.getValue(dev.wildcatter.block.LoadBlock.LIT);
	}

	private String read(int x, int yy, int zz) {
		return server.computeOnServer(srv -> dev.wildcatter.multiblock.BigParts.entity(srv.overworld(), new BlockPos(x, yy, zz)) instanceof dev.wildcatter.energy.Inspectable i
				? i.inspect().getString() : "(no readout)");
	}

	/** From (x, yy, zz) (the eyes there), looking at (tx, ty, tz), in world coordinates. */
	private void shot(String name, double x, double yy, double zz, double tx, double ty, double tz) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f", x, yy - 1.62, zz, tx, ty - 1.62, tz));
		context.waitTicks(40);
		TestScreenshotOptions options = TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix();
		context.takeScreenshot(out == null ? options : options.withDestinationDir(out));
	}

	/** A campfire set at (x, z) whose turbine faces north, its terminal box (east side) at x + 2 taking {@code pigtail}. */
	private void turbine(int x, int zz, String pigtail) {
		put(x, y, zz, "minecraft:campfire[lit=true]");
		put(x, up, zz, "wildcatter:boiler");
		put(x + 1, up, zz, "wildcatter:steam_turbine[facing=north]");
		put(x + 2, up, zz, pigtail);
		on(level -> ((dev.wildcatter.block.BoilerBlockEntity) level.getBlockEntity(new BlockPos(x, up, zz))).addWater(4000));
	}

	/**
	 * One run of cable_lv from x0 along z = zr: a tee at x 52 (a branch south to a lamp), a step up at x 53 and back down at x 55, a turn
	 * north there, and a lamp at its end.
	 */
	private void run(int x0, int zr) {
		for (int x = x0; x <= 53; x++) {
			put(x, up, zr, "wildcatter:cable_lv");
		}
		put(52, up, zr + 1, "wildcatter:cable_lv");
		put(52, up, zr + 2, "wildcatter:electric_lamp");
		for (int x = 53; x <= 55; x++) {
			put(x, up + 1, zr, "wildcatter:cable_lv");
		}
		put(55, up, zr, "wildcatter:cable_lv");
		put(55, up, zr - 1, "wildcatter:cable_lv");
		put(56, up, zr - 1, "wildcatter:cable_lv");
		put(57, up, zr - 1, "wildcatter:electric_lamp");
	}

	void run() {
		int[] rows = {z, z + 4, z + 8};
		server.runCommand("tp @p 40 " + (up + 6) + " " + (z + 20));
		context.waitTicks(60);
		server.runCommand("fill 6 " + y + " " + (z - 4) + " 60 " + (y + 14) + " " + (z + 12) + " minecraft:air");
		server.runCommand("fill 6 " + (y - 1) + " " + (z - 4) + " 60 " + (y - 1) + " " + (z + 12) + " minecraft:grass_block");
		server.runCommand("time set noon");
		server.runCommand("gamerule advance_time false");
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("gamemode spectator @p");   // a free camera: no hand, no hotbar
		// the feed: as the serviceDrop scene, turbine, single-phase cable, wool wire, the pad-mount run backward, 12.47 kV to a cutout
		turbine(9, z, "wildcatter:single_phase_cable");
		on(level -> ((dev.wildcatter.block.MultiCableBlockEntity) level.getBlockEntity(new BlockPos(11, up, z))).setSize(dev.wildcatter.energy.ConductorSize.AWG_4_0));
		put(12, up, z, "wildcatter:wool_wire_hot");
		placeBig(WildcatterBlocks.PADMOUNT_208, new BlockPos(13, up, z), Direction.NORTH);
		for (int x = 15; x <= 18; x++) {
			put(x, up, z, "wildcatter:dist_wire_hot");
		}
		put(19, up, z, "wildcatter:fused_cutout[facing=east]");
		placeBig(WildcatterBlocks.WOOD_POLE_40, new BlockPos(20, up, z - 1), Direction.NORTH);
		put(20, up, z, "wildcatter:pole_transformer[facing=west]");
		// its 120/240 V side: A out of the back, up to the first pole's arm (z-1); the neutral out of the bottom and up (z+1); B off its
		// south side, round, and up the far side of the first pole to its top insulator
		String hot = "wildcatter:wool_wire_hot";
		String neutral = "wildcatter:wool_wire_neutral";
		String legB = "wildcatter:wool_wire_hot[conductor=b]";
		put(21, up, z, hot);
		for (int k = 0; k <= 8; k++) {
			put(21, up + k, z - 1, hot);
			put(21, up + k, z + 1, neutral);
			put(23, up + k, z, legB);
		}
		put(20, y, z, neutral);
		put(21, y, z, neutral);
		put(21, y, z + 1, neutral);
		put(20, up, z + 1, legB);
		for (int x = 20; x <= 23; x++) {
			put(x, up, z + 2, legB);
		}
		put(23, up, z + 1, legB);
		// two 30 ft poles 28 m apart, each with an arm across the drop (A north, N south) and an insulator on its top (B)
		for (int px : new int[] {22, 50}) {
			placeBig(WildcatterBlocks.WOOD_POLE_30, new BlockPos(px, up, z), Direction.NORTH);
			placeBig(WildcatterBlocks.CROSSARM_DIST, new BlockPos(px, up + 7, z - 1), Direction.EAST);
			insulator(new BlockPos(px, up + 8, z - 1), Conductor.A);
			insulator(new BlockPos(px, up + 8, z + 1), Conductor.N);
			insulator(new BlockPos(px, up + 8, z), Conductor.B);
		}
		// the house end: A and N down beside the pole, B down its far side and under it, into the 240 V run at x 51
		for (int k = 0; k <= 8; k++) {
			put(51, up + k, z - 1, hot);
			put(51, up + k, z + 1, neutral);
			put(49, up + k, z, legB);
		}
		put(49, y, z, legB);
		put(50, y, z, legB);
		put(51, y, z, legB);
		run(51, rows[0]);
		// the 120 V run: single-phase cable off a turbine's box passes only the hot (A) and the neutral on to cable_lv
		turbine(46, rows[1], "wildcatter:single_phase_cable");
		run(49, rows[1]);
		// the 208Y/120 V run: the turbine is a small three-phase set; cable_lv on its box takes all three phases
		turbine(46, rows[2], "wildcatter:cable_lv");
		run(49, rows[2]);
		context.waitTicks(20);
		String[] names = {"A", "N", "B"};
		Conductor[] drop = {Conductor.A, Conductor.N, Conductor.B};
		int[] zs = {z - 1, z + 1, z};
		for (int k = 0; k < 3; k++) {
			BlockPos a = new BlockPos(22, up + 8, zs[k]);
			BlockPos b = new BlockPos(50, up + 8, zs[k]);
			dev.wildcatter.item.SpoolItem.Result r = server.computeOnServer(srv -> dev.wildcatter.item.SpoolItem.connect(srv.overworld(), a, b, Voltage.LOW, true, 1024));
			check(r.ok(), "the service drop's " + names[k] + " span should string: " + r);
		}
		context.waitTicks(240);
		// what the drawing follows
		int bundled = server.computeOnServer(srv -> ServiceDrop.hots(srv.overworld(), new BlockPos(22, up + 8, z + 1), new BlockPos(50, up + 8, z + 1), Voltage.LOW.ordinal()).size());
		String looks = "240 V " + look(52, up, rows[0]) + ", 120 V " + look(52, up, rows[1]) + ", 208Y " + look(52, up, rows[2]);
		System.out.println("[thin-wires] triplex hots " + bundled + " | " + looks + " | 240 V run " + read(50 + 2, up, rows[0]) + " | 120 V run " + read(52, up, rows[1])
				+ " | 208Y run " + read(52, up, rows[2]));
		check(bundled == 2, "A, N and B between the same racks should be one triplex bundle: " + bundled);
		check(look(52, up, rows[0]) == ThinWires.Look.TWO_HOTS && look(55, up + 1, rows[0]) == ThinWires.Look.TWO_HOTS, "the 240 V run should draw two hots: " + looks);
		check(look(52, up, rows[1]) == ThinWires.Look.ONE_HOT && look(56, up, rows[1] - 1) == ThinWires.Look.ONE_HOT, "the 120 V run should draw one hot: " + looks);
		check(look(52, up, rows[2]) == ThinWires.Look.CABLE, "the 208Y/120 V run should stay the cable: " + looks);
		for (int zr : rows) {
			check(lit(57, up, zr - 1) && lit(52, up, zr + 2), "each run's two lamps should light: row " + (zr - z) + " | " + read(57, up, zr - 1) + " | " + read(52, up, zr + 2));
		}
		// the shots, at noon
		shot("thin-wires-overview", 38, up + 12, z + 26, 46, up + 2, z + 2);
		shot("thin-wires-runs", 54, up + 6, z + 15, 53, up, z + 3);
		shot("thin-wires-two-hots-close", 54.0, up + 2.2, rows[0] + 2.6, 53.5, up + 0.6, rows[0] + 0.2);
		shot("thin-wires-one-hot-close", 54.0, up + 2.2, rows[1] + 2.6, 53.5, up + 0.6, rows[1] + 0.2);
		shot("thin-wires-cable-close", 54.0, up + 2.2, rows[2] + 2.6, 53.5, up + 0.6, rows[2] + 0.2);
		shot("thin-wires-tee-close", 52.5, up + 1.9, rows[0] + 2.4, 52.5, up + 0.5, rows[0] + 0.5);
		shot("thin-wires-terminal-close", 57.3, up + 1.8, rows[1] + 1.4, 57.3, up + 0.5, rows[1] - 0.5);
		shot("thin-wires-house-end", 55, up + 4, z - 5, 50.5, up + 2, z + 0.5);
		shot("thin-wires-triplex", 36, up + 8.8, z + 4.5, 36, up + 7.7, z);
		shot("thin-wires-triplex-close", 27, up + 8.7, z + 1.8, 28.5, up + 8.3, z);
		shot("thin-wires-triplex-pole", 25.5, up + 9.6, z + 3.2, 22.5, up + 8.4, z);
		// B parts: the bundle loses it and is duplex
		on(level -> {
			((dev.wildcatter.block.InsulatorBlockEntity) level.getBlockEntity(new BlockPos(22, up + 8, z))).removeSpanTo(new BlockPos(50, up + 8, z));
			((dev.wildcatter.block.InsulatorBlockEntity) level.getBlockEntity(new BlockPos(50, up + 8, z))).removeSpanTo(new BlockPos(22, up + 8, z));
		});
		context.waitTicks(20);
		int duplex = server.computeOnServer(srv -> ServiceDrop.hots(srv.overworld(), new BlockPos(22, up + 8, z + 1), new BlockPos(50, up + 8, z + 1), Voltage.LOW.ordinal()).size());
		check(duplex == 1, "with B's span gone the bundle should be duplex: " + duplex);
		shot("thin-wires-duplex", 36, up + 8.8, z + 4.5, 36, up + 7.7, z);
		System.out.println("[thin-wires] ok: triplex, duplex after B parted, " + looks);
		server.runCommand("gamerule advance_time true");
		server.runCommand("gamemode creative @p");
	}
}
