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
		String from = System.getenv("BFS06_WORLD");
		if (from != null && !from.isBlank()) {
			// the world episode 5 left, built once with the code that filmed episodes 3 to 5 (before real ports: films-bfs06-world5,
			// BFS06_EXPORT5) and loaded here; episode 6's setup fixes off camera only what it relies on (logged)
			TestSingleplayerContext world = load(context, java.nio.file.Path.of(from));
			try {
				server = world.getServer();
				context.waitTicks(40);
				server.runCommand("gamerule send_command_feedback false");
				new Bfs06Episode(this).run();
			} finally {
				var save = world.getWorldSave();
				world.close();   // saves the world and leaves it
				String end = System.getenv("BFS06_END_EXPORT");
				if (end != null && !end.isBlank()) {
					// the world as episode 6's film code leaves it, for episode 7 to start in
					java.nio.file.Path dest = java.nio.file.Path.of(end).resolve(END_NAME);
					copy(save.getSaveDirectory(), dest);
					Bfs06Episode.log("exported the world episode 6 left to " + dest);
				}
			}
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> {
			s.setSeed(Bfs01Films.SEED);
			s.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.SURVIVAL);
			s.setAllowCommands(true);
		}).create()) {
			server = world.getServer();
			context.waitTicks(40);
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
			new Bfs06Episode(this).run();
		}
	}

	static final String SAVE_NAME = "bfs06-episode5-end", END_NAME = "bfs06-episode6-end";

	/** An exported save (BFS06_WORLD: the folder holding {@code SAVE_NAME}, or the save itself) copied into the saves and opened. */
	private TestSingleplayerContext load(ClientGameTestContext context, java.nio.file.Path from) {
		java.nio.file.Path src = java.nio.file.Files.isDirectory(from.resolve(SAVE_NAME)) ? from.resolve(SAVE_NAME) : from;
		java.nio.file.Path saves = context.computeOnClient(c -> c.getLevelSource().getBaseDir());
		java.nio.file.Path dest = saves.resolve(SAVE_NAME);
		copy(src, dest);
		Bfs06Episode.log("loading the world episode 5 left from " + src);
		return new net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl(context, dest).open();
	}

	private static void copy(java.nio.file.Path src, java.nio.file.Path dest) {
		try {
			if (java.nio.file.Files.exists(dest)) {
				try (java.util.stream.Stream<java.nio.file.Path> old = java.nio.file.Files.walk(dest)) {
					old.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
				}
			}
			try (java.util.stream.Stream<java.nio.file.Path> all = java.nio.file.Files.walk(src)) {
				for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) all::iterator) {
					if (p.getFileName().toString().equals("session.lock")) {
						continue;
					}
					java.nio.file.Path to = dest.resolve(src.relativize(p).toString());
					if (java.nio.file.Files.isDirectory(p)) {
						java.nio.file.Files.createDirectories(to);
					} else {
						java.nio.file.Files.createDirectories(to.getParent());
						java.nio.file.Files.copy(p, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
					}
				}
			}
		} catch (java.io.IOException ex) {
			throw new RuntimeException("copying the save " + src + " to " + dest, ex);
		}
	}

	@Override
	void screenshot(String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).withDestinationDir(out).disableCounterPrefix());
		Bfs06Episode.log("shot " + name);
	}
}
