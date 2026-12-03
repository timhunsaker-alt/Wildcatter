package dev.wildcatter.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * Built From Scratch, episode 6 "Plastic and a deep well" (WILDCATTER_ONLY=bfs06; never part of the full suite): scene {@code film} makes a
 * new world of the series' seed (Bfs01Films#SEED) and plays episodes 3, 4 and 5 through off camera, exactly as their films play them (each
 * episode's code with no shot wanted), so the world is the one episode 5 left. Then it plays Refining and plastic and the land rig half of
 * Oil and gas in survival (Bfs06Episode). BFS_QUICK4 (working runs only) sets episode 4's gas well by command instead of playing 3 and 4.
 */
public class Bfs06Films extends TrailerClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		String only = System.getenv("WILDCATTER_ONLY");
		if (only == null || !java.util.Arrays.asList(only.split(",")).contains("bfs06")) {
			return;
		}
		this.context = context;
		out = java.nio.file.Path.of("bfs06").toAbsolutePath();
		try {
			java.nio.file.Files.createDirectories(out);
		} catch (java.io.IOException ex) {
			throw new RuntimeException(ex);
		}
		context.getInput().resizeWindow(1440, 810);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> {
			s.setSeed(Bfs01Films.SEED);
			s.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.SURVIVAL);
			s.setAllowCommands(true);
		}).create()) {
			server = world.getServer();
			context.waitTicks(40);
			portsHook();
			rebuilding = true;   // episodes 3 to 5 rebuilt under real ports (below), off camera
			server.runCommand("gamerule send_command_feedback false");
			if (System.getenv("BFS_QUICK4") == null) {
				// episodes 3 and 4, played through off camera in this world (their film code, nothing filmed)
				Bfs03Films three = new Bfs03Films();
				three.context = context;
				three.server = server;
				three.out = out;
				long t0 = System.nanoTime();
				new Bfs03Episode(three, java.util.Set.of("none")).run();
				Bfs06Episode.log(String.format(java.util.Locale.ROOT, "episode 3 played off camera in %.0f s", (System.nanoTime() - t0) / 1e9));
				Bfs04Films four = new Bfs04Films();
				four.context = context;
				four.server = server;
				four.out = out;
				t0 = System.nanoTime();
				new Bfs04Episode(four, java.util.Set.of("none")).run();
				Bfs06Episode.log(String.format(java.util.Locale.ROOT, "episode 4 played off camera in %.0f s", (System.nanoTime() - t0) / 1e9));
			}
			Bfs05Films five = new Bfs05Films();
			five.context = context;
			five.server = server;
			five.out = out;
			long t5 = System.nanoTime();
			if (System.getenv("BFS_SKIP5") != null) {
				new Bfs05Episode(five, java.util.Set.of("none")).quickFourOnly();   // working runs of episode 6's first half only
			} else {
				new Bfs05Episode(five, java.util.Set.of("none")).run();
			}
			Bfs06Episode.log(String.format(java.util.Locale.ROOT, "episode 5 played off camera in %.0f s", (System.nanoTime() - t5) / 1e9));
			rebuilding = false;
			Bfs06Episode.log("rebuilding under real ports: " + turned + " part(s) turned or moved off camera");
			new Bfs06Episode(this).run();
		}
	}

	// ---- episodes 3 to 5 rebuilt under real ports ------------------------------------------------------------------------------------
	//
	// Episodes 3 to 5 were filmed before real ports (docs/ports.md, Tim 2026-12-02): their small steam turbines were wired on whatever
	// face touched the dry-type or breaker, and episode 5's starting set had its water pump's pipe on the pump's side. Played again
	// here under real ports, those would stop working and the world episode 6 starts from would not be the one episode 5 left. While
	// they are rebuilt (nothing filmed), a turbine whose terminal box does not meet its load is turned so it does (its load: the dry-type,
	// a breaker or a wire beside it), and episode 5's water pump is moved as its proof (Bfs05Scenes) moved it: against the dry-type's
	// east side, facing south, its discharge on top. Each change is logged; none of it is in episode 6's films.

	static volatile boolean rebuilding;
	static volatile int turned;
	private static boolean portsHooked;

	private static void portsHook() {
		if (portsHooked) {
			return;
		}
		portsHooked = true;
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(srv -> {
			if (!rebuilding || srv.getTickCount() % 10 != 0 || srv.getPlayerList().getPlayers().isEmpty()) {
				return;
			}
			net.minecraft.server.level.ServerLevel level = srv.overworld();
			net.minecraft.core.BlockPos at = srv.getPlayerList().getPlayers().get(0).blockPosition();
			for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(at.offset(-12, -6, -12), at.offset(12, 6, 12))) {
				var st = level.getBlockState(p);
				if (st.getBlock() instanceof dev.wildcatter.block.SteamTurbineBlock tb) {
					turnTurbine(level, p.immutable(), st, tb);
				}
			}
			moveFivePump(level);
		});
	}

	/** 0 for none; higher for the load a small set's terminal box should meet (a dry-type, a breaker, a wire, a pump). */
	private static int load(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos p) {
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).getPath();
		if (id.contains("transformer")) {
			return 4;
		}
		if (id.contains("breaker")) {
			return 3;
		}
		if (id.contains("wire") || id.contains("cable")) {
			return 2;
		}
		return id.equals("pump") ? 1 : 0;
	}

	private static void turnTurbine(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos p, net.minecraft.world.level.block.state.BlockState st,
			dev.wildcatter.block.SteamTurbineBlock tb) {
		var face = tb.terminalFace(st);
		int now = load(level, p.relative(face));
		net.minecraft.core.Direction best = null;
		int bestLoad = now;
		for (net.minecraft.core.Direction f : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			int l = load(level, p.relative(f.getClockWise()));
			if (l > bestLoad) {
				bestLoad = l;
				best = f;
			}
		}
		if (best == null) {
			return;
		}
		level.setBlock(p, st.setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, best), 3);
		dev.wildcatter.circuit.CircuitManager.markDirty(level);
		turned++;
		Bfs06Episode.log("off camera (rebuilding under real ports): the small turbine at " + p.toShortString() + " turned to face " + best + ", its terminal box ("
				+ best.getClockWise() + ") against " + level.getBlockState(p.relative(best.getClockWise())).getBlock());
	}

	private static boolean fiveMoved;

	/** Episode 5's starting set (Bfs05Episode): its water pump moved as Bfs05Scenes moved it, once the pump and its old pipe are down. */
	private static void moveFivePump(net.minecraft.server.level.ServerLevel level) {
		var pump = Bfs05Episode.PUMP;
		var pipe = Bfs05Episode.PIPE;
		if (fiveMoved || !(level.getBlockState(pump).getBlock() instanceof dev.wildcatter.block.PumpBlock) || level.getBlockState(pipe).isAir()) {
			return;
		}
		fiveMoved = true;
		var grass = net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState();
		level.setBlock(pump, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(Bfs05Episode.WATER, grass, 3);
		level.setBlock(pipe.below(), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 3);
		level.setBlock(pipe, dev.wildcatter.WildcatterBlocks.PUMP.defaultBlockState().setValue(dev.wildcatter.block.PumpBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
		level.setBlock(pipe.above(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("wildcatter:pipe")).defaultBlockState(), 3);
		dev.wildcatter.circuit.CircuitManager.markDirty(level);
		turned++;
		Bfs06Episode.log("off camera (rebuilding under real ports): episode 5's water pump moved to " + pipe.toShortString()
				+ " (facing south, its box against the dry-type's east side, in water), its discharge piped from its top at " + pipe.above().toShortString());
	}

	@Override
	void screenshot(String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).withDestinationDir(out).disableCounterPrefix());
		Bfs06Episode.log("shot " + name);
	}
}
