package dev.wildcatter.gametest;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.CraneBlockEntity;
import dev.wildcatter.block.GasTurbineBlockEntity;
import dev.wildcatter.block.LoadBankBlockEntity;
import dev.wildcatter.block.RigSubstructureBlockEntity;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.fluid.Product;
import dev.wildcatter.item.SpoolItem;
import dev.wildcatter.multiblock.BigParts;
import dev.wildcatter.well.ReservoirData;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntFunction;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The TikTok trailer's Wildcatter films (WILDCATTER_ONLY=tiktok; never part of the full suite), 2026-12-02: shaded, vertical (a 540 x 960
 * window, filmed at 1080 x 1920, 60 fps of game time), no HUD and no readout card, golden hour and dusk. Four sets, each built with the
 * scenes' own builders in the trailers' generated world and run for real:
 * <ul>
 * <li>the rig (Films010's rigSite, the blowout scene's well): drilling into the deep field at 12.8 ppg, the kick nobody shuts in, the
 * blowout at the rig floor (shots 1-3);</li>
 * <li>the power set (Films010's turbine layout: two aeroderivative peakers, their 13.8 kV, GSUs and 138/12.47 kV substation
 * transformers, tied at 138 kV): from unit B's substation a 12.47 kV pole line (WildcatterClientGameTest's span and service drop
 * builds) to a pole transformer and a 120/240 V service drop to a house (shots 4-5); unit A started for real, its light-off (6), both
 * running (7);</li>
 * <li>the potline (WildcatterClientGameTest.potline's build): the peaker on four rectiformers, 180 kA through ten pots (8-9);</li>
 * <li>the cranes (WildcatterClientGameTest.cranes' build): the crawler crane setting a GSU 60 (10), the tower crane setting a pad-mount
 * transformer (11).</li>
 * </ul>
 * Films land in {@code build/scene-videos/tiktok_NN_<name>.mov}; every sound-worthy beat is logged as
 * {@code [tiktok] shot N event <what> at film tick T}. TIKTOK_SHOTS=2,5 films only those shots (a set none of whose shots is asked for
 * is not built).
 */
public class TikTokTrailerClientGameTest extends Films010ClientGameTest {
	private TestSingleplayerContext world;
	private Set<String> want;

	@Override
	public void runTest(ClientGameTestContext context) {
		String only = System.getenv("WILDCATTER_ONLY");
		if (only == null || !java.util.Arrays.asList(only.split(",")).contains("tiktok")) {
			return;
		}
		this.context = context;
		String pick = System.getenv("TIKTOK_SHOTS");
		want = pick == null || pick.isBlank() ? null : Set.of(pick.split(","));
		context.getInput().resizeWindow(540, 960);
		context.waitTicks(10);
		try (TestSingleplayerContext w = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> {
			s.setSeed(SEED);
			s.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
			s.setAllowCommands(true);
		}).create()) {
			world = w;
			server = w.getServer();
			context.waitTicks(40);
			server.computeOnServer(srv -> {
				var rules = srv.overworld().getGameRules();
				rules.set(net.minecraft.world.level.gamerules.GameRules.ADVANCE_TIME, false, srv);
				rules.set(net.minecraft.world.level.gamerules.GameRules.ADVANCE_WEATHER, false, srv);
				rules.set(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS, false, srv);
				rules.set(net.minecraft.world.level.gamerules.GameRules.SEND_COMMAND_FEEDBACK, false, srv);
				return null;
			});
			server.runCommand("weather clear");
			server.runCommand("difficulty peaceful");
			server.runCommand("gamemode spectator @p");
			server.runCommand("time set 11000");
			context.runOnClient(client -> {
				var o = client.options;
				o.applyGraphicsPreset(net.minecraft.client.GraphicsPreset.FANCY);
				o.renderDistance().set(12);
				o.particles().set(net.minecraft.server.level.ParticleStatus.ALL);
				o.bobView().set(false);
				o.fov().set(75);
				o.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY);
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			WildcatterClientGameTest.rules(server, true, "saltDomeGrid192", "mudGel", "wellControl", "chokeKill", "cavernStability");
			Runnable[] sets = {this::rigSet, this::powerSet, this::potlineSet, this::craneSet};
			int[][] shotsOf = {{1, 2, 3}, {4, 5, 6, 7}, {8, 9}, {10, 11}};
			for (int i = 0; i < sets.length; i++) {
				boolean any = false;
				for (int n : shotsOf[i]) {
					any |= wants(n);
				}
				if (!any) {
					continue;
				}
				try {
					sets[i].run();
				} catch (Throwable t) {
					say("set " + (i + 1) + " FAILED: " + t);
					t.printStackTrace();
				} finally {
					server.runCommand("tick sprint stop");
				}
			}
			for (ReservoirData.TestRegion r : regions) {
				ReservoirData.TEST_REGIONS.remove(r);
			}
		}
	}

	private boolean wants(int n) {
		return want == null || want.contains(String.valueOf(n));
	}

	private static void say(String text) {
		System.out.println("[tiktok] " + text);
	}

	private int filmShot;
	/** Ticks the camera holds at a shot's first place before it films, for the sections round it to draw. */
	private int settle = 100;

	/** A sound-worthy beat, by the film's tick (the film's second is tick / 20). */
	private void event(int t, String what) {
		say(String.format(Locale.ROOT, "shot %d event %s at film tick %d (%.2f s)", filmShot, what, t, t / 20.0));
	}

	// ---- filming ------------------------------------------------------------------------------------------------------------------------

	/** Each tick of a film, on the server thread: the tick number; false ends the film early. */
	interface Tick {
		boolean at(int t);
	}

	/**
	 * A film {@code tiktok_NN_<name>}: the world at {@code time}, the camera snapped to its first place and held there until every section
	 * round it is drawn, then moving from the first frame ({@code cam} gives it for each tick, on the test thread), {@code beat} run each
	 * tick on the server thread.
	 */
	private void shot(int n, String name, long time, int ticks, IntFunction<Cam> cam, Tick beat) {
		if (!wants(n)) {
			return;
		}
		String id = String.format(Locale.ROOT, "tiktok_%02d_%s", n, name);
		server.runCommand("time set " + time);
		server.runCommand("weather clear");
		Cam first = cam.apply(0);
		camera(first, true);
		context.waitTicks(settle);   // the client's chunks-render wait never settles under the shader kit (a minute's time-out): a fixed wait
		camera(first, true);
		context.waitTicks(20);
		filmShot = n;
		say("film " + id + " starts");
		Filming film = context.computeOnClient(client -> Filming.start(client, id));
		try {
			for (int t = 0; t <= ticks; t++) {
				camera(cam.apply(t), false);
				int tick = t;
				if (!server.computeOnServer(srv -> beat.at(tick))) {
					break;
				}
				context.waitTick();
			}
		} finally {
			if (film != null) {
				film.stop();
			}
			say("filmed " + id);
		}
	}

	private static double ease(double f) {
		f = Math.max(0, Math.min(1, f));
		return f * f * (3 - 2 * f);
	}

	/** A move from a to b over {@code ticks}, eased at both ends. */
	private static IntFunction<Cam> move(Cam a, Cam b, int ticks) {
		return t -> a.lerp(b, Math.max(0, Math.min(1, t / (double) ticks)));
	}

	/** A smooth path through the keys (Catmull-Rom on every value), eased over {@code ticks}. */
	private static IntFunction<Cam> path(int ticks, Cam... k) {
		return t -> {
			double f = ease(t / (double) ticks) * (k.length - 1);
			int i = Math.min(k.length - 2, (int) Math.floor(f));
			double u = f - i;
			Cam p0 = k[Math.max(0, i - 1)], p1 = k[i], p2 = k[i + 1], p3 = k[Math.min(k.length - 1, i + 2)];
			double[] a = vals(p0), b = vals(p1), c = vals(p2), d = vals(p3), r = new double[6];
			for (int j = 0; j < 6; j++) {
				r[j] = 0.5 * (2 * b[j] + (-a[j] + c[j]) * u + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * u * u + (-a[j] + 3 * b[j] - 3 * c[j] + d[j]) * u * u * u);
			}
			return new Cam(r[0], r[1], r[2], r[3], r[4], r[5]);
		};
	}

	private static double[] vals(Cam c) {
		return new double[] {c.x(), c.y(), c.z(), c.tx(), c.ty(), c.tz()};
	}

	/** An orbit round (cx, cz) at radius r, from angle a0 to a1 (degrees; 0 is south of the centre, 90 east), height y0 to y1, looking at (cx, ty, cz). */
	private static IntFunction<Cam> orbit(double cx, double cz, double ty, double r, double a0, double a1, double y0, double y1, int ticks) {
		return t -> {
			double f = ease(t / (double) ticks);
			double a = Math.toRadians(a0 + (a1 - a0) * f);
			return new Cam(cx + Math.sin(a) * r, y0 + (y1 - y0) * f, cz + Math.cos(a) * r, cx, ty, cz);
		};
	}

	// ---- set 1: the rig and the blowout ---------------------------------------------------------------------------------------------------

	/**
	 * The blowout scene's rig (Films010's rigSite: the land rig, BOP, choke system and remote panel over a forced deep oil field, cased and
	 * the LOT done), drilling 3 m above the field at 12.8 ppg. The kick comes, nobody shuts it in, and after the window the well blows out
	 * at the rig floor (RigSubstructureBlockEntity's BLOWOUT).
	 */
	private void rigSet() {
		rigSite();
		int top = field.topY();
		on(level -> {
			if (rig.phase() != RigSubstructureBlockEntity.Phase.IDLE) {
				rig.toggle();
			}
			rig.testHoldBit(false);
			weigh(rig, 12.8);
			rig.testDepth(hole.getY() - top - 3);
		});
		context.waitTicks(40);
		onS(srv -> rig.toggle());
		say("rig: drilling: " + read(rigPos()));
		// 2: drilling at golden hour: a crane-up the mast from the south-west, the sun behind the camera on the rig's face
		shot(2, "drilling", 12150, 150, path(150, new Cam(17.0, 2.0, 15.0, 30.0, 9.0, 0.0), new Cam(16.0, 9.0, 17.0, 30.0, 18.0, 0.0),
				new Cam(15.0, 18.0, 19.0, 30.0, 30.0, 0.0)), t -> {
					if (t == 0) {
						event(t, "drilling (rig running: drive house and drawworks)");
					}
					return true;
				});
		int[] seen = {0};
		boolean blew = waitUntil(() -> getS(srv -> {
			RigSubstructureBlockEntity.Phase p = rig.phase();
			if (p == RigSubstructureBlockEntity.Phase.KICK && seen[0] == 0) {
				seen[0] = 1;
				say("rig: KICK: " + rig.inspect().getString());
			}
			return p == RigSubstructureBlockEntity.Phase.BLOWOUT;
		}), 4000);
		if (!blew) {
			throw new IllegalStateException("no blowout: " + read(rigPos()));
		}
		say("rig: BLOWOUT: " + read(rigPos()));
		// 1: the cold open: low behind the mud pumps, into the low sun, pushing in on the jet over the rig floor
		shot(1, "blowout", 12200, 200, path(200, new Cam(54.0, 2.2, 12.0, 30.0, 11.0, 0.0), new Cam(49.0, 3.0, 9.0, 30.0, 11.5, 0.0),
				new Cam(44.0, 4.5, 6.5, 30.0, 12.0, 0.0)), t -> {
					if (t == 0) {
						event(t, "blowout already flowing (mud, oil and gas at the rig floor) - from the first frame");
					}
					return true;
				});
		// 3: the whole rig and the jet, a slow orbit from the south-east round to the south, rising
		shot(3, "blowout_wide", 12250, 180, orbit(30.0, 0.0, 13.0, 30.0, 140.0, 170.0, 4.0, 10.0, 180), t -> true);
		say("rig ok: " + read(rigPos()) + " | on fire " + rig.onFire());
	}

	// ---- set 2: power, from 138 kV to the house -------------------------------------------------------------------------------------------

	private void insulatorAt(net.minecraft.world.level.block.Block block, int x, int k, int z, String conductor) {
		insulator(block, A(x, k, z), conductor);
	}

	/**
	 * The turbine scene's two peakers (unit B on line by hook, unit A started for real), then off unit B's 138/12.47 kV substation
	 * transformer a 12.47 kV pole line: the cable out of its throat, a riser up the first pole to its pole-top insulator, 20 m spans of #2
	 * ACSR over four 40 ft poles; at the last a riser down to a fused cutout, a pole transformer, and the 120/240 V service drop over two
	 * 30 ft poles to a house (WildcatterClientGameTest.serviceDrop's build).
	 */
	private void powerSet() {
		site(11200, 600, new int[] {-50, 156, -30, 28}, 16, new int[] {-44, 150, -22, 22}, 6);
		pad(-44, -22, 150, 22, "minecraft:grass_block");
		int px = -45, pz = -5, qx = px + 44;
		BlockPos stationA = peaker(px, pz);
		BlockPos stationB = peaker(qx, pz);
		for (int x = px + 36; x <= qx + 36; x++) {
			put(x, 7, pz - 10, "wildcatter:cable_hv");   // the two units' 138 kV tied
		}
		BlockPos bankA = A(px + 29, 1, pz + 11), bankB1 = A(qx + 29, 1, pz + 11), bankB2 = A(qx + 32, 1, pz + 11);
		placeBig(WildcatterBlocks.LOAD_BANK, bankA, NORTH);
		placeBig(WildcatterBlocks.LOAD_BANK, bankB1, NORTH);
		placeBig(WildcatterBlocks.LOAD_BANK, bankB2, NORTH);
		// the 12.47 kV feeder: out of unit B's substation transformer's throat, east, up the riser to the first pole's top
		int zl = pz - 5, x0 = qx + 36;
		for (int x = x0; x <= x0 + 4; x++) {
			put(x, 1, zl, "wildcatter:cable_dist");
		}
		for (int k = 2; k <= 11; k++) {
			put(x0 + 4, k, zl, "wildcatter:cable_dist");
		}
		sizeCables(A(x0, 1, zl), A(x0 + 4, 11, zl), WildcatterBlocks.CABLE_DIST, ConductorSize.MV_500);
		int[] poles = {x0 + 5, x0 + 25, x0 + 45, x0 + 65};
		for (int p : poles) {
			placeBig(WildcatterBlocks.WOOD_POLE_40, A(p, 1, zl), NORTH);
			insulatorAt(WildcatterBlocks.INSULATOR_DIST, p, 11, zl, "a");
		}
		int last = poles[poles.length - 1];
		// the riser down the last pole to the cutout and the pole transformer (serviceDrop's, its x moved to the line's end)
		for (int k = 1; k <= 11; k++) {
			put(last + 1, k, zl, "wildcatter:dist_wire_hot");
		}
		int d = last + 1 - 18;   // serviceDrop's x 18 is our riser's
		put(19 + d, 1, zl, "wildcatter:fused_cutout[facing=east]");
		placeBig(WildcatterBlocks.WOOD_POLE_40, A(20 + d, 1, zl - 1), NORTH);
		put(20 + d, 1, zl, "wildcatter:pole_transformer[facing=west]");
		String hot = "wildcatter:wool_wire_hot", neutral = "wildcatter:wool_wire_neutral";
		put(21 + d, 1, zl, hot);
		for (int k = 1; k <= 9; k++) {
			put(21 + d, k, zl - 1, hot);
			put(21 + d, k, zl + 1, neutral);
		}
		put(20 + d, 0, zl, neutral);
		put(21 + d, 0, zl, neutral);
		put(21 + d, 0, zl + 1, neutral);
		for (int sp : new int[] {22 + d, 50 + d}) {
			placeBig(WildcatterBlocks.WOOD_POLE_30, A(sp, 1, zl), NORTH);
			placeBig(WildcatterBlocks.CROSSARM_DIST, A(sp, 8, zl - 1), Direction.EAST);
			insulatorAt(WildcatterBlocks.INSULATOR_LV, sp, 9, zl - 1, "a");
			insulatorAt(WildcatterBlocks.INSULATOR_LV, sp, 9, zl + 1, "n");
		}
		int hx = 51 + d;   // the house's service mast: hot and neutral down its west wall to the porch lamp
		for (int k = 1; k <= 9; k++) {
			put(hx, k, zl - 1, hot);
			put(hx, k, zl + 1, neutral);
		}
		put(hx, 1, zl, "wildcatter:electric_lamp");
		house(hx + 1, zl);
		context.waitTicks(20);
		for (int i = 1; i < poles.length; i++) {
			int a = poles[i - 1], b = poles[i];
			SpoolItem.Result r = getS(srv -> SpoolItem.connect(srv.overworld(), A(a, 11, zl), A(b, 11, zl), Voltage.DISTRIBUTION, false, 1024, ConductorSize.ACSR_SPARROW));
			say("span " + a + "-" + b + ": " + r);
		}
		for (int[] c : new int[][] {{zl - 1}, {zl + 1}}) {
			int zz = c[0];
			SpoolItem.Result r = getS(srv -> SpoolItem.connect(srv.overworld(), A(22 + d, 9, zz), A(50 + d, 9, zz), Voltage.LOW, true, 1024));
			say("service drop span z " + zz + ": " + r);
		}
		// power: unit B on line by hook carrying its two load banks; unit A's station set
		startPeaker(qx, pz, stationB);
		onS(srv -> {
			((LoadBankBlockEntity) BigParts.entity(srv.overworld(), bankB1)).setSteps(Tuning.LOAD_BANK_STEPS);
			((LoadBankBlockEntity) BigParts.entity(srv.overworld(), bankB2)).setSteps(Tuning.LOAD_BANK_STEPS);
		});
		startGenset(stationA, NORTH, 3000);
		context.waitTicks(200);
		BlockPos lamp = A(hx, 1, zl);
		boolean lit = getS(srv -> {
			var s = srv.overworld().getBlockState(lamp);
			return s.hasProperty(dev.wildcatter.block.LoadBlock.LIT) && s.getValue(dev.wildcatter.block.LoadBlock.LIT);
		});
		say("grid: lamp lit " + lit + " | cutout " + read(A(19 + d, 1, zl)) + " | pole unit " + read(A(20 + d, 1, zl)) + " | last pole top " + read(A(last, 11, zl))
				+ " | first pole top " + read(A(poles[0], 11, zl)) + " | unit B " + read(A(qx + 20, 1, pz)));
		// 4: the one sweeping move, 120 V to 138 kV: from the house's porch lamp up the service drop, along the 12.47 kV line west into
		// the low sun, to the substation transformer, the GSU and the turbines
		shot(4, "grid_sweep", 12500, 260, path(260,
				new Cam(hx - 6.0, 1.8, zl + 7.0, hx, 3.5, zl),
				new Cam(hx - 14.0, 6.0, zl + 9.0, last - 6.0, 9.0, zl),
				new Cam(poles[2] + 10.0, 10.0, zl + 10.0, poles[0], 9.0, zl),
				new Cam(x0 + 16.0, 9.0, zl + 13.0, x0 - 6.0, 4.0, zl - 1.0)), t -> {
					if (t == 0) {
						event(t, "house lamp lit (120/240 V service)");
					}
					return true;
				});
		// 5: the house at dusk, its porch lamp on the service drop, the pole transformer behind
		shot(5, "house", 12900, 140, move(new Cam(hx - 9.0, 2.5, zl + 10.0, hx + 2.0, 4.0, zl - 2.0), new Cam(hx - 13.0, 4.5, zl + 7.0, hx + 1.0, 5.0, zl - 2.0), 140), t -> true);
		// unit A: the start button; the purge, then the light-off and the run-up
		GasTurbineBlockEntity gt = at(A(px + 20, 1, pz), GasTurbineBlockEntity.class);
		var gen = getS(srv -> gt.generatorPart());
		onS(srv -> gt.setWantRun(true));
		long pressed = getS(srv -> srv.overworld().getGameTime());
		say("unit A: START at game tick " + pressed + ": " + read(A(px + 20, 1, pz)));
		long purge = (long) (Tuning.AERO_PURGE_SECONDS * 20);
		waitUntil(() -> getS(srv -> srv.overworld().getGameTime()) - pressed >= purge - 220, 2400);
		// 6: the light-off: low by unit A's exhaust stack, looking up into the evening, the puff out of the stack
		int[] litAt = {-1};
		shot(6, "lightoff", 12050, 420, move(new Cam(px + 31.0, 1.8, pz + 29.0, px + 21.5, 11.0, pz + 15.5), new Cam(px + 28.0, 2.4, pz + 25.0, px + 21.5, 12.0, pz + 15.5), 420), t -> {
			if (gt.phase() == GasTurbineBlockEntity.Phase.RUNUP && litAt[0] < 0) {
				litAt[0] = t;
				event(t, "LIGHT-OFF (unit A lights; the run-up begins)");
			}
			return litAt[0] < 0 || t < litAt[0] + 160;
		});
		if (litAt[0] < 0 && wants(6)) {
			say("unit A: no light-off in the film: " + read(A(px + 20, 1, pz)));
		}
		boolean closed = waitUntil(() -> getS(srv -> gen.breakerClosed()), 3600);
		say("unit A: breaker closed " + closed + ": " + read(A(px + 20, 1, pz)) + " | gen " + read(A(px + 25, 1, pz + 1)));
		onS(srv -> ((LoadBankBlockEntity) BigParts.entity(srv.overworld(), bankA)).setSteps(Tuning.LOAD_BANK_STEPS));
		context.waitTicks(100);
		// 7: both units running, low from the east past unit B along the row to unit A, into the low sun
		shot(7, "peakers", 12300, 180, move(new Cam(qx + 44.0, 2.5, pz + 32.0, px + 34.0, 8.0, pz + 6.0), new Cam(qx + 38.0, 5.0, pz + 29.0, px + 34.0, 9.0, pz + 6.0), 180), t -> {
			if (t == 0) {
				event(t, "both turbines running (hum and whine)");
			}
			return true;
		});
		say("power ok: unit A " + read(A(px + 20, 1, pz)) + " | unit B " + read(A(qx + 20, 1, pz)));
	}

	/** A small house east of its service mast at x hx-1: planked walls, glass, a gabled roof. */
	private void house(int x1, int zc) {
		int x2 = x1 + 7, z1 = zc - 5, z2 = zc + 5;
		fill(x1, 1, z1, x2, 4, z2, "minecraft:spruce_planks");
		fill(x1 + 1, 1, z1 + 1, x2 - 1, 4, z2 - 1, "minecraft:air");
		fill(x1, 0, z1, x2, 0, z2, "minecraft:stone_bricks");
		for (int x = x1 + 2; x <= x2 - 2; x += 3) {
			fill(x, 2, z1, x, 3, z1, "minecraft:glass_pane");
			fill(x, 2, z2, x, 3, z2, "minecraft:glass_pane");
		}
		fill(x1, 2, zc - 3, x1, 3, zc - 3, "minecraft:glass_pane");
		fill(x1, 6, zc, x1, 7, zc, "minecraft:glass_pane");
		fill(x2, 2, zc - 2, x2, 3, zc - 2, "minecraft:glass_pane");
		fill(x2, 2, zc + 2, x2, 3, zc + 2, "minecraft:glass_pane");
		fill(x1, 1, zc + 2, x1, 2, zc + 2, "minecraft:air");
		put(x1, 1, zc + 2, "minecraft:spruce_door[facing=west,half=lower]");
		put(x1, 2, zc + 2, "minecraft:spruce_door[facing=west,half=upper]");
		for (int i = 0; i <= 5; i++) {
			fill(x1, 5 + i, z1 - 1 + i, x2 + 1, 5 + i, z1 - 1 + i, "minecraft:dark_oak_stairs[facing=south]");
			fill(x1, 5 + i, z2 + 1 - i, x2 + 1, 5 + i, z2 + 1 - i, "minecraft:dark_oak_stairs[facing=north]");
			if (i > 0 && i < 5) {
				fill(x1, 5, z1 - 1 + i, x1, 4 + i, z1 - 1 + i, "minecraft:spruce_planks");
				fill(x1, 5, z2 + 1 - i, x1, 4 + i, z2 + 1 - i, "minecraft:spruce_planks");
				fill(x2, 5, z1 - 1 + i, x2, 4 + i, z1 - 1 + i, "minecraft:spruce_planks");
				fill(x2, 5, z2 + 1 - i, x2, 4 + i, z2 + 1 - i, "minecraft:spruce_planks");
			}
		}
		fill(x1, 5, zc, x1, 5, zc, "minecraft:spruce_planks");
		fill(x1, 8, zc, x1, 9, zc, "minecraft:spruce_planks");
		fill(x2, 5, zc, x2, 9, zc, "minecraft:spruce_planks");
		fill(x1, 10, zc, x2 + 1, 10, zc, "minecraft:dark_oak_slab");
	}

	// ---- set 3: the potline ----------------------------------------------------------------------------------------------------------------

	/**
	 * WildcatterClientGameTest.potline's build on a pad (its y the ground, its up our k 1): the peaker's turbine, generator and GSU; 138 kV
	 * to four rectiformers; the 180 kA DC bus through ten pots in two rows; the fume treatment centre and its fan on a 10 MVA step-down
	 * and soft starter; the casting machine and the pots' auxiliaries on diesel sets. Started as it starts them.
	 */
	private void potlineSet() {
		site(13000, 600, new int[] {-12, 122, -60, 46}, 16, new int[] {-5, 115, -55, 40}, 6);
		pad(-6, -56, 116, 40, "minecraft:grass_block");
		Direction south = Direction.SOUTH;
		BlockPos gtPos = A(20, 1, 0);
		placeBig(WildcatterBlocks.AERO_TURBINE, gtPos, NORTH);
		placeBig(WildcatterBlocks.AERO_INLET_HOUSE, A(20, 1, -5), NORTH);
		placeBig(WildcatterBlocks.AERO_EXHAUST_STACK, A(20, 1, 14), NORTH);
		placeBig(WildcatterBlocks.AERO_GENERATOR, A(25, 1, 1), NORTH);
		placeBig(WildcatterBlocks.GEN_BREAKER_3000, A(26, 1, 8), NORTH);
		placeBig(WildcatterBlocks.GSU_60, A(36, 1, 8), NORTH);
		BlockPos fuelTank = A(14, 1, 4);
		placeBig(WildcatterBlocks.STOCK_TANK, fuelTank, NORTH);
		put(18, 1, 6, "wildcatter:gas_line");
		put(19, 1, 6, "wildcatter:gas_line");
		for (int x = 26; x <= 37; x++) {
			put(x, 1, 10, "wildcatter:bus_duct_gen");
		}
		put(36, 1, 9, "wildcatter:bus_duct_gen");
		sizeCables(A(26, 1, 9), A(37, 1, 10), WildcatterBlocks.BUS_DUCT_GEN, ConductorSize.BUS_DUCT_3000);
		BlockPos starter = A(10, 1, 2);
		genset(starter, NORTH, false);
		inlineTransformer(WildcatterBlocks.UNIT_SUBSTATION, starter, Direction.EAST, false);
		for (int x = 15; x <= 19; x++) {
			put(x, 1, 2, "wildcatter:cable_mv");
		}
		for (int zz = -4; zz <= 4; zz++) {
			put(36, 7, zz, "wildcatter:cable_hv");
		}
		for (int k = 1; k <= 6; k++) {
			put(36, k, -4, "wildcatter:cable_hv");
		}
		for (int x = 37; x <= 44; x++) {
			put(x, 1, -4, "wildcatter:cable_hv");
		}
		for (int zz = -28; zz <= -5; zz++) {
			put(44, 1, zz, "wildcatter:cable_hv");
		}
		BlockPos[] units = new BlockPos[4];
		for (int u = 0; u < 4; u++) {
			units[u] = A(45, 1, -28 + 6 * u);
			placeBig(WildcatterBlocks.RECTIFORMER, units[u], NORTH);
		}
		BlockPos[] row1 = new BlockPos[5], row2 = new BlockPos[5];
		for (int p = 0; p < 5; p++) {
			row1[p] = A(60 + 6 * p, 1, -13);
			placeBig(WildcatterBlocks.POT, row1[p], NORTH);
			row2[p] = A(89 - 6 * p, 1, 13);
			placeBig(WildcatterBlocks.POT, row2[p], south);
		}
		for (int x = 53; x <= 59; x++) {
			put(x, 3, -8, "wildcatter:dc_bus_180k[axis=x]");
		}
		put(59, 2, -8, "wildcatter:dc_bus_180k[axis=y]");
		for (int zz = -8; zz <= 8; zz++) {
			put(90, 2, zz, "wildcatter:dc_bus_180k[axis=z]");
		}
		put(59, 2, 8, "wildcatter:dc_bus_180k[axis=y]");
		for (int x = 53; x <= 59; x++) {
			put(x, 1, 8, "wildcatter:dc_bus_180k[axis=x]");
		}
		for (int zz = -8; zz <= 7; zz++) {
			put(53, 1, zz, "wildcatter:dc_bus_180k[axis=z]");
		}
		placeBig(WildcatterBlocks.FUME_TREATMENT_CENTRE, A(60, 1, -40), NORTH);
		placeBig(WildcatterBlocks.FTC_FAN, A(60, 1, -46), NORTH);
		for (int zz = -40; zz <= -8; zz++) {
			put(59, 6, zz, "wildcatter:gas_line");
		}
		for (int k = 1; k <= 5; k++) {
			put(59, k, -40, "wildcatter:gas_line");
		}
		put(62, 13, -38, "minecraft:hopper");
		put(62, 0, -38, "minecraft:hopper");
		for (int zz = -30; zz <= -29; zz++) {
			put(44, 1, zz, "wildcatter:cable_hv");
		}
		for (int k = 2; k <= 5; k++) {
			put(44, k, -30, "wildcatter:cable_hv");
		}
		placeBig(WildcatterBlocks.SUBSTATION_TRANSFORMER_10, A(44, 1, -34), south);
		for (int zz = -48; zz <= -35; zz++) {
			put(44, 1, zz, "wildcatter:cable_mv");
		}
		for (int k = 2; k <= 4; k++) {
			put(44, k, -48, "wildcatter:cable_mv");
		}
		for (int x = 45; x <= 57; x++) {
			put(x, 4, -48, "wildcatter:cable_mv");
		}
		BlockPos fanStarter = A(57, 1, -48);
		placeBig(WildcatterBlocks.SOFT_STARTER_MV, fanStarter, NORTH);
		for (int[] c : new int[][] {{57, -47}, {58, -47}, {59, -47}, {59, -46}}) {
			put(c[0], 1, c[1], "wildcatter:cable_mv");
		}
		placeBig(WildcatterBlocks.CASTING_MACHINE, A(45, 1, 20), NORTH);
		put(46, 0, 22, "minecraft:hopper");
		BlockPos lvSet = A(40, 1, 20);
		genset(lvSet, NORTH, false);
		put(41, 1, 20, "wildcatter:busway_industrial");
		for (int x = 42; x <= 44; x++) {
			put(x, 1, 20, "wildcatter:cable_industrial");
		}
		BlockPos auxSet = A(75, 1, -20);
		genset(auxSet, NORTH, false);
		for (int zz = -20; zz <= -14; zz++) {
			put(76, 1, zz, "wildcatter:cable_industrial");
		}
		for (int x = 60; x <= 91; x++) {
			put(x, 1, -14, "wildcatter:cable_industrial");
			put(x, 1, 14, "wildcatter:cable_industrial");
		}
		for (int zz = -13; zz <= 13; zz++) {
			put(91, 1, zz, "wildcatter:cable_industrial");
		}
		fillTank(fuelTank, Product.KEROSENE, 40_000);
		startGenset(starter, NORTH, 2000);
		GasTurbineBlockEntity gt = at(gtPos, GasTurbineBlockEntity.class);
		onS(srv -> gt.setWantRun(true));
		context.waitTicks(200);
		onS(srv -> gt.skipStartForTest(false));
		context.waitTicks(100);
		onS(srv -> gt.skipRampForTest());
		onS(srv -> ((dev.wildcatter.block.StarterCabinetBlockEntity) srv.overworld().getBlockEntity(fanStarter)).pushButton());
		startGenset(lvSet, NORTH, 2000);
		startGenset(auxSet, NORTH, 2000);
		server.runCommand("item replace block " + A(62, 13, -38).getX() + " " + A(62, 13, -38).getY() + " " + A(62, 13, -38).getZ() + " container.0 with wildcatter:alumina_bag 4");
		boolean on = waitUntil(() -> getS(srv -> Math.abs(((dev.wildcatter.block.PotBlockEntity) srv.overworld().getBlockEntity(row1[0])).amps() - 180_000) < 3_000), 1200);
		say("potline: 180 kA " + on + " | unit 1 " + read(units[0]) + " | pot 1 " + read(row1[0]) + " | turbine " + read(gtPos));
		// 8: the rectiformers from their 138 kV side, a dolly along the four units, the pots beyond
		shot(8, "rectiformers", 12300, 150, move(new Cam(37.0, 3.5, -35.0, 49.0, 3.0, -27.0), new Cam(37.5, 5.0, -2.0, 50.0, 3.0, -10.0), 150), t -> {
			if (t == 0) {
				event(t, "rectiformers on line, 180 kA (transformer hum)");
			}
			return true;
		});
		// 9: the potroom: up from the aisle between the two rows, the pots marching away east
		shot(9, "potroom", 12400, 160, move(new Cam(57.0, 2.5, 0.0, 80.0, 2.0, 0.0), new Cam(54.0, 17.0, 3.0, 82.0, 1.0, 0.0), 160), t -> true);
		say("potline ok: " + read(row1[0]) + " | " + read(units[3]));
	}

	// ---- set 4: the cranes -----------------------------------------------------------------------------------------------------------------

	private CraneBlockEntity crane(BlockPos at) {
		return getS(srv -> (CraneBlockEntity) srv.overworld().getBlockEntity(at));
	}

	/** Where to look at a crane's hook: its world position this tick, in site coordinates. */
	private double[] hook(CraneBlockEntity c) {
		return getS(srv -> {
			double[] h = c.hookWorld(srv.overworld().getGameTime());
			return new double[] {h[0] - ox, h[1] - gy, h[2] - oz};
		});
	}

	private double slewDeg(CraneBlockEntity c) {
		return getS(srv -> c.hookAt(srv.overworld().getGameTime())[0]);
	}

	/** Waits (the game sprinting) until the crane carries; then, at real speed, until its hook slews. */
	private void untilSwinging(CraneBlockEntity c, java.util.function.BooleanSupplier ready, String what, boolean swing) {
		server.runCommand("tick sprint 40000");
		boolean picked = waitUntil(ready, 4000);
		server.runCommand("tick sprint stop");
		context.waitTicks(5);
		say(what + ": carrying " + picked + " | " + getS(srv -> c.inspect().getString()));
		if (!swing) {
			return;
		}
		double was = slewDeg(c);
		for (int t = 0; t < 2400; t += 5) {
			context.waitTicks(5);
			double now = slewDeg(c);
			if (Math.abs(now - was) > 0.2) {
				break;
			}
			was = now;
		}
		say(what + ": swinging | " + getS(srv -> c.inspect().getString()));
	}

	/**
	 * WildcatterClientGameTest.cranes' build on a pad (its y our k 1): the tower crane on a diesel set's 480 V with a surveyed site
	 * (all but its last two lifts set: a pallet of stone bricks and a 480 V pad-mount transformer), and the crawler crane on its 32 m
	 * boom with a GSU 60 surveyed 9 m north. The tower crane works its last lifts; then the GSU goes into the crawler's chest.
	 */
	private void craneSet() {
		site(14000, 600, new int[] {-6, 90, -26, 46}, 14, new int[] {0, 80, -20, 40}, 5);
		pad(0, -22, 84, 42, "minecraft:grass_block");
		BlockPos tower = A(20, 1, 0);
		placeBig(WildcatterBlocks.TOWER_CRANE, tower, NORTH);
		BlockPos set = A(12, 1, 0);
		genset(set, NORTH, false);
		for (int x = 13; x <= 19; x++) {
			put(x, 1, 0, "wildcatter:cable_industrial");
		}
		BlockPos origin = A(30, 1, 10);
		fill(31, 1, 11, 35, 1, 15, "minecraft:stone_bricks");
		placeBig(WildcatterBlocks.PADMOUNT_480, A(33, 2, 13), NORTH);
		String towerData = getS(srv -> dev.wildcatter.item.SurveyToolItem.record(srv.overworld(), origin, origin.offset(6, 4, 6)).compressed());
		fill(30, 1, 10, 36, 5, 16, "minecraft:air");
		int[] towerLifts = {0};
		String seeded = getS(srv -> {
			srv.overworld().setBlock(origin, WildcatterBlocks.SITE_MARKER.defaultBlockState(), 3);
			dev.wildcatter.block.SiteMarkerBlockEntity marker = (dev.wildcatter.block.SiteMarkerBlockEntity) srv.overworld().getBlockEntity(origin);
			marker.set(towerData, 0);
			java.util.List<dev.wildcatter.blueprint.Blueprint.Lift> lifts = marker.lifts();
			for (int i = 0; i < lifts.size() - 2; i++) {
				dev.wildcatter.blueprint.Surveys.setLift(srv.overworld(), origin, marker.blueprint(), marker.states(), lifts.get(i));
			}
			marker.recount();
			towerLifts[0] = lifts.size();
			return lifts.size() + " lifts, the last " + marker.describe(lifts.get(lifts.size() - 1));
		});
		BlockPos chest = A(26, 1, 2);
		put(26, 1, 2, "minecraft:chest");
		server.runCommand("item replace block " + chest.getX() + " " + chest.getY() + " " + chest.getZ() + " container.0 with minecraft:stone_bricks 64");
		server.runCommand("item replace block " + chest.getX() + " " + chest.getY() + " " + chest.getZ() + " container.1 with wildcatter:padmount_480 1");
		BlockPos crawler = A(60, 1, 0);
		placeBig(WildcatterBlocks.CRAWLER_CRANE, crawler, NORTH);
		BlockPos tank = A(52, 1, 2);
		placeBig(WildcatterBlocks.STOCK_TANK, tank, NORTH);
		fillTank(tank, Product.DIESEL, 5_000);
		for (int x = 56; x <= 59; x++) {
			put(x, 1, 3, "wildcatter:gas_line");
		}
		BlockPos gsuOrigin = A(61, 1, -8);
		placeBig(WildcatterBlocks.GSU_60, A(65, 1, -3), NORTH);
		String gsuData = getS(srv -> dev.wildcatter.item.SurveyToolItem.record(srv.overworld(), gsuOrigin, gsuOrigin.offset(7, 9, 6)).compressed());
		fill(61, 1, -8, 68, 10, -2, "minecraft:air");
		onS(srv -> {
			srv.overworld().setBlock(gsuOrigin, WildcatterBlocks.SITE_MARKER.defaultBlockState(), 3);
			((dev.wildcatter.block.SiteMarkerBlockEntity) srv.overworld().getBlockEntity(gsuOrigin)).set(gsuData, 0);
		});
		BlockPos crawlerChest = A(69, 1, 4);
		put(69, 1, 4, "minecraft:chest");
		onS(srv -> {
			CraneBlockEntity c = (CraneBlockEntity) srv.overworld().getBlockEntity(crawler);
			while (c.boom() != 3) {
				c.nextBoom();
			}
		});
		CraneBlockEntity tc = crane(tower), cc = crane(crawler);
		say("cranes: tower site " + seeded);
		camera(new Cam(45.0, 30.0, 40.0, 45.0, 0.0, 0.0), true);
		startGenset(set, NORTH, 2000);
		say("cranes: tower " + read(tower) + " | crawler " + read(crawler));
		// the tower crane: its last lift (the pad-mount) on the hook, filmed from its hoist
		untilSwinging(tc, () -> getS(srv -> tc.carrying() && tc.lift() >= towerLifts[0] - 1), "tower", false);
		settle = 30;   // the cranes' chunks are long drawn (the camera has waited here through the sprint); the swing does not wait
		// 11: low by the site, the pad-mount coming in on the hook, the jib turning against the sky
		shot(11, "tower_crane", 12350, 160, t -> {
			double[] h = hook(tc);
			double f = ease(t / 160.0);
			return new Cam(50.0 - 5.0 * f, 2.0 + 3.0 * f, 40.0 - 4.0 * f, 0.5 * h[0] + 0.5 * 23.0, 0.4 * h[1] + 0.6 * 40.0, 0.5 * h[2] + 0.5 * 3.0);
		}, t -> {
			if (t == 0) {
				event(t, "tower crane hoisting the pad-mount, then slewing (hoist and slew motors)");
			}
			return true;
		});
		server.runCommand("tick sprint 40000");
		boolean towerDone = waitUntil(() -> read(origin).contains("built"), 4000);
		server.runCommand("tick sprint stop");
		say("cranes: tower site built " + towerDone + " | " + read(origin));
		// the crawler: the GSU 60 into its chest; it picks and swings it
		server.runCommand("item replace block " + crawlerChest.getX() + " " + crawlerChest.getY() + " " + crawlerChest.getZ() + " container.0 with wildcatter:gsu_60 1");
		untilSwinging(cc, () -> getS(srv -> cc.carrying()), "crawler", true);
		// 10: the crawler swinging the GSU 60, from the south-east into the low sun, the camera following the load
		shot(10, "crawler_lift", 12250, 180, t -> {
			double[] h = hook(cc);
			double f = ease(t / 180.0);
			return new Cam(81.0 - 4.0 * f, 2.5 + 3.0 * f, 22.0 - 3.0 * f, 0.6 * h[0] + 0.4 * 64.5, Math.max(4.0, 0.6 * h[1] + 0.4 * 14.0), 0.6 * h[2] + 0.4 * 4.5);
		}, t -> {
			if (t == 0) {
				event(t, "crawler crane swinging the GSU 60 (diesel engine under load)");
			}
			return true;
		});
		settle = 100;
		say("cranes ok: tower " + read(tower) + " | crawler " + read(crawler));
	}
}
