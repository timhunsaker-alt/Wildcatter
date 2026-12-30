package dev.wildcatter.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ElectricalStandard;
import dev.wildcatter.energy.Voltage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * Thin wires (docs/thin-wires-plan.md): the strands of one cell meet the strands of the next exactly, in the generated models and in
 * ThinWires' numbers; the look latches from the live hots (DECIDED T2 (b)); and the service drop bundles only what it should (§6b).
 */
class ThinWiresTest {
	private static final Path THIN = Path.of("src/main/resources/assets/wildcatter/models/block/thin");
	private static final String[] GAUGES = {"small", "medium", "large", "very_large"};

	/** The strand boxes of an arm model that touch the cell face toward {@code side}: their texture key and centre on that face. */
	private static List<Object[]> atFace(String model, Direction side) throws Exception {
		JsonObject json = JsonParser.parseString(Files.readString(THIN.resolve(model + ".json"))).getAsJsonObject();
		int a = side.getAxis().ordinal();
		double face = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 16 : 0;
		List<Object[]> out = new ArrayList<>();
		for (JsonElement e : json.getAsJsonArray("elements")) {
			JsonObject box = e.getAsJsonObject();
			JsonArray from = box.getAsJsonArray("from");
			JsonArray to = box.getAsJsonArray("to");
			double lo = from.get(a).getAsDouble();
			double hi = to.get(a).getAsDouble();
			if (Math.abs(lo - face) > 1e-6 && Math.abs(hi - face) > 1e-6) {
				continue;
			}
			double[] centre = new double[2];
			int k = 0;
			for (int axis = 0; axis < 3; axis++) {
				if (axis != a) {
					centre[k++] = (from.get(axis).getAsDouble() + to.get(axis).getAsDouble()) / 2;
				}
			}
			String key = box.getAsJsonObject("faces").getAsJsonObject("north").get("texture").getAsString();
			out.add(new Object[] {key, centre});
		}
		return out;
	}

	@Test
	void strandsMeetAcrossCells() throws Exception {
		for (ThinWires.Look look : List.of(ThinWires.Look.ONE_HOT, ThinWires.Look.TWO_HOTS)) {
			String name = look.getSerializedName();
			int n = look.strands().size();
			for (int g = 0; g < 4; g++) {
				for (Direction side : Direction.values()) {
					List<Object[]> here = atFace(name + "_" + GAUGES[g] + "_arm_" + side.getSerializedName(), side);
					List<Object[]> there = atFace(name + "_" + GAUGES[g] + "_arm_" + side.getOpposite().getSerializedName(), side.getOpposite());
					assertEquals(n, here.size(), name + " " + side);
					assertEquals(n, there.size(), name + " " + side.getOpposite());
					for (int i = 0; i < n; i++) {
						String key = "#" + look.strands().get(i).getSerializedName().toLowerCase(Locale.ROOT);
						double[] expected = ThinWires.faceCentre(side, i, n, ThinWires.STRAND[g]);
						assertTrue(has(here, key, expected), name + " " + GAUGES[g] + " " + side + " strand " + key);
						// the neighbour's face across: the same two coordinates, the same conductor
						assertTrue(has(there, key, expected), name + " " + GAUGES[g] + " " + side.getOpposite() + " strand " + key);
					}
				}
			}
		}
	}

	private static boolean has(List<Object[]> boxes, String key, double[] centre) {
		for (Object[] box : boxes) {
			double[] c = (double[]) box[1];
			if (box[0].equals(key) && Math.abs(c[0] - centre[0]) < 1e-3 && Math.abs(c[1] - centre[1]) < 1e-3) {
				return true;
			}
		}
		return false;
	}

	@Test
	void rowIsTouchingAndCentred() {
		for (int n = 3; n <= 4; n++) {
			for (double w : ThinWires.STRAND) {
				assertEquals(-n * w / 2 + w / 2, ThinWires.offset(0, n, w), 1e-9);
				assertEquals(n * w / 2 - w / 2, ThinWires.offset(n - 1, n, w), 1e-9);
				for (int i = 1; i < n; i++) {
					assertEquals(w, ThinWires.offset(i, n, w) - ThinWires.offset(i - 1, n, w), 1e-9);   // touching, no gap
				}
			}
		}
	}

