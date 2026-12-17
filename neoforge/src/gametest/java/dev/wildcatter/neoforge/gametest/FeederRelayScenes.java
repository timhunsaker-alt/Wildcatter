package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.abs;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.entity;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.floor;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.genset;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.place;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.put;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.read;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.start;

import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.block.BreakerBlockEntity;
import dev.wildcatter.block.GasTurbineBlockEntity;
import dev.wildcatter.block.MultiCableBlockEntity;
import dev.wildcatter.block.PowerTransformerBlockEntity;
import dev.wildcatter.block.StorageTankBlockEntity;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.fluid.Product;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * The substation yard's feeder relay (docs/multiblocks/substation.md, "Protection"; Tim, 2026-12-05). A 16.5 MW gas turbine on its
 * bus duct steps up through its 25 MVA GSU to 138 kV, cabled to a true-size yard built by its layout; the yard's 12.47 kV feeder leaves
 * its feeder breaker as 500 kcmil cable. A grounding clamp set on that cable is a bolted three-phase fault from a source big enough to
 * matter (the episode 7 yard's fault was about 5 kA on 12.47 kV, from the same turbine).
 * <ul>
 * <li>With the default settings the feeder relay's 50 opens the feeder breaker alone: the transformer relay does not trip, the 138 kV
 * breaker and the turbine stay on, and the cable is whole.</li>
 * <li>A fault further out, past the pad-mount at the feeder's end and its 480 V three-pole breaker, is cleared by that breaker alone:
 * neither of the yard's relays trips.</li>
 * <li>{@code feeder_51_then_deferred_solve} (a batch of its own): with the 50 off the feeder's 51 clears the fault not long before the
 * turbine's stator would trip, and the circuit's next solve is put off: the turbine stays on.</li>
 * </ul>
 */
final class FeederRelayScenes {
	private FeederRelayScenes() {
	}

	private static final int U = 2;
	private static final Direction NORTH = Direction.NORTH;
	/** The yard's power transformer's main cell; its yard faces north: 138 kV in at x TX - 7, 12.47 kV out at x TX + 10, both at z TZ + 2. */
	private static final int TX = 38, TZ = -5;
	private static final int LINE = TZ + 2;
	/** The feeder breaker's, the 138 kV breaker's and the relay panel's main cells, from the layout. */
	private static final int[] FEEDER = {TX + 8, U, TZ + 1}, HV = {TX - 6, U, TZ - 2};
	/** The feeder cable runs east from x FIRST to LAST on the centre line; the fault is at x FAULT. */
	private static final int FIRST = TX + 10, LAST = TX + 22, FAULT = TX + 18;
	/** The 300 kVA 480 V pad-mount's main cell at the feeder's end (12.47 kV in from x LAST), its 480 V out to a three-pole breaker at PAD + 1. */
	private static final int PAD = LAST + 2;

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("feeder_fault_trips_breaker", FeederRelayScenes::feederFault);
		scenes.put("feeder_51_clears_before_cable", h -> build(h, () -> fiftyOneAlone(h)));   // the cable's short-circuit withstand (2026-12-06)
		return scenes;
	}

	/** A scene that puts a circuit's solves off: it runs in a batch of its own. */
	static Map<String, Consumer<GameTestHelper>> ownBatch() {
		Map<String, Consumer<GameTestHelper>> scenes = new LinkedHashMap<>();
		scenes.put("feeder_51_then_deferred_solve", h -> build(h, () -> clearedThenDeferred(h)));
		return scenes;
	}

	private static String feeder(GameTestHelper helper) {
		return read(helper, FEEDER[0], FEEDER[1], FEEDER[2]);
	}

	private static String hv(GameTestHelper helper) {
		return read(helper, HV[0], HV[1], HV[2]);
	}

	private static String yard(GameTestHelper helper) {
		return read(helper, TX, U, TZ);
	}

	private static BreakerBlockEntity feederBreaker(GameTestHelper helper) {
		return entity(helper, FEEDER[0], FEEDER[1], FEEDER[2], BreakerBlockEntity.class);
	}

	private static void grounds(GameTestHelper helper, boolean on) {
		entity(helper, FAULT, U, LINE, MultiCableBlockEntity.class).setGrounded(on);
	}

	/** Every cell of the feeder cable still a cable: none burned. */
	private static boolean cableWhole(GameTestHelper helper) {
		for (int x = FIRST; x <= LAST; x++) {
			if (!(helper.getLevel().getBlockEntity(abs(helper, x, U, LINE)) instanceof MultiCableBlockEntity)) {
				return false;
			}
		}
		return true;
	}

	private static double number(String text, String regex) {
		Matcher m = Pattern.compile(regex).matcher(text);
		return m.find() ? Double.parseDouble(m.group(1).replace(",", "")) : Double.NaN;
	}

	static void feederFault(GameTestHelper helper) {
		build(helper, () -> fiftyTrip(helper));
	}

	/** The turbine, its GSU, the yard, the feeder cable, the pad-mount and its 480 V breaker; {@code then} once the turbine is on its bus. */
	private static void build(GameTestHelper helper, Runnable then) {
		floor(helper, -2, -12, PAD + 6, 14);
		// the gas turbine, as unit_differentials builds it: inlet house, generator and its breaker, the HRSG for its exhaust, kerosene
		place(helper, WildcatterBlocks.GAS_TURBINE, 20, U, 0, NORTH);          // x 20-23, z 0-9
		place(helper, WildcatterBlocks.GT_INLET_HOUSE, 20, U, -4, NORTH);      // x 20-23, z -4..-1
		place(helper, WildcatterBlocks.GT_GENERATOR, 24, U, 1, NORTH);         // x 24-27, z 1-6
		place(helper, WildcatterBlocks.GEN_BREAKER, 25, U, 7, NORTH);          // x 25-26, z 7-8
		place(helper, WildcatterBlocks.HRSG, 20, U, 10, NORTH);
		place(helper, WildcatterBlocks.STOCK_TANK, 14, U, 4, NORTH);
		put(helper, "gas_line", 18, U, 6);
		put(helper, "gas_line", 19, U, 6);
		for (int x = 25; x <= 31; x++) {
			put(helper, "bus_duct_gen", x, U, 9);
		}
		put(helper, "bus_duct_gen", 31, U, 8);
		place(helper, WildcatterBlocks.GSU_25, 31, U, 7, NORTH);               // x 29-33, z 4-7, its bushings over (31, 4)
		for (int h = 0; h <= 4; h++) {
			put(helper, "cable_hv", 31, U + h, 3);
		}
		for (int z = LINE; z <= 2; z++) {
			put(helper, "cable_hv", 31, U, z);                                  // north to the yard's 138 kV breaker's west face
		}
		// the yard (x 32-47, z -7..1), built by its layout
		check(helper, dev.wildcatter.block.SubstationLayout.layout().build(helper.getLevel(), abs(helper, TX, U, TZ), NORTH, 0).isEmpty(),
				"the yard should be built on clear ground");
		for (int x = FIRST; x <= LAST; x++) {
			put(helper, "cable_dist", x, U, LINE);                              // the 12.47 kV feeder
		}
		// at its end a pad-mount down to 480 V, a three-pole breaker and 480 V cable
		place(helper, WildcatterBlocks.PADMOUNT_480, PAD, U, LINE, Direction.SOUTH);
		try {
			helper.getLevel().setBlock(abs(helper, PAD + 1, U, LINE), net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK,
					"wildcatter:breaker_3p_industrial[facing=east]", false).blockState(), 3);
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalStateException(e);
		}
		put(helper, "cable_industrial", PAD + 2, U, LINE);
		put(helper, "cable_industrial", PAD + 3, U, LINE);
		// station power for the turbine's starter: a 480 V set and a unit substation run backward to 4.16 kV
		genset(helper, 10, U, 2);
		place(helper, WildcatterBlocks.UNIT_SUBSTATION, 14, U, 2, Direction.SOUTH);
		for (int x = 15; x <= 19; x++) {
			put(helper, "cable_mv", x, U, 2);
		}
		entity(helper, 14, U, 4, StorageTankBlockEntity.class).testFill(Product.KEROSENE, 40_000);
		GasTurbineBlockEntity gt = entity(helper, 20, U, 0, GasTurbineBlockEntity.class);
		start(helper, 10, U, 2, () -> {
			gt.setWantRun(true);
			helper.runAfterDelay(200, () -> {
				gt.skipStartForTest();
				helper.runAfterDelay(200, then);
			});
		});
	}

	/** The default settings: the feeder relay's 50 opens the feeder breaker alone. */
	private static void fiftyTrip(GameTestHelper helper) {
		String scene = "feeder_fault_trips_breaker";
		String up = yard(helper);
		log(scene, "up | turbine " + read(helper, 20, U, 0) + " | yard " + up + " | feeder " + feeder(helper) + " | 138 kV " + hv(helper));
		check(helper, read(helper, 20, U, 0).contains("breaker CLOSED"), "the gas turbine should be on its bus: " + read(helper, 20, U, 0));
		check(helper, up.contains("relays: 51 picks up") && up.contains("feeder relay: 51 pickup"), "the yard should form with both relays: " + up);
		BreakerBlockEntity b = feederBreaker(helper);
		check(helper, b.closed() && hv(helper).contains("CLOSED"), "both yard breakers should be closed: " + feeder(helper) + " | " + hv(helper));
		int pickup = b.feederPickup();
		check(helper, pickup == b.rating(), "the feeder's 51 pickup should follow its breaker's rating: " + pickup + " A on " + b.rating() + " A");
		grounds(helper, true);
		helper.runAfterDelay(20, () -> {
			String f = feeder(helper);
			String y = yard(helper);
			log(scene, "50 | feeder " + f + " | yard " + y + " | 138 kV " + hv(helper) + " | turbine " + read(helper, 20, U, 0) + " | cable " + read(helper, FAULT, U, LINE));
			double amps = number(f, "50 instantaneous, ([\\d,]+) A");
			check(helper, !b.closed() && f.contains("feeder relay 50 instantaneous"), "the feeder relay's 50 should open the feeder breaker: " + f);
			check(helper, amps > b.feederRelay().instantaneous() * pickup, "it should have seen more than its 50 setting: " + f);
			check(helper, y.contains("FEEDER TRIPPED") && !y.contains("RELAY TRIPPED"), "the transformer relay should not trip for a fault the feeder cleared: " + y);
			check(helper, hv(helper).contains("CLOSED"), "the 138 kV breaker should stay closed: " + hv(helper));
			check(helper, read(helper, 20, U, 0).contains("breaker CLOSED"), "the turbine should stay on: " + read(helper, 20, U, 0));
			check(helper, cableWhole(helper), "the feeder cable should be whole");
			grounds(helper, false);
			entity(helper, TX, U, TZ, PowerTransformerBlockEntity.class).resetRelays();
			helper.runAfterDelay(40, () -> downstream(helper, amps));
		});
	}

	/**
	 * A fault further out: past the pad-mount at the feeder's end and its 480 V three-pole breaker. That breaker clears it (its magnetic
	 * trip wins the protection race), and neither of the yard's relays trips: the feeder's current is under its 50, and the transformer's
	 * under its 51 pickup.
	 */
	private static void downstream(GameTestHelper helper, double fiftyAmps) {
		String scene = "feeder_fault_trips_breaker";
		BreakerBlockEntity b = feederBreaker(helper);
		String y0 = yard(helper);
		check(helper, b.closed() && !y0.contains("TRIPPED"), "the relay panel's reset should close the feeder breaker again: " + feeder(helper) + " | " + y0);
		check(helper, read(helper, PAD + 1, U, LINE).contains("CLOSED") || read(helper, PAD + 1, U, LINE).contains("ON"),
				"the 480 V breaker past the pad-mount should be closed: " + read(helper, PAD + 1, U, LINE));
		entity(helper, PAD + 3, U, LINE, MultiCableBlockEntity.class).setGrounded(true);
		helper.runAfterDelay(20, () -> {
			String lv = read(helper, PAD + 1, U, LINE);
			String f = feeder(helper);
			String y = yard(helper);
			log(scene, "downstream | 480 V breaker " + lv + " | pad-mount " + read(helper, PAD, U, LINE) + " | feeder " + f + " | yard " + y + " | 138 kV " + hv(helper));
			check(helper, lv.contains("TRIPPED"), "the 480 V breaker nearest the fault should clear it: " + lv);
			check(helper, b.closed() && !f.contains("TRIPPED"), "the feeder breaker should stay closed for a fault its 480 V breaker cleared: " + f);
			check(helper, !y.contains("TRIPPED") && hv(helper).contains("CLOSED"), "the transformer relay should not trip for a fault further out: " + y + " | " + hv(helper));
			check(helper, read(helper, 20, U, 0).contains("breaker CLOSED"), "the turbine should stay on: " + read(helper, 20, U, 0));
			entity(helper, PAD + 3, U, LINE, MultiCableBlockEntity.class).setGrounded(false);
			log(scene, String.format("ok (the feeder's 50 saw %.0f A on the bolted feeder fault)", fiftyAmps));
			helper.succeed();
		});
	}

	/**
	 * The feeder's 50 set off with the Power Meter's steps: the bolted fault on the feeder cable is cleared by the feeder's 51 alone, before
	 * the transformer relay's 51 (worked out from the 138 kV current it reads) and before the cable burns, now that 500 kcmil MV cable
	 * burns on its short-circuit withstand (1.29 x 10^9 A²s, about 41 s at 5.6 kA), not the 120 s overload rule (about 0.65 s). The faulted
	 * cell reads the phase current, not 1.5 times it.
	 */
	private static void fiftyOneAlone(GameTestHelper helper) {
		String scene = "feeder_51_clears_before_cable";
		BreakerBlockEntity b = feederBreaker(helper);
		check(helper, read(helper, 20, U, 0).contains("breaker CLOSED") && b.closed(), "the turbine and the feeder should be on: " + read(helper, 20, U, 0) + " | " + feeder(helper));
		fiftyOff(helper, b);
		long t0 = helper.getLevel().getGameTime();
		long[] opened = {-1};
		double[] during = {0, 0, 0};   // the feeder's current, the 138 kV current, the faulted cell's reading
		grounds(helper, true);
		helper.runAfterDelay(6, () -> {
			String y = yard(helper);
			String cell = read(helper, FAULT, U, LINE);
			during[0] = number(y, "feeder relay: .*\\(now ([\\d,.]+) A\\)");
			during[1] = number(y, "relays: 51 picks up at [\\d,]+ A, 50 at [\\d,]+ A \\(now ([\\d,.]+) A\\)");
			during[2] = number(cell, "carrying ([\\d,]+) A");
			log(scene, "fault | yard " + y + " | cell " + cell);
		});
		watch(helper, b, t0, opened);
		helper.runAfterDelay(101, () -> {
			String f = feeder(helper);
			String y = yard(helper);
			log(scene, "after " + opened[0] + " ticks | feeder " + f + " | yard " + y + " | 138 kV " + hv(helper) + " | turbine " + read(helper, 20, U, 0) + " | cell " + read(helper, FAULT, U, LINE));
			check(helper, opened[0] > 0 && f.contains("feeder relay 51 time overcurrent"), "the feeder relay's 51 should open the feeder breaker: " + f);
			check(helper, !y.contains("RELAY TRIPPED") && hv(helper).contains("CLOSED"), "the transformer relay should not trip first: " + y + " | " + hv(helper));
			check(helper, read(helper, 20, U, 0).contains("breaker CLOSED"), "the feeder should clear before the turbine's stator trips: " + read(helper, 20, U, 0));
			check(helper, cableWhole(helper), "the feeder should clear before its cable burns");
			check(helper, Math.abs(during[2] - during[0]) < 0.02 * during[0], String.format("the faulted cell should read the phase current (%.0f A), not 1.5 x it: %.0f A", during[0], during[2]));
			double seconds = opened[0] / 20.0;
			double m = during[1] / number(y, "relays: 51 picks up at ([\\d,]+) A");
			double transformer = m > 1 ? dev.wildcatter.Tuning.RELAY_TIME_DIAL * (0.0515 / (Math.pow(m, 0.02) - 1.0) + 0.114) : Double.POSITIVE_INFINITY;
			MultiCableBlockEntity cable = entity(helper, FIRST, U, LINE, MultiCableBlockEntity.class);
			double burn = dev.wildcatter.energy.FaultHeat.secondsToBurn(during[0], cable.size().insulatedWithstand());
			log(scene, String.format("feeder %.0f A cleared by its 51 in %.2f s; the transformer's 51 at %.0f A on 138 kV (%.2f x) would take %.2f s; the cable withstands %.1f s",
					during[0], seconds, during[1], m, transformer, burn));
			check(helper, during[0] > dev.wildcatter.Tuning.MOTOR_LOCKED_ROTOR_MULTIPLE * cable.size().amps(), "the fault should be in the cable's fault regime: " + during[0]);
			check(helper, seconds < transformer && seconds < burn, String.format("the feeder's 51 (%.2f s) should beat the transformer's (%.2f s) and the cable (%.1f s)", seconds, transformer, burn));
			grounds(helper, false);
			log(scene, "ok");
			helper.succeed();
		});
	}

	/** Steps the feeder relay's 50 to off with the Power Meter, leaving its 51. */
	private static void fiftyOff(GameTestHelper helper, BreakerBlockEntity b) {
		for (int k = 0; k < 3; k++) {
			b.nextFeederSetting();   // right-click: pickup, curve, dial, to the 50 setting
		}
		for (int k = 0; k < 8 && b.feederRelay().instantaneous() > 0; k++) {
			b.stepFeederRelay();     // sneak and right-click until it reads off
		}
		check(helper, b.feederRelay().instantaneous() == 0, "the feeder's 50 should step to off: " + feeder(helper));
	}

	/** Ticks the circuit's solve is put off once the feeder is open: at the fault's current they would take the stator past its limit. */
	private static final int DEFERRED_TICKS = 12;

	/**
	 * The same fault, cleared by the feeder's 51 at about 0.9 s, with the turbine's stator most of the way to its trip (1.1 s). From the
	 * tick the breaker opens the circuit's solve is put off, as on a busy server ({@link CircuitManager#deferPos}), for long enough
	 * that the stator would have tripped had the fault still been there. It was not, so the turbine stays on.
	 */
	private static void clearedThenDeferred(GameTestHelper helper) {
		String scene = "feeder_51_then_deferred_solve";
		BreakerBlockEntity b = feederBreaker(helper);
		check(helper, read(helper, 20, U, 0).contains("breaker CLOSED") && b.closed(), "the turbine and the feeder should be on: " + read(helper, 20, U, 0) + " | " + feeder(helper));
		fiftyOff(helper, b);
		long t0 = helper.getLevel().getGameTime();
		grounds(helper, true);
		whenOpen(helper, b, t0, () -> {
			long at = helper.getLevel().getGameTime() - t0;
			String f = feeder(helper);
			check(helper, f.contains("feeder relay 51 time overcurrent"), "the feeder relay's 51 should open the feeder breaker: " + f);
			check(helper, read(helper, 20, U, 0).contains("breaker CLOSED"), "the turbine should still be on when the feeder opens: " + read(helper, 20, U, 0));
			CircuitManager.deferPos = b.getBlockPos();
			long deferred = CircuitManager.deferredTicks;
			helper.runAfterDelay(DEFERRED_TICKS, () -> {
				long waited = CircuitManager.deferredTicks - deferred;
				CircuitManager.deferPos = null;
				check(helper, waited >= DEFERRED_TICKS - 1, "the solve should have been put off: " + waited + " ticks");
				helper.runAfterDelay(10, () -> {
					String turbine = read(helper, 20, U, 0);
					log(scene, "the feeder's 51 opened after " + at + " ticks, the next solve put off on " + waited + " | turbine " + turbine + " | yard " + yard(helper));
					check(helper, turbine.contains("breaker CLOSED"), "the fault was cleared before the stator's limit: the turbine should stay on: " + turbine);
					grounds(helper, false);
					log(scene, "ok");
					helper.succeed();
				});
			});
		});
	}

	/** Runs {@code then} in the tick the feeder breaker opens, before the circuit solves again; fails after 5 s. */
	private static void whenOpen(GameTestHelper helper, BreakerBlockEntity b, long t0, Runnable then) {
		helper.runAfterDelay(1, () -> {
			if (!b.closed()) {
				then.run();
				return;
			}
			check(helper, helper.getLevel().getGameTime() - t0 < 100, "the feeder's 51 should open the feeder breaker: " + feeder(helper));
			whenOpen(helper, b, t0, then);
		});
	}

	/** Notes the tick the feeder breaker opens: one callback at a time (a hundred scheduled at once can rehash the test's map under its walk). */
	private static void watch(GameTestHelper helper, BreakerBlockEntity b, long t0, long[] opened) {
		long at = helper.getLevel().getGameTime() - t0;
		if (at > 0 && !b.closed()) {
			opened[0] = at;
			return;
		}
		if (at < 100) {
			helper.runAfterDelay(1, () -> watch(helper, b, t0, opened));
		}
	}
}
