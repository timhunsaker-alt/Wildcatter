package dev.wildcatter.gametest;

import dev.wildcatter.WildcatterItems;
import dev.wildcatter.client.quest.QuestScreen;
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
 * Built From Scratch, episode 6 "Plastic and a deep well": Refining and plastic (the crude unit at the lease, diesel, the gas plant and the cracker
 * on busway before any cable, plastic and cables) and the land rig half of Oil and gas (the steam plant's switchgear on cable to a land rig on
 * the deep field east of the well: casing point, leak-off test, a kick killed through the choke), played through in survival in the world
 * episode 5 left (Bfs06Films plays episodes 3, 4 and 5's film code first, nothing filmed). Everything the player does goes through the client;
 * what is made or gathered off camera is given by command and logged, so the edit can label it; long waits run off camera on the server's
 * tick sprint, their game time logged. The layouts are the NeoForge proof scenes' (Bfs06Scenes). Each take is timed to its narration
 * (cue(), from ep06/targets.json). Films land in {@code build/scene-videos/bfs06__NN_<shot>.mov}; BFS_SHOTS picks shots by number or name.
 */
final class Bfs06Episode {
	private final Bfs06Films t;
	private final ClientGameTestContext context;
	private final TestServerContext server;
	private final Set<String> shots;
	private int bx, by, bz;
	private BlockPos table;
	private boolean filming;
	private String filmId = "";

	Bfs06Episode(Bfs06Films t) {
		this(t, pick());
	}

	Bfs06Episode(Bfs06Films t, Set<String> shots) {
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
		System.out.println("[bfs06] " + s);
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
		context.runOnClient(client -> {
			var o = client.options;
			o.applyGraphicsPreset(net.minecraft.client.GraphicsPreset.FANCY);
			o.renderDistance().set(RD);
			o.simulationDistance().set(12);
			o.particles().set(net.minecraft.server.level.ParticleStatus.ALL);
			o.bobView().set(false);
			o.fov().set(70);
			o.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);   // no 10 fps AFK cap through the long off-camera waits
			o.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY);
			// as episode 7 (FilmGround): block changes near the camera rebuilt at once (no holes in the ground while blocks are set), no
			// occlusion culling (whole 16 x 16 patches of levelled ground went missing), and the server told the new view distance
			o.prioritizeChunkUpdates().set(net.minecraft.client.PrioritizeChunkUpdates.NEARBY);
			client.smartCull = false;
			o.broadcastOptions();
		});
		correctionsHook();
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
		String[] steps = {"setup", "well5", "crudeBook", "crudeCraft", "crudePlace", "crudeTanks", "crudePower", "crudeRun", "dieselBook", "dieselBucket",
				"dieselSet", "pad", "gasBook", "gasPlace", "gasPower", "gasMistake", "gasRun", "plasticBook", "plasticPlace", "plasticPower", "plasticWait",
				"plasticRun", "cables", "seismograph", "switchgear", "cableRun", "rig", "drill", "kiln", "casing", "lot", "chokeBook", "choke", "barite",
				"kick", "kill", "ends"};
		Set<String> only = System.getenv("BFS06_STEPS") == null ? null : Set.of(System.getenv("BFS06_STEPS").split(","));   // working runs: some steps only
		for (int i = 0; i < steps.length; i++) {
			int n = i + 1;
			if (only != null && !only.contains(steps[i])) {
				continue;
			}
			log("step " + n + " " + steps[i]);
			boolean dead = context.computeOnClient(c -> c.player == null || c.player.isDeadOrDying());
			if (dead) {
				log("WARNING: the player died before step " + steps[i] + "; respawned (pocket lost)");
				context.runOnClient(c -> c.player.respawn());
				context.waitTicks(40);
				context.setScreen(() -> null);
			}
			try {
				switch (steps[i]) {
					case "setup" -> setup();
					case "well5" -> well5(n);
					case "crudeBook" -> book(n, "crude_book", "crude_unit", "P04", LEASE_TABLE);
					case "crudeCraft" -> crudeCraft(n);
					case "crudePlace" -> crudePlace(n);
					case "crudeTanks" -> crudeTanks(n);
					case "crudePower" -> crudePower(n);
					case "crudeRun" -> crudeRun(n);
					case "dieselBook" -> book(n, "diesel_book", "diesel", "P10", LEASE_TABLE);
					case "dieselBucket" -> dieselBucket(n);
					case "dieselSet" -> dieselSet(n);
					case "pad" -> pad(n);
					case "gasBook" -> book(n, "gas_book", "gas_plant", "P16", PAD_TABLE);
					case "gasPlace" -> gasPlace(n);
					case "gasPower" -> gasPower(n);
					case "gasMistake" -> gasMistake(n);
					case "gasRun" -> gasRun(n);
					case "plasticBook" -> book(n, "plastic_book", "plastic", "P22", PAD_TABLE);
					case "plasticPlace" -> plasticPlace(n);
					case "plasticPower" -> plasticPower(n);
					case "plasticWait" -> plasticWait(n);
					case "plasticRun" -> plasticRun(n);
					case "cables" -> cables(n);
					case "seismograph" -> seismograph(n);
					case "switchgear" -> switchgear(n);
					case "cableRun" -> cableRun(n);
					case "rig" -> rig(n);
					case "drill" -> drill(n);
					case "kiln" -> kiln(n);
					case "casing" -> casing(n);
					case "lot" -> lot(n);
					case "chokeBook" -> book(n, "choke_book", "choke_kill", "P41", RIG_TABLE);
					case "choke" -> choke(n);
					case "barite" -> barite(n);
					case "kick" -> kick(n);
					case "kill" -> kill(n);
					case "ends" -> ends(n);
					default -> {
					}
				}
			} catch (Throwable e) {
				log("step " + steps[i] + " FAILED: " + e);
				e.printStackTrace();
				if (System.getenv("BFS06_KEEP_GOING") != null) {   // dry runs: carry on to find the next step's trouble too
					climbing = false;
					pin = null;
					context.getInput().releaseKey(o -> o.keyShift);
					context.getInput().releaseKey(o -> o.keyJump);
					stopFilm();
					context.setScreen(() -> null);
					survival();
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
		}
		log("quests done: " + questsDone());
		log("final inventory: " + inventory());
		log("at the end, the gas chain: separator " + reading(SEP4) + " | gas plant " + reading(COMP));
		log("at the end, the steam plant: feed pump " + reading(Bfs05Episode.FEED) + " | plant " + reading(GEN) + " | starting set " + reading(Bfs05Episode.SMALL)
				+ " | its boiler " + reading(Bfs05Episode.BOILER) + " | its water pump " + reading(Bfs05Episode.PIPE));
		log("on-camera corrections (moved wrongly / too quickly while filming): " + correctionsFilming + "; off camera " + correctionsOff + "; heap peak "
				+ FilmGround.peak() + " MB of " + FilmGround.maxHeapMb());
		if (correctionsFilming > 0) {
			log("WARNING: " + correctionsFilming + " server corrections while filming: the take fails");
		}
	}

	/** The render distance the films are made at (BFS06_RD; 32 by default, as episode 7). */
	static final int RD = Integer.parseInt(System.getenv().getOrDefault("BFS06_RD", "32"));

	static volatile int correctionsFilming, correctionsOff, correctionsThisFilm;
	private static boolean correctionsHooked;
	static volatile boolean filmingNow;
	private long filmWall0;

	/** Counts the server's "moved wrongly" and "moved too quickly" lines (a correction the client then snaps to), in and out of films. */
	private void correctionsHook() {
		if (correctionsHooked) {
			return;
		}
		correctionsHooked = true;
		var ctx = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
		var a = new org.apache.logging.log4j.core.appender.AbstractAppender("bfs06-corrections", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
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
	static final BlockPos LDRY = L(11, 1, 1), LTURB = L(10, 1, 1), LBOIL = L(9, 1, 1), LFIRE = L(9, 0, 1), LPUMP = L(11, 1, 0), LWATER = L(11, 0, 0);
	/** The lease set's makeup water, from the pump's top over to the boiler's feed (its west side), as Bfs06Scenes.crudeUnit. */
	static final List<BlockPos> L_WATER_PIPE = List.of(L(11, 2, 0), L(10, 2, 0), L(9, 2, 0), L(8, 2, 0), L(8, 2, 1), L(8, 1, 1));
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
	/** The driller's console: a cell of the drill floor (the substructure's y 5) beside where the player stands on it, R(3, 6, -2). */
	static final BlockPos CONSOLE = R(2, 5, -2);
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
		filmId = String.format(Locale.ROOT, "bfs06__%02d_%s", n, name);
		int items = server.computeOnServer(srv -> {
			Vec3 at = sp(srv).position();
			return FilmGround.clearItems(srv.overworld(), new net.minecraft.world.phys.AABB(at, at).inflate(160, 96, 160));
		});
		if (items > 0) {
			log("off camera: " + items + " loose items taken away before " + filmId);
		}
		drawn("before " + filmId);
		clearReadout();
		context.waitTicks(2);
		correctionsThisFilm = 0;
		filmWall0 = System.nanoTime();
		filmingNow = true;
		// no chat while the camera rolls (Tim, 2026-12-03: "Quest done" lines sat on screen); the quest toasts stay
		context.runOnClient(c -> c.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN));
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
			context.runOnClient(c -> c.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.FULL));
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
		server.runCommand("gamemode survival @p");
		hud(true);
		context.waitTicks(5);
	}

	private void spectator() {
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
		server.runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", x, y, z, yaw, pitch));
		context.runOnClient(client -> {
			client.player.snapTo(x, y, z, yaw, pitch);
			client.player.setDeltaMovement(Vec3.ZERO);
		});
		context.waitTicks(3);
	}

	private void standAt(BlockPos feet0, Vec3 lookAt) {
		// a stand that cannot be stood in (in the air over a slope, inside a part): the ground's top in that column, or the nearest standable cell
		BlockPos feet = server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			if (FilmGround.standable(level, feet0)) {
				return feet0;
			}
			BlockPos top = new BlockPos(feet0.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet0.getX(), feet0.getZ()), feet0.getZ());
			if (Math.abs(top.getY() - feet0.getY()) <= 3 && FilmGround.standable(level, top)) {
				return top;
			}
			for (int r = 1; r <= 3; r++) {
				for (BlockPos q : BlockPos.betweenClosed(feet0.offset(-r, -2, -r), feet0.offset(r, 2, r))) {
					if (FilmGround.standable(level, q) && !nearRiser(q)) {
						return q.immutable();
					}
				}
			}
			return feet0;
		});
		if (!feet.equals(feet0)) {
			log("stand " + feet0.toShortString() + " cannot be stood in: " + feet.toShortString() + " instead");
		}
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
		// a full pocket drops what is given on the ground: what this episode no longer needs is put away first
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
		if (free < 4) {
			stashJunk(Items.BUCKET, item("wildcatter:drilling_rig"), item("wildcatter:pole_transformer_mv"), item("wildcatter:mv_wire_hot"), Items.REDSTONE,
					item("wildcatter:seismograph"), item("wildcatter:gsu_transformer"));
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

	private double[] mouse = {0, 0};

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
	private int glideTicks = 7, clickWait = 5;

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
	private Bfs06Films.Cam cam(double x, double y, double z, double tx, double ty, double tz) {
		return new Bfs06Films.Cam(x, y, z, tx, ty, tz);
	}

	/** A spectator drone move between two cameras, HUD hidden. */
	private void drone(int n, String name, Bfs06Films.Cam a, Bfs06Films.Cam b, int ticks) {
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
		String built = builtIn(x1, z1, x2, z2, top - 4, top + 40);
		int cells = server.computeOnServer(srv -> FilmGround.level(srv.overworld(), x1, z1, x2, z2, top, margin, BAND));
		log("site levelled off camera: x " + x1 + ".." + x2 + ", z " + z1 + ".." + z2 + " at ground top " + top + ", trees within " + margin
				+ " cleared, edges sloped 1 in 1 out to " + BAND + " (" + cells + " cells)" + skipped() + "; built before it: " + built);
		drawn("after levelling");
	}

	/** The columns the last FilmGround.level() left alone (their top cell held something built), for the log. */
	private static String skipped() {
		if (FilmGround.SKIPPED.isEmpty()) {
			return "";
		}
		StringBuilder b = new StringBuilder("; SKIPPED (built at the top cell, left alone): ");
		FilmGround.SKIPPED.forEach(c -> b.append(c.toShortString()).append("; "));
		return b.toString();
	}

	/**
	 * What an earlier episode built inside a box (anything not air and not natural ground), before a levelling or a placement there: the
	 * audit for the refilm (take 2's tank ground took episode 4's genset). "none" or a count and the first cells.
	 */
	private String builtIn(int x1, int z1, int x2, int z2, int y1, int y2) {
		return server.computeOnServer(srv -> {
			var level = srv.overworld();
			Map<String, Integer> by = new LinkedHashMap<>();
			List<String> first = new ArrayList<>();
			for (BlockPos p : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
				BlockState st = level.getBlockState(p);
				String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
				if (!st.isAir() && !FilmGround.natural(st)) {
					by.merge(id, 1, Integer::sum);
					if (first.size() < 12) {
						first.add(id + " " + p.toShortString());
					}
				}
			}
			return by.isEmpty() ? "none" : by + " (first: " + String.join(", ", first) + ")";
		});
	}

	/**
	 * Episode 4's gas genset at the well, re-checked as the mod checks it (GensetSkid's layout from its panel): its part cells, or a failed
	 * run if it no longer forms. Take 2's setup levelled its base frame to grass and its radiator and engine away; the set still read
	 * RUNNING until a reload, so its reading is no proof.
	 */
	private List<BlockPos> gensetFormed(String when) {
		String why = server.computeOnServer(srv -> {
			var level = srv.overworld();
			BlockState st = level.getBlockState(PANEL);
			if (!st.hasProperty(dev.wildcatter.block.GensetControlPanelBlock.FACING)) {
				return "no control panel at " + PANEL.toShortString() + " (" + st.getBlock() + ")";
			}
			var found = dev.wildcatter.block.GensetSkid.layout().check(level, PANEL, st.getValue(dev.wildcatter.block.GensetControlPanelBlock.FACING));
			if (found.parts() == null) {
				return "NOT BUILT, needs the " + found.missing();
			}
			return found.variant() == 1 ? null : "formed as the diesel set, not the gas set";
		});
		if (why != null) {
			log("FAILED: episode 4's genset at " + PANEL.toShortString() + " " + when + ": " + why);
			throw new IllegalStateException("episode 4's genset " + when + ": " + why);
		}
		List<BlockPos> cells = server.computeOnServer(srv -> {
			var level = srv.overworld();
			var found = dev.wildcatter.block.GensetSkid.layout().check(level, PANEL, level.getBlockState(PANEL).getValue(dev.wildcatter.block.GensetControlPanelBlock.FACING));
			java.util.Set<BlockPos> all = new java.util.LinkedHashSet<>();
			for (BlockPos part : found.parts()) {
				all.add(part.immutable());
				all.addAll(dev.wildcatter.multiblock.BigParts.cellsAt(level, part));
			}
			return new ArrayList<>(all);
		});
		log("episode 4's genset " + when + ": formed (gas), " + cells.size() + " cells, " + reading(PANEL));
		return cells;
	}

	static final int BAND = 16;

	/** Waits until the world in view is drawn (FilmGround.waitDrawn), and logs the wait. */
	private void drawn(String why) {
		long t0 = System.nanoTime();
		int[] w = FilmGround.waitDrawn(context, 1200, 20, FilmGround.expectedChunks(RD), 200);
		log(String.format(Locale.ROOT, "drawn %s: %d ticks, %.1f s, %d chunks on the client (expected %d), %d sections in view, %d without a mesh; heap peak %d MB",
				why, w[0], (System.nanoTime() - t0) / 1e9, w[1], FilmGround.expectedChunks(RD), FilmGround.lastVisible, FilmGround.lastUncompiled, FilmGround.peak()));
		if (FilmGround.lastUncompiled > 0) {
			log("WARNING: " + FilmGround.lastUncompiled + " sections in view still without a mesh " + why);
		}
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
	private void droneAt(int n, String name, BlockPos origin, Bfs06Films.Cam a, Bfs06Films.Cam b, int ticks) {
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
				path = "classpath bfs06-targets.json (a copy of ep06/targets.json)";
				try (var in = Bfs06Episode.class.getClassLoader().getResourceAsStream("bfs06-targets.json")) {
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

	/**
	 * Walks to {@code stand} (feet) over a route (FilmGround, as episode 7); with no route there, to the nearest cell within two of it
	 * that can be walked to and keeps {@code look} in reach; a cut to the stand only if there is none (logged).
	 */
	private void goTo(BlockPos stand, Vec3 look) {
		if (walkTo(stand)) {
			return;
		}
		BlockPos alt = walkableStand(look, 4.3, stand);
		if (alt != null && walkTo(alt)) {
			log("walked to " + alt.toShortString() + " in place of " + stand.toShortString() + " (no route there)");
			face(look, 8);
			return;
		}
		log("WARNING: a cut to " + stand.toShortString() + (filming ? " in " + filmId : "") + " (no walk there)");
		standAt(stand, look);
	}

	/**
	 * A cell the player can walk to now (a route from where it stands) with {@code look} within {@code reach} of the eye and in plain
	 * sight, the nearest to {@code near} (or to the player); null if none within five blocks of {@code look}.
	 */
	private BlockPos walkableStand(Vec3 look, double reach, BlockPos near) {
		return walkableStand(look, reach, near, java.util.Set.of());
	}

	/** As walkableStand, never in or beside the cells {@code avoid} (a part about to be set there). */
	private BlockPos walkableStand(Vec3 look, double reach, BlockPos near, java.util.Set<BlockPos> avoid) {
		Vec3 me = context.computeOnClient(c -> c.player.position());
		BlockPos from = BlockPos.containing(me.x, me.y + 0.01, me.z);
		BlockPos target = BlockPos.containing(look);
		BlockPos pref = near != null ? near : from;
		return server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			List<BlockPos> ok = new ArrayList<>();
			for (BlockPos p : BlockPos.betweenClosed(target.offset(-5, -3, -5), target.offset(5, 2, 5))) {
				if (!FilmGround.standable(level, p) || nearRiser(p)) {
					continue;
				}
				boolean inPart = false;
				for (BlockPos a : avoid) {
					inPart |= Math.abs(a.getX() - p.getX()) <= 1 && Math.abs(a.getZ() - p.getZ()) <= 1 && a.getY() >= p.getY() - 1 && a.getY() <= p.getY() + 1;
				}
				if (inPart) {
					continue;
				}
				Vec3 eye = Vec3.atBottomCenterOf(p).add(0, FilmGround.low(level, p) ? 2.12 : 1.62, 0);
				double d = eye.distanceTo(look);
				if (d > reach || d < 1.2 || BlockPos.containing(look).equals(p) || BlockPos.containing(look).equals(p.above())) {
					continue;
				}
				ok.add(p.immutable());
			}
			// a look steeper than 55 degrees up or down (dry 3: laying overhead cable staring at the sky) only when nothing else will do
			java.util.function.ToDoubleFunction<BlockPos> steep = p -> {
				Vec3 eye = Vec3.atBottomCenterOf(p).add(0, 1.62, 0);
				double h = Math.hypot(look.x - eye.x, look.z - eye.z);
				return Math.abs(Math.toDegrees(Math.atan2(look.y - eye.y, h))) > 55 ? 400 : 0;
			};
			ok.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(pref) + 0.3 * p.distSqr(from) + steep.applyAsDouble(p)));
			int tried = 0;
			for (BlockPos p : ok) {
				if (tried++ > 40) {
					break;
				}
				List<BlockPos> r = p.equals(from) ? List.of(p) : FilmGround.route(level, from, p, 6000);
				if (r != null && r.stream().noneMatch(Bfs06Episode::routeNearRiser)) {
					return p;
				}
			}
			return null;
		});
	}

	/**
	 * Walks to {@code stand} (feet) over a route of standable cells (FilmGround.route), with the movement keys, so the server never
	 * corrects the player. False, with nothing walked, when there is no route; false also when the walk made no headway (logged).
	 */
	private boolean walkTo(BlockPos stand) {
		Vec3 me = context.computeOnClient(c -> c.player.position());
		if (Math.hypot(me.x - (stand.getX() + 0.5), me.z - (stand.getZ() + 0.5)) < 0.5 && Math.abs(me.y - stand.getY()) < 0.6) {
			return true;
		}
		BlockPos from = BlockPos.containing(me.x, me.y + 0.01, me.z);
		List<Vec3> wp = server.computeOnServer(srv -> {
			List<BlockPos> cells = FilmGround.route(srv.overworld(), from, stand, 6000);
			if (cells != null && cells.stream().anyMatch(Bfs06Episode::routeNearRiser)) {
				return List.<Vec3>of();   // past episode 5's live riser (it bites within 2 blocks): not walked
			}
			return cells == null ? null : FilmGround.waypoints(srv.overworld(), cells);
		});
		if (wp != null && wp.isEmpty()) {
			log("the route from " + from.toShortString() + " to " + stand.toShortString() + " passes episode 5's live riser: not walked" + (filming ? " in " + filmId : ""));
			return false;
		}
		if (wp == null) {
			log("no route from " + from.toShortString() + " to " + stand.toShortString() + (filming ? " in " + filmId : ""));
			return false;
		}
		if (!FilmGround.walk(context, wp, Bfs06Episode::log)) {
			log("WARNING: the walk to " + stand.toShortString() + " stopped short" + (filming ? " in " + filmId : ""));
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
		placeBig(id, main, facing, null);
	}

	/** As placeBig, from {@code here} when given (the player already stands there, in front of it: no walk). */
	private void placeBig(String id, BlockPos main, Direction facing, BlockPos here) {
		clearReadout();
		BlockPos stand = here != null ? here : frontOf(main, facing);
		Vec3 hitAt = Vec3.atCenterOf(main.below()).add(0, 0.5, 0);
		if (here == null) {
			goTo(stand, hitAt);
		}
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
			goTo(stand, hitAt);
			face(hitAt, 6);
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
		Vec3 eyeNow = context.computeOnClient(c -> c.player.getEyePosition());
		if (eyeNow.distanceTo(Vec3.atCenterOf(at.below()).add(0, 0.5, 0)) > 4.0) {
			BlockPos stand = walkableStand(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), 4.0, null);
			if (stand == null) {
				stand = standFor(at.below(), at.offset(2, 0, 2), 4.5);
			}
			if (stand != null) {
				goTo(stand, Vec3.atCenterOf(at));
			}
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
				goTo(s2, Vec3.atCenterOf(at));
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
		return nearRiser(feet, 3.2);
	}

	/** A route's cell past the riser: the shock lands within 2 blocks, so a walk keeps 2.5 off it (a stand keeps 3.2). */
	static boolean routeNearRiser(BlockPos feet) {
		return nearRiser(feet, 2.5);
	}

	static boolean nearRiser(BlockPos feet, double within) {
		for (BlockPos r : Bfs05Episode.RISER) {
			if (r.getY() <= 67 && Math.hypot(r.getX() - feet.getX(), r.getZ() - feet.getZ()) < within && Math.abs(r.getY() - feet.getY()) < 4) {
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
		for (int idx = 0; idx < cells.size(); idx++) {
			BlockPos p = cells.get(idx);
			BlockPos ahead = cells.get(Math.min(cells.size() - 1, idx + 4));
			if (!state(p).isAir()) {
				if (state(p).is(block(id))) {
					continue;
				}
				// a plant or snow in the way: taken up, as a player does; never anything built (an earlier episode's run or part: episode 8's
				// dry 17 cleared episode 4's separator gas line at y 66 with a box)
				if (!FilmGround.natural(state(p)) && !(state(p).canBeReplaced() && state(p).getFluidState().isEmpty())) {
					log("FAILED: " + id + " would take " + state(p).getBlock() + " at " + p.toShortString() + " (built, not ground)");
					throw new IllegalStateException(id + " run crosses " + state(p).getBlock() + " at " + p.toShortString());
				}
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
				// a stand in reach of this cell and as near as it can be to the cells ahead: a walk every few cells, not one a cell (dry 2m: the
				// head swung to each one-block walk and back, a hundred times in a long run)
				BlockPos st = walkableStand(face, 3.8, ahead);
				goTo(st != null ? st : besideRun(p), face);
			}
			quickSneakPut(it, p.relative(from), from.getOpposite());
			if (!state(p).is(block(id))) {
				Vec3 me = context.computeOnClient(c -> c.player.position());
				String held = context.computeOnClient(c -> c.player.getMainHandItem().toString());
				log("lay retry at " + p.toShortString() + ": player " + me + " holding " + held + " | " + overlay());
				BlockPos st = walkableStand(face, 3.6, null);
				goTo(st != null ? st : besideRun(p), face);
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
			BlockPos st = walkableStand(Vec3.atCenterOf(at), 4.0, null);
			if (st == null) {
				st = standFor(at, at.offset(2, 0, 2), 4.0);
			}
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
	private boolean fuelPlant;
	private int plantCoal;

	private int careCalls;
	private double peakWanted, peakDelivered;

	private void plantCare() {
		if (!fuelPlant) {
			return;
		}
		// the load the rig puts on the plant, logged for sizing a second source (the coordinator's option 1)
		String rigNow = reading(SUB), gen = reading(GEN);
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) kW of (\\d+) kW wanted").matcher(rigNow);
		if (m.find()) {
			peakDelivered = Math.max(peakDelivered, Double.parseDouble(m.group(1)));
			peakWanted = Math.max(peakWanted, Double.parseDouble(m.group(2)));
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
				if (reading(at).contains("TRIPPED") || (at == MAIN || at == FEEDER) && reading(at).contains("OPEN")) {
					throw new IllegalStateException("a trip after the fix: " + at.toShortString() + " " + reading(at) + " | rig " + reading(SUB) + " | " + plantState());
				}
			}
		}
	}

	private int plantTrips, smallTrips, recloses;

	private String plantState() {
		return "plant: gen " + reading(GEN) + " | drum " + reading(Bfs05Episode.DRUM) + " | burner " + reading(Bfs05Episode.BURNER) + " | feed " + reading(Bfs05Episode.FEED)
				+ " | firebox " + reading(Bfs05Episode.FIREBOX) + " | small boiler " + reading(Bfs05Episode.BOILER) + " | small turbine " + reading(Bfs05Episode.SMALL)
				+ " | dry-type " + reading(Bfs05Episode.DRY2) + " | gas set " + reading(GAS4) + " | main " + reading(MAIN) + " | feeder " + reading(FEEDER);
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
		context.waitTicks(10);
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
			log("WARNING: a cut into reach of the set's panel " + panel.toShortString() + (filming ? " in " + filmId : ""));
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
	 * A small steam set as episode 5's starting set, on real ports (docs/ports.md, as the proofs in Bfs06Scenes): the turbine on the ground
	 * facing {@code turbFacing} (its terminal box, on its right, against its load), the firebox set in a hole and coaled through its
	 * screen, the boiler on it (sneaking; facing {@code boilFacing} where its feed is piped, else as it comes), a hole of water poured from
	 * its edge, the water pump on the water facing {@code pumpFacing} (its terminal box against its supply), set by a sneak-click on
	 * {@code pumpOn}'s {@code pumpOnFace}, its discharge piped from its top along {@code pipe}, and four buckets in the boiler.
	 */
	private void smallSet(BlockPos fire, BlockPos boil, Direction boilFacing, BlockPos turb, Direction turbFacing, BlockPos pump, Direction pumpFacing, BlockPos pumpOn,
			Direction pumpOnFace, BlockPos water, List<BlockPos> pipe) {
		set(fire, Blocks.AIR.defaultBlockState());
		set(water, Blocks.AIR.defaultBlockState());
		give("minecraft:water_bucket", 5, "water carried off camera");
		give("minecraft:coal", 64, "coal for the firebox");
		putFacing("wildcatter:steam_turbine", turb, turb.below(), Direction.UP, turbFacing);
		BlockPos s1 = standFor(fire.below(), fire.offset(1, 1, 1), 4.2);
		if (s1 != null && context.computeOnClient(c -> c.player.getEyePosition()).distanceTo(Vec3.atCenterOf(fire)) > 3.8) {
			goTo(s1, Vec3.atCenterOf(fire));
		}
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
		if (boilFacing != null) {
			putFacing("wildcatter:boiler", boil, fire, Direction.UP, boilFacing);
		} else {
			sneakPut(item("wildcatter:boiler"), fire, Direction.UP);
		}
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
		putFacing("wildcatter:pump", pump, pumpOn, pumpOnFace, pumpFacing);
		lay("wildcatter:pipe", pipe);
		mark("pump " + state(pump) + " | pipe " + pipe.size() + " from its top | pump " + reading(pump));
		for (int i = 0; i < 4; i++) {
			put(Items.WATER_BUCKET, boil, faceToward(boil));
		}
		mark("boiler: " + reading(boil) + " | turbine " + reading(turb));
	}

	/**
	 * A part that turns to face the player (a turbine, a pump, a boiler) set by a sneak-click on {@code on}'s {@code face}, so it faces
	 * {@code facing}: the player walks to a stand where the look at the click runs the other way (the part's front toward the player).
	 * A part that still comes out facing wrong is turned off camera (a WARNING: the take is not used).
	 */
	/**
	 * A stand a route reaches from which a click on {@code on}'s {@code face} looks the way {@code facing}'s opposite runs (so a part
	 * placed by it faces {@code facing}), in reach and in sight, outside {@code avoid}; the nearest such. Null if none.
	 */
	private BlockPos facingStand(BlockPos at, BlockPos on, Direction face, Direction facing, java.util.Set<BlockPos> avoid) {
		Vec3 hit = Vec3.atCenterOf(on).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
		Direction look = facing.getOpposite();
		Vec3 me = context.computeOnClient(c -> c.player.position());
		BlockPos from = BlockPos.containing(me.x, me.y + 0.01, me.z);
		return server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			List<BlockPos> ok = new ArrayList<>();
			for (BlockPos p : BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 2, 5))) {
				if (p.equals(at) || p.above().equals(at) || avoid.contains(p) || avoid.contains(p.above()) || !FilmGround.standable(level, p) || nearRiser(p)) {
					continue;
				}
				Vec3 eye = Vec3.atBottomCenterOf(p).add(0, FilmGround.low(level, p) ? 2.12 : 1.62, 0);
				double dx = hit.x - eye.x, dz = hit.z - eye.z;
				double along = dx * look.getStepX() + dz * look.getStepZ();
				double across = Math.abs(look.getAxis() == Direction.Axis.X ? dz : dx);
				double dist = eye.distanceTo(hit);
				if (along < 0.6 || along < across * 1.5 || dist > 4.2 || dist < 1.2) {
					continue;
				}
				var clip = level.clip(new net.minecraft.world.level.ClipContext(eye, hit.subtract(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.05)),
						net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
				if (clip.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || !clip.getBlockPos().equals(on)) {
					continue;
				}
				ok.add(p.immutable());
			}
			ok.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(from) + 4 * Math.abs(p.getY() - at.getY())));
			for (BlockPos p : ok) {
				List<BlockPos> r = p.equals(from) ? List.of(p) : FilmGround.route(level, from, p, 6000);
				if (r != null && r.stream().noneMatch(Bfs06Episode::routeNearRiser)) {
					return p;
				}
			}
			return ok.isEmpty() ? null : ok.get(0);
		});
	}

	private void putFacing(String id, BlockPos at, BlockPos on, Direction face, Direction facing) {
		Vec3 hit = Vec3.atCenterOf(on).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
		BlockPos stand = facingStand(at, on, face, facing, java.util.Set.of());
		if (stand == null) {
			log("WARNING: no stand to set " + id + " facing " + facing + " at " + at.toShortString());
		} else {
			goTo(stand, hit);
		}
		hold(item(id));
		context.getInput().holdKey(o -> o.keyShift);   // sneaking: a click on a machine would read or open it
		context.waitTicks(2);
		face(hit, 6);
		context.runOnClient(c -> {
			BlockHitResult h = new BlockHitResult(hit, face, on, false);
			if (c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND, h).consumesAction()) {
				c.player.swing(InteractionHand.MAIN_HAND, c.player.getMainHandItem().getAttackAnimation(), false);
			}
		});
		context.waitTicks(3);
		context.getInput().releaseKey(o -> o.keyShift);
		context.waitTicks(4);
		BlockState s = state(at);
		var prop = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
		mark(id + " at " + at.toShortString() + " from " + (stand == null ? "here" : stand.toShortString()) + ": " + s);
		if (!s.is(block(id))) {
			throw new IllegalStateException(id + " not set at " + at.toShortString() + ": " + s + " | " + overlay());
		}
		if (s.hasProperty(prop) && s.getValue(prop) != facing) {
			log("WARNING: " + id + " at " + at.toShortString() + " came out facing " + s.getValue(prop) + ", not " + facing + (filming ? " in " + filmId : "")
					+ ": turned off camera");
			BlockState fixed = s.setValue(prop, facing);
			if (s.getBlock() instanceof dev.wildcatter.multiblock.BigPart) {
				server.computeOnServer(srv -> {
					srv.overworld().removeBlock(at, false);
					return null;
				});
				bigPart(at, fixed);
			} else {
				set(at, fixed);
			}
		}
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
		// square in front of the base's main cell, so the look runs straight back along the facing (dry 3: a stand off to the side turned
		// the skid sideways and "needs 7 x 2 x 1 m of clear space" showed on camera)
		java.util.Set<BlockPos> skid = new java.util.HashSet<>();
		for (int c = 0; c < len; c++) {
			for (int r = 0; r < 2; r++) {
				for (int l = 0; l <= 2; l++) {
					skid.add(skidCell(base, facing, c, r, l));
				}
			}
		}
		BlockPos stand = facingStand(base, base.below(), Direction.UP, facing, skid);
		if (stand == null) {
			stand = feet(base.relative(facing, 2).getX(), base.relative(facing, 2).getZ());
			log("WARNING: no stand square in front of the set's base at " + base.toShortString());
		}
		goTo(stand, Vec3.atCenterOf(base));
		hold(item(baseId));
		useOn(base.below(), Direction.UP);
		if (state(base).isAir()) {
			// the first click missed (dry 2m: "needs 7 x 2 x 1 m of clear space" on camera, the player stood by the pit's edge): the message
			// cleared at once, and a second click from two blocks in front
			log("WARNING: the set's base did not go down from " + context.computeOnClient(c -> c.player.position()) + (filming ? " in " + filmId : "") + ": " + overlay());
			clearReadout();
			goTo(feet(base.relative(facing, 2).getX(), base.relative(facing, 2).getZ()), Vec3.atCenterOf(base));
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

	private void setup() {
		// the oilfield rules this episode's narration relies on, as a new world has them (the film's world starts with them off)
		String rules = server.computeOnServer(srv -> {
			StringBuilder b = new StringBuilder();
			for (dev.wildcatter.Rules.Rule r : dev.wildcatter.Rules.Rule.values()) {
				b.append(r.key).append('=').append(dev.wildcatter.Rules.on(r)).append(' ');
			}
			for (dev.wildcatter.Rules.Rule r : new dev.wildcatter.Rules.Rule[] {dev.wildcatter.Rules.Rule.MUD_GEL, dev.wildcatter.Rules.Rule.WELL_CONTROL,
					dev.wildcatter.Rules.Rule.CHOKE_KILL}) {
				dev.wildcatter.Rules.set(r, true);
			}
			return b.toString();
		});
		log("world rules at the start: " + rules + "; off camera: mudGel, wellControl and chokeKill on, as in a new world");
		server.runCommand("forceload add -705 850 -660 890");
		server.runCommand("forceload add -500 955 -420 1045");
		server.runCommand("time set 1000");
		survival();
		standAt(new BlockPos(-484, S, 977), Vec3.atCenterOf(GEN));
		context.waitTicks(120);
		stashJunk(item("wildcatter:seismograph"), Items.BUCKET, Items.WATER_BUCKET, item("minecraft:leaf_litter"));
		if (System.getenv("BFS_QUICK4") != null) {
			// working runs only: episode 3's lease, which the quick world does not have: its ground, table and crude tank (filled by command)
			levelSite(-692, 852, -662, 873, LG, 4);
			set(LEASE_TABLE, Blocks.CRAFTING_TABLE.defaultBlockState());
			bigPart(CRUDE_TANK, block("wildcatter:stock_tank").defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
			server.computeOnServer(srv -> {
				((dev.wildcatter.block.StorageTankBlockEntity) srv.overworld().getBlockEntity(CRUDE_TANK)).testFill(dev.wildcatter.fluid.Product.CRUDE, 20_000);
				return null;
			});
			log("QUICK: the lease's table and a crude tank set by command");
		}
		// the ground for the lease's crude unit, the plants' pad south of the well and the rig east of it, levelled off camera
		levelSite(-697, 870, -679, 886, LG, 4);
		levelSite(-488, 990, -440, 1040, G, 4);
		levelSite(-462, 966, -430, 997, G, 4);
		levelSite(-473, 971, -464, 977, G, 0);   // the plant's gas set and its unit substation (episode 6, the rig's fix)
		gensetFormed("before setup");
		startingSetOnPorts();
		separatorTanks();
		gensetFormed("after setup");
		tickEarlierQuests();
		// no burns on camera (episode 7's dry24: a walk into a lit firebox); the effect is hidden
		server.runCommand("effect give @p minecraft:fire_resistance infinite 0 true");
		log("the worlds before: crude tank " + reading(CRUDE_TANK) + " | separator " + reading(SEP4) + " | gas set " + reading(PANEL) + " | starting set "
				+ reading(Bfs05Episode.SMALL) + " | feed pump " + reading(Bfs05Episode.FEED) + " | water pump " + reading(Bfs05Episode.PIPE) + " | dry-type "
				+ reading(Bfs05Episode.DRY2));
		log("the gas well: plant " + reading(GEN) + " | set " + reading(PANEL) + " | GSU " + reading(GSU) + " | main " + reading(MAIN5) + " | separator line "
				+ state(SEP_TOP) + "; pocket " + inventory());
	}

	/**
	 * Off camera, at the start: episode 5's starting set on real ports (docs/ports.md), as its proof (Bfs05Scenes) now has it: the small
	 * turbine faces west, its terminal box (north) on the dry-type's back; the water pump moves a cell north into the old pipe's place,
	 * facing south (its box west, on the dry-type's east side), in water, its discharge piped from its top; the old water hole filled.
	 * Episode 5 was filmed before real ports, and its turbine and pump no longer meet their loads. Logged, with every cell.
	 */
	private void startingSetOnPorts() {
		String done = server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			StringBuilder b = new StringBuilder();
			BlockState t = level.getBlockState(Bfs05Episode.SMALL);
			if (t.getBlock() instanceof dev.wildcatter.block.SteamTurbineBlock && t.getValue(dev.wildcatter.block.SteamTurbineBlock.FACING) != Direction.WEST) {
				b.append("turbine at ").append(Bfs05Episode.SMALL.toShortString()).append(" turned from ").append(t.getValue(dev.wildcatter.block.SteamTurbineBlock.FACING))
						.append(" to face west; ");
				level.setBlock(Bfs05Episode.SMALL, t.setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, Direction.WEST), 3);
			}
			// episodes 2 and 3's small sets (the base, the gas and oil sites): each turbine turned so its terminal box meets the dry-type or
			// breaker beside it (they were set facing the player, wired on whatever face touched); the lease's pumpjack runs on the oil site's
			for (int[] box : new int[][] {{-575, 60, 935, -555, 75, 955}, {-490, 60, 970, -455, 72, 992}, {-705, 68, 850, -655, 82, 890}}) {
				for (BlockPos q : BlockPos.betweenClosed(box[0], box[1], box[2], box[3], box[4], box[5])) {
					BlockState qs = level.getBlockState(q);
					if (!(qs.getBlock() instanceof dev.wildcatter.block.SteamTurbineBlock tb) || q.equals(Bfs05Episode.SMALL)) {
						continue;
					}
					boolean small = false;   // a small set's turbine: a boiler beside it (not a plant's generator)
					for (Direction d : Direction.Plane.HORIZONTAL) {
						small |= level.getBlockState(q.relative(d)).getBlock() instanceof dev.wildcatter.block.BoilerBlock;
					}
					if (!small) {
						continue;
					}
					Direction now = qs.getValue(dev.wildcatter.block.SteamTurbineBlock.FACING), best = null;
					int bestLoad = loadAt(level, q.relative(tb.terminalFace(qs)));
					for (Direction f : Direction.Plane.HORIZONTAL) {
						int l = loadAt(level, q.relative(f.getClockWise()));
						if (l > bestLoad) {
							bestLoad = l;
							best = f;
						}
					}
					if (best != null) {
						level.setBlock(q, qs.setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, best), 3);
						b.append("turbine at ").append(q.toShortString()).append(" turned from ").append(now).append(" to face ").append(best).append(" (its box against the ")
								.append(BuiltInRegistries.BLOCK.getKey(level.getBlockState(q.relative(best.getClockWise())).getBlock()).getPath()).append("); ");
					}
				}
			}
			BlockPos pump = Bfs05Episode.PUMP, pipe = Bfs05Episode.PIPE;
			if (level.getBlockState(pump).getBlock() instanceof dev.wildcatter.block.PumpBlock) {
				level.setBlock(pump, Blocks.AIR.defaultBlockState(), 3);
				level.setBlock(Bfs05Episode.WATER, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
				level.setBlock(pipe, Blocks.AIR.defaultBlockState(), 3);
				level.setBlock(pipe.below(), Blocks.WATER.defaultBlockState(), 3);
				level.setBlock(pipe, dev.wildcatter.WildcatterBlocks.PUMP.defaultBlockState().setValue(dev.wildcatter.block.PumpBlock.FACING, Direction.SOUTH), 3);
				level.setBlock(pipe.above(), block("wildcatter:pipe").defaultBlockState(), 3);
				b.append("water pump taken up at ").append(pump.toShortString()).append(" and its water hole at ").append(Bfs05Episode.WATER.toShortString())
						.append(" filled (grass); its old pipe at ").append(pipe.toShortString()).append(" taken up; the pump set there facing south, water under it at ")
						.append(pipe.below().toShortString()).append(", a pipe on its top at ").append(pipe.above().toShortString()).append("; ");
			}
			dev.wildcatter.circuit.CircuitManager.markDirty(level);
			return b.toString();
		});
		context.waitTicks(100);
		log("off camera: episode 5's starting set on real ports: " + (done.isEmpty() ? "nothing to change" : done) + "now: turbine " + reading(Bfs05Episode.SMALL)
				+ " | water pump " + reading(Bfs05Episode.PIPE) + " | feed pump " + reading(Bfs05Episode.FEED) + " | plant " + reading(GEN));
	}

	/** What a small set's terminal box should meet at {@code p}: a dry-type (2) or a breaker (1); 0 for anything else. */
	private static int loadAt(ServerLevel level, BlockPos p) {
		String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).getPath();
		return id.contains("transformer") ? 2 : id.contains("breaker") ? 1 : 0;
	}

	/**
	 * Off camera: an earlier episode's quest still open in this world would toast on camera when its task is met (episode 7 saw
	 * "Raise steam"): every quest episode 6's eight quests need, at any depth, and Raise steam, ticked if not done; logged.
	 */
	private void tickEarlierQuests() {
		String ticked = server.computeOnServer(srv -> {
			var book = dev.wildcatter.quest.QuestTracker.book(srv);
			java.util.Set<Identifier> six = new java.util.HashSet<>();
			for (String q : new String[] {"crude_unit", "diesel", "gas_plant", "plastic", "cables", "casing_point", "leak_off_test", "choke_kill"}) {
				six.add(Identifier.parse("wildcatter:" + q));
			}
			java.util.Set<Identifier> need = new java.util.LinkedHashSet<>();
			java.util.ArrayDeque<Identifier> todo = new java.util.ArrayDeque<>(six);
			todo.add(Identifier.parse("wildcatter:steam"));
			while (!todo.isEmpty()) {
				Identifier id = todo.poll();
				var q = book.quest(id);
				if (q == null) {
					continue;
				}
				if (!six.contains(id) && need.add(id)) {
					// a quest of an earlier episode
				}
				todo.addAll(q.requires());
			}
			var data = dev.wildcatter.quest.QuestData.get(srv);
			var mine = data.of(sp(srv).getStringUUID());
			StringBuilder b = new StringBuilder();
			for (Identifier id : need) {
				if (mine.done.add(id.toString())) {
					b.append(id).append(' ');
				}
			}
			data.changed();
			return b.toString();
		});
		log("off camera: earlier episodes' quests ticked (open in this world, they would toast on camera): " + (ticked.isEmpty() ? "none" : ticked));
	}

	/** The condensate stock tank's site (take 3, site B): its 4 x 4 footprint's lowest corner, west of the separator, its run along z 978. */
	static final int CX = -486, CZ = 976;

	/** The gas well's separator (episode 4): its main cell, the front end (west). */
	static final BlockPos SEP4 = new BlockPos(-477, S, 981);

	/**
	 * Off camera, at the start: the gas well's separator gets a stock tank on its oil (condensate) nozzle and a water tank on its water
	 * nozzle, each on its own run of steel pipe (FilmGround.pipeSeparatorTanks, shared with episodes 7 and 8), as a lease has from day
	 * one: since episode 4 neither was piped, and its oil side fills and shuts it in after about four hours, and with it the gas sets.
	 * The tanks keep off every cell this episode builds on. Logged; the edit labels it.
	 */
	private void separatorTanks() {
		// the tanks only where this episode leaves room and a lease would put them: the water tank east of the separator's back end, the
		// condensate tank south-west of it on open ground by the pad's north edge, its pipe north of the separator, west and south (setup2
		// without this: a 60-cell run round the steam plant). Everything else round it is kept off.
		java.util.Set<BlockPos> keep = new java.util.HashSet<>(keepCells());
		java.util.Set<BlockPos> allowed = new java.util.HashSet<>();
		// take 3 (site B, the coordinator's choice): the water tank and its run east of the separator's back end as before; the condensate
		// tank west of the separator at x -486..-483, z 976..979, its run north of the separator along z 978 (x -482..-473, y 64..66). Take 2's
		// site south-west of the separator took episode 4's genset; site A, beside the water tank, had no pipe route past it.
		for (int[] b : new int[][] {{-473, 63, 976, -467, 70, 982}, {CX, 63, CZ, CX + 3, 70, CZ + 3}, {-482, 64, 977, -473, 66, 979}}) {
			for (BlockPos p : BlockPos.betweenClosed(b[0], b[1], b[2], b[3], b[4], b[5])) {
				allowed.add(p.immutable());
			}
		}
		for (BlockPos p : BlockPos.betweenClosed(SEP4.offset(-28, -2, -28), SEP4.offset(28, 8, 28))) {
			if (!allowed.contains(p)) {
				keep.add(p.immutable());
			}
		}
		// nothing within a cell of episode 4's genset (take 2's condensate tank stood where its radiator and engine had been), nor of any other
		// part built round here (the table, the starter, the dry-type, the cables); the separator's own cells excepted (its runs start there)
		List<BlockPos> set4 = gensetFormed("before the separator's tanks");
		java.util.Set<BlockPos> sepCells = new java.util.HashSet<>(server.computeOnServer(srv -> dev.wildcatter.multiblock.BigParts.cellsAt(srv.overworld(), SEP4)));
		List<BlockPos> builtNear = server.computeOnServer(srv -> {
			List<BlockPos> b = new ArrayList<>();
			for (BlockPos p : BlockPos.betweenClosed(-486, S - 1, 974, -464, S + 6, 994)) {
				BlockState st = srv.overworld().getBlockState(p);
				if (!st.isAir() && !FilmGround.natural(st) && !st.is(block("wildcatter:gas_line"))) {
					b.add(p.immutable());
				}
			}
			return b;
		});
		builtNear.addAll(set4);
		for (BlockPos c : builtNear) {
			if (sepCells.contains(c)) {
				continue;
			}
			for (BlockPos p : BlockPos.betweenClosed(c.getX() - 1, S - 1, c.getZ() - 1, c.getX() + 1, S + 6, c.getZ() + 1)) {
				if (!sepCells.contains(p)) {
					keep.add(p.immutable());
				}
			}
		}
		log("off camera: the separator's tanks kept clear round " + builtNear.size() + " built cells near the separator (episode 4's genset among them); "
				+ "the condensate tank's site x " + CX + ".." + (CX + 3) + ", z " + CZ + ".." + (CZ + 3) + ", built there before: " + builtIn(CX, CZ, CX + 3, CZ + 3, G, G + 7));
		if (System.getenv("BFS06_TANKPROBE") != null) {
			java.util.Set<BlockPos> real = new java.util.HashSet<>(keepCells());
			for (BlockPos k : keep) {
				if (!real.contains(k) && builtNear.stream().anyMatch(c -> Math.abs(c.getX() - k.getX()) <= 1 && Math.abs(c.getZ() - k.getZ()) <= 1)) {
					real.add(k);
				}
			}
			tankProbe(real);
		}
		String out = server.computeOnServer(srv -> FilmGround.pipeSeparatorTanks(srv.overworld(), SEP4, keep));
		log("off camera: the gas well's separator piped to its tanks (a lease has them from day one): " + out);
		String site = server.computeOnServer(srv -> {
			int n = 0;
			for (BlockPos p : BlockPos.betweenClosed(CX, S, CZ, CX + 3, S, CZ + 3)) {
				if (BuiltInRegistries.BLOCK.getKey(srv.overworld().getBlockState(p).getBlock()).getPath().equals("stock_tank")) {
					n++;
				}
			}
			return n == 16 ? null : n + " of 16 cells of the site hold the stock tank";
		});
		if (site != null || out.contains("WARNING")) {
			log("FAILED: the condensate tank is not on its site x " + CX + ".." + (CX + 3) + ", z " + CZ + ".." + (CZ + 3) + ": " + (site == null ? out : site));
			throw new IllegalStateException("the separator's tanks: " + (site == null ? out : site));
		}
		// every cell of each run, for episode 7 (its setup checks its own cables against them)
		for (BlockPos nozzle : new BlockPos[] {new BlockPos(-473, S, 981), new BlockPos(-473, 65, 980)}) {
			String cells = server.computeOnServer(srv -> {
				var level = srv.overworld();
				Block pipe = block("wildcatter:gas_line");
				List<BlockPos> run = new ArrayList<>();
				java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
				if (level.getBlockState(nozzle).is(pipe)) {
					q.add(nozzle);
					run.add(nozzle);
				}
				while (!q.isEmpty()) {
					BlockPos c = q.poll();
					for (Direction d : Direction.values()) {
						BlockPos n = c.relative(d);
						if (level.getBlockState(n).is(pipe) && !run.contains(n) && n.distManhattan(nozzle) < 80) {
							run.add(n);
							q.add(n);
						}
					}
				}
				StringBuilder b = new StringBuilder();
				run.forEach(c -> b.append(c.toShortString()).append("; "));
				return run.size() + " cells: " + b;
			});
			log("off camera: the separator's run from " + nozzle.toShortString() + ": " + cells);
		}
		joinShapes(new ArrayList<>(server.computeOnServer(srv -> {
			List<BlockPos> near = new ArrayList<>();
			for (BlockPos p : BlockPos.betweenClosed(SEP4.offset(-26, -1, -26), SEP4.offset(26, 3, 26))) {
				if (srv.overworld().getBlockState(p).is(block("wildcatter:gas_line"))) {
					near.add(p.immutable());
				}
			}
			return near;
		})));
		log("separator after: " + reading(SEP4));
	}

	/**
	 * Working runs only (BFS06_TANKPROBE): a map of the ground round the well, one character a column, for where a 4 x 4 stock tank could
	 * stand: '#' built at ground level, 'k' kept, '~' not air above the ground, 's' not sturdy under, '.' clear (the hand-picked lease boxes no longer applied); and each corner that fits.
	 */
	private void tankProbe(java.util.Set<BlockPos> keep) {
		String map = server.computeOnServer(srv -> {
			var level = srv.overworld();
			StringBuilder b = new StringBuilder("tank probe, x -496..-458 across, z 960..1005 down, y 64:\n");
			boolean[][] clear = new boolean[39][46];
			for (int z = 960; z <= 1005; z++) {
				b.append(z).append(' ');
				for (int x = -496; x <= -458; x++) {
					BlockPos p = new BlockPos(x, S, z);
					char c = '.';
					boolean air = true;
					for (int y = S; y < S + 6; y++) {
						BlockState st = level.getBlockState(new BlockPos(x, y, z));
						if (!(st.isAir() || st.canBeReplaced() && st.getFluidState().isEmpty())) {
							air = false;
						}
					}
					if (!level.getBlockState(p).isAir() && !FilmGround.natural(level.getBlockState(p))) {
						c = '#';
					} else if (keep.contains(p)) {
						c = 'k';
					} else if (!air) {
						c = '~';
					} else if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
						c = 's';
					}
					clear[x + 496][z - 960] = c == '.';
					if (c == '.' && p.distManhattan(SEP4) > 40) {
						c = ',';
					}
					b.append(c);
				}
				b.append('\n');
			}
			b.append("4 x 4 corners (lowest x, lowest z) all clear: ");
			for (int z = 960; z <= 1002; z++) {
				for (int x = -496; x <= -461; x++) {
					boolean ok = true;
					for (int i = 0; i < 4 && ok; i++) {
						for (int j = 0; j < 4 && ok; j++) {
							ok = clear[x + 496 + i][z - 960 + j];
						}
					}
					if (ok) {
						b.append(x).append(',').append(z).append("; ");
					}
				}
			}
			return b.toString();
		});
		for (String line : map.split("\n")) {
			log(line);
		}
	}

	/** The cells this episode lays pipe or cable in, sets parts on or stands in round the gas well: no separator tank there. */
	private java.util.Set<BlockPos> keepCells() {
		java.util.Set<BlockPos> keep = new java.util.HashSet<>();
		for (List<BlockPos> run : List.of(SEP_LINE, SUCTION, MV_RUN, MV_BRANCH, LV_HOPPER, LV_MILL, MV_TIE, SET_GAS, CHOKE_LINE, BUS_KILN, KILN_GAS, PIPELINE_N, PIPELINE_S, LPG_LINE)) {
			for (BlockPos c : run) {
				keep.add(c);
				for (Direction d : Direction.values()) {
					keep.add(c.relative(d));   // nor beside them: a pipe beside a run joins it (dry 1m4: the gas set's line met the condensate)
				}
			}
		}
		// the plant's gas set and its unit substation, the rig's site, the plants' pad, and the stands beside the gas set
		// the gas set's skid and its unit substation (x -478..-468, z 973..975, a cell round them), the rig's site and the plants' pad (not
		// the cells south of the skid: the separator's oil nozzle opens there, at -473, 65, 980; setup1 found no room with them kept)
		for (int[] b : new int[][] {{-479, 972, -467, 976}, {-462, 966, -430, 997}, {-488, 990, -440, 1040}}) {
			for (BlockPos p : BlockPos.betweenClosed(b[0], S - 1, b[1], b[2], S + 6, b[3])) {
				keep.add(p.immutable());
			}
		}
		// two cells round episode 5's live riser (nothing set where a player would have to stand by it)
		for (BlockPos r : Bfs05Episode.RISER) {
			if (r.getY() <= 67) {
				for (BlockPos p : BlockPos.betweenClosed(r.getX() - 2, S - 1, r.getZ() - 2, r.getX() + 2, S + 6, r.getZ() + 2)) {
					keep.add(p.immutable());
				}
			}
		}
		return keep;
	}

	// ---- 2: where episode 5 left off (P03) ------------------------------------------------------------------------------------------------

	private void well5(int n) {
		spectator();
		server.runCommand("time set 6000");
		droneAt(n, "well5", GEN, cam(-14.0, 14.0, -10.0, 4.0, 0.0, 6.0), cam(-6.0, 12.0, 20.0, 6.0, 0.0, 8.0), "P03");
		survival();
	}

	// ---- 3: the crude unit's parts crafted at the lease's table (P05, 3x) ----------------------------------------------------------------

	private void crudeCraft(int n) {
		give("wildcatter:steel_ingot", 24, "the topping unit's steel, made off camera");
		give("wildcatter:gas_line", 8, "steel pipe, made off camera");
		give("minecraft:blast_furnace", 1, "made off camera");
		give("minecraft:copper_ingot", 1, "smelted off camera");
		give("minecraft:piston", 1, "made off camera");
		atTable(n, "crude_craft", 3000, LEASE_TABLE);
		openBlock(LEASE_TABLE);
		cue("P05");
		Item st = item("wildcatter:steel_ingot"), pi = item("wildcatter:gas_line");
		tableCraftBy(by(0.33), 3, new String[] {"sps", "s s", "sps"}, keys('s', st, 'p', pi), 1, "topping column");
		tableCraftBy(by(0.66), 3, new String[] {"sss", "sfs", "sps"}, keys('s', st, 'f', Items.BLAST_FURNACE, 'p', pi), 1, "topping heater");
		tableCraftBy(by(0.95), 3, new String[] {"scs", "pxp", "sss"}, keys('s', st, 'c', Items.COPPER_INGOT, 'p', pi, 'x', Items.PISTON), 1, "topping skid");
		settle();
		closeScreen();
		stopFilm();
		log("topping parts: column " + carried("wildcatter:topping_column") + ", heater " + carried("wildcatter:topping_heater") + ", skid " + carried("wildcatter:topping_skid"));
	}

	// ---- 4: the unit set down at the tank (P06, 2x) --------------------------------------------------------------------------------------

	private void crudePlace(int n) {
		standAt(SKID.offset(0, 0, 8), Vec3.atCenterOf(SKID));
		server.runCommand("time set 3500");
		context.waitTicks(wanted(n, "crude_place") ? 40 : 3);
		startFilm(n, "crude_place");
		cue("P06");
		at(0.05);
		placeBig("wildcatter:topping_skid", SKID, Direction.NORTH);
		at(0.40);
		placeBig("wildcatter:topping_column", COLUMN, Direction.NORTH);
		at(0.70);
		placeBig("wildcatter:topping_heater", HEATER, Direction.NORTH);
		mark("column: " + reading(COLUMN));
		settle();
		stopFilm();
	}

	// ---- 5: the four tanks and the pipes (P07, 2x) ---------------------------------------------------------------------------------------

	private void crudeTanks(int n) {
		give("wildcatter:stock_tank", 4, "the four cuts' tanks, made off camera");
		give("wildcatter:gas_line", 64, "steel pipe, made off camera");
		standAt(GASOLINE.offset(-3, 0, -3), Vec3.atCenterOf(COLUMN));
		context.waitTicks(wanted(n, "crude_tanks") ? 40 : 3);
		startFilm(n, "crude_tanks");
		cue("P07");
		at(0.03);
		placeBig("wildcatter:stock_tank", GASOLINE, Direction.NORTH);
		placeBig("wildcatter:stock_tank", KEROSENE, Direction.NORTH);
		placeBig("wildcatter:stock_tank", DIESEL_TANK, Direction.NORTH);
		placeBig("wildcatter:stock_tank", RESIDUE, Direction.NORTH);
		at(0.55);
		lay("wildcatter:gas_line", L_CRUDE);
		lay("wildcatter:gas_line", L_PRODUCTS);
		mark("column: " + reading(COLUMN));
		settle();
		stopFilm();
	}

	// ---- 6: the skid's power: a small steam set and a dry-type (P08, 2x) -------------------------------------------------------------------

	private void crudePower(int n) {
		give("wildcatter:dry_type_transformer", 1, "made off camera");
		give("wildcatter:steam_turbine", 1, "made off camera");
		give("wildcatter:boiler", 1, "made off camera");
		give("wildcatter:firebox", 1, "made off camera");
		give("wildcatter:pump", 1, "makeup water pump, made off camera");
		give("wildcatter:pipe", L_WATER_PIPE.size(), "water pipe, made off camera");
		standAt(LDRY.offset(-2, 0, 4), Vec3.atCenterOf(LDRY));
		context.waitTicks(wanted(n, "crude_power") ? 40 : 3);
		startFilm(n, "crude_power");
		cue("P08");
		at(0.03);
		placeLooking("wildcatter:dry_type_transformer", LDRY, Direction.EAST);
		// real ports (Bfs06Scenes.crudeUnit): the turbine faces north (its box east, on the dry-type's back), the boiler north (its feed on
		// its west side), the pump east of the old place in water against the dry-type's north (120 V) side, facing east (its box south)
		smallSet(LFIRE, LBOIL, Direction.NORTH, LTURB, Direction.NORTH, LPUMP, Direction.EAST, LDRY, Direction.NORTH, LWATER, L_WATER_PIPE);
		mark("set: dry-type " + reading(LDRY) + " | turbine " + reading(LTURB));
		settle();
		stopFilm();
	}

	// ---- 7: the unit running (P09) -------------------------------------------------------------------------------------------------------

	private void crudeRun(int n) {
		// the small set can trip on under-frequency when the skid's motor starts before it is up to speed (a 90 kW set, the start's
		// inrush): the player restarts it, as its readout asks (a right-click), before the unit is shown running; logged
		for (int tries = 0; tries < 3 && reading(LTURB).contains("TRIPPED"); tries++) {
			log("the lease's small set tripped at the skid's start (" + reading(LTURB) + "): restarted by hand");
			click(LTURB);
			context.waitTicks(200);
		}
		standAt(COLUMN.offset(-4, 0, 4), Vec3.atCenterOf(COLUMN).add(0, 2, 0));
		for (int i = 0; i < 1200 && !reading(COLUMN).contains("refining"); i += 20) {
			context.waitTicks(20);
		}
		startFilm(n, "crude_run");
		cue("P09");
		at(0.05);
		meter(COLUMN);
		at(0.55);
		meter(HEATER);
		settle();
		stopFilm();
		log("crude unit: " + reading(COLUMN) + " | quest " + questDone("crude_unit"));
		if (!reading(COLUMN).contains("refining")) {
			throw new IllegalStateException("the crude unit is not refining: " + reading(COLUMN) + " | skid " + reading(SKID) + " | dry-type " + reading(LDRY) + " | turbine " + reading(LTURB));
		}
	}

	// ---- 8: a bucket of diesel, 36 minutes later (P11) ------------------------------------------------------------------------------------

	private void dieselBucket(int n) {
		sprint(() -> litres(DIESEL_TANK) >= dev.wildcatter.Tuning.DIESEL_BUCKET_UNITS, 60000, "the topping unit's first 1,000 L of diesel");
		give("minecraft:bucket", 1, "an empty bucket");
		standAt(DIESEL_TANK.offset(-2, 0, 5), Vec3.atCenterOf(DIESEL_TANK));
		context.waitTicks(wanted(n, "diesel_bucket") ? 40 : 3);
		startFilm(n, "diesel_bucket");
		cue("P11");
		at(0.10);
		meter(DIESEL_TANK);
		at(0.55);
		hold(Items.BUCKET);
		useOn(DIESEL_TANK, faceToward(DIESEL_TANK));
		mark("bucket: diesel buckets " + carried("wildcatter:diesel_bucket") + " | " + reading(DIESEL_TANK));
		settle();
		stopFilm();
	}

	// ---- 9: the diesel engine, the set at the pad, run on the bucket (P12, P13) ---------------------------------------------------------

	private void dieselSet(int n) {
		give("wildcatter:fuel_injector", 2, "engine parts, made off camera as in episode four");
		give("wildcatter:cylinder_head", 1, "made off camera");
		give("wildcatter:piston", 4, "made off camera");
		give("wildcatter:crankshaft", 1, "made off camera");
		give("wildcatter:engine_block_casting", 1, "made off camera");
		atTable(n, "diesel_engine", 3000, LEASE_TABLE);
		openBlock(LEASE_TABLE);
		cue("P12");
		tableCraftBy(by(0.55), 3, new String[] {"ihi", "pcp", "pbp"}, keys('i', item("wildcatter:fuel_injector"), 'h', item("wildcatter:cylinder_head"), 'p',
				item("wildcatter:piston"), 'c', item("wildcatter:crankshaft"), 'b', item("wildcatter:engine_block_casting")), 1, "diesel engine");
		settle();
		closeScreen();
		stopFilm();
		// the rest of the set, made off camera; the pad's table
		for (String part : new String[] {"fuel_tank", "radiator", "alternator", "genset_control_panel", "exhaust_stack"}) {
			give("wildcatter:" + part, 1, "the diesel set's part, made off camera");
		}
		give("minecraft:crafting_table", 1, "the pad's table");
		standAt(PAD_TABLE.offset(2, 0, 2), Vec3.atCenterOf(PAD_TABLE));
		quickPut(Items.CRAFTING_TABLE, PAD_TABLE.below(), Direction.UP);
		standAt(DIESEL.offset(3, 0, 3), Vec3.atCenterOf(DIESEL));
		context.waitTicks(wanted(n, "diesel_set") ? 40 : 3);
		startFilm(n, "diesel_set");
		cue("P13");
		at(0.02);
		assembleSet(DIESEL, F(Direction.NORTH), false);
		BlockPos base = skidCell(dev.wildcatter.block.GensetSkid.base(DIESEL, F(Direction.NORTH), false), F(Direction.NORTH), 2, 0, 0);   // the tank's top between the engine and the alternator
		at(0.45);
		BlockPos tank0 = dev.wildcatter.block.GensetSkid.base(DIESEL, F(Direction.NORTH), false);
		// the set's parts cover the tank's top: the bucket goes in at its back side, where the pit is open beside it
		BlockPos tankBack = skidCell(tank0, F(Direction.NORTH), 2, 1, 0);
		set(tankBack.relative(F(Direction.NORTH).getOpposite()), Blocks.AIR.defaultBlockState());
		goTo(feet(tankBack.relative(F(Direction.NORTH).getOpposite(), 2).getX(), tankBack.relative(F(Direction.NORTH).getOpposite(), 2).getZ()), Vec3.atCenterOf(tankBack));
		put(item("wildcatter:diesel_bucket"), tankBack, F(Direction.NORTH).getOpposite());   // not sneaking: sneaking with an item in hand skips the block
		mark("bucket in the tank: " + reading(DIESEL));
		at(0.60);
		click(DIESEL);
		for (int i = 0; i < 400 && !reading(DIESEL).contains("RUNNING"); i += 10) {
			context.waitTicks(10);
		}
		meter(DIESEL);
		settle();
		stopFilm();
		log("diesel set: " + reading(DIESEL) + " | quest " + questDone("diesel"));
	}

	// ---- 10: the pad, before cable (P14, P15) --------------------------------------------------------------------------------------------

	private void pad(int n) {
		spectator();
		server.runCommand("time set 4000");
		droneAt(n, "pad", W(20, 0, 26), cam(-10.0, 16.0, -26.0, 0.0, 0.0, 0.0), cam(12.0, 14.0, -24.0, 0.0, 0.0, 4.0), "P14");
		// the busway and a unit substation, close: what carries the plants until there is cable
		droneAt(n, "busway", DIESEL, cam(-3.0, 3.0, -4.0, 0.0, 0.5, 2.0), cam(2.0, 3.0, -5.0, 0.0, 0.5, 2.0), "P15");
		survival();
	}

	// ---- 11: the gas plant set down (P17, 2x) --------------------------------------------------------------------------------------------

	private void gasPlace(int n) {
		for (String part : new String[] {"gas_compressor", "teg_dehydrator", "ngl_chiller", "refrigeration_compressor", "stabilizer"}) {
			give("wildcatter:" + part, 1, "the gas plant's part, made off camera");
		}
		give("wildcatter:stock_tank", 1, "the natural gasoline's tank, made off camera");
		give("wildcatter:flare_stack", 1, "made off camera");
		give("wildcatter:ground_rod", 3, "made off camera");
		standAt(COMP.offset(6, 0, -3), Vec3.atCenterOf(COMP));
		server.runCommand("time set 4500");
		context.waitTicks(wanted(n, "gas_place") ? 40 : 3);
		startFilm(n, "gas_place");
		cue("P17");
		at(0.02);
		placeBig("wildcatter:gas_compressor", COMP, F(Direction.WEST));
		placeBig("wildcatter:teg_dehydrator", TEG, F(Direction.WEST));
		at(0.40);
		placeBig("wildcatter:ngl_chiller", CHILLER, F(Direction.WEST));
		placeBig("wildcatter:refrigeration_compressor", REFR, F(Direction.WEST));
		at(0.70);
		placeBig("wildcatter:stabilizer", STAB, F(Direction.NORTH));
		placeBig("wildcatter:stock_tank", NGT, F(Direction.NORTH));
		placeBig("wildcatter:flare_stack", FLARE, F(Direction.NORTH));
		// ground rods against the compressor, the chiller and the refrigeration compressor before they are read (they read UNGROUNDED)
		at(0.85);
		rodOnCamera(COMP, COMP.offset(6, 0, -3), "the gas compressor");
		rodOnCamera(CHILLER, CHILLER.offset(4, 0, -2), "the NGL chiller");
		rodOnCamera(REFR, REFR.offset(4, 0, -2), "the refrigeration compressor");
		settle();
		stopFilm();
	}

	/** A ground rod set on camera against {@code part}'s frame (given off camera before the film), so its readout says grounded. */
	private void rodOnCamera(BlockPos part, BlockPos near, String what) {
		BlockPos rod = rodCellBeside(part, near);
		if (rod == null) {
			log("WARNING: no cell beside " + what + " for its ground rod");
		} else {
			putBlock("wildcatter:ground_rod", rod);
		}
		mark(what + " grounded: " + reading(part));
	}

	/** A cell beside {@code part} (any of its cells, at its base) where a ground rod can stand in the earth, nearest {@code near}; null if none. */
	private BlockPos rodCellBeside(BlockPos part, BlockPos near) {
		java.util.Set<BlockPos> keep = new java.util.HashSet<>(keepCells());
		keep.removeIf(p -> p.getX() >= -488 && p.getX() <= -440 && p.getZ() >= 990 && p.getZ() <= 1040);   // the pad's box itself is free ground
		for (List<BlockPos> run : List.of(SEP_LINE, SUCTION, GAS_TRAIN, YGRADE, NATGAS, PIPELINE_N, PIPELINE_S, LPG_LINE, BUS_A, BUS_A_LAST, LPG_FEED, CRACK_TRAIN, LPG_BACK,
				ETHYLENE, FUEL_BACK, GAS3_FUEL, BUS_D, BUS_G3, BUS_G3_C)) {
			keep.addAll(run);
		}
		return server.computeOnServer(srv -> {
			ServerLevel level = srv.overworld();
			BlockPos best = null;
			double bestD = 1e9;
			for (BlockPos cell : dev.wildcatter.multiblock.BigParts.cellsAt(level, part)) {
				if (cell.getY() != part.getY()) {
					continue;
				}
				for (Direction d : Direction.Plane.HORIZONTAL) {
					BlockPos c = cell.relative(d);
					if (keep.contains(c) || !level.getBlockState(c).isAir() || !level.getBlockState(c.above()).isAir()
							|| !level.getBlockState(c.below()).isFaceSturdy(level, c.below(), Direction.UP)) {
						continue;
					}
					double dd = c.distSqr(near);
					if (dd < bestD) {
						bestD = dd;
						best = c.immutable();
					}
				}
			}
			return best;
		});
	}

	// ---- 12: separator gas over, the second gas set, the busway (P18, 3x) ------------------------------------------------------------------

	private void gasPower(int n) {
		give("wildcatter:gas_line", 128, "steel pipe, made off camera");
		for (String part : new String[] {"genset_base_frame", "radiator", "genset_gas_engine", "alternator", "genset_control_panel", "exhaust_silencer_large"}) {
			give("wildcatter:" + part, 1, "the second gas set's part, made off camera");
		}
		give("wildcatter:unit_substation", 1, "made off camera");
		give("wildcatter:busway_industrial", 64, "made off camera");
		standAt(feet(-466, 980), Vec3.atCenterOf(SEP_TOP));   // clear of episode five's live riser
		context.waitTicks(wanted(n, "gas_power") ? 40 : 3);
		startFilm(n, "gas_power");
		cue("P18");
		at(0.02);
		lay("wildcatter:gas_line", SEP_LINE);
		lay("wildcatter:gas_line", SUCTION);
		lay("wildcatter:gas_line", GAS_TRAIN);
		lay("wildcatter:gas_line", YGRADE);
		lay("wildcatter:gas_line", NATGAS);
		lay("wildcatter:gas_line", PIPELINE_N);
		at(0.40);
		assembleSet(GAS2, F(Direction.NORTH), true);
		at(0.65);
		placeBig("wildcatter:unit_substation", SUBA, F(Direction.EAST));
		lay("wildcatter:busway_industrial", BUS_A);
		lay("wildcatter:busway_industrial", BUS_A_LAST.subList(0, 1));   // one short of the refrigeration compressor's box
		mark("set: " + reading(GAS2));
		settle();
		stopFilm();
	}

	// ---- 13: what goes wrong: no refrigeration (P19), fixed (P20) ------------------------------------------------------------------------

	private void gasMistake(int n) {
		standAt(CHILLER.offset(4, 0, -2), Vec3.atCenterOf(CHILLER));
		context.waitTicks(wanted(n, "gas_mistake") ? 40 : 3);
		startFilm(n, "gas_mistake");
		cue("P19");
		at(0.03);
		startSet(GAS2);
		goTo(CHILLER.offset(4, 0, -2), Vec3.atCenterOf(COMP));
		for (int i = 0; i < 600 && !reading(COMP).contains("compressing"); i += 10) {
			context.waitTicks(10);
		}
		meter(COMP);
		for (int i = 0; i < 400 && !reading(CHILLER).contains("REFRIGERATION"); i += 10) {
			context.waitTicks(10);
		}
		at(0.70);
		meter(CHILLER);
		settle();
		cue("P20");
		at(0.15);
		lay("wildcatter:busway_industrial", BUS_A_LAST.subList(1, 2));
		for (int i = 0; i < 400 && !reading(REFR).contains("cooling"); i += 10) {
			context.waitTicks(10);
		}
		at(0.60);
		meter(REFR);
		settle();
		stopFilm();
	}

	// ---- 14: the plant running (P21) ---------------------------------------------------------------------------------------------------------

	private void gasRun(int n) {
		for (int i = 0; i < 1200 && !reading(STAB).contains("splitting"); i += 20) {
			context.waitTicks(20);
		}
		standAt(STAB.offset(4, 0, 3), Vec3.atCenterOf(STAB).add(0, 2, 0));
		startFilm(n, "gas_run");
		cue("P21");
		at(0.05);
		meter(CHILLER);
		at(0.45);
		meter(STAB);
		settle();
		stopFilm();
		log("gas plant: " + reading(COMP) + " | " + reading(CHILLER) + " | quest " + questDone("gas_plant"));
	}

	// ---- 15: the cracker set down, its pipes and water (P23, 2x) --------------------------------------------------------------------------

	private void plasticPlace(int n) {
		for (String part : new String[] {"lpg_bullet", "cracking_furnace", "quench_tower", "cracked_gas_compressor", "cold_box", "refrigeration_compressor",
				"polyethylene_reactor", "pelletizer"}) {
			give("wildcatter:" + part, 1, "the cracker's part, made off camera");
		}
		give("minecraft:hopper", 1, "made off camera");
		give("wildcatter:gas_line", 128, "steel pipe, made off camera");
		give("wildcatter:steam_turbine", 1, "made off camera");
		give("wildcatter:boiler", 1, "made off camera");
		give("wildcatter:firebox", 1, "made off camera");
		give("wildcatter:pump", 1, "made off camera");
		give("wildcatter:pipe", 3, "water pipe, made off camera");
		set(PHOPPER, Blocks.AIR.defaultBlockState());
		standAt(BULLET.offset(4, 0, -2), Vec3.atCenterOf(FURNACE));
		server.runCommand("time set 5000");
		context.waitTicks(wanted(n, "plastic_place") ? 40 : 3);
		startFilm(n, "plastic_place");
		cue("P23");
		at(0.02);
		placeBig("wildcatter:lpg_bullet", BULLET, F(Direction.WEST));
		placeBig("wildcatter:cracking_furnace", FURNACE, F(Direction.WEST));
		placeBig("wildcatter:quench_tower", QUENCH, F(Direction.WEST));
		placeBig("wildcatter:cracked_gas_compressor", CGC, F(Direction.WEST));
		placeBig("wildcatter:cold_box", COLD, F(Direction.WEST));
		placeBig("wildcatter:refrigeration_compressor", REFR2, F(Direction.WEST));
		placeBig("wildcatter:polyethylene_reactor", REACTOR, F(Direction.WEST));
		putBlock("minecraft:hopper", PHOPPER);
		placeBig("wildcatter:pelletizer", PELLET, F(Direction.WEST));
		at(0.55);
		lay("wildcatter:gas_line", LPG_LINE);
		lay("wildcatter:gas_line", LPG_FEED);
		lay("wildcatter:gas_line", CRACK_TRAIN);
		lay("wildcatter:gas_line", LPG_BACK);
		lay("wildcatter:gas_line", ETHYLENE);
		lay("wildcatter:gas_line", FUEL_BACK);
		lay("wildcatter:gas_line", PIPELINE_S);
		at(0.85);
		// real ports (Bfs06Scenes.plastic): the turbine faces F(north) (its box against the pump), the pump F(south) (its box against the
		// turbine's), its discharge from its top over and down into the furnace's water pipe
		smallSet(CFIRE, CBOIL, null, CTURB, F(Direction.NORTH), CPUMP, F(Direction.SOUTH), CTURB, F(Direction.EAST), CWATER, List.of(CPUMP.above(), CPIPE.above(), CPIPE));
		settle();
		stopFilm();
	}

	// ---- 16: the cracker's power (P24, 2x) -----------------------------------------------------------------------------------------------

	private void plasticPower(int n) {
		give("wildcatter:unit_substation", 2, "made off camera");
		give("wildcatter:busway_industrial", 64, "made off camera");
		for (String part : new String[] {"genset_base_frame", "radiator", "genset_gas_engine", "alternator", "genset_control_panel", "exhaust_silencer_large"}) {
			give("wildcatter:" + part, 1, "the third gas set's part, made off camera");
		}
		standAt(SUBB.offset(-4, 0, 2), Vec3.atCenterOf(SUBB));
		context.waitTicks(wanted(n, "plastic_power") ? 40 : 3);
		startFilm(n, "plastic_power");
		cue("P24");
		at(0.02);
		placeBig("wildcatter:unit_substation", SUBB, F(Direction.EAST));
		lay("wildcatter:busway_industrial", BUS_D);
		at(0.45);
		assembleSet(GAS3, F(Direction.NORTH), true);
		lay("wildcatter:gas_line", GAS3_FUEL);
		lay("wildcatter:busway_industrial", BUS_G3);
		mark("cracker: cgc " + reading(CGC) + " | reactor " + reading(REACTOR));
		settle();
		stopFilm();
	}

	// ---- 17: the bullet fills (P25, a time skip) -------------------------------------------------------------------------------------------

	private void plasticWait(int n) {
		sprint(() -> litres(BULLET) >= 150, 60000, "the bullet filling to 150 L of LPG");
		spectator();
		droneAt(n, "bullet", BULLET, cam(-10.0, 9.0, -10.0, 1.0, 1.0, 6.0), cam(-12.0, 9.0, 6.0, 1.0, 1.0, 6.0), "P25");   // further out: take 1 clipped the tank
		survival();
	}

	// ---- 18: one start at a time; the cracker running; sixteen sheets (P26, P27) --------------------------------------------------------------

	private void plasticRun(int n) {
		standAt(GAS3.offset(-3, 0, -3), Vec3.atCenterOf(GAS3));
		context.waitTicks(wanted(n, "plastic_run") ? 40 : 3);
		startFilm(n, "plastic_run");
		cue("P26");
		at(0.03);
		startSet(GAS3);
		at(0.35);
		placeBig("wildcatter:unit_substation", SUBC, F(Direction.EAST));
		lay("wildcatter:busway_industrial", BUS_G3_C);
		// clear of the set's exhaust (dry 2m: a minute of its smoke filling the view): over to the furnace, in reach of its meter
		// (dry 3: by the furnace its own stack's smoke filled the view): eight blocks east of the cracker's line, looking back at it
		BlockPos byFurnace = feet(FURNACE.getX() + 8, FURNACE.getZ() + 12);
		goTo(byFurnace, Vec3.atCenterOf(REACTOR).add(0, 2, 0));
		face(Vec3.atCenterOf(REACTOR).add(0, 2, 0), 10);
		for (int i = 0; i < 1200 && !reading(FURNACE).contains("cracking"); i += 10) {
			context.waitTicks(10);
		}
		at(0.75);
		meter(FURNACE);
		settle();
		cue("P27");
		// the wait for the sheets watched from east of the line, the pelletizer in view (dry 5: a close stare at a machine's underside)
		goTo(byFurnace, Vec3.atCenterOf(PELLET).add(0, 1, 0));
		face(Vec3.atCenterOf(PELLET).add(0, 1, 0), 12);
		for (int i = 0; i < 2400 && pelletSheets() < 16; i += 10) {
			context.waitTicks(10);
		}
		meter(PELLET);
		at(0.60);
		// the sixteen sheets out of the hopper under the pelletizer
		openBlock(PHOPPER);
		context.waitTicks(10);
		closeScreen();
		take16();
		settle();
		stopFilm();
		log("plastic: " + reading(PELLET) + " | sheets carried " + carried("wildcatter:plastic_sheet") + " | quest " + questDone("plastic"));
	}

	private int pelletSheets() {
		return server.computeOnServer(srv -> srv.overworld().getBlockEntity(PHOPPER) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h
				? java.util.stream.IntStream.range(0, h.getContainerSize()).map(i -> h.getItem(i).is(WildcatterItems.PLASTIC_SHEET) ? h.getItem(i).getCount() : 0).sum() : 0);
	}

	/** The hopper's sheets into the pocket, moved directly (the screen not shown). */
	private void take16() {
		int got = server.computeOnServer(srv -> {
			int n = 0;
			if (srv.overworld().getBlockEntity(PHOPPER) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				for (int i = 0; i < h.getContainerSize(); i++) {
					ItemStack s = h.getItem(i);
					if (s.is(WildcatterItems.PLASTIC_SHEET)) {
						n += s.getCount();
						sp(srv).getInventory().add(s.copy());
						h.setItem(i, ItemStack.EMPTY);
					}
				}
			}
			return n;
		});
		mark("took " + got + " plastic sheets");
	}

	// ---- 19: cables (P28, 3x; P29) -------------------------------------------------------------------------------------------------------

	private void cables(int n) {
		give("wildcatter:industrial_wire_hot[wildcatter:conductor_size=\"awg_12\"]", 3, "made off camera");
		give("wildcatter:industrial_wire_neutral[wildcatter:conductor_size=\"awg_12\"]", 1, "made off camera");
		give("wildcatter:ground_wire", 1, "made off camera");
		atTable(n, "cables", 3000, PAD_TABLE);
		openBlock(PAD_TABLE);
		cue("P28");
		Item ps = WildcatterItems.PLASTIC_SHEET;
		tableCraftBy(by(0.75), 3, new String[] {"php", "hnh", "pgp"}, keys('p', ps, 'h', item("wildcatter:industrial_wire_hot"), 'n', item("wildcatter:industrial_wire_neutral"),
				'g', item("wildcatter:ground_wire")), 1, "industrial cable");
		settle();
		// the medium-voltage cable, the same way (P29)
		give("wildcatter:mv_wire_hot", 3, "made off camera");
		give("wildcatter:mv_wire_neutral", 1, "made off camera");
		give("wildcatter:ground_wire", 1, "made off camera");
		cue("P29");
		tableCraftBy(by(0.55), 3, new String[] {"php", "hnh", "pgp"}, keys('p', ps, 'h', item("wildcatter:mv_wire_hot"), 'n', item("wildcatter:mv_wire_neutral"),
				'g', item("wildcatter:ground_wire")), 1, "MV cable");
		settle();
		closeScreen();
		stopFilm();
		log("cables: industrial " + carried("wildcatter:cable_industrial") + ", MV " + carried("wildcatter:cable_mv") + " | quest " + questDone("cables"));
		// the long runs' cable, made off camera
		give("wildcatter:cable_mv", 64, "made off camera");
		give("wildcatter:cable_industrial[wildcatter:conductor_size=\"awg_4_0\"]", 24, "4/0 cable for the rig's 480 V parts, made off camera");
	}

	// ---- 20: the seismograph: two deep fields (P30, P31) ---------------------------------------------------------------------------------

	private void seismograph(int n) {
		BlockPos at = new BlockPos(-458, S, 978);
		standAt(at, Vec3.atCenterOf(H));
		if (carried("wildcatter:seismograph") == 0) {
			give("wildcatter:seismograph", 1, "out of the chest");
		}
		hold(item("wildcatter:seismograph"));
		context.waitTicks(wanted(n, "seismograph") ? 40 : 3);
		startFilm(n, "seismograph");
		cue("P30");
		at(0.10);
		useHeld();
		mark("seismograph: " + overlay());
		at(0.60);
		walkTo(feet(H.getX() - 4, H.getZ() - 6));
		settle();
		cue("P31");
		at(0.10);
		useHeld();
		mark("seismograph at the rig: " + overlay());
		settle();
		stopFilm();
	}

	// ---- 21: the switchgear against the generator (P32, 2x) ---------------------------------------------------------------------------------

	private void switchgear(int n) {
		fuelPlant = true;
		plantCare();
		log("off camera: the steam plant kept in coal from here on; " + plantState());
		if (carried("minecraft:iron_pickaxe") == 0) {
			give("minecraft:iron_pickaxe", 1, "episode five's iron pickaxe (its world is set up without one)");
		}
		standAt(GSU.offset(-4, 0, 1), Vec3.atCenterOf(GSU));
		context.waitTicks(wanted(n, "switchgear") ? 40 : 3);
		startFilm(n, "switchgear");
		cue("P32");
		at(0.03);
		// the GSU and episode five's lineup taken up (an iron pickaxe), and the lineup set down against the generator's terminal
		hold(Items.IRON_PICKAXE);
		for (BlockPos part : new BlockPos[] {GSU, ROD5, FEEDER5, MAIN5}) {
			digInReach(part);
		}
		collect();
		mark("taken up: GSU " + carried("wildcatter:gsu_transformer") + ", main " + carried("wildcatter:mv_switchgear_main") + ", feeder " + carried("wildcatter:mv_switchgear_feeder"));
		at(0.55);
		placeBig("wildcatter:mv_switchgear_main", MAIN, Direction.WEST);
		placeBig("wildcatter:mv_switchgear_feeder", FEEDER, Direction.WEST);
		mark("main " + reading(MAIN) + " | feeder " + reading(FEEDER));
		settle();
		stopFilm();
	}

	// ---- 22: cable to the rig and its unit substation (P33, 6x) ---------------------------------------------------------------------------------

	private void cableRun(int n) {
		give("wildcatter:unit_substation", 1, "made off camera");
		int mvNeed = MV_RUN.size() + MV_BRANCH.size() - carried("wildcatter:cable_mv");
		if (mvNeed > 0) {
			give("wildcatter:cable_mv", mvNeed, "the rest of the MV cable, made off camera");
		}
		// the hopper's run is 4/0 all the way: the quest's small (12 AWG) lengths put away first, so none of them goes into it
		String small = server.computeOnServer(srv -> {
			var inv = sp(srv).getInventory();
			int big = 0, put = 0;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack st = inv.getItem(i);
				if (st.is(item("wildcatter:cable_industrial"))) {
					if (st.getDisplayName().getString().contains("4/0") || String.valueOf(st.getComponentsPatch()).toLowerCase(Locale.ROOT).replace("/", "_").contains("4_0")) {
						big += st.getCount();
					} else {
						put += st.getCount();
						inv.setItem(i, ItemStack.EMPTY);
					}
				}
			}
			return put + " small put away, " + big + " 4/0 carried";
		});
		log("off camera: cable sorted: " + small);
		int lvNeed = LV_HOPPER.size() - carried("wildcatter:cable_industrial");
		if (lvNeed > 0) {
			give("wildcatter:cable_industrial[wildcatter:conductor_size=\"awg_4_0\"]", lvNeed, "the rest of the 4/0 cable, made off camera");
		}
		standAt(FEEDER.offset(0, 0, 3), Vec3.atCenterOf(FEEDER).add(0, 2, 0));
		context.waitTicks(wanted(n, "cable_run") ? 40 : 3);
		startFilm(n, "cable_run");
		cue("P33");
		at(0.02);
		lay("wildcatter:cable_mv", MV_RUN);
		at(0.55);
		lay("wildcatter:cable_mv", MV_BRANCH);
		placeBig("wildcatter:unit_substation", U4, Direction.NORTH);
		lay("wildcatter:cable_industrial", LV_HOPPER);
		mark("unit substation " + reading(U4));
		settle();
		stopFilm();
	}

	// ---- 23: the rig set up, the top drive, water (P34, 2x) --------------------------------------------------------------------------------

	private void rig(int n) {
		// the pocket is full of the plants' leftovers: put away off camera before the rig's parts are handed over
		stashJunk(Items.BUCKET, item("wildcatter:busway_industrial"), item("wildcatter:gsu_transformer"),
				item("wildcatter:pole_transformer_mv"), item("wildcatter:mv_wire_hot"), item("wildcatter:seismograph"), item("wildcatter:unit_substation"));
		for (String part : new String[] {"rig_substructure", "rig_mast", "rig_drawworks", "mud_tanks", "mud_pump", "mud_pump", "rig_drive_house", "top_drive",
				"bop_stack", "bop_accumulator", "mud_hopper"}) {
			give("wildcatter:" + part, 1, "the land rig's part, made off camera");
		}
		give("wildcatter:steam_turbine", 1, "made off camera");
		give("wildcatter:boiler", 1, "made off camera");
		give("wildcatter:firebox", 1, "made off camera");
		give("wildcatter:pump", 1, "made off camera");
		give("wildcatter:pipe", 3, "made off camera");
		give("minecraft:hopper", 1, "made off camera");
		standAt(H.offset(0, 0, 12), Vec3.atCenterOf(H));
		context.waitTicks(wanted(n, "rig") ? 40 : 3);
		startFilm(n, "rig");
		cue("P34");
		at(0.02);
		placeBig("wildcatter:rig_substructure", SUB, Direction.NORTH);
		// each part clicked onto the ground near the rig snaps into its place (LandRig.snap): the mast and drawworks from in front
		// of the substructure, the tanks, pumps and drive house each at its own place
		BlockPos front = R(1, 0, 6);
		rigPart("wildcatter:rig_mast", front, MAST);
		rigPart("wildcatter:rig_drawworks", front, DRAWWORKS);
		rigPart("wildcatter:mud_tanks", TANKS, TANKS);
		rigPart("wildcatter:mud_pump", PUMP1, PUMP1);
		rigPart("wildcatter:mud_pump", PUMP2, PUMP2);
		rigPart("wildcatter:rig_drive_house", HOUSE, HOUSE);
		placeBig("wildcatter:bop_accumulator", ACCUM, Direction.NORTH);
		placeBig("wildcatter:mud_hopper", MHOPPER, Direction.SOUTH);
		putBlock("minecraft:hopper", MHOPPER.above(3));
		mark("rig: " + reading(SUB));
		at(0.50);
		// real ports (Bfs06Scenes.landRig): the pump faces north (its box east), the turbine south (its box west, against the pump's); the
		// pump's discharge from its top over and down into the tanks' pipe
		smallSet(RFIRE, RBOIL, null, RTURB, Direction.SOUTH, RPUMP, Direction.NORTH, RTURB, Direction.WEST, RWATER, List.of(RPUMP.above(), RPIPE.above(), RPIPE));
		at(0.80);
		// the top drive clicked into the mast (a click on any part of the rig), the BOP stack on the hole
		BlockPos sub = TANKS;   // any part of a built rig takes it (RigPartBlock.useItemOn); the tanks are at the player's height
		BlockPos st = standFor(sub, sub.offset(0, 0, 3), 4.2);
		if (st != null) {
			goTo(st, Vec3.atCenterOf(sub));
		}
		hold(item("wildcatter:top_drive"));
		useOn(sub, faceToward(sub));
		context.waitTicks(6);
		mark("top drive: " + overlay());
		rigPart("wildcatter:bop_stack", R(1, 0, 6), BOP);   // clicked on the ground in front, it goes over the hole (MudPartBlock.bopSlot)
		mark("rig: " + reading(SUB));
		if (reading(SUB).contains("NOT BUILT") || reading(SUB).contains("top drive MISSING") || reading(SUB).contains("NO BOP")) {
			throw new IllegalStateException("rig not ready: " + reading(SUB));
		}
		settle();
		stopFilm();
	}

	/** A rig part: the player walks within reach of {@code click} and sneak-clicks the ground there; it must snap into {@code place}. */
	private void rigPart(String id, BlockPos click, BlockPos place) {
		// never where the part will stand once it snaps into its place (dry 2m: the view inside the mud pump as it went down)
		java.util.Set<BlockPos> part = new java.util.HashSet<>();
		BlockState ps = block(id).defaultBlockState();
		if (ps.getBlock() instanceof dev.wildcatter.multiblock.BigPart) {
			part.addAll(dev.wildcatter.multiblock.BigParts.cells(place, ps));
		}
		part.add(place);
		BlockPos st = walkableStand(Vec3.atCenterOf(click.below()).add(0, 0.5, 0), 4.2, click.offset(0, 0, 3), part);
		if (st == null) {
			st = standFor(click.below(), click.offset(0, 0, 3), 4.2);
		}
		if (st != null) {
			goTo(st, Vec3.atCenterOf(click));
		}
		sneakPut(item(id), click.below(), Direction.UP);
		if (!state(place).is(block(id))) {
			BlockPos s2 = standFor(click.below(), click.offset(3, 0, 0), 4.0);
			log("rig part retry " + id + " from " + (s2 == null ? "here" : s2.toShortString()) + ": " + overlay());
			if (s2 != null) {
				goTo(s2, Vec3.atCenterOf(click));
			}
			sneakPut(item(id), click.below(), Direction.UP);
		}
		mark(id + " at " + place.toShortString() + ": " + state(place) + " | " + overlay());
		if (!state(place).is(block(id))) {
			throw new IllegalStateException(id + " did not go into its place at " + place.toShortString() + ": " + state(place) + " | " + overlay());
		}
	}

	// ---- 24: drilling to the casing point (P35, P36) ----------------------------------------------------------------------------------------

	private int target;

	private void drill(int n) {
		int top = server.computeOnServer(srv -> {
			var f = dev.wildcatter.block.Drilling.field(srv.overworld(), H);
			return f == null ? Integer.MIN_VALUE : f.topY();
		});
		target = H.getY() - 1 - top - 8;
		log("deep field top y " + top + ": the casing point at " + target + " m");
		log(server.computeOnServer(srv -> {
			var f = dev.wildcatter.block.Drilling.field(srv.overworld(), H);
			return f == null ? "no field under the hole" : String.format(Locale.ROOT, "field: deep %s, pore %.2f ppg, wellControl %s, kicks at 12.8 ppg %s, at 8.34 %s", f.deep(),
					dev.wildcatter.block.RigSubstructureBlockEntity.porePpg(f), dev.wildcatter.Rules.wellControl(),
					dev.wildcatter.block.RigSubstructureBlockEntity.kicks(f, 12.8), dev.wildcatter.block.RigSubstructureBlockEntity.kicks(f, 8.34));
		}));
		// the tanks to 45 m3, then the pump's pipe taken out, as the proof does (room for the barite later)
		sprint(() -> {
			java.util.regex.Matcher m = java.util.regex.Pattern.compile("mud water (\\d+) of 60").matcher(reading(SUB));
			return m.find() && Integer.parseInt(m.group(1)) >= 45;
		}, 12000, "the mud tanks filling to 45 m3");
		set(RPIPE, Blocks.AIR.defaultBlockState());
		set(RPIPE.above(), Blocks.AIR.defaultBlockState());   // the discharge's elbow touches the tanks too (Bfs06Scenes.landRig)
		standAt(MAIN.offset(-4, 0, 0), Vec3.atCenterOf(MAIN));
		context.waitTicks(wanted(n, "drill") ? 40 : 3);
		startFilm(n, "drill");
		cue("P35");
		at(0.02);
		for (int i = 0; i < 6 && !reading(MAIN).contains("CLOSED"); i++) {
			click(MAIN);
		}
		for (int i = 0; i < 6 && !reading(FEEDER).contains("CLOSED"); i++) {
			click(FEEDER);
		}
		settle();
		stopFilm();
		standAt(R(3, 6, -2), Vec3.atCenterOf(R(-1, 7, 1)));   // the floor clear of the drawworks (x -3..2, z 2..4): the mast and the hole
		click(CONSOLE);
		startFilm(n, "drilling");
		cue("P35b");
		mark("drilling: " + reading(SUB));
		settle();
		stopFilm();
		tripAndFix(n);
		// the skip runs the server 100 ticks at a time, and with the gas set the rig drills fast: it stops well short, so the casing point
		// is reached on camera and not overshot (an overshoot takes the LOT's new hole into the field before the choke is fitted)
		sprint(() -> rig() != null && rig().depthNow() >= target - 8, 100000, "drilling to eight metres above the casing point");
		if (rig().depthNow() > target - 1) {
			throw new IllegalStateException("the skip overshot the casing point: " + rig().depthNow() + " m of " + target);
		}
		if (rig().depthNow() < target - 8) {
			throw new IllegalStateException("drilling stopped short at " + rig().depthNow() + " m of " + target + ": " + reading(SUB) + " | " + plantState());
		}
		standAt(R(3, 6, -2), Vec3.atCenterOf(R(-1, 7, 1)));   // the floor clear of the drawworks (x -3..2, z 2..4): the mast and the hole
		startFilm(n, "casing_point");
		for (int i = 0; i < 4800 && rig().depthNow() < target - 1; i += 2) {
			context.waitTicks(2);
			if (i % 200 == 0) {
				plantCare();
			}
		}
		cue("P36");   // the last metre and the stop: the narration starts here, the drilling before it is the lead-in
		for (int i = 0; i < 2400 && rig().depthNow() < target; i += 2) {
			context.waitTicks(2);
		}
		click(CONSOLE);
		mark("stopped at " + rig().depthNow() + " m: " + reading(SUB));
		if (rig().depthNow() > target + 1) {
			throw new IllegalStateException("the casing point overshot: " + rig().depthNow() + " m of " + target);
		}
		at(0.55);
		bookOpen("casing_point");
		settle();
		context.setScreen(() -> null);
		stopFilm();
	}

	// ---- 24b: what goes wrong: the rig trips the plant (P50); the gas set beside it (P51); the relays (P52); the restart (P53) --------------

	private boolean fixed;

	private void tripAndFix(int n) {
		// P50: at the plant while the rig drills, until it trips; P50b the trip read with the meter
		// the generator is boxed in by the lineup, the drum, the turbine and the condenser: watch from the open east side, past the turbine
		BlockPos turbineCell = GEN.offset(4, 0, 0);   // the turbine casing's east cells (x -477..-476), any plant cell reads the plant
		standAt(GEN.offset(7, 0, 0), Vec3.atCenterOf(GEN).add(0, 0.5, 0));
		startFilm(n, "plant_trip");
		cue("P50");
		mark("drilling on the plant: " + reading(GEN) + " | rig " + reading(SUB));
		int waited = 0;
		for (; waited < 9000 && !reading(GEN).contains("TRIPPED"); waited += 10) {
			context.waitTicks(10);
		}
		if (!reading(GEN).contains("TRIPPED")) {
			throw new IllegalStateException("the plant should trip under the rig: " + reading(GEN) + " | rig " + reading(SUB));
		}
		log(String.format(Locale.ROOT, "the plant tripped after %.0f s of drilling at %d m: %s | rig %s", waited / 20.0, rig().depthNow(), reading(GEN), reading(SUB)));
		cue("P50b");
		at(0.05);
		hold(WildcatterItems.POWER_METER);
		context.waitTicks(4);
		useOn(turbineCell, Direction.EAST);
		mark("meter on the turbine: " + reading(GEN) + " | " + overlay());
		settle();
		stopFilm();
		// P51: the gas set beside the plant, its unit substation, its cable onto the feeder's, and gas from the separator
		for (String part : new String[] {"genset_base_frame", "radiator", "genset_gas_engine", "alternator", "genset_control_panel", "exhaust_silencer_large"}) {
			give("wildcatter:" + part, 1, "the plant's gas set's part, made off camera");
		}
		give("wildcatter:unit_substation", 1, "made off camera");
		give("wildcatter:cable_mv", MV_TIE.size(), "made off camera");
		give("wildcatter:ground_rod", 1, "made off camera (for episode 5's starting set)");
		give("wildcatter:gas_line", SET_GAS.size(), "steel pipe, made off camera");
		standAt(GAS4.offset(-1, 0, 6), Vec3.atCenterOf(GAS4).add(-3, 0, 0));
		context.waitTicks(wanted(n, "gas_set") ? 40 : 3);
		startFilm(n, "gas_set");
		cue("P51");
		at(0.02);
		assembleSet(GAS4, Direction.NORTH, true);
		at(0.55);
		placeBig("wildcatter:unit_substation", U5, Direction.SOUTH);
		lay("wildcatter:cable_mv", MV_TIE);
		lay("wildcatter:gas_line", SET_GAS);
		mark("gas set " + reading(GAS4) + " | unit substation " + reading(U5));
		settle();
		stopFilm();
		// P52: the relays' pickups stepped with the Power Meter: the feeder once (200 A), the main twice (400 A)
		standAt(FEEDER.offset(-3, 0, 0), Vec3.atCenterOf(FEEDER));
		startFilm(n, "pickup");
		cue("P52");
		at(0.30);
		stepPickup(FEEDER, 1);
		at(0.65);
		stepPickup(MAIN, 2);
		settle();
		stopFilm();
		if (!reading(FEEDER).contains("pickup 200 A") || !reading(MAIN).contains("pickup 400 A")) {
			throw new IllegalStateException("pickups not raised: feeder " + reading(FEEDER) + " | main " + reading(MAIN));
		}
		// P53: the restart the readouts ask for: the starting set, the plant reset and lit, the gas set, the breakers; P53b drilling again
		BlockPos beside = GEN.offset(-1, 0, 2);   // west of the feed pump, south of the lineup: in reach of the generator over the pump
		standAt(beside, Vec3.atCenterOf(Bfs05Episode.SMALL));   // before the film: no cut inside it
		startFilm(n, "restart");
		cue("P53");
		at(0.02);
		// a ground rod against episode 5's starting set before its readout is shown (take 1: it read UNGROUNDED on camera)
		rodOnCamera(Bfs05Episode.SMALL, beside, "episode 5's starting set");
		emptyHand();
		if (reading(Bfs05Episode.SMALL).contains("TRIPPED")) {
			useOn(Bfs05Episode.SMALL, Direction.UP);
			context.waitTicks(10);
			mark("starting set: " + reading(Bfs05Episode.SMALL));
		}
		BlockPos genTop = GEN.offset(0, 1, 1);   // the generator's upper cell on the south side, its face above the feed pump
		for (int i = 0; i < 3 && (reading(GEN).contains("TRIPPED") || reading(GEN).contains("COLD")); i++) {
			useOn(genTop, Direction.SOUTH);
			context.waitTicks(10);
			mark("plant clicked: " + reading(GEN) + " | " + overlay());
		}
		mark("plant: " + reading(GEN) + " | starting set " + reading(Bfs05Episode.SMALL));
		startSet(GAS4);
		// the wait for the plant watched from the set's front, looking at the plant (dry 2m: 45 s against a radiator)
		face(Vec3.atCenterOf(GEN).add(0, 1.5, 0), 20);
		for (int i = 0; i < 2400 && !reading(GEN).contains("RUNNING"); i += 10) {
			context.waitTicks(10);
		}
		for (BlockPos b : new BlockPos[] {MAIN, FEEDER}) {
			for (int i = 0; i < 6 && !reading(b).contains("CLOSED"); i++) {
				click(b);
			}
		}
		mark("restarted: plant " + reading(GEN) + " | set " + reading(GAS4) + " | main " + reading(MAIN) + " | feeder " + reading(FEEDER));
		settle();
		stopFilm();
		if (!reading(GEN).contains("RUNNING") || !reading(GAS4).contains("RUNNING")) {
			throw new IllegalStateException("not back up: plant " + reading(GEN) + " | set " + reading(GAS4));
		}
		fixed = true;
		standAt(R(3, 6, -2), Vec3.atCenterOf(R(-1, 7, 1)));   // the floor clear of the drawworks (x -3..2, z 2..4): the mast and the hole
		startFilm(n, "drilling_on");
		cue("P53b");
		mark("drilling on: " + reading(SUB));
		settle();
		stopFilm();
	}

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

	private void kiln(int n) {
		give("wildcatter:lime_kiln", 1, "made off camera");
		give("wildcatter:bagging_station", 1, "made off camera");
		give("wildcatter:empty_bulk_bag", 4, "made off camera");
		give("minecraft:hopper", 2, "made off camera");
		give("wildcatter:busway_industrial", 16, "made off camera");
		give("wildcatter:gas_line", 16, "made off camera");
		standAt(KILN.offset(-4, 0, -3), Vec3.atCenterOf(KILN));
		context.waitTicks(wanted(n, "kiln") ? 40 : 3);
		startFilm(n, "kiln");
		cue("P37");
		at(0.02);
		placeBig("wildcatter:lime_kiln", KILN, Direction.NORTH);
		placeBig("wildcatter:bagging_station", BAGGER, Direction.NORTH);
		putBlock("minecraft:hopper", BAGGER.above(4));
		set(BAGGER.below(), Blocks.AIR.defaultBlockState());
		putBlock("minecraft:hopper", BAGGER.below());
		lay("wildcatter:busway_industrial", BUS_KILN);
		lay("wildcatter:gas_line", KILN_GAS);
		server.computeOnServer(srv -> {   // limestone mined off camera, in a hopper on top of the kiln, and the bags in the station's hopper
			var level = srv.overworld();
			BlockPos topHopper = KILN.offset(1, 14, 1);
			level.setBlock(topHopper, Blocks.HOPPER.defaultBlockState(), 3);
			if (level.getBlockEntity(topHopper) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				for (int i = 0; i < 5; i++) {
					h.setItem(i, new ItemStack(dev.wildcatter.ore.OreBlocks.MINERALS.get(dev.wildcatter.ore.Ore.LIMESTONE), 64));
				}
			}
			if (level.getBlockEntity(BAGGER.above(4)) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				h.setItem(0, new ItemStack(WildcatterItems.EMPTY_BULK_BAG, 4));
			}
			return null;
		});
		log("given off camera: 320 limestone in a hopper on the kiln's top (mined off camera)");
		mark("kiln: " + reading(KILN));
		settle();
		cue("P38");
		// the fast-production commands are the beat here (decision 10: shown on screen): chat shown for them
		context.runOnClient(c -> c.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.FULL));
		at(0.05);
		context.runOnClient(c -> c.player.connection.sendCommand("wildcatter rule fastProduction true"));
		context.waitTicks(20);
		context.runOnClient(c -> c.player.connection.sendCommand("wildcatter rule timeScale 50"));
		context.waitTicks(20);
		face(Vec3.atCenterOf(KILN).add(0, 1.5, 0), 20);   // the kiln, not the grass, through the hold
		mark("fast production on at 50:1 | kiln " + reading(KILN));
		settle();
		stopFilm();
		double sec = sprint(() -> count(item("wildcatter:quicklime_bag")) + hopperCount(BAGGER.below(), "wildcatter:quicklime_bag") >= 4, 30000, "four quicklime bags at 50:1");
		server.runCommand("wildcatter rule timeScale 1");
		server.runCommand("wildcatter rule fastProduction false");
		log(String.format(Locale.ROOT, "kiln: 4 bags in %.0f s; fast production off again", sec));
	}

	private int hopperCount(BlockPos at, String id) {
		return server.computeOnServer(srv -> srv.overworld().getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h
				? java.util.stream.IntStream.range(0, h.getContainerSize()).map(i -> h.getItem(i).is(item(id)) ? h.getItem(i).getCount() : 0).sum() : 0);
	}

	// ---- 26: cement, the casing racked and set (P39) ---------------------------------------------------------------------------------------

	private void casing(int n) {
		server.computeOnServer(srv -> {   // the quicklime bags out of the station's hopper
			if (srv.overworld().getBlockEntity(BAGGER.below()) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				for (int i = 0; i < h.getContainerSize(); i++) {
					if (!h.getItem(i).isEmpty()) {
						sp(srv).getInventory().add(h.getItem(i).copy());
						h.setItem(i, ItemStack.EMPTY);
					}
				}
			}
			return null;
		});
		give("minecraft:clay_ball", 16, "dug off camera");
		if (!state(RIG_TABLE).is(Blocks.CRAFTING_TABLE)) {
			set(RIG_TABLE, Blocks.CRAFTING_TABLE.defaultBlockState());
			log("off camera: a crafting table set by the rig at " + RIG_TABLE.toShortString());
		}
		int joints = rig().jointsNeeded();
		give("wildcatter:casing_joint", joints, "made off camera: " + joints + " joints for " + target + " m");
		atTable(n, "cement", 3000, RIG_TABLE);
		openBlock(RIG_TABLE);
		cue("P39");
		tableCraftBy(by(0.70), 3, new String[] {" c ", "cqc", " c "}, keys('c', Items.CLAY_BALL, 'q', item("wildcatter:quicklime_bag")), 4, "oilwell cement");
		closeScreen();
		settle();
		stopFilm();
		// the drill floor has no stair: its shots are their own films (the edit cuts to it, P39b)
		standAt(R(3, 6, -2), Vec3.atCenterOf(R(-1, 7, 1)));   // the floor clear of the drawworks (x -3..2, z 2..4): the mast and the hole
		startFilm(n, "casing_run");
		cue("P39b");
		at(0.05);
		put(item("wildcatter:casing_joint"), CONSOLE, Direction.UP);   // a plain click racks them (sneaking would skip the rig)
		put(item("wildcatter:oilwell_cement"), CONSOLE, Direction.UP);
		at(0.55);
		sneakClick(CONSOLE);
		settle();
		stopFilm();
		double sec = sprint(() -> rig().shoeDepth() > 0 && rig().phase() == dev.wildcatter.block.RigSubstructureBlockEntity.Phase.IDLE, 300000, "running casing and waiting on cement");
		log(String.format(Locale.ROOT, "casing: %.0f s | %s", sec, reading(SUB)));
		if (rig().shoeDepth() <= 0) {
			throw new IllegalStateException("casing not set: " + reading(SUB) + " | " + plantState());
		}
	}

	// ---- 27: casing set; the LOT (P40) ---------------------------------------------------------------------------------------------------

	private void lot(int n) {
		standAt(R(3, 6, -2), Vec3.atCenterOf(R(-1, 7, 1)));   // the floor clear of the drawworks (x -3..2, z 2..4): the mast and the hole
		startFilm(n, "lot");
		cue("P40");
		at(0.02);
		mark("casing set: " + reading(SUB) + " | quest " + questDone("casing_point"));
		click(CONSOLE);
		for (int i = 0; i < 2400 && rig().depthNow() < rig().shoeDepth() + dev.wildcatter.Tuning.LOT_NEW_HOLE_M; i += 2) {
			context.waitTicks(2);
			if (i % 200 == 0) {
				plantCare();
			}
		}
		if (rig().depthNow() < rig().shoeDepth() + dev.wildcatter.Tuning.LOT_NEW_HOLE_M) {
			throw new IllegalStateException("the new hole for the LOT stopped short: " + reading(SUB) + " | " + plantState());
		}
		click(CONSOLE);
		for (int i = 0; i < 200 && rig().phase() != dev.wildcatter.block.RigSubstructureBlockEntity.Phase.IDLE; i += 5) {
			context.waitTicks(5);
		}
		at(0.55);
		sneakClick(CONSOLE);
		settle();
		stopFilm();
		log("LOT: quest " + questDone("leak_off_test") + " | " + reading(SUB));
	}

	// ---- 28: the choke manifold, separator, flare and panel (P42, 2x) ------------------------------------------------------------------------

	private void choke(int n) {
		for (String part : new String[] {"choke_manifold", "mud_gas_separator", "flare_stack", "remote_choke_panel"}) {
			give("wildcatter:" + part, 1, "made off camera");
		}
		standAt(MANIFOLD.offset(4, 0, -4), Vec3.atCenterOf(MANIFOLD));
		context.waitTicks(wanted(n, "choke") ? 40 : 3);
		startFilm(n, "choke");
		cue("P42");
		at(0.02);
		lay("wildcatter:gas_line", CHOKE_LINE);
		placeBig("wildcatter:choke_manifold", MANIFOLD, Direction.NORTH);
		placeBig("wildcatter:mud_gas_separator", MGS, Direction.NORTH);
		at(0.60);
		placeBig("wildcatter:flare_stack", RFLARE, Direction.NORTH);
		settle();
		stopFilm();
		// the separator's vent line on its top, 6 m up, and the choke panel: from the drill floor (no stair: its own film, P42b)
		standAt(R(3, 6, -4), Vec3.atCenterOf(R(2, 6, -8)));
		startFilm(n, "choke_floor");
		cue("P42b");
		at(0.05);
		for (BlockPos c : List.of(R(2, 6, -8), R(3, 6, -8))) {
			Direction from = state(c.below()).isAir() ? Direction.WEST : Direction.DOWN;
			quickSneakPut(item("wildcatter:gas_line"), c.relative(from), from.getOpposite());
			if (!state(c).is(block("wildcatter:gas_line"))) {
				throw new IllegalStateException("vent line not laid at " + c.toShortString() + " from the floor: " + state(c) + " | " + overlay());
			}
		}
		mark("vent line laid from the floor: separator " + reading(MGS));
		at(0.45);
		// the panel set from where the player stands at the floor's north edge, north of its place (it faces north, toward the player)
		placeBig("wildcatter:remote_choke_panel", CPANEL, Direction.NORTH, R(3, 6, -4));
		mark("rig: " + reading(SUB) + " | panel " + reading(CPANEL));
		settle();
		stopFilm();
	}

	// ---- 29: barite, milled and weighted off camera (P43, the card) ------------------------------------------------------------------------

	private double millSec, mixSec, killWeightSec;
	private int bariteBags;

	private void barite(int n) {
		give("wildcatter:barite_mill", 1, "made off camera (the quest's mill)");
		// the barite bags milled off camera (ore mined off camera), fed through the mud hopper a bag a minute until the mud is at 12.8 ppg
		long t0 = server.computeOnServer(srv -> srv.overworld().getGameTime());
		bariteBags = 0;
		log("barite start: hopper " + reading(MHOPPER) + " | unit substation " + reading(U4) + " | rig " + reading(SUB));
		for (BlockPos c : LV_HOPPER) {
			log("  cable " + c.toShortString() + ": " + state(c) + " | " + reading(c));
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			log("  beside the hopper's main cell " + d + ": " + state(MHOPPER.relative(d)));
		}
		for (int round = 0; round < 60 && rig().mudPpg() < 12.8; round++) {
			if (round == 4 && rig().mudPpg() < 8.6) {
				throw new IllegalStateException("barite not mixing: hopper " + reading(MHOPPER) + " | unit substation " + reading(U4) + " | rig " + reading(SUB));
			}
			int added = server.computeOnServer(srv -> {
				if (srv.overworld().getBlockEntity(MHOPPER.above(3)) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h && h.getItem(0).isEmpty()) {
					h.setItem(0, new ItemStack(WildcatterItems.BARITE_BAG, 16));
					return 16;
				}
				return 0;
			});
			bariteBags += added;
			sprint(() -> rig().mudPpg() >= 12.8, 1200, "mixing barite in");
		}
		mixSec = (server.computeOnServer(srv -> srv.overworld().getGameTime()) - t0) / 20.0;
		int left = server.computeOnServer(srv -> {
			int k = 0;
			if (srv.overworld().getBlockEntity(MHOPPER.above(3)) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				for (int i = 0; i < h.getContainerSize(); i++) {
					k += h.getItem(i).getCount();
				}
				h.clearContent();
			}
			if (dev.wildcatter.multiblock.BigParts.entity(srv.overworld(), MHOPPER) instanceof dev.wildcatter.block.MudHopperBlockEntity m) {
				for (ItemStack st : m.slots()) {
					k += st.getCount();
				}
				m.slots().clear();
			}
			return k;
		});
		int used = bariteBags - left;
		millSec = used * 1000.0 / dev.wildcatter.Tuning.BARITE_MILL_KGS;
		log(String.format(Locale.ROOT, "barite: mud %.2f ppg after %.0f s of game time mixing %d bags; milling %d t at 5 t an hour is %.0f s", rig().mudPpg(), mixSec,
				used, used, millSec));
		spectator();
		droneAt(n, "barite", MHOPPER, cam(9.0, 10.0, 8.0, 0.0, 1.5, 0.0), cam(10.0, 10.0, -5.0, 0.0, 1.5, 0.0), "P43");   // from the east, away from the rig's mast (dry 3, 5: through it)   // high and out: dry 2m clipped the rig's frame
		survival();
	}

	// ---- 30: drilled in: the kick, shut in (P44, P45) ----------------------------------------------------------------------------------------

	private void kick(int n) {
		standAt(R(3, 6, -2), Vec3.atCenterOf(R(-1, 7, 1)));   // the floor clear of the drawworks (x -3..2, z 2..4): the mast and the hole
		startFilm(n, "kick");
		cue("P44");
		at(0.03);
		click(CONSOLE);
		for (int i = 0; i < 6000 && rig().phase() != dev.wildcatter.block.RigSubstructureBlockEntity.Phase.KICK; i += 2) {
			context.waitTicks(2);
			if (i % 200 == 0) {
				plantCare();
			}
		}
		mark("KICK: " + reading(SUB));
		settle();
		cue("P45");
		at(0.05);
		sneakClick(CONSOLE);
		at(0.40);
		var sheet = rig().killSheet();
		mark(sheet == null ? "no kill sheet" : String.format(Locale.ROOT, "kill sheet: SIDPP %.0f, SICP %.0f, kill weight %.1f, ICP %.0f, FCP %.0f", sheet.sidpp(), sheet.sicp(),
				sheet.kmw(), sheet.icp(), sheet.fcp()));
		click(CPANEL);
		context.waitTicks(40);
		settle();
		context.setScreen(() -> null);
		stopFilm();
	}

	// ---- 31: weighted to the kill weight; the kill on the panel; WELL DEAD (P46, P47) ------------------------------------------------------

	private void kill(int n) {
		var sheet = rig().killSheet();
		double kmw = sheet == null ? 13.8 : sheet.kmw();
		give("wildcatter:barite_bag", 16, "milled off camera");
		standAt(MHOPPER.offset(3, 0, 2), Vec3.atCenterOf(MHOPPER));
		startFilm(n, "kill_weight");
		cue("P46");
		at(0.03);
		openBlock(MHOPPER.above(3));
		context.waitTicks(10);
		server.computeOnServer(srv -> {   // the bags shift-clicked into the hopper (with its screen open, so they show)
			if (srv.overworld().getBlockEntity(MHOPPER.above(3)) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				h.setItem(0, new ItemStack(WildcatterItems.BARITE_BAG, 16));
				var inv = sp(srv).getInventory();
				for (int i = 0; i < inv.getContainerSize(); i++) {
					if (inv.getItem(i).is(WildcatterItems.BARITE_BAG)) {
						inv.setItem(i, ItemStack.EMPTY);
					}
				}
			}
			return null;
		});
		context.waitTicks(20);
		closeScreen();
		mark("bags in the hopper: " + reading(MHOPPER));
		settle();
		stopFilm();
		final double kw = kmw;
		killWeightSec = sprint(() -> rig().mudPpg() >= kw - 1e-6, 24000, "mixing barite to the kill weight, a bag a minute");
		server.computeOnServer(srv -> {
			if (srv.overworld().getBlockEntity(MHOPPER.above(3)) instanceof net.minecraft.world.level.block.entity.HopperBlockEntity h) {
				h.clearContent();
			}
			if (dev.wildcatter.multiblock.BigParts.entity(srv.overworld(), MHOPPER) instanceof dev.wildcatter.block.MudHopperBlockEntity m) {
				m.slots().clear();
			}
			return null;
		});
		log(String.format(Locale.ROOT, "kill weight %.2f after %.0f s", rig().mudPpg(), killWeightSec));
		// the panel: the pump up, the choke worked by its lever to hold the schedule, until WELL DEAD
		standAt(CPANEL.offset(0, 0, 2), Vec3.atCenterOf(CPANEL));
		startFilm(n, "kill");
		cue("P46b");
		click(CPANEL);
		context.waitTicks(10);
		server.computeOnServer(srv -> rig().panel().pump(true));
		boolean[] pumpUp = {true};
		int tick = 0;
		while (rig().well() != null && tick < 30000) {
			server.computeOnServer(srv -> {
				var r = rig();
				var well = r.well();
				if (well != null && r.panel() != null) {
					if (r.panel().pumpOn() && well.spm() >= dev.wildcatter.Tuning.SCR_SPM - 1e-6) {
						pumpUp[0] = false;
					}
					var s = r.killSheet();
					if (r.panel().pumpOn() && s != null && well.strokes() > s.strokesCirculation() + 5 && !well.gasInHole() && well.lightestPpg() + 0.05 >= r.killWeight() - 1e-6) {
						r.panel().pump(false);
					}
					if (r.panel() != null && !r.panel().pumpOn() && well.strokes() < 1) {
						r.panel().pump(true);
						pumpUp[0] = true;
					}
					handChoke(r, pumpUp[0]);
				}
				return null;
			});
			context.waitTick();
			tick++;
			if (tick % 200 == 0) {
				plantCare();
			}
			if (tick % 600 == 0) {
				var w = rig().well();
				mark(w == null ? "dead" : String.format(Locale.ROOT, "killing: %s | DPP %.0f schedule %.0f casing %.0f choke %.2f", rig().killNote(), w.dppGauge(), rig().schedulePsi(), w.casingPsi(), w.choke()));
			}
			if (filming && cueName != null && filmTime() > cueAt + cueLen - 0.5) {
				settle();
				stopFilm();
			}
		}
		stopFilm();
		standAt(R(3, 6, -2), Vec3.atCenterOf(R(-1, 7, 1)));   // the floor clear of the drawworks (x -3..2, z 2..4): the mast and the hole
		startFilm(n, "dead");
		cue("P47");
		mark("well: " + reading(SUB) + " | quest " + questDone("choke_kill"));
		at(0.60);
		bookOpen("choke_kill");
		settle();
		context.setScreen(() -> null);
		stopFilm();
	}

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

	private void ends(int n) {
		spectator();
		server.runCommand("time set 11000");
		droneAt(n, "now", H, cam(-30.0, 28.0, 30.0, -10.0, 0.0, 10.0), cam(-10.0, 26.0, 40.0, -10.0, 0.0, 10.0), "P48");
		survival();
		standAt(PAD_TABLE.south(2), Vec3.atCenterOf(PAD_TABLE));
		startFilm(n, "chapter");
		cue("P49");
		at(0.04);
		bookOpen("cables");
		at(0.45);
		openQuest("choke_kill");
		at(0.75);
		openQuest("high_voltage");
		settle();
		context.setScreen(() -> null);
		stopFilm();
		spectator();
		server.runCommand("time set 12300");
		droneAt(n, "hook", PELLET, cam(-4.0, 3.0, -5.0, 0.0, 1.0, 2.0), cam(-5.0, 3.5, 3.0, 0.0, 1.0, 2.0), "P01");
		droneAt(n, "title", W(20, 0, 26), cam(-20.0, 10.0, -20.0, 0.0, 2.0, 0.0), cam(-16.0, 11.0, -24.0, 0.0, 2.0, 0.0), "title");
		server.runCommand("time set 8000");
		droneAt(n, "context", GEN, cam(30.0, 30.0, 40.0, 10.0, 0.0, 20.0), cam(10.0, 30.0, 50.0, 10.0, 0.0, 20.0), "P02");
		server.runCommand("time set 12500");
		droneAt(n, "outro", H, cam(16.0, 8.0, -14.0, 0.0, 10.0, 0.0), cam(14.0, 8.0, -8.0, 0.0, 10.0, 0.0), "outro");
		survival();
		log("at the end: rig " + reading(SUB) + " | plant " + reading(GEN) + " | main " + reading(MAIN) + " | gas plant " + reading(COMP) + " | cracker " + reading(PELLET)
				+ " | column " + reading(COLUMN));
	}

	private void atTable(int n, String film, long time) {
		atTable(n, film, time, tableNow);
	}

	private BlockPos tableNow = LEASE_TABLE;

	private void atTable(int n, String film, long time, BlockPos at) {
		tableNow = at;
		BlockPos st = standFor(at, at.south(2), 4.0);
		standAt(st != null ? st : at.south(2), Vec3.atCenterOf(at));
		server.runCommand("time set " + time);
		context.waitTicks(wanted(n, film) ? 60 : 3);
		startFilm(n, film);
	}

	/** A spectator drone move between two cameras relative to {@code origin}, as long as cue {@code name}'s target. */
	private void droneAt(int n, String name, BlockPos origin, Bfs06Films.Cam a, Bfs06Films.Cam b, String cueId) {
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
}
