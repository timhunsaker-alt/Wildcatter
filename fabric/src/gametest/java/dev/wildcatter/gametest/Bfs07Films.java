package dev.wildcatter.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * Built From Scratch, episode 7 "High voltage" (WILDCATTER_ONLY=bfs07; never part of the full suite): scene {@code film} plays episode 7
 * (Bfs07Episode) in the world episode 6 left.
 * <ul>
 * <li>With no BFS07_WORLD it makes a new world of the series' seed (Bfs01Films#SEED) and plays episodes 3, 4, 5 and 6 through off camera,
 * exactly as their films play them (each episode's code with no shot wanted). BFS07_EXPORT (a folder) then saves that world, copies the save
 * there (the world as episode 6's film code left it, nothing changed by hand) and reopens it; BFS07_WORLD_ONLY stops there.</li>
 * <li>BFS07_WORLD (a folder holding such an exported save) copies it into the game's saves and opens it, so a run starts where episode 6
 * ended without playing four episodes again (about an hour and a half of the run).</li>
 * <li>BFS07_END_EXPORT (a folder): at the end, the world as episode 7 left it is saved and copied there as {@code bfs07-episode7-end},
 * for episode 8.</li>
 * </ul>
 */
public class Bfs07Films extends TrailerClientGameTest {
	static final String SAVE_NAME = "bfs07-episode6-end", END_NAME = "bfs07-episode7-end";

	@Override
	public void runTest(ClientGameTestContext context) {
		String only = System.getenv("WILDCATTER_ONLY");
		if (only == null || !java.util.Arrays.asList(only.split(",")).contains("bfs07")) {
			return;
		}
		this.context = context;
		out = Path.of("bfs07").toAbsolutePath();
		try {
			Files.createDirectories(out);
		} catch (IOException ex) {
			throw new RuntimeException(ex);
		}
		context.getInput().resizeWindow(1440, 810);
		String from = System.getenv("BFS07_WORLD");
		TestSingleplayerContext world = from != null && !from.isBlank() ? load(context, Path.of(from)) : build(context);
		if (world == null) {
			return;
		}
		server = world.getServer();
		context.waitTicks(40);
		server.runCommand("gamerule send_command_feedback false");
		try {
			new Bfs07Episode(this).run();
		} finally {
			var save = world.getWorldSave();
			world.close();   // saves the world and leaves it
			String end = System.getenv("BFS07_END_EXPORT");
			if (end != null && !end.isBlank()) {
				// the world as episode 7's film code leaves it, for episode 8 to start in
				Path dest = Path.of(end).resolve(END_NAME);
				copy(save.getSaveDirectory(), dest);
				Bfs07Episode.log("exported the world episode 7 left to " + dest);
			}
		}
	}

	/** Episodes 3 to 6 played off camera in a new world; exported and reopened when BFS07_EXPORT is set. Null when BFS07_WORLD_ONLY. */
	private TestSingleplayerContext build(ClientGameTestContext context) {
		TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> {
			s.setSeed(Bfs01Films.SEED);
			s.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.SURVIVAL);
			s.setAllowCommands(true);
		}).create();
		server = world.getServer();
		context.waitTicks(40);
		server.runCommand("gamerule send_command_feedback false");
		long t0 = System.nanoTime();
		Bfs03Films three = new Bfs03Films();
		three.context = context;
		three.server = server;
		three.out = out;
		new Bfs03Episode(three, java.util.Set.of("none")).run();
		Bfs07Episode.log(String.format(Locale.ROOT, "episode 3 played off camera in %.0f s", (System.nanoTime() - t0) / 1e9));
		Bfs04Films four = new Bfs04Films();
		four.context = context;
		four.server = server;
		four.out = out;
		t0 = System.nanoTime();
		new Bfs04Episode(four, java.util.Set.of("none")).run();
		Bfs07Episode.log(String.format(Locale.ROOT, "episode 4 played off camera in %.0f s", (System.nanoTime() - t0) / 1e9));
		Bfs05Films five = new Bfs05Films();
		five.context = context;
		five.server = server;
		five.out = out;
		t0 = System.nanoTime();
		new Bfs05Episode(five, java.util.Set.of("none")).run();
		Bfs07Episode.log(String.format(Locale.ROOT, "episode 5 played off camera in %.0f s", (System.nanoTime() - t0) / 1e9));
		Bfs06Films six = new Bfs06Films();
		six.context = context;
		six.server = server;
		six.out = out;
		t0 = System.nanoTime();
		new Bfs06Episode(six, java.util.Set.of("none")).run();
		Bfs07Episode.log(String.format(Locale.ROOT, "episode 6 played off camera in %.0f s", (System.nanoTime() - t0) / 1e9));
		String export = System.getenv("BFS07_EXPORT");
		if (export == null || export.isBlank()) {
			return world;
		}
		var save = world.getWorldSave();
		world.close();   // saves the world and leaves it
		Path dest = Path.of(export).resolve(SAVE_NAME);
		copy(save.getSaveDirectory(), dest);
		Bfs07Episode.log("exported the world episode 6 left to " + dest);
		if (System.getenv("BFS07_WORLD_ONLY") != null) {
			return null;
		}
		return save.open();
	}

	/** An exported save (BFS07_WORLD: the folder holding {@code SAVE_NAME}, or the save itself) copied into the saves and opened. */
	private TestSingleplayerContext load(ClientGameTestContext context, Path from) {
		Path src = Files.isDirectory(from.resolve(SAVE_NAME)) ? from.resolve(SAVE_NAME) : from;
		Path saves = context.computeOnClient(c -> c.getLevelSource().getBaseDir());
		Path dest = saves.resolve(SAVE_NAME);
		copy(src, dest);
		Bfs07Episode.log("loading the world episode 6 left from " + src);
		return new net.fabricmc.fabric.impl.client.gametest.world.TestWorldSaveImpl(context, dest).open();
	}

	private static void copy(Path src, Path dest) {
		try {
			if (Files.exists(dest)) {
				try (Stream<Path> old = Files.walk(dest)) {
					old.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
				}
			}
			try (Stream<Path> all = Files.walk(src)) {
				for (Path p : (Iterable<Path>) all::iterator) {
					if (p.getFileName().toString().equals("session.lock")) {
						continue;
					}
					Path to = dest.resolve(src.relativize(p).toString());
					if (Files.isDirectory(p)) {
						Files.createDirectories(to);
					} else {
						Files.createDirectories(to.getParent());
						Files.copy(p, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
					}
				}
			}
		} catch (IOException ex) {
			throw new RuntimeException("copying the save " + src + " to " + dest, ex);
		}
	}

	@Override
	void screenshot(String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).withDestinationDir(out).disableCounterPrefix());
		Bfs07Episode.log("shot " + name);
	}
}
