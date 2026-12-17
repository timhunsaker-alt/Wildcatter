package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.entity;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.near;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.BoilerBlockEntity;
import dev.wildcatter.block.CableBlock;
import dev.wildcatter.block.FireboxBlockEntity;
import dev.wildcatter.block.GroundDetectorBlock;
import dev.wildcatter.block.GroundDetectorBlockEntity;
import dev.wildcatter.block.GroundingBankBlock;
import dev.wildcatter.block.GroundingBankBlockEntity;
import dev.wildcatter.block.SwitchgearSectionBlockEntity;
import dev.wildcatter.block.TransformerBlock;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Voltage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * Phase 24c, ungrounded systems (docs/phase24c-build-plan.md, Tests; Tim, 2026-12-14). Run alone with
 * {@code WILDCATTER_ONLY=ungrounded_*,unit_substation_delta_no_parallel}.
 * <ul>
 * <li>{@code ungrounded_delta_wye_backfed}: a genset through {@code unit_substation_delta} backwards: the 4.16 kV bus is an ungrounded
 * delta, each phase about 2.4 kV to earth (the floating-island shift). With {@code grounding_bank_mv} on it: the same, its neutral near 0.</li>
 * <li>{@code ungrounded_mv_ground_no_bank}: a 4.16 kV phase to G: nothing trips, the other two phases read about 4.16 kV to earth.</li>
 * <li>{@code ungrounded_mv_ground_bank}: the same with the bank and the MV switchgear: about 400 A in its neutral, the feeder's 51N
 * trips within its 0.5 s, the bus stays up (DECIDED 12 (a)).</li>
 * <li>{@code ungrounded_51n_deferred_solve} (a batch of its own): the same, the feeder closing onto the ground while its circuit's solve is
 * put off as on a busy server: 51N still takes its full 0.5 s.</li>
 * <li>{@code ungrounded_bank_overduty}: the same with 51N off: the bank's resistor opens at its 10 s and says why.</li>
 * <li>{@code ungrounded_detector_lamps}: the backfed dry-type's 480 V delta with the ground detector: three lamps equal near 277 V; a ground
 * on A darkens A and brightens B and C; nothing trips; its PLC point reads GROUND FAULT.</li>
 * <li>{@code ungrounded_hrg_480}: the same with {@code hrg_480}: about 5 A in its neutral, its alarm and PLC point, nothing trips (DECIDED 11 (a)).</li>
 * <li>{@code unit_substation_delta_no_parallel}: a delta-wye unit tied to a wye-wye unit on both sides: 30 degrees apart, current
 * circulates and overloads them (the dry-type's precedent: nothing blocks it).</li>
 * </ul>
 */
final class UngroundedScenes {
	private UngroundedScenes() {
	}

	private static final int U = 2;
	private static final Pattern PHASES = Pattern.compile("A (\\d+) V [\\d.]+ A, B (\\d+) V [\\d.]+ A, C (\\d+) V [\\d.]+ A, .*A to B (\\d+) V");

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("ungrounded_delta_wye_backfed", UngroundedScenes::backfed);
		scenes.put("ungrounded_mv_ground_no_bank", UngroundedScenes::groundNoBank);
		scenes.put("ungrounded_mv_ground_bank", h -> groundWithBank(h, true));
		scenes.put("ungrounded_bank_overduty", h -> groundWithBank(h, false));
		scenes.put("ungrounded_detector_lamps", h -> detector(h, false));
		scenes.put("ungrounded_hrg_480", h -> detector(h, true));
		scenes.put("unit_substation_delta_no_parallel", UngroundedScenes::noParallel);
		return scenes;
	}

	/** A scene that puts a circuit's solves off: it runs in a batch of its own. */
	static Map<String, Consumer<GameTestHelper>> ownBatch() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("ungrounded_51n_deferred_solve", UngroundedScenes::deferredSolve);
		return scenes;
	}

	/** A three-phase cable's readout as {A, B, C to earth, A to B}, or null. */
	private static double[] phases(String text) {
		Matcher m = PHASES.matcher(text);
		return m.find() ? new double[] {Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3)), Double.parseDouble(m.group(4))} : null;
	}

	/** A bare single-conductor wire of {@code role} on {@code block}'s tier (a G one is earth at every piece). */
	private static void wire(GameTestHelper helper, Block block, int x, int y, int z, Conductor role) {
		helper.getLevel().setBlock(GridSceneKit.abs(helper, x, y, z), block.defaultBlockState().setValue(CableBlock.CONDUCTOR, role), 3);
	}

	/** The genset at (10, U, 0) and the delta-wye unit backwards (x 11-14, z -1..0): its 4.16 kV delta out of x 15, cable to x {@code to}. */
	private static void backfedBus(GameTestHelper helper, int to) {
		genset(helper, 10, U, 0);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION_DELTA, 14, U, 0, Direction.SOUTH);   // 480 V in at its west end, 4.16 kV out at its east end
		for (int x = 15; x <= to; x++) {
			put(helper, "cable_mv", x, U, 0);
		}
	}

	/** The sets' panels along z: three diesel sets in parallel, each through its own delta-wye unit, enough for the bank's 400 A ground. */
	private static final int[] SETS = {0, 4, 8};

	/**
	 * Three gensets at (10, U, z) for z in {@link #SETS}, each through its own delta-wye unit backwards (x 11-14, z - 1..z) onto a
	 * 4.16 kV cable at x 15 (z 0..8), and the bus on from (15, U, 0) east to x {@code to}. A 1 MW ground fault is too much for one
	 * 500 kW set (its frequency falls and it trips); three carry it at about two thirds each.
	 */
	private static void threeSetBus(GameTestHelper helper, int to) {
		for (int z : SETS) {
			genset(helper, 10, U, z);
			place(helper, WildcatterBlocks.UNIT_SUBSTATION_DELTA, 14, U, z, Direction.SOUTH);
		}
		for (int z = 1; z <= 8; z++) {
			put(helper, "cable_mv", 15, U, z);
		}
		for (int x = 15; x <= to; x++) {
			put(helper, "cable_mv", x, U, 0);
		}
	}

	/** Fuels and starts the three sets together (they synchronise onto each other); {@code then} once all three run with their breakers closed. */
	private static void startSets(GameTestHelper helper, Runnable then) {
		helper.runAfterDelay(30, () -> {
			for (int z : SETS) {
				if (helper.getLevel().getBlockEntity(dev.wildcatter.block.GensetSkid.base(GridSceneKit.abs(helper, 10, U, z), Direction.NORTH, false))
						instanceof dev.wildcatter.block.GensetPartBlockEntity tank) {
					tank.setFuel(2000);
				}
				GridSceneKit.gensetPanel(helper, 10, U, z).setWantRun(true);
			}
			waitSets(helper, then, 0);
		});
	}

	private static void waitSets(GameTestHelper helper, Runnable then, int waited) {
		helper.runAfterDelay(20, () -> {
			boolean all = true;
			StringBuilder states = new StringBuilder();
			for (int z : SETS) {
				String state = read(helper, 10, U, z);
				all &= state.contains("RUNNING") && state.contains("breaker CLOSED");
				states.append(" | ").append(state);
			}
			if (all) {
				then.run();
			} else if (waited > 900) {
				check(helper, false, "the three sets should be running with their breakers closed" + states);
			} else {
				waitSets(helper, then, waited + 20);
			}
		});
	}

	/** The bank tapped off the bus at x 17: a cable at (17, U, 1), the bank's main cell at (17, U, 2) facing south, its back on that cable. */
	private static void bank(GameTestHelper helper) {
		put(helper, "cable_mv", 17, U, 1);
		place(helper, WildcatterBlocks.GROUNDING_BANK_MV, 17, U, 2, Direction.SOUTH);
	}

	private static GroundingBankBlockEntity bankAt(GameTestHelper helper) {
		return entity(helper, 17, U, 2, GroundingBankBlockEntity.class);
	}

	/** Every cell of a big part at {@code main} is that block. */
	private static boolean formed(GameTestHelper helper, Block block, int x, int y, int z, int cells) {
		BlockPos main = GridSceneKit.abs(helper, x, y, z);
		var state = helper.getLevel().getBlockState(main);
		var all = dev.wildcatter.multiblock.BigParts.cells(main, state);
		return all.size() == cells && all.stream().allMatch(c -> helper.getLevel().getBlockState(c).is(block));
	}

	// ---- ungrounded_delta_wye_backfed ---------------------------------------------------------------------------------------------------
	static void backfed(GameTestHelper helper) {
		String scene = "ungrounded_delta_wye_backfed";
		floor(helper, -2, -6, 26, 6);
		backfedBus(helper, 20);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(40, () -> {
			String bus = read(helper, 19, U, 0);
			String unit = read(helper, 14, U, 0);
			log(scene, "no bank | " + bus + " | unit " + unit);
			double[] v = phases(bus);
			check(helper, formed(helper, WildcatterBlocks.UNIT_SUBSTATION_DELTA, 14, U, 0, 24), "the delta-wye unit should fill its 4 x 3 x 2 cells");
			check(helper, unit.contains(Voltage.MEDIUM.label() + " delta") && unit.contains("+30 degrees"), "the unit should read its delta high side, 30 degrees ahead: " + unit);
			check(helper, v != null, "the bus should read its three phases: " + bus);
			for (int k = 0; k < 3; k++) {
				check(helper, near(v[k], Voltage.MEDIUM.nominal(), 0.03), "the ungrounded delta: each phase about " + Math.round(Voltage.MEDIUM.nominal()) + " V to earth: " + bus);
			}
			check(helper, near(v[3], Voltage.MEDIUM.lineToLine(), 0.03), "A to B the full " + Math.round(Voltage.MEDIUM.lineToLine()) + " V: " + bus);
			bank(helper);
			helper.runAfterDelay(20, () -> {
				String grounded = read(helper, 19, U, 0);
				GroundingBankBlockEntity bank = bankAt(helper);
				log(scene, "with the bank | " + grounded + " | bank " + bank.inspect().getString());
				double[] g = phases(grounded);
				check(helper, formed(helper, WildcatterBlocks.GROUNDING_BANK_MV, 17, U, 2, 4), "the bank should fill its 2 x 2 x 1 cells");
				check(helper, g != null, "the bus should read its three phases: " + grounded);
				for (int k = 0; k < 3; k++) {
					check(helper, near(g[k], Voltage.MEDIUM.nominal(), 0.03), "grounded by the bank: each phase still about " + Math.round(Voltage.MEDIUM.nominal()) + " V to earth: " + grounded);
				}
				check(helper, bank.neutralAmps() < 1.0, "balanced, the bank's neutral should carry almost nothing: " + bank.neutralAmps());
				check(helper, bank.inspect().getString().startsWith("Grounding bank " + Voltage.MEDIUM.label() + ", 400 A 10 s, 6.0 Ω: neutral "), "the bank's readout: " + bank.inspect().getString());
				log(scene, "ok");
				helper.succeed();
			});
		}));
	}

	// ---- ungrounded_mv_ground_no_bank ---------------------------------------------------------------------------------------------------
	static void groundNoBank(GameTestHelper helper) {
		String scene = "ungrounded_mv_ground_no_bank";
		floor(helper, -2, -6, 26, 6);
		backfedBus(helper, 20);
		wire(helper, WildcatterBlocks.MV_WIRE_HOT, 21, U, 0, Conductor.A);
		wire(helper, WildcatterBlocks.MV_WIRE_HOT, 22, U, 0, Conductor.A);
		start(helper, 10, U, 0, () -> helper.runAfterDelay(40, () -> {
			log(scene, "healthy | " + read(helper, 19, U, 0));
			wire(helper, WildcatterBlocks.MV_WIRE_HOT, 22, U, 1, Conductor.G);   // the bare ground conductor against the A wire
			helper.runAfterDelay(40, () -> {
				String fault = read(helper, 19, U, 0);
				String set = read(helper, 10, U, 0);
				log(scene, "A to earth | " + fault + " | unit " + read(helper, 14, U, 0) + " | " + set);
				double[] f = phases(fault);
				double lineToLine = Voltage.MEDIUM.lineToLine();
				check(helper, f != null, "the bus should read its three phases: " + fault);
				check(helper, f[0] < Voltage.MEDIUM.nominal() * 0.05, "phase A should be at earth: " + fault);
				check(helper, near(f[1], lineToLine, 0.03) && near(f[2], lineToLine, 0.03), "B and C should rise to the full " + Math.round(lineToLine) + " V to earth: " + fault);
				check(helper, set.contains("breaker CLOSED") && !set.contains("TRIPPED"), "one ground with no return path: nothing trips: " + set);
				log(scene, "ok");
				helper.succeed();
			});
		}));
	}

	// ---- ungrounded_mv_ground_bank and ungrounded_bank_overduty -------------------------------------------------------------------------
	/**
	 * The bus to a 4.16 kV lineup (feeder 3 at x 21, the main at x 22, z -3..-1, as RelayScenes' lineup), the bank on the bus at x 17,
	 * feeder 3's cable out at (19..21, U + 3, -1) with a bare A wire at its end; then a bare ground against it. With 51N at its 40 A
	 * the feeder trips within its 0.5 s and the bus stays up; with 51N off the bank carries the fault until its resistor opens at 10 s.
	 */
	static void groundWithBank(GameTestHelper helper, boolean withGround) {
		String scene = withGround ? "ungrounded_mv_ground_bank" : "ungrounded_bank_overduty";
		groundBus(helper, withGround);
		SwitchgearSectionBlockEntity feeder = entity(helper, 21, U, -3, SwitchgearSectionBlockEntity.class);
		SwitchgearSectionBlockEntity main = entity(helper, 22, U, -3, SwitchgearSectionBlockEntity.class);
		startSets(helper, () -> helper.runAfterDelay(40, () -> {
			String f = read(helper, 21, U, -3);
			log(scene, "healthy | bus " + read(helper, 19, U, 0) + " | feeder " + f + " | bank " + bankAt(helper).inspect().getString());
			check(helper, feeder.closed() && main.closed(), "the main and feeder 3 should be closed: " + f + " | " + read(helper, 22, U, -3));
			check(helper, f.contains(withGround ? "51N 40 A 0.5 s" : "51N off"), "the feeder relay should show its 51N setting: " + f);
			check(helper, !read(helper, 22, U, -3).contains("51N"), "the main has no 51N: " + read(helper, 22, U, -3));
			wire(helper, WildcatterBlocks.MV_WIRE_HOT, 18, U + 3, -2, Conductor.G);   // the bare ground against the A wire
			long at = helper.getLevel().getGameTime();
			if (withGround) {
				watchTrip(helper, scene, feeder, main, at, CircuitManager.deferredTicks, new double[1]);
			} else {
				watchOverduty(helper, scene, feeder, at, new double[1]);
			}
		}));
	}

	/** Ticks the circuit's solve is put off across the fault: more than 51N's whole 0.5 s, all of it before the feeder closes. */
	private static final int DEFERRED_TICKS = 12;

	/**
	 * The same bus with the ground already standing on the open feeder's cable. The circuit's solve is put off as on a busy server
	 * ({@link CircuitManager#deferPos}); after {@link #DEFERRED_TICKS} of that the feeder closes onto the ground, and the solve runs. That
	 * first solve covers the time waited, but the fault has only just begun: 51N still takes its full 0.5 s.
	 */
	static void deferredSolve(GameTestHelper helper) {
		String scene = "ungrounded_51n_deferred_solve";
		groundBus(helper, true);
		wire(helper, WildcatterBlocks.MV_WIRE_HOT, 18, U + 3, -2, Conductor.G);
		SwitchgearSectionBlockEntity feeder = entity(helper, 21, U, -3, SwitchgearSectionBlockEntity.class);
		SwitchgearSectionBlockEntity main = entity(helper, 22, U, -3, SwitchgearSectionBlockEntity.class);
		feeder.operate();
		startSets(helper, () -> helper.runAfterDelay(40, () -> {
			check(helper, main.closed() && !feeder.closed() && !feeder.tripped(), "the main closed, feeder 3 open on the ground: " + read(helper, 21, U, -3) + " | " + read(helper, 22, U, -3));
			check(helper, bankAt(helper).neutralAmps() < 1.0, "no ground on the bus yet: " + bankAt(helper).inspect().getString());
			CircuitManager.deferPos = feeder.getBlockPos();
			long deferred = CircuitManager.deferredTicks;
			helper.runAfterDelay(DEFERRED_TICKS, () -> {
				long waited = CircuitManager.deferredTicks - deferred;
				boolean closed = feeder.operate();
				CircuitManager.markDirty(helper.getLevel());
				CircuitManager.deferPos = null;
				long at = helper.getLevel().getGameTime();
				log(scene, "feeder 3 closed onto the ground after the circuit's solve was put off on " + waited + " ticks");
				check(helper, closed && feeder.closed(), "feeder 3 should close: " + read(helper, 21, U, -3));
				check(helper, waited >= DEFERRED_TICKS - Tuning.SOLVE_INTERVAL, "the solve should have been put off: " + waited + " ticks");
				watchTrip(helper, scene, feeder, main, at, CircuitManager.deferredTicks, new double[1]);
			});
		}));
	}

	/** The three-set bus, the bank, the lineup closed with its 51s at 600 A, and feeder 3's cable out with its bare A wire; {@code withGround}: its 51N on. */
	private static void groundBus(GameTestHelper helper, boolean withGround) {
		floor(helper, -2, -8, 30, 12);
		threeSetBus(helper, 22);
		bank(helper);
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_FEEDER, 21, U, -3, Direction.NORTH);
		place(helper, WildcatterBlocks.MV_SWITCHGEAR_MAIN, 22, U, -3, Direction.NORTH);
		for (int x = 19; x <= 21; x++) {
			put(helper, "cable_mv", x, U + 3, -1);
		}
		wire(helper, WildcatterBlocks.MV_WIRE_HOT, 18, U + 3, -1, Conductor.A);
		SwitchgearSectionBlockEntity feeder = entity(helper, 21, U, -3, SwitchgearSectionBlockEntity.class);
		SwitchgearSectionBlockEntity main = entity(helper, 22, U, -3, SwitchgearSectionBlockEntity.class);
		for (SwitchgearSectionBlockEntity s : new SwitchgearSectionBlockEntity[] {feeder, main}) {
			s.setPickup(600);   // 51 at 600 A, 50 at 4,800 A: well above the 400 A ground fault
			s.operate();
		}
		if (!withGround) {
			feeder.setGroundPickup(0);
		}
		CircuitManager.markDirty(helper.getLevel());
	}

	/**
	 * Every 2 ticks until feeder 3 trips (at most 3 s): it should be its 51N, after its full 0.5 s and within a solve or two of it, later by
	 * the ticks on which a busy world's solves were put off ({@code deferred}: the count at the fault).
	 */
	private static void watchTrip(GameTestHelper helper, String scene, SwitchgearSectionBlockEntity feeder, SwitchgearSectionBlockEntity main, long at, long deferred, double[] most) {
		helper.runAfterDelay(2, () -> {
			GroundingBankBlockEntity bank = bankAt(helper);
			most[0] = Math.max(most[0], bank.neutralAmps());
			double seconds = (helper.getLevel().getGameTime() - at) / 20.0;
			if (feeder.tripped()) {
				String f = read(helper, 21, U, -3);
				long late = CircuitManager.deferredTicks - deferred;
				log(scene, String.format("tripped after %.2f s (solves put off on %d ticks), bank neutral peak %.0f A | %s | main %s", seconds, late, most[0], f, read(helper, 22, U, -3)));
				check(helper, f.contains("51N ground"), "feeder 3's 51N should trip it: " + f);
				check(helper, near(most[0], Tuning.GROUNDING_BANK_AMPS, 0.10), "about 400 A in the bank's neutral: " + most[0]);
				check(helper, seconds >= Tuning.RELAY_51N_SECONDS && seconds <= Tuning.RELAY_51N_SECONDS + 0.5 + late / 20.0, "51N is definite time, 0.5 s: " + seconds + " s, solves put off on " + late + " ticks");
				helper.runAfterDelay(20, () -> {
					String bus = read(helper, 19, U, 0);
					double[] v = phases(bus);
					log(scene, "cleared | bus " + bus + " | bank " + bank.inspect().getString() + " | main " + read(helper, 22, U, -3) + " | " + read(helper, 10, U, 0));
					check(helper, main.closed(), "the main should stay closed: only the faulted feeder trips: " + read(helper, 22, U, -3));
					check(helper, v != null && near(v[0], Voltage.MEDIUM.nominal(), 0.05) && near(v[1], Voltage.MEDIUM.nominal(), 0.05), "the bus stays up, grounded by the bank: " + bus);
					check(helper, bank.neutralAmps() < 1.0 && !bank.overheated(), "the bank's neutral back near 0: " + bank.inspect().getString());
					for (int z : SETS) {
						check(helper, read(helper, 10, U, z).contains("breaker CLOSED"), "the sets should still be on: " + read(helper, 10, U, z));
					}
					log(scene, "ok");
					helper.succeed();
				});
			} else if (seconds > 3) {
				check(helper, false, "feeder 3 should have tripped on 51N within 0.5 s: " + read(helper, 21, U, -3) + " | bank " + bank.inspect().getString());
			} else {
				watchTrip(helper, scene, feeder, main, at, deferred, most);
			}
		});
	}

	/** Every 10 ticks until the bank's resistor opens (at most 20 s): at its 10 s, the readout saying why, the bus floating again. */
	private static void watchOverduty(GameTestHelper helper, String scene, SwitchgearSectionBlockEntity feeder, long at, double[] most) {
		helper.runAfterDelay(10, () -> {
			GroundingBankBlockEntity bank = bankAt(helper);
			most[0] = Math.max(most[0], bank.neutralAmps());
			double seconds = (helper.getLevel().getGameTime() - at) / 20.0;
			String set = read(helper, 10, U, 0);
			if (bank.overheated()) {
				String text = bank.inspect().getString();
				log(scene, String.format("opened after %.1f s, neutral peak %.0f A | %s | feeder %s | %s", seconds, most[0], text, read(helper, 21, U, -3), set));
				check(helper, text.contains("OVERHEATED: neutral open"), "the bank should say why: " + text);
				double perUnit = most[0] / Tuning.GROUNDING_BANK_AMPS;
				double due = Tuning.GROUNDING_BANK_SECONDS / (perUnit * perUnit);   // I²t: 10 s at 400 A
				check(helper, near(most[0], Tuning.GROUNDING_BANK_AMPS, 0.10) && near(seconds, due, 0.12),
						String.format("at about 400 A (%.0f A) it should open on its I²t, %.1f s (10 s at 400 A): %.1f s", most[0], due, seconds));
				check(helper, !feeder.tripped(), "with 51N off nothing else cleared it: " + read(helper, 21, U, -3));
				helper.runAfterDelay(20, () -> {
					String bus = read(helper, 19, U, 0);
					double[] v = phases(bus);
					log(scene, "floating | bus " + bus);
					check(helper, v != null && v[0] < Voltage.MEDIUM.nominal() * 0.05 && near(v[1], Voltage.MEDIUM.lineToLine(), 0.05),
							"with its neutral open the bus floats: A at earth, B at the full line-to-line volts: " + bus);
					log(scene, "ok");
					helper.succeed();
				});
			} else if (seconds > 20 || set.contains("TRIPPED")) {
				check(helper, false, "the bank should have opened at about 10 s: " + bank.inspect().getString() + " | " + set + " | feeder " + read(helper, 21, U, -3));
			} else {
				watchOverduty(helper, scene, feeder, at, most);
			}
		});
	}

	// ---- ungrounded_detector_lamps and ungrounded_hrg_480 ---------------------------------------------------------------------------------
	/** A steam set at (x, 1, z): the turbine facing north, its boiler north of it on a firebox set into the floor, coal and water in. */
	private static void steamSet(GameTestHelper helper, int x, int z) {
		helper.setBlock(new BlockPos(x, 0, z - 1), WildcatterBlocks.FIREBOX);
		entity(helper, x, 0, z - 1, FireboxBlockEntity.class).setItem(0, new ItemStack(Items.COAL_BLOCK, 64));
		helper.setBlock(new BlockPos(x, 1, z - 1), WildcatterBlocks.BOILER);
		entity(helper, x, 1, z - 1, BoilerBlockEntity.class).addWater(4000);
		helper.setBlock(new BlockPos(x, 1, z), WildcatterBlocks.STEAM_TURBINE.defaultBlockState().setValue(dev.wildcatter.block.SteamTurbineBlock.FACING, Direction.NORTH));
	}

	/**
	 * The backfed dry-type's 480 V delta (DryTypeScenes' step-up): a steam set at (2, 1, 0), the dry-type at (3, 1, 0) facing east,
	 * cable at x 4-5, the detector at (6, 1, 0) facing east, its back on the cable; with {@code hrg}, the cabinet on a branch at
	 * (5, 1, -2). Then a bare A wire off the cable and a bare ground against it.
	 */
	static void detector(GameTestHelper helper, boolean hrg) {
		String scene = hrg ? "ungrounded_hrg_480" : "ungrounded_detector_lamps";
		floor(helper, -2, -5, 10, 5);
		steamSet(helper, 2, 0);
		helper.runAfterDelay(220, () -> {   // once the boiler has steam
			helper.getLevel().setBlock(GridSceneKit.abs(helper, 3, 1, 0), WildcatterBlocks.DRY_TYPE_TRANSFORMER.defaultBlockState().setValue(TransformerBlock.FACING, Direction.EAST), 3);
			put(helper, "cable_industrial", 4, 1, 0);
			put(helper, "cable_industrial", 5, 1, 0);
			helper.getLevel().setBlock(GridSceneKit.abs(helper, 6, 1, 0), WildcatterBlocks.GROUND_DETECTOR_480.defaultBlockState().setValue(GroundDetectorBlock.FACING, Direction.EAST), 3);
			wire(helper, WildcatterBlocks.INDUSTRIAL_WIRE_HOT, 5, 1, 1, Conductor.A);
			if (hrg) {
				put(helper, "cable_industrial", 5, 1, -1);
				place(helper, WildcatterBlocks.HRG_480, 5, 1, -2, Direction.NORTH);   // its back (south) on the branch
			}
		});
		helper.runAfterDelay(320, () -> {
			GroundDetectorBlockEntity d = entity(helper, 6, 1, 0, GroundDetectorBlockEntity.class);
			String healthy = read(helper, 6, 1, 0);
			String turbine = read(helper, 2, 1, 0);
			log(scene, "healthy | " + healthy + " | dry-type " + read(helper, 3, 1, 0) + " | turbine " + turbine + (hrg ? " | " + read(helper, 5, 1, -2) : ""));
			double toEarth = Voltage.INDUSTRIAL.nominal();
			for (int k = 0; k < 3; k++) {
				check(helper, near(d.volts(k), toEarth, 0.05), "healthy, each lamp near " + Math.round(toEarth) + " V: " + healthy);
				check(helper, lampLevel(helper, k) == 1, "healthy, each lamp dim (about a third): " + healthy);
			}
			check(helper, !d.groundFault() && !d.readPoint(0) && healthy.endsWith("no ground"), "healthy, no GROUND FAULT: " + healthy);
			if (hrg) {
				GroundingBankBlockEntity cabinet = entity(helper, 5, 1, -2, GroundingBankBlockEntity.class);
				check(helper, formed(helper, WildcatterBlocks.HRG_480, 5, 1, -2, 2), "the cabinet should fill its 1 x 2 x 1 cells");
				check(helper, !cabinet.alarm() && cabinet.neutralAmps() < Tuning.HRG_ALARM_AMPS && cabinet.inspect().getString().endsWith("NORMAL"), "healthy, the cabinet NORMAL: " + cabinet.inspect().getString());
			}
			wire(helper, WildcatterBlocks.INDUSTRIAL_WIRE_HOT, 5, 1, 2, Conductor.G);   // the bare ground against the A wire
			helper.runAfterDelay(40, () -> {
				String fault = read(helper, 6, 1, 0);
				String after = read(helper, 2, 1, 0);
				log(scene, "A to earth | " + fault + " | turbine " + after + " | dry-type " + read(helper, 3, 1, 0) + (hrg ? " | " + read(helper, 5, 1, -2) : ""));
				check(helper, lampLevel(helper, 0) == 0 && lampLevel(helper, 1) == 2 && lampLevel(helper, 2) == 2, "lamp A dark, B and C bright: " + fault);
				check(helper, d.volts(0) < toEarth * 0.05 && near(d.volts(1), Voltage.INDUSTRIAL.lineToLine(), 0.05), "A at earth, B at the full line-to-line volts: " + fault);
				check(helper, fault.endsWith("GROUND on A") && d.readPoint(0), "the detector and its PLC point should say GROUND FAULT on A: " + fault);
				check(helper, !after.contains("TRIP"), "nothing trips: " + after);
				if (hrg) {
					GroundingBankBlockEntity cabinet = entity(helper, 5, 1, -2, GroundingBankBlockEntity.class);
					String text = cabinet.inspect().getString();
					check(helper, near(cabinet.neutralAmps(), Tuning.HRG_AMPS, 0.06), "about 5 A in the cabinet's neutral: " + text);
					check(helper, cabinet.alarm() && cabinet.readPoint(0) && text.contains("GROUND FAULT (alarm)"), "the cabinet should alarm: " + text);
					check(helper, near(cabinet.readMa(1), 4 + 16 * cabinet.neutralAmps() / Tuning.HRG_METER_AMPS, 0.01), "its NEUTRAL A loop: " + cabinet.readMa(1));
					boolean lamp = helper.getLevel().getBlockState(GridSceneKit.abs(helper, 5, 2, -2)).getValue(GroundingBankBlock.ALARM);
					check(helper, lamp, "the cabinet's upper cell should show its GROUND FAULT light");
				}
				log(scene, "ok");
				helper.succeed();
			});
		});
	}

	private static int lampLevel(GameTestHelper helper, int k) {
		return helper.getLevel().getBlockState(GridSceneKit.abs(helper, 6, 1, 0)).getValue(GroundDetectorBlock.LAMPS[k]);
	}

	// ---- unit_substation_delta_no_parallel ------------------------------------------------------------------------------------------------
	/**
	 * The genset's 480 V on a cable at x 11 (z 0..-4) to a wye-wye unit (x 12-15, z -1..0) and, once running, a delta-wye unit (x 12-15,
	 * z -5..-4), both backwards; their 4.16 kV sides tied by a cable at x 16. The delta-wye's 4.16 kV is 30 degrees ahead.
	 */
	static void noParallel(GameTestHelper helper) {
		String scene = "unit_substation_delta_no_parallel";
		floor(helper, -2, -8, 22, 4);
		genset(helper, 10, U, 0);
		for (int z = -4; z <= 0; z++) {
			put(helper, "cable_industrial", 11, U, z);
			put(helper, "cable_mv", 16, U, z);
		}
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 15, U, 0, Direction.SOUTH);
		start(helper, 10, U, 0, () -> {
			log(scene, "wye-wye alone | " + read(helper, 15, U, 0));
			place(helper, WildcatterBlocks.UNIT_SUBSTATION_DELTA, 15, U, -4, Direction.SOUTH);   // the second unit closing in
			watchOverload(helper, scene, 5);
		});
	}

	/** Every 5 ticks for 10 s: either unit OVERLOADED, or failed. */
	private static void watchOverload(GameTestHelper helper, String scene, int at) {
		helper.runAfterDelay(5, () -> {
			String wye = read(helper, 15, U, 0);
			String delta = read(helper, 15, U, -4);
			boolean gone = !helper.getLevel().getBlockState(GridSceneKit.abs(helper, 15, U, -4)).is(WildcatterBlocks.UNIT_SUBSTATION_DELTA);
			if (delta.contains("OVERLOADED") || wye.contains("OVERLOADED") || gone) {
				log(scene, "circulating at " + at + " | delta " + delta + " | wye " + wye + " | " + read(helper, 10, U, 0));
				log(scene, "ok");
				helper.succeed();
			} else if (at >= 200) {
				check(helper, false, "a delta-wye unit tied to a wye-wye one should circulate current and overload: " + delta + " | " + wye);
			} else {
				watchOverload(helper, scene, at + 5);
			}
		});
	}
}
