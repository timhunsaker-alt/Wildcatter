package dev.wildcatter.gametest;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterItems;
import dev.wildcatter.client.quest.QuestScreen;
import dev.wildcatter.gametest.TrailerClientGameTest.Kept;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Built From Scratch, episode 7 "High voltage" (DIST and HV, Combined cycle, the aeroderivative peaker, A storage cavern), played in the world
 * episode 6 left (Bfs08Films). The helpers are episode 6's (Bfs06Episode), copied; its positions are episode 6's layout, which this episode
 * builds on. Earlier text, episode 6's: Refining and plastic (the crude unit at the lease, diesel, the gas plant and the cracker
 * on busway before any cable, plastic and cables) and the land rig half of Oil and gas (the steam plant's switchgear on cable to a land rig on
 * the deep field east of the well: casing point, leak-off test, a kick killed through the choke), played through in survival in the world
 * episode 5 left (Bfs08Films plays episodes 3, 4 and 5's film code first, nothing filmed). Everything the player does goes through the client;
 * what is made or gathered off camera is given by command and logged, so the edit can label it; long waits run off camera on the server's
 * tick sprint, their game time logged. The layouts are the NeoForge proof scenes' (Bfs06Scenes). Each take is timed to its narration
 * (cue(), from ep07/targets.json). Films land in {@code build/scene-videos/bfs07__NN_<shot>.mov}; BFS_SHOTS picks shots by number or name.
 */
final class Bfs08Episode {
	private final Bfs08Films t;
	private final ClientGameTestContext context;
	private final TestServerContext server;
	private final Set<String> shots;
	@Kept private int bx, by, bz;
	@Kept private BlockPos table;
	private boolean filming;
	private String filmId = "";

	Bfs08Episode(Bfs08Films t) {
		this(t, pick());
	}

	Bfs08Episode(Bfs08Films t, Set<String> shots) {
		this.t = t;
		this.context = t.context;
		this.server = t.server;
		this.shots = shots;
	}

	private static Set<String> pick() {
		String pick = System.getenv("BFS_SHOTS");
		return pick == null || pick.isBlank() ? null : Set.of(pick.split(","));
	}

	static void log(String s) {
		System.out.println("[bfs08] " + s);
	}

	private boolean wanted(int n) {
		return shots == null || shots.contains(String.valueOf(n));
	}

	private boolean wanted(int n, String name) {
		return wanted(n) || shots != null && shots.contains(name);
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	// ---- the run ----------------------------------------------------------------------------------------------------------------------

	void run() {
		server.runCommand("gamerule advance_time false");
		server.runCommand("gamerule advance_weather false");
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("weather clear");
		server.runCommand("difficulty peaceful");
		// the options this run found (fabric/build/run/options.txt persists between runs on a worker): takes 4-6 filmed at 0.43x the clock
		// with no writer waits, takes 1-3 at 0.66-0.79x; the settings the graphics preset leaves alone are logged and pinned
		log("client options as found: " + context.computeOnClient(Bfs08Episode::optionsLine));
		context.runOnClient(client -> {
			var o = client.options;
			o.applyGraphicsPreset(net.minecraft.client.GraphicsPreset.FANCY);
			o.enableVsync().set(false);
			o.framerateLimit().set(net.minecraft.client.Options.UNLIMITED_FRAMERATE_CUTOFF);
			o.prioritizeChunkUpdates().set(net.minecraft.client.PrioritizeChunkUpdates.NONE);
			o.renderDistance().set(RD);
			o.simulationDistance().set(12);
			o.particles().set(net.minecraft.server.level.ParticleStatus.ALL);
			o.bobView().set(false);
			o.fov().set(70);
			o.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);   // no 10 fps AFK cap through the long off-camera waits
			o.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY);
			o.broadcastOptions();   // the render and simulation distance sent to the server, as closing the options screen does (films-bfs07 40fa5f86)
		});
		correctionsHook();
		log("client options pinned: " + context.computeOnClient(Bfs08Episode::optionsLine));
		log("render distance " + RD + ", simulation 12, heap max " + FilmGround.maxHeapMb() + " MB");
		cursorHook();
		tickHook();
		pinHook();
		labels();
		loadTargets();
		bx = -568;
		bz = 940;
		by = 65;
		table = new BlockPos(bx, by + 1, bz);
		log("industrial tier " + Voltage.INDUSTRIAL.label() + ", medium " + Voltage.MEDIUM.label() + ", low " + Voltage.LOW.label());
		if (System.getenv("BFS08_PLAY7") == null || System.getenv("BFS08_PLAY7").isBlank()) {
			domeFromWorld();   // episode 7's world: the dome's column where its holeColumn() put it, read from the casing (not the default)
		}
		String play7 = System.getenv("BFS08_PLAY7");
		if (play7 != null && !play7.isBlank()) {
			// working runs only: episode 7's steps (this file's copy of its film code) played off camera first, on episode 6's world
			log("playing episode 7 off camera: " + play7);
			steps(play7.equals("all") ? EP7_STEPS : play7.split(","));
			log("episode 7 played off camera: quests " + questsDone());
		}
		String[] list = stepList8();
		int from = 0;
		if (t.checkpoints != null && t.checkpoints.resuming()) {
			// a working run from a checkpoint: its world is loaded (Bfs08Films); the scene state that lives only here put back
			from = t.checkpoints.resumeAt(list);
			t.checkpoints.restore(this);
			domeAt(DX, DZ);   // the dome's positions follow its column
			if (System.getenv("BFS08_PLAY7") == null || System.getenv("BFS08_PLAY7").isBlank()) {
				domeFromWorld();   // the world's casing over the checkpoint's DX/DZ (a checkpoint saved before 2f90ccef holds the default -1018)
			}
			context.getInput().setCursorPos(mouse[0], mouse[1]);   // the drawn cursor where the full run left it
			log("resumed after step " + from + " " + list[from - 1] + " (checkpoint " + t.checkpoints.resume + "): running steps " + (from + 1) + ".." + list.length);
		} else if ((play7 == null || play7.isBlank()) && !java.util.Arrays.asList(list).contains("audit8")) {
			audit8();   // the start world read before anything is done in it: a world not ready stops the run here, before any filming
		}
		gasChainLoaded("at the start");
		steps(list, from);
		log("quests done: " + questsDone());
		log("final inventory: " + inventory());
	}

	static final String[] EP7_STEPS = {"setup", "well6", "hvBook", "hvCraft", "yard", "yardMistake", "yardFix", "gsu5", "ccBook", "ccCraft", "ccPlace", "ccBus", "ccAux", "ccGas",
			"ccStart", "peaker", "cavernBook", "thumps", "line", "drill", "brine", "leach", "sonar", "debrine", "views", "finish"};

	private void steps(String[] steps) {
		steps(steps, 0);
	}

	/** The steps from index {@code from} (a resumed run: the earlier ones are in its checkpoint), each numbered as in the whole list. */
	private void steps(String[] steps, int from) {
		for (int i = from; i < steps.length; i++) {
			int n = i + 1;
			log("step " + n + " " + steps[i]);
			plantCare();   // episode 5's starting-set boiler (no piped feed) and the plant's coal topped up between steps too, not only in the waits
			boolean dead = context.computeOnClient(c -> c.player == null || c.player.isDeadOrDying());
			if (dead) {
				log("WARNING: the player died before step " + steps[i] + "; respawned (pocket lost)");
				context.runOnClient(c -> c.player.respawn());
				context.waitTicks(40);
				context.setScreen(() -> null);
			}
			try {
				switch (steps[i]) {
					case "setup" -> setup7();
					case "survey" -> survey();
					case "hvBook" -> book(n, "hv_book", "high_voltage", "P04", T7);
					case "hvCraft" -> hvCraft(n);
					case "ccBook" -> book(n, "cc_book", "combined_cycle", "P12", T7);
					case "ccCraft" -> ccCraft(n);
					case "peaker" -> peaker(n);
					case "yard" -> yard(n);
					case "yardMistake" -> yardMistake(n);
					case "yardFix" -> yardFix(n);
					case "gsu5" -> gsu5(n);
					case "ccPlace" -> ccPlace(n);
					case "ccBus" -> ccBus(n);
					case "ccAux" -> ccAux(n);
					case "ccGas" -> ccGas(n);
					case "ccStart" -> ccStart(n);
					case "cavernBook" -> cavernBook(n);
					case "thumps" -> thumps(n);
					case "line" -> line(n);
					case "drill" -> drill(n);
					case "brine" -> brine(n);
					case "leach" -> leach(n);
					case "sonar" -> sonar(n);
					case "debrine" -> debrine(n);
					case "views" -> views(n);
					case "finish" -> finish(n);
					case "well6" -> well6(n);
					case "setup8" -> setup8();
					case "survey8" -> survey8();
					case "scint" -> scint(n);
					case "acidBook" -> book(n, "acid_book", "acid_plant", "A01", T8);
					case "acidCraft" -> acidCraft(n);
					case "acidPlace" -> acidPlace(n);
					case "acidRun" -> acidRun(n);
					case "cokeBook" -> book(n, "coke_book", "coke", "C01", T8);
					case "cokeCraft" -> cokeCraft(n);
					case "cokePlace" -> cokePlace(n);
					case "cokeRun" -> cokeRun(n);
					case "nh3Book" -> book(n, "nh3_book", "ammonia", "N01", T8);
					case "nh3Craft" -> nh3Craft(n);
					case "nh3Place" -> nh3Place(n);
					case "nh3Run" -> nh3Run(n);
					case "caBook" -> book(n, "ca_book", "chlor_alkali", "K01", T8);
					case "caCraft" -> caCraft(n);
					case "caPlace" -> caPlace(n);
					case "caMistake" -> caMistake(n);
					case "caFix" -> caFix(n);
					case "caRun" -> caRun(n);
					case "muBook" -> book(n, "mud_book", "oil_mud", "M01", T8);
					case "muCraft" -> muCraft(n);
					case "obmPlace" -> obmPlace(n);
					case "obmRun" -> obmRun(n);
					case "rigMove" -> rigMove(n);
					case "leaseFix" -> leaseFix(n);
					case "oilMud" -> oilMud(n);
					case "frBook" -> book(n, "frasch_book", "frasch", "F01", T8);
					case "frDrill" -> frDrill(n);
					case "frCraft" -> frCraft(n);
					case "frPlace" -> frPlace(n);
					case "frRun" -> frRun(n);
					case "views8" -> views8();
					case "pregen8" -> pregen8();
					case "finish8" -> finish8(n);
					case "power8" -> power8("step");
					case "open8" -> open8(n);
					case "ends8" -> ends8(n);
					case "endBook8" -> book(n, "end_book", "frasch", "E01", T8);
					case "audit8" -> audit8();
					default -> {
					}
				}
			} catch (Throwable e) {
				log("step " + steps[i] + " FAILED: " + e);
				e.printStackTrace();
				stepsFailed.add(steps[i]);
				if (System.getenv("BFS08_KEEP_GOING") != null) {   // working runs: carry on to find the next step's trouble too
					climbing = false;
					pin = null;
					context.getInput().releaseKey(o -> o.keyShift);
					context.getInput().releaseKey(o -> o.keyJump);
					stopFilm();
					context.setScreen(() -> null);
					survival();
					if (t.checkpoints != null && t.checkpoints.always) {
						// BFS08_CHECKPOINT_SAVE=always: a section's checkpoint is saved after its own step failed too (bfs08-fr3: frDrill and frRun
						// both failed and neither drilled nor frasch was saved), the save naming the failed steps
						checkpoint8(n, steps[i], steps);
					}
					continue;
				}
				climbing = false;
				pin = null;
				context.getInput().releaseKey(o -> o.keyShift);
				context.getInput().releaseKey(o -> o.keyJump);
				stopFilm();
				context.setScreen(() -> null);
				break;
			}
			checkpoint8(n, steps[i], steps);
		}
		log("on-camera corrections (moved wrongly / too quickly while filming): " + correctionsFilming + "; off camera " + correctionsOff + "; heap peak "
				+ FilmGround.peak() + " MB of " + FilmGround.maxHeapMb());
		if (correctionsFilming > 0) {
			log("WARNING: " + correctionsFilming + " server corrections while filming: the take fails");
		}
	}

	// ---- checkpoints and the start-world audit (TrailerClientGameTest.Checkpoints, tools/worldaudit.py) ----------------------------------

	/** The sections: a checkpoint is saved after each of these steps (when saving is on and no step has failed in the run). */
	static final Map<String, String> CHECKPOINTS8 = Map.of("setup8", "setup", "nh3Run", "chem", "caRun", "cellroom", "obmRun", "obm", "oilMud", "lease",
			"frDrill", "drilled", "frRun", "frasch");

	/** The steps that failed in this run (a checkpoint is saved after one only with BFS08_CHECKPOINT_SAVE=always, and says so). */
	private final List<String> stepsFailed = new ArrayList<>();

	private void checkpoint8(int n, String step, String[] steps) {
		String section = CHECKPOINTS8.get(step);
		if (section == null || t.checkpoints == null || !t.checkpoints.save) {
			return;
		}
		if (!stepsFailed.isEmpty() && !t.checkpoints.always) {
			log("checkpoint " + section + " not saved: steps failed before it in this run " + stepsFailed + " (BFS08_CHECKPOINT_SAVE=always saves anyway)");
			return;
		}
		t.checkpoints.save(server, section, n, step, steps, stepsFailed, this);
	}

	/**
	 * The start-world audit, off camera (about a minute): every machine and cell episode 8 relies on from earlier episodes
	 * (bfs08-deps.json, which tools/worldaudit.py reads on the Mac too), read with the mod's own readouts. It only reads. A check at level
	 * fail that does not pass stops the run at once (BFS08_AUDIT=warn: logged only; off: skipped).
	 */
	private void audit8() {
		String mode = System.getenv().getOrDefault("BFS08_AUDIT", "fail").trim().toLowerCase(Locale.ROOT);
		if (mode.equals("off")) {
			log("audit8: skipped (BFS08_AUDIT=off)");
			return;
		}
		long t0 = System.nanoTime();
		List<String> failed = TrailerClientGameTest.audit(server, "bfs08-deps.json", Bfs08Episode::log);
		log(String.format(Locale.ROOT, "audit8: the start world read in %.1f s: %s", (System.nanoTime() - t0) / 1e9, failed.isEmpty() ? "ready" : failed.size() + " FAILED"));
		for (String f : failed) {
			log("AUDIT FAILED: " + f);
		}
		if (!failed.isEmpty() && !mode.equals("warn")) {
			throw new IllegalStateException("the start world is not ready for episode 8 (" + failed.size() + " audit checks failed; first: " + failed.get(0) + ")");
		}
	}

	/** The render distance the films are made at (BFS08_RD; 32 by default, 24 the fallback). */
	static final int RD = Integer.parseInt(System.getenv().getOrDefault("BFS08_RD", "32"));

	static volatile int correctionsFilming, correctionsOff, correctionsThisFilm;
	private static boolean correctionsHooked;

	/** Counts the server's "moved wrongly" and "moved too quickly" lines (a correction the client then snaps to), in and out of films. */
	private void correctionsHook() {
		if (correctionsHooked) {
			return;
		}
		correctionsHooked = true;
		var ctx = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
		var a = new org.apache.logging.log4j.core.appender.AbstractAppender("bfs-corrections", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
			@Override
			public void append(org.apache.logging.log4j.core.LogEvent e) {
				String m = e.getMessage() == null ? "" : e.getMessage().getFormattedMessage();
				if (m.contains("moved wrongly") || m.contains("moved too quickly")) {
					if (filmingNow) {
						correctionsFilming++;
						correctionsThisFilm++;
					} else {
						correctionsOff++;
					}
				}
			}
		};
		a.start();
		ctx.getConfiguration().getRootLogger().addAppender(a, null, null);
		ctx.updateLoggers();
	}

	static volatile boolean filmingNow;
	private long filmWall0;

	// ---- positions ---------------------------------------------------------------------------------------------------------------------
	// The layouts are the proof scenes' (neoforge Bfs06Scenes). The ground at the gas well is levelled at top 63 (stand at y 64); the
	// lease at top 73 (stand at y 74).

	static final int G = Bfs04Episode.G, S = Bfs04Episode.S;
	static final BlockPos PANEL = Bfs04Episode.PANEL;
	static final BlockPos GEN = new BlockPos(-480, S, 968);             // the steam plant's generator (episode 5)
	static final BlockPos GSU = GEN.offset(-1, 0, 1);                   // episode 5's GSU, facing west against the generator
	static final BlockPos ROD5 = GEN.offset(-2, 0, 3);                  // its ground rod
	static final BlockPos FEEDER5 = new BlockPos(-474, S, 968), MAIN5 = new BlockPos(-473, S, 968);   // episode 5's lineup, unconnected
	/** The lineup against the generator: the main facing west, its back cell's back (the incoming terminal) on the generator's z 968 terminal; the feeder south of it. */
	static final BlockPos MAIN = new BlockPos(-483, S, 968), FEEDER = new BlockPos(-483, S, 969);
	static final BlockPos SEP_TOP = new BlockPos(-474, 66, 983);         // the separator's gas line, at its turn east (episode 4)

	// the lease (episode 3's oil well site, ground top 73): the crude unit laid as Bfs06Scenes.crudeUnit, its (12, 1, -5) the lease's tank
	static final int LG = 73, LS = 74;
	static BlockPos L(int rx, int ry, int rz) {
		return new BlockPos(-701 + rx, 73 + ry, 871 + rz);
	}
	static final BlockPos CRUDE_TANK = L(12, 1, -5), SKID = L(12, 1, 1), COLUMN = L(14, 1, 5), HEATER = L(16, 1, 6);
	static final BlockPos GASOLINE = L(6, 1, 5), KEROSENE = L(19, 1, 2), DIESEL_TANK = L(14, 1, 10), RESIDUE = L(10, 1, 10);
	static final BlockPos LDRY = L(11, 1, 1), LTURB = L(10, 1, 1), LBOIL = L(9, 1, 1), LFIRE = L(9, 0, 1), LPUMP = L(10, 1, 0), LWATER = L(10, 0, 0), LPIPE = L(9, 1, 0);
	static final BlockPos LEASE_TABLE = new BlockPos(-674, LS, 869);

	// the plants' pad south of the gas well: Bfs06Scenes.plastic's layout turned a quarter clockwise, its (rx, ry, rz) at (-440 - rz, 63 + ry, 990 + rx)
	static final int X0 = -440, Z0 = 990, ZG = 14, ZC = 38;
	static BlockPos W(int rx, int ry, int rz) {
		return new BlockPos(X0 - rz, 63 + ry, Z0 + rx);
	}
	/** A facing of the proof's layout, turned as the layout is (a quarter clockwise). */
	static Direction F(Direction d) {
		return d.getClockWise();
	}
	static final BlockPos COMP = W(18, 1, ZG), TEG = W(28, 1, ZG - 1), CHILLER = W(34, 1, ZG - 1), REFR = W(34, 1, ZG + 2), STAB = W(43, 1, ZG - 3),
			NGT = W(43, 1, ZG + 2), FLARE = W(41, 1, ZG - 9), SUBA = W(22, 1, ZG + 1), GAS2 = W(16, 1, ZG + 3);
	static final BlockPos BULLET = W(2, 1, ZC - 6), FURNACE = W(6, 1, ZC), QUENCH = W(13, 1, ZC), CGC = W(16, 1, ZC), COLD = W(25, 1, ZC), REFR2 = W(25, 1, ZC + 3),
			REACTOR = W(31, 1, ZC), PELLET = W(34, 1, ZC), PHOPPER = W(34, 0, ZC), SUBB = W(20, 1, ZC + 1), SUBC = W(34, 1, ZC + 1), DIESEL = W(17, 1, ZC + 6),
			GAS3 = W(32, 1, ZC + 8);
	static final BlockPos CPIPE = W(9, 1, ZC + 1), CWATER = W(9, 0, ZC + 2), CPUMP = W(9, 1, ZC + 2), CFIRE = W(7, 0, ZC + 2), CBOIL = W(7, 1, ZC + 2), CTURB = W(8, 1, ZC + 2);
	static final BlockPos PAD_TABLE = W(4, 1, ZG + 6);
	// the kiln and its bagging station on the gas set's busway, its gas off the pipeline gas line south of it
	static final BlockPos KILN = new BlockPos(-462, S, 1025), BAGGER = new BlockPos(-462, S, 1028);

	// the land rig over the deep field east of the well (centre -430.9, 989.3, radius 22.6, top -58): its hole H, laid as land-rig.md
	static final BlockPos H = new BlockPos(-447, S, 983);
	static BlockPos R(int dx, int dy, int dz) {
		return H.offset(dx, dy, dz);
	}
	static final BlockPos SUB = R(-4, 0, -4), MAST = R(-1, 6, -1), DRAWWORKS = R(-3, 6, 2), TANKS = R(6, 0, -5), PUMP1 = R(10, 0, -4), PUMP2 = R(10, 0, 0),
			HOUSE = R(-6, 0, 7), ACCUM = R(-12, 0, -12), BOP = R(0, 1, 0), MANIFOLD = R(0, 0, -9), MGS = R(2, 0, -8), RFLARE = R(4, 0, -8), CPANEL = R(3, 6, -3),
			MHOPPER = R(10, 0, 5), RIG_TABLE = R(-8, 0, -6);
	// the second source beside the plant (Tim, 2026-11-30, option 1; Bfs06Scenes.plantRig on this layout): a 1 MW gas set (panel, facing
	// north, skid x -478..-472, z 973..974), its unit substation backward (facing south, x -471..-468, 480 V west on the panel), its cable
	// up and onto the feeder's cable at (-467, 67, 969), and separator gas from the separator's gas line to the engine's south face
	static final BlockPos GAS4 = new BlockPos(-472, S, 973), U5 = new BlockPos(-468, S, 974);
	static final List<BlockPos> MV_TIE = path(new BlockPos(-467, S, 974), new BlockPos(-467, 67, 974), new BlockPos(-467, 67, 970));
	static final List<BlockPos> SET_GAS = path(new BlockPos(-474, 67, 981), new BlockPos(-474, 67, 976), new BlockPos(-474, S, 976), new BlockPos(-474, S, 975));
	/** The driller's console: a cell of the drill floor (the substructure's y 5) beside where the player stands on the floor, H (-3, 6, 3). */
	static final BlockPos CONSOLE = R(-2, 5, 2);
	/** The unit substation for the rig's industrial-tier parts, facing north (4.16 kV west, 480 V east of its front east cell). */
	static final BlockPos U4 = new BlockPos(-441, S, 995);
	static final BlockPos RPIPE = new BlockPos(-440, S, 990), RPUMP = new BlockPos(-440, S, 991), RWATER = new BlockPos(-440, G, 991), RTURB = new BlockPos(-439, S, 991),
			RBOIL = new BlockPos(-438, S, 991), RFIRE = new BlockPos(-438, G, 991);
	static final BlockPos MILL = new BlockPos(-430, S, 998), MILLBAG = new BlockPos(-430, S, 1002);

	// ---- runs (pipe, busway, cable) -------------------------------------------------------------------------------------------------

	static List<BlockPos> run(BlockPos a, BlockPos b) {
		List<BlockPos> out = new ArrayList<>();
		int dx = Integer.signum(b.getX() - a.getX()), dy = Integer.signum(b.getY() - a.getY()), dz = Integer.signum(b.getZ() - a.getZ());
		BlockPos p = a;
		out.add(p);
		while (!p.equals(b)) {
			p = p.offset(dx, dy, dz);
			out.add(p);
		}
		return out;
	}

	/** A path through corner points, each leg straight along one axis. */
	static List<BlockPos> path(BlockPos... corners) {
		List<BlockPos> out = new ArrayList<>();
		for (int i = 0; i + 1 < corners.length; i++) {
			List<BlockPos> leg = run(corners[i], corners[i + 1]);
			out.addAll(i == 0 ? leg : leg.subList(1, leg.size()));
		}
		if (corners.length == 1) {
			out.add(corners[0]);
		}
		return out;
	}

	/** The proof scene's straight runs, turned onto the pad. */
	static List<BlockPos> pr(int[]... cells) {
		List<BlockPos> out = new ArrayList<>();
		for (int[] c : cells) {
			out.add(W(c[0], c[1], c[2]));
		}
		return out;
	}

	static List<BlockPos> prX(int x1, int x2, int y, int z) {
		List<BlockPos> out = new ArrayList<>();
		int stepx = x2 >= x1 ? 1 : -1;
		for (int x = x1; x != x2 + stepx; x += stepx) {   // in the order given: each cell laid against the one before it
			out.add(W(x, y, z));
		}
		return out;
	}

	static List<BlockPos> prZ(int x, int y, int z1, int z2) {
		List<BlockPos> out = new ArrayList<>();
		int stepz = z2 >= z1 ? 1 : -1;
		for (int z = z1; z != z2 + stepz; z += stepz) {   // in the order given: each cell laid against the one before it
			out.add(W(x, y, z));
		}
		return out;
	}

	static List<BlockPos> prY(int x, int y1, int y2, int z) {
		List<BlockPos> out = new ArrayList<>();
		int stepy = y2 >= y1 ? 1 : -1;
		for (int y = y1; y != y2 + stepy; y += stepy) {   // in the order given: each cell laid against the one before it
			out.add(W(x, y, z));
		}
		return out;
	}

	@SafeVarargs
	static List<BlockPos> join(List<BlockPos>... parts) {
		List<BlockPos> out = new ArrayList<>();
		for (List<BlockPos> p : parts) {
			out.addAll(p);
		}
		return out;
	}

	// the gas plant's pipes and busway (Bfs06Scenes.plastic), on the pad
	static final List<BlockPos> SEP_LINE = join(path(SEP_TOP.east(), new BlockPos(-456, 66, 983), new BlockPos(-456, 66, 1004)), pr(new int[] {14, 2, ZG + 2}, new int[] {14, 1, ZG + 2}));
	static final List<BlockPos> SUCTION = join(pr(new int[] {14, 3, ZG + 1}), prX(14, 16, 3, ZG), pr(new int[] {16, 2, ZG}, new int[] {16, 1, ZG}, new int[] {17, 1, ZG}));
	static final List<BlockPos> GAS_TRAIN = pr(new int[] {27, 1, ZG - 1}, new int[] {33, 1, ZG - 1});
	static final List<BlockPos> YGRADE = pr(new int[] {41, 1, ZG - 2}, new int[] {41, 1, ZG - 3}, new int[] {41, 1, ZG - 4}, new int[] {42, 1, ZG - 4}, new int[] {43, 1, ZG - 4});
	static final List<BlockPos> NATGAS = prZ(43, 1, ZG - 1, ZG + 1);
	static final List<BlockPos> PIPELINE_N = join(pr(new int[] {41, 2, ZG - 1}, new int[] {41, 3, ZG - 1}), prZ(41, 3, ZG - 2, ZG - 8), pr(new int[] {41, 2, ZG - 8}, new int[] {41, 1, ZG - 8}));
	static final List<BlockPos> PIPELINE_S = join(prZ(41, 2, ZG, ZC - 12), prX(40, 28, 2, ZC - 12), pr(new int[] {28, 3, ZC - 12}, new int[] {28, 4, ZC - 12}), prZ(28, 4, ZC - 11, ZC - 5));
	static final List<BlockPos> LPG_LINE = join(prX(45, 48, 1, ZG - 3), prZ(48, 1, ZG - 2, ZC - 9), prX(47, 13, 1, ZC - 9));
	static final List<BlockPos> BUS_A = join(prZ(17, 1, ZG + 3, ZG + 5), prX(18, 34, 1, ZG + 5));
	static final List<BlockPos> BUS_A_LAST = pr(new int[] {34, 1, ZG + 4}, new int[] {34, 1, ZG + 3});   // to the refrigeration compressor's box: left out at first
	// the cracker's
	static final List<BlockPos> LPG_FEED = pr(new int[] {2, 1, ZC - 5}, new int[] {3, 1, ZC - 5}, new int[] {4, 1, ZC - 5}, new int[] {5, 1, ZC - 5}, new int[] {5, 1, ZC - 4},
			new int[] {5, 1, ZC - 3});
	static final List<BlockPos> CRACK_TRAIN = pr(new int[] {12, 1, ZC}, new int[] {15, 1, ZC}, new int[] {24, 1, ZC});
	static final List<BlockPos> LPG_BACK = join(prZ(28, 1, ZC - 2, ZC - 6), prX(27, 14, 1, ZC - 6));
	static final List<BlockPos> ETHYLENE = pr(new int[] {28, 2, ZC - 1}, new int[] {29, 2, ZC - 1}, new int[] {30, 2, ZC - 1}, new int[] {30, 1, ZC - 1});
	static final List<BlockPos> FUEL_BACK = join(pr(new int[] {28, 3, ZC}, new int[] {28, 4, ZC}), prZ(28, 4, ZC - 1, ZC - 4), prX(27, 10, 4, ZC - 4),
			pr(new int[] {10, 3, ZC - 4}, new int[] {10, 2, ZC - 4}, new int[] {10, 1, ZC - 4}));
	static final List<BlockPos> GAS3_FUEL = join(prZ(28, 4, ZC + 1, ZC + 3), prZ(28, 5, ZC + 3, ZC + 8), pr(new int[] {28, 4, ZC + 8}, new int[] {28, 3, ZC + 8}));
	static final List<BlockPos> BUS_D = join(prX(18, 31, 1, ZC + 6), pr(new int[] {20, 1, ZC + 5}), prZ(31, 1, ZC + 5, ZC + 1));
	static final List<BlockPos> BUS_G3 = join(pr(new int[] {33, 1, ZC + 8}, new int[] {33, 1, ZC + 7}, new int[] {33, 1, ZC + 6}), prY(33, 2, 4, ZC + 6), prX(32, 25, 4, ZC + 6),
			pr(new int[] {25, 4, ZC + 5}), prY(25, 4, 1, ZC + 4));
	static final List<BlockPos> BUS_G3_C = pr(new int[] {34, 1, ZC + 6}, new int[] {34, 1, ZC + 5});    // to the pelletizer's unit substation, set last
	// the kiln's busway (off the gas set's run, west along z 1024 and down its west side) and its gas (off the pipeline gas line)
	static final List<BlockPos> BUS_KILN = path(new BlockPos(-460, S, 1024), new BlockPos(-463, S, 1024), new BlockPos(-463, S, 1028));
	static final List<BlockPos> KILN_GAS = path(new BlockPos(-459, 65, 1030), new BlockPos(-459, 65, 1027), new BlockPos(-459, S, 1027));
	// the crude unit's pipes at the lease
	static final List<BlockPos> L_CRUDE = List.of(L(13, 1, -1), L(13, 1, 0));
	static final List<BlockPos> L_PRODUCTS = List.of(L(12, 1, 5), L(11, 1, 5), L(10, 1, 5), L(16, 1, 5), L(17, 1, 5), L(18, 1, 5), L(15, 1, 7), L(15, 1, 8), L(15, 1, 9),
			L(13, 1, 6), L(13, 1, 7), L(13, 1, 8), L(13, 1, 9));
	// the medium-voltage cable: up out of the feeder's top, east over the plant at y 67, south to the drive house's west end; a branch on
	// south and east to the rig's unit substation
	static final List<BlockPos> MV_RUN = path(new BlockPos(-481, 67, 969), new BlockPos(-455, 67, 969), new BlockPos(-455, 67, 990), new BlockPos(-454, 67, 990),
			new BlockPos(-454, S, 990));
	static final List<BlockPos> MV_BRANCH = path(new BlockPos(-455, 67, 991), new BlockPos(-455, 67, 995), new BlockPos(-442, 67, 995), new BlockPos(-442, S, 995));
	static final List<BlockPos> LV_HOPPER = path(new BlockPos(-437, S, 995), new BlockPos(-436, S, 995), new BlockPos(-436, S, 988));
	static final List<BlockPos> LV_MILL = path(new BlockPos(-437, S, 996), new BlockPos(-437, S, 998), new BlockPos(-431, S, 998));
	static final List<BlockPos> CHOKE_LINE = List.of(R(0, 1, -1), R(0, 1, -2), R(0, 1, -3), R(0, 1, -4), R(0, 1, -5));


	/** Film only: the receptacle and plug adapter named without their standard's name, the dry-type with its high side's label read from the standard (as episode 3). */
	private void labels() {
		double amps = dev.wildcatter.energy.PlugType.NEMA_5_15.amps();
		String tag = " (" + Voltage.LOW.label() + ", " + Math.round(amps) + " A)";
		Map<String, String> over = Map.of("block.wildcatter.receptacle_nema_5_15", "Receptacle" + tag, "block.wildcatter.plug_nema_5_15", "Plug Adapter" + tag,
				"block.wildcatter.dry_type_transformer", "Dry-Type Transformer (LV / " + Voltage.INDUSTRIAL.label() + ", 75 kVA)");
		context.runOnClient(c -> {
			net.minecraft.locale.Language base = net.minecraft.locale.Language.getInstance();
			net.minecraft.locale.Language.inject(new net.minecraft.locale.Language() {
				@Override
				public String getOrDefault(String key, String fallback) {
					String v = over.get(key);
					return v != null ? v : base.getOrDefault(key, fallback);
				}

				@Override
				public boolean has(String key) {
					return over.containsKey(key) || base.has(key);
				}

				@Override
				public boolean isDefaultRightToLeft() {
					return base.isDefaultRightToLeft();
				}

				@Override
				public net.minecraft.util.FormattedCharSequence getVisualOrder(net.minecraft.network.chat.FormattedText text) {
					return base.getVisualOrder(text);
				}
			});
		});
	}

	// ---- film time -----------------------------------------------------------------------------------------------------------------------

	/** Client ticks since the game started. A take's time is its ticks over 20 (film60: three frames a tick, whatever the clock). */
	private static volatile long clientTicks;
	private static boolean ticking;
	private long filmTick0;

	private void tickHook() {
		if (!ticking) {
			ticking = true;
			net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(c -> clientTicks++);
		}
	}

	/** Seconds of the take filmed so far (game time). */
	private double filmTime() {
		return (clientTicks - filmTick0) / 20.0;
	}

	/**
	 * Waits until the take is {@code sec} seconds in (game time), so each beat lands where its paragraph of narration wants it (the
	 * episode's lengths, videos/longform/built-from-scratch/ep03); off camera it does not wait.
	 */
	private void until(double sec) {
		if (!filming) {
			return;
		}
		int left = (int) Math.ceil((sec - filmTime()) * 20 - 1e-6);
		if (left > 0) {
			context.waitTicks(left);
		} else if (left < -4) {
			log(String.format(Locale.ROOT, "late: %s wanted %.2f s, at %.2f s", filmId, sec, filmTime()));
		}
	}

	/** No readout carried over from the last take. */
	private void clearReadout() {
		context.runOnClient(c -> c.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false));
		context.waitTick();
	}

	// ---- filming ------------------------------------------------------------------------------------------------------------------------

	private Filming film;

	private void startFilm(int n, String name) {
		if (!wanted(n) && !(shots != null && shots.contains(name))) {
			return;
		}
		filmId = String.format(Locale.ROOT, "bfs08__%02d_%s", n, name);
		int items = server.computeOnServer(srv -> {
			Vec3 at = sp(srv).position();
			return FilmGround.clearItems(srv.overworld(), new net.minecraft.world.phys.AABB(at, at).inflate(160, 96, 160));
		});
		if (items > 0) {
			log("off camera: " + items + " loose items taken away before " + filmId);
		}
		drawnForFilm(filmId);
		clearReadout();
		context.waitTicks(2);
		correctionsThisFilm = 0;
		filmWall0 = System.nanoTime();
		filmingNow = true;
		film = context.computeOnClient(client -> Filming.start(client, filmId));
		filmTick0 = clientTicks;
		filming = true;
	}

	private void stopFilm() {
		if (film != null) {
			settle();
			context.waitTicks(10);
			film.stop();
			filmingNow = false;
			log(String.format(Locale.ROOT, "filmed %s (%.2f s); wall %.1f s; corrections %d; heap peak %d MB", filmId, filmTime(),
					(System.nanoTime() - filmWall0) / 1e9, correctionsThisFilm, FilmGround.peak()));
			if (correctionsThisFilm > 0) {
				log("WARNING: " + correctionsThisFilm + " server corrections in " + filmId);
			}
			film = null;
		}
		filming = false;
	}

	/** Logs a beat with its time from the film's start (the edit cuts to these). */
	private void mark(String what) {
		if (filming) {
			log(String.format(Locale.ROOT, "event %s %s at %.2f s", filmId, what, filmTime()));
		} else {
			log("beat (unfilmed) " + what);
		}
	}

	private void hud(boolean shown) {
		context.runOnClient(client -> {
			if (client.gui.hud.isHidden() == shown) {
				client.gui.hud.toggle();
			}
		});
	}

	private void survival() {
		if (home != null) {
			Vec3 h = home;
			home = null;
			stand(h.x, h.y, h.z, 0, 0);
		}
		server.runCommand("gamemode survival @p");
		hud(true);
		context.waitTicks(5);
	}

	/** Where the player stood when the camera took over, so survival() hands back on the ground, not at the drone's height. */
	@Kept private Vec3 home;

	private void spectator() {
		if (home == null) {
			home = context.computeOnClient(c -> c.player.position());
		}
		server.runCommand("gamemode spectator @p");
		hud(false);
		context.waitTicks(5);
	}

	// ---- the drawn cursor ---------------------------------------------------------------------------------------------------------------

	static volatile boolean cursorOn;
	private static boolean hooked;

	/** A small arrow drawn over every screen at the mouse, as the film has no system cursor. */
	private void cursorHook() {
		if (hooked) {
			return;
		}
		hooked = true;
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, sw, sh) ->
				net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterExtract(screen).register((s, g, mx, my, partial) -> {
					if (!cursorOn) {
						return;
					}
					// an arrow 10 GUI pixels tall: black outline, white fill
					int[] w = {1, 2, 3, 4, 5, 6, 7, 4, 2, 1};
					for (int row = 0; row < w.length; row++) {
						g.fill(mx - 1, my + row - 1, mx + w[row] + 1, my + row + 2, 0xFF000000);
					}
					for (int row = 0; row < w.length; row++) {
						g.fill(mx, my + row, mx + w[row], my + row + 1, 0xFFFFFFFF);
					}
				}));
	}

	// ---- the player's hands -------------------------------------------------------------------------------------------------------------

	private ServerPlayer sp(net.minecraft.server.MinecraftServer srv) {
		return srv.getPlayerList().getPlayers().get(0);
	}

	/** Stands the player at a block's top centre (feet at y), looking at yaw/pitch. */
	private void stand(double x, double y, double z, float yaw, float pitch) {
		Vec3 was = context.computeOnClient(c -> c.player.position());
		boolean far = was.distanceTo(new Vec3(x, y, z)) > 48;
		server.runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", x, y, z, yaw, pitch));
		context.runOnClient(client -> {
			client.player.snapTo(x, y, z, yaw, pitch);
			client.player.setDeltaMovement(Vec3.ZERO);
		});
		if (far) {
			drawn("after a teleport to " + String.format(Locale.ROOT, "%.0f %.0f %.0f", x, y, z));
		} else {
			context.waitTicks(3);
		}
	}

	private void standAt(BlockPos feet, Vec3 lookAt) {
		Vec3 eye = Vec3.atBottomCenterOf(feet).add(0, 1.62, 0);
		float[] yp = yawPitch(eye, lookAt);
		stand(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, yp[0], yp[1]);
	}

	private static float[] yawPitch(Vec3 eye, Vec3 at) {
		double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		return new float[] {yaw, pitch};
	}

	/** Turns the player's head smoothly to look at a point over {@code ticks}. */
	private void face(Vec3 at, int ticks) {
		float[] from = context.computeOnClient(c -> new float[] {c.player.getYRot(), c.player.getXRot()});
		Vec3 eye = context.computeOnClient(c -> c.player.getEyePosition());
		float[] to = yawPitch(eye, at);
		float dyaw = to[0] - from[0];
		while (dyaw > 180) {
			dyaw -= 360;
		}
		while (dyaw < -180) {
			dyaw += 360;
		}
		// no turn faster than about 150 degrees a second, eased in and out
		ticks = Math.max(ticks, (int) Math.ceil(Math.max(Math.abs(dyaw), Math.abs(to[1] - from[1])) / 7.5));
		for (int i = 1; i <= ticks; i++) {
			double s = (double) i / ticks;
			s = s * s * (3 - 2 * s);
			float yaw = (float) (from[0] + dyaw * s), pitch = (float) (from[1] + (to[1] - from[1]) * s);
			context.runOnClient(c -> {
				c.player.setYRot(yaw);
				c.player.setXRot(pitch);
				c.player.setYHeadRot(yaw);
			});
			context.waitTick();
		}
	}

	private Direction faceToward(BlockPos pos) {
		Vec3 eye = context.computeOnClient(c -> c.player.getEyePosition());
		Vec3 d = eye.subtract(Vec3.atCenterOf(pos));
		return Direction.getApproximateNearest(d.x, d.y, d.z);
	}

	private boolean air(BlockPos p) {
		return context.computeOnClient(c -> c.level.getBlockState(p).isAir());
	}

	/** Breaks a block as holding the attack button does: the client's destroy loop each tick, the arm swinging. */
	/** Walks within reach of a part first (as a player does), then takes it up with the held tool; a part that stays is an error. */
	private void digInReach(BlockPos pos) {
		if (air(pos)) {
			return;
		}
		Vec3 eye = context.computeOnClient(c -> c.player.getEyePosition());
		if (eye.distanceTo(Vec3.atCenterOf(pos)) > 4.0) {
			BlockPos st = standFor(pos, pos.offset(-2, 0, 2), 4.0);
			if (st != null) {
				goTo(st, Vec3.atCenterOf(pos));
			}
		}
		hold(Items.IRON_PICKAXE);
		if (!dig(pos, 400)) {
			throw new IllegalStateException("could not take up " + state(pos) + " at " + pos.toShortString());
		}
	}

	private boolean dig(BlockPos pos, int max) {
		Direction side = faceToward(pos);
		face(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.45)), 8);
		context.runOnClient(c -> {
			c.gameMode.startDestroyBlock(pos, side);
			c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
		});
		for (int i = 0; i < max; i++) {
			context.waitTick();
			if (air(pos)) {
				break;
			}
			context.runOnClient(c -> {
				if (c.gameMode.continueDestroyBlock(pos, side)) {
					c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
				}
			});
		}
		boolean broke = air(pos);
		context.runOnClient(c -> c.gameMode.stopDestroyBlock());
		context.waitTicks(14);
		if (broke) {
			collect();
		}
		return broke;
	}

	/** A drop left lying within a few blocks: the player steps over to it (on the same level, if the ground allows) and back. */
	private void collect() {
		Vec3 drop = context.computeOnClient(c -> {
			var items = c.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, c.player.getBoundingBox().inflate(4, 3, 4));
			return items.isEmpty() ? null : items.get(0).position();
		});
		if (drop == null) {
			return;
		}
		Vec3 home = context.computeOnClient(c -> c.player.position());
		BlockPos cell = BlockPos.containing(drop.x, home.y + 0.1, drop.z);
		if (!clear(cell) || !clear(cell.above()) || !solid(cell.below())) {
			log("a drop at " + drop + " out of reach");
			return;
		}
		BlockPos back = BlockPos.containing(home.x, home.y + 0.01, home.z);
		if (!walkTo(cell)) {
			log("a drop at " + drop + " left (no walk to it)");
			return;
		}
		context.waitTicks(6);
		walkTo(back);
		mark("stepped over for a drop");
	}

	/** Uses the held item on a block's face (places a block, opens a table or furnace), as a right-click does. */
	private void useOn(BlockPos pos, Direction side) {
		face(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5)), 8);
		context.runOnClient(c -> {
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5)), side, pos, false);
			if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
				c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
			}
		});
		context.waitTicks(6);
	}

	private void useHeld() {
		context.runOnClient(c -> c.gameMode.useItem(c.player, InteractionHand.MAIN_HAND));
		context.waitTicks(6);
	}

	private int hotbarOf(Item item) {
		return context.computeOnClient(c -> {
			for (int i = 0; i < 9; i++) {
				if (c.player.getInventory().getItem(i).is(item)) {
					return i;
				}
			}
			return -1;
		});
	}

	/** Picks the hotbar slot holding {@code item} with its number key. */
	private void hold(Item item) {
		int i = hotbarOf(item);
		if (i < 0) {
			// not in the hotbar: moved there from the pack (an empty hotbar slot, or the last one), as a player drags it down
			i = server.computeOnServer(srv -> {
				var inv = sp(srv).getInventory();
				int from = -1;
				for (int k = 9; k < 36; k++) {
					if (inv.getItem(k).is(item)) {
						from = k;
						break;
					}
				}
				if (from < 0) {
					return -1;
				}
				int to = 8;
				for (int k = 2; k < 9; k++) {
					if (inv.getItem(k).isEmpty()) {
						to = k;
						break;
					}
				}
				ItemStack a = inv.getItem(from).copy(), b = inv.getItem(to).copy();
				inv.setItem(to, a);
				inv.setItem(from, b);
				return to;
			});
			context.waitTicks(3);
		}
		if (i < 0) {
			throw new IllegalStateException("no " + item + " in the inventory: " + inventory());
		}
		final int slot = i;
		context.getInput().pressKey(o -> o.keyHotbarSlots[slot]);
		context.waitTicks(4);
	}

	private String inventory() {
		return context.computeOnClient(c -> {
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < 36; i++) {
				ItemStack s = c.player.getInventory().getItem(i);
				if (!s.isEmpty()) {
					b.append(i).append(':').append(s.getCount()).append(' ').append(s.getItem()).append(", ");
				}
			}
			return b.toString();
		});
	}

	private int count(Item item) {
		return context.computeOnClient(c -> {
			int n = 0;
			for (int i = 0; i < 36; i++) {
				ItemStack s = c.player.getInventory().getItem(i);
				if (s.is(item)) {
					n += s.getCount();
				}
			}
			return n;
		});
	}

	/** What was gathered off camera, given by command, logged for the edit's label. */
	private void give(String item, int n, String why) {
		// a full pocket drops what is given on the ground: what this episode no longer needs is put away first (episode 6's fix)
		int free = server.computeOnServer(srv -> {
			var inv = sp(srv).getInventory();
			int k = 0;
			for (int i = 0; i < 36; i++) {
				if (inv.getItem(i).isEmpty()) {
					k++;
				}
			}
			return k;
		});
		if (free < 6) {
			tidy();
		}
		String id = item.contains("[") ? item.substring(0, item.indexOf('[')) : item;
		Item it = item(id);
		java.util.function.IntSupplier held = () -> server.computeOnServer(srv -> {
			var inv = sp(srv).getInventory();
			int k = 0;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				if (inv.getItem(i).is(it)) {
					k += inv.getItem(i).getCount();
				}
			}
			return k;
		});
		int before = held.getAsInt();
		server.runCommand("give @p " + item + " " + n);
		log("given off camera: " + n + " " + item + " (" + why + ")");
		context.waitTicks(2);
		int after = held.getAsInt();
		if (after < before + n) {
			throw new IllegalStateException("given " + n + " " + item + " but the pocket took " + (after - before) + " (full?): " + inventory());
		}
	}

	// ---- screens --------------------------------------------------------------------------------------------------------------------------

	private static int field(AbstractContainerScreen<?> s, String name) {
		try {
			java.lang.reflect.Field f = AbstractContainerScreen.class.getDeclaredField(name);
			f.setAccessible(true);
			return f.getInt(s);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	@Kept private double[] mouse = {0, 0};

	/** Moves the mouse (window coordinates) smoothly to a slot's centre. */
	private void moveTo(int slot) {
		double[] to = context.computeOnClient(c -> {
			AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) c.gui.screen();
			Slot sl = s.getMenu().slots.get(slot);
			double gx = field(s, "leftPos") + sl.x + 8, gy = field(s, "topPos") + sl.y + 8;
			double k = (double) c.getWindow().getScreenWidth() / c.getWindow().getGuiScaledWidth();
			return new double[] {gx * k, gy * k};
		});
		glide(to, glideTicks);
	}

	private void glide(double[] to, int ticks) {
		double[] from = mouse.clone();
		for (int i = 1; i <= ticks; i++) {
			double s = (double) i / ticks;
			s = s * s * (3 - 2 * s);
			context.getInput().setCursorPos(from[0] + (to[0] - from[0]) * s, from[1] + (to[1] - from[1]) * s);
			context.waitTick();
		}
		mouse = to;
	}

	private void centreMouse() {
		double[] mid = context.computeOnClient(c -> new double[] {c.getWindow().getScreenWidth() / 2.0, c.getWindow().getScreenHeight() / 2.0});
		context.getInput().setCursorPos(mid[0], mid[1]);
		mouse = mid;
	}

	/** The mouse's move to a slot and the pause after a click, in ticks (paceCraft sets them so a craft fills its time). */
	@Kept private int glideTicks = 7, clickWait = 5;

	private void click(int slot, int button, ContainerInput kind) {
		moveTo(slot);
		context.runOnClient(c -> {
			AbstractContainerMenu m = c.player.containerMenu;
			c.gameMode.handleContainerInput(m.containerId, slot, button, kind, c.player);
		});
		context.waitTicks(clickWait);
	}

	/** The clicks craft() makes: for each ingredient, the pick-up, a right click a cell a time, the rest put back; the takes and the drop. */
	private static int clicks(String[] pattern, Map<Character, Item> key, int times) {
		int n = 0;
		for (char k : key.keySet()) {
			n += 2;
			for (String row : pattern) {
				for (char ch : row.toCharArray()) {
					if (ch == k) {
						n += times;
					}
				}
			}
		}
		return n + times + 1;
	}

	/** The mouse slowed (never sped past its usual pace) so a craft of {@code clicks} clicks ends about {@code endSec} into the take. */
	private void paceCraft(int clicks, double endSec) {
		glideTicks = 7;
		clickWait = 5;
		if (filming) {
			int per = (int) Math.floor(((endSec - filmTime()) * 20 - 16) / clicks);
			per = Math.max(12, Math.min(30, per));
			glideTicks = Math.max(7, (int) Math.round(per * 0.6));
			clickWait = Math.max(5, per - glideTicks);
		}
	}

	private void left(int slot) {
		click(slot, 0, ContainerInput.PICKUP);
	}

	private void right(int slot) {
		click(slot, 1, ContainerInput.PICKUP);
	}

	private void shift(int slot) {
		click(slot, 0, ContainerInput.QUICK_MOVE);
	}

	/** The menu slot (from {@code from} on: the player's own slots) holding the most of {@code item}. */
	private int slotOf(Item item, int from) {
		return context.computeOnClient(c -> {
			AbstractContainerMenu m = c.player.containerMenu;
			int best = -1, most = 0;
			for (int i = from; i < m.slots.size(); i++) {
				ItemStack s = m.slots.get(i).getItem();
				if (s.is(item) && s.getCount() > most) {
					best = i;
					most = s.getCount();
				}
			}
			if (best < 0) {
				throw new IllegalStateException("no " + item + " in the open menu from slot " + from);
			}
			return best;
		});
	}

	/** An empty slot in the menu's hotbar row (its last nine slots before any offhand), or else any empty player slot. */
	private int emptySlot(int from, int hotbarStart) {
		return context.computeOnClient(c -> {
			AbstractContainerMenu m = c.player.containerMenu;
			for (int i = hotbarStart; i < hotbarStart + 9; i++) {
				if (m.slots.get(i).getItem().isEmpty()) {
					return i;
				}
			}
			for (int i = from; i < m.slots.size(); i++) {
				if (m.slots.get(i).getItem().isEmpty()) {
					return i;
				}
			}
			throw new IllegalStateException("no empty slot");
		});
	}

	private boolean carrying() {
		return context.computeOnClient(c -> !c.player.containerMenu.getCarried().isEmpty());
	}

	/**
	 * Lays a recipe in the open grid (slot 1 on, {@code width} wide) a cell at a time with right clicks, then takes the result {@code times}
	 * and drops it into the hotbar. {@code pattern} rows use the keys of {@code key}; spaces are empty cells. Returns where the result went.
	 */
	private int craft(int width, String[] pattern, Map<Character, Item> key, int times, int playerFrom, int hotbarStart) {
		for (Map.Entry<Character, Item> e : key.entrySet()) {
			int src = slotOf(e.getValue(), playerFrom);
			left(src);
			for (int r = 0; r < pattern.length; r++) {
				for (int col = 0; col < pattern[r].length(); col++) {
					if (pattern[r].charAt(col) == e.getKey()) {
						for (int k = 0; k < times; k++) {
							if (!carrying()) {
								// the stack ran out: the next stack of the same thing picked up, as a player would
								src = slotOf(e.getValue(), playerFrom);
								left(src);
							}
							right(1 + r * width + col);
						}
					}
				}
			}
			if (carrying()) {
				left(src);
			}
		}
		context.waitTicks(4);
		for (int i = 0; i < times; i++) {
			left(0);
		}
		ItemStack made = context.computeOnClient(c -> c.player.containerMenu.getCarried().copy());
		int dest = emptySlot(playerFrom, hotbarStart);
		context.waitTicks(4);
		left(dest);
		log("crafted " + made.getCount() + " " + made.getItem() + " into slot " + dest);
		return dest;
	}

	private void closeScreen() {
		context.runOnClient(c -> {
			if (c.player.containerMenu != c.player.inventoryMenu) {
				c.player.closeContainer();
			} else {
				c.gui.setScreen(null);
			}
		});
		cursorOn = false;
		context.waitTicks(5);
	}

	private void openInventory() {
		context.runOnClient(c -> c.setScreenAndShow(new InventoryScreen(c.player)));
		context.waitTicks(4);
		centreMouse();
		cursorOn = true;
		context.waitTicks(6);
	}

	private void openBlock(BlockPos pos) {
		useOn(pos, faceToward(pos));
		context.waitTicks(4);
		boolean open = context.computeOnClient(c -> c.gui.screen() instanceof AbstractContainerScreen);
		if (!open) {
			throw new IllegalStateException("no screen opened at " + pos.toShortString());
		}
		centreMouse();
		cursorOn = true;
		context.waitTicks(6);
	}

	// ---- the quest book -------------------------------------------------------------------------------------------------------------------

	private String questsDone() {
		return server.computeOnServer(srv -> String.join(", ", dev.wildcatter.quest.QuestData.get(srv).of(sp(srv).getStringUUID()).done));
	}

	private boolean questDone(String id) {
		return server.computeOnServer(srv -> dev.wildcatter.quest.QuestData.get(srv).of(sp(srv).getStringUUID()).done.contains("wildcatter:" + id));
	}

	private void waitQuest(String id) {
		for (int i = 0; i < 60 && !questDone(id); i++) {
			context.waitTicks(5);
		}
		if (!questDone(id)) {
			throw new IllegalStateException("quest " + id + " did not tick: " + questsDone() + " | " + inventory());
		}
		mark("quest " + id + " done");
		context.waitTicks(25);   // the client's copy and the chat line
	}

	/** Opens the quest book from the hotbar on {@code quest}'s page and holds it. */
	private void book(String quest, int holdTicks) {
		hold(WildcatterItems.QUEST_BOOK);
		context.runOnClient(c -> c.gui.toastManager().clear());
		useHeld();
		context.waitTicks(6);
		context.runOnClient(c -> {
			if (c.gui.screen() instanceof QuestScreen q) {
				q.open(Identifier.parse("wildcatter:" + quest), true);
			}
		});
		mark("book on " + quest);
		context.waitTicks(holdTicks);
		context.setScreen(() -> null);
		context.waitTicks(4);
	}

	private void claim(String quest) {
		context.runOnClient(c -> dev.wildcatter.quest.QuestNet.claim(Identifier.parse("wildcatter:" + quest)));
		mark("claimed " + quest);
		context.waitTicks(20);
	}

	// ---- the world ------------------------------------------------------------------------------------------------------------------------

	private BlockState state(BlockPos p) {
		return server.computeOnServer(srv -> srv.overworld().getBlockState(p));
	}

	private boolean solid(BlockPos p) {
		return server.computeOnServer(srv -> srv.overworld().getBlockState(p).isFaceSturdy(srv.overworld(), p, Direction.UP));
	}

	private boolean clear(BlockPos p) {
		return server.computeOnServer(srv -> srv.overworld().getBlockState(p).getCollisionShape(srv.overworld(), p).isEmpty()
				&& srv.overworld().getFluidState(p).isEmpty());
	}

	/** A cell the player can stand in (solid under, two clear) within reach of {@code target} with a clear line to it, nearest to {@code near}. */
	private BlockPos standFor(BlockPos target, BlockPos near, double reach) {
		return server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			BlockPos best = null;
			double bestD = 1e9;
			for (BlockPos p : BlockPos.betweenClosed(target.offset(-3, -3, -3), target.offset(3, 1, 3))) {
				if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
						|| !level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
						|| !level.getFluidState(p).isEmpty() || !level.getFluidState(p.above()).isEmpty()) {
					continue;
				}
				Vec3 eye = Vec3.atBottomCenterOf(p).add(0, 1.62, 0);
				Vec3 c = Vec3.atCenterOf(target);
				if (eye.distanceTo(c) > reach || eye.distanceTo(c) < 1.2) {
					continue;
				}
				var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, c, net.minecraft.world.level.ClipContext.Block.OUTLINE,
						net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
				if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || !hit.getBlockPos().equals(target)) {
					continue;
				}
				if (p.equals(target.above()) || nearRiser(p)) {
					continue;   // never on top of it, looking down; never by the live riser
				}
				// the same level as the block, so its drop falls where the player picks it up
				double d = p.distSqr(near) + Math.abs(p.getY() - target.getY()) * 40;
				if (d < bestD) {
					bestD = d;
					best = p.immutable();
				}
			}
			return best;
		});
	}

	/** A camera relative to the base corner (bx, by, bz). */
	private Bfs08Films.Cam cam(double x, double y, double z, double tx, double ty, double tz) {
		return new Bfs08Films.Cam(x, y, z, tx, ty, tz);
	}

	/** A spectator drone move between two cameras, HUD hidden. */
	private void drone(int n, String name, Bfs08Films.Cam a, Bfs08Films.Cam b, int ticks) {
		t.ox = bx;
		t.gy = by;
		t.oz = bz;
		t.camera(a, true);
		context.waitTicks(wanted(n) || shots != null && shots.contains(name) ? 120 : 2);
		t.camera(a, true);
		context.waitTicks(10);
		startFilm(n, name);
		for (int i = 0; i <= ticks; i++) {
			t.camera(a.lerp(b, (double) i / ticks), false);
			context.waitTick();
		}
		stopFilm();
	}

	// ---- 2: punch a tree ------------------------------------------------------------------------------------------------------------------



	private boolean pathClear(BlockPos a, BlockPos b) {
		Vec3 va = Vec3.atBottomCenterOf(a), vb = Vec3.atBottomCenterOf(b);
		int n = (int) Math.ceil(va.distanceTo(vb) * 2);
		for (int i = 0; i <= n; i++) {
			Vec3 v = va.lerp(vb, (double) i / Math.max(1, n));
			BlockPos c = BlockPos.containing(v.x, a.getY() + 0.1, v.z);
			if (!clear(c) || !clear(c.above()) || !solid(c.below())) {
				return false;
			}
		}
		return true;
	}




	private void set(BlockPos p, BlockState s) {
		server.computeOnServer(srv -> srv.overworld().setBlock(p, s, 3));
	}

	// ---- small hands ----------------------------------------------------------------------------------------------------------------------

	/** The held item used on a block's face: places a block or wire, fills, reads (useOn, as a right-click). */
	private void put(Item what, BlockPos on, Direction face) {
		hold(what);
		useOn(on, face);
		context.waitTicks(6);
	}

	/** As put(), sneaking: setting a part on a machine (a click on a machine otherwise reads it or opens it, as in play). */
	private void sneakPut(Item what, BlockPos on, Direction face) {
		hold(what);
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(4);
		useOn(on, face);
		if (!climbing) {
			context.getInput().releaseKey(o -> o.keyShift);
		}
		context.waitTicks(6);
	}

	/** Reads a block with the power meter (a right-click with it), and logs the reading the player sees. */
	private void meter(BlockPos at) {
		reach(at);
		hold(WildcatterItems.POWER_METER);
		context.waitTicks(4);
		useOn(at, faceToward(at));
		mark("meter on " + at.toShortString() + ": " + reading(at));
		if (!filming) {
			context.waitTicks(10);
		}
	}

	/** As meter(), the click held until {@code ready} reads true on a tick (up to 10 s); logged if it never does. */
	private void meterWhen(BlockPos at, java.util.function.BooleanSupplier ready) {
		reach(at);
		hold(WildcatterItems.POWER_METER);
		context.waitTicks(4);
		int i = 0;
		for (; i < 200 && !ready.getAsBoolean(); i++) {
			context.waitTick();
		}
		if (i >= 200) {
			log("WARNING: the meter on " + at.toShortString() + " clicked without its reading ready: " + cut(reading(at)));
		}
		useOn(at, faceToward(at));
		mark("meter on " + at.toShortString() + ": " + reading(at));
		if (!filming) {
			context.waitTicks(10);
		}
	}

	private String reading(BlockPos at) {
		return server.computeOnServer(srv -> {
			var be = dev.wildcatter.multiblock.BigParts.entity(srv.overworld(), at);
			return be instanceof Inspectable i ? i.inspect().getString() : String.valueOf(be);
		});
	}

	/** An empty hand (the last hotbar slot), for reading a boiler or a turbine by hand. */
	private void emptyHand() {
		server.computeOnServer(srv -> {
			var inv = sp(srv).getInventory();
			if (!inv.getItem(8).isEmpty()) {
				for (int k = 9; k < 36; k++) {
					if (inv.getItem(k).isEmpty()) {
						inv.setItem(k, inv.getItem(8).copy());
						inv.setItem(8, ItemStack.EMPTY);
						break;
					}
				}
			}
			return null;
		});
		context.waitTicks(2);
		context.getInput().pressKey(o -> o.keyHotbarSlots[8]);
		context.waitTicks(4);
	}

	private void handRead(BlockPos at) {
		emptyHand();
		useOn(at, faceToward(at));
		mark("read by hand " + at.toShortString() + ": " + reading(at));
		context.waitTicks(70);
	}

	private void tableCraft(int width, String[] pattern, Map<Character, Item> key, int times, String what) {
		craft(width, pattern, key, times, 10, 37);
		mark(what + " made");
		context.waitTicks(8);
	}

	/** A table craft paced to end about {@code endSec} into the take (the mouse slower, every cell still laid one at a time). */
	private void tableCraftBy(double endSec, int width, String[] pattern, Map<Character, Item> key, int times, String what) {
		paceCraft(clicks(pattern, key, times), endSec);
		craft(width, pattern, key, times, 10, 37);
		glideTicks = 7;
		clickWait = 5;
		mark(what + " made");
		context.waitTicks(4);
	}

	private Map<Character, Item> keys(Object... kv) {
		LinkedHashMap<Character, Item> k = new LinkedHashMap<>();
		for (int i = 0; i < kv.length; i += 2) {
			k.put((Character) kv[i], (Item) kv[i + 1]);
		}
		return k;
	}




	private static Block block(String id) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
	}

	/** A big part's main cell set and its other cells grown, facing {@code facing} (as GridSceneKit.place). */
	private void bigPart(BlockPos main, BlockState state) {
		server.computeOnServer(srv -> {
			srv.overworld().setBlock(main, state, 3);
			dev.wildcatter.multiblock.BigParts.grow(srv.overworld(), main, state);
			return null;
		});
	}

	/** Every wire's drawn joins worked out from its neighbours, as a player laying them in order leaves them. */
	private void joinShapes(List<BlockPos> cells) {
		server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			for (BlockPos p : cells) {
				BlockState s = level.getBlockState(p);
				BlockState u = Block.updateFromNeighbourShapes(s, level, p);
				if (u != s) {
					level.setBlock(p, u, 2);
				}
			}
			return null;
		});
	}


	/** Off camera: what the player picked up on the way (dirt from the pits, seeds, mushrooms) and what this episode no longer needs put away. */
	private void stashJunk(Item... also) {
		Set<Item> away = new java.util.HashSet<>(List.of(Items.DIRT, Items.WHEAT_SEEDS, Items.RED_MUSHROOM, Items.BROWN_MUSHROOM, Items.STICK, Items.APPLE,
				Items.OAK_SAPLING, Items.BIRCH_SAPLING, Items.SHORT_GRASS, Items.COBBLESTONE, Items.PAPER, Items.BREAD, Items.WOODEN_PICKAXE));
		away.addAll(List.of(also));
		String gone = server.computeOnServer(srv -> {
			var inv = sp(srv).getInventory();
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < 36; i++) {
				ItemStack st = inv.getItem(i);
				if (!st.isEmpty() && (away.contains(st.getItem()) || st.is(net.minecraft.tags.ItemTags.SAPLINGS))) {
					b.append(st.getCount()).append(' ').append(st.getItem()).append(", ");
					inv.setItem(i, ItemStack.EMPTY);
				}
			}
			return b.toString();
		});
		log("put away off camera: " + gone + "pocket " + inventory());
	}

	/** Takes {@code n} of an item out of the pocket (off camera: it was placed or used where the film does not show). */
	private void take(Item what, int n) {
		server.computeOnServer(srv -> {
			var inv = sp(srv).getInventory();
			int left = n;
			for (int i = 0; i < 36 && left > 0; i++) {
				ItemStack s = inv.getItem(i);
				if (s.is(what)) {
					int k = Math.min(left, s.getCount());
					s.shrink(k);
					left -= k;
				}
			}
			return null;
		});
	}

	/** Claims a quest's reward with its page open (the Claim button), and holds the page a moment. */
	private void claimIn(String quest) {
		claimIn(quest, 30, 30);
	}

	/** As claimIn(quest), the page held {@code before} ticks before the Claim button and {@code after} ticks after it. */
	private void claimIn(String quest, int before, int after) {
		hold(WildcatterItems.QUEST_BOOK);
		useHeld();
		context.waitTicks(6);
		context.runOnClient(c -> {
			if (c.gui.screen() instanceof QuestScreen q) {
				q.open(Identifier.parse("wildcatter:" + quest), true);
			}
		});
		context.waitTicks(before);
		claim(quest);
		context.waitTicks(after);
		context.setScreen(() -> null);
		context.waitTicks(4);
	}

	// ---- the ground --------------------------------------------------------------------------------------------------------------------

	/** The cell the player stands in at this column: over the ground's top, logs and leaves ignored. */
	private BlockPos feet(int x, int z) {
		return server.computeOnServer(srv -> new BlockPos(x, srv.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z));
	}

	/**
	 * Off camera: the trees round a site taken down (logs and leaves within {@code margin} of the box) and the box's ground made level at
	 * {@code top} (cut down or filled with dirt, grass on top), short plants cleared.
	 */
	private void levelSite(int x1, int z1, int x2, int z2, int top, int margin) {
		int cells = server.computeOnServer(srv -> FilmGround.level(srv.overworld(), x1, z1, x2, z2, top, margin, BAND));
		log("site levelled off camera: x " + x1 + ".." + x2 + ", z " + z1 + ".." + z2 + " at ground top " + top + ", trees within " + margin
				+ " cleared, edges sloped 1 in 1 out to " + BAND + " (" + cells + " cells)");
		List<BlockPos> kept = server.computeOnServer(srv -> new ArrayList<>(FilmGround.SKIPPED));
		if (!kept.isEmpty()) {
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < kept.size() && i < 24; i++) {
				BlockPos q = kept.get(i);
				b.append(q.toShortString()).append(' ').append(BuiltInRegistries.BLOCK.getKey(state(q).getBlock()).getPath()).append("; ");
			}
			log("levelling left " + kept.size() + " columns alone, something built in the top cell: " + b + (kept.size() > 24 ? "..." : ""));
		}
		FilmGround.redraw(context);
		drawn("after levelling");
	}

	static final int BAND = 16;

	/** Waits until the world in view is drawn (FilmGround.waitDrawn), and logs the wait. */
	/** Before a film: the camera's area drawn, or the step fails (bfs08-take1: the lease's wait ran out at 60 s and 30_lease_fix and
	 *  31_lease_diesel were filmed with the ground missing). Up to {@value #FILM_DRAW_TICKS} ticks. */
	private void drawnForFilm(String film) {
		long t0 = System.nanoTime();
		int[] w = FilmGround.waitDrawn(context, FILM_NUDGE_TICKS, 20, FilmGround.expectedChunks(RD), 200);
		Vec3 at = context.computeOnClient(c -> c.player.position());
		if (w[0] >= FILM_NUDGE_TICKS) {
			// takes 4-5: the same sections never got a mesh however long the wait (lakebed and treetops west of the works); say why (the
			// renderer builds a section only while it is marked dirty and its eight neighbouring columns are loaded with light on), mark
			// the unbuilt ones dirty once, and wait the rest
			log("unbuilt before " + film + " after " + w[0] + " ticks; marked dirty: " + nudgeUnbuilt(at, 8));
			// take6's lease: the 7 marked were built, and the sections behind them, newly in the visible set, were unbuilt and not dirty in
			// turn (13 at the end, none of the first 7): the build spreads outward one ring at a time. So the marking is repeated every 40
			// ticks for the rest of the wait, with what it finds each time logged
			int ticks = w[0], chunks = w[1];
			StringBuilder rounds = new StringBuilder();
			while (ticks < FILM_DRAW_TICKS) {
				int[] w2 = FilmGround.waitDrawn(context, Math.min(40, FILM_DRAW_TICKS - ticks), 20, FilmGround.expectedChunks(RD), 200);
				ticks += w2[0];
				chunks = w2[1];
				if (w2[0] < 40 && ticks < FILM_DRAW_TICKS) {
					break;   // drawn
				}
				int[] r = context.computeOnClient(c -> {
					var tr = tracker(c);
					int unbuilt = 0, dirty = 0, visible = 0;
					for (var sec : c.levelRenderer.visibleSections()) {
						visible++;
						if (sec.getSectionMesh() == net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED) {
							unbuilt++;
							var st = tr == null ? null : tr.getDirtyState(sec.getSectionNode());
							dirty += st != null && st.isDirty() ? 1 : 0;
							BlockPos o = sec.getRenderOrigin();
							c.levelExtractor.setSectionDirty(o.getX() >> 4, o.getY() >> 4, o.getZ() >> 4);
						}
					}
					return new int[] {visible, unbuilt, dirty};
				});
				if (rounds.length() < 600) {
					rounds.append(String.format(Locale.ROOT, " %d: %d visible, %d unbuilt (%d still dirty);", ticks, r[0], r[1], r[2]));
				}
			}
			log("marking rounds before " + film + ":" + rounds);
			w = new int[] {ticks, chunks};
		}
		double s = (System.nanoTime() - t0) / 1e9;
		log(String.format(Locale.ROOT, "drawn before %s: %d ticks, %.1f s, %d chunks on the client (expected %d); heap peak %d MB", film, w[0], s,
				w[1], FilmGround.expectedChunks(RD), FilmGround.peak()));
		if (w[0] >= FILM_DRAW_TICKS) {
			// a wait that runs out with a few far sections unbuilt is usual (bfs08-take1's works table: 60 s waits, films fine; take2-4 stopped
			// at scint on 22-23 of 1282, take4's list: lakebed sections at y 48 west of the works, and treetops); what spoils a film is ground
			// missing in sight of the camera (take1's lease). A section counts as missing only if the first frame can show it: in the camera's
			// cull frustum, in the renderer's visible set this frame, and with a clear line of sight from the eye to its centre or its nearest
			// face (a block raycast that stops at fluids too: water hides a lakebed, as on screen). The 96-block and 5 % rules apply to those.
			int[] near = context.computeOnClient(c -> {
				var frustum = c.gameRenderer.mainCamera().getCullFrustum();
				Vec3 eye = c.gameRenderer.mainCamera().position();
				int n48 = 0, n96 = 0, n192 = 0, nearest = Integer.MAX_VALUE, inFrustum = 0, culled = 0, seen = 0;
				for (var sec : c.levelRenderer.visibleSections()) {
					if (sec.getSectionMesh() != net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED) {
						continue;
					}
					var box = sec.getBoundingBox();
					if (!frustum.isVisible(box)) {
						culled++;
						continue;
					}
					inFrustum++;
					if (!inSight(c.level, c.player, eye, box)) {
						continue;
					}
					seen++;
					BlockPos o = sec.getRenderOrigin();
					int d = (int) Math.hypot(o.getX() + 8 - at.x, o.getZ() + 8 - at.z);
					nearest = Math.min(nearest, d);
					n48 += d < 48 ? 1 : 0;
					n96 += d < 96 ? 1 : 0;
					n192 += d < 192 ? 1 : 0;
				}
				return new int[] {n48, n96, n192, nearest == Integer.MAX_VALUE ? -1 : nearest, inFrustum, culled, seen};
			});
			String where = String.format(Locale.ROOT, "the area round %.0f %.0f %.0f: %d of %d visible sections without a mesh after %d ticks (%.1f s by the clock); in the camera's frustum %d, culled %d, in sight of the eye %d (%d within 48 blocks, %d within 96, %d within 192, the nearest %d blocks away)",
					at.x, at.y, at.z, FilmGround.lastUncompiled, FilmGround.lastVisible, w[0], s, near[4], near[5], near[6], near[0], near[1], near[2], near[3]);
			if (near[1] > 0 || near[6] * 20 > FilmGround.lastVisible) {
				log("unbuilt sections nearest the camera before " + film + ": " + unbuilt(at, 12));
				String msg = film + " not drawn: " + where + "; not filmed";
				log("FAILED: " + msg);
				throw new IllegalStateException(msg);
			}
			log("WARNING: " + film + " drawn but for sections it cannot show or far ones: " + where + "; filmed (none in sight within 96 blocks)");
		}
	}

	static final int FILM_DRAW_TICKS = 2400, FILM_NUDGE_TICKS = 400;

	/** The client settings that bear on frame time, and the window. */
	private static String optionsLine(net.minecraft.client.Minecraft c) {
		var o = c.options;
		return "preset " + o.graphicsPreset().get() + ", vsync " + o.enableVsync().get() + ", fps limit " + o.framerateLimit().get() + ", inactivity limit "
				+ o.inactivityFpsLimit().get() + ", chunk updates " + o.prioritizeChunkUpdates().get() + ", render " + o.renderDistance().get() + ", simulation "
				+ o.simulationDistance().get() + ", biome blend " + o.biomeBlendRadius().get() + ", mipmaps " + o.mipmapLevels().get() + ", filtering "
				+ o.textureFiltering().get() + ", improved transparency " + o.improvedTransparency().get() + ", entity distance " + o.entityDistanceScaling().get()
				+ ", fade-in " + o.chunkSectionFadeInTime().get() + ", gui scale " + o.guiScale().get() + ", fullscreen " + o.fullscreen().get() + ", window "
				+ c.getWindow().getWidth() + "x" + c.getWindow().getHeight();
	}

	/** The client's section update tracker (LevelExtractor's, private), found by its type. */
	private static net.minecraft.client.SectionUpdateTracker tracker(net.minecraft.client.Minecraft c) {
		try {
			for (var f : net.minecraft.client.renderer.extract.LevelExtractor.class.getDeclaredFields()) {
				if (f.getType() == net.minecraft.client.SectionUpdateTracker.class) {
					f.setAccessible(true);
					return (net.minecraft.client.SectionUpdateTracker) f.get(c.levelExtractor);
				}
			}
		} catch (ReflectiveOperationException e) {
			log("no section tracker: " + e);
		}
		return null;
	}

	/** The visible sections without a mesh: for the {@code max} nearest {@code at}, why the renderer has not built them (dirty or not,
	 *  every neighbouring column loaded with light on, or which is not); then each one marked dirty once, as a block change would. */
	private String nudgeUnbuilt(Vec3 at, int max) {
		return context.computeOnClient(c -> {
			var tr = tracker(c);
			java.util.List<net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection> l = new java.util.ArrayList<>();
			for (var sec : c.levelRenderer.visibleSections()) {
				if (sec.getSectionMesh() == net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED) {
					l.add(sec);
				}
			}
			l.sort(java.util.Comparator.comparingDouble(sec -> Math.hypot(sec.getRenderOrigin().getX() + 8 - at.x, sec.getRenderOrigin().getZ() + 8 - at.z)));
			StringBuilder sb = new StringBuilder(l.size() + " unbuilt;");
			for (int i = 0; i < l.size(); i++) {
				var sec = l.get(i);
				BlockPos o = sec.getRenderOrigin();
				int sx = o.getX() >> 4, sy = o.getY() >> 4, sz = o.getZ() >> 4;
				if (i < max) {
					long node = net.minecraft.core.SectionPos.asLong(sx, sy, sz);
					var st = tr == null ? null : tr.getDirtyState(node);
					String dirty = tr == null ? "tracker ?" : st == null ? "no dirty state" : st.isDirty() ? "dirty" : "not dirty";
					String all = tr == null ? "?" : String.valueOf(tr.hasAllNeighbors(c.level, node));
					StringBuilder miss = new StringBuilder();
					for (int dx = -1; dx <= 1; dx++) {
						for (int dz = -1; dz <= 1; dz++) {
							boolean chunk = c.level.getChunk(sx + dx, sz + dz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) != null;
							boolean light = c.level.getLightEngine().lightOnInColumn(net.minecraft.core.SectionPos.getZeroNode(sx + dx, sz + dz));
							if (!chunk || !light) {
								miss.append(String.format(Locale.ROOT, " column %d,%d%s%s", sx + dx, sz + dz, chunk ? "" : " no chunk", light ? "" : " no light"));
							}
						}
					}
					sb.append(String.format(Locale.ROOT, " (%d %d %d) %.0f m: %s, all neighbours %s%s;", o.getX(), o.getY(), o.getZ(),
							Math.hypot(o.getX() + 8 - at.x, o.getZ() + 8 - at.z), dirty, all, miss.length() == 0 ? "" : " (missing:" + miss + ")"));
				}
				c.levelExtractor.setSectionDirty(sx, sy, sz);
			}
			return sb.toString();
		});
	}

	/** A clear line of sight from {@code eye} to the box's centre or to its nearest face (its nearest point and that face's corners), by
	 *  a block raycast that stops at fluids as well as blocks: a sight line that reaches the box (or ends inside it) sees it. */
	private static boolean inSight(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity viewer, Vec3 eye, net.minecraft.world.phys.AABB box) {
		java.util.List<Vec3> pts = new java.util.ArrayList<>();
		pts.add(box.getCenter());
		double nx = Math.clamp(eye.x, box.minX, box.maxX), ny = Math.clamp(eye.y, box.minY, box.maxY), nz = Math.clamp(eye.z, box.minZ, box.maxZ);
		pts.add(new Vec3(nx, ny, nz));
		// the face nearest the eye: the axis with the largest gap
		double gx = eye.x < box.minX ? box.minX - eye.x : eye.x > box.maxX ? eye.x - box.maxX : 0;
		double gy = eye.y < box.minY ? box.minY - eye.y : eye.y > box.maxY ? eye.y - box.maxY : 0;
		double gz = eye.z < box.minZ ? box.minZ - eye.z : eye.z > box.maxZ ? eye.z - box.maxZ : 0;
		double e = 0.5;
		if (gx >= gy && gx >= gz && gx > 0) {
			for (double y : new double[] {box.minY + e, box.maxY - e}) for (double z : new double[] {box.minZ + e, box.maxZ - e}) pts.add(new Vec3(nx, y, z));
		} else if (gy >= gz && gy > 0) {
			for (double x : new double[] {box.minX + e, box.maxX - e}) for (double z : new double[] {box.minZ + e, box.maxZ - e}) pts.add(new Vec3(x, ny, z));
		} else if (gz > 0) {
			for (double x : new double[] {box.minX + e, box.maxX - e}) for (double y : new double[] {box.minY + e, box.maxY - e}) pts.add(new Vec3(x, y, nz));
		} else {
			return true;   // the eye inside the section
		}
		var reach = box.inflate(0.6);
		for (Vec3 pt : pts) {
			var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, pt, net.minecraft.world.level.ClipContext.Block.VISUAL,
					net.minecraft.world.level.ClipContext.Fluid.ANY, viewer));
			if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || reach.contains(hit.getLocation())) {
				return true;
			}
		}
		return false;
	}

	/** The visible sections without a mesh nearest {@code at}: origin, horizontal distance (bfs08-take2/3: where scint's never built). */
	private String unbuilt(Vec3 at, int max) {
		return context.computeOnClient(c -> {
			java.util.List<int[]> l = new java.util.ArrayList<>();
			for (var sec : c.levelRenderer.visibleSections()) {
				if (sec.getSectionMesh() == net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED) {
					BlockPos o = sec.getRenderOrigin();
					l.add(new int[] {o.getX(), o.getY(), o.getZ(), (int) Math.hypot(o.getX() + 8 - at.x, o.getZ() + 8 - at.z)});
				}
			}
			l.sort(java.util.Comparator.comparingInt(v -> v[3]));
			StringBuilder sb = new StringBuilder(l.size() + " in all;");
			for (int i = 0; i < Math.min(max, l.size()); i++) {
				int[] v = l.get(i);
				boolean loaded = c.level.getChunkSource().hasChunk(v[0] >> 4, v[2] >> 4);
				String contents = "";
				if (loaded) {
					// what the section holds, as the client has it: air count and the three commonest blocks
					java.util.Map<String, Integer> count = new java.util.HashMap<>();
					BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
					for (int dx = 0; dx < 16; dx++) {
						for (int dy = 0; dy < 16; dy++) {
							for (int dz = 0; dz < 16; dz++) {
								q.set(v[0] + dx, v[1] + dy, v[2] + dz);
								count.merge(BuiltInRegistries.BLOCK.getKey(c.level.getBlockState(q).getBlock()).getPath(), 1, Integer::sum);
							}
						}
					}
					StringBuilder cs = new StringBuilder(" air " + count.getOrDefault("air", 0) + "/4096");
					count.entrySet().stream().filter(e -> !e.getKey().equals("air")).sorted((x, y) -> y.getValue() - x.getValue()).limit(3)
							.forEach(e -> cs.append(", ").append(e.getKey()).append(' ').append(e.getValue()));
					contents = cs.toString();
				}
				sb.append(String.format(Locale.ROOT, " (%d %d %d) %d m%s%s;", v[0], v[1], v[2], v[3], loaded ? " loaded" : " chunk not loaded", contents));
			}
			return sb.toString();
		});
	}

	private void drawn(String why) {
		long t0 = System.nanoTime();
		int[] w = FilmGround.waitDrawn(context, 1200, 20, FilmGround.expectedChunks(RD), 200);
		log(String.format(Locale.ROOT, "drawn %s: %d ticks, %.1f s, %d chunks on the client (expected %d); heap peak %d MB", why, w[0], (System.nanoTime() - t0) / 1e9,
				w[1], FilmGround.expectedChunks(RD), FilmGround.peak()));
	}

	// ---- walking the survey --------------------------------------------------------------------------------------------------------------

	private void lookDown(double ahead, int ticks) {
		Vec3 eye = context.computeOnClient(c -> c.player.getEyePosition());
		float yaw = context.computeOnClient(c -> c.player.getYRot());
		double a = Math.toRadians(yaw);
		face(new Vec3(eye.x - Math.sin(a) * ahead, eye.y - 1.62, eye.z + Math.cos(a) * ahead), ticks);
	}

	/** The head turned {@code degrees} (positive: right) and level, over {@code ticks}. */
	private void lookAround(double degrees, int ticks) {
		Vec3 eye = context.computeOnClient(c -> c.player.getEyePosition());
		float yaw = context.computeOnClient(c -> c.player.getYRot());
		double a = Math.toRadians(yaw + degrees);
		face(new Vec3(eye.x - Math.sin(a) * 10, eye.y - 0.8, eye.z + Math.cos(a) * 10), ticks);
	}

	/** Drops lying within {@code r} of {@code at} picked up: drawn in to the player, as walking over them does. */
	private void pickUpNear(BlockPos at, double r) {
		int n = server.computeOnServer(srv -> {
			ServerPlayer p = sp(srv);
			var items = srv.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(r));
			for (var e : items) {
				e.setPos(p.getX(), p.getY() + 0.3, p.getZ());
				e.setNoPickUpDelay();
			}
			return items.size();
		});
		context.waitTicks(6);
		mark("picked up " + n + " drop(s) near " + at.toShortString());
	}

	/** The nearest column (within 6) where the player stands in the open: no leaves or logs within four blocks over the head. */
	private BlockPos open(int x, int z) {
		return server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			for (int r = 0; r <= 6; r++) {
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
							continue;
						}
						int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
						BlockPos f = new BlockPos(x + dx, y, z + dz);
						boolean clear = level.getFluidState(f.below()).isEmpty() && !level.getBlockState(f.below()).is(BlockTags.LOGS);
						for (int k = 0; k < 6 && clear; k++) {
							BlockState st = level.getBlockState(f.above(k));
							clear = !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS);
						}
						if (clear) {
							return f;
						}
					}
				}
			}
			return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		});
	}

	/** Off camera: the tall grass and flowers along the few steps of a reading's walk trodden down (cut), so they do not fill the view. */
	private void trample(BlockPos a, BlockPos b) {
		int n = server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			int k = 0;
			for (BlockPos p : BlockPos.betweenClosed(Math.min(a.getX(), b.getX()) - 3, Math.min(a.getY(), b.getY()) - 1, Math.min(a.getZ(), b.getZ()) - 3,
					Math.max(a.getX(), b.getX()) + 3, Math.max(a.getY(), b.getY()) + 3, Math.max(a.getZ(), b.getZ()) + 3)) {
				BlockState st = level.getBlockState(p);
				if (!st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty() || st.is(BlockTags.FLOWERS) || st.is(Blocks.SUGAR_CANE)) {
					level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
					k++;
				}
			}
			return k;
		});
		log("trodden off camera: " + n + " plants round " + a.toShortString() + " to " + b.toShortString());
	}

	/** A survey stake: a fence post with a torch on it, where the reading said to drill. */
	private void droneAt(int n, String name, BlockPos origin, Bfs08Films.Cam a, Bfs08Films.Cam b, int ticks) {
		t.ox = origin.getX();
		t.gy = origin.getY() - 1;
		t.oz = origin.getZ();
		t.camera(a, true);
		context.waitTicks(wanted(n, name) ? 120 : 2);
		t.camera(a, true);
		context.waitTicks(10);
		startFilm(n, name);
		for (int i = 0; i <= ticks; i++) {
			t.camera(a.lerp(b, (double) i / ticks), false);
			context.waitTick();
		}
		stopFilm();
	}

	/** As sneakPut, at a working pace for a run of the same piece (the item already in hand stays; a short turn and wait). */
	private void quickSneakPut(Item what, BlockPos on, Direction face) {
		boolean inHand = context.computeOnClient(c -> c.player.getMainHandItem().is(what));
		if (!inHand) {
			hold(what);
		}
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(2);
		Vec3 at = Vec3.atCenterOf(on).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
		face(at, 4);
		context.runOnClient(c -> {
			BlockHitResult hit = new BlockHitResult(at, face, on, false);
			if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
				c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
			}
		});
		context.waitTicks(3);
		if (!climbing) {
			context.getInput().releaseKey(o -> o.keyShift);
		}
		context.waitTicks(2);
	}

	/** Lays a pipe in {@code p} by clicking the face of a block beside it that is already there (the ground, a part or the last pipe). */
	private void pipeAt(BlockPos p) {
		Direction from = server.computeOnServer(srv -> {
			for (Direction d : new Direction[] {Direction.DOWN, Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH, Direction.UP}) {
				if (!srv.overworld().getBlockState(p.relative(d)).isAir()) {
					return d;
				}
			}
			return null;
		});
		if (from == null) {
			throw new IllegalStateException("nothing beside " + p.toShortString() + " to lay a pipe against");
		}
		quickSneakPut(item("wildcatter:gas_line"), p.relative(from), from.getOpposite());
		if (state(p).isAir()) {
			throw new IllegalStateException("no pipe laid at " + p.toShortString() + " (against " + from + ")");
		}
	}

	private String cellsOf(BlockPos main) {
		return server.computeOnServer(srv -> {
			BlockState s = srv.overworld().getBlockState(main);
			return s.getBlock() instanceof dev.wildcatter.multiblock.BigPart ? dev.wildcatter.multiblock.BigParts.cells(main, s).stream().map(BlockPos::toShortString)
					.toList().toString() : "(not a big part)";
		});
	}

	// ---- paragraph cues ---------------------------------------------------------------------------------------------------------------
	//
	// Each stretch of a take is timed to the narration over it (REFILM_BRIEF.md: the narration voiced first, then every take timed to its
	// paragraph): the longer of the English and the Spanish paragraph, as build_ep.py lays it, and a second, times the speed it is shown at.
	// The lengths come from ep04/targets.json (BFS_TARGETS); cue() starts a stretch and logs it for the spec, the next cue (or the film's
	// end) first waits out what is left of it, and at() places a beat a share of the way through it.

	private final Map<String, Double> targets = new java.util.HashMap<>();
	private String cueName;
	private double cueAt, cueLen;

	private void loadTargets() {
		String path = System.getenv("BFS_TARGETS");
		try {
			String text;
			if (path != null) {
				text = java.nio.file.Files.readString(java.nio.file.Path.of(path));
			} else {
				path = "classpath bfs08-targets.json (a copy of ep08/targets.json)";
				try (var in = Bfs08Episode.class.getClassLoader().getResourceAsStream("bfs08-targets.json")) {
					text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
				}
			}
			var json = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
			for (var e : json.entrySet()) {
				targets.put(e.getKey(), e.getValue().getAsDouble());
			}
			log("targets from " + path + ": " + targets.size());
		} catch (Exception e) {
			log("no targets (" + e + "): every cue 6 s");
		}
	}


	private void cue(String name) {
		if (!filming) {
			return;
		}
		settle();
		cueName = name;
		cueAt = filmTime();
		cueLen = targets.getOrDefault(name, 6.0);
		log(String.format(Locale.ROOT, "cue %s %s at %.3f s target %.2f s", filmId, name, cueAt, cueLen));
	}

	/** Waits out what is left of the current cue (the action ran short), or logs how far it ran over. */
	private void settle() {
		if (!filming || cueName == null) {
			return;
		}
		double end = cueAt + cueLen, now = filmTime();
		if (now > end + 0.1) {
			log(String.format(Locale.ROOT, "OVERRUN %s %s by %.2f s (ran %.2f of %.2f)", filmId, cueName, now - end, now - cueAt, cueLen));
		} else {
			until(end);
		}
		cueName = null;
	}

	/** Waits until {@code share} of the current cue has gone by. */
	private void at(double share) {
		if (filming && cueName != null) {
			until(cueAt + share * cueLen);
		}
	}

	/** The film time {@code share} of the way through the current cue (for paced crafts). */
	private double by(double share) {
		return filming && cueName != null ? cueAt + share * cueLen : 0;
	}

	// ---- a pinned player: held still in the air while climbing a pole (the pole is climbable; the feet are inside its cell) ----------

	private static volatile Vec3 pin;
	private static boolean pinned;

	private void pinHook() {
		if (!pinned) {
			pinned = true;
			net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(c -> {
				Vec3 p = pin;
				if (p != null && c.player != null) {
					c.player.setPos(p.x, p.y, p.z);
					c.player.setDeltaMovement(Vec3.ZERO);
				}
			});
		}
	}

	/** True while the player is on a pole: the sneak key stays down (holding on), so every click there is a sneaking one. */
	private boolean climbing;

	/**
	 * Climbs the pole at {@code pole} (its ground cell) from its {@code side}, as a player does: a step into the pole's cell beside the wood
	 * (the pole is climbable), the jump key held until the feet are at {@code feetY}, then the sneak key held to hang there.
	 */
	private void climb(BlockPos pole, Direction side, double feetY) {
		Vec3 from = context.computeOnClient(c -> c.player.position());
		if (!climbing) {
			Vec3 at = new Vec3(pole.getX() + 0.5 + side.getStepX() * 0.47, from.y, pole.getZ() + 0.5 + side.getStepZ() * 0.47);
			for (int i = 1; i <= 8; i++) {
				Vec3 p = from.lerp(at, i / 8.0);
				context.runOnClient(c -> c.player.setPos(p.x, p.y, p.z));
				context.waitTick();
			}
			face(new Vec3(pole.getX() + 0.5, feetY + 1.4, pole.getZ() + 0.5), 8);
		}
		context.getInput().releaseKey(o -> o.keyShift);
		context.getInput().holdKey(o -> o.keyJump);
		for (int i = 0; i < 240 && context.computeOnClient(c -> c.player.getY()) < feetY - 0.05; i++) {
			context.waitTick();
		}
		context.getInput().holdKey(o -> o.keyShift);
		context.getInput().releaseKey(o -> o.keyJump);
		climbing = true;
		context.waitTicks(4);
		mark(String.format(Locale.ROOT, "climbed to %.2f (server %.2f)", context.computeOnClient(c -> c.player.getY()),
				server.computeOnServer(srv -> sp(srv).getY())));
	}

	/** Back down the pole (the sneak key let go, sliding down its steps) and a step out to {@code ground}. */
	private void climbDown(BlockPos ground) {
		context.getInput().releaseKey(o -> o.keyShift);
		climbing = false;
		for (int i = 0; i < 200 && !context.computeOnClient(c -> c.player.onGround()); i++) {
			context.waitTick();
		}
		Vec3 p0 = context.computeOnClient(c -> c.player.position());
		Vec3 out = Vec3.atBottomCenterOf(ground);
		for (int i = 1; i <= 8; i++) {
			Vec3 p = p0.lerp(out, i / 8.0);
			context.runOnClient(c -> c.player.setPos(p.x, p.y, p.z));
			context.waitTick();
		}
		context.waitTicks(2);
	}



	private void quickPut(Item what, BlockPos on, Direction side) {
		if (!context.computeOnClient(c -> c.player.getMainHandItem().is(what))) {
			hold(what);
		}
		Vec3 at = Vec3.atCenterOf(on).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5));
		face(at, 5);
		context.runOnClient(c -> {
			BlockHitResult hit = new BlockHitResult(at, side, on, false);
			if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
				c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
			}
		});
		context.waitTicks(4);
	}

	private String overlay() {
		return context.computeOnClient(c -> {
			StringBuilder b = new StringBuilder();
			try {
				for (java.lang.reflect.Field f : c.gui.hud.getClass().getDeclaredFields()) {
					if (net.minecraft.network.chat.Component.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
						f.setAccessible(true);
						Object v = f.get(c.gui.hud);
						if (v != null) {
							b.append(f.getName()).append('=').append(((net.minecraft.network.chat.Component) v).getString()).append("; ");
						}
					}
				}
			} catch (ReflectiveOperationException e) {
				b.append(e);
			}
			return b.toString();
		});
	}


	// ---- hands for this episode ---------------------------------------------------------------------------------------------------------

	/** Walks to {@code stand} (feet); where parts block the way and the walk ends short, the player is set there (a cut). */
	private void goTo(BlockPos stand, Vec3 look) {
		if (!walkTo(stand)) {
			standAt(stand, look);
		}
	}

	/**
	 * Walks to {@code stand} (feet) over a route of standable cells (FilmGround.route), with the movement keys, so the server never
	 * corrects the player. False, with nothing walked, when there is no route (the caller cuts to the stand before any walk); false
	 * also when the walk made no headway (logged as a WARNING).
	 */
	private boolean walkTo(BlockPos stand) {
		Vec3 me = context.computeOnClient(c -> c.player.position());
		if (Math.hypot(me.x - (stand.getX() + 0.5), me.z - (stand.getZ() + 0.5)) < 0.5 && Math.abs(me.y - stand.getY()) < 0.6) {
			return true;
		}
		BlockPos from = BlockPos.containing(me.x, me.y + 0.01, me.z);
		List<Vec3> wp = server.computeOnServer(srv -> {
			List<BlockPos> cells = FilmGround.route(srv.overworld(), from, stand, 6000);
			return cells == null ? null : FilmGround.waypoints(srv.overworld(), cells);
		});
		if (wp == null) {
			log("no route from " + from.toShortString() + " to " + stand.toShortString() + ": a cut to it" + (filming ? " in " + filmId : ""));
			return false;
		}
		if (!FilmGround.walk(context, wp, Bfs08Episode::log)) {
			log("WARNING: the walk to " + stand.toShortString() + " stopped short" + (filming ? " in " + filmId : "") + "; a cut to it");
			return false;
		}
		return true;
	}

	/** A cell to stand in on {@code side} of {@code main}, 2 to 6 blocks out, in line with it (so the head turns straight at it). */
	private BlockPos frontOf(BlockPos main, Direction side) {
		// in front of it (outside the part, which grows clockwise of its facing and away from its front), the look within 45 degrees of
		// straight at it so the part takes the facing wanted, on the ground at its level
		for (int d = 2; d <= 4; d++) {
			for (int k = 0; k < d; k++) {
				for (Direction lat : new Direction[] {side.getCounterClockWise(), side.getClockWise()}) {
					if (k > 0 && lat == side.getClockWise() && k > 0) {
						continue;   // clockwise of it is the part's own width
					}
					BlockPos q = main.relative(side, d).relative(lat, k);
					BlockPos f = feet(q.getX(), q.getZ());
					if (Math.abs(f.getY() - main.getY()) <= 1 && clear(f) && clear(f.above())) {
						return f;
					}
				}
			}
		}
		BlockPos f = standFor(main.below(), main.relative(side, 3), 4.5);
		return f != null ? f : main.relative(side, 3);
	}

	/**
	 * Places a big part with its main cell at {@code main}, facing {@code facing}: the part turns to face the player, so the player stands
	 * in front of it (on its {@code facing} side) and clicks the ground under the main cell.
	 */
	private void placeBig(String id, BlockPos main, Direction facing) {
		clearReadout();
		BlockPos stand = frontOf(main, facing);
		Vec3 hitAt = Vec3.atCenterOf(main.below()).add(0, 0.5, 0);
		goTo(stand, hitAt);
		hold(item(id));
		face(hitAt, 8);
		context.getInput().holdKey(o -> o.keyShift);   // sneaking: a click on a machine or a hopper under it would open it
		context.waitTicks(2);
		context.runOnClient(c -> {
			BlockHitResult hit = new BlockHitResult(hitAt, Direction.UP, main.below(), false);
			if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
				c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
			}
		});
		context.getInput().releaseKey(o -> o.keyShift);
		context.waitTicks(6);
		BlockState s = state(main);
		if (!s.is(block(id))) {
			// a second try from two blocks in front, square on (the first stand may have been off line or out of reach)
			Vec3 me = context.computeOnClient(c -> c.player.position());
			log("retry " + id + ": player at " + me + ", stand " + stand.toShortString() + ", overlay " + overlay());
			standAt(stand, hitAt);
			context.runOnClient(c -> {
				BlockHitResult hit = new BlockHitResult(hitAt, Direction.UP, main.below(), false);
				if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
					c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
				}
			});
			context.waitTicks(6);
			s = state(main);
		}
		mark(id + " at " + main.toShortString() + ": " + s + " | " + overlay());
		if (!s.is(block(id))) {
			throw new IllegalStateException(id + " not placed at " + main.toShortString() + ": " + s + " | " + overlay());
		}
	}

	/** A dry-type: its high side (front) faces away from the player, so the player stands behind it, looking the way it is to face. */
	private void placeLooking(String id, BlockPos at, Direction facing) {
		BlockPos stand = frontOf(at, facing.getOpposite());
		Vec3 hitAt = Vec3.atCenterOf(at.below()).add(0, 0.5, 0);
		goTo(stand, hitAt);
		hold(item(id));
		face(hitAt, 8);
		context.runOnClient(c -> {
			BlockHitResult hit = new BlockHitResult(hitAt, Direction.UP, at.below(), false);
			if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
				c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
			}
		});
		context.waitTicks(6);
		mark(id + " at " + at.toShortString() + ": " + state(at));
	}

	/** A small block (a firebox, boiler, turbine, pump, rod) set on the block under it. */
	private void putBlock(String id, BlockPos at) {
		BlockPos stand = standFor(at.below(), at.offset(2, 0, 2), 4.5);
		if (stand != null && Vec3.atCenterOf(stand).distanceTo(context.computeOnClient(c -> c.player.position())) > 3.5) {
			goTo(stand, Vec3.atCenterOf(at));
		}
		quickSneakPut(item(id), at.below(), Direction.UP);   // sneaking: a click on a machine's top would open or read it
		mark(id + " at " + at.toShortString() + ": " + state(at));
		if (state(at).isAir() && carried(id) == 0) {
			// it went down in the wrong cell: taken back up off camera (logged), to be set where it belongs
			Block b = block(id);
			BlockPos stray = server.computeOnServer(srv -> {
				for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 3, 4))) {
					if (!q.equals(at) && srv.overworld().getBlockState(q).is(b)) {
						return q.immutable();
					}
				}
				return null;
			});
			log("off camera: " + id + " went down at " + (stray == null ? "nowhere found" : stray.toShortString()) + ", not " + at.toShortString() + "; taken back");
			if (stray != null) {
				set(stray, Blocks.AIR.defaultBlockState());
			}
			give(id, 1, "the misplaced one, taken back");
		}
		if (state(at).isAir()) {
			BlockPos s2 = standFor(at.below(), at.offset(-2, 0, -2), 4.2);
			if (s2 != null) {
				standAt(s2, Vec3.atCenterOf(at));
			}
			quickSneakPut(item(id), at.below(), Direction.UP);
			mark(id + " at " + at.toShortString() + " (retry): " + state(at));
		}
		if (state(at).isAir()) {
			throw new IllegalStateException(id + " not put at " + at.toShortString());
		}
	}

	/** A cell two or three blocks from {@code p} (level with it, give or take two) where the player can stand clear of it. */
	/** Episode five's medium-voltage riser on the ground at the gas well is live: no stand within reach of it (it bites at 2 blocks). */
	static boolean nearRiser(BlockPos feet) {
		for (BlockPos r : Bfs05Episode.RISER) {
			if (r.getY() <= 67 && Math.hypot(r.getX() - feet.getX(), r.getZ() - feet.getZ()) < 3.2 && Math.abs(r.getY() - feet.getY()) < 4) {
				return true;
			}
		}
		return false;
	}

	private BlockPos besideRun(BlockPos p) {
		for (int d = 2; d <= 3; d++) {
			for (Direction dir : new Direction[] {Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST}) {
				BlockPos q = p.relative(dir, d);
				BlockPos f = feet(q.getX(), q.getZ());
				if (Math.abs(f.getY() - p.getY()) <= 2 && clear(f) && clear(f.above()) && !f.equals(p) && !nearRiser(f)) {
					return f;
				}
			}
		}
		BlockPos f = standFor(p.below(), p.offset(2, 0, 2), 4.5);
		return f != null ? f : feet(p.getX() + 2, p.getZ() + 2);
	}

	/** Lays a run of pipe, busway or cable in order, each cell against the one before it (or the ground or a part), walking along. */
	private void lay(String id, List<BlockPos> cells) {
		Item it = item(id);
		for (BlockPos p : cells) {
			if (!state(p).isAir()) {
				if (state(p).is(block(id))) {
					continue;
				}
				// a plant or snow in the way: taken up, as a player does
				set(p, Blocks.AIR.defaultBlockState());
			}
			Direction from = server.computeOnServer(srv -> {
				for (Direction d : new Direction[] {Direction.DOWN, Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH, Direction.UP}) {
					BlockState s = srv.overworld().getBlockState(p.relative(d));
					if (!s.isAir() && s.getFluidState().isEmpty()) {
						return d;
					}
				}
				return null;
			});
			if (from == null) {
				throw new IllegalStateException("nothing beside " + p.toShortString() + " to lay " + id + " against");
			}
			Vec3 eye = context.computeOnClient(c -> c.player.getEyePosition());
			Vec3 face = Vec3.atCenterOf(p).add(Vec3.atLowerCornerOf(from.getUnitVec3i()).scale(0.5));
			if (eye.distanceTo(face) > 4.0) {
				goTo(besideRun(p), face);
			}
			quickSneakPut(it, p.relative(from), from.getOpposite());
			if (!state(p).is(block(id))) {
				Vec3 me = context.computeOnClient(c -> c.player.position());
				String held = context.computeOnClient(c -> c.player.getMainHandItem().toString());
				log("lay retry at " + p.toShortString() + ": player " + me + " holding " + held + " | " + overlay());
				BlockPos st = besideRun(p);
				standAt(st, face);
				quickSneakPut(it, p.relative(from), from.getOpposite());
			}
			if (!state(p).is(block(id))) {
				Vec3 me = context.computeOnClient(c -> c.player.position());
				throw new IllegalStateException("no " + id + " laid at " + p.toShortString() + " (against " + from + "): " + state(p) + " | player " + me + " | " + overlay());
			}
		}
		mark("laid " + cells.size() + " " + id);
	}

	/** Within reach of {@code at}: walks up to it first if it is out of reach. */
	private void reach(BlockPos at) {
		Vec3 eye = context.computeOnClient(c -> c.player.getEyePosition());
		if (eye.distanceTo(Vec3.atCenterOf(at)) > 4.2) {
			BlockPos st = standFor(at, at.offset(2, 0, 2), 4.0);
			goTo(st != null ? st : besideRun(at.above()), Vec3.atCenterOf(at));
		}
	}

	private void click(BlockPos at) {
		reach(at);
		emptyHand();
		useOn(at, faceToward(at));
		mark("clicked " + at.toShortString() + " from " + context.computeOnClient(c -> c.player.getEyePosition()) + ": " + reading(at) + " | " + overlay());
	}

	private void sneakClick(BlockPos at) {
		reach(at);
		emptyHand();
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(3);
		useOn(at, faceToward(at));
		context.getInput().releaseKey(o -> o.keyShift);
		context.waitTicks(3);
		mark("sneak-clicked " + at.toShortString() + ": " + overlay());
	}

	/**
	 * Off camera: game time run on fast (the server's tick sprint) until {@code done} holds or {@code maxTicks} pass, then back to normal;
	 * logs the game time that went by (the edit's time-skip label).
	 */
	/** From the switchgear on, episode five's steam plant carries the rig: its starting set's firebox (the feed pump's power) and its
	 *  burner kept in coal off camera, as a player keeps them fed through the long waits; the coal added is counted for the card. */
	@Kept private boolean fuelPlant;
	@Kept private int plantCoal;

	@Kept private int careCalls;
	@Kept private double peakWanted, peakDelivered;

	@Kept private boolean gtWarned;

	private void plantCare() {
		if (!fuelPlant) {
			return;
		}
		gasChainLog();
		// episode 8 rides on episode 7's gas turbine (the works hang off its station cable): say so the first time it is off line
		if (!gtWarned && C_GT != null) {
			String gt = reading(C_GT);
			if (gt.contains("FLAMEOUT") || gt.contains("TRIPPED") || gt.contains("STOPPED")) {
				gtWarned = true;
				log("WARNING: episode 7's gas turbine is off line: " + cut(gt) + " | steam plant " + cut(reading(GEN)));
			}
		}
		// the load the rig puts on the plant, logged for sizing a second source (the coordinator's option 1)
		String rigNow = reading(SUB), gen = reading(GEN);
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) kW of (\\d+) kW wanted").matcher(rigNow);
		if (m.find()) {
			peakDelivered = Math.max(peakDelivered, Double.parseDouble(m.group(1)));
			peakWanted = Math.max(peakWanted, Double.parseDouble(m.group(2)));
		}
		if (careCalls % 5 == 0 && C_GT != null) {
			log("gas field: " + fieldLeft(new BlockPos(-478, 64, 980)));
			log("sales: receipt " + cut(reading(RECEIPT)) + " | delivery " + cut(reading(delivery())) + " | compressor " + cut(reading(D_COMP)));
			log(String.format(Locale.ROOT, "gas: gt %s | gas plant %s | gas set 2 %s | diesel set %s (%.0f L carried in so far) | gas set 3 %s | flare line %s",
					cut(reading(C_GT)), cut(reading(COMP)), cut(reading(GAS2)), cut(reading(DIESEL)), dieselAdded, cut(reading(GAS3)), cut(reading(FLARE))));
		}
		if (careCalls++ % 5 == 0) {
			java.util.regex.Matcher g = java.util.regex.Pattern.compile("([\\d.]+) Hz, \\d+ V, (\\d+) kW").matcher(gen);
			String rigPart = rigNow.contains("drive house") ? rigNow.substring(rigNow.indexOf("drive house")) : rigNow;
			log(String.format(Locale.ROOT, "load: rig %s | plant %s | depth %d | peak delivered %.0f kW, wanted %.0f kW",
					rigPart.length() > 160 ? rigPart.substring(0, 160) : rigPart, g.find() ? g.group(2) + " kW at " + g.group(1) + " Hz" : gen.substring(0, Math.min(90, gen.length())),
					rig() == null ? -1 : rig().depthNow(), peakDelivered, peakWanted));
		}
		plantCoal += server.computeOnServer(srv -> {
			var level = srv.overworld();
			int added = 0;
			if (level.getBlockEntity(Bfs05Episode.FIREBOX) instanceof dev.wildcatter.block.FireboxBlockEntity f) {
				ItemStack have = f.getItem(0);
				if (have.isEmpty() || have.is(Items.COAL) && have.getCount() < 32) {
					added += 64 - have.getCount();
					f.setItem(0, new ItemStack(Items.COAL, 64));
				}
			}
			// the starting set's boiler (filled by bucket in episode five, no pump to it): water carried to it
			if (dev.wildcatter.multiblock.BigParts.entity(level, Bfs05Episode.BOILER) instanceof dev.wildcatter.block.BoilerBlockEntity boil) {
				boil.addWater(4000);
			} else if (level.getBlockEntity(Bfs05Episode.BOILER) instanceof dev.wildcatter.block.BoilerBlockEntity boil) {
				boil.addWater(4000);
			}
			// episode 7: the dome's small steam set (the leach's water pump) kept in coal and water through the waits
			if (level.getBlockEntity(D_FIRE) instanceof dev.wildcatter.block.FireboxBlockEntity df) {
				ItemStack have = df.getItem(0);
				if (have.isEmpty() || have.is(Items.COAL) && have.getCount() < 32) {
					added += 64 - have.getCount();
					df.setItem(0, new ItemStack(Items.COAL, 64));
				}
			}
			if (level.getBlockEntity(D_BOIL) instanceof dev.wildcatter.block.BoilerBlockEntity db) {
				db.addWater(4000);
			}
			// episode 6's diesel set (the cracker's) kept in diesel off camera through the long waits
			for (BlockPos q : BlockPos.betweenClosed(DIESEL.offset(-8, -1, -8), DIESEL.offset(8, 1, 8))) {
				if (level.getBlockEntity(q) instanceof dev.wildcatter.block.GensetPartBlockEntity tank && tank.part() == dev.wildcatter.block.GensetPartBlock.Part.FUEL_TANK
						&& tank.liters() < dev.wildcatter.Tuning.GENSET_TANK_LITERS / 2) {
					double room = dev.wildcatter.Tuning.GENSET_TANK_LITERS - tank.liters();
					if (tank.addFuel(room)) {
						dieselAdded += room;
					}
				}
			}
			if (dev.wildcatter.multiblock.BigParts.entity(level, Bfs05Episode.BURNER) instanceof dev.wildcatter.block.SteamPlantPartBlockEntity b) {
				ItemStack rest = b.insertFuel(new ItemStack(Items.COAL, 16));
				added += 16 - rest.getCount();
			}
			return added;
		});
		// a trip (the rig's load steps pulling the plant's frequency down): reset as its readout asks, as the proof resets its sets
		// no trip is reset off camera (Tim, 2026-11-30): after the fix (the gas set beside the plant), a trip stops the run
		if (fixed) {
			for (BlockPos at : new BlockPos[] {GEN, GAS4, MAIN, FEEDER, Bfs05Episode.SMALL}) {
				if (reading(at).contains("TRIPPED")) {
					throw new IllegalStateException("a trip after the fix: " + at.toShortString() + " " + reading(at) + " | rig " + reading(SUB) + " | " + plantState());
				}
			}
		}
	}

	@Kept private int plantTrips, smallTrips, recloses;
	@Kept private double dieselAdded;

	private String plantState() {
		return "plant: gen " + reading(GEN) + " | drum " + reading(Bfs05Episode.DRUM) + " | burner " + reading(Bfs05Episode.BURNER) + " | feed " + reading(Bfs05Episode.FEED)
				+ " | firebox " + reading(Bfs05Episode.FIREBOX) + " | small boiler " + reading(Bfs05Episode.BOILER) + " | small turbine " + reading(Bfs05Episode.SMALL)
				+ " | dry-type " + reading(Bfs05Episode.DRY2);
	}

	private double sprint(java.util.function.BooleanSupplier done, int maxTicks, String what) {
		long t0 = server.computeOnServer(srv -> srv.overworld().getGameTime());
		long now = t0;
		long wall = System.nanoTime();
		for (int i = 0; i < 2000000 && !done.getAsBoolean() && now - t0 < maxTicks; i++) {
			// the client test keeps the client and the server in step, so neither a sprint nor a faster tick rate runs ahead: the server
			// runs whole extra ticks of its own here instead (everything a tick does, the player's view held), then the client catches up
			server.computeOnServer(srv -> {
				try {
					java.lang.reflect.Method tick = net.minecraft.server.MinecraftServer.class.getDeclaredMethod("tickServer", java.util.function.BooleanSupplier.class);
					tick.setAccessible(true);
					for (int k = 0; k < 100; k++) {
						tick.invoke(srv, (java.util.function.BooleanSupplier) () -> false);
					}
				} catch (ReflectiveOperationException e) {
					throw new RuntimeException(e);
				}
				return null;
			});
			context.waitTicks(1);
			if (i % 20 == 0) {
				plantCare();
			}
			now = server.computeOnServer(srv -> srv.overworld().getGameTime());
			if (i % 100 == 0) {
				log(String.format(Locale.ROOT, "waiting (%s): %d ticks, %.0f a second", what, now - t0, (now - t0) / Math.max(1e-3, (System.nanoTime() - wall) / 1e9)));
			}
		}
		drawn("after the wait (" + what + ")");
		now = server.computeOnServer(srv -> srv.overworld().getGameTime());
		double sec = (now - t0) / 20.0;
		log(String.format(Locale.ROOT, "off camera: %.0f s of game time (%s)", sec, what));
		return sec;
	}

	/** The quest book on {@code quest}'s page at a table, as cue {@code cueId}. */
	private void book(int n, String film, String quest, String cueId, BlockPos near) {
		survival();
		BlockPos stand = standFor(near, near.south(2), 4.0);
		standAt(stand != null ? stand : near.south(2), Vec3.atCenterOf(near));
		context.waitTicks(wanted(n, film) ? 40 : 3);
		startFilm(n, film);
		cue(cueId);
		at(0.05);
		bookOpen(quest);
		settle();
		context.setScreen(() -> null);
		stopFilm();
	}

	private int litres(BlockPos tank) {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:diesel|LPG|gasoline|crude) ([\\d,]+) L").matcher(reading(tank));
		return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : 0;
	}

	private int carried(String id) {
		return count(item(id));
	}

	/** A set started by hand from in front of its panel (in reach), waited on until it runs; a set that will not start stops the take. */
	private void startSet(BlockPos panel) {
		BlockPos front = frontOf(panel, F(Direction.NORTH));
		BlockPos stand = standFor(panel, front, 4.4);
		mark("start " + panel.toShortString() + ": front " + front.toShortString() + ", stand " + (stand == null ? "none" : stand.toShortString()));
		goTo(stand != null ? stand : front, Vec3.atCenterOf(panel));
		context.waitTicks(4);
		if (context.computeOnClient(c -> c.player.getEyePosition()).distanceTo(Vec3.atCenterOf(panel)) > 4.4) {
			standAt(stand != null ? stand : front, Vec3.atCenterOf(panel));
			context.waitTicks(6);
		}
		for (int tries = 0; tries < 2 && !reading(panel).contains("RUNNING") && !reading(panel).contains("cranking"); tries++) {
			emptyHand();
			useOn(panel, faceToward(panel));
			context.waitTicks(20);
			mark("start click from " + context.computeOnClient(c -> c.player.getEyePosition()) + ": " + reading(panel) + " | " + overlay());
		}
		for (int i = 0; i < 600 && !reading(panel).contains("RUNNING"); i += 10) {
			context.waitTicks(10);
		}
		mark("set " + panel.toShortString() + ": " + reading(panel));
		if (!reading(panel).contains("RUNNING")) {
			throw new IllegalStateException("set at " + panel.toShortString() + " did not start: " + reading(panel));
		}
	}

	private void setSet(BlockPos panel, boolean run) {
		server.computeOnServer(srv -> {
			if (srv.overworld().getBlockEntity(panel) instanceof dev.wildcatter.block.GensetControlPanelBlockEntity p) {
				p.setWantRun(run);
			}
			return null;
		});
	}

	private dev.wildcatter.block.RigSubstructureBlockEntity rig() {
		return server.computeOnServer(srv -> srv.overworld().getBlockEntity(SUB) instanceof dev.wildcatter.block.RigSubstructureBlockEntity r ? r : null);
	}

	/**
	 * A small steam set as episode 5's starting set: the turbine on the ground, the firebox set in a hole and coaled through its screen, the
	 * boiler on it (sneaking), a hole of water poured from its edge, the water pump against the turbine (sneaking), its pipe, and four
	 * buckets in the boiler.
	 */
	private void smallSet(BlockPos fire, BlockPos boil, BlockPos turb, BlockPos pump, Direction pumpSide, BlockPos water, BlockPos pipe) {
		set(fire, Blocks.AIR.defaultBlockState());
		set(water, Blocks.AIR.defaultBlockState());
		give("minecraft:water_bucket", 5, "water carried off camera");
		give("minecraft:coal", 64, "coal for the firebox");
		BlockPos st = standFor(turb, turb.offset(2, 0, 2), 4.0);
		goTo(st != null ? st : feet(turb.getX() + 2, turb.getZ() + 2), Vec3.atCenterOf(turb));
		put(item("wildcatter:steam_turbine"), turb.below(), Direction.UP);
		put(item("wildcatter:firebox"), fire.below(), Direction.UP);
		mark("firebox placed: " + state(fire) + " from " + context.computeOnClient(c -> c.player.getEyePosition()));
		if (state(fire).isAir()) {
			BlockPos s2 = standFor(fire.below(), fire.offset(1, 1, 1), 4.2);
			if (s2 != null) {
				goTo(s2, Vec3.atCenterOf(fire));
			}
			put(item("wildcatter:firebox"), fire.below(), Direction.UP);
			mark("firebox placed (retry): " + state(fire));
		}
		emptyHand();
		BlockPos s3 = standFor(fire, fire.offset(1, 1, 1), 4.2);
		if (s3 != null && context.computeOnClient(c -> c.player.getEyePosition()).distanceTo(Vec3.atCenterOf(fire)) > 3.8) {
			goTo(s3, Vec3.atCenterOf(fire));
		}
		openBlock(fire);
		shift(slotOf(Items.COAL, 1));
		closeScreen();
		sneakPut(item("wildcatter:boiler"), fire, Direction.UP);
		mark("small set: turbine " + state(turb) + " | firebox " + reading(fire) + " | boiler " + state(boil));
		// the water poured from the hole's edge, looking steeply down into it
		BlockPos edge = null;
		for (Direction d : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
			BlockPos e = water.relative(d).above();
			if (clear(e) && clear(e.above()) && solid(e.below()) && edge == null) {
				edge = e;
			}
		}
		if (edge == null) {
			edge = water.offset(1, 1, 0);
		}
		goTo(edge, Vec3.atCenterOf(water));
		hold(Items.WATER_BUCKET);
		face(Vec3.atCenterOf(water).add((water.getX() - edge.getX()) * 0.1, -0.45, (water.getZ() - edge.getZ()) * 0.1), 10);
		useHeld();
		context.waitTicks(4);
		mark("water: " + state(water));
		sneakPut(item("wildcatter:pump"), turb, pumpSide);
		putBlock("wildcatter:pipe", pipe);
		mark("pump " + state(pump) + " | pipe " + state(pipe));
		for (int i = 0; i < 4; i++) {
			put(Items.WATER_BUCKET, boil, faceToward(boil));
		}
		mark("boiler: " + reading(boil));
	}

	/** A cell of a genset skid laid from its base's main cell: column (along the skid), row (front, back) and layer (0 the base, in the ground). */
	private static BlockPos skidCell(BlockPos base, Direction facing, int col, int row, int layer) {
		return base.relative(facing.getClockWise(), col).relative(facing.getOpposite(), row).above(layer);
	}

	/**
	 * A genset put together as episode 4's was: the pit for its base dug off camera, the base (a diesel set's sub-base tank or a gas set's
	 * frame) set from in front, then the radiator, the engine, the alternator and the panel each sneak-clicked onto its slot, and the
	 * exhaust on top of the engine.
	 */
	private void assembleSet(BlockPos panel, Direction facing, boolean gas) {
		BlockPos base = dev.wildcatter.block.GensetSkid.base(panel, facing, gas);
		int len = gas ? 7 : 5;
		for (int c = 0; c < len; c++) {
			for (int r = 0; r < 2; r++) {
				set(skidCell(base, facing, c, r, 0), Blocks.AIR.defaultBlockState());
			}
		}
		log("off camera: the set's pit dug at " + base.toShortString());
		String baseId = gas ? "wildcatter:genset_base_frame" : "wildcatter:fuel_tank";
		BlockPos stand = frontOf(skidCell(base, facing, 1, 0, 1), facing);
		goTo(stand, Vec3.atCenterOf(base));
		hold(item(baseId));
		useOn(base.below(), Direction.UP);
		if (state(base).isAir()) {
			standAt(feet(base.relative(facing, 2).getX(), base.relative(facing, 2).getZ()), Vec3.atCenterOf(base));
			useOn(base.below(), Direction.UP);
		}
		mark("base: " + state(base) + " | " + overlay());
		if (state(base).isAir()) {
			throw new IllegalStateException("no set base at " + base.toShortString() + ": " + overlay());
		}
		String engine = gas ? "wildcatter:genset_gas_engine" : "wildcatter:genset_diesel_engine";
		String[] ids = {"wildcatter:radiator", engine, "wildcatter:alternator", "wildcatter:genset_control_panel"};
		int[] cols = {0, 1, len - 2, len - 1};
		for (int i = 0; i < 4; i++) {
			BlockPos slot = skidCell(base, facing, cols[i], 0, 1);
			Vec3 me = context.computeOnClient(c -> c.player.getEyePosition());
			if (me.distanceTo(Vec3.atCenterOf(slot)) > 3.8) {
				goTo(frontOf(slot, facing), Vec3.atCenterOf(slot));
			}
			sneakPut(item(ids[i]), slot.below(), Direction.UP);
			mark(ids[i] + ": " + state(slot));
		}
		BlockPos top = skidCell(base, facing, gas ? 2 : 1, 1, 2);
		String exId = gas ? "wildcatter:exhaust_silencer_large" : "wildcatter:exhaust_stack";
		BlockPos exStand = standFor(top, top.relative(facing, 2).above(), 4.2);
		if (exStand != null) {
			goTo(exStand, Vec3.atCenterOf(top));
		}
		sneakPut(item(gas ? "wildcatter:exhaust_silencer_large" : "wildcatter:exhaust_stack"), top, Direction.UP);
		// the panel looks over its skid every STRUCTURE_CHECK_TICKS: give it time to see the last part before calling it missing
		for (int i = 0; i < dev.wildcatter.Tuning.STRUCTURE_CHECK_TICKS + 10 && reading(panel).contains("NOT BUILT"); i += 5) {
			context.waitTicks(5);
		}
		for (int tries = 0; tries < 2 && reading(panel).contains("NOT BUILT"); tries++) {
			BlockPos s2 = standFor(top, top.relative(facing, 2 + tries).above(), 4.2);
			mark("exhaust retry from " + (s2 == null ? "here" : s2.toShortString()) + ": " + reading(panel) + " | " + overlay());
			Block exBlock = BuiltInRegistries.BLOCK.getValue(Identifier.parse(exId));
			BlockPos stray = server.computeOnServer(srv -> {
				for (BlockPos q : BlockPos.betweenClosed(top.offset(-5, -3, -5), top.offset(5, 4, 5))) {
					if (srv.overworld().getBlockState(q).is(exBlock)) {
						return q.immutable();
					}
				}
				return null;
			});
			if (stray != null) {
				server.computeOnServer(srv -> srv.overworld().destroyBlock(stray, false));
				log("off camera: the exhaust set in the wrong place at " + stray.toShortString() + " taken off");
			}
			if (carried(exId) == 0) {
				give(exId, 1, "the exhaust again (the first went in the wrong place)");
			}
			if (s2 != null) {
				goTo(s2, Vec3.atCenterOf(top));
			}
			sneakPut(item(exId), top, Direction.UP);
			context.waitTicks(5);
		}
		mark("set: " + reading(panel) + " | " + overlay());
		if (reading(panel).contains("NOT BUILT")) {
			throw new IllegalStateException("set at " + panel.toShortString() + " not built: " + reading(panel));
		}
	}

	// ---- 1: setup ------------------------------------------------------------------------------------------------------------------------


	// ---- 2: where episode 5 left off (P03) ------------------------------------------------------------------------------------------------


	// ---- 3: the crude unit's parts crafted at the lease's table (P05, 3x) ----------------------------------------------------------------


	// ---- 4: the unit set down at the tank (P06, 2x) --------------------------------------------------------------------------------------


	// ---- 5: the four tanks and the pipes (P07, 2x) ---------------------------------------------------------------------------------------


	// ---- 6: the skid's power: a small steam set and a dry-type (P08, 2x) -------------------------------------------------------------------


	// ---- 7: the unit running (P09) -------------------------------------------------------------------------------------------------------


	// ---- 8: a bucket of diesel, 36 minutes later (P11) ------------------------------------------------------------------------------------


	// ---- 9: the diesel engine, the set at the pad, run on the bucket (P12, P13) ---------------------------------------------------------


	// ---- 10: the pad, before cable (P14, P15) --------------------------------------------------------------------------------------------


	// ---- 11: the gas plant set down (P17, 2x) --------------------------------------------------------------------------------------------


	// ---- 12: separator gas over, the second gas set, the busway (P18, 3x) ------------------------------------------------------------------


	// ---- 13: what goes wrong: no refrigeration (P19), fixed (P20) ------------------------------------------------------------------------


	// ---- 14: the plant running (P21) ---------------------------------------------------------------------------------------------------------


	// ---- 15: the cracker set down, its pipes and water (P23, 2x) --------------------------------------------------------------------------


	// ---- 16: the cracker's power (P24, 2x) -----------------------------------------------------------------------------------------------


	// ---- 17: the bullet fills (P25, a time skip) -------------------------------------------------------------------------------------------


	// ---- 18: one start at a time; the cracker running; sixteen sheets (P26, P27) --------------------------------------------------------------


	private int pelletSheets() {
		return server.computeOnServer(srv -> srv.overworld().getBlockEntity(PHOPPER) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h
				? java.util.stream.IntStream.range(0, h.getContainerSize()).map(i -> h.getItem(i).is(WildcatterItems.PLASTIC_SHEET) ? h.getItem(i).getCount() : 0).sum() : 0);
	}


	// ---- 19: cables (P28, 3x; P29) -------------------------------------------------------------------------------------------------------


	// ---- 20: the seismograph: two deep fields (P30, P31) ---------------------------------------------------------------------------------


	// ---- 21: the switchgear against the generator (P32, 2x) ---------------------------------------------------------------------------------


	// ---- 22: cable to the rig and its unit substation (P33, 6x) ---------------------------------------------------------------------------------


	// ---- 23: the rig set up, the top drive, water (P34, 2x) --------------------------------------------------------------------------------


	/** A rig part: the player walks within reach of {@code click} and sneak-clicks the ground there; it must snap into {@code place}. */
	private void rigPart(String id, BlockPos click, BlockPos place) {
		BlockPos st = standFor(click.below(), click.offset(0, 0, 3), 4.2);
		if (st != null) {
			goTo(st, Vec3.atCenterOf(click));
		}
		sneakPut(item(id), click.below(), Direction.UP);
		if (!state(place).is(block(id))) {
			BlockPos s2 = standFor(click.below(), click.offset(3, 0, 0), 4.0);
			log("rig part retry " + id + " from " + (s2 == null ? "here" : s2.toShortString()) + ": " + overlay());
			if (s2 != null) {
				standAt(s2, Vec3.atCenterOf(click));
			}
			sneakPut(item(id), click.below(), Direction.UP);
		}
		mark(id + " at " + place.toShortString() + ": " + state(place) + " | " + overlay());
		if (!state(place).is(block(id))) {
			throw new IllegalStateException(id + " did not go into its place at " + place.toShortString() + ": " + state(place) + " | " + overlay());
		}
	}

	// ---- 24: drilling to the casing point (P35, P36) ----------------------------------------------------------------------------------------

	@Kept private int target;


	// ---- 24b: what goes wrong: the rig trips the plant (P50); the gas set beside it (P51); the relays (P52); the restart (P53) --------------

	@Kept private boolean fixed;


	/** Sneak-clicks a section's lower cell with the Power Meter {@code times} times: each steps its relay's selected setting, the 51 pickup. */
	private void stepPickup(BlockPos section, int times) {
		reach(section);
		hold(WildcatterItems.POWER_METER);
		for (int i = 0; i < times; i++) {
			context.getInput().holdKey(o -> o.keyShift);
			context.waitTicks(4);
			useOn(section, faceToward(section));
			context.getInput().releaseKey(o -> o.keyShift);
			context.waitTicks(16);
		}
		mark("pickup stepped " + times + "x on " + section.toShortString() + ": " + reading(section) + " | " + overlay());
	}

	// ---- 25: the lime kiln, fast production (P37, P38) ------------------------------------------------------------------------------------


	private int hopperCount(BlockPos at, String id) {
		return server.computeOnServer(srv -> srv.overworld().getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h
				? java.util.stream.IntStream.range(0, h.getContainerSize()).map(i -> h.getItem(i).is(item(id)) ? h.getItem(i).getCount() : 0).sum() : 0);
	}

	// ---- 26: cement, the casing racked and set (P39) ---------------------------------------------------------------------------------------


	// ---- 27: casing set; the LOT (P40) ---------------------------------------------------------------------------------------------------


	// ---- 28: the choke manifold, separator, flare and panel (P42, 2x) ------------------------------------------------------------------------


	// ---- 29: barite, milled and weighted off camera (P43, the card) ------------------------------------------------------------------------

	@Kept private double millSec, mixSec, killWeightSec;
	@Kept private int bariteBags;


	// ---- 30: drilled in: the kick, shut in (P44, P45) ----------------------------------------------------------------------------------------


	// ---- 31: weighted to the kill weight; the kill on the panel; WELL DEAD (P46, P47) ------------------------------------------------------


	/** The choke's lever worked toward where the schedule wants it (Bfs06Scenes.handChoke, the panel's own jog, as a player at the panel). */
	private static void handChoke(dev.wildcatter.block.RigSubstructureBlockEntity rig, boolean pumpUp) {
		var panel = rig.panel();
		var well = rig.well();
		if (panel == null || well == null) {
			return;
		}
		double spm = (panel.readMa(5) - 4) / 16 * 60;
		double choke = (panel.readMa(1) - 4) / 16;
		double next;
		if (!panel.pumpOn()) {
			next = rig.killNote().startsWith("kill mud all round") || rig.killNote().startsWith("FLOW CHECK") ? 1.0 : 0.0;
		} else if (pumpUp || spm < dev.wildcatter.Tuning.SCR_SPM - 1e-6) {
			double r = Math.min(1, (spm + dev.wildcatter.Tuning.PUMP_SPM_PER_S * 3 / 20) / dev.wildcatter.Tuning.SCR_SPM);
			next = r * Math.sqrt(dev.wildcatter.Tuning.CHOKE_K_PSI / Math.max(1, rig.killSheet().sicp()));
		} else {
			double dpp = (panel.readMa(2) - 4) / 16 * 1000;
			double err = dpp - rig.schedulePsi();
			next = choke * Math.max(1 / 1.03, Math.min(1.03, Math.exp(0.02 * err * 0.15)));
		}
		panel.jog(next > choke + 0.004 ? 1 : next < choke - 0.004 ? -1 : 0);
	}

	// ---- 32: the ends: the rig and plants, the book, the hook, the title, the context, the outro ---------------------------------------------


	private void atTable(int n, String film, long time) {
		atTable(n, film, time, tableNow);
	}

	@Kept private BlockPos tableNow = LEASE_TABLE;

	private void atTable(int n, String film, long time, BlockPos at) {
		tableNow = at;
		BlockPos st = standFor(at, at.south(2), 4.0);
		standAt(st != null ? st : at.south(2), Vec3.atCenterOf(at));
		server.runCommand("time set " + time);
		context.waitTicks(wanted(n, film) ? 60 : 3);
		startFilm(n, film);
	}

	/** A spectator drone move between two cameras relative to {@code origin}, as long as cue {@code name}'s target. */
	private void droneAt(int n, String name, BlockPos origin, Bfs08Films.Cam a, Bfs08Films.Cam b, String cueId) {
		t.ox = origin.getX();
		t.gy = origin.getY() - 1;
		t.oz = origin.getZ();
		t.camera(a, true);
		context.waitTicks(wanted(n, name) ? 120 : 2);
		t.camera(a, true);
		context.waitTicks(10);
		startFilm(n, name);
		cue(cueId);
		int ticks = (int) Math.max(40, Math.round((filming ? cueLen : 2.0) * 20));
		for (int i = 0; i <= ticks; i++) {
			double s = (double) i / ticks;
			s = s * s * (3 - 2 * s);
			t.camera(a.lerp(b, s), false);
			context.waitTick();
		}
		settle();
		stopFilm();
	}

	/** Opens the quest book on {@code quest}'s page (and leaves it open). */
	private void bookOpen(String quest) {
		hold(WildcatterItems.QUEST_BOOK);
		context.runOnClient(c -> c.gui.toastManager().clear());
		useHeld();
		context.waitTicks(6);
		openQuest(quest);
	}

	private void openQuest(String quest) {
		context.runOnClient(c -> {
			if (c.gui.screen() instanceof QuestScreen q) {
				q.open(Identifier.parse("wildcatter:" + quest), true);
			}
		});
		mark("book on " + quest);
	}

	// ==== episode 7 =========================================================================================================================

	/** The steps, BFS08_STEPS (comma list) picking some for working runs. */
	private static String[] stepList() {
		String pick = System.getenv("BFS08_STEPS");
		String[] all = {"setup", "well6", "hvBook", "hvCraft", "yard", "yardMistake", "yardFix", "gsu5", "ccBook", "ccCraft", "ccPlace", "ccBus", "ccAux", "ccGas", "ccStart", "peaker", "cavernBook", "thumps", "line", "drill", "brine", "leach", "sonar", "debrine", "views", "finish"};
		return pick == null || pick.isBlank() ? all : pick.split(",");
	}


	private void setup7() {
		// salt domes on their grid, as a new world has them (the film's world starts with every rule off; episode 6 turned its oilfield rules
		// on the same way). Set before any chunk near the dome west of the base is drawn, so its salt is there.
		server.computeOnServer(srv -> {
			dev.wildcatter.Rules.set(dev.wildcatter.Rules.Rule.SALT_DOME_GRID_192, true);
			return null;
		});
		log("world rule saltDomeGrid192 on, as in a new world");
		// no fall from a drone's height when the camera hands back to the player (dry run 2 lost the pocket that way)
		server.runCommand("effect give @p minecraft:slow_falling infinite 0 true");
		tidy();
		holeColumn();
		fuelPlant = true;   // episode 6 kept the steam plant in coal off camera from its switchgear on; so does episode 7 (counted for the card)
		server.runCommand("forceload add -500 955 -390 1070");
		server.runCommand("time set 1000");
		survival();
		standAt(new BlockPos(-484, S, 977), Vec3.atCenterOf(GEN));
		context.waitTicks(120);
		log("the gas well's field: " + fieldLeft(new BlockPos(-478, 64, 980)) + " | the deep field (episode 6's land rig): " + fieldLeft(new BlockPos(-447, 64, 983)));
		log("episode 7 starts: quests " + questsDone() + "; pocket " + inventory());
	}

	/** Episode 6's world read: the plants' state, the gas the plant spares, and the ground for episode 7 (the yard and the cycle, the line to the dome). */
	private void survey() {
		log("survey: plant " + reading(GEN) + " | gas set " + reading(GAS4) + " | main " + reading(MAIN) + " | feeder " + reading(FEEDER) + " | GSU (ep 5) " + reading(GSU));
		log("survey: gas plant " + reading(COMP) + " | stabilizer " + reading(STAB) + " | flare " + reading(FLARE) + " | NGT " + reading(NGT) + " | gas set 2 " + reading(GAS2)
				+ " | gas set 3 " + reading(GAS3) + " | kiln " + reading(KILN) + " | rig " + reading(SUB));
		for (BlockPos at : new BlockPos[] {FLARE, NGT, STAB, GAS3, GAS2, GAS4}) {
			log("survey: at " + at.toShortString() + " " + reading(at));
		}
		// the ground east of the pad (the yard and the combined cycle) and along the line west to the dome
		StringBuilder map = new StringBuilder("survey: ground (top block y), x -440..-380, z 990..1080 every 4:");
		server.runCommand("forceload add -440 990 -380 1080");
		context.waitTicks(40);
		for (int z = 990; z <= 1080; z += 4) {
			map.append(String.format(Locale.ROOT, "%n  z %4d ", z));
			for (int x = -440; x <= -380; x += 4) {
				final int fx = x, fz = z;
				int[] top = server.computeOnServer(srv -> {
					var level = srv.overworld();
					int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz) - 1;
					boolean water = !level.getFluidState(new BlockPos(fx, h, fz)).isEmpty();
					return new int[] {h, water ? 1 : 0};
				});
				map.append(top[1] == 1 ? "~~" : String.format(Locale.ROOT, "%02d", top[0] % 100)).append(' ');
			}
		}
		log(map.toString());
		StringBuilder route = new StringBuilder("survey: the line's route from (-420, 1000) to the dome (-1018, 876), every 16 m:");
		for (int k = 0; k <= 40; k++) {
			double f = k / 40.0;
			int x = (int) Math.round(-420 + f * (-1018 + 420)), z = (int) Math.round(1000 + f * (876 - 1000));
			server.runCommand("forceload add " + x + " " + z);
			context.waitTicks(10);
			final int fx = x, fz = z;
			String at = server.computeOnServer(srv -> {
				var level = srv.overworld();
				int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz) - 1;
				var st = level.getBlockState(new BlockPos(fx, h, fz));
				return h + " " + BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath() + " " + level.getBiome(new BlockPos(fx, h, fz)).unwrapKey().map(r -> r.identifier().getPath()).orElse("?");
			});
			route.append(String.format(Locale.ROOT, "%n  (%d, %d): %s", x, z, at));
			server.runCommand("forceload remove " + x + " " + z);
		}
		log(route.toString());
		// the dome as the world has it: halite under the centre
		server.runCommand("forceload add -1030 864 -1006 888");
		context.waitTicks(60);
		String column = server.computeOnServer(srv -> {
			var level = srv.overworld();
			StringBuilder b = new StringBuilder();
			String last = "";
			for (int y = 90; y >= -64; y--) {
				String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(-1018, y, 876)).getBlock()).getPath();
				if (!id.equals(last)) {
					b.append(" y").append(y).append(' ').append(id);
					last = id;
				}
			}
			return b.toString();
		});
		log("survey: the dome's centre column (-1018, 876):" + column);
		spectator();
		server.runCommand("time set 6000");
		for (String[] v : new String[][] {{"-440", "95", "960", "-410", "66", "1030", "site"}, {"-480", "90", "940", "-478", "66", "985", "well"},
				{"-1000", "100", "850", "-1018", "70", "876", "dome"}, {"-700", "140", "1000", "-720", "60", "940", "route"}}) {
			server.runCommand("tp @p " + v[0] + " " + v[1] + " " + v[2]);
			context.waitTicks(60);
			double dx = Double.parseDouble(v[3]) - Double.parseDouble(v[0]), dy = Double.parseDouble(v[4]) - Double.parseDouble(v[1]), dz = Double.parseDouble(v[5]) - Double.parseDouble(v[2]);
			float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz))), pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
			server.runCommand(String.format(Locale.ROOT, "tp @p %s %s %s %.1f %.1f", v[0], v[1], v[2], yaw, pitch));
			context.waitTicks(80);
			t.screenshot("bfs08-survey-" + v[6]);
		}
		survival();
	}

	// ---- the table (episode 6's at the pad) -------------------------------------------------------------------------------------------

	/** Episode 7's crafting table: episode 6's at the plants' pad. */
	static final BlockPos T7 = PAD_TABLE;
	/** The chest beside it, where the peaker's parts are stored (P27). */
	static final BlockPos CHEST7 = PAD_TABLE.east(2);

	private void ensureTable() {
		if (!state(T7).is(Blocks.CRAFTING_TABLE)) {
			set(T7, Blocks.CRAFTING_TABLE.defaultBlockState());
			log("off camera: a crafting table at " + T7.toShortString() + " (episode 6's was not there: " + state(T7) + ")");
		}
	}

	// ---- P04-P06: DIST and HV: the wires, the cables and the power transformer ---------------------------------------------------------

	private void hvCraft(int n) {
		ensureTable();
		give("minecraft:iron_ingot", 12, "smelted off camera");
		give("minecraft:copper_ingot", 10, "smelted off camera");
		give("minecraft:gold_ingot", 2, "smelted off camera");
		give("minecraft:red_dye", 4, "made off camera");
		give("wildcatter:dist_wire_neutral", 1, "made off camera");
		give("wildcatter:hv_wire_neutral", 1, "made off camera");
		give("wildcatter:ground_wire", 2, "made off camera");
		atTable(n, "hv_craft", 3000, T7);
		openBlock(T7);
		cue("P05");
		Item fe = Items.IRON_INGOT, cu = Items.COPPER_INGOT, au = Items.GOLD_INGOT, dye = item("minecraft:red_dye"), ps = WildcatterItems.PLASTIC_SHEET;
		Item dh = item("wildcatter:dist_wire_hot"), hh = item("wildcatter:hv_wire_hot");
		tableCraftBy(by(0.25), 3, new String[] {"iic", "ccg", "r  "}, keys('i', fe, 'c', cu, 'g', au, 'r', dye), 2, "distribution hot wire");
		tableCraftBy(by(0.45), 3, new String[] {"iii", "icc", "r  "}, keys('i', fe, 'c', cu, 'r', dye), 2, "high-voltage hot wire");
		tableCraftBy(by(0.72), 3, new String[] {"php", "hnh", "pgp"}, keys('p', ps, 'h', dh, 'n', item("wildcatter:dist_wire_neutral"), 'g', item("wildcatter:ground_wire")), 1,
				"distribution cable");
		tableCraftBy(by(0.97), 3, new String[] {"php", "hnh", "pgp"}, keys('p', ps, 'h', hh, 'n', item("wildcatter:hv_wire_neutral"), 'g', item("wildcatter:ground_wire")), 1,
				"high-voltage cable");
		settle();
		give("wildcatter:substation_transformer_10", 2, "two substation transformers made off camera");
		give("minecraft:diamond_block", 2, "diamonds mined off camera");
		give("wildcatter:steel_ingot", 4, "made off camera");
		give("minecraft:copper_block", 1, "made off camera");
		cue("P06");
		tableCraftBy(by(0.6), 3, new String[] {"sds", "tct", "sds"}, keys('s', item("wildcatter:steel_ingot"), 'd', Items.DIAMOND_BLOCK, 't', item("wildcatter:substation_transformer_10"),
				'c', item("minecraft:copper_block")), 1, "power transformer");
		closeScreen();
		waitQuest("high_voltage");
		settle();
		stopFilm();
		log("DIST and HV: wires " + carried("wildcatter:dist_wire_hot") + " / " + carried("wildcatter:hv_wire_hot") + ", cables " + carried("wildcatter:cable_dist") + " / "
				+ carried("wildcatter:cable_hv") + ", power transformer " + carried("wildcatter:power_transformer"));
	}

	// ---- P12-P15: Combined cycle: the gas turbine, the HRSG and the 5 MW steam turbine crafted ----------------------------------------

	private void ccCraft(int n) {
		ensureTable();
		give("minecraft:iron_block", 10, "made off camera");
		give("minecraft:copper_block", 2, "made off camera");
		give("wildcatter:crankshaft", 4, "made off camera, as in episode 4");
		give("wildcatter:turbine_casing", 2, "made off camera");
		give("wildcatter:gas_line", 1, "made off camera");
		give("wildcatter:pipe", 1, "made off camera");
		give("minecraft:water_bucket", 1, "filled off camera");
		give("minecraft:blast_furnace", 1, "made off camera");
		give("wildcatter:steel_ingot", 6, "made off camera");
		atTable(n, "cc_craft", 3000, T7);
		openBlock(T7);
		Item ib = Items.IRON_BLOCK, cb = item("minecraft:copper_block"), cs = item("wildcatter:crankshaft"), tc = item("wildcatter:turbine_casing"), gl = item("wildcatter:gas_line");
		cue("P13");
		tableCraftBy(by(0.55), 3, new String[] {"bcb", "xtx", "bpb"}, keys('b', ib, 'c', cb, 'x', cs, 't', tc, 'p', gl), 1, "gas turbine");
		settle();
		cue("P14");
		tableCraftBy(by(0.55), 3, new String[] {"bpb", "bwb", "bfb"}, keys('b', ib, 'p', item("wildcatter:pipe"), 'w', Items.WATER_BUCKET, 'f', Items.BLAST_FURNACE), 1, "HRSG");
		settle();
		cue("P15");
		tableCraftBy(by(0.45), 3, new String[] {"scs", "xtx", "sss"}, keys('s', item("wildcatter:steel_ingot"), 'c', cb, 'x', cs, 't', tc), 1, "steam turbine");
		closeScreen();
		waitQuest("combined_cycle");
		settle();
		stopFilm();
	}

	// ---- P25-P27: the peaker crafted and stored ----------------------------------------------------------------------------------------

	private void peaker(int n) {
		ensureTable();
		give("wildcatter:gas_turbine", 1, "a second gas turbine, made off camera");
		give("wildcatter:gt_generator", 1, "a second generator, made off camera");
		give("minecraft:iron_block", 8, "made off camera");
		give("minecraft:copper_block", 4, "made off camera");
		give("wildcatter:crankshaft", 2, "made off camera");
		give("wildcatter:turbine_casing", 1, "made off camera");
		give("wildcatter:gas_line", 1, "made off camera");
		if (!state(CHEST7).is(Blocks.CHEST)) {
			set(CHEST7, Blocks.CHEST.defaultBlockState());
			log("off camera: a chest at " + CHEST7.toShortString());
		}
		atTable(n, "peaker", 3000, T7);
		cue("P25");
		at(0.1);
		bookOpen("peaker");
		settle();
		context.setScreen(() -> null);
		openBlock(T7);
		cue("P26");
		Item ib = Items.IRON_BLOCK;
		tableCraftBy(by(0.45), 3, new String[] {"btb", "xgx", "bpb"}, keys('b', ib, 't', item("wildcatter:turbine_casing"), 'x', item("wildcatter:crankshaft"),
				'g', item("wildcatter:gas_turbine"), 'p', item("wildcatter:gas_line")), 1, "aero turbine");
		tableCraftBy(by(0.8), 3, new String[] {"bcb", "cgc", "bcb"}, keys('b', ib, 'c', item("minecraft:copper_block"), 'g', item("wildcatter:gt_generator")), 1, "aero generator");
		closeScreen();
		waitQuest("peaker");
		settle();
		cue("P27");
		at(0.3);
		openBlock(CHEST7);
		shift(slotOf(item("wildcatter:aero_turbine"), 1));
		context.waitTicks(10);
		shift(slotOf(item("wildcatter:aero_generator"), 1));
		context.waitTicks(10);
		closeScreen();
		settle();
		stopFilm();
		log("the peaker stored: pocket " + inventory());
	}

	// ---- the site east of the pad: the 138 kV yard and the combined cycle (Bfs07Scenes.grid's layout, turned a quarter counter-clockwise) ---

	/** The site's origin: the proof's (x, z) sits at (OX + z, OZ - x); its north faces west. */
	static final int OX = -424, OZ = 1054;   // clear of episode 6's barite mill (x -430, z 998..1003)

	static BlockPos P7(int px, int py, int pz) {
		return new BlockPos(OX + pz, G + py, OZ - px);
	}

	/** A facing of the proof's layout, turned as the site is (a quarter counter-clockwise: the proof's north is the site's west). */
	static Direction F7(Direction d) {
		return d.getCounterClockWise();
	}

	static String id(Block b) {
		return BuiltInRegistries.BLOCK.getKey(b).toString();
	}

	// the yard (the proof's HX 32, HZ -7): the line through the proof's z -3, the 138 kV breaker at its west end
	static final BlockPos Y_HVB = P7(32, 1, -7), Y_DISC_HV = P7(34, 1, -7), Y_BUS_HV = P7(36, 1, -7), Y_XFMR = P7(38, 1, -5), Y_BUS_DIST = P7(44, 1, -4),
			Y_DISC_DIST = P7(45, 1, -4), Y_DISTB = P7(46, 1, -4), Y_RELAY = P7(40, 1, -7);
	// the combined cycle (the proof's GTX 20, GTZ 0)
	static final BlockPos C_GT = P7(20, 1, 0), C_INLET = P7(20, 1, -4), C_GTGEN = P7(24, 1, 1), C_GTBRK = P7(25, 1, 7), C_HRSG = P7(20, 1, 10), C_ST = P7(17, 1, 15),
			C_STGEN = P7(14, 1, 15), C_STBRK = P7(14, 1, 19), C_ACC = P7(12, 1, 9), C_FEED = P7(21, 1, 22), C_GSU = P7(31, 1, 7), C_UAT = P7(37, 1, 16), C_UNIT = P7(5, 1, 10);
	/** The fuel nozzle's cell (the west face of the turbine's cell at the proof's z 6): the gas line's last cell is beside it. */
	static final BlockPos C_FUEL = P7(19, 1, 6);

	static List<BlockPos> pr7(int[]... corners) {
		BlockPos[] c = new BlockPos[corners.length];
		for (int i = 0; i < corners.length; i++) {
			c[i] = P7(corners[i][0], corners[i][1], corners[i][2]);
		}
		return path(c);
	}

	static final List<BlockPos> BUS_GT = pr7(new int[] {25, 1, 9}, new int[] {33, 1, 9});
	static final List<BlockPos> BUS_GT_TAP = pr7(new int[] {31, 1, 8});
	static final List<BlockPos> BUS_ST = pr7(new int[] {14, 1, 21}, new int[] {14, 6, 21}, new int[] {14, 6, 22}, new int[] {34, 6, 22}, new int[] {34, 1, 22}, new int[] {34, 1, 9});   // onto the turbine's duct's end (the proof's (33, 9))
	static final List<BlockPos> BUS_UAT = pr7(new int[] {35, 1, 13}, new int[] {35, 5, 13}, new int[] {37, 5, 13});
	static final List<BlockPos> HV_YARD = pr7(new int[] {31, 5, 3}, new int[] {31, 1, 3}, new int[] {31, 1, -3});
	static final List<BlockPos> MV_STATION = pr7(new int[] {37, 1, 17}, new int[] {37, 1, 27}, new int[] {8, 1, 27}, new int[] {8, 1, 2}, new int[] {19, 1, 2});
	static final List<BlockPos> MV_UNIT = pr7(new int[] {7, 1, 10}, new int[] {6, 1, 10});
	static final List<BlockPos> LV_FANS = pr7(new int[] {1, 1, 10}, new int[] {1, 2, 10}, new int[] {1, 2, 8}, new int[] {11, 2, 8}, new int[] {11, 1, 8}, new int[] {11, 1, 9});
	static final List<BlockPos> LV_PUMP = pr7(new int[] {10, 2, 9}, new int[] {10, 2, 22}, new int[] {20, 2, 22}, new int[] {20, 1, 22});
	/** The distribution cable off the feeder breaker's face (the proof's (48, -3)), out of the yard toward the plant. */
	static final List<BlockPos> DIST_OUT = pr7(new int[] {48, 1, -3}, new int[] {52, 1, -3});

	/** Sets a run's cells by command (laid off camera, logged), each a cable or duct as a player lays it. */
	private void layOff(String id, List<BlockPos> cells, String why) {
		server.computeOnServer(srv -> {
			var level = srv.overworld();
			Block b = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id.contains("[") ? id.substring(0, id.indexOf('[')) : id));
			for (BlockPos q : cells) {
				if (!level.getBlockState(q).is(b)) {
					level.setBlock(q, b.defaultBlockState(), 3);
				}
			}
			return null;
		});
		log("off camera: " + cells.size() + " " + id + " laid (" + why + ")");
	}

	/** Parts that face the way the placing player looks (their bushings away): placeBig is asked for the opposite to get {@code facing}. */
	static final java.util.Set<String> LOOK_FACING = java.util.Set.of("wildcatter:gsu_transformer", "wildcatter:gsu_25", "wildcatter:unit_auxiliary_transformer");

	/** placeBig for a part that must end up facing {@code facing}; a part that came out another way is logged. */
	private void placeAs(String id, BlockPos main, Direction facing) {
		placeBig(id, main, LOOK_FACING.contains(id) ? facing.getOpposite() : facing);
		BlockState st = state(main);
		if (st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
				&& st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) != facing) {
			log("WARNING: " + id + " at " + main.toShortString() + " faces " + st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
					+ ", wanted " + facing);
		}
	}

	/** A true-size part set by command, off camera (logged). */
	/** Before an off-camera placement: anything built (not natural, not air) in the box from {@code main} out {@code reach} east, south and
	 *  up, and a block west and north, is listed as a WARNING (episode 6 once set a tank on top of episode 4's genset). */
	/**
	 * The cells a big part fills (BigParts.cells of the state it is set with), checked before it is set off camera: anything built in
	 * them (not air, ground or a replaceable plant) and the part is not set: the run stops the step with a "would take" line, so no
	 * inherited build is ever overwritten (bigPart sets every cell whatever is there). Dry 18's version scanned a 10 x 9 x 10 box round
	 * the main cell, which listed neighbours (the turbine's inlet house beside a pole) and missed nothing but proved nothing either.
	 */
	private void footprintCheck(BlockPos main, BlockState state, String what) {
		List<String> found = server.computeOnServer(srv -> {
			List<String> out = new ArrayList<>();
			for (BlockPos q : dev.wildcatter.multiblock.BigParts.cells(main, state)) {
				var st = srv.overworld().getBlockState(q);
				if (!st.isAir() && !FilmGround.natural(st) && !st.canBeReplaced()) {
					out.add(q.toShortString() + " " + BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath());
				}
			}
			return out;
		});
		if (!found.isEmpty()) {
			log("FAILED: " + what + " would take built blocks (" + found.size() + "), not set: " + found.subList(0, Math.min(16, found.size())));
			throw new IllegalStateException(what + " would take built blocks: " + found.subList(0, Math.min(4, found.size())));
		}
	}

	private void bigOff(Block b, BlockPos main, Direction facing, String why) {
		BlockState state = b.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, facing);
		footprintCheck(main, state, id(b) + " (" + why + ")");
		bigPart(main, state);
		log("off camera: " + id(b) + " set at " + main.toShortString() + " facing " + facing + " (" + why + ")");
	}

	// ---- P07-P10: the yard, its relay panel left out, then set ------------------------------------------------------------------------

	private void siteGround() {
		levelSite(OX - 8, OZ - 49, OX + 29, OZ + 2, G, 4);
		// the strip between it and episode 6's pad (x -488..-440) at the same ground top: no ridge or trench between the two
		int joined = server.computeOnServer(srv -> FilmGround.join(srv.overworld(), -440, OZ - 49, OX - 9, OZ - 14, G, BAND));
		log("off camera: the ground between episode 6's pad and the yard joined at top " + G + " (" + joined + " cells; built columns left)");
		FilmGround.redraw(context);
		drawn("after joining the sites");
		server.runCommand("forceload add " + (OX - 12) + " " + (OZ - 58) + " " + (OX + 33) + " " + (OZ + 6));
	}

	private void yard(int n) {
		siteGround();
		for (Block b : new Block[] {WildcatterBlocks.HV_BREAKER_3P, WildcatterBlocks.DISCONNECT_HV, WildcatterBlocks.BUS_HV, WildcatterBlocks.BUS_DIST, WildcatterBlocks.DISCONNECT_DIST,
				WildcatterBlocks.DIST_BREAKER_3P, WildcatterBlocks.RELAY_PANEL}) {
			give(id(b), 1, "the yard's parts made off camera");
		}
		BlockPos stand = feet(Y_XFMR.getX() + 6, Y_XFMR.getZ());
		standAt(stand, Vec3.atCenterOf(Y_HVB));
		server.runCommand("time set 3500");
		context.waitTicks(wanted(n, "yard") ? 60 : 3);
		startFilm(n, "yard");
		cue("P07");
		Direction f = F7(Direction.NORTH);
		placeAs(id(WildcatterBlocks.HV_BREAKER_3P), Y_HVB, f);
		at(0.45);
		placeAs(id(WildcatterBlocks.DISCONNECT_HV), Y_DISC_HV, f);
		at(0.75);
		placeAs(id(WildcatterBlocks.BUS_HV), Y_BUS_HV, f);
		settle();
		cue("P08");
		placeAs("wildcatter:power_transformer", Y_XFMR, f);
		placeAs(id(WildcatterBlocks.BUS_DIST), Y_BUS_DIST, f);
		placeAs(id(WildcatterBlocks.DISCONNECT_DIST), Y_DISC_DIST, f);
		placeAs(id(WildcatterBlocks.DIST_BREAKER_3P), Y_DISTB, f);
		settle();
		stopFilm();
		log("yard: transformer " + reading(Y_XFMR) + " | 138 kV breaker " + reading(Y_HVB) + " | feeder breaker " + reading(Y_DISTB));
	}

	private void yardMistake(int n) {
		give("wildcatter:cable_dist", 16, "made off camera");
		standAt(feet(DIST_OUT.get(0).getX() + 3, DIST_OUT.get(0).getZ() - 1), Vec3.atCenterOf(DIST_OUT.get(0)));
		context.waitTicks(wanted(n, "yard_mistake") ? 40 : 3);
		startFilm(n, "yard_mistake");
		cue("P09");
		lay("wildcatter:cable_dist", DIST_OUT);
		at(0.55);
		meter(Y_XFMR);
		mark("the mistake: " + reading(Y_XFMR));
		if (!reading(Y_XFMR).contains("relay panel")) {
			log("WARNING: the transformer does not name its relay panel: " + reading(Y_XFMR));
		}
		settle();
		stopFilm();
	}

	private void yardFix(int n) {
		standAt(feet(Y_RELAY.getX() - 4, Y_RELAY.getZ()), Vec3.atCenterOf(Y_RELAY));
		context.waitTicks(wanted(n, "yard_fix") ? 40 : 3);
		startFilm(n, "yard_fix");
		cue("P10");
		at(0.35);
		placeAs(id(WildcatterBlocks.RELAY_PANEL), Y_RELAY, F7(Direction.NORTH));
		for (int i = 0; i < 40 && reading(Y_XFMR).contains("NOT BUILT"); i++) {
			context.waitTicks(5);
		}
		at(0.7);
		meter(Y_XFMR);
		mark("the yard formed: " + reading(Y_XFMR));
		groundArea(P7(30, 1, -8), P7(49, 1, 2), "the yard");
		settle();
		stopFilm();
		if (reading(Y_XFMR).contains("NOT BUILT")) {
			throw new IllegalStateException("the yard did not form: " + reading(Y_XFMR));
		}
	}

	// ---- P16-P20: the combined cycle set down, its bus duct, station power and fuel ----------------------------------------------------

	private void ccPlace(int n) {
		for (Block b : new Block[] {WildcatterBlocks.GT_INLET_HOUSE, WildcatterBlocks.GT_GENERATOR, WildcatterBlocks.ST_GENERATOR, WildcatterBlocks.AIR_COOLED_CONDENSER,
				WildcatterBlocks.HRSG_FEED_PUMP}) {
			give(id(b), 1, "made off camera");
		}
		give(id(WildcatterBlocks.GEN_BREAKER), 2, "made off camera");
		standAt(feet(C_HRSG.getX() - 6, C_HRSG.getZ() + 4), Vec3.atCenterOf(C_GT));
		context.waitTicks(wanted(n, "cc_place") ? 60 : 3);
		startFilm(n, "cc_place");
		cue("P16");
		Direction f = F7(Direction.NORTH);
		placeAs("wildcatter:gas_turbine", C_GT, f);
		placeAs(id(WildcatterBlocks.GT_INLET_HOUSE), C_INLET, f);
		placeAs(id(WildcatterBlocks.GEN_BREAKER), C_GTBRK, f);   // the breaker first: its front faces where the generator goes
		placeAs(id(WildcatterBlocks.GT_GENERATOR), C_GTGEN, f);
		placeAs("wildcatter:hrsg", C_HRSG, f);
		placeAs("wildcatter:steam_turbine_5", C_ST, f);
		placeAs(id(WildcatterBlocks.GEN_BREAKER), C_STBRK, f);
		placeAs(id(WildcatterBlocks.ST_GENERATOR), C_STGEN, f);
		placeAs(id(WildcatterBlocks.AIR_COOLED_CONDENSER), C_ACC, f);
		placeAs(id(WildcatterBlocks.HRSG_FEED_PUMP), C_FEED, f);
		settle();
		stopFilm();
		log("cycle: gt " + reading(C_GT) + " | st " + reading(C_ST) + " | hrsg " + reading(C_HRSG));
	}

	private void ccBus(int n) {
		give(id(WildcatterBlocks.BUS_DUCT_GEN), 64, "made off camera");
		give(id(WildcatterBlocks.GSU_25), 1, "made off camera");
		give("wildcatter:cable_hv", 8, "made off camera");
		standAt(feet(C_GSU.getX() - 3, C_GSU.getZ() + 6), Vec3.atCenterOf(C_GSU));
		context.waitTicks(wanted(n, "cc_bus") ? 60 : 3);
		startFilm(n, "cc_bus");
		cue("P17");
		placeAs(id(WildcatterBlocks.GSU_25), C_GSU, F7(Direction.NORTH));
		lay(id(WildcatterBlocks.BUS_DUCT_GEN), BUS_GT);
		lay(id(WildcatterBlocks.BUS_DUCT_GEN), BUS_GT_TAP);
		at(0.6);
		lay("wildcatter:cable_hv", HV_YARD);
		settle();
		stopFilm();
		layOff(id(WildcatterBlocks.BUS_DUCT_GEN), BUS_ST, "the steam turbine's bus duct, over the top to the GSU's");
		log("bus: GSU 25 " + reading(C_GSU) + " | yard " + reading(Y_XFMR));
	}

	private void ccAux(int n) {
		give(id(WildcatterBlocks.UNIT_AUX_TRANSFORMER), 1, "made off camera");
		give(id(WildcatterBlocks.UNIT_SUBSTATION), 1, "made off camera");
		give("wildcatter:cable_mv", 16, "made off camera");
		give(id(WildcatterBlocks.BUS_DUCT_GEN), 8, "made off camera");
		standAt(feet(C_UAT.getX() - 4, C_UAT.getZ() + 5), Vec3.atCenterOf(C_UAT));
		context.waitTicks(wanted(n, "cc_aux") ? 60 : 3);
		startFilm(n, "cc_aux");
		cue("P18");
		placeAs(id(WildcatterBlocks.UNIT_AUX_TRANSFORMER), C_UAT, F7(Direction.NORTH));
		lay(id(WildcatterBlocks.BUS_DUCT_GEN), BUS_UAT);
		lay("wildcatter:cable_mv", MV_STATION.subList(0, 6));
		settle();
		layOff("wildcatter:cable_mv", MV_STATION, "the station cable round to the starter");
		layOff("wildcatter:cable_mv", MV_UNIT, "the branch to the unit substation");
		cue("P19");
		placeAs(id(WildcatterBlocks.UNIT_SUBSTATION), C_UNIT, F7(Direction.SOUTH));
		settle();
		stopFilm();
		layOff("wildcatter:cable_industrial[wildcatter:conductor_size=\"kcmil_500\"]", LV_FANS, "the condenser fans' 480 V");
		layOff("wildcatter:cable_industrial[wildcatter:conductor_size=\"kcmil_500\"]", LV_PUMP, "the feed pump's 480 V");
		sizeCables(join(LV_FANS, LV_PUMP), dev.wildcatter.energy.ConductorSize.KCMIL_500);
		groundArea(P7(0, 1, -1), P7(40, 1, 28), "the combined cycle");
		log("station power: UAT " + reading(C_UAT) + " | unit sub " + reading(C_UNIT) + " | gt " + reading(C_GT));
	}

	private void sizeCables(List<BlockPos> cells, dev.wildcatter.energy.ConductorSize size) {
		server.computeOnServer(srv -> {
			for (BlockPos q : cells) {
				if (srv.overworld().getBlockEntity(q) instanceof dev.wildcatter.block.MultiCableBlockEntity c) {
					c.setSize(size);
				}
			}
			dev.wildcatter.circuit.CircuitManager.markDirty(srv.overworld());
			return null;
		});
	}

	/** The gas plant's spare pipeline gas, from the flare's line to the turbine's fuel nozzle (P20). */
	private void ccGas(int n) {
		give("wildcatter:gas_line", 64, "steel pipe made off camera");
		List<BlockPos> route = gasRoute();
		standAt(feet(C_FUEL.getX() - 3, C_FUEL.getZ() + 2), Vec3.atCenterOf(C_FUEL));
		context.waitTicks(wanted(n, "cc_gas") ? 40 : 3);
		log("off camera: the flare taken down (" + reading(FLARE) + "); its line goes on to the turbine");
		layOff("wildcatter:gas_line", route.subList(0, Math.max(0, route.size() - 6)), "the pipe from the flare's line, most of its length");
		startFilm(n, "cc_gas");
		cue("P20");
		lay("wildcatter:gas_line", route.subList(Math.max(0, route.size() - 6), route.size()));
		at(0.7);
		meter(C_GT);
		settle();
		stopFilm();
		log("fuel: gt " + reading(C_GT) + " | flare " + reading(FLARE));
	}

	/** Steel pipe from the gas plant's flare line (episode 6's PIPELINE_N, the flare taken off) to beside the turbine's fuel nozzle. */
	private List<BlockPos> gasRoute() {
		// up off the flare's place, east a block above the ground (over the station cable at the turbine's starter), down onto the nozzle
		BlockPos up = FLARE.above();
		return path(FLARE, up, new BlockPos(up.getX(), up.getY(), GAS_Z), new BlockPos(C_FUEL.getX(), up.getY(), GAS_Z), new BlockPos(C_FUEL.getX(), up.getY(), C_FUEL.getZ()),
				C_FUEL);
	}

	/** The row the fuel line runs east along, a block south of the turbine's nozzle cell. */
	static final int GAS_Z = C_FUEL.getZ() + 1;

	// ---- P21-P24: the start, on line, the steam turbine, the cycle running ---------------------------------------------------------------

	private void ccStart(int n) {
		BlockPos panel = C_GT;
		standAt(feet(C_GT.getX() - 3, C_GT.getZ() - 2), Vec3.atCenterOf(C_GT));
		context.waitTicks(wanted(n, "cc_start") ? 60 : 3);
		log("before the start: gt " + reading(C_GT) + " | UAT " + reading(C_UAT) + " | unit " + reading(C_UNIT) + " | plant " + reading(GEN));
		startFilm(n, "cc_start");
		cue("P21");
		at(0.04);
		emptyHand();
		useOn(panel, faceToward(panel));
		context.waitTicks(10);
		mark("start: " + reading(C_GT) + " | " + overlay());
		// 12x: the purge and run-up go by at the server's pace while the film shows every twelfth frame (the edit speeds it)
		for (int i = 0; i < 6000 && !reading(C_GT).contains("breaker CLOSED"); i += 20) {
			context.waitTicks(20);
			if (reading(C_GT).contains("STOPPED")) {
				break;   // it will not start: the step says why below
			}
			if (i % 600 == 0) {
				mark("starting: " + reading(C_GT));
				plantCare();
			}
		}
		settle();
		cue("P22");
		at(0.2);
		meter(C_GT);
		mark("on line: " + reading(C_GT));
		settle();
		cue("P23");
		for (int i = 0; i < 6000 && !reading(C_ST).contains("breaker CLOSED"); i += 20) {
			context.waitTicks(20);
		}
		at(0.5);
		meter(C_ST);
		mark("steam turbine: " + reading(C_ST) + " | hrsg " + reading(C_HRSG) + " | acc " + reading(C_ACC));
		settle();
		stopFilm();
		if (!reading(C_GT).contains("breaker CLOSED") || !reading(C_ST).contains("breaker CLOSED")) {
			throw new IllegalStateException("the cycle is not on line: gt " + reading(C_GT) + " | st " + reading(C_ST) + " | plant " + reading(GEN));
		}
	}

	// ---- the cavern at the dome (Bfs07Scenes.grid's cavern, turned half round: its west is the dome site's east) ----------------------

	/** The dome with no caprock pool (bfs07_scout): its centre column, and the ground top its site is levelled to. The hole's column is
	 * picked at the dome by holeColumn() (salt all the way down to the small rig's depth, no cave); the site is laid round it. */
	static final int DOME_X = -1018, DOME_Z = 876, DG = 71;
	@Kept static int DX = DOME_X, DZ = DOME_Z;
	/** The dome by the base, with oil in its caprock (P29's first thump). */
	static final int NEAR_DX = -669, NEAR_DZ = 996;

	/** A cell of the dome site: the proof's cavern offsets (from its hole) turned half round. */
	static BlockPos D(int dx, int dy, int dz) {
		return new BlockPos(DX + dx, DG + dy, DZ + dz);
	}

	static BlockPos HOLE, DISPOSAL, INJ, D_WATER, D_PUMP, D_PIPE, D_TURB, D_FIRE, D_BOIL, D_XFMR, D_UNIT, D_COMP, D_TABLE;
	static List<BlockPos> D_BRINE, D_INJECT, D_MV, D_LV_PUMP, D_LV_RIG, D_DEBRINE, D_GAS_IN;
	/** The H-frame line: five structures from east of the site to the dome (spans of 150 to 170 m; a 138 kV Linnet span reaches 204 m). */
	static int[][] FRAMES;

	static {
		domeAt(DOME_X, DOME_Z);
	}

	static void domeAt(int x, int z) {
		DX = x;
		DZ = z;
		HOLE = D(0, 1, 0);
		DISPOSAL = D(-7, 1, 0);
		INJ = D(6, 1, 4);
		D_WATER = D(6, 0, -3);
		D_PUMP = D(6, 1, -3);
		D_PIPE = D(6, 1, -2);
		D_TURB = D(7, 1, -3);
		D_FIRE = D(8, 0, -3);
		D_BOIL = D(8, 1, -3);
		D_XFMR = D(3, 1, 12);
		D_UNIT = D(8, 1, 9);
		D_COMP = D(1, 1, 12);
		D_TABLE = D(-4, 1, 6);
		D_BRINE = path(D(-1, 1, 0), D(-6, 1, 0));
		D_INJECT = path(D(6, 2, 1), D(6, 2, 0), D(1, 2, 0), D(1, 1, 0));
		D_MV = path(D(2, 1, 12), D(2, 1, 9), D(7, 1, 9));
		D_LV_PUMP = path(D(12, 1, 9), D(12, 1, 6), D(6, 1, 6), D(6, 1, 5));
		D_LV_RIG = path(D(5, 1, 6), D(0, 1, 6));
		D_DEBRINE = path(D(0, 1, 6), D(0, 1, 1));
		D_GAS_IN = path(D(0, 1, 14), D(0, 1, 13));
		FRAMES = new int[][] {{-390, 1012}, {-536, 983}, {-699, 950}, {-853, 919}, {DX + 16, DZ + 12}};   // the last clear of the dome site's parts
	}

	/** The depth (blocks of casing below the rig) the small rig is stopped at: the hole's bottom in solid salt, clear of the dome's caves. */
	@Kept static int HOLE_DEPTH = dev.wildcatter.Tuning.SMALL_RIG_MAX_DEPTH;

	/**
	 * The hole's column and depth: the dome's salt has caves in it below about y -23, and a cavern grows up from the hole's bottom to 3 m
	 * under the caprock with 2 m of salt round it. Within 2 of the dome's centre, the column whose 5 x 5 of salt is solid furthest down
	 * from the roof; the bottom is set CAVERN_M3 + 2 below the roof, or as deep as the salt is solid. Read once the dome's chunks are drawn.
	 */
	private void holeColumn() {
		server.runCommand("forceload add " + (DOME_X - 8) + " " + (DOME_Z - 8) + " " + (DOME_X + 8) + " " + (DOME_Z + 8));
		context.waitTicks(60);
		int[] best = server.computeOnServer(srv -> {
			var level = srv.overworld();
			Block salt = BuiltInRegistries.BLOCK.getValue(Identifier.parse("wildcatter:halite_ore"));
			var dome = dev.wildcatter.well.ReservoirData.dome(level, DOME_X, DOME_Z);
			int roof = (dome != null ? dome.crestY() : 3) - 3;
			int[] pick = null;
			StringBuilder table = new StringBuilder();
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					int solid = 0;
					for (int y = roof; y > roof - 40; y--) {
						boolean all = true;
						for (int ax = -2; ax <= 2 && all; ax++) {
							for (int az = -2; az <= 2 && all; az++) {
								all = level.getBlockState(new BlockPos(DOME_X + dx + ax, y, DOME_Z + dz + az)).is(salt);
							}
						}
						if (!all) {
							break;
						}
						solid++;
					}
					table.append(String.format(Locale.ROOT, " (%d,%d) %d m", dx, dz, solid));
					if (pick == null || solid > pick[2]) {
						pick = new int[] {DOME_X + dx, DOME_Z + dz, solid, roof};
					}
				}
			}
			System.out.println("[bfs08] the dome's columns, solid salt 5 x 5 down from the cavern's roof (y " + roof + "):" + table);
			return pick;
		});
		domeAt(best[0], best[1]);
		int roof = best[3], bottom = roof - Math.max(0, Math.min(best[2] - 1, CAVERN_M3 + 2));
		HOLE_DEPTH = (DG + 1) - (bottom + 1);   // casing from under the rig down to the cell over the bottom
		log("the hole's column at the dome: (" + best[0] + ", " + best[1] + "), salt solid " + best[2] + " m down from the roof at y " + roof + "; its bottom at y " + bottom
				+ ", the rig stopped at " + HOLE_DEPTH + " m" + (best[2] < CAVERN_M3 + 1 ? " WARNING: too little solid salt for the cavern" : ""));
		disposalColumn();
	}

	/**
	 * Episode 7's world: the dome hole's column read back from the world, as holeColumn() picked it within 2 of the dome's centre (take 5b
	 * drilled at (-1019, 876), not the default -1018: delivery(), deliveryPipe(), D_FIRE and D_BOIL were one block off). The one column there
	 * cased at the site's ground and the block under it; anything else stops the run.
	 */
	private void domeFromWorld() {
		server.runCommand("forceload add " + (DOME_X - 8) + " " + (DOME_Z - 8) + " " + (DOME_X + 8) + " " + (DOME_Z + 8));
		context.waitTicks(60);
		List<int[]> cased = server.computeOnServer(srv -> {
			var level = srv.overworld();
			List<int[]> found = new ArrayList<>();
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					BlockPos q = new BlockPos(DOME_X + dx, DG, DOME_Z + dz);
					if (level.getBlockState(q).is(WildcatterBlocks.CASING) && level.getBlockState(q.below()).is(WildcatterBlocks.CASING)) {
						found.add(new int[] {q.getX(), q.getZ()});
					}
				}
			}
			return found;
		});
		// the force-load is left as it is: the world may already hold the dome forced from episode 7, and removing it would drop that
		if (cased.size() != 1) {
			StringBuilder at = new StringBuilder();
			cased.forEach(c -> at.append(" (").append(c[0]).append(", ").append(c[1]).append(')'));
			log("FAILED: the dome's hole: " + cased.size() + " cased columns within 2 of the dome's centre (" + DOME_X + ", " + DOME_Z + "):" + at);
			throw new IllegalStateException("the dome's hole column: " + cased.size() + " cased columns");
		}
		domeAt(cased.get(0)[0], cased.get(0)[1]);
		log("the dome's hole column read from the world: (" + DX + ", " + DZ + ")" + (DX == DOME_X && DZ == DOME_Z ? "" : ", not the default (" + DOME_X + ", " + DOME_Z + ")")
				+ "; its small set's firebox " + state(D_FIRE) + ", boiler " + state(D_BOIL) + "; the delivery station " + state(delivery()));
	}

	private void cavernBook(int n) {
		book(n, "cavern_book", "storage_cavern", "P28", T7);
	}

	/** The seismograph over the dome by the base (oil in its caprock), then over the one half a kilometre west (P29, P29b). */
	private void thumps(int n) {
		if (carried("wildcatter:seismograph") == 0) {
			give("wildcatter:seismograph", 1, "episode three's seismograph, from the chest");
		}
		server.runCommand("forceload add " + (NEAR_DX - 8) + " " + (NEAR_DZ - 8) + " " + (NEAR_DX + 8) + " " + (NEAR_DZ + 8));
		server.runCommand("forceload add " + (DX - 24) + " " + (DZ - 24) + " " + (DX + 24) + " " + (DZ + 24));
		context.waitTicks(40);
		BlockPos near = feet(NEAR_DX, NEAR_DZ);
		standAt(near, Vec3.atCenterOf(near).add(4, 0.5, 0));
		context.waitTicks(wanted(n, "thump_near") ? 80 : 3);
		startFilm(n, "thump_near");
		cue("P29");
		at(0.15);
		hold(item("wildcatter:seismograph"));
		useHeld();
		context.waitTicks(10);
		mark("thump by the base: " + overlay());
		settle();
		stopFilm();
		BlockPos far = feet(DX, DZ);
		standAt(far, Vec3.atCenterOf(far).add(4, 0.5, 0));
		context.waitTicks(wanted(n, "thump_far") ? 80 : 3);
		startFilm(n, "thump_far");
		cue("P29b");
		at(0.1);
		hold(item("wildcatter:seismograph"));
		useHeld();
		context.waitTicks(10);
		mark("thump at the dome: " + overlay());
		settle();
		stopFilm();
	}


	private int groundAt(int x, int z) {
		server.runCommand("forceload add " + x + " " + z);
		context.waitTicks(4);
		return server.computeOnServer(srv -> srv.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
	}

	/** One H-frame (WildcatterClientGameTest.hFrame's layout) at (x, z) on its ground, built off camera; returns its strings' height. */
	private int hFrameOff(int x, int z) {
		int top = groundAt(x, z);
		levelSite(x - 2, z - 6, x + 2, z + 6, top, 2);
		int up = top + 1;
		Block pole = WildcatterBlocks.WOOD_POLE_75, beam = WildcatterBlocks.CROSSBEAM_138, brace = WildcatterBlocks.X_BRACE_138;
		bigOff(pole, new BlockPos(x, up, z - 2), Direction.NORTH, "the H-frame's pole");
		bigOff(pole, new BlockPos(x, up, z + 2), Direction.NORTH, "the H-frame's pole");
		bigOff(beam, new BlockPos(x, up + 19, z), Direction.EAST, "its crossbeam");
		bigOff(brace, new BlockPos(x, up + 15, z), Direction.EAST, "its X-brace");
		String[] phase = {"b", "a", "c"};
		int[] row = {z - 4, z, z + 4};
		for (int k = 0; k < 3; k++) {
			BlockPos at = new BlockPos(x, up + 18, row[k]);
			String c = phase[k];
			String why = server.computeOnServer(srv -> {
				var ins = (dev.wildcatter.block.InsulatorBlock) WildcatterBlocks.INSULATOR_HV;
				var mount = ins.mountAt(srv.overworld(), at);
				if (mount == null) {
					return "nothing holds an insulator at " + at.toShortString();
				}
				srv.overworld().setBlock(at, ins.defaultBlockState().setValue(dev.wildcatter.block.InsulatorBlock.MOUNT, mount)
						.setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, dev.wildcatter.circuit.Conductor.valueOf(c.toUpperCase())), 3);
				return "hung from " + mount;
			});
			log("off camera: a 138 kV string at " + at.toShortString() + ": " + why);
		}
		return up + 18;
	}

	/**
	 * The line to the dome, off camera (P30 shows it built): the 25 MVA GSU's 138 kV riser branched west on cable to risers up the first
	 * H-frame's strings, three spans to the last frame by the dome, risers down to cable onto the 10 MVA unit's bushings; the step-down's
	 * medium voltage to the compressor's place and a unit substation; and pipeline gas on steel pipe beside the line.
	 */
	private void lineOff() {
		levelSite(DX - 10, DZ - 6, DX + 14, DZ + 16, DG, 3);
		server.runCommand("forceload add " + (DX - 14) + " " + (DZ - 10) + " " + (DX + 18) + " " + (DZ + 20));
		int[] heights = new int[FRAMES.length];
		for (int i = 0; i < FRAMES.length; i++) {
			heights[i] = hFrameOff(FRAMES[i][0], FRAMES[i][1]);
		}
		// spans, phase by phase, frame to frame
		for (int i = 0; i + 1 < FRAMES.length; i++) {
			for (int dz : new int[] {-4, 0, 4}) {
				BlockPos a = new BlockPos(FRAMES[i][0], heights[i], FRAMES[i][1] + dz), b = new BlockPos(FRAMES[i + 1][0], heights[i + 1], FRAMES[i + 1][1] + dz);
				String r = server.computeOnServer(srv -> dev.wildcatter.item.SpoolItem.connect(srv.overworld(), a, b, dev.wildcatter.energy.Voltage.HIGH, false, 1024).toString());
				log("off camera: a 138 kV span " + a.toShortString() + " to " + b.toShortString() + ": " + r);
			}
		}
		// the near end: off the GSU's riser (the proof's (32, U+4, 3)) on cable west to the first frame, risers up its strings
		BlockPos tap = P7(32, 5, 3);
		int fx = FRAMES[0][0], fz = FRAMES[0][1], over = G + 9;   // up over the cycle's parts, east past the site, along to the frame
		// the cable reaches its end from the side away from the frame, along the line's row, so the B and C wires beside the end are clear
		risers(fx + 1, fz, heights[0], path(tap, new BlockPos(tap.getX(), over, tap.getZ()), new BlockPos(fx + 4, over, tap.getZ()), new BlockPos(fx + 4, over, fz),
				new BlockPos(fx + 2, over, fz)));
		// the far end: risers down the last frame's strings to cable onto the 10 MVA unit's bushings (its front face east, over D(6, 5, 12))
		int lx = FRAMES[FRAMES.length - 1][0], lz = FRAMES[FRAMES.length - 1][1];
		bigOff(WildcatterBlocks.SUBSTATION_TRANSFORMER_10, D_XFMR, Direction.EAST, "the 10 MVA step-down at the dome");
		BlockPos bush = D(7, 5, 12);
		risers(lx - 1, lz, heights[FRAMES.length - 1], path(bush, new BlockPos(lx - 2, bush.getY(), bush.getZ()), new BlockPos(lx - 2, bush.getY(), lz)));
		layOff("wildcatter:cable_mv", D_MV, "the step-down's medium voltage to the unit substation and the compressor's place");
		bigOff(WildcatterBlocks.UNIT_SUBSTATION, D_UNIT, Direction.NORTH, "the dome's unit substation, made off camera");
		layOff("wildcatter:cable_industrial[wildcatter:conductor_size=\"awg_4_0\"]", D_LV_PUMP, "480 V to the injection pump's place");
		sizeCables(D_LV_PUMP, dev.wildcatter.energy.ConductorSize.AWG_4_0);
		server.computeOnServer(srv -> {
			dev.wildcatter.circuit.CircuitManager.markDirty(srv.overworld());
			return null;
		});
		context.waitTicks(60);
		StringBuilder along = new StringBuilder();
		for (int[] f : FRAMES) {
			BlockPos ins = new BlockPos(f[0], groundAt(f[0], f[1] - 6) + 19, f[1]);
			along.append(" | frame ").append(f[0]).append(": ").append(reading(new BlockPos(f[0], heights[java.util.Arrays.asList(FRAMES).indexOf(f)], f[1])));
		}
		log("the line:" + along);
		log("the line's near end: tap " + reading(tap) + " | GSU 25 " + reading(C_GSU));
		groundArea(D(-2, 1, 6), D(13, 1, 16), "the dome's step-down and unit substation");
		log("the dome's step-down: " + reading(D_XFMR) + " | unit substation " + reading(D_UNIT));
		salesLineOff();
	}

	/** Cable from {@code cable}'s cells to three bare risers (phases on rows z, z-4, z+4) at x {@code rx} up to the strings at {@code top}. */
	private void risers(int rx, int z, int top, List<BlockPos> cable) {
		layOff("wildcatter:cable_hv", cable, "138 kV cable to the line's risers");
		BlockPos end = cable.get(cable.size() - 1);
		int y = end.getY();
		layOff("wildcatter:cable_hv", List.of(new BlockPos(end.getX(), y, z - 1), new BlockPos(end.getX(), y, z + 1)), "the cable split three ways");
		String[] conductor = {"a", "b", "c"};
		int[] row = {z, z - 4, z + 4};
		int toward = Integer.signum(rx - end.getX());
		for (int k = 0; k < 3; k++) {
			String wire = "wildcatter:hv_wire_hot[conductor=" + conductor[k] + "]";
			for (int h = y; h <= top; h++) {   // up to the string's own height, beside it
				server.runCommand("setblock " + rx + " " + h + " " + row[k] + " " + wire);
			}
			if (k > 0) {
				int side = row[k] < z ? -1 : 1;
				for (int d = 2; d <= 4; d++) {
					server.runCommand("setblock " + end.getX() + " " + y + " " + (z + d * side) + " " + wire);
				}
			}
			if (toward != 0 && Math.abs(rx - end.getX()) > 1) {
				for (int x = end.getX() + toward; x != rx; x += toward) {
					server.runCommand("setblock " + x + " " + y + " " + row[k] + " " + wire);
				}
			}
		}
		log("off camera: risers at x " + rx + " up to " + top);
	}

	/** P30: the line, flown along from the plant to the dome (built off camera, labelled). */
	private void line(int n) {
		lineOff();
		spectator();
		server.runCommand("time set 5000");
		int[] a = FRAMES[0], b = FRAMES[FRAMES.length - 1];
		BlockPos o = new BlockPos(a[0], groundAt(a[0], a[1]) + 1, a[1]);
		double ex = b[0] - a[0], ez = b[1] - a[1];
		droneAt(n, "line", o, cam(6.0, 30.0, 18.0, -20.0, 18.0, -4.0), cam(ex + 30.0, 34.0, ez + 26.0, ex, 10.0, ez), "P30");
		survival();
	}

	/** P31 (6x): episode three's small rig over the dome's middle, on the unit substation's 480 V; it stops at its depth, cased in salt. */
	private void drill(int n) {
		if (carried("wildcatter:drilling_rig") == 0) {
			give("wildcatter:drilling_rig", 1, "episode three's small rig, carried from the oil lease");
		}
		give("wildcatter:cable_industrial[wildcatter:conductor_size=\"awg_4_0\"]", 8, "made off camera");
		if (carried("minecraft:iron_pickaxe") == 0) {
			give("minecraft:iron_pickaxe", 1, "carried");
		}
		standAt(feet(DX + 4, DZ - 3), Vec3.atCenterOf(HOLE));
		context.waitTicks(wanted(n, "drill") ? 60 : 3);
		startFilm(n, "drill");
		cue("P31");
		placeAs("wildcatter:drilling_rig", HOLE, Direction.NORTH);
		lay("wildcatter:cable_industrial", D_LV_RIG);
		sizeCables(D_LV_RIG, dev.wildcatter.energy.ConductorSize.AWG_4_0);
		meter(HOLE);
		java.util.regex.Pattern down = java.util.regex.Pattern.compile("(\\d+) blocks down");
		for (int i = 0; i < 40000 && !(reading(HOLE).contains("TOO DEEP") || reading(HOLE).contains("DRY HOLE") || reading(HOLE).contains("BLOCKED")); i += 20) {
			java.util.regex.Matcher dm = down.matcher(reading(HOLE));
			if (dm.find() && Integer.parseInt(dm.group(1)) >= HOLE_DEPTH) {
				break;   // the hole is where the cavern goes: the rig is stopped and taken up
			}
			context.waitTicks(20);
			if (i == 600 && (reading(HOLE).contains("NO POWER") || reading(HOLE).contains("too little voltage"))) {
				throw new IllegalStateException("the rig has no power: " + reading(HOLE) + " | step-down " + reading(D_XFMR) + " | unit " + reading(D_UNIT));
			}
			if (i % 2000 == 0) {
				mark("drilling: " + reading(HOLE));
				plantCare();
			}
		}
		mark("the hole: " + reading(HOLE));
		hold(Items.IRON_PICKAXE);
		digInReach(HOLE);
		collect();
		mark("rig taken up at " + HOLE_DEPTH + " m: " + carried("wildcatter:drilling_rig") + " | hole " + state(HOLE) + " over " + state(HOLE.below()));
		settle();
		stopFilm();
	}

	/** P32-P33: the rig off, the brine wellhead on the hole, the injection pump and disposal well, fresh water from a small steam set. */
	private void brine(int n) {
		give("wildcatter:brine_wellhead", 1, "made off camera");
		if (carried("wildcatter:injection_pump") == 0) {
			give("wildcatter:injection_pump", 1, "episode three's, from the chest");
		}
		if (carried("wildcatter:disposal_wellhead") == 0) {
			give("wildcatter:disposal_wellhead", 1, "episode three's, from the chest");
		}
		give("wildcatter:gas_line", 16, "made off camera");
		give("wildcatter:steam_turbine", 1, "made off camera");
		give("wildcatter:firebox", 1, "made off camera");
		give("wildcatter:boiler", 1, "made off camera");
		give("wildcatter:pump", 1, "made off camera");
		give("wildcatter:pipe", 2, "made off camera");
		if (carried("minecraft:iron_pickaxe") == 0) {
			give("minecraft:iron_pickaxe", 1, "carried");
		}
		standAt(feet(DX + 3, DZ - 4), Vec3.atCenterOf(HOLE));
		context.waitTicks(wanted(n, "brine") ? 60 : 3);
		startFilm(n, "brine");
		cue("P32");
		if (!state(HOLE).isAir()) {
			digInReach(HOLE);
			collect();
		}
		digInReach(D(0, 1, 6));   // the rig's cable end, where the compressor's pipe will run
		collect();
		mark("rig taken up: " + carried("wildcatter:drilling_rig") + " | hole " + state(HOLE));
		wellheadWest("wildcatter:brine_wellhead");
		if (!state(HOLE).is(block("wildcatter:brine_wellhead"))) {
			throw new IllegalStateException("no brine wellhead on the hole: " + state(HOLE) + " | " + overlay() + " | under it " + state(HOLE.below()));
		}
		placeAs("wildcatter:injection_pump", INJ, Direction.SOUTH);
		disposalHoleOff();   // its ground levelled first: the levelling clears what stands above the ground
		lay("wildcatter:gas_line", D_INJECT);
		lay("wildcatter:gas_line", D_BRINE);
		putBlock("wildcatter:disposal_wellhead", DISPOSAL);
		smallSet(D_FIRE, D_BOIL, D_TURB, D_PUMP, Direction.WEST, D_WATER, D_PIPE);
		settle();
		cue("P33");
		for (int i = 0; i < 1200 && !reading(INJ).contains("injecting"); i += 20) {
			context.waitTicks(20);
		}
		at(0.3);
		meter(INJ);
		at(0.65);
		meter(HOLE);
		groundArea(D(-8, 1, -4), D(9, 1, 6), "the dome's pumps");
		mark("leaching: pump " + reading(INJ) + " | head " + reading(HOLE) + " | disposal " + reading(DISPOSAL));
		settle();
		stopFilm();
	}

	/** P34: the leach, run on off camera to the cavern's size (12 m3, Tim 2026-11-30), the steam set and plants kept up; the card gives the time. */
	static final int CAVERN_M3 = System.getenv("BFS07_CAVERN_M3") != null ? Integer.parseInt(System.getenv("BFS07_CAVERN_M3")) : 4;   // Tim, 2026-12-01: 3-4 m3 on this dome   // working runs may leach less

	private void leach(int n) {
		fuelPlant = true;
		if (!state(HOLE).is(block("wildcatter:brine_wellhead"))) {
			throw new IllegalStateException("no brine wellhead on the hole to leach with: " + state(HOLE));
		}
		double sec = sprint(() -> cavernBlocks() >= CAVERN_M3, 400000, "the leach to " + CAVERN_M3 + " m3");
		log(String.format(Locale.ROOT, "CARD the leach: %.0f s of game time (%.1f h) to %d m3 | head %s", sec, sec / 3600, cavernBlocks(), reading(HOLE)));
		spectator();
		droneAt(n, "leach", HOLE, cam(-8.0, 6.0, -8.0, 0.0, 0.0, 0.0), cam(8.0, 7.0, -8.0, 0.0, 0.0, 0.0), "P34");
		survival();
	}

	private int cavernBlocks() {
		return server.computeOnServer(srv -> srv.overworld().getBlockEntity(HOLE) instanceof dev.wildcatter.block.BrineWellheadBlockEntity b ? b.blocks() : -1);
	}

	/** P35-P36: the sonar tool crafted and used; the wellheads swapped. */
	private void sonar(int n) {
		give("wildcatter:steel_ingot", 3, "made off camera");
		give("minecraft:glass_pane", 1, "made off camera");
		give("minecraft:note_block", 1, "made off camera");
		give("wildcatter:storage_wellhead", 1, "made off camera");
		if (!state(D_TABLE).is(Blocks.CRAFTING_TABLE)) {
			set(D_TABLE, Blocks.CRAFTING_TABLE.defaultBlockState());
			log("off camera: a crafting table at the dome " + D_TABLE.toShortString());
		}
		atTable(n, "sonar", 6000, D_TABLE);
		openBlock(D_TABLE);
		cue("P35");
		tableCraftBy(by(0.2), 3, new String[] {" g ", "srs", " s "}, keys('g', item("minecraft:glass_pane"), 's', item("wildcatter:steel_ingot"), 'r', item("minecraft:note_block")), 1,
				"sonar tool");
		closeScreen();
		reach(HOLE);
		hold(item("wildcatter:sonar_tool"));
		useOn(HOLE, Direction.UP);
		mark("sonar: " + overlay());
		context.waitTicks(dev.wildcatter.Tuning.SONAR_TICKS + 40);
		mark("sonar done: " + overlay() + " | " + reading(HOLE));
		settle();
		cue("P36");
		at(0.1);
		digInReach(HOLE);
		collect();
		wellheadWest("wildcatter:storage_wellhead");
		mark("storage wellhead: " + reading(HOLE));
		settle();
		stopFilm();
	}

	/** P37-P39: the compressor crafted and set on the step-down's cable, started across the line, debrining (8x) to CAVERN DRY. */
	private void debrine(int n) {
		deliveryOff();
		give("wildcatter:steel_ingot", 4, "made off camera");
		give("wildcatter:gas_line", 8, "made off camera");
		give("minecraft:piston", 2, "made off camera");
		give("minecraft:copper_block", 1, "made off camera");
		give("minecraft:iron_block", 1, "made off camera");
		atTable(n, "compressor", 6000, D_TABLE);
		openBlock(D_TABLE);
		cue("P37");
		tableCraftBy(by(0.3), 3, new String[] {"sps", "xmx", "sis"}, keys('s', item("wildcatter:steel_ingot"), 'p', item("wildcatter:gas_line"), 'x', Items.PISTON,
				'm', item("minecraft:copper_block"), 'i', Items.IRON_BLOCK), 1, "storage compressor");
		closeScreen();
		placeAs("wildcatter:storage_compressor", D_COMP, Direction.SOUTH);
		lay("wildcatter:gas_line", D_DEBRINE);
		settle();
		cue("P38");
		reach(HOLE);
		emptyHand();
		for (int i = 0; i < 3 && !reading(HOLE).contains("INJECT"); i++) {
			useOn(HOLE, Direction.UP);
			context.waitTicks(10);
		}
		mark("wellhead: " + overlay());
		context.waitTicks(80);
		meter(D_COMP);
		groundArea(D(-2, 1, 6), D(4, 1, 13), "the compressor");
		mark("compressor: " + reading(D_COMP) + " | step-down " + reading(D_XFMR) + " | gt " + reading(C_GT));
		settle();
		cue("P39");
		if (!state(HOLE).is(block("wildcatter:storage_wellhead"))) {
			throw new IllegalStateException("no storage wellhead on the hole: " + state(HOLE));
		}
		for (int i = 0; i < 80000 && !questDone("storage_cavern"); i += 20) {
			context.waitTicks(20);
			if (i == 600 && reading(D_COMP).contains("NO POWER")) {
				throw new IllegalStateException("the compressor has no power: " + reading(D_COMP) + " | step-down " + reading(D_XFMR));
			}
			if (i % 2000 == 0) {
				plantCare();
			}
			if (i % 4000 == 0) {
				mark("debrining: " + reading(HOLE) + " | " + reading(D_COMP) + " | delivery " + reading(delivery()) + " | receipt " + reading(RECEIPT));
			}
		}
		meter(HOLE);
		mark("dry: " + reading(HOLE) + " | quests " + questsDone());
		settle();
		stopFilm();
		if (!questDone("storage_cavern")) {
			throw new IllegalStateException("the cavern did not go dry: " + reading(HOLE) + " | " + reading(D_COMP));
		}
	}

	/** P40, and the cold open (P01): the cycle running, the steam plant beside it, flown over. */
	private void views(int n) {
		spectator();
		server.runCommand("time set 12500");
		droneAt(n, "view", C_HRSG, cam(-30.0, 28.0, 20.0, 0.0, 4.0, 0.0), cam(-60.0, 40.0, -30.0, 0.0, 0.0, -20.0), "P40");
		server.runCommand("time set 1500");
		droneAt(n, "hook", C_GT, cam(-14.0, 6.0, 10.0, 0.0, 3.0, 4.0), cam(-10.0, 8.0, -6.0, 0.0, 3.0, 6.0), "P01");
		survival();
	}

	private void finish(int n) {
		book(n, "end_book", "storage_cavern", "P41", T7);
	}

	// ---- P02-P03: where episode 6 left off ----------------------------------------------------------------------------------------------

	private void well6(int n) {
		spectator();
		server.runCommand("time set 23500");
		droneAt(n, "title", GEN, cam(-60.0, 40.0, -40.0, 20.0, 0.0, 30.0), cam(-20.0, 30.0, -50.0, 20.0, 0.0, 30.0), "P02");
		server.runCommand("time set 2000");
		droneAt(n, "well6", GEN, cam(-14.0, 18.0, -12.0, 20.0, 0.0, 30.0), cam(10.0, 22.0, -16.0, 30.0, 0.0, 40.0), "P03");
		survival();
	}

	// ---- P11: episode five's GSU back, on a branch of the steam plant's feeder cable; its distribution side to the yard ---------------

	/** Where episode five's GSU goes back (facing west: its throat east, its bushings west), and the feeder cable's branch to its throat. */
	static final BlockPos GSU7 = new BlockPos(-458, S, 962);
	static final List<BlockPos> MV_TO_GSU = path(new BlockPos(-457, 67, 968), new BlockPos(-457, 67, 962), new BlockPos(-457, S, 962));   // to its throat, east of the main
	/** The distribution cable from the GSU's bushings to the yard's feeder breaker (laid off camera but for its ends). */
	static List<BlockPos> distRun() {
		BlockPos from = GSU7.offset(-2, 2, 0), out = DIST_OUT.get(DIST_OUT.size() - 1);   // west of its bushings' cell
		return path(from, from.offset(-1, 0, 0), new BlockPos(from.getX() - 1, 67, from.getZ()), new BlockPos(from.getX() - 1, 67, 958), new BlockPos(out.getX(), 67, 958),
				new BlockPos(out.getX(), 67, out.getZ()), new BlockPos(out.getX(), out.getY(), out.getZ()));
	}

	private void gsu5(int n) {
		levelSite(-462, 959, -455, 966, G, 1);
		if (carried("wildcatter:gsu_transformer") == 0) {
			give("wildcatter:gsu_transformer", 1, "episode five's GSU, from the chest");
		}
		give("wildcatter:cable_mv", 16, "made off camera");
		give("wildcatter:cable_dist", 8, "made off camera");
		standAt(feet(GSU7.getX() + 4, GSU7.getZ() - 3), Vec3.atCenterOf(GSU7));
		context.waitTicks(wanted(n, "gsu5") ? 60 : 3);
		startFilm(n, "gsu5");
		cue("P11");
		placeAs("wildcatter:gsu_transformer", GSU7, Direction.WEST);
		lay("wildcatter:cable_mv", MV_TO_GSU);
		List<BlockPos> run = distRun();
		lay("wildcatter:cable_dist", run.subList(0, 3));
		layOff("wildcatter:cable_dist", run, "the distribution cable to the yard, about " + run.size() + " m");
		at(0.8);
		meter(GSU7);
		settle();
		stopFilm();
		groundArea(GSU7.offset(-3, 0, -3), GSU7.offset(3, 0, 3), "episode five's GSU");
		log("the steam plant feeds the yard: GSU " + reading(GSU7) + " | yard " + reading(Y_XFMR) + " | feeder " + reading(FEEDER) + " | plant " + reading(GEN));
	}

	/** Episode 6's leftovers and what the ground gives up put away off camera, so the pocket has room (logged). */
	private void tidy() {
		stashJunk(Items.BUCKET, item("wildcatter:pole_transformer_mv"), item("wildcatter:mv_wire_hot"), Items.REDSTONE, item("wildcatter:busway_industrial"),
				item("wildcatter:casing_joint"), item("wildcatter:barite_bag"), item("wildcatter:quicklime_bag"), Items.CLAY_BALL, Items.DIAMOND, Items.EMERALD,
				item("minecraft:leaf_litter"), item("wildcatter:barite_mill"), item("wildcatter:empty_bulk_bag"), Items.DIRT, Items.GRAVEL, Items.SAND, Items.FLINT,
				item("minecraft:bush"), item("minecraft:firefly_bush"), Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, Items.DANDELION, Items.POPPY,
				item("wildcatter:ground_rod"));
	}

	/**
	 * The disposal well's hole: a disposal wellhead goes on the casing of a dry hole. The small rig drilled it off camera beside the dome
	 * (labelled), where no field lies under it; its casing is set as the rig leaves it.
	 */
	private void disposalHoleOff() {
		levelSite(DISPOSAL.getX() - 2, Math.min(DZ, DISPOSAL.getZ()) - 2, DX - 1, Math.max(DZ, DISPOSAL.getZ()) + 2, DG, 2);
		String r = server.computeOnServer(srv -> {
			var level = srv.overworld();
			var field = dev.wildcatter.well.ReservoirData.field(level, DISPOSAL.getX(), DISPOSAL.getZ());
			var dome = dev.wildcatter.well.ReservoirData.dome(level, DISPOSAL.getX(), DISPOSAL.getZ());
			int depth = dev.wildcatter.Tuning.SMALL_RIG_MAX_DEPTH;
			for (int d = 1; d <= depth; d++) {
				BlockPos q = DISPOSAL.below(d);
				if (level.getBlockState(q).getDestroySpeed(level, q) < 0) {
					break;
				}
				level.setBlock(q, WildcatterBlocks.CASING.defaultBlockState(), 3);
			}
			return "field " + (field == null ? "none" : field.kind() + " at y " + field.topY()) + ", over the dome's middle "
					+ (dome != null && dome.overMiddle(DISPOSAL.getX(), DISPOSAL.getZ()));
		});
		log("off camera: the disposal well's hole drilled with the small rig at " + DISPOSAL.toShortString() + ", " + dev.wildcatter.Tuning.SMALL_RIG_MAX_DEPTH
				+ " m, cased (" + r + ")" + (r.startsWith("field none") ? "" : " WARNING: a field under it"));
	}

	/**
	 * Ground rods driven off camera (labelled; episode 5 drove its own on camera): one against every part in the box whose readout says
	 * UNGROUNDED, in a free cell beside it on firm ground, off the runs still to be laid.
	 */
	private void groundArea(BlockPos a, BlockPos b, String where) {
		java.util.Set<BlockPos> keep = new java.util.HashSet<>();
		for (List<BlockPos> run : List.of(D_BRINE, D_INJECT, D_LV_RIG, D_DEBRINE, D_GAS_IN, deliveryPipe(), receiptPipe(), List.of(HOLE, DISPOSAL, D_WATER, D_PUMP, D_PIPE, D_TURB, D_FIRE, D_BOIL, D_COMP,
				D_COMP.south(), D_COMP.east(), D_COMP.west(), INJ, D_TABLE), DIST_OUT, MV_STATION, MV_UNIT, LV_FANS, LV_PUMP, BUS_ST, BUS_UAT, HV_YARD)) {
			keep.addAll(run);
		}
		String done = server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			java.util.Set<net.minecraft.world.level.block.entity.BlockEntity> seen = new java.util.HashSet<>();
			StringBuilder out = new StringBuilder();
			for (BlockPos p : BlockPos.betweenClosed(a, b)) {
				var be = dev.wildcatter.multiblock.BigParts.entity(level, p);
				if (be == null || seen.contains(be) || !(be instanceof Inspectable i) || !i.inspect().getString().contains("UNGROUNDED")) {
					continue;
				}
				seen.add(be);
				BlockPos rod = null;
				for (BlockPos q : BlockPos.betweenClosed(be.getBlockPos().offset(-6, 0, -6), be.getBlockPos().offset(6, 0, 6))) {
					if (dev.wildcatter.multiblock.BigParts.entity(level, q) != be) {
						continue;
					}
					for (Direction d : Direction.Plane.HORIZONTAL) {
						BlockPos c = q.relative(d);
						if (level.getBlockState(c).isAir() && level.getBlockState(c.below()).isFaceSturdy(level, c.below(), Direction.UP) && !keep.contains(c)) {
							rod = c.immutable();
							break;
						}
					}
					if (rod != null) {
						break;
					}
				}
				if (rod != null) {
					level.setBlock(rod, WildcatterBlocks.GROUND_ROD.defaultBlockState(), 3);
					out.append(BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).getPath()).append(" at ").append(rod.toShortString()).append("; ");
				} else {
					out.append("NO ROOM by ").append(be.getBlockPos().toShortString()).append("; ");
				}
			}
			dev.wildcatter.circuit.CircuitManager.markDirty(level);
			return out.toString();
		});
		log("off camera: ground rods driven (" + where + "): " + done);
	}

	/** The disposal well's column: the nearest to the west of the hole with no field under it and off the dome's middle (a dry hole). */
	private void disposalColumn() {
		int[] at = server.computeOnServer(srv -> {
			var level = srv.overworld();
			for (int r = 7; r <= 40; r++) {
				for (int dz = 0; dz <= r; dz++) {
					for (int sz : new int[] {1, -1}) {
						int x = DX - r, z = DZ + sz * dz;
						var dome = dev.wildcatter.well.ReservoirData.dome(level, x, z);
						boolean station = x >= DX - 16 && x <= DX - 2 && z >= DZ + 7 && z <= DZ + 18;   // the delivery station's ground
						if (!station && dev.wildcatter.well.ReservoirData.field(level, x, z) == null && (dome == null || !dome.overMiddle(x, z))) {
							return new int[] {x, z};
						}
					}
				}
			}
			return null;
		});
		if (at == null) {
			log("WARNING: no dry column for the disposal well within 40 m west of the hole");
			return;
		}
		DISPOSAL = new BlockPos(at[0], DG + 1, at[1]);
		D_BRINE = path(D(-1, 1, 0), new BlockPos(at[0] + 1, DG + 1, DZ), new BlockPos(at[0] + 1, DG + 1, at[1]));
		log("the disposal well's column: " + DISPOSAL.toShortString() + " (no field under it), " + D_BRINE.size() + " m of pipe from the brine wellhead");
	}

	/** A wellhead on the hole facing west (its brine side onto the disposal pipe): it faces whoever sets it, so it is set from the west. */
	private void wellheadWest(String id) {
		placeLooking(id, HOLE, Direction.EAST);
		BlockState st = state(HOLE);
		if (st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)
				&& st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) != Direction.WEST) {
			log("WARNING: " + id + " faces " + st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) + ", wanted WEST");
		}
	}

	private static String cut(String s) {
		return s.length() > 260 ? s.substring(0, 260) : s;
	}
	private String fieldLeft(BlockPos at) {
		return server.computeOnServer(srv -> {
			var level = srv.overworld();
			var field = dev.wildcatter.well.ReservoirData.field(level, at.getX(), at.getZ());
			if (field == null) {
				return "no field";
			}
			var data = dev.wildcatter.well.ReservoirData.get(level);
			return String.format(Locale.ROOT, "%s %d of %d units left (%.0f %%), pressure %.2f", field.kind(), data.remaining(field), field.units(),
					100.0 * data.remaining(field) / field.units(), data.pressure(field));
		});
	}

	// ---- the sales gas line (Tim, 2026-12-01): pipeline gas to the dome through the transmission line, the stations built off camera ----

	/** The receipt station at the site, south of the turbine's fuel line (its building's main cell; facing north). */
	static final BlockPos RECEIPT = new BlockPos(-432, 64, 1039);

	/** The receipt station's inlet pipe: down off the fuel line onto the north face of its filter separator's front cells. */
	static List<BlockPos> receiptPipe() {
		BlockPos filter = RECEIPT.offset(4, 0, 0);
		return path(new BlockPos(filter.getX(), 65, GAS_Z + 1), new BlockPos(filter.getX(), 64, GAS_Z + 1), filter.north());
	}

	static BlockPos delivery() {
		return D(-9, 1, 9);
	}

	static List<BlockPos> deliveryPipe() {
		return path(D(-4, 1, 14), D(0, 1, 14), D(0, 1, 13));
	}

	private void station(BlockPos main, boolean receipt) {
		bigOff(WildcatterBlocks.METER_BUILDING, main, Direction.NORTH, "the meter building, made off camera");
		bigOff(WildcatterBlocks.ULTRASONIC_METER_RUN, main.offset(3, 0, 0), Direction.NORTH, "the ultrasonic meter run, made off camera");
		bigOff(receipt ? WildcatterBlocks.FILTER_SEPARATOR : WildcatterBlocks.REGULATOR_SKID, main.offset(4, 0, 0), Direction.NORTH,
				receipt ? "the filter separator, made off camera" : "the regulator skid, made off camera");
		bigOff(WildcatterBlocks.PIPELINE_TAP, main.offset(4, 0, 7), Direction.NORTH, "the pipeline tap, made off camera");
		if (!receipt) {
			server.computeOnServer(srv -> {
				if (srv.overworld().getBlockEntity(main) instanceof dev.wildcatter.block.MeterBuildingBlockEntity m) {
					m.setMode(dev.wildcatter.block.MeterBuildingBlockEntity.Mode.DELIVERY);
				}
				return null;
			});
		}
	}

	/**
	 * Pipeline gas to the dome on the transmission line (docs/multiblocks/sales-gas.md): a receipt meter station on the turbine's fuel line
	 * at the site puts the gas plant's spare gas in, a delivery station at the dome takes it out to the storage compressor. Built off camera
	 * (labelled). Their meter buildings run on the RTU's battery (8 game hours, more than the episode needs from here): neither site has a
	 * residential supply.
	 */
	private void salesLineOff() {
		levelSite(RECEIPT.getX() - 6, RECEIPT.getZ() - 1, RECEIPT.getX() + 6, RECEIPT.getZ() + 8, G, 1);
		station(RECEIPT, true);
		receiptPower();
		layOff("wildcatter:gas_line", receiptPipe(), "the receipt station's inlet off the turbine's fuel line");
		// the delivery station goes in just before the compressor (deliveryOff), on its RTU's battery: see there
		server.computeOnServer(srv -> {
			dev.wildcatter.circuit.CircuitManager.markDirty(srv.overworld());
			return null;
		});
		context.waitTicks(80);
		log("the receipt station's 120 V: its pole unit " + reading(RECEIPT.west(3)));
		log("the sales line: receipt " + reading(RECEIPT) + " | delivery " + reading(delivery()) + " | gt " + reading(C_GT));
	}

	/**
	 * The receipt station's 120 V (its meter building's box, the west face of its main cell): distribution cable off the yard's feeder
	 * cable, west of the site and south to a 25 kVA pole transformer on a pole, low-voltage cable to the box (as the sales_gas scenes).
	 * Without it the RTU's battery runs out in its 8 game hours and the station shuts in (METER FAILED). Off camera.
	 */
	private void receiptPower() {
		int z = RECEIPT.getZ(), y = S;
		BlockPos xf = new BlockPos(RECEIPT.getX() - 3, y, z);
		List<BlockPos> dist = path(new BlockPos(OX - 4, y, OZ - 50), new BlockPos(xf.getX() - 2, y, OZ - 50), new BlockPos(xf.getX() - 2, y, z));
		layOff("wildcatter:cable_dist", dist, "distribution cable off the yard's feeder cable to the receipt station's pole transformer");
		server.runCommand("setblock " + (xf.getX() - 1) + " " + y + " " + z + " wildcatter:dist_wire_hot");
		server.runCommand("setblock " + xf.getX() + " " + y + " " + (z - 1) + " wildcatter:pole");
		server.runCommand("setblock " + xf.getX() + " " + y + " " + z + " wildcatter:pole_transformer[facing=west]");
		layOff("wildcatter:cable_lv", List.of(xf.east(), xf.east(2)), "120/240 V to the receipt station's meter building");
		sizeCables(List.of(xf.east(), xf.east(2)), dev.wildcatter.energy.ConductorSize.AWG_10);
	}

	/**
	 * The delivery station at the dome, built off camera just before the storage compressor, on its RTU's battery (8 game hours: 8,000
	 * ticks, more than the debrining takes). The dome has no 120 V with a neutral to give it: its step-down is delta on the 4.16 kV side, and
	 * the unit substation and a dry-type off it are wye-wye, so a line-to-neutral load there draws nothing (dry runs 15-17; NeoForge probes
	 * on a grounded source draw 20.7 A). Logged for Tim as a weak spot.
	 */
	private void deliveryOff() {
		station(delivery(), false);
		layOff("wildcatter:gas_line", deliveryPipe(), "the delivery station's outlet to the storage compressor's inlet");
		context.waitTicks(20);
		log("the delivery station (on its RTU's battery): " + reading(delivery()));
	}


	// ==== episode 8: Acid, salt and coke ================================================================================================
	// The chemical works east of episode 7's site (clear of its yard, combined cycle and H-frame line), each plant laid as its proof
	// scene lays it (ChemicalScenes, AmmoniaPlantScenes, the client acidPlant and cokeOvens), the parts placed by the player through the
	// client, the long utility runs (medium voltage, 480 V, pipeline gas, the acid line) laid off camera and logged. Dry run 1 is on
	// episode 6's end world (episode 7's not ready): the works' medium voltage comes from episode 6's rig feeder there.

	static final int[] WORKS = works();
	static final int WX = WORKS[0], WZ = WORKS[1], WG = WORKS[2];

	private static int[] works() {
		String w = System.getenv("BFS08_WORKS");   // "x,z,groundTop" for working runs (the survey picks the site)
		if (w != null && !w.isBlank()) {
			String[] a = w.split(",");
			return new int[] {Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim())};
		}
		return new int[] {-460, 1070, 65};   // south of episode 6's pad and episode 7's site: low ground (bfs07_scout, bfs08-dry1's survey)
	}

	/** A cell of the works: rx east, rz south of its north-west corner; ry 1 is the cell the parts stand in (ground top at ry 0). */
	static BlockPos K(int rx, int ry, int rz) {
		return new BlockPos(WX + rx, WG + ry, WZ + rz);
	}

	static List<BlockPos> kp(int[]... corners) {
		BlockPos[] c = new BlockPos[corners.length];
		for (int i = 0; i < corners.length; i++) {
			c[i] = K(corners[i][0], corners[i][1], corners[i][2]);
		}
		return path(c);
	}

	/** The ammonia plant and the bentonite dryer, laid in the proof's numbers and moved into the works' second row (z + 45, x - 70). */
	static BlockPos KN(int rx, int ry, int rz) {
		return K(rx - 70, ry, rz < 0 ? rz : rz + 45);
	}

	/** Chlor-alkali, laid in the proof's numbers and moved into the works' second row (z + 45, x - 75). */
	static BlockPos KK(int rx, int ry, int rz) {
		return K(rx - 75, ry, rz < 0 ? rz : rz + 45);
	}

	static List<BlockPos> kpN(int[]... c) {
		BlockPos[] b = new BlockPos[c.length];
		for (int i = 0; i < c.length; i++) {
			b[i] = KN(c[i][0], c[i][1], c[i][2]);
		}
		return path(b);
	}

	static List<BlockPos> kpK(int[]... c) {
		BlockPos[] b = new BlockPos[c.length];
		for (int i = 0; i < c.length; i++) {
			b[i] = KK(c[i][0], c[i][1], c[i][2]);
		}
		return path(b);
	}

	static final BlockPos T8 = K(-2, 1, -8);   // north of the delivery station (dry 14: at K(-4, 1, -2) it was the regulator skid's cell, and ensureTable8 replaced the skid with a table)
	static final int R480 = 24, RMV = 26, RGAS = 28;
	/** The rack heights: medium voltage at ry 6, distribution at ry 7, 480 V at ry 8 (over the parts at the ground, short drops). */
	static final int RMV8 = 6, RDIST8 = 7, RLV8 = 8;   // the overhead heights of the 480 V main, the medium-voltage main and the gas header

	// the acid plant, every part facing west (the client acidPlant, its z at the works' rz 12)
	static final BlockPos A_TOWER = K(0, 1, 12), A_BLOWER = K(3, 1, 12), A_FURNACE = K(8, 1, 12), A_BOILER = K(18, 1, 12), A_MELTER = K(18, 1, 9), A_CONV = K(27, 1, 12),
			A_INTERPASS = K(32, 1, 12), A_ABSORBER = K(27, 1, 7), A_TANK = K(31, 1, 6), A_HOPPER = K(19, 4, 6), A_PUMP_B = K(22, 1, 13), A_PUMP_A = K(28, 1, 4);
	static final List<BlockPos> A_MOLTEN = join(kp(new int[] {26, 1, 7}, new int[] {26, 4, 7}, new int[] {8, 4, 7}, new int[] {8, 4, 9}, new int[] {8, 1, 9}));
	static final List<BlockPos> A_BURNER = kp(new int[] {26, 1, 11});
	static final List<BlockPos> A_ACID = kp(new int[] {30, 1, 6});
	static final List<BlockPos> A_STARTGAS = kp(new int[] {25, 1, 5}, new int[] {17, 1, 5});
	static final List<BlockPos> A_BLOWER_MV = mvDrop(K(3, 1, 13));

	// the coke ovens (the client cokeOvens, its x 0 at the works' rx 55)
	static final BlockPos C_BATTERY = K(55, 1, 4), C_TOWER = K(58, 1, 0), C_PUSHER = K(51, 1, 5), C_QUENCH = K(69, 1, 13), C_PLANT = K(57, 1, 22), C_FLARE = K(59, 1, 31),
			C_TAR = K(63, 1, 29), C_HOPPER = K(59, 13, 1), C_PUMP = K(67, 1, 14);
	static final List<BlockPos> C_RAW = kp(new int[] {58, 1, 20}, new int[] {58, 1, 21});
	static final List<BlockPos> C_COG = kp(new int[] {59, 1, 30});
	static final List<BlockPos> C_TARLINE = kp(new int[] {62, 1, 28}, new int[] {63, 1, 28});
	static final List<BlockPos> C_EXH_MV = kp(new int[] {39, RMV8, -10}, new int[] {48, RMV8, -10}, new int[] {48, RMV8, 22}, new int[] {56, RMV8, 22}, new int[] {56, 1, 22});

	// the ammonia plant (AmmoniaPlantScenes.ammoniaLoop, its (x, z) at the works' (x + 80, z + 12))
	static final BlockPos N_REFORMER = KN(93, 1, 12), N_N2 = KN(93, 1, 19), N_COMP = KN(88, 1, 18), N_CONV = KN(88, 1, 23), N_BULLET = KN(88, 1, 27), N_PUMP = KN(96, 1, 14);
	static final List<BlockPos> N_GAS = kpN(new int[] {96, 1, 12});
	static final List<BlockPos> N_H2 = kpN(new int[] {94, 1, 16}, new int[] {94, 1, 17}, new int[] {91, 1, 17}, new int[] {91, 1, 18});
	static final List<BlockPos> N_N2LINE = kpN(new int[] {93, 1, 22}, new int[] {91, 1, 22});
	static final List<BlockPos> N_NH3 = kpN(new int[] {89, 1, 26});
	static final List<BlockPos> N_SPINE = join(kp(new int[] {46, RLV8, 44}, new int[] {17, RLV8, 44}, new int[] {17, 1, 44}, new int[] {17, 1, 45}), kpN(new int[] {87, 1, 1}, new int[] {87, 1, 23}),
			kpN(new int[] {88, 1, 11}, new int[] {92, 1, 11}, new int[] {92, 1, 16}), kpN(new int[] {92, 2, 16}, new int[] {92, 2, 18}), kpN(new int[] {92, 1, 18}, new int[] {92, 1, 19}));

	// chlor-alkali (ChemicalScenes.chlorAlkali, its (x, z) at the works' (x + 115, z + 4)); the rectifier stands clear of the room, east of
	// it, on DC bus: + at ry 3 over - at ry 1 from its east face (its (2, y, 2)) round to the room's terminals (east face, its z 8)
	static final BlockPos K_TREAT = KK(115, 1, 4), K_SAT = KK(111, 1, 4), K_ROOM = KK(119, 1, 4), K_RECT = KK(126, 1, 8), K_TRAIN = KK(115, 1, 22), K_FILLER = KK(115, 1, 32),
			K_CAUSTIC = KK(123, 1, 21), K_PUMP = KK(112, 1, 8);
	static List<BlockPos> busRun(int ry) {
		return kpK(new int[] {129, ry, 10}, new int[] {129, ry, 12}, new int[] {125, ry, 12});
	}
	/** Where the player stands for the bus-bar steps: south of the bus run, in reach of every bar, the rectifier's south cells and the
	 *  room's east side (dry 8: walks among the bars and the feed's cables found no route). */
	static final BlockPos K_BUS_STAND = K(52, 1, 58), K_ROOM_EAST = K(49, 1, 57);

	/** The bar in the - run that is the 4 kA one at first (the mistake). */
	static final BlockPos K_WEAK = KK(127, 1, 12);
	static final List<BlockPos> K_CL2 = kpK(new int[] {119, 1, 20}, new int[] {119, 1, 21}, new int[] {118, 1, 21});
	static final List<BlockPos> K_NAOH = kpK(new int[] {123, 1, 20});
	static final List<BlockPos> K_TRAIN_MV = mvDrop(KK(114, 1, 22));
	static final List<BlockPos> K_DIST = kpK(new int[] {125, 1, 8}, new int[] {125, 1, 6}, new int[] {131, 1, 6});   // a stub: the distribution feed comes with episode 7's yard
	/** The acid line: the acid plant's tank east and south, along rz 40, to the chlorine train's east side and north along it to its acid
	 *  inlet, the east face of its second row (ChlorineTrainBlockEntity: at[0] 3, at[2] 1; the Mac 2026-12-05 ended it at the back, NO ACID). */
	static final List<BlockPos> ACID_LINE = kp(new int[] {35, 1, 5}, new int[] {35, 1, 45}, new int[] {60, 1, 45}, new int[] {60, 1, 74}, new int[] {44, 1, 74},
			new int[] {44, 1, 68});

	/** The works' unit substation (facing north: medium voltage in west of its main cell, 480 V out east of its front east cell). */
	static final BlockPos US8 = K(40, 1, -8);

	/** Sets a run off camera (logged) without breaking anything in its way: a cell held by something else is left and listed. */
	private void layOff8(String id, List<BlockPos> cells, String why) {
		List<String> blocked = server.computeOnServer(srv -> {
			var level = srv.overworld();
			Block b = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
			List<String> held = new ArrayList<>();
			for (BlockPos q : cells) {
				BlockState st = level.getBlockState(q);
				if (st.is(b)) {
					continue;
				}
				// a 480 V drop's first cell is the rack, now the busway main, which joins cable_industrial by its port (not a block in the way)
				if (id.equals("wildcatter:cable_industrial") && BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().equals("busway_industrial")) {
					continue;
				}
				boolean ground = st.is(BlockTags.DIRT) || st.is(Blocks.GRASS_BLOCK) || st.is(BlockTags.MINEABLE_WITH_SHOVEL) || st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(Blocks.STONE);
				if (!st.isAir() && !st.canBeReplaced() && st.getFluidState().isEmpty() && !ground) {
					held.add(q.toShortString() + " " + BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath());
					continue;
				}
				level.setBlock(q, b.defaultBlockState(), 3);
			}
			return held;
		});
		log("off camera: " + cells.size() + " " + id + " laid (" + why + ")" + (blocked.isEmpty() ? "" : "; WARNING held by other blocks: " + blocked));
	}

	/** A process water pump over its own water (a pit poured off camera) at {@code pump}, its 480 V dropped onto its top. */
	private void pumpOff(BlockPos pump, String why) {
		BlockPos box = pumpSet(pump, Direction.NORTH);
		layOff8("wildcatter:pipe", List.of(pump.above()), "the pump's discharge, on its top against " + why);
		layOff8("wildcatter:cable_industrial", drop(box), "480 V to " + why + "'s pump's terminal box (its right side)");
		log("off camera: a process water pump at " + pump.toShortString() + " over water (" + why + ")");
	}

	/** A process water pump standing in its water, facing {@code facing}: real ports only (docs/ports.md), the discharge on its top and the
	 *  terminal box on its right. Returns the cell its cable lands in (the box's side). */
	private BlockPos pumpSet(BlockPos pump, Direction facing) {
		set(pump.below(), Blocks.WATER.defaultBlockState());
		set(pump, block("wildcatter:process_water_pump").defaultBlockState().setValue(dev.wildcatter.block.PumpBlock.FACING, facing));
		return pump.relative(facing.getClockWise());
	}

	private void setup8() {
		server.computeOnServer(srv -> {
			dev.wildcatter.Rules.set(dev.wildcatter.Rules.Rule.SALT_DOME_GRID_192, true);
			return null;
		});
		server.runCommand("effect give @p minecraft:slow_falling infinite 0 true");
		server.runCommand("forceload add " + (WX - 12) + " " + (WZ - 16) + " " + (WX + 84) + " " + (WZ + 100));
		fuelPlant = true;
		survival();
		groundMap();
		levelSite(WX - 8, WZ - 12, WX + 80, WZ + 96, WG, 4);
		standAt(K(-2, 1, -4), Vec3.atCenterOf(K(20, 1, 10)));
		context.waitTicks(80);
		if (!state(T8).is(Blocks.CRAFTING_TABLE)) {
			set(T8, Blocks.CRAFTING_TABLE.defaultBlockState());
			log("off camera: a crafting table at the works " + T8.toShortString());
		}
		putAway8();
		rigDown6();
		fraschDomeSalt();
		gasChainLoaded("after setup");
		log("episode 8 starts: quests " + questsDone() + "; pocket " + inventory());
		log("the grid episode 7 left: gas turbine " + cut(reading(C_GT)) + " | steam plant " + cut(reading(GEN)) + " | gas plant " + cut(reading(COMP)) + " | gas field "
				+ fieldLeft(new BlockPos(-478, 64, 980)) + " | separator " + cut(reading(new BlockPos(-477, 64, 980))) + " | receipt " + cut(reading(RECEIPT)));
		log("rules: fastProduction " + server.computeOnServer(srv -> dev.wildcatter.Rules.on(dev.wildcatter.Rules.Rule.FAST_PRODUCTION)) + ", time scale "
				+ server.computeOnServer(srv -> dev.wildcatter.TimeScale.scale()));
	}

	/** The world read for episode 8: the ground east of episode 7's site, the dome's caprock, the gas and power to hand. */
	// ---- the cell room's distribution feed: a 12.47 kV pole line from episode 7's yard (spans cost the solver nothing per metre) --------

	/** The line's poles (x, z): the first by the yard's feeder end, down the strip west of episode 7's site, across the works to the
	 *  rectifier (40 ft poles, spans under the 40 m a distribution span reaches). */
	static final int[][] DPOLES = {{-434, 999}, {-436, 1034}, {-436, 1068}, {WX + 44, WZ - 2}, {WX + 44, WZ + 30}, {WX + 54, WZ + 47}};   // down the corridor, clear of the acid plant's towers

	/** One 40 ft pole with its arm across the line (along x) and three pin insulators: A west, B on the pole top, C east. Returns the
	 *  insulators' height. */
	private int distPoleOff(int px, int pz) {
		int g = groundAt(px, pz);
		BlockPos foot = new BlockPos(px, g + 1, pz);
		for (int dy = 0; dy < 12; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				BlockPos q = foot.offset(dx, dy, 0);
				if (!state(q).isAir() && (state(q).is(BlockTags.LEAVES) || state(q).is(BlockTags.LOGS) || state(q).canBeReplaced())) {
					set(q, Blocks.AIR.defaultBlockState());
				}
			}
		}
		bigOff(WildcatterBlocks.WOOD_POLE_40, foot, Direction.NORTH, "a 40 ft pole of the cell room's distribution line");
		int top = g + 10;
		bigOff(WildcatterBlocks.CROSSARM_DIST, new BlockPos(px - 1, top, pz), Direction.NORTH, "its crossarm");
		String[] phase = {"a", "b", "c"};
		for (int k = 0; k < 3; k++) {
			BlockPos at = new BlockPos(px - 1 + k, top + 1, pz);
			String c = phase[k];
			String why = server.computeOnServer(srv -> {
				var ins = (dev.wildcatter.block.InsulatorBlock) WildcatterBlocks.INSULATOR_DIST;
				var mount = ins.mountAt(srv.overworld(), at);
				if (mount == null) {
					return "WARNING: nothing holds an insulator at " + at.toShortString();
				}
				srv.overworld().setBlock(at, ins.defaultBlockState().setValue(dev.wildcatter.block.InsulatorBlock.MOUNT, mount)
						.setValue(dev.wildcatter.block.CableBlock.CONDUCTOR, dev.wildcatter.circuit.Conductor.valueOf(c.toUpperCase())), 3);
				return "on " + mount;
			});
			log("off camera: a 12.47 kV pin insulator (" + c + ") at " + at.toShortString() + " " + why);
		}
		return top + 1;
	}

	/**
	 * The line's end at a pole: insulated 12.47 kV cable up the pole beside it, on the side away from the spans ({@code side} +1 or -1
	 * in z), and along the top past the three insulators, each of which takes its own phase from the cable it touches (as the
	 * distribution scenes' riser: "its A joins the pole-top insulator's A"); at the foot the cable goes round the pole to a landing cell
	 * two blocks east, which it returns for the caller's run. Dry 18 used bare risers from the arm down to a cable at the foot: the first
	 * pole's A and C were held off by grass and only B fed the line. The line's A and C still read B's voltage: the three pins on one
	 * crossarm stand in touching cells and the solver joins touching bare terminals of different phases (Network: exposed ports short),
	 * so the arm shorts its phases; fed on all three (the Mac, 2026-12-05) that is a dead short that burns the feed. A mod question,
	 * reported; this cable end does not change it.
	 */
	private BlockPos distRisersOff(int px, int pz, int top, int side) {
		int y0 = groundAt(px, pz) + 1, rz = pz + side;
		List<BlockPos> run = new ArrayList<>(path(new BlockPos(px + 2, y0, pz - side), new BlockPos(px + 2, y0, rz), new BlockPos(px, y0, rz), new BlockPos(px, top, rz)));
		run.add(new BlockPos(px - 1, top, rz));
		run.add(new BlockPos(px + 1, top, rz));
		layOff8("wildcatter:cable_dist", run, "insulated 12.47 kV cable up the pole at " + px + ", " + pz + " to its three insulators");
		log("off camera: the line's end at the pole " + px + ", " + pz + ": cable at the insulators " + reading(new BlockPos(px, top, rz)));
		return new BlockPos(px + 2, y0, pz - side);
	}

	private void distLineOff() {
		int[] tops = new int[DPOLES.length];
		for (int i = 0; i < DPOLES.length; i++) {
			tops[i] = distPoleOff(DPOLES[i][0], DPOLES[i][1]);
		}
		for (int i = 0; i + 1 < DPOLES.length; i++) {
			for (int k = 0; k < 3; k++) {
				BlockPos a = new BlockPos(DPOLES[i][0] - 1 + k, tops[i], DPOLES[i][1]), b = new BlockPos(DPOLES[i + 1][0] - 1 + k, tops[i + 1], DPOLES[i + 1][1]);
				String r = server.computeOnServer(srv -> dev.wildcatter.item.SpoolItem.connect(srv.overworld(), a, b, dev.wildcatter.energy.Voltage.DISTRIBUTION, false, 1024).toString());
				log("off camera: a 12.47 kV span " + a.toShortString() + " to " + b.toShortString() + ": " + r);
			}
		}
		// the yard's end: cable off the feeder cable's end (DIST_OUT, -427, 64, 1002) west to the first pole's foot
		int[] p0 = DPOLES[0];
		BlockPos in = distRisersOff(p0[0], p0[1], tops[0], -Integer.signum(DPOLES[1][1] - p0[1]));
		BlockPos end = DIST_OUT.get(DIST_OUT.size() - 1);
		layOff8("wildcatter:cable_dist", path(new BlockPos(end.getX(), end.getY(), end.getZ() - 1), new BlockPos(end.getX(), in.getY(), end.getZ() - 1),
				new BlockPos(in.getX(), in.getY(), end.getZ() - 1), in), "the yard's feeder cable to the line's first pole");
		// the works' end: down the last pole to cable onto the rectifier's feed (K_DIST)
		int[] pl = DPOLES[DPOLES.length - 1];
		BlockPos out = distRisersOff(pl[0], pl[1], tops[tops.length - 1], Integer.signum(pl[1] - DPOLES[DPOLES.length - 2][1]));
		BlockPos feed = K_DIST.get(1);
		layOff8("wildcatter:cable_dist", path(out, new BlockPos(out.getX(), out.getY(), feed.getZ() - 1), new BlockPos(feed.getX(), out.getY(), feed.getZ() - 1), feed),
				"the last pole's foot to the rectifier's feed");
		server.computeOnServer(srv -> {
			dev.wildcatter.circuit.CircuitManager.markDirty(srv.overworld());
			return null;
		});
		context.waitTicks(40);
		log("the cell room's line: first pole " + reading(new BlockPos(p0[0], tops[0], p0[1])) + " | last " + reading(new BlockPos(pl[0], tops[tops.length - 1], pl[1])));
		// episode 7's feeder cable must still be whole: a fault on this line burns cable cells back toward the yard (the Mac, 2026-12-05)
		List<String> gone = new ArrayList<>();
		for (BlockPos q : DIST_OUT) {
			if (!state(q).is(block("wildcatter:cable_dist"))) {
				gone.add(q.toShortString() + " " + state(q).getBlock());
			}
		}
		if (!gone.isEmpty()) {
			log("FAILED: episode 7's feeder cable cut after the cell room's line was built: " + gone);
			throw new IllegalStateException("episode 7's feeder cable cut: " + gone);
		}
	}

	/** Episode 6's land rig taken down off camera at the start (its well complete), with what fed only it: the rig feeder past episode 7's
	 *  branch to the GSU, the rig's unit substation and its 480 V runs, the barite mill and its bagger (the rig goes to the dome later). */
	private void rigDown6() {
		server.runCommand("forceload add " + (H.getX() - 16) + " " + (H.getZ() - 16) + " " + (H.getX() + 20) + " " + (H.getZ() + 22));
		context.waitTicks(40);
		log("off camera: episode 6's rig before it is taken down: " + cut(reading(SUB)));
		// the rig's own parts broken one by one (never a box cleared: dry 17's fill took the separator's gas line to the gas plant, which runs
		// through here at y 66, and starved episode 7's turbine); the well's casing stays
		List<BlockPos> parts = new ArrayList<>(List.of(MHOPPER.above(3), SUB, MAST, DRAWWORKS, TANKS, PUMP1, PUMP2, HOUSE, ACCUM, BOP, MANIFOLD, MGS, RFLARE, CPANEL,
				MHOPPER, RIG_TABLE, RPIPE, RPUMP, RTURB, RBOIL, RFIRE));
		parts.addAll(CHOKE_LINE);
		StringBuilder gone = new StringBuilder();
		for (BlockPos q : parts) {
			String was = BuiltInRegistries.BLOCK.getKey(state(q).getBlock()).getPath();
			if (!state(q).isAir()) {
				server.computeOnServer(srv -> srv.overworld().destroyBlock(q, false));
				gone.append(was).append(' ');
			}
		}
		log("off camera: episode 6's rig parts taken down: " + gone);
		List<BlockPos> feeder = new ArrayList<>();
		for (BlockPos q : MV_RUN) {
			if (q.getX() >= -456 || q.getZ() > 969) {
				feeder.add(q);
			}
		}
		layOff8Air(join(feeder, MV_BRANCH, LV_HOPPER, LV_MILL), "the rig's feeder past the GSU's branch, its unit substation's cables");
		for (BlockPos q : new BlockPos[] {U4, MILL, MILLBAG}) {
			server.computeOnServer(srv -> srv.overworld().destroyBlock(q, false));
		}
		log("CARD: episode 6's land rig taken down after its well, off camera; its cables taken up");
	}

	/** The Frasch dome's caprock checked (calcite and sulfur within 6 of its centre, y 15..26); if its chunks were first drawn with the
	 *  salt-dome rule off and it has none, its salt, caprock and sulfur drawn by the world-generation feature (episode 7's domeSalt). */
	private void fraschDomeSalt() {
		int reach = dev.wildcatter.Tuning.DOME_MAX_RADIUS + 12;
		server.runCommand("forceload add " + (FDX - reach) + " " + (FDZ - reach) + " " + (FDX + reach) + " " + (FDZ + reach));
		context.waitTicks(60);
		java.util.function.IntSupplier caprock = () -> server.computeOnServer(srv -> {
			int n = 0;
			for (BlockPos q : BlockPos.betweenClosed(FDX - 6, 15, FDZ - 6, FDX + 6, 26, FDZ + 6)) {
				var st = srv.overworld().getBlockState(q);
				n += st.is(Blocks.CALCITE) || BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().equals("sulfur_ore") ? 1 : 0;
			}
			return n;
		});
		int before = caprock.getAsInt();
		if (before > 0) {
			log("the Frasch dome's caprock is there: " + before + " calcite and sulfur blocks within 6 of (" + FDX + ", " + FDZ + ")");
			return;
		}
		int chunks = 0;
		for (int cx = (FDX - reach) >> 4; cx <= (FDX + reach) >> 4; cx++) {
			for (int cz = (FDZ - reach) >> 4; cz <= (FDZ + reach) >> 4; cz++) {
				server.runCommand("place feature wildcatter:salt_dome " + (cx * 16 + 8) + " 0 " + (cz * 16 + 8));
				chunks++;
			}
		}
		context.waitTicks(10);
		log("off camera: the Frasch dome's salt drawn by its world-generation feature in " + chunks + " chunks (none there: its chunks were first drawn"
				+ " with the salt-dome rule off); caprock now " + caprock.getAsInt() + " blocks");
	}

	/** The gas chain episode 7's turbine runs on: the wellhead, the separator, the two gas sets, the plant's compressor, the turbine. */
	static final BlockPos[] GAS_CHAIN = {new BlockPos(-478, 64, 980), new BlockPos(-477, 64, 981), new BlockPos(-472, 64, 973), new BlockPos(-457, 64, 1006),
			new BlockPos(-454, 64, 1008), new BlockPos(-424, 64, 1034)};
	static final String[] GAS_CHAIN_NAMES = {"wellhead", "separator", "gas set (well)", "gas set 2", "gas plant compressor", "gas turbine"};

	/** Episode 7's force-loads made sure of (x -500..-390, z 955..1070 and x -440..-380, z 990..1080: the gas chain and the combined cycle tick
	 *  together wherever the player goes), and each part of the chain's chunk checked. */
	private void gasChainLoaded(String when) {
		String before = forcedChain();
		server.runCommand("forceload add -500 955 -390 1070");
		server.runCommand("forceload add -440 990 -380 1080");
		context.waitTicks(20);
		log("force-loads " + when + ": the gas chain's chunks before " + before + " | after " + forcedChain() + " | chunks force-loaded in all "
				+ server.computeOnServer(srv -> srv.overworld().getForceLoadedChunks().size()));
	}

	private String forcedChain() {
		return server.computeOnServer(srv -> {
			var forced = srv.overworld().getForceLoadedChunks();
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < GAS_CHAIN.length; i++) {
				BlockPos q = GAS_CHAIN[i];
				b.append(GAS_CHAIN_NAMES[i]).append(forced.contains(((long) (q.getX() >> 4) & 0xFFFFFFFFL) | (((long) (q.getZ() >> 4) & 0xFFFFFFFFL) << 32)) ? " forced" : " NOT forced").append(", ");
			}
			return b.toString();
		});
	}

	@Kept private int chainLogs;

	/** The gas chain's readings (logged every third tend: every few game minutes in the waits). */
	private void gasChainLog() {
		if (chainLogs++ % 3 != 0) {
			return;
		}
		StringBuilder b = new StringBuilder("the gas chain:");
		for (int i = 0; i < GAS_CHAIN.length; i++) {
			b.append(" | ").append(GAS_CHAIN_NAMES[i]).append(' ').append(cut(reading(GAS_CHAIN[i])));
		}
		log(b.toString());
	}

	/** Episode 7's leftovers put away off camera in chests beside the works' table: the pocket keeps the book, the Field Manual, the
	 *  power meter, the seismograph and the pickaxe. */
	private void putAway8() {
		java.util.Set<Item> keep = java.util.Set.of(WildcatterItems.QUEST_BOOK, item("wildcatter:field_manual"), WildcatterItems.POWER_METER, item("wildcatter:seismograph"),
				Items.IRON_PICKAXE);
		String moved = server.computeOnServer(srv -> {
			var level = srv.overworld();
			var inv = sp(srv).getInventory();
			StringBuilder b = new StringBuilder();
			int chest = 0, slot = 27;
			net.minecraft.world.level.block.entity.ChestBlockEntity box = null;
			for (int i = 0; i < 36; i++) {
				ItemStack st = inv.getItem(i);
				if (st.isEmpty() || keep.contains(st.getItem())) {
					continue;
				}
				if (slot >= 27) {
					BlockPos at = T8.east(2 + chest++);
					level.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
					box = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(at);
					slot = 0;
				}
				box.setItem(slot++, st.copy());
				inv.setItem(i, ItemStack.EMPTY);
				b.append(st.getCount()).append(' ').append(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath()).append(", ");
			}
			return b.toString();
		});
		log("off camera: put away in chests beside the works' table: " + moved);
	}

	/** The ground round the works before it is levelled (logged). */
	private void groundMap() {
		StringBuilder map = new StringBuilder("survey8: ground (top block y, ~~ water), x -480..-360, z 1040..1180 every 4:");
		server.runCommand("forceload add -480 1040 -360 1180");
		context.waitTicks(60);
		for (int z = 1040; z <= 1180; z += 4) {
			map.append(String.format(Locale.ROOT, "%n  z %4d ", z));
			for (int x = -480; x <= -360; x += 4) {
				final int fx = x, fz = z;
				int[] top = server.computeOnServer(srv -> {
					var level = srv.overworld();
					int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz) - 1;
					return new int[] {h, level.getFluidState(new BlockPos(fx, h, fz)).isEmpty() ? 0 : 1};
				});
				map.append(top[1] == 1 ? "~~" : String.format(Locale.ROOT, "%02d", top[0] % 100)).append(' ');
			}
		}
		log(map.toString());
		// left force-loaded: a remove here took back episode 7's force-loads where the two overlapped
	}

	private void survey8() {
		// the electrical groups as episode 7 left them: the solver takes a group of at most Tuning.MAX_CIRCUIT_NODES
		dev.wildcatter.circuit.CircuitManager.largestNodes = 0;
		context.waitTicks(100);
		log("survey8: the largest circuit group is " + dev.wildcatter.circuit.CircuitManager.largestNodes + " nodes (the solver takes up to "
				+ dev.wildcatter.Tuning.MAX_CIRCUIT_NODES + ")");
		// the dome site as episode 7 left it: what stands above its ground, and each column's caprock (calcite or sulfur) and caves
		server.runCommand("forceload add " + (DOME_X - 26) + " " + (DOME_Z - 26) + " " + (DOME_X + 26) + " " + (DOME_Z + 26));
		context.waitTicks(80);
		String site = server.computeOnServer(srv -> {
			var level = srv.overworld();
			StringBuilder b = new StringBuilder();
			java.util.Map<String, Character> legend = new java.util.LinkedHashMap<>();
			for (int dz = -24; dz <= 24; dz++) {
				b.append(String.format(Locale.ROOT, "%n  dz %3d ", dz));
				for (int dx = -24; dx <= 24; dx++) {
					String top = ".";
					for (int y = DG + 14; y > DG; y--) {
						BlockPos q = new BlockPos(DOME_X + dx, y, DOME_Z + dz);
						var st = level.getBlockState(q);
						if (!st.isAir() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS) && !st.canBeReplaced()) {
							String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
							top = id;
							break;
						}
					}
					if (top.equals(".")) {
						b.append('.');
					} else {
						char c = legend.computeIfAbsent(top, k -> (char) ('A' + legend.size() % 26));
						b.append(c);
					}
				}
			}
			b.append("\n  legend: ").append(legend);
			return b.toString();
		});
		log("survey8: the dome site (x " + (DOME_X - 24) + ".." + (DOME_X + 24) + " west to east), what stands on its ground (. nothing):" + site);
		String cols = server.computeOnServer(srv -> {
			var level = srv.overworld();
			StringBuilder b = new StringBuilder();
			for (int dz = -8; dz <= 8; dz++) {
				b.append(String.format(Locale.ROOT, "%n  dz %3d ", dz));
				for (int dx = -8; dx <= 8; dx++) {
					int caprock = 0, sulfur = 0, caves = 0;
					for (int y = DG; y >= -10; y--) {
						String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(DOME_X + dx, y, DOME_Z + dz)).getBlock()).getPath();
						caprock += id.equals("calcite") || id.equals("sulfur_ore") ? 1 : 0;
						sulfur += id.equals("sulfur_ore") ? 1 : 0;
						caves += y < DG - 3 && (id.equals("air") || id.equals("cave_air") || id.equals("water")) ? 1 : 0;
					}
					b.append(caprock).append(sulfur).append(caves > 0 ? '~' : ' ').append(' ');
				}
			}
			return b.toString();
		});
		log("survey8: the dome's columns, dx -8..8 west to east: caprock blocks, sulfur blocks, ~ a cave above:" + cols);
		// the Frasch dome (Tim, 2026-12-02): its columns the same way, from its ground
		server.runCommand("forceload add " + (FDX - 10) + " " + (FDZ - 10) + " " + (FDX + 10) + " " + (FDZ + 10));
		context.waitTicks(80);
		String fcols = server.computeOnServer(srv -> {
			var level = srv.overworld();
			StringBuilder b = new StringBuilder();
			for (int dz = -8; dz <= 8; dz++) {
				b.append(String.format(Locale.ROOT, "%n  dz %3d ", dz));
				for (int dx = -8; dx <= 8; dx++) {
					int caprock = 0, sulfur = 0, caves = 0, top = 999;
					int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, FDX + dx, FDZ + dz) - 1;
					for (int y = ground; y >= -10; y--) {
						String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(FDX + dx, y, FDZ + dz)).getBlock()).getPath();
						boolean cap = id.equals("calcite") || id.equals("sulfur_ore");
						caprock += cap ? 1 : 0;
						top = cap && top == 999 ? y : top;
						sulfur += id.equals("sulfur_ore") ? 1 : 0;
						caves += y < ground - 3 && (id.equals("air") || id.equals("cave_air") || id.equals("water")) ? 1 : 0;
					}
					b.append(caprock).append(sulfur).append(caves > 0 ? '~' : ' ').append(' ');
				}
			}
			return b.toString();
		});
		log("survey8: the Frasch dome's columns round (" + FDX + ", " + FDZ + "), dx -8..8: caprock blocks, sulfur blocks, ~ a cave above:" + fcols);
		log("survey8: the Frasch hole's column at " + FH.toShortString() + ": caprock top y " + capTop() + ", ground " + groundAt(FH.getX(), FH.getZ()));
		// the dome's caprock: each layer's sulfur and calcite within 6 of the centre
		server.runCommand("forceload add " + (DOME_X - 8) + " " + (DOME_Z - 8) + " " + (DOME_X + 8) + " " + (DOME_Z + 8));
		context.waitTicks(80);
		String cap = server.computeOnServer(srv -> {
			var level = srv.overworld();
			StringBuilder b = new StringBuilder();
			for (int y = 12; y >= 0; y--) {
				int sulfur = 0, calcite = 0, salt = 0, casing = 0;
				for (int dx = -6; dx <= 6; dx++) {
					for (int dz = -6; dz <= 6; dz++) {
						String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(DOME_X + dx, y, DOME_Z + dz)).getBlock()).getPath();
						sulfur += id.equals("sulfur_ore") ? 1 : 0;
						calcite += id.equals("calcite") ? 1 : 0;
						salt += id.contains("halite") ? 1 : 0;
						casing += id.equals("casing") ? 1 : 0;
					}
				}
				b.append(String.format(Locale.ROOT, "%n  y %d: sulfur %d, calcite %d, halite %d, casing %d", y, sulfur, calcite, salt, casing));
			}
			return b.toString();
		});
		log("survey8: the dome's caprock round (" + DOME_X + ", " + DOME_Z + "):" + cap);
		log("survey8: steam plant " + cut(reading(GEN)) + " | gas set " + cut(reading(GAS4)) + " | rig " + cut(reading(SUB)) + " | rig unit sub " + cut(reading(U4)));
		// episode 7 (812b4a9b) took episode 6's flare down and ran its line on to the gas turbine's fuel nozzle: no flare at FLARE any more
		log("survey8: gas plant " + cut(reading(COMP)) + " | at the old flare's place " + cut(state(FLARE).getBlock().toString()) + " | stabilizer " + cut(reading(STAB))
				+ " | gas turbine " + cut(reading(C_GT)));
		int pipes = server.computeOnServer(srv -> dev.wildcatter.block.Plumbing.network(srv.overworld(), List.of(new BlockPos(-449, 66, 1031)), dev.wildcatter.block.PipeBlock.Kind.GAS).size());
		log("survey8: the pipeline gas network at the old flare line (now the turbine's fuel line) holds " + pipes + " pipes (a network reaches "
				+ dev.wildcatter.Tuning.PIPE_NETWORK_LIMIT + ")");
		spectator();
		server.runCommand("time set 6000");
		for (String[] v : new String[][] {{"-400", "100", "1040", "-330", "66", "1090", "works"}, {"-1000", "100", "850", "-1018", "70", "876", "dome"}}) {
			server.runCommand("tp @p " + v[0] + " " + v[1] + " " + v[2]);
			context.waitTicks(60);
			double dx = Double.parseDouble(v[3]) - Double.parseDouble(v[0]), dy = Double.parseDouble(v[4]) - Double.parseDouble(v[1]), dz = Double.parseDouble(v[5]) - Double.parseDouble(v[2]);
			float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz))), pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
			server.runCommand(String.format(Locale.ROOT, "tp @p %s %s %s %.1f %.1f", v[0], v[1], v[2], yaw, pitch));
			context.waitTicks(80);
			t.screenshot("bfs08-survey-" + v[6]);
		}
		survival();
	}

	/** The works' utilities, off camera: the medium-voltage feed and main, the unit substation and the 480 V main, the gas header. */
	@Kept private boolean utilities;

	private void utilities() {
		if (utilities) {
			return;
		}
		utilities = true;
		// medium voltage: a branch off episode 7's station cable (the UAT's 4.16 kV, along z 1046), up to the works' rack and down onto the
		// unit substation's medium-voltage terminal (west of its main cell)
		BlockPos st = new BlockPos(-420, 64, 1046);
		log("utilities: episode 7's station cable at " + st.toShortString() + ": " + state(st));
		BlockPos term = US8.west();
		layOff8("wildcatter:cable_mv", path(st.above(), new BlockPos(st.getX(), WG + RMV8, st.getZ()), new BlockPos(st.getX(), WG + RMV8, US8.getZ() - 1),
				new BlockPos(term.getX(), WG + RMV8, US8.getZ() - 1), new BlockPos(term.getX(), WG + RMV8, term.getZ()), term), "the works' medium voltage off episode 7's station cable");
		bigOff(WildcatterBlocks.UNIT_SUBSTATION, US8, Direction.NORTH, "the works' unit substation, made off camera");
		layOff8("wildcatter:cable_mv", MV_RACK, "the works' medium-voltage rack");
		// the works' 480 V main as 800 A busway off the unit substation (dry 18: as 500 kcmil cable, 380 A, it carried every 480 V load in the
		// works, ran past its rating and burned open by the unit substation, so the dryer, the cell room's pumps and everything after were dead)
		layOff8("wildcatter:busway_industrial", LV_RACK, "the works' 480 V main, 800 A busway");
		// pipeline gas: a branch off the gas plant's flare line (episode 6's), overhead to the works' header
		// pipeline gas: a delivery meter station on episode 7's sales line (its receipt at the gas plant books only the plant's surplus, so the
		// works never starve the turbine), on real 120 V from a dry-type off the 480 V rack; its outlet feeds the works' own gas spine
		bigOff(WildcatterBlocks.METER_BUILDING, W_STATION, Direction.NORTH, "the works' delivery meter building, made off camera");
		bigOff(WildcatterBlocks.ULTRASONIC_METER_RUN, W_STATION.offset(3, 0, 0), Direction.NORTH, "its ultrasonic meter run, made off camera");
		bigOff(WildcatterBlocks.REGULATOR_SKID, W_STATION.offset(4, 0, 0), Direction.NORTH, "its regulator skid, made off camera");
		bigOff(WildcatterBlocks.PIPELINE_TAP, W_STATION.offset(4, 0, 7), Direction.NORTH, "its pipeline tap, made off camera");
		server.computeOnServer(srv -> {
			if (srv.overworld().getBlockEntity(W_STATION) instanceof dev.wildcatter.block.MeterBuildingBlockEntity m) {
				m.setMode(dev.wildcatter.block.MeterBuildingBlockEntity.Mode.DELIVERY);
			}
			return null;
		});
		BlockPos xf = W_STATION.west(3);
		layOff8("wildcatter:cable_industrial", kp(new int[] {22, RLV8, -4}, new int[] {-12, RLV8, -4}, new int[] {-12, RLV8, -2}, new int[] {-12, 1, -2}), "480 V to the station's dry-type");
		set(xf, WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
				Direction.WEST));
		log("off camera: the station's dry-type (480 V delta, 208Y/120 V) set at " + xf.toShortString() + " facing west (made off camera)");
		layOff8("wildcatter:cable_lv", List.of(W_STATION.west(2), W_STATION.west()), "120 V to the meter building");
		sizeCables(List.of(W_STATION.west(2), W_STATION.west()), dev.wildcatter.energy.ConductorSize.AWG_10);
		layOff8("wildcatter:gas_line", GAS_SPINE, "the works' gas spine off the station's regulator skid");
		layOff8("wildcatter:gas_line", kp(new int[] {11, GAS_RY, 5}, new int[] {17, GAS_RY, 5}, new int[] {17, 2, 5}), "start-up gas to the acid plant's melter");
		context.waitTicks(40);
		log("utilities: the works' delivery station " + cut(reading(W_STATION)) + " | its dry-type " + cut(reading(xf)));
		context.waitTicks(40);
		log("utilities: unit substation " + cut(reading(US8)) + " | largest circuit group " + dev.wildcatter.circuit.CircuitManager.largestNodes + " nodes");
	}

	/** The gas spine at y 80 (clear of the pad's stabilizer): off the flare line at (-449, 66, 1031), south along x -449 (rx 11). */
	static final int GAS_RY = 6;   // above the molten sulfur line (ry 4), which the spine crossed at rx 11 in dry runs 9-11, merging the two runs
	/** The works' delivery meter station (sales-gas.md, facing north: building x 0-2 z 0-3, meter run x 3, regulator skid x 4-5, tap x 4 z 7),
	 *  west of the acid plant; the skid's outlet (the south face of its back cells) at (5, 0, 5) from the building. */
	static final BlockPos W_STATION = K(-8, 1, -2);
	static final List<BlockPos> GAS_SPINE = join(kp(new int[] {-3, 1, 3}, new int[] {-3, GAS_RY - 1, 3}, new int[] {11, GAS_RY - 1, 3}, new int[] {11, GAS_RY, 3}, new int[] {11, GAS_RY, 89}));   // its first leg at 5 m: under the blower's MV drop at x 3, 6 m (dry 13: the gas line held that cell)

	/** The medium-voltage rack: west along rz -10 to the blower's column, east to the corridor (rx 46-48), down it past the coke. */
	static final List<BlockPos> MV_RACK = kp(new int[] {39, RMV8, -8}, new int[] {39, RMV8, -10}, new int[] {3, RMV8, -10});
	static final List<BlockPos> LV_RACK = join(kp(new int[] {44, 1, -8}, new int[] {44, RLV8, -8}, new int[] {44, RLV8, -4}, new int[] {22, RLV8, -4}),
			kp(new int[] {45, RLV8, -4}, new int[] {70, RLV8, -4}), kp(new int[] {46, RLV8, -3}, new int[] {46, RLV8, 93}));

	/** A 480 V drop off the rack to {@code to}: from the front run (rz -4) or the corridor spine (rx 46), whichever is nearer. */
	static List<BlockPos> drop(BlockPos to) {
		int rx = to.getX() - WX, rz = to.getZ() - WZ, ry = to.getY() - WG;
		if (rz > 30) {
			return kp(new int[] {46, RLV8, rz}, new int[] {rx, RLV8, rz}, new int[] {rx, ry, rz});
		}
		return kp(new int[] {rx, RLV8, -4}, new int[] {rx, RLV8, rz}, new int[] {rx, ry, rz});
	}

	/** A medium-voltage drop off the rack to {@code to}: along rz -10 to its column, at rack height to its row, down. */
	static List<BlockPos> mvDrop(BlockPos to) {
		int rx = to.getX() - WX, rz = to.getZ() - WZ, ry = to.getY() - WG;
		return kp(new int[] {39, RMV8, -10}, new int[] {rx, RMV8, -10}, new int[] {rx, RMV8, rz}, new int[] {rx, ry, rz});
	}

	private void scint(int n) {
		ensureTable8();
		give("minecraft:amethyst_shard", 1, "found off camera");
		give("minecraft:glass", 1, "made off camera");
		give("minecraft:redstone", 2, "mined off camera");
		give("minecraft:iron_ingot", 5, "smelted off camera");
		atTable(n, "scint", 2000, T8);
		openBlock(T8);
		cue("S01");
		tableCraftBy(by(0.8), 3, new String[] {"IGI", "RCR", "III"}, keys('I', Items.IRON_INGOT, 'G', Items.GLASS, 'R', Items.REDSTONE, 'C', Items.AMETHYST_SHARD), 1, "scintillometer");
		closeScreen();
		waitQuest("ore_survey");
		settle();
		stopFilm();
	}

	private void ensureTable8() {
		if (!state(T8).is(Blocks.CRAFTING_TABLE)) {
			set(T8, Blocks.CRAFTING_TABLE.defaultBlockState());
			log("off camera: a crafting table at " + T8.toShortString());
		}
	}

	// ---- the acid plant -------------------------------------------------------------------------------------------------------------

	private void acidCraft(int n) {
		ensureTable8();
		give("wildcatter:sulfur", 16, "sulfur from the dome's caprock, mined off camera");
		give("minecraft:bricks", 16, "made off camera");
		give("minecraft:blast_furnace", 1, "made off camera");
		give("wildcatter:gas_line", 8, "made off camera");
		give("minecraft:iron_block", 6, "made off camera");
		give("minecraft:lapis_block", 1, "mined off camera");
		atTable(n, "acid_craft", 3000, T8);
		openBlock(T8);
		cue("A02");
		Item br = Items.BRICKS, gl = item("wildcatter:gas_line");
		tableCraftBy(by(0.45), 3, new String[] {"BBB", "PFB", "BBB"}, keys('B', br, 'P', gl, 'F', Items.BLAST_FURNACE), 1, "sulfur furnace");
		tableCraftBy(by(0.9), 3, new String[] {"BPB", "BVB", "BPB"}, keys('B', Items.IRON_BLOCK, 'P', gl, 'V', Items.LAPIS_BLOCK), 1, "converter");
		closeScreen();
		waitQuest("acid_plant");
		settle();
		stopFilm();
	}

	private void acidPlace(int n) {
		utilities();
		for (String id : new String[] {"drying_tower", "main_blower", "waste_heat_boiler", "sulfur_melter", "interpass_absorber", "final_absorber", "stock_tank"}) {
			give("wildcatter:" + id, 1, "made off camera");
		}
		give("minecraft:hopper", 1, "made off camera");
		standAt(K(14, 1, 18), Vec3.atCenterOf(A_FURNACE));
		context.waitTicks(wanted(n, "acid_place") ? 60 : 3);
		startFilm(n, "acid_place");
		cue("A03");
		Direction w = Direction.WEST;
		placeBig("wildcatter:drying_tower", A_TOWER, w);
		placeBig("wildcatter:main_blower", A_BLOWER, w);
		placeBig("wildcatter:sulfur_furnace", A_FURNACE, w);
		placeBig("wildcatter:waste_heat_boiler", A_BOILER, w);
		placeBig("wildcatter:sulfur_melter", A_MELTER, w);
		placeBig("wildcatter:converter", A_CONV, w);
		placeBig("wildcatter:interpass_absorber", A_INTERPASS, w);
		placeBig("wildcatter:final_absorber", A_ABSORBER, w);
		placeBig("wildcatter:stock_tank", A_TANK, w);
		settle();
		stopFilm();
		layOff8("wildcatter:gas_line", A_MOLTEN, "molten sulfur, the melter to the furnace's burner");
		layOff8("wildcatter:gas_line", A_BURNER, "burner gas, the boiler to the converter");
		layOff8("wildcatter:gas_line", A_ACID, "acid, the final absorber to the tank");
		layOff8("wildcatter:gas_line", A_STARTGAS, "start-up gas along the melter's north side");
		layOff8("wildcatter:cable_mv", A_BLOWER_MV, "the blower's medium voltage from the main");
		pumpOff(A_PUMP_B, "the waste heat boiler");
		pumpOff(A_PUMP_A, "the final absorber");
		set(A_HOPPER, Blocks.HOPPER.defaultBlockState());
		context.waitTicks(60);
		int spine = server.computeOnServer(srv -> dev.wildcatter.block.Plumbing.network(srv.overworld(), List.of(W_STATION.offset(5, 0, 4)), dev.wildcatter.block.PipeBlock.Kind.GAS).size());
		int row = server.computeOnServer(srv -> dev.wildcatter.block.Plumbing.network(srv.overworld(), List.of(K(18, 1, 6)), dev.wildcatter.block.PipeBlock.Kind.GAS).size());
		log("the works' gas: the gas network from the skid's back cell " + spine + " pipes, from the melter's north-west cell " + row + " pipes (equal when they are one)");
		log("the works' gas: station " + cut(reading(W_STATION)) + " | skid " + cut(reading(W_STATION.offset(4, 0, 0))) + " | spine network from the skid's outlet "
				+ spine + " pipes | the outlet cell " + state(W_STATION.offset(5, 0, 5)) + " | melter " + cut(reading(A_MELTER)));
		log("acid plant: furnace " + cut(reading(A_FURNACE)) + " | converter " + cut(reading(A_CONV)) + " | melter " + cut(reading(A_MELTER)) + " | blower " + cut(reading(A_BLOWER)));
	}

	private void acidRun(int n) {
		standAt(K(19, 1, 4), Vec3.atCenterOf(A_HOPPER));
		context.waitTicks(wanted(n, "acid_run") ? 40 : 3);
		startFilm(n, "acid_run");
		cue("A04");
		openBlock(A_HOPPER);
		shift(slotOf(item("wildcatter:sulfur"), 1));
		closeScreen();
		for (int i = 0; i < 60 && !reading(A_CONV).contains("converted"); i++) {
			context.waitTicks(20);
		}
		meter(A_FURNACE);
		meter(A_CONV);
		settle();
		stopFilm();
		sprint(() -> false, 1200, "the acid plant running a minute");
		log("the works' gas after the start: station " + cut(reading(W_STATION)) + " | skid " + cut(reading(W_STATION.offset(4, 0, 0))));
		log("acid plant running: melter " + cut(reading(A_MELTER)) + " | furnace " + cut(reading(A_FURNACE)) + " | boiler " + cut(reading(A_BOILER)) + " | converter "
				+ cut(reading(A_CONV)) + " | tank " + cut(reading(A_TANK)) + " | blower " + cut(reading(A_BLOWER)) + " | pumps " + cut(reading(A_PUMP_B)) + " / " + cut(reading(A_PUMP_A)));
	}

	// ---- the coke ovens -------------------------------------------------------------------------------------------------------------

	private void cokeCraft(int n) {
		ensureTable8();
		give("minecraft:bricks", 8, "made off camera");
		give("minecraft:blast_furnace", 1, "made off camera");
		atTable(n, "coke_craft", 3000, T8);
		openBlock(T8);
		cue("C02");
		tableCraftBy(by(0.8), 3, new String[] {"BBB", "BFB", "BBB"}, keys('B', Items.BRICKS, 'F', Items.BLAST_FURNACE), 1, "coke oven battery");
		closeScreen();
		settle();
		stopFilm();
	}

	private void cokePlace(int n) {
		utilities();
		for (String id : new String[] {"coal_tower", "pusher_machine", "coke_quench_tower", "byproduct_plant", "flare_stack", "stock_tank"}) {
			give("wildcatter:" + id, 1, "made off camera");
		}
		standAt(K(62, 1, 36), Vec3.atCenterOf(C_BATTERY));
		context.waitTicks(wanted(n, "coke_place") ? 60 : 3);
		startFilm(n, "coke_place");
		cue("C03");
		placeBig("wildcatter:coke_oven_battery", C_BATTERY, Direction.NORTH);
		placeBig("wildcatter:coal_tower", C_TOWER, Direction.NORTH);
		placeBig("wildcatter:pusher_machine", C_PUSHER, Direction.NORTH);
		placeBig("wildcatter:coke_quench_tower", C_QUENCH, Direction.SOUTH);
		placeBig("wildcatter:byproduct_plant", C_PLANT, Direction.NORTH);
		placeBig("wildcatter:flare_stack", C_FLARE, Direction.NORTH);
		placeBig("wildcatter:stock_tank", C_TAR, Direction.NORTH);
		settle();
		stopFilm();
		layOff8("wildcatter:gas_line", C_RAW, "raw gas, the battery to the by-product plant");
		layOff8("wildcatter:gas_line", C_COG, "coke oven gas to the flare");
		layOff8("wildcatter:gas_line", C_TARLINE, "tar to its tank");
		layOff8("wildcatter:cable_mv", C_EXH_MV, "the exhauster's medium voltage");
		for (BlockPos box : new BlockPos[] {K(54, 1, 4), K(57, 1, 0), K(50, 1, 5), K(70, 1, 13)}) {
			layOff8("wildcatter:cable_industrial", drop(box), "480 V to the box at " + box.toShortString());
		}
		pumpSet(C_PUMP, Direction.NORTH);
		layOff8("wildcatter:pipe", List.of(C_PUMP.above()), "the quench pump's discharge, on its top against the tower");
		layOff8("wildcatter:cable_industrial", kp(new int[] {70, RLV8, -4}, new int[] {71, RLV8, -4}, new int[] {71, RLV8, 14}, new int[] {68, RLV8, 14}, new int[] {68, 1, 14}),
				"480 V to the quench pump's terminal box, round the tower's east side");
		set(C_HOPPER, Blocks.HOPPER.defaultBlockState());
		log("coke: battery " + cut(reading(C_BATTERY)) + " | plant " + cut(reading(C_PLANT)));
	}

	private void cokeRun(int n) {
		give("minecraft:coal_block", 8, "mined off camera");
		server.runCommand("item replace block " + C_HOPPER.getX() + " " + C_HOPPER.getY() + " " + C_HOPPER.getZ() + " container.0 with minecraft:coal_block 6");
		log("off camera: 6 coal blocks into the coal tower's hopper (the hopper is 12 up)");
		standAt(K(66, 1, 18), Vec3.atCenterOf(C_QUENCH));
		for (int i = 0; i < 90 && !reading(C_QUENCH).contains("FULL") && count(item("wildcatter:metallurgical_coke")) == 0 && !reading(C_BATTERY).contains("coking"); i++) {
			context.waitTicks(20);
		}
		log("coke: battery " + cut(reading(C_BATTERY)) + " | quench " + cut(reading(C_QUENCH)) + " | plant " + cut(reading(C_PLANT)) + " | flare " + cut(reading(C_FLARE)));
		sprint(() -> reading(C_QUENCH).contains("FULL"), 2400, "the first coke");
		context.waitTicks(wanted(n, "coke_run") ? 40 : 3);
		startFilm(n, "coke_run");
		cue("C04");
		click(C_QUENCH);
		context.waitTicks(10);
		settle();
		stopFilm();
		waitQuest("coke");
		log("coke taken: " + carried("wildcatter:metallurgical_coke") + " | quench " + cut(reading(C_QUENCH)));
	}

	// ---- ammonia --------------------------------------------------------------------------------------------------------------------

	private void nh3Craft(int n) {
		ensureTable8();
		give("wildcatter:steel_ingot", 4, "made off camera");
		give("minecraft:iron_block", 11, "made off camera");
		give("minecraft:blast_furnace", 1, "made off camera");
		give("wildcatter:gas_line", 2, "made off camera");
		atTable(n, "nh3_craft", 3000, T8);
		openBlock(T8);
		cue("N02");
		Item st = item("wildcatter:steel_ingot"), gl = item("wildcatter:gas_line");
		tableCraftBy(by(0.45), 3, new String[] {"SPS", "IFI", "SIS"}, keys('S', st, 'P', gl, 'I', Items.IRON_BLOCK, 'F', Items.BLAST_FURNACE), 1, "ammonia converter");
		tableCraftBy(by(0.9), 3, new String[] {"SSS", "SPS", "SSS"}, keys('S', Items.IRON_BLOCK, 'P', gl), 1, "pressure bullet");
		closeScreen();
		waitQuest("ammonia");
		settle();
		stopFilm();
	}

	private void nh3Place(int n) {
		utilities();
		for (String id : new String[] {"steam_reformer", "nitrogen_generator", "syngas_compressor"}) {
			give("wildcatter:" + id, 1, "made off camera");
		}
		standAt(KN(84, 1, 30), Vec3.atCenterOf(N_CONV));
		context.waitTicks(wanted(n, "nh3_place") ? 60 : 3);
		startFilm(n, "nh3_place");
		cue("N03");
		placeBig("wildcatter:steam_reformer", N_REFORMER, Direction.NORTH);
		placeBig("wildcatter:nitrogen_generator", N_N2, Direction.NORTH);
		placeBig("wildcatter:syngas_compressor", N_COMP, Direction.NORTH);
		placeBig("wildcatter:ammonia_converter", N_CONV, Direction.NORTH);
		placeBig("wildcatter:lpg_bullet", N_BULLET, Direction.NORTH);
		settle();
		stopFilm();
		layOff8("wildcatter:gas_line", join(kp(new int[] {11, GAS_RY, 56}, new int[] {26, GAS_RY, 56}, new int[] {26, 1, 56}), N_GAS), "pipeline gas down to the reformer");
		layOff8("wildcatter:gas_line", N_H2, "hydrogen, the reformer to the compressor");
		layOff8("wildcatter:gas_line", N_N2LINE, "nitrogen to the compressor");
		layOff8("wildcatter:gas_line", N_NH3, "ammonia to the bullet");
		layOff8("wildcatter:cable_industrial", N_SPINE, "the plant's 480 V");
		pumpOff(N_PUMP, "the reformer");
	}

	private void nh3Run(int n) {
		// ammonia at fast production, the scale shown on screen (Tim, 2026-11-26): 20:1 for working runs
		server.runCommand("wildcatter rule fastProduction true");
		server.runCommand("wildcatter rule timeScale 20");
		log("rules: fastProduction " + server.computeOnServer(srv -> dev.wildcatter.Rules.on(dev.wildcatter.Rules.Rule.FAST_PRODUCTION)) + ", time scale "
				+ server.computeOnServer(srv -> dev.wildcatter.TimeScale.scale()));
		sprint(() -> false, 1200, "the ammonia plant warming");
		standAt(KN(84, 1, 24), Vec3.atCenterOf(N_CONV));
		context.waitTicks(wanted(n, "nh3_run") ? 40 : 3);
		startFilm(n, "nh3_run");
		cue("N04");
		meter(N_CONV);
		meter(N_BULLET);
		settle();
		stopFilm();
		log("episode 7's gas turbine with the works on the gas: " + cut(reading(C_GT)));
		int ref = server.computeOnServer(srv -> dev.wildcatter.block.Plumbing.network(srv.overworld(), List.of(N_REFORMER.offset(2, 0, 0)), dev.wildcatter.block.PipeBlock.Kind.GAS).size());
		int sk = server.computeOnServer(srv -> dev.wildcatter.block.Plumbing.network(srv.overworld(), List.of(W_STATION.offset(5, 0, 4)), dev.wildcatter.block.PipeBlock.Kind.GAS).size());
		log("the works' gas at the reformer: network from the reformer's east cell " + ref + " pipes, from the skid " + sk + " | station " + cut(reading(W_STATION))
				+ " | skid " + cut(reading(W_STATION.offset(4, 0, 0))));
		log("ammonia: reformer " + cut(reading(N_REFORMER)) + " | n2 " + cut(reading(N_N2)) + " | compressor " + cut(reading(N_COMP)) + " | converter " + cut(reading(N_CONV))
				+ " | bullet " + cut(reading(N_BULLET)) + " | pump " + cut(reading(N_PUMP)));
	}

	// ---- chlor-alkali ---------------------------------------------------------------------------------------------------------------

	private void caCraft(int n) {
		ensureTable8();
		give("wildcatter:steel_ingot", 8, "made off camera");
		give("minecraft:copper_block", 10, "made off camera");
		give("minecraft:iron_block", 2, "made off camera");
		give("minecraft:redstone_block", 1, "made off camera");
		give("wildcatter:gas_line", 1, "made off camera");
		give("minecraft:copper_ingot", 3, "smelted off camera");
		give("minecraft:brick", 4, "made off camera");
		atTable(n, "ca_craft", 3000, T8);
		openBlock(T8);
		cue("K02");
		Item st = item("wildcatter:steel_ingot"), cb = item("minecraft:copper_block");
		tableCraftBy(by(0.3), 3, new String[] {"SPS", "CIC", "SCS"}, keys('S', st, 'P', item("wildcatter:gas_line"), 'C', cb, 'I', Items.IRON_BLOCK), 1, "membrane cell room");
		tableCraftBy(by(0.6), 3, new String[] {"SCS", "CRC", "SIS"}, keys('S', st, 'C', cb, 'R', Items.REDSTONE_BLOCK, 'I', Items.IRON_BLOCK), 1, "rectifier transformer");
		tableCraftBy(by(0.8), 3, new String[] {"CCC", "B B"}, keys('C', Items.COPPER_INGOT, 'B', Items.BRICK), 1, "4 kA bus bar");
		tableCraftBy(by(0.97), 3, new String[] {"KKK", "B B"}, keys('K', cb, 'B', Items.BRICK), 1, "16 kA bus bar");
		closeScreen();
		waitQuest("chlor_alkali");
		settle();
		stopFilm();
	}

	private void caPlace(int n) {
		utilities();
		for (String id : new String[] {"brine_saturator", "brine_treatment", "chlorine_train", "chlorine_filler", "stock_tank"}) {
			give("wildcatter:" + id, 1, "made off camera");
		}
		standAt(KK(108, 1, 26), Vec3.atCenterOf(K_ROOM));
		context.waitTicks(wanted(n, "ca_place") ? 60 : 3);
		startFilm(n, "ca_place");
		cue("K03");
		placeBig("wildcatter:brine_treatment", K_TREAT, Direction.NORTH);
		placeBig("wildcatter:brine_saturator", K_SAT, Direction.NORTH);
		placeBig("wildcatter:membrane_cell_room", K_ROOM, Direction.NORTH);
		placeBig("wildcatter:rectifier_mv", K_RECT, Direction.NORTH);
		placeBig("wildcatter:chlorine_train", K_TRAIN, Direction.NORTH);
		placeBig("wildcatter:chlorine_filler", K_FILLER, Direction.NORTH);
		placeBig("wildcatter:stock_tank", K_CAUSTIC, Direction.NORTH);
		settle();
		stopFilm();
		power8("the cell room's parts placed");
		layOff8("wildcatter:gas_line", K_CL2, "wet chlorine to the train");
		layOff8("wildcatter:gas_line", K_NAOH, "caustic to its tank");
		layOff8("wildcatter:gas_line", ACID_LINE, "drying acid from the acid plant's tank");
		layOff8("wildcatter:cable_mv", K_TRAIN_MV, "the chlorine compressor's medium voltage");
		for (BlockPos box : new BlockPos[] {KK(110, 1, 4), KK(115, 1, 3), KK(115, 1, 21), KK(114, 1, 32)}) {
			layOff8("wildcatter:cable_industrial", drop(box), "480 V to the box at " + box.toShortString());
		}
		// the liquefier is 110 kW at 480 V (Tuning.CL2_LIQUEFIER_WATTS), more than 2 AWG's 115 A: its drop in 4/0 (230 A); dry 24 and the Mac
		// burned the 2 AWG drop open once chlorine flowed ("liquefier NO POWER", the drop's bottom cell gone)
		sizeCables(drop(KK(115, 1, 21)), dev.wildcatter.energy.ConductorSize.AWG_4_0);
		power8("the cell room's pipes, MV and 480 V drops laid");
		layOff8("wildcatter:cable_dist", K_DIST, "the rectifier's distribution feed at the works");
		distLineOff();
		power8("the cell room's 12.47 kV line built");
		context.waitTicks(40);
		log("works wired: largest circuit group " + dev.wildcatter.circuit.CircuitManager.largestNodes + " nodes");
		log("the yard's feeder: " + cut(reading(Y_DISTB)));
		pumpOff(K_PUMP, "the brine saturator");
		server.computeOnServer(srv -> {
			if (dev.wildcatter.multiblock.BigParts.entity(srv.overworld(), K_SAT) instanceof dev.wildcatter.block.BrineSaturatorBlockEntity sat) {
				sat.slots().set(0, new ItemStack(dev.wildcatter.ore.OreBlocks.MINERALS.get(dev.wildcatter.ore.Ore.HALITE), 16));
			}
			if (dev.wildcatter.multiblock.BigParts.entity(srv.overworld(), K_FILLER) instanceof dev.wildcatter.block.ChlorineFillerBlockEntity f) {
				f.slots().set(0, new ItemStack(WildcatterItems.EMPTY_TON_CONTAINER, 4));
			}
			return null;
		});
		log("off camera: 16 halite (rock salt from the dome, mined off camera) in the saturator, 4 empty ton containers in the filler");
		power8("the saturator's pump set");
		log("chlor-alkali: room " + cut(reading(K_ROOM)) + " | rectifier " + cut(reading(K_RECT)) + " | treatment " + cut(reading(K_TREAT)));
	}

	/** What goes wrong: the DC run laid with the 4 kA bar in its - run; the rectifier set to the room's current; the bar burns open. */
	private void caMistake(int n) {
		give("wildcatter:dc_bus_16k", 16, "made off camera");
		standAt(K_BUS_STAND, Vec3.atCenterOf(KK(127, 2, 12)));
		// the rectifier set to the room's current off camera, before the bars are laid (the coordinator, 2026-12-05: its AC power readout stays
		// off camera until a possible mod bug is settled; its overlay shows it while the dial is stepped). Nothing flows on an open DC run.
		for (int i = 0; i < 9; i++) {   // the dial stepped up to 14 kA (its steps: 1, 2, 2.8, 4, 6, 8, 10, 12, 14, 16 kA)
			if (reading(K_RECT).contains("setpoint 14")) {
				break;
			}
			sneakClick(K_RECT.offset(1, 0, 3));   // the rectifier's cell nearest the stand
		}
		log("off camera: the rectifier set to 14 kA: " + cut(reading(K_RECT)));
		if (!reading(K_RECT).contains("setpoint 14")) {
			log("FAILED: the rectifier's setpoint not at 14 kA: " + cut(reading(K_RECT)));
			throw new IllegalStateException("setpoint not 14 kA");
		}
		clearReadout();
		context.waitTicks(wanted(n, "ca_mistake") ? 40 : 3);
		startFilm(n, "ca_mistake");
		cue("K04");
		List<BlockPos> plus = busRun(3), minus = busRun(1);
		for (BlockPos q : minus) {
			lay(q.equals(K_WEAK) ? "wildcatter:dc_bus_4k" : "wildcatter:dc_bus_16k", List.of(q));
		}
		lay("wildcatter:dc_bus_16k", plus);
		long laid = server.computeOnServer(srv -> srv.overworld().getGameTime());   // the last bar laid: the DC run closed
		mark("rectifier: " + reading(K_RECT));
		// chlor-fix: the rectifier soft-starts over 10 s, so the 4 kA bar sees its overload build up over that time: up to 45 s allowed
		long gone = -1;
		for (int i = 0; i < 900 && gone < 0; i++) {
			context.waitTick();
			if (!state(K_WEAK).is(block("wildcatter:dc_bus_4k"))) {
				gone = server.computeOnServer(srv -> srv.overworld().getGameTime());
			}
		}
		if (gone >= 0) {
			log(String.format(Locale.ROOT, "the 4 kA bar burned open %d ticks (%.1f s of game time) after the last bar was laid", gone - laid, (gone - laid) / 20.0));
		}
		mark("the 4 kA bar: " + state(K_WEAK) + " | room " + reading(K_ROOM));
		meter(K_ROOM_EAST);
		settle();
		stopFilm();
		log("mistake: weak bar now " + state(K_WEAK) + " | rectifier " + cut(reading(K_RECT)) + " | room " + cut(reading(K_ROOM)));
		if (state(K_WEAK).is(block("wildcatter:dc_bus_4k"))) {
			log("FAILED: the 4 kA bar did not burn open at 14 kA within 45 s: " + cut(reading(K_WEAK)));
			throw new IllegalStateException("the 4 kA bar did not burn");
		}
	}

	private void caFix(int n) {
		standAt(K_BUS_STAND, Vec3.atCenterOf(K_WEAK));
		context.waitTicks(wanted(n, "ca_fix") ? 40 : 3);
		startFilm(n, "ca_fix");
		cue("K05");
		if (!state(K_WEAK).isAir()) {
			digInReach(K_WEAK);
		}
		lay("wildcatter:dc_bus_16k", List.of(K_WEAK));
		for (int i = 0; i < 40 && !reading(K_ROOM).contains("kg/h of chlorine"); i++) {
			context.waitTicks(10);
		}
		// chlor-fix: the rectifier soft-starts over 10 s; the bar is metered once the run is at its setpoint (up to 30 s more; dry 25 read 8.16 kA, POWER LIMITED, while it ramped)
		double ka = barKa();
		for (int i = 0; i < 60 && ka < 13.9; i++) {
			context.waitTicks(10);
			ka = barKa();
		}
		// each meter clicked on a tick the run reads its current (dry 29: with chlor-fix the room runs in brine batches, and both meters
		// caught an idle tick on camera: the bar "0.00 kA", the room "NO DC", the run at 14.00 kA a second later)
		meterWhen(K_WEAK, () -> barKa() >= 13.9);
		meterWhen(K_ROOM_EAST, () -> reading(K_ROOM).contains("kg/h of chlorine"));
		settle();
		stopFilm();
		ka = barKa();
		log("fixed: bar " + cut(reading(K_WEAK)) + " | rectifier " + cut(reading(K_RECT)) + " | room " + cut(reading(K_ROOM)));
		// the bar's current against the setpoint (dry 24: "51.12 kA of 16 kA allowed" at a 14 kA setpoint, on camera; fixed in chlor-fix):
		// the shot is not used if the run is over it or never reached it
		if (ka > 14.05 || ka < 13.5) {
			log("FAILED: the DC run not at its setpoint after the fix: " + ka + " kA (setpoint 14 kA, the bar 16 kA) | " + cut(reading(K_RECT)));
			throw new IllegalStateException("DC current not at the setpoint: " + ka + " kA");
		}
	}

	/** The new 16 kA bar's current, kA, from its readout ("N kA of 16 kA allowed"); -1 if it has none. */
	private double barKa() {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("([\\d.]+) kA of 16 kA allowed").matcher(reading(K_WEAK));
		return m.find() ? Double.parseDouble(m.group(1)) : -1;
	}

	private void caRun(int n) {
		sprint(() -> false, 1200, "the cell room running a minute");
		log("chlor-alkali running: room " + cut(reading(K_ROOM)) + " | rectifier " + cut(reading(K_RECT)) + " | treatment " + cut(reading(K_TREAT)) + " | saturator "
				+ cut(reading(K_SAT)) + " | train " + cut(reading(K_TRAIN)) + " | filler " + cut(reading(K_FILLER)) + " | caustic " + cut(reading(K_CAUSTIC)) + " | acid tank "
				+ cut(reading(A_TANK)));
		// the train's two supplies: the liquefier's 480 V drop (north of its main cell) and its tap off the spine; the compressor's MV drop
		List<BlockPos> lv = drop(KK(115, 1, 21));
		log("the train's supplies: 480 V drop bottom " + state(lv.get(lv.size() - 1)) + " " + cut(reading(lv.get(lv.size() - 1))) + " | its tap " + lv.get(0).toShortString() + " "
				+ state(lv.get(0)) + " " + cut(reading(lv.get(0))) + " | beside the tap " + state(lv.get(0).east()) + " | MV drop bottom " + cut(reading(K_TRAIN_MV.get(K_TRAIN_MV.size() - 1))));
	}

	// ---- oil mud: the OBM package from the bentonite dryer (Tim's fix: it picks OBM when empty with lime and ammonia to hand) ----------

	/** The bentonite dryer at the works beside the ammonia bullet (facing north, x 78-80, rz 40-47), its bagging station south of it. */
	static final BlockPos O_DRYER = KN(78, 1, 40), O_BAGGER = KN(78, 1, 48), O_HOPPER = KN(79, 5, 40), O_BAG_IN = KN(78, 5, 48), O_BAG_OUT = KN(78, 0, 48);
	static final List<BlockPos> O_NH3 = kpN(new int[] {89, 1, 39}, new int[] {79, 1, 39});
	static final List<BlockPos> O_GAS = kp(new int[] {11, GAS_RY, 89}, new int[] {11, 1, 89});

	private void muCraft(int n) {
		ensureTable8();
		give("wildcatter:steel_ingot", 8, "made off camera");
		give("minecraft:hopper", 2, "made off camera");
		give("wildcatter:gas_line", 3, "made off camera");
		give("minecraft:cauldron", 1, "made off camera");
		give("minecraft:piston", 1, "made off camera");
		give("minecraft:bricks", 2, "made off camera");
		give("minecraft:blast_furnace", 1, "made off camera");
		atTable(n, "mud_craft", 3000, T8);
		openBlock(T8);
		cue("M02");
		Item st = item("wildcatter:steel_ingot"), gl = item("wildcatter:gas_line");
		tableCraftBy(by(0.45), 3, new String[] {"SHS", "PCP", "SXS"}, keys('S', st, 'H', Items.HOPPER, 'P', gl, 'C', Items.CAULDRON, 'X', Items.PISTON), 1, "calcium chloride unit");
		tableCraftBy(by(0.9), 3, new String[] {"SHS", "BPB", "SXS"}, keys('S', st, 'H', Items.HOPPER, 'B', Items.BRICKS, 'P', gl, 'X', Items.BLAST_FURNACE), 1, "bentonite dryer");
		closeScreen();
		settle();
		stopFilm();
	}

	private void obmPlace(int n) {
		utilities();
		give("wildcatter:bagging_station", 1, "made off camera");
		standAt(KN(74, 1, 46), Vec3.atCenterOf(O_DRYER));
		context.waitTicks(wanted(n, "obm_place") ? 60 : 3);
		startFilm(n, "obm_place");
		cue("M03");
		placeBig("wildcatter:bentonite_dryer", O_DRYER, Direction.NORTH);
		placeBig("wildcatter:bagging_station", O_BAGGER, Direction.NORTH);
		settle();
		stopFilm();
		layOff8("wildcatter:gas_line", O_NH3, "ammonia from the bullet to the dryer's north side");
		layOff8("wildcatter:gas_line", O_GAS, "pipeline gas down to the dryer's burner");
		layOff8("wildcatter:cable_industrial", drop(KN(77, 1, 40)), "480 V to the dryer");
		layOff8("wildcatter:cable_industrial", drop(KN(77, 1, 48)), "480 V to the bagging station");
		set(O_HOPPER, Blocks.HOPPER.defaultBlockState());
		set(O_BAG_IN, Blocks.HOPPER.defaultBlockState());
		set(O_BAG_OUT, Blocks.HOPPER.defaultBlockState());
		log("the grid at the dryer: gas turbine " + cut(reading(C_GT)) + " | steam plant " + cut(reading(GEN)) + " | the works' unit substation " + cut(reading(US8)));
		log("dryer: " + cut(reading(O_DRYER)) + " | bagger " + cut(reading(O_BAGGER)) + " | its 480 V at the box " + cut(reading(KN(77, 1, 40))) + " | at the spine "
				+ cut(reading(K(46, RLV8, 85))) + " | the spine's foot " + cut(reading(K(46, RLV8, -3))));
	}

	private void obmRun(int n) {
		give("wildcatter:quicklime_bag", 1, "from episode 6's lime kiln, carried off camera");
		give("wildcatter:bentonite", 8, "mined off camera");
		give("wildcatter:empty_bulk_bag", 2, "made off camera");
		standAt(KN(79, 1, 38), Vec3.atCenterOf(O_HOPPER));
		context.waitTicks(wanted(n, "obm_run") ? 40 : 3);
		startFilm(n, "obm_run");
		cue("M04");
		// the lime first, into an empty dryer with ammonia at its side: it takes up the OBM package (then the bentonite)
		openBlock(O_HOPPER);
		shift(slotOf(item("wildcatter:quicklime_bag"), 1));
		closeScreen();
		context.waitTicks(40);
		openBlock(O_HOPPER);
		shift(slotOf(item("wildcatter:bentonite"), 1));
		closeScreen();
		standAt(KN(77, 1, 46), Vec3.atCenterOf(O_BAG_IN));
		context.waitTicks(6);
		openBlock(O_BAG_IN);
		shift(slotOf(item("wildcatter:empty_bulk_bag"), 1));
		closeScreen();
		for (int i = 0; i < 40 && !reading(O_DRYER).contains("OBM"); i++) {
			context.waitTicks(10);
		}
		meter(O_DRYER);
		settle();
		stopFilm();
		log("dryer: " + cut(reading(O_DRYER)) + " | bullet " + cut(reading(N_BULLET)));
		sprint(() -> hopperCount(O_BAG_OUT, "wildcatter:obm_package") > 0, 30000, "the first bag of OBM package");
		log("OBM: out " + hopperCount(O_BAG_OUT, "wildcatter:obm_package") + " | dryer " + cut(reading(O_DRYER)) + " | bagger " + cut(reading(O_BAGGER)));
		String left = server.computeOnServer(srv -> {
			if (srv.overworld().getBlockEntity(O_BAG_OUT) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				for (int i = 0; i < h.getContainerSize(); i++) {
					if (h.getItem(i).is(item("wildcatter:obm_package"))) {
						ItemStack bag = h.removeItem(i, 64);
						if (!sp(srv).getInventory().add(bag) || !bag.isEmpty()) {
							h.setItem(i, bag);   // no room in the pocket: the bag stays in the hopper, never lost
							return "the pocket had no room for " + bag.getCount();
						}
					}
				}
			}
			return null;
		});
		if (left != null) {
			log("FAILED: OBM package not carried: " + left + "; pocket " + inventory());
		}
		context.waitTicks(10);   // the pocket as the client sees it, a few ticks after the server's change
		log("OBM package carried: " + carried("wildcatter:obm_package"));
	}

	// ---- the land rig moved to the dome (off camera, Tim 2026-12-02), on oil mud --------------------------------------------------------

	/** The Frasch dome (Tim, 2026-12-02): the next drawn dome, at (-1073, 1064), its top free (episode 7's has its storage wellhead);
	 *  plains, ground 65, caprock y 19-22, no oil in it (bfs07_scout). Its site is levelled at FG. */
	static final int FDX = -1073, FDZ = 1064, FG = 65;

	/** The Frasch hole: BFS08_FRASCH "dx,dz" from the dome's centre (default its centre, where the caprock is thickest). */
	static final BlockPos FH = frasch();

	private static BlockPos frasch() {
		String f = System.getenv("BFS08_FRASCH");
		int dx = 0, dz = -3;   // bfs08-dry4: four blocks of caprock, two of them sulfur, and no cave above it
		if (f != null && !f.isBlank()) {
			dx = Integer.parseInt(f.split(",")[0].trim());
			dz = Integer.parseInt(f.split(",")[1].trim());
		}
		return new BlockPos(FDX + dx, FG + 1, FDZ + dz);
	}

	/** Power at the Frasch dome: a 138 kV span per phase off episode 7's last H-frame to a new frame east of the site, risers down to a
	 *  10 MVA step-down (138 kV / 4.16 kV) and a unit substation for 480 V. */
	static final BlockPos F_XFMR = F(14, 0, 12), F_UNIT = F(19, 0, 9);
	static final int F_FRAME_X = FH.getX() + 30, F_FRAME_Z = FH.getZ() + 12;
	static final BlockPos F_LV = F(23, 0, 9);

	@Kept private boolean fraschPower;

	private void fraschPowerOff() {
		if (fraschPower) {
			return;
		}
		fraschPower = true;
		server.runCommand("forceload add " + (FH.getX() - 22) + " " + (FH.getZ() - 20) + " " + (F_FRAME_X + 6) + " " + (FH.getZ() + 20));
		context.waitTicks(60);
		levelSite(FH.getX() - 20, FH.getZ() - 16, FH.getX() + 26, FH.getZ() + 16, FG, 3);
		List<BlockPos> strings = lastStrings();
		int top = hFrameOff(F_FRAME_X, F_FRAME_Z);
		int[] rows = {-4, 0, 4};
		for (int k = 0; k < 3 && strings.size() == 3; k++) {
			BlockPos a = strings.get(k), b = new BlockPos(F_FRAME_X, top, F_FRAME_Z + rows[k]);
			String r = server.computeOnServer(srv -> dev.wildcatter.item.SpoolItem.connect(srv.overworld(), a, b, dev.wildcatter.energy.Voltage.HIGH, false, 1024).toString());
			log("off camera: a 138 kV span " + a.toShortString() + " to " + b.toShortString() + " (" + Math.round(Math.sqrt(a.distSqr(b))) + " m): " + r);
		}
		bigOff(WildcatterBlocks.SUBSTATION_TRANSFORMER_10, F_XFMR, Direction.EAST, "a second 10 MVA step-down at the Frasch dome");
		BlockPos bush = F_XFMR.offset(4, 4, 0);
		risers(F_FRAME_X - 1, F_FRAME_Z, top, path(bush, new BlockPos(F_FRAME_X - 2, bush.getY(), bush.getZ()), new BlockPos(F_FRAME_X - 2, bush.getY(), F_FRAME_Z)));
		bigOff(WildcatterBlocks.UNIT_SUBSTATION, F_UNIT, Direction.NORTH, "the Frasch dome's unit substation, made off camera");
		layOff8("wildcatter:cable_mv", path(F_XFMR.west(), F(13, 0, 9), F_UNIT.west()), "the step-down's 4.16 kV to the unit substation");
		server.computeOnServer(srv -> {
			dev.wildcatter.circuit.CircuitManager.markDirty(srv.overworld());
			return null;
		});
		context.waitTicks(60);
		groundArea(F(10, 0, 6), F(26, 0, 18), "the Frasch dome's step-down and unit substation");
		log("the Frasch dome's power: step-down " + cut(reading(F_XFMR)) + " | unit substation " + cut(reading(F_UNIT)) + " | largest circuit group "
				+ dev.wildcatter.circuit.CircuitManager.largestNodes + " nodes");
	}

	/** Episode 7's last H-frame by its dome: its three 138 kV strings, found in the world (north to south). */
	private List<BlockPos> lastStrings() {
		int x0 = DX + 4, z0 = DZ - 10, x1 = DX + 30, z1 = DZ + 30;
		server.runCommand("forceload add " + x0 + " " + z0 + " " + x1 + " " + z1);
		context.waitTicks(60);
		List<BlockPos> found = server.computeOnServer(srv -> {
			List<BlockPos> out = new ArrayList<>();
			for (BlockPos q : BlockPos.betweenClosed(x0, 60, z0, x1, 130, z1)) {
				if (srv.overworld().getBlockState(q).is(WildcatterBlocks.INSULATOR_HV)) {
					out.add(q.immutable());
				}
			}
			return out;
		});
		// the frame nearest the Frasch dome: the x with three strings, the one with the largest z
		java.util.Map<Integer, List<BlockPos>> byX = new java.util.TreeMap<>();
		for (BlockPos q : found) {
			byX.computeIfAbsent(q.getX(), k -> new ArrayList<>()).add(q);
		}
		List<BlockPos> best = List.of();
		for (List<BlockPos> f : byX.values()) {
			if (f.size() == 3 && (best.isEmpty() || f.get(0).getZ() > best.get(0).getZ())) {
				best = f;
			}
		}
		best = new ArrayList<>(best);
		best.sort(java.util.Comparator.comparingInt(BlockPos::getZ));
		log("episode 7's strings near its dome: " + found + "; the last frame's: " + best);
		return best;
	}

	/** The height of the H-frame's middle string at (x, z): the insulator in its column. */
	private int insulatorY(int x, int z) {
		int fallback = groundAt(x, z - 6) + 19;
		int found = server.computeOnServer(srv -> {
			for (int y = 140; y > 40; y--) {
				if (srv.overworld().getBlockState(new BlockPos(x, y, z)).is(WildcatterBlocks.INSULATOR_HV)) {
					return y;
				}
			}
			return -1;
		});
		log("episode 7's last frame's middle string at " + x + ", " + z + ": " + (found < 0 ? "not found, taken as y " + fallback : "y " + found));
		return found < 0 ? fallback : found;
	}

	static BlockPos F(int dx, int dy, int dz) {
		return FH.offset(dx, dy, dz);
	}

	// the rig laid round FH as episode 6 laid it round H (land-rig.md)
	static final BlockPos F_SUB = F(-4, 0, -4), F_MAST = F(-1, 6, -1), F_DRAW = F(-3, 6, 2), F_TANKS = F(6, 0, -5), F_PUMP1 = F(10, 0, -4), F_PUMP2 = F(10, 0, 0),
			F_HOUSE = F(-6, 0, 7), F_ACCUM = F(-12, 0, -12), F_BOP = F(0, 1, 0), F_MHOPPER = F(10, 0, 5), F_CONSOLE = F(-2, 5, 2), F_DIESEL = F(14, 0, -10), F_WATER = F(5, 0, -7);
	// the Frasch well round its wellhead at FH (OilfieldFollowOnScenes.frasch at ground level): the vat east, the heater and the air west
	static final BlockPos F_VAT = F(8, 0, -6), F_HEATER = F(-16, 0, -4), F_AIR = F(-11, 0, -4), F_HPUMP = F(-14, 0, 4), F_BLEED = F(3, 0, 3);
	static final List<BlockPos> F_MOLTEN = path(F(1, 0, 0), F(7, 0, 0), F(7, 0, -1));
	static final List<BlockPos> F_HOT = path(F(-1, 0, 0), F(-12, 0, 0));

	private dev.wildcatter.block.RigSubstructureBlockEntity frig() {
		return server.computeOnServer(srv -> srv.overworld().getBlockEntity(F_SUB) instanceof dev.wildcatter.block.RigSubstructureBlockEntity r ? r : null);
	}

	/** The first block under the hole that is not casing, and its y. */
	private String holeBottom(BlockPos top) {
		return server.computeOnServer(srv -> {
			var level = srv.overworld();
			for (int y = top.getY(); y > -64; y--) {
				BlockPos q = new BlockPos(top.getX(), y, top.getZ());
				String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock()).getPath();
				if (y < top.getY() - 1 && !id.equals("casing")) {
					return id + " at y " + y;
				}
			}
			return "none";
		});
	}

	// the rig's own runs at the dome (rigMove lays them, rigDownF takes them up again)
	static final List<BlockPos> F_RIG_MV = path(F_XFMR.west(), F(13, 0, 12), F(-7, 0, 12), F(-7, 0, 7));
	static final List<BlockPos> F_RIG_LV_HOPPER = path(F_LV, F_LV.above(4), new BlockPos(F(11, 0, 0).getX(), F_LV.getY() + 4, F_LV.getZ()), F(11, 4, 5), F(11, 0, 5));
	static final List<BlockPos> F_RIG_WATER = path(F_WATER.above(), F(5, 1, -5));
	static final BlockPos F_WBOX = F_WATER.relative(Direction.SOUTH.getClockWise());   // the tanks' water pump faces south: its box on its right
	static final List<BlockPos> F_RIG_LV_PUMP = path(F_LV.above(4), F_LV.above(8), F(23, 8, -9), new BlockPos(F_WBOX.getX(), F_LV.getY() + 8, F(0, 0, -9).getZ()),
			new BlockPos(F_WBOX.getX(), F_LV.getY() + 8, F_WBOX.getZ()), F_WBOX);
	static final List<BlockPos> F_RIG_DIESEL = path(F_DIESEL.offset(-1, 0, 0), F(6, 0, -10), F(6, 0, -6));

	/** The rig taken down off the Frasch hole, off camera: its parts broken one by one (a big part goes whole from its main cell) and its own
	 *  runs taken up, never a box cleared (dry 17: a cleared box at the deep field cut episode 4's gas line). The hole's casing, the dome's
	 *  step-down, unit substation and their 4.16 kV run stay. Anything still standing where the rig was is logged. */
	private void rigDownF() {
		List<BlockPos> parts = List.of(F_MHOPPER.above(3), F_SUB, F_MAST, F_DRAW, F_TANKS, F_PUMP1, F_PUMP2, F_HOUSE, F_ACCUM, F_BOP, F_MHOPPER, F_DIESEL, F_WATER);
		StringBuilder gone = new StringBuilder();
		for (BlockPos q : parts) {
			String was = BuiltInRegistries.BLOCK.getKey(state(q).getBlock()).getPath();
			if (!state(q).isAir()) {
				server.computeOnServer(srv -> srv.overworld().destroyBlock(q, false));
				gone.append(was).append(' ');
			}
		}
		log("off camera: the rig's parts at the dome taken down: " + gone);
		// the step-down's terminal cell (F_XFMR.west(), the unit substation's feed starts there too) and the unit substation's 480 V cell (F_LV,
		// the heater's run starts on it) stay
		List<BlockPos> runs = new ArrayList<>(join(F_RIG_MV, F_RIG_LV_HOPPER, F_RIG_WATER, F_RIG_LV_PUMP, F_RIG_DIESEL));
		runs.removeIf(q -> q.equals(F_XFMR.west()) || q.equals(F_LV));
		layOff8Air(runs, "the rig's 4.16 kV, its 480 V runs, its water and diesel lines");
		set(F_WATER.below(), Blocks.DIRT.defaultBlockState());
		log("off camera: the tanks' water pit filled in at " + F_WATER.below().toShortString());
		java.util.Map<String, Integer> left = server.computeOnServer(srv -> {
			java.util.Map<String, Integer> m = new java.util.TreeMap<>();
			for (BlockPos q : BlockPos.betweenClosed(FH.getX() - 13, FG + 1, FH.getZ() - 13, FH.getX() + 12, FG + 40, FH.getZ() + 10)) {
				BlockState st = srv.overworld().getBlockState(q);
				if (!st.isAir() && !st.canBeReplaced()) {
					m.merge(BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath(), 1, Integer::sum);
				}
			}
			return m;
		});
		log("after the rig came down, still standing where it was: " + (left.isEmpty() ? "nothing" : left));
	}

	private void rigMove(int n) {
		// episode 6's rig taken down at the deep field and carried to the dome, off camera (the card says so)
		server.runCommand("forceload add " + (H.getX() - 16) + " " + (H.getZ() - 16) + " " + (H.getX() + 14) + " " + (H.getZ() + 12));
		context.waitTicks(40);
		log("off camera: episode 6's rig before the move: " + cut(reading(SUB)));
		log("CARD: the land rig (taken down after episode 6's well) moved to the Frasch dome off camera");
		server.runCommand("forceload add " + (FH.getX() - 20) + " " + (FH.getZ() - 20) + " " + (FH.getX() + 20) + " " + (FH.getZ() + 16));
		context.waitTicks(80);
		log("the Frasch hole's column at " + FH.toShortString() + ": " + server.computeOnServer(srv -> {
			StringBuilder b = new StringBuilder();
			String last = "";
			for (int y = FH.getY() + 2; y >= -10; y--) {
				String id = BuiltInRegistries.BLOCK.getKey(srv.overworld().getBlockState(new BlockPos(FH.getX(), y, FH.getZ())).getBlock()).getPath();
				if (!id.equals(last)) {
					b.append(" y").append(y).append(' ').append(id);
					last = id;
				}
			}
			return b.toString();
		}));
		fraschPowerOff();
		stashJunk();
		for (String part : new String[] {"rig_substructure", "rig_mast", "rig_drawworks", "mud_tanks", "mud_pump", "mud_pump", "rig_drive_house", "top_drive", "bop_stack",
				"bop_accumulator", "mud_hopper", "stock_tank"}) {
			give("wildcatter:" + part, 1, "episode 6's rig part, carried to the dome off camera");
		}
		give("minecraft:hopper", 1, "made off camera");
		// set up at the dome through the client, as episode 6 built it at the deep field (unfilmed: the card covers it)
		placeBig("wildcatter:rig_substructure", F_SUB, Direction.NORTH);
		BlockPos front = F(1, 0, 6);
		rigPart("wildcatter:rig_mast", front, F_MAST);
		rigPart("wildcatter:rig_drawworks", front, F_DRAW);
		rigPart("wildcatter:mud_tanks", F_TANKS, F_TANKS);
		rigPart("wildcatter:mud_pump", F_PUMP1, F_PUMP1);
		rigPart("wildcatter:mud_pump", F_PUMP2, F_PUMP2);
		rigPart("wildcatter:rig_drive_house", F_HOUSE, F_HOUSE);
		placeBig("wildcatter:bop_accumulator", F_ACCUM, Direction.NORTH);
		placeBig("wildcatter:mud_hopper", F_MHOPPER, Direction.SOUTH);
		putBlock("minecraft:hopper", F_MHOPPER.above(3));
		hold(item("wildcatter:top_drive"));
		reach(F_TANKS);
		useOn(F_TANKS, faceToward(F_TANKS));
		context.waitTicks(6);
		rigPart("wildcatter:bop_stack", F(1, 0, 6), F_BOP);
		placeBig("wildcatter:stock_tank", F_DIESEL, Direction.NORTH);
		// power, water and the diesel line, off camera: the drive house on the dome's step-down (4.16 kV), the mud hopper and a water pump
		// at the tanks on its unit substation (480 V), a pipe from the diesel tank to the mud tanks
		layOff8("wildcatter:cable_mv", F_RIG_MV, "the drive house's 4.16 kV off the step-down");
		layOff8("wildcatter:cable_industrial", F_RIG_LV_HOPPER, "480 V to the mud hopper");
		BlockPos wbox = pumpSet(F_WATER, Direction.SOUTH);
		// the tanks' water pipe is laid in oilMud, once the empty tanks are switched to OIL MUD (dry 19: piped here, the pump filled them
		// with 60 m3 of water, and the sneak-click on full tanks only asks to dump them)
		layOff8("wildcatter:cable_industrial", F_RIG_LV_PUMP, "480 V to the tanks' water pump's terminal box (" + wbox.toShortString() + ")");
		layOff8("wildcatter:gas_line", F_RIG_DIESEL, "diesel, the tank to the mud tanks");
		mark("rig at the dome: " + reading(F_SUB) + " | tanks " + reading(F_TANKS) + " | house " + reading(F_HOUSE));
	}

	private void layOff8Air(List<BlockPos> cells, String why) {
		server.computeOnServer(srv -> {
			for (BlockPos q : cells) {
				srv.overworld().setBlock(q, Blocks.AIR.defaultBlockState(), 3);
			}
			return null;
		});
		log("off camera: " + cells.size() + " cells taken up (" + why + ")");
	}

	/** Episode 3's lease: its separator (facing east, back end west), the pumpjack over the oil wellhead east of it. */
	static final BlockPos LEASE_SEP = L(21, 1, -8), LEASE_JACK = L(25, 1, -7);
	/** The produced-water tank (facing east: cells x -690..-687, z 859..862), north-west of the separator, clear of the flare's pipe. */
	static final BlockPos LEASE_WTANK = L(14, 1, -12);
	/** The water side: off the west face of the separator's back cell, layer 0 (docs/ports.md), north a cell, west to the tank's east face;
	 *  never beside the oil run (x -685..-684, z 864..866) nor the flare's pipe (x -683, z 861). */
	static final List<BlockPos> LEASE_WATER = List.of(L(17, 1, -8), L(17, 1, -9), L(16, 1, -9), L(15, 1, -9));

	/**
	 * The lease restarted (Tim, 2026-12-05: on camera). Episode 3 never piped the separator's water side, so its produced water filled it and
	 * it shut the lease in (SeparatorBlockEntity: "SHUT IN: water has nowhere to go"); the pumpjack's flowline stands full behind it. The fix
	 * on camera: a water tank and its pipe; the separator then takes the flowline's crude through to the crude tank and the topping unit.
	 */
	private void leaseFix(int n) {
		// the lease (episode 3's site, 400 m west of the works) is in no force-load: its chunks loaded while the crude unit runs, as a crew
		// there would keep it running (dry 18, 19: the unit stood still with the player at the dome); removed after the oil mud
		server.runCommand("forceload add " + L(-24, 0, -24).getX() + " " + L(-24, 0, -24).getZ() + " " + L(40, 0, 32).getX() + " " + L(40, 0, 32).getZ());
		context.waitTicks(40);
		log("the lease before: separator " + cut(reading(LEASE_SEP)) + " | pumpjack " + cut(reading(LEASE_JACK)) + " | crude tank " + cut(reading(CRUDE_TANK))
				+ " | column " + cut(reading(COLUMN)) + " | diesel tank " + cut(reading(DIESEL_TANK)));
		if (!reading(LEASE_SEP).contains("SHUT IN")) {
			log("FAILED: the lease's separator is not shut in (the beat's premise): " + cut(reading(LEASE_SEP)));
			throw new IllegalStateException("lease separator not shut in");
		}
		BlockState wt = block("wildcatter:water_tank").defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
		footprintCheck(LEASE_WTANK, wt, "the lease's produced-water tank");
		give("wildcatter:water_tank", 1, "made off camera");
		give("wildcatter:gas_line", LEASE_WATER.size(), "steel pipe, made off camera");
		survival();
		standAt(L(19, 1, -12), Vec3.atCenterOf(LEASE_SEP));
		context.waitTicks(wanted(n, "lease_fix") ? 40 : 3);
		startFilm(n, "lease_fix");
		cue("L01");
		at(0.03);
		meter(LEASE_SEP);
		placeBig("wildcatter:water_tank", LEASE_WTANK, Direction.EAST);
		reach(LEASE_WATER.get(1));
		for (BlockPos q : LEASE_WATER) {
			pipeAt(q);
		}
		context.waitTicks(40);
		meter(LEASE_SEP);
		settle();
		stopFilm();
		if (reading(LEASE_SEP).contains("SHUT IN")) {
			log("FAILED: the separator still shut in with its water side piped: " + cut(reading(LEASE_SEP)) + " | tank " + cut(reading(LEASE_WTANK)));
			throw new IllegalStateException("lease separator still shut in");
		}
		sprint(() -> litres(CRUDE_TANK) > 0, 2400, "the flowline's crude through the separator");
		log("the lease after the fix: separator " + cut(reading(LEASE_SEP)) + " | water tank " + cut(reading(LEASE_WTANK)) + " | crude tank " + cut(reading(CRUDE_TANK))
				+ " | column " + cut(reading(COLUMN)));
	}

	/** A bucket of diesel from the lease's tank (on camera), then the tanks switched to oil mud (empty), the diesel poured, the water to
	 *  80/20, the OBM package through the hopper. */
	private void oilMud(int n) {
		int buckets = 1;   // 80/20: a bucket of diesel and a quarter of water make 1.25 m3 of oil mud, enough to drill on with one package bag
		log("the crude unit before the wait: tank " + cut(reading(CRUDE_TANK)) + " | skid " + cut(reading(SKID)) + " | column " + cut(reading(COLUMN)) + " | heater "
				+ cut(reading(HEATER)) + " | diesel tank " + cut(reading(DIESEL_TANK)));
		if (litres(DIESEL_TANK) < buckets * 1000) {
			double sec = sprint(() -> litres(DIESEL_TANK) >= buckets * 1000, 80000, "the crude unit making a bucket of diesel");
			log("the crude unit after the wait: tank " + cut(reading(CRUDE_TANK)) + " | column " + cut(reading(COLUMN)) + " | heater " + cut(reading(HEATER))
					+ " | diesel tank " + cut(reading(DIESEL_TANK)));
			if (litres(DIESEL_TANK) < buckets * 1000) {
				log("FAILED: the crude unit made no bucket of diesel in " + Math.round(sec / 60) + " min (its tank " + litres(DIESEL_TANK) + " L)");
				throw new IllegalStateException("no bucket of diesel at the lease");
			}
			log(String.format(Locale.ROOT, "CARD: the crude unit's diesel tank filled to a bucket off camera (%.0f min)", sec / 60));
		}
		give("minecraft:bucket", buckets, "an empty bucket");
		survival();
		standAt(DIESEL_TANK.offset(-2, 0, 5), Vec3.atCenterOf(DIESEL_TANK));
		context.waitTicks(wanted(n, "lease_diesel") ? 40 : 3);
		startFilm(n, "lease_diesel");
		cue("L02");
		at(0.05);
		meter(COLUMN);
		meter(DIESEL_TANK);
		hold(Items.BUCKET);
		useOn(DIESEL_TANK, faceToward(DIESEL_TANK));
		mark("bucket: diesel buckets " + carried("wildcatter:diesel_bucket") + " | " + reading(DIESEL_TANK));
		settle();
		stopFilm();
		if (carried("wildcatter:diesel_bucket") < buckets) {
			log("FAILED: no diesel bucket filled at the lease's tank: " + cut(reading(DIESEL_TANK)));
			throw new IllegalStateException("diesel not drawn");
		}
		log("CARD: the diesel carried to the Frasch dome off camera");
		// the cover is drilled on fresh water mud first (option B, Tim 2026-12-05): one bucket makes 1.25 m3 of oil mud, about 15 m of hole at
		// 80 L a metre (Tuning.LAND_RIG_MUD_PER_BLOCK), so the change to oil mud comes for the last section into the caprock (frDrill)
		layOff8("wildcatter:pipe", F_RIG_WATER, "the tanks' water, the pump's discharge on its top to the tanks");
		sprint(() -> mudWater() >= 40, 12000, "the mud tanks filling with fresh water");
		log("water mud: " + cut(reading(F_SUB)) + " | water pump " + cut(reading(F_WATER)));
		if (mudWater() < 40) {
			log("FAILED: the mud tanks did not fill with water: " + cut(reading(F_SUB)));
			throw new IllegalStateException("no water mud");
		}
		server.runCommand("forceload remove " + L(-24, 0, -24).getX() + " " + L(-24, 0, -24).getZ() + " " + L(40, 0, 32).getX() + " " + L(40, 0, 32).getZ());
	}

	/** The hole: the dome's cover drilled on fresh water mud, the change to oil mud ten metres above the caprock (the water mud dumped, the
	 *  tanks switched, the lease's diesel and the OBM package), then on oil mud (oil_mud_drilling) into the caprock, stopped at the console. */
	private void frDrill(int n) {
		int buckets = 1;
		// the caprock's top, read once before the hole is drilled (dry 22: read again after drilling, the cased column no longer showed it)
		int cap = capTop();
		// the rig's depth at the caprock's top: dry 22 read 41 m down with the bottom at y 24, so y = FH.y - 1 - depth (FH at y 66, ground 64)
		int capDepth = FH.getY() - 1 - cap;
		// one bucket's oil mud drilled 23 m before NO MUD in dry 22 (43 m to 66 m down, the water pump keeping 80/20); the change of mud set so
		// it runs out in the caprock, and the console stopped at the first caprock under the bit
		int changeDepth = capDepth + 1 - OIL_MUD_REACH_M;
		log("the hole's plan: caprock top y " + cap + " (" + capDepth + " m down), the change of mud at " + changeDepth + " m down");
		log("the caprock beside the hole (x+1), y " + cap + " down: " + server.computeOnServer(srv -> {
			StringBuilder sb = new StringBuilder();
			for (int y = cap; y >= cap - 7; y--) {
				sb.append(y).append(' ').append(BuiltInRegistries.BLOCK.getKey(srv.overworld().getBlockState(new BlockPos(FH.getX() + 1, y, FH.getZ())).getBlock()).getPath()).append("; ");
			}
			return sb.toString();
		}));
		standAt(F(3, 6, -2), Vec3.atCenterOf(F(-1, 7, 1)));
		context.waitTicks(wanted(n, "fr_drill") ? 40 : 3);
		startFilm(n, "fr_drill");
		cue("F02");
		click(F_CONSOLE);
		mark("drilling: " + reading(F_SUB));
		settle();
		stopFilm();
		// the cover on water mud; the player stays at the console, hand empty and aimed, and stops it the tick the depth is reached (dry 23: a
		// click that first walked into reach and cleared the hand let the rig make 7 m more)
		armConsole();
		// polled every tick at the game's own pace, not sprinted: sprint() checks only every 100 ticks (5 s of drilling), and bfs08-fr2 ran
		// from 0 to 43 m, the caprock's top, between two checks
		long w0 = server.computeOnServer(srv -> srv.overworld().getGameTime());
		for (int i = 0; i < 12000 && rigDepth() < changeDepth; i++) {
			context.waitTick();
			if (i % 400 == 0) {
				plantCare();
				log("drilling the cover on water mud: " + rigDepth() + " m down of " + changeDepth);
			}
		}
		pressConsole();
		long w1 = server.computeOnServer(srv -> srv.overworld().getGameTime());
		log(String.format(Locale.ROOT, "off camera: %.0f s of game time (drilling the cover on water mud to the change of mud)", (w1 - w0) / 20.0));
		log("stopped for the change of mud at " + rigDepth() + " m down (" + holeBottom(FH) + "): " + cut(reading(F_SUB)));
		if (rigDepth() >= capDepth || !reading(F_SUB).contains("stopped")) {
			log("FAILED: the change of mud not made above the caprock: " + rigDepth() + " m down | " + cut(reading(F_SUB)));
			throw new IllegalStateException("change of mud not above the caprock");
		}
		// the change of mud system (rigs change mud partway down): the water mud dumped, the tanks switched to oil mud, the lease's diesel
		// poured, the OBM package through the hopper
		standAt(F(4, 0, -12), Vec3.atCenterOf(F_TANKS));
		context.waitTicks(wanted(n, "oil_mud") ? 40 : 3);
		startFilm(n, "oil_mud");
		cue("M05");
		reach(F_TANKS);
		for (int k = 0; k < 4 && !reading(F_SUB).contains("OIL MUD"); k++) {
			sneakClick(F_TANKS);   // asks to dump, then dumps, then (the tanks empty) switches WATER / OIL MUD
		}
		mark("tanks: " + reading(F_SUB));
		reach(F_DIESEL);
		for (int i = 0; i < buckets; i++) {
			put(item("wildcatter:diesel_bucket"), F_DIESEL, faceToward(F_DIESEL));
		}
		mark("diesel tank: " + reading(F_DIESEL));
		standAt(F(10, 0, 8), Vec3.atCenterOf(F_MHOPPER.above(3)));
		context.waitTicks(6);
		openBlock(F_MHOPPER.above(3));
		shift(slotOf(item("wildcatter:obm_package"), 1));
		closeScreen();
		settle();
		stopFilm();
		if (!reading(F_SUB).contains("OIL MUD")) {
			log("FAILED: the tanks are not on OIL MUD after the dump and switch: " + cut(reading(F_SUB)));
			throw new IllegalStateException("tanks not on oil mud");
		}
		if (carried("wildcatter:diesel_bucket") > 0) {
			log("FAILED: the diesel bucket was not emptied into the rig's diesel tank: " + cut(reading(F_DIESEL)));
			throw new IllegalStateException("diesel bucket not emptied");
		}
		// the whole bucket into the mud tanks before drilling: the tanks' transfer pump takes the diesel off the rig's tank at 20 L/s
		// (RigSubstructureBlockEntity.takeDiesel) and the water pump tops it to 80/20, while the rig drills 80 L a metre at about 6 m/s on
		// oil mud. bfs08-fr3 drilled after 6 s, the tanks holding about 0.15 m3, the rig's tank still 980 L: 4 m, then NO MUD
		sprint(() -> reading(F_SUB).contains("ES ok") && litres(F_DIESEL) < 1 && oilWaterRatio() <= 81, 6000, "the bucket's diesel into the mud tanks, to 80/20, and the oil mud mixed");
		if (litres(F_DIESEL) >= 1 || !reading(F_SUB).contains("ES ok")) {
			log("FAILED: the bucket's diesel not all in the mud tanks at 80/20: rig's tank " + litres(F_DIESEL) + " L | " + cut(reading(F_SUB)));
			throw new IllegalStateException("oil mud not made up");
		}
		log("oil mud: " + cut(reading(F_SUB)) + " | hopper " + cut(reading(F_MHOPPER)) + " | water pump " + cut(reading(F_WATER)) + " | diesel " + cut(reading(F_DIESEL)));
		// on oil mud into the caprock (the quest ticks while it drills on oil mud)
		standAt(F(3, 6, -2), Vec3.atCenterOf(F(-1, 7, 1)));
		context.waitTicks(wanted(n, "fr_oil") ? 40 : 3);
		startFilm(n, "fr_oil");
		cue("M06");
		click(F_CONSOLE);
		mark("drilling on oil mud: " + reading(F_SUB));
		// the stop, inside this film: the depth read every tick and the console pressed the tick the bit reaches its mark in the caprock
		// (bfs08-take1: the depth was read only after the 8 s film, and the rig ran from 39 m to 54 m, into the halite under the caprock);
		// the rest of the cue shows the stopped rig and its readout. The mark: 3 m into the caprock (dry29 and fr4 stopped at 46 m, y 19)
		int stopDepth = capDepth + CAPROCK_STOP_M;
		armConsole();
		long s0 = server.computeOnServer(srv -> srv.overworld().getGameTime());
		int ticks = 0;
		for (; ticks < 6000 && rigDepth() < stopDepth && !reading(F_SUB).contains("NO MUD"); ticks++) {
			context.waitTick();
		}
		pressConsoleNow();
		long s1 = server.computeOnServer(srv -> srv.overworld().getGameTime());
		log(String.format(Locale.ROOT, "stopped in the caprock at %d m down (mark %d m, caprock top %d m): %d ticks (%.2f s of game time, game tick %d) after the oil-mud click | %s | %s",
				rigDepth(), stopDepth, capDepth, s1 - s0, (s1 - s0) / 20.0, s1, holeBottom(FH), cut(reading(F_SUB))));
		if (!reading(F_SUB).contains("stopped")) {
			log("FAILED: the rig not stopped at the caprock mark: " + cut(reading(F_SUB)));
			throw new IllegalStateException("rig not stopped at the caprock mark");
		}
		mark("stopped: " + holeBottom(FH) + " | " + reading(F_SUB));
		// the readout read again with the meter once stopped: the console's own message is the one its click made, and bfs08-frtest1 showed
		// 'drilling at 125 %' for the rest of the film with the rig stopped
		context.waitTicks(10);
		meter(F_CONSOLE);
		settle();
		stopFilm();
		// fr_stop: the stopped rig, its readout at the depth it stopped read with the meter (no drilling in it)
		startFilm(n, "fr_stop");
		cue("F03");
		context.waitTicks(20);
		meter(F_CONSOLE);
		mark("stopped: " + holeBottom(FH) + " | " + reading(F_SUB));
		settle();
		stopFilm();
		log("the hole: " + rigDepth() + " m down, " + holeBottom(FH) + " (caprock y " + cap + " and below) | " + cut(reading(F_SUB)));
		String b = holeBottom(FH);
		// the wellhead melts only native sulfur within its reach of the hole's bottom (FraschWellheadBlockEntity.nearestSulfur): a bottom in
		// barren calcite is good only with sulfur round it (dry 25 stopped in sulfur at y 19, dry 26 in calcite at y 19, sulfur at y 20 and 22).
		// Read before the quest wait, so a quest failure still logs it (dry 27)
		int sulfur = sulfurInReach(FH);
		log("the hole's bottom " + b + ": " + sulfur + " native sulfur blocks within " + dev.wildcatter.Tuning.FRASCH_REACH + " blocks of it");
		// the hole's own checks before the quest wait, so a hole short of the caprock fails as that (bfs08-ckpt1: the quest failure hid it)
		if (!(b.startsWith("calcite") || b.startsWith("sulfur_ore"))) {
			log("FAILED: the hole's bottom is not in the caprock: " + b + " | " + cut(reading(F_SUB)));
			throw new IllegalStateException("the hole's bottom is not in the caprock: " + b);
		}
		if (sulfur == 0) {
			log("FAILED: no native sulfur within the wellhead's reach of the hole's bottom: " + b);
			throw new IllegalStateException("no sulfur in reach of the hole's bottom: " + b);
		}
		waitQuest("oil_mud");
	}

	/** The native sulfur blocks within the Frasch wellhead's reach of a cased hole's bottom, counted as the wellhead looks for them. */
	private int sulfurInReach(BlockPos top) {
		return server.computeOnServer(srv -> {
			var level = srv.overworld();
			BlockPos at = top.below();
			while (level.getBlockState(at).is(WildcatterBlocks.CASING) && at.getY() > level.getMinY()) {
				at = at.below();
			}
			int r = dev.wildcatter.Tuning.FRASCH_REACH, count = 0;
			for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r))) {
				if (p.distSqr(at) <= r * r && level.getBlockState(p).is(dev.wildcatter.ore.OreBlocks.block(dev.wildcatter.ore.Ore.SULFUR))) {
					count++;
				}
			}
			return count;
		});
	}

	/** The oil mud's oil share, % (the rig's readout "OIL MUD 80/20"); 100 if it has none. */
	private int oilWaterRatio() {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("OIL MUD (\\d+)/(\\d+)").matcher(reading(F_SUB));
		return m.find() ? Integer.parseInt(m.group(1)) : 100;
	}

	/** The metres planned on oil mud, from the change of mud to the caprock's top. The rig takes 80 L of mud a metre (LAND_RIG_MUD_PER_BLOCK,
	 *  the same on water or oil mud), so one bucket's 1,000 L of diesel made up to 80/20 with the OBM package is about 1.3 m3: about 16 m,
	 *  once all of it is in the tanks (frDrill now waits for that). The short reaches before (bfs08-ckpt1: 10 m; bfs08-fr3: 4 m) were the
	 *  rig drilling at about 6 m/s while the transfer pump was still taking the diesel at 20 L/s. The change of mud is planned 6 m above the
	 *  caprock (it stops about 1 m past its mark, and the stop in the caprock 3 m past the top): about 8 m on oil mud, half the bucket. */
	static final int OIL_MUD_REACH_M = 6;

	/** How far into the caprock the oil-mud film stops the bit, m below its top (dry29 and fr4: 46 m, y 19, with the top at 43 m). */
	static final int CAPROCK_STOP_M = 3;

	/** The driller's console in reach, the hand empty and the look on it: a press is then one tick. */
	private void armConsole() {
		reach(F_CONSOLE);
		emptyHand();
		face(Vec3.atCenterOf(F_CONSOLE), 4);
	}

	/** The console pressed this tick, no head turn (armConsole first; useOn turns the head over 8 ticks first, and bfs08-frtest1's caprock
	 *  stop ran 2 m past its mark on oil mud, about 0.4 m a tick). */
	private void pressConsoleNow() {
		Direction side = faceToward(F_CONSOLE);
		context.runOnClient(c -> {
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(F_CONSOLE).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5)), side, F_CONSOLE, false);
			if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
				c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
			}
		});
		context.waitTicks(2);
		mark("console: " + reading(F_SUB));
	}

	/** The console pressed at once (armConsole first). */
	private void pressConsole() {
		useOn(F_CONSOLE, faceToward(F_CONSOLE));
		mark("console: " + reading(F_SUB));
	}

	/** The rig's depth, m, as it reads it ("N m down"). */
	private int rigDepth() {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) m down").matcher(reading(F_SUB));
		return m.find() ? Integer.parseInt(m.group(1)) : 0;
	}


	/** The top of the caprock in the column at (x, z). */
	private int capTopAt(int x, int z) {
		return server.computeOnServer(srv -> {
			for (int y = FG + 1; y > -60; y--) {
				String id = BuiltInRegistries.BLOCK.getKey(srv.overworld().getBlockState(new BlockPos(x, y, z)).getBlock()).getPath();
				if (id.equals("calcite") || id.equals("sulfur_ore")) {
					return y;
				}
			}
			return -64;
		});
	}

	/** The hole's bottom y (999 before it is drilled). */
	private int holeY() {
		String b = holeBottom(FH);
		return b.contains(" at y ") ? Integer.parseInt(b.substring(b.lastIndexOf(' ') + 1)) : 999;
	}

	/** The mud tanks' water, m3, as the rig reads it ("mud water N of 60 m3"). */
	private int mudWater() {
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("mud water (\\d+) of").matcher(reading(F_SUB));
		return m.find() ? Integer.parseInt(m.group(1)) : 0;
	}

	/** The top of the caprock under the hole (the highest calcite or sulfur in its column). */
	private int capTop() {
		return server.computeOnServer(srv -> {
			for (int y = FH.getY(); y > -60; y--) {
				String id = BuiltInRegistries.BLOCK.getKey(srv.overworld().getBlockState(new BlockPos(FH.getX(), y, FH.getZ())).getBlock()).getPath();
				if (id.equals("calcite") || id.equals("sulfur_ore")) {
					return y;
				}
			}
			return -64;
		});
	}

	private void frCraft(int n) {
		ensureTable8();
		give("wildcatter:gas_line", 3, "made off camera");
		give("wildcatter:steel_ingot", 3, "made off camera");
		give("minecraft:lever", 1, "made off camera");
		atTable(n, "frasch_craft", 3000, T8);
		openBlock(T8);
		cue("F04");
		tableCraftBy(by(0.8), 3, new String[] {"PPP", "SVS", " S "}, keys('P', item("wildcatter:gas_line"), 'S', item("wildcatter:steel_ingot"), 'V', Items.LEVER), 1, "Frasch wellhead");
		closeScreen();
		settle();
		stopFilm();
	}

	private void frPlace(int n) {
		// the rig taken down off the hole (off camera), the bleed well's hole drilled off camera into the same caprock
		rigDownF();
		log("CARD: the rig taken down off the hole, off camera; the hole's casing stays: " + holeBottom(FH));
		int top = capTopAt(F_BLEED.getX(), F_BLEED.getZ());
		server.computeOnServer(srv -> {
			var level = srv.overworld();
			for (int y = FG; y >= top; y--) {
				level.setBlock(new BlockPos(F_BLEED.getX(), y, F_BLEED.getZ()), block("wildcatter:casing").defaultBlockState(), 3);
			}
			return null;
		});
		log("CARD: the bleed water well's hole drilled off camera at " + F_BLEED.toShortString() + " to y " + top + ": bottom " + holeBottom(F_BLEED));
		for (String id : new String[] {"frasch_water_heater", "lift_air_compressor", "sulfur_vat", "disposal_wellhead"}) {
			give("wildcatter:" + id, 1, "made off camera");
		}
		standAt(F(-4, 0, 6), Vec3.atCenterOf(FH));
		context.waitTicks(wanted(n, "frasch_place") ? 60 : 3);
		startFilm(n, "frasch_place");
		cue("F05");
		// it faces away from where the player looks (FraschWellheadBlock: the look's opposite) and offers molten sulfur on the side it faces;
		// its other sides take the heater and the compressor: facing east (the vat's side), the player stands east of it looking west (dry 25:
		// placed looking east, it faced west onto the hot-water pipe: NO HOT WATER)
		placeLooking("wildcatter:frasch_wellhead", FH, Direction.WEST);
		mark("wellhead: " + state(FH) + " | " + reading(FH));
		if (!state(FH).is(block("wildcatter:frasch_wellhead")) || state(FH).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) != Direction.EAST) {
			log("FAILED: the Frasch wellhead not facing east (its sulfur side to the vat): " + state(FH));
			throw new IllegalStateException("Frasch wellhead facing: " + state(FH));
		}
		placeBig("wildcatter:sulfur_vat", F_VAT, Direction.NORTH);
		placeBig("wildcatter:frasch_water_heater", F_HEATER, Direction.NORTH);
		placeBig("wildcatter:lift_air_compressor", F_AIR, Direction.NORTH);
		putBlock("wildcatter:disposal_wellhead", F_BLEED);
		settle();
		stopFilm();
		layOff8("wildcatter:gas_line", F_MOLTEN, "molten sulfur to the vat");
		layOff8("wildcatter:gas_line", F_HOT, "hot water and lift air, the heater and the compressor to the wellhead");
		BlockPos dpipe = deliveryPipe().get(0);
		BlockPos burner = F(-12, 0, 3);
		int gy = Math.max(DG, FG) + 10;
		layOff8("wildcatter:gas_line", path(dpipe.above(), new BlockPos(dpipe.getX(), gy, dpipe.getZ()), new BlockPos(burner.getX(), gy, dpipe.getZ()), new BlockPos(burner.getX(), gy,
				burner.getZ()), burner), "pipeline gas from episode 7's delivery station to the heater's burner, about 200 m");
		// the dome's 480 V: one feeder off the unit substation along z -6 with three motor branches tapped off it (the compressor at x -12, the
		// heater's water pump at x -14, the heater and its 75 kW charge pump at its end). Dry 26: all of it in the default 2 AWG (115 A), the
		// feeder carrying the heater's charge pump and then the compressor's 861 A start: it burned open, the charge pump and the compressor
		// both NO POWER. The feeder and the heater's leg in 500 kcmil (380 A): full load about 113 + 166 + 54 A, 125 % of the largest motor
		// plus the rest is 375 A (NEC 430.24). Each branch gets its own three-pole breaker at its tap, sized at 250 % of its motor's
		// full-load current, the next frame up (NEC 430.52): the compressor 400 A, the charge pump 400 A, the water pump 225 A (its branch
		// in 4/0 for it). A smaller frame trips on the motor's start (BreakerBlockEntity's curve: 2 x for 4 s, a start 2 s at 5 to 6 x).
		int ry = F_LV.getY() + 8;
		int zf = F(0, 0, -6).getZ(), zb = zf + 1;   // the feeder's line, and each branch's first cell south of it: its breaker
		List<BlockPos> feeder = path(F_LV.above(), new BlockPos(F_LV.getX(), ry, F_LV.getZ()), new BlockPos(F_LV.getX(), ry, zf),
				new BlockPos(F(-17, 0, 0).getX(), ry, zf), new BlockPos(F(-17, 0, 0).getX(), ry, F(0, 0, -4).getZ()), F(-17, 0, -4));
		layOff8("wildcatter:cable_industrial", feeder, "480 V to the heater");
		// F_LV, the cell on the unit substation's 480 V port, is the rig's old run's first cell, kept when the rig came down (rigDownF): it is
		// the feeder's head and carries all of it (dry 27: left at 2 AWG, it burned open about 10 s into the charge pump's start, with the
		// 500 kcmil after it whole)
		List<BlockPos> head = new ArrayList<>(feeder);
		head.add(0, F_LV);
		sizeCables(head, dev.wildcatter.energy.ConductorSize.KCMIL_500);
		List<BlockPos> air = path(new BlockPos(F(-12, 0, 0).getX(), ry, zf), new BlockPos(F(-12, 0, 0).getX(), ry, F(0, 0, -4).getZ()), F(-12, 0, -4));
		layOff8("wildcatter:cable_industrial", air, "480 V to the compressor");
		sizeCables(air, dev.wildcatter.energy.ConductorSize.KCMIL_500);
		BlockPos hbox = pumpSet(F_HPUMP, Direction.NORTH);
		layOff8("wildcatter:pipe", List.of(F_HPUMP.above()), "the heater's water, the pump's discharge on its top against the heater");
		List<BlockPos> wbranch = path(new BlockPos(F_HPUMP.getX(), ry, zf), new BlockPos(F_HPUMP.getX(), ry, F_HPUMP.getZ()),
				new BlockPos(hbox.getX(), ry, F_HPUMP.getZ()), hbox);
		layOff8("wildcatter:cable_industrial", wbranch, "480 V to the heater's water pump's terminal box");
		List<BlockPos> wdrop = wbranch.subList(1, wbranch.size());   // its first cell is the feeder's, which stays 500 kcmil (dry 27 sized it 4/0)
		sizeCables(wdrop, dev.wildcatter.energy.ConductorSize.AWG_4_0);
		cableSizes("the Frasch feeder (unit substation to the heater)", head, dev.wildcatter.energy.ConductorSize.KCMIL_500);
		cableSizes("the compressor's branch", air, dev.wildcatter.energy.ConductorSize.KCMIL_500);
		cableSizes("the heater's water pump's branch", wdrop, dev.wildcatter.energy.ConductorSize.AWG_4_0);
		branchBreaker(new BlockPos(F(-12, 0, 0).getX(), ry, zb), 400, "the lift air compressor (110 kW)");
		branchBreaker(new BlockPos(F(-17, 0, 0).getX(), ry, zb), 400, "the heater's charge pump (75 kW)");
		branchBreaker(new BlockPos(F_HPUMP.getX(), ry, zb), 225, "the heater's water pump (37 kW)");
		log("Frasch: wellhead " + cut(reading(FH)) + " | heater " + cut(reading(F_HEATER)) + " | air " + cut(reading(F_AIR)) + " | bleed " + cut(reading(F_BLEED)));
	}

	/** Each cable cell of a run read back: its conductor size. Logged; a cell not a cable, or of another size, fails the step. */
	private void cableSizes(String what, List<BlockPos> cells, dev.wildcatter.energy.ConductorSize want) {
		String bad = server.computeOnServer(srv -> {
			java.util.Map<String, Integer> seen = new java.util.TreeMap<>();
			StringBuilder wrong = new StringBuilder();
			for (BlockPos q : cells) {
				if (srv.overworld().getBlockEntity(q) instanceof dev.wildcatter.block.MultiCableBlockEntity c) {
					seen.merge(c.size().name(), 1, Integer::sum);
					if (c.size() != want) {
						wrong.append(' ').append(q.toShortString()).append(' ').append(c.size().name());
					}
				} else {
					seen.merge("not a cable", 1, Integer::sum);
				}
			}
			System.out.println("[bfs08] " + what + ": " + cells.size() + " cells, sizes " + seen);
			return wrong.toString();
		});
		if (!bad.isEmpty()) {
			log("FAILED: " + what + " not all " + want.name() + ":" + bad);
			throw new IllegalStateException(what + " cable sizes:" + bad);
		}
	}

	/** A 480 V three-pole breaker in a branch's run, off camera: it takes the cable's cell, its line side north (the feeder), and is set to
	 *  {@code amps} the way a player sets one (each sneak-click steps its trip). Fails if it is not closed at that rating. */
	private void branchBreaker(BlockPos cell, int amps, String what) {
		set(cell, block("wildcatter:breaker_3p_industrial").defaultBlockState().setValue(dev.wildcatter.block.BreakerBlock.FACING, Direction.SOUTH));
		String r = server.computeOnServer(srv -> {
			if (!(srv.overworld().getBlockEntity(cell) instanceof dev.wildcatter.block.BreakerBlockEntity b)) {
				return "no breaker";
			}
			for (int i = 0; i < 8 && b.rating() != amps; i++) {
				b.nextRating();
			}
			b.setSwitch(true);
			dev.wildcatter.circuit.CircuitManager.markDirty(srv.overworld());
			return b.rating() == amps && b.closed() ? "ok" : "rating " + b.rating() + (b.closed() ? "" : ", open");
		});
		log("off camera: a " + amps + " A three-pole breaker for " + what + " at " + cell.toShortString() + ": " + r);
		if (!r.equals("ok")) {
			log("FAILED: the breaker for " + what + ": " + r);
			throw new IllegalStateException("breaker for " + what + ": " + r);
		}
	}

	private void frRun(int n) {
		boolean probed = false;
		for (int i = 0; i < 120 && !reading(FH).contains("lifting"); i++) {
			context.waitTicks(20);
			if (i % 10 == 0) {
				log("Frasch waiting: " + cut(reading(FH)) + " | heater " + cut(reading(F_HEATER)) + " | air " + cut(reading(F_AIR)) + " | delivery " + cut(reading(delivery())));
			}
			if (!probed && reading(F_HEATER).contains("NO POWER") && i > 0) {
				// the 480 V lost (dry 26, dry 27): the feeder read from the unit substation out, once, as found
				probed = true;
				int ry = F_LV.getY() + 8, zf = F(0, 0, -6).getZ();
				log("Frasch 480 V lost: unit substation " + reading(F_UNIT) + " | its 480 V cell " + reading(F_LV) + " | up " + reading(F_LV.above())
						+ " | feeder top " + reading(new BlockPos(F_LV.getX(), ry, F_LV.getZ())) + " | at the compressor's tap " + reading(new BlockPos(F(-12, 0, 0).getX(), ry, zf))
						+ " | breakers: air " + reading(new BlockPos(F(-12, 0, 0).getX(), ry, zf + 1)) + "; heater " + reading(new BlockPos(F(-17, 0, 0).getX(), ry, zf + 1))
						+ "; water pump " + reading(new BlockPos(F_HPUMP.getX(), ry, zf + 1)) + " | step-down " + reading(F_XFMR));
			}
		}
		standAt(F(4, 0, 4), Vec3.atCenterOf(FH));
		context.waitTicks(wanted(n, "frasch_run") ? 40 : 3);
		startFilm(n, "frasch_run");
		cue("F06");
		meter(FH);
		settle();
		stopFilm();
		waitQuest("frasch");
		sprint(() -> false, 2400, "the vat filling two minutes");
		log("Frasch running: " + cut(reading(FH)) + " | vat " + cut(reading(F_VAT)) + " | heater " + cut(reading(F_HEATER)) + " | air " + cut(reading(F_AIR)));
	}

	/** One-off (BFS08_STEPS=pregen8, then BFS08_EXPORT): the works, the pole line from the yard, the Frasch dome and the 138 kV tap to it
	 *  generated and drawn at the film's render distance, so the takes never generate chunks. */
	private void pregen8() {
		log("heap max " + FilmGround.maxHeapMb() + " MB (the job's CLIENT_XMX should reach the JVM)");
		// every chunk within the render distance of every place a camera goes: the works, the pole line from the yard (x -480..-380,
		// z 990..1170) and the Frasch dome with the 138 kV tap to it (x -1090..-995, z 870..1090), generated server side
		int r = RD + 2;
		// the client drawn at 2 while the server generates (episode 7's 08d0c44a: at 32 the client's section builds fill the shared worker
		// pool the server's chunk generation waits on, and win2 deadlocked so), batches of 8; back to the film's distance for the views
		context.runOnClient(c -> {
			c.options.renderDistance().set(2);
			c.options.broadcastOptions();
		});
		context.waitTicks(100);
		long t0 = System.nanoTime();
		int done = FilmGround.generate(context, server, (-480 >> 4) - r, (990 >> 4) - r, (-380 >> 4) + r, (1170 >> 4) + r, 8, Bfs08Episode::log);
		done += FilmGround.generate(context, server, (-1090 >> 4) - r, (870 >> 4) - r, (-995 >> 4) + r, (1090 >> 4) + r, 8, Bfs08Episode::log);
		// the lease (separator, crude unit and diesel tank round -682, 74, 860): outside both boxes, and bfs08-take1's lease films had ground missing
		done += FilmGround.generate(context, server, (-720 >> 4) - r, (830 >> 4) - r, (-650 >> 4) + r, (900 >> 4) + r, 8, Bfs08Episode::log);
		context.runOnClient(c -> {
			c.options.renderDistance().set(RD);
			c.options.broadcastOptions();
		});
		log(String.format(Locale.ROOT, "pregen8: %d chunks generated or loaded in %.0f s; heap peak %d MB", done, (System.nanoTime() - t0) / 1e9, FilmGround.peak()));
		spectator();
		int[][] at = {{-420, 1110}, {-436, 1030}, {-1073, 1064}, {-682, 860}};
		for (int[] a : at) {
			stand(a[0] + 0.5, 110, a[1] + 0.5, 0, 30);
			long t1 = System.nanoTime();
			int[] w = FilmGround.waitDrawn(context, 6000, 40, FilmGround.expectedChunks(RD), 600);
			log(String.format(Locale.ROOT, "pregen8 view at %d %d: %d ticks, %.0f s, %d chunks on the client (expected %d); heap peak %d MB", a[0], a[1], w[0],
					(System.nanoTime() - t1) / 1e9, w[1], FilmGround.expectedChunks(RD), FilmGround.peak()));
		}
		// the works table at ground level (bfs08-take2 and take3: scint's draw wait ran out there twice, 22-23 sections never built, the
		// nearest 45 m away), drawn here first, the way the lease is
		stand(-461.5, 66, 1064.5, 0, 10);
		long t2 = System.nanoTime();
		int[] w2 = FilmGround.waitDrawn(context, 6000, 40, FilmGround.expectedChunks(RD), 600);
		log(String.format(Locale.ROOT, "pregen8 view at the works table (-462 66 1065, ground level): %d ticks, %.0f s, %d chunks on the client (expected %d), %d of %d visible sections without a mesh; heap peak %d MB",
				w2[0], (System.nanoTime() - t2) / 1e9, w2[1], FilmGround.expectedChunks(RD), FilmGround.lastUncompiled, FilmGround.lastVisible, FilmGround.peak()));
		if (FilmGround.lastUncompiled > 0) {
			log("pregen8: unbuilt at the works table, marked dirty once: " + nudgeUnbuilt(new Vec3(-461.5, 66, 1064.5), 12));
			int[] w3 = FilmGround.waitDrawn(context, 1200, 40, FilmGround.expectedChunks(RD), 600);
			log(String.format(Locale.ROOT, "pregen8: the works table after the marking: %d ticks, %d of %d visible sections without a mesh", w3[0],
					FilmGround.lastUncompiled, FilmGround.lastVisible));
		}
		survival();
	}

	private void views8() {
		spectator();
		server.runCommand("time set 6000");
		for (String[] v : new String[][] {{"-10", "30", "-20", "30", "0", "15", "acid"}, {"60", "30", "45", "60", "0", "15", "coke"}, {"5", "25", "100", "20", "0", "65", "ammonia"},
				{"70", "25", "95", "46", "0", "65", "chlor"}}) {
			BlockPos from = K(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2])), to = K(Integer.parseInt(v[3]), Integer.parseInt(v[4]), Integer.parseInt(v[5]));
			double dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
			float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz))), pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
			server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d %.1f %.1f", from.getX(), from.getY(), from.getZ(), yaw, pitch));
			context.waitTicks(80);
			t.screenshot("bfs08-view-" + v[6]);
		}
		survival();
	}

	/**
	 * The opening (series brief: the title card by 0:45): where episode 7 left off, the combined cycle and its yard from high in the
	 * south-west at dawn (T01), then the bare ground east of it where the works go (T02). Cameras relative to their origins.
	 */
	private void open8(int n) {
		spectator();
		server.runCommand("time set 23500");
		droneAt(n, "title", C_HRSG, cam(-40.0, 34.0, -30.0, 0.0, 4.0, 0.0), cam(-12.0, 30.0, -44.0, 0.0, 4.0, 0.0), "T01");
		server.runCommand("time set 1500");
		droneAt(n, "works_site", K(30, 1, 40), cam(-30.0, 30.0, -50.0, 0.0, 0.0, 0.0), cam(8.0, 34.0, -62.0, 0.0, 0.0, 10.0), "T02");
		survival();
	}

	/**
	 * The end flights, filmed once the works and the Frasch well run: the works from the air (V01); the cold open's hook, low over the
	 * Frasch wellhead lifting sulfur (H01, used first in the cut, filmed here, never shown twice); the title card's footage over the works
	 * in the morning ("title"); and the outro from the dome toward the works at sunset ("outro").
	 */
	private void ends8(int n) {
		spectator();
		server.runCommand("time set 6000");
		droneAt(n, "view", K(40, 1, 40), cam(-40.0, 40.0, -40.0, 0.0, 4.0, 0.0), cam(-70.0, 46.0, 10.0, 0.0, 0.0, 0.0), "V01");
		server.runCommand("time set 1500");
		droneAt(n, "hook", FH, cam(-10.0, 5.0, 8.0, 0.0, 2.0, 0.0), cam(-6.0, 7.0, -6.0, 0.0, 2.0, 0.0), "H01");
		server.runCommand("time set 2500");
		droneAt(n, "title_card", K(40, 1, 40), cam(40.0, 36.0, 50.0, -10.0, 0.0, -10.0), cam(20.0, 42.0, 60.0, -20.0, 0.0, -15.0), "title");
		server.runCommand("time set 12100");
		droneAt(n, "outro", FH, cam(20.0, 26.0, 8.0, -40.0, 10.0, -10.0), cam(6.0, 22.0, 3.0, -90.0, 10.0, -20.0), "outro");
		survival();
	}

	/** The works' power read at one moment: the unit substation, the 480 V rack at its foot and far end, the dryer's box, the rectifier. */
	private void power8(String when) {
		context.waitTicks(20);
		java.util.function.Function<String, String> c = r -> r.length() > 520 ? r.substring(0, 520) : r;
		log("power8 (" + when + "): unit sub " + c.apply(reading(US8)) + " | rack foot " + c.apply(reading(K(46, RLV8, -3))) + " | rack at rz 85 " + c.apply(reading(K(46, RLV8, 85)))
				+ " | dryer box " + c.apply(reading(KN(77, 1, 40))) + " | rectifier " + c.apply(reading(K_RECT)) + " | nodes " + dev.wildcatter.circuit.CircuitManager.largestNodes);
		int[] pl = DPOLES[DPOLES.length - 1];
		int y0 = groundAt(pl[0], pl[1]) + 1;
		log("power8 (" + when + ") the rectifier's feed: at its box " + c.apply(state(K_DIST.get(0)).toString()) + " " + c.apply(reading(K_DIST.get(0))) + " | feed "
				+ c.apply(reading(K_DIST.get(1))) + " | the last pole's foot " + c.apply(state(new BlockPos(pl[0], y0, pl[1] + 1)).toString()) + " "
				+ c.apply(reading(new BlockPos(pl[0], y0, pl[1] + 1))) + " | riser A " + c.apply(state(new BlockPos(pl[0] - 1, y0, pl[1] + 1)).toString()) + " "
				+ c.apply(reading(new BlockPos(pl[0] - 1, y0, pl[1] + 1))) + " | riser A at the top " + c.apply(reading(new BlockPos(pl[0] - 1, y0 + 9, pl[1] + 1))));
		int[] p0 = DPOLES[0];
		int y1 = groundAt(p0[0], p0[1]) + 1;
		BlockPos e = DIST_OUT.get(DIST_OUT.size() - 1);
		for (BlockPos q : new BlockPos[] {Y_XFMR, Y_DISTB, DIST_OUT.get(0), e, new BlockPos(e.getX(), e.getY(), e.getZ() - 1), new BlockPos(e.getX(), 66, e.getZ() - 1),
				new BlockPos(e.getX(), 67, e.getZ() - 1), new BlockPos(p0[0], y1, p0[1] + 2), new BlockPos(p0[0], y1, p0[1] + 1), new BlockPos(p0[0] - 1, y1, p0[1] + 1),
				new BlockPos(p0[0] + 1, y1, p0[1] + 1), new BlockPos(p0[0], y1, p0[1] - 1), new BlockPos(p0[0] - 1, y1 + 10, p0[1])}) {
			log("power8 (" + when + ") feed " + q.toShortString() + ": " + state(q).getBlock() + " " + c.apply(reading(q)));
		}
	}

	private void finish8(int n) {
		log("episode 8 ends: quests " + questsDone());
	}

	/** The steps, BFS08_STEPS (comma list) picking some for working runs. */
	private static String[] stepList8() {
		String pick = System.getenv("BFS08_STEPS");
		String[] all = {"setup8", "survey8", "open8", "scint", "acidBook", "acidCraft", "acidPlace", "acidRun", "cokeBook", "cokeCraft", "cokePlace", "cokeRun", "nh3Book", "nh3Craft",
				"nh3Place", "nh3Run", "caBook", "caCraft", "caPlace", "caMistake", "caFix", "caRun", "muBook", "muCraft", "obmPlace", "obmRun", "rigMove", "leaseFix", "oilMud", "frBook", "frDrill",
				"frCraft", "frPlace", "frRun", "ends8", "endBook8", "views8", "finish8"};
		return pick == null || pick.isBlank() ? all : pick.split(",");
	}
}