	@Test
	void lookLatchesFromLiveHots() {
		ElectricalStandard na = ElectricalStandard.NORTH_AMERICAN;
		ElectricalStandard iec = ElectricalStandard.IEC;
		assertNull(ThinWires.fromLive(false, false, false, na));   // dead: keeps the look it had
		assertEquals(ThinWires.Look.ONE_HOT, ThinWires.fromLive(true, false, false, na));
		assertEquals(ThinWires.Look.ONE_HOT, ThinWires.fromLive(false, true, false, na));
		assertEquals(ThinWires.Look.ONE_HOT, ThinWires.fromLive(false, false, true, iec));
		assertEquals(ThinWires.Look.TWO_HOTS, ThinWires.fromLive(true, true, false, na));   // 120/240 V split-phase
		assertEquals(ThinWires.Look.CABLE, ThinWires.fromLive(true, true, false, iec));     // a two-phase IEC branch: chunky (T8 (b))
		assertEquals(ThinWires.Look.CABLE, ThinWires.fromLive(true, true, true, na));       // 208Y/120: three phases
		assertEquals(ThinWires.Look.CABLE, ThinWires.fromLive(true, true, true, iec));
	}

	@Test
	void serviceDropBundlesHotsAlongsideItsNeutral() {
		int low = Voltage.LOW.ordinal();
		ServiceDrop.Run neutral = new ServiceDrop.Run(Conductor.N, low, new int[] {0, 8, 0}, new int[] {20, 4, 0});
		ServiceDrop.Run a = new ServiceDrop.Run(Conductor.A, low, new int[] {0, 8, -1}, new int[] {20, 4, -1});
		ServiceDrop.Run b = new ServiceDrop.Run(Conductor.B, low, new int[] {20, 4, 1}, new int[] {0, 8, 1});   // stored from the house end
		ServiceDrop.Run elsewhere = new ServiceDrop.Run(Conductor.B, low, new int[] {0, 8, 1}, new int[] {0, 8, 30});
		assertEquals(List.of(a, b), ServiceDrop.hots(neutral, List.of(b, elsewhere, a, neutral)));
		assertEquals(List.of(a), ServiceDrop.hots(neutral, List.of(a, elsewhere)));   // B parted: duplex
		assertTrue(ServiceDrop.hots(neutral, List.of(elsewhere)).isEmpty());          // both parted: the neutral alone
		ServiceDrop.Run c = new ServiceDrop.Run(Conductor.C, low, new int[] {0, 9, 0}, new int[] {20, 5, 0});
		assertTrue(ServiceDrop.hots(neutral, List.of(a, b, c)).isEmpty());            // three-phase: no bundle
		ServiceDrop.Run medium = new ServiceDrop.Run(Conductor.N, Voltage.MEDIUM.ordinal(), new int[] {0, 8, 0}, new int[] {20, 4, 0});
		assertTrue(ServiceDrop.hots(medium, List.of(a, b)).isEmpty());                // not a service drop
		assertFalse(ServiceDrop.alongside(a, elsewhere));
		// a second circuit's A beside the first is not the span the bundle draws
		ServiceDrop.Run a2 = new ServiceDrop.Run(Conductor.A, low, new int[] {0, 8, -2}, new int[] {20, 4, -2});
		assertEquals(List.of(a), ServiceDrop.hots(neutral, List.of(a, a2)));
		assertTrue(ServiceDrop.alongside(a, a2));
		assertFalse(ServiceDrop.same(a, a2));
		assertTrue(ServiceDrop.same(b, new ServiceDrop.Run(Conductor.B, low, new int[] {0, 8, 1}, new int[] {20, 4, 1})));   // either way round
	}
}
