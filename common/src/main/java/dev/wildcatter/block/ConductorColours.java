package dev.wildcatter.block;

import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.ElectricalStandard;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * The colours conductors are marked with, in the world's standard (docs/thin-wires-plan.md, DECIDED T5 (c), Tim 2026-12-16). No
 * electrical change: only how a conductor is drawn and named.
 * <ul>
 * <li>North America (NEC): hots by convention A black, B red, C blue; the neutral white (NEC 200.6); the ground green, or bare in a cable
 * (NEC 250.119).</li>
 * <li>IEC 60445: L1 brown, L2 black, L3 grey, N blue, PE green-and-yellow.</li>
 * </ul>
 * A block carries its world's set in the {@code colours} blockstate ({@link Colours}), as a model cannot ask the world; renderers and
 * names read {@link ElectricalStandard#active()} (sent to the client when it joins). tools/conductor_art.py keeps the same RGB values.
 */
public final class ConductorColours {
	/** Which standard's colours a block is drawn in: set from the world's standard when the block is placed or solved. */
	public enum Colours implements StringRepresentable {
		NA, IEC;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}

		public static Colours of(ElectricalStandard standard) {
			return standard == ElectricalStandard.IEC ? IEC : NA;
		}

		public static Colours active() {
			return of(ElectricalStandard.active());
		}
	}

	// A, B, C, N, G
	private static final int[] NA_RGB = {0xFF202023, 0xFFC02622, 0xFF284EC0, 0xFFECECE6, 0xFF28963F};
	private static final int[] IEC_RGB = {0xFF7A4A28, 0xFF202023, 0xFF8A8A8E, 0xFF4084D6, 0xFF28963F};
	private static final String[] NA_NAME = {"black", "red", "blue", "white", "green"};
	private static final String[] IEC_NAME = {"brown", "black", "grey", "blue", "green-and-yellow"};
	/** Bare copper (a cable's NEC ground) and bare aluminium (a service drop's neutral messenger). */
	public static final int BARE_COPPER = 0xFFC47648;
	public static final int BARE_ALUMINIUM = 0xFFAAB0B8;

	private ConductorColours() {
	}

	/** The conductor's colour (ARGB) in a standard's marking. */
	public static int rgb(Colours colours, Conductor conductor) {
		return (colours == Colours.IEC ? IEC_RGB : NA_RGB)[conductor.ordinal()];
	}

	/** The colour's name, as the game says it ("black", "green-and-yellow"). */
	public static String name(Colours colours, Conductor conductor) {
		return (colours == Colours.IEC ? IEC_NAME : NA_NAME)[conductor.ordinal()];
	}

	public static String name(Conductor conductor) {
		return name(Colours.active(), conductor);
	}

	/** What a right-click that steps a wire, an insulator or a termination says: "Phase A (black band)", or "(brown band)" on an IEC world. */
	public static String marked(Conductor conductor) {
		return conductor.label() + " (" + name(conductor) + " band)";
	}

	/** The texture of a thin run's strand (tools/thin_wires.py, TEXTURES): a cable's NEC ground is bare copper. */
	public static String strandTexture(Colours colours, Conductor conductor) {
		if (colours == Colours.IEC) {
			return switch (conductor) {
				case A -> "strand_brown";
				case N -> "strand_blue";
				case G -> "strand_green_yellow";
				default -> "strand_black";
			};
		}
		return switch (conductor) {
			case B -> "strand_red";
			case N -> "strand_white";
			case G -> "strand_bare";
			default -> "strand_black";
		};
	}
}
