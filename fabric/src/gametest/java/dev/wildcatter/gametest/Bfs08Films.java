package dev.wildcatter.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * Built From Scratch, episode 8 "Acid, salt and coke" (WILDCATTER_ONLY=bfs08; never part of the full suite): scene {@code film} plays
 * episode 8 (Bfs08Episode) in the world episode 7 left.
 * <ul>
 * <li>BFS08_WORLD (a folder holding an exported save, or the save itself) copies it into the game's saves and opens it. Episode 8 has no
 * off-camera build of its own: the world comes from episode 7's film code (films-bfs07, its exported world), so the run starts where the
 * earlier episodes ended, nothing changed by hand.</li>
 * <li>BFS08_EXPORT (a folder) saves the world at the end of the run and copies it there as {@code bfs08-episode8-end}, for episode 9.</li>
 * <li>Working runs only: BFS08_CHECKPOINTS (a folder, on the worker {@code {HANDOFF}\checkpoints}) with BFS08_CHECKPOINT_SAVE=1 saves a
 * checkpoint after each section (Bfs08Episode.CHECKPOINTS8) to {@code <folder>/bfs08/<section>}; BFS08_RESUME=<section> loads that
 * checkpoint instead of BFS08_WORLD and runs the steps after it. BFS08_AUDIT=warn or off: the start-world audit (audit8) only warns, or
 * is skipped.</li>
 * </ul>
 */
public class Bfs08Films extends TrailerClientGameTest {
	static final String SAVE_NAME = "bfs08-world";
	static final String END_NAME = "bfs08-episode8-end";
	/** Checkpoints (TrailerClientGameTest.Checkpoints): BFS08_CHECKPOINTS, BFS08_CHECKPOINT_SAVE, BFS08_RESUME. */
	Checkpoints checkpoints;

	@Override
	public void runTest(ClientGameTestContext context) {
		String only = System.getenv("WILDCATTER_ONLY");
		if (only == null || !java.util.Arrays.asList(only.split(",")).contains("bfs08")) {
			return;
		}
		this.context = context;
		out = Path.of("bfs08").toAbsolutePath();
		try {
			Files.createDirectories(out);
		} catch (IOException ex) {
			throw new RuntimeException(ex);
		}
		context.getInput().resizeWindow(1440, 810);
		checkpoints = new Checkpoints("bfs08", "BFS08", Bfs08Episode::log);
		String from = checkpoints.resuming() ? checkpoints.resumeWorld().toString() : System.getenv("BFS08_WORLD");
		if (from == null || from.isBlank()) {
			throw new IllegalStateException("BFS08_WORLD must name the world episode 7 left (an exported save)");
		}
		if (checkpoints.resuming()) {
			Bfs08Episode.log("resuming: the world checkpoint " + checkpoints.resume + " saved, not episode 7's (a working run; takes start from BFS08_WORLD)");
		}
		TestSingleplayerContext world = load(context, Path.of(from));
		server = world.getServer();
		context.waitTicks(40);
		server.runCommand("gamerule send_command_feedback false");
		new Bfs08Episode(this).run();
		String export = System.getenv("BFS08_EXPORT");
		if (export == null || export.isBlank()) {
			world.close();
			return;
		}
		var save = world.getWorldSave();
		world.close();
		Path dest = Path.of(export).resolve(END_NAME);
		copy(save.getSaveDirectory(), dest);
		Bfs08Episode.log("exported the world episode 8 left to " + dest);
	}

	/** The save under {@code from}: the folder itself when it holds level.dat, else the one sub-folder that does. */
	private static Path saveIn(Path from) {
		if (Files.exists(from.resolve("level.dat"))) {
			return from;
		}
		try (Stream<Path> kids = Files.list(from)) {
			return kids.filter(p -> Files.exists(p.resolve("level.dat"))).findFirst()
					.orElseThrow(() -> new IllegalStateException("no save (level.dat) in " + from));
		} catch (IOException ex) {
			throw new RuntimeException(ex);
		}
	}

	private TestSingleplayerContext load(ClientGameTestContext context, Path from) {
		Path src = saveIn(from);
		Path saves = context.computeOnClient(c -> c.getLevelSource().getBaseDir());
		Path dest = saves.resolve(SAVE_NAME);
		copy(src, dest);
		Bfs08Episode.log("loading the world episode 7 left from " + src);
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
		Bfs08Episode.log("shot " + name);
	}
}
