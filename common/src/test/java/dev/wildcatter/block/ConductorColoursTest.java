package dev.wildcatter.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.wildcatter.block.ConductorColours.Colours;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ElectricalStandard;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The conductors' colours in one place (docs/thin-wires-plan.md §9): what the wires, insulators and terminations say and show in each
 * standard, and the dyes the bare wires are crafted with.
 */
class ConductorColoursTest {
	private static final Path RESOURCES = Path.of("src/main/resources");
	private static final Path ASSETS = RESOURCES.resolve("assets/wildcatter");

	private static JsonObject read(Path file) throws Exception {
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	@Test
	void marksFollowTheStandard() {
		ElectricalStandard before = ElectricalStandard.active();
		try {
			ElectricalStandard.setActive(ElectricalStandard.NORTH_AMERICAN);
			assertEquals("Phase A (black band)", ConductorColours.marked(Conductor.A));
			assertEquals("Phase B (red band)", ConductorColours.marked(Conductor.B));
			assertEquals("Phase C (blue band)", ConductorColours.marked(Conductor.C));
			assertEquals("Neutral (white band)", ConductorColours.marked(Conductor.N));
			assertEquals("Ground (green band)", ConductorColours.marked(Conductor.G));
			ElectricalStandard.setActive(ElectricalStandard.IEC);
			assertEquals("Phase A (brown band)", ConductorColours.marked(Conductor.A));
			assertEquals("Phase B (black band)", ConductorColours.marked(Conductor.B));
			assertEquals("Phase C (grey band)", ConductorColours.marked(Conductor.C));
			assertEquals("Neutral (blue band)", ConductorColours.marked(Conductor.N));
			assertEquals("Ground (green-and-yellow band)", ConductorColours.marked(Conductor.G));
		} finally {
			ElectricalStandard.setActive(before);
		}
	}

	/** Hot takes black dye and the neutral white (Tim, 2026-12-17): North America's colours for A and N, whatever the world's standard. */
	@Test
	void bareWireRecipesTakeTheirColoursDye() throws Exception {
		for (String tier : new String[] {"", "industrial_", "mv_", "dist_", "hv_"}) {
			for (Map.Entry<String, Conductor> role : Map.of("hot", Conductor.A, "neutral", Conductor.N).entrySet()) {
				String wire = tier + "wire_" + role.getKey();
				List<String> dyes = new ArrayList<>();
				for (JsonElement in : read(RESOURCES.resolve("data/wildcatter/recipe/" + wire + ".json")).getAsJsonArray("ingredients")) {
					if (in.getAsString().endsWith("_dye")) {
						dyes.add(in.getAsString());
					}
				}
				assertEquals(List.of("minecraft:" + ConductorColours.name(Colours.NA, role.getValue()) + "_dye"), dyes, wire);
			}
		}
	}

	/** Every state of an insulator and a termination draws its own conductor's colour in its own standard, from a texture that is there. */
	@Test
	void capsAndTapeAreDrawnInTheirColour() throws Exception {
		for (String block : new String[] {"insulator_lv", "insulator_dist", "insulator_hv", "termination_hv", "termination_dist"}) {
			int seen = 0;
			for (Map.Entry<String, JsonElement> variant : read(ASSETS.resolve("blockstates/" + block + ".json")).getAsJsonObject("variants").entrySet()) {
				String id = variant.getValue().getAsJsonObject().get("model").getAsString();
				JsonObject model = read(ASSETS.resolve("models/" + id.substring("wildcatter:".length()) + ".json"));
				if (variant.getKey().contains("piece=1")) {   // the 138 kV termination's upper cell: no tape on it
					continue;
				}
				String colours = null, conductor = null;
				for (String property : variant.getKey().split(",")) {
					String[] kv = property.split("=");
					colours = kv[0].equals("colours") ? kv[1] : colours;
					conductor = kv[0].equals("conductor") ? kv[1] : conductor;
				}
				String key = block.startsWith("insulator") ? "cap" : "tape";
				String texture = model.getAsJsonObject("textures").get(key).getAsString();
				assertEquals("wildcatter:block/insulator_cap_" + conductor + "_" + colours, texture, block + " " + variant.getKey());
				assertTrue(Files.exists(ASSETS.resolve("textures/" + texture.substring("wildcatter:".length()) + ".png")), texture + " is missing");
				JsonObject parent = read(ASSETS.resolve("models/" + model.get("parent").getAsString().substring("wildcatter:".length()) + ".json"));
				assertTrue(parent.getAsJsonArray("elements").toString().contains("#" + key), model.get("parent") + " has no " + key);
				seen++;
			}
			assertEquals(block.startsWith("insulator") ? 2 * 5 * 4 : 2 * 3 * 4, seen, block + ": every conductor in both standards");
		}
	}

	/** The art's colours (tools/conductor_art.py) are the ones the game says: the middle of each cap's texture is near its colour. */
	@Test
	void capTexturesAreNearTheirColour() throws Exception {
		for (Colours colours : Colours.values()) {
			for (Conductor conductor : Conductor.values()) {
				if (colours == Colours.IEC && conductor == Conductor.G) {
					continue;   // striped green and yellow
				}
				String name = "insulator_cap_" + conductor.getSerializedName() + "_" + colours.name().toLowerCase(Locale.ROOT);
				var image = javax.imageio.ImageIO.read(ASSETS.resolve("textures/block/" + name + ".png").toFile());
				long[] sum = new long[3];
				for (int x = 0; x < image.getWidth(); x++) {
					for (int y = 0; y < image.getHeight(); y++) {
						int rgb = image.getRGB(x, y);
						for (int c = 0; c < 3; c++) {
							sum[c] += rgb >> 16 - 8 * c & 0xFF;
						}
					}
				}
				int want = ConductorColours.rgb(colours, conductor);
				assertNotEquals(0, want);
				for (int c = 0; c < 3; c++) {
					double mean = (double) sum[c] / (image.getWidth() * image.getHeight());
					assertEquals(want >> 16 - 8 * c & 0xFF, mean, 12, name + " channel " + c);
				}
			}
		}
	}
}
