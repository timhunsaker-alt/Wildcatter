package dev.wildcatter.block;

import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Voltage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

/**
 * A low-voltage service drop drawn as one twisted bundle (docs/thin-wires-plan.md §6b, DECIDED by Tim 2026-12-16: drawing only). The
 * settled rule stands: every overhead span is one conductor, strung between insulators, and the solver, heating and parting see each
 * on its own. Only the drawing changes: where a low-tier neutral span and one or two low-tier hot spans (A, B) run between the same two
 * places, the neutral's lower end draws them together as triplex (two hots) or duplex (one hot), two insulated hots wound round a bare
 * neutral messenger, as Southwire's 1/0 Al triplex "Echinus" (SPEC 83223, 25.9 mm over the bundle). A span on C nearby means a
 * three-phase line: nothing is bundled.
 *
 * "The same two places": each end of a hot span within {@link #REACH} blocks (on every axis) of the neutral's ends. When a span parts
 * it is gone from both its insulators (InsulatorBlockEntity), so the bundle loses it: a hot that parts drops out (triplex to duplex),
 * the last hot gone leaves the neutral drawn alone, and with the neutral gone the hots are drawn on their own, as before.
 */
public final class ServiceDrop {
	/** How far apart a bundle's conductors may land at each end, in blocks: insulators on one crossarm or rack, or a house's rack. */
	public static final int REACH = 2;

	/** One span: its conductor, tier, and its two ends (x, y, z). */
	public record Run(Conductor conductor, int tier, int[] a, int[] b) {
	}

	private ServiceDrop() {
	}

	static boolean near(int[] p, int[] q) {
		return Math.abs(p[0] - q[0]) <= REACH && Math.abs(p[1] - q[1]) <= REACH && Math.abs(p[2] - q[2]) <= REACH;
	}

	/** Whether two spans run between the same two places, either way round. */
	static boolean alongside(Run one, Run two) {
		return near(one.a(), two.a()) && near(one.b(), two.b()) || near(one.a(), two.b()) && near(one.b(), two.a());
	}

	/**
	 * The hot spans drawn in a bundle with {@code neutral}, A before B; empty when it is not a service drop (not the low tier, no hot
	 * alongside, or a C alongside). {@code nearby} are the spans of insulators near its ends; others are ignored.
	 */
	public static List<Run> hots(Run neutral, List<Run> nearby) {
		List<Run> out = new ArrayList<>();
		if (neutral.conductor() != Conductor.N || neutral.tier() != Voltage.LOW.ordinal()) {
			return out;
		}
		Run a = null;
		Run b = null;
		for (Run run : nearby) {
			if (run.tier() != neutral.tier() || !alongside(run, neutral)) {
				continue;
			}
			switch (run.conductor()) {
				case C -> {
					return new ArrayList<>();
				}
				case A -> a = a == null ? run : a;
				case B -> b = b == null ? run : b;
				default -> { }
			}
		}
		if (a != null) {
			out.add(a);
		}
		if (b != null) {
			out.add(b);
		}
		return out;
	}

	/** The spans of the insulators within {@link #REACH} of {@code at}, each once (from its lower end). */
	public static List<Run> spansNear(BlockGetter level, BlockPos at) {
		List<Run> out = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-REACH, -REACH, -REACH), at.offset(REACH, REACH, REACH))) {
			if (level.getBlockEntity(pos) instanceof InsulatorBlockEntity insulator) {
				for (InsulatorBlockEntity.Span span : insulator.spans()) {
					out.add(new Run(insulator.conductor(), span.tier(), xyz(pos), xyz(span.other())));
				}
			}
		}
		return out;
	}

	/** The hots bundled with the neutral span from {@code from} to {@code to}. */
	public static List<Run> hots(BlockGetter level, BlockPos from, BlockPos to, int tier) {
		return hots(new Run(Conductor.N, tier, xyz(from), xyz(to)), spansNear(level, from));
	}

	/** Whether two runs are the same span, either way round. */
	static boolean same(Run one, Run two) {
		return Arrays.equals(one.a(), two.a()) && Arrays.equals(one.b(), two.b()) || Arrays.equals(one.a(), two.b()) && Arrays.equals(one.b(), two.a());
	}

	/**
	 * Whether a hot span is drawn in a neutral's bundle, so its own insulators leave it out. Only the very span the bundle draws counts: a
	 * second circuit's hot of the same phase beside it is drawn on its own.
	 */
	public static boolean bundled(BlockGetter level, Conductor conductor, BlockPos from, BlockPos to, int tier) {
		if (conductor != Conductor.A && conductor != Conductor.B || tier != Voltage.LOW.ordinal()) {
			return false;
		}
		Run self = new Run(conductor, tier, xyz(from), xyz(to));
		for (Run run : spansNear(level, from)) {
			if (run.conductor() == Conductor.N && run.tier() == tier && alongside(run, self)) {
				// from the end the neutral is drawn from (SpanRenderer), so both pick the same hots
				BlockPos a = pos(run.a());
				BlockPos b = pos(run.b());
				boolean straight = a.asLong() < b.asLong();
				for (Run hot : hots(level, straight ? a : b, straight ? b : a, tier)) {
					if (hot.conductor() == conductor && same(hot, self)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	static int[] xyz(BlockPos pos) {
		return new int[] {pos.getX(), pos.getY(), pos.getZ()};
	}

	static BlockPos pos(int[] p) {
		return new BlockPos(p[0], p[1], p[2]);
	}
}
