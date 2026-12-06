package dev.wildcatter.energy;

import java.util.Arrays;
import java.util.List;
import net.minecraft.util.StringRepresentable;

/**
 * A conductor size (docs/phase4-conductors.md). Building wire and cable follow NEC 310.16 (75 C copper, with 240.4(D) for 12 and 10
 * AWG) and NEC Chapter 9 Table 8 resistance at 75 C; overhead lines are standard ACSR; medium-voltage cable follows the NEC 310.60
 * duct tables. A wire block is 1 m of conductor; a span block is {@code SPAN_METERS_PER_BLOCK} metres.
 */
public enum ConductorSize implements StringRepresentable {
	AWG_12("awg_12", "12 AWG", Family.BUILDING, 20, 6.50e-3, 1.0, 185, 6530),
	AWG_10("awg_10", "10 AWG", Family.BUILDING, 30, 4.07e-3, 1.0, 293, 10380),
	AWG_6("awg_6", "6 AWG", Family.BUILDING, 65, 1.61e-3, 1.0, 742, 26240),
	AWG_2("awg_2", "2 AWG", Family.BUILDING, 115, 0.636e-3, 1.0, 1880, 66360),
	AWG_4_0("awg_4_0", "4/0 AWG", Family.BUILDING, 230, 0.199e-3, 1.0, 5980, 211600),
	KCMIL_500("kcmil_500", "500 kcmil", Family.BUILDING, 380, 0.0846e-3, 1.0, 14140, 500000),
	BUSWAY_800("busway_800", "800 A busway", Family.BUSWAY, 800, 0.02e-3, 1.0, 0, 0),
	ACSR_SPARROW("acsr_sparrow", "#2 ACSR (Sparrow)", Family.ACSR, 180, 1.05e-3, 1.0, 2850, 66360),
	ACSR_RAVEN("acsr_raven", "1/0 ACSR (Raven)", Family.ACSR, 240, 0.66e-3, 1.0, 4380, 105600),
	ACSR_PENGUIN("acsr_penguin", "4/0 ACSR (Penguin)", Family.ACSR, 340, 0.36e-3, 0.9, 8350, 211600),
	ACSR_LINNET("acsr_linnet", "336.4 kcmil ACSR (Linnet)", Family.ACSR, 530, 0.205e-3, 0.8, 14100, 336400),
	ACSR_DRAKE("acsr_drake", "795 kcmil ACSR (Drake)", Family.ACSR, 900, 0.087e-3, 0.7, 31200, 795000),
	MV_1_0("mv_1_0", "1/0 MV cable", Family.MV_CABLE, 195, 0.40e-3, 1.0, 0, 105600),
	MV_4_0("mv_4_0", "4/0 MV cable", Family.MV_CABLE, 290, 0.199e-3, 1.0, 0, 211600),
	MV_500("mv_500", "500 kcmil MV cable", Family.MV_CABLE, 450, 0.0846e-3, 1.0, 0, 500000),
	STATION_BUS_2000("station_bus_2000", "2000 A station bus", Family.STATION_BUS, 2000, 0.015e-3, 1.0, 0, 0),
	/** 15 kV non-segregated phase bus duct from a generator (docs/multiblocks/gas-turbine.md). */
	BUS_DUCT_1200("bus_duct_1200", "1,200 A generator bus duct", Family.STATION_BUS, 1200, 0.025e-3, 1.0, 0, 0),
	/** The 45 MW peaker's generator bus (docs/multiblocks/aeroderivative.md). */
	BUS_DUCT_3000("bus_duct_3000", "3,000 A generator bus duct", Family.STATION_BUS, 3000, 0.010e-3, 1.0, 0, 0);

	/** Which set of sizes a conductor comes in. */
	public enum Family {
		BUILDING, ACSR, MV_CABLE, BUSWAY, STATION_BUS
	}

	/** What kind of block or item carries the conductor. */
	public enum Kind {
		WIRE, CABLE, BUSWAY
	}

	public static final com.mojang.serialization.Codec<ConductorSize> CODEC = StringRepresentable.fromEnum(ConductorSize::values);

	private final String id;
	private final String label;
	private final Family family;
	private final double amps;
	private final double ohmsPerMeter;
	private final double spanFactor;
	private final double breakingLbf;
	private final double circularMils;

	ConductorSize(String id, String label, Family family, double amps, double ohmsPerMeter, double spanFactor, double breakingLbf, double circularMils) {
		this.id = id;
		this.label = label;
		this.family = family;
		this.amps = amps;
		this.ohmsPerMeter = ohmsPerMeter;
		this.spanFactor = spanFactor;
		this.breakingLbf = breakingLbf;
		this.circularMils = circularMils;
	}

	/** The conductor's area in circular mils (the AWG table; an ACSR code word's aluminium area); 0 for busway and bus duct. */
	public double circularMils() {
		return circularMils;
	}

	/**
	 * Its short-circuit withstand, A²s, insulated (docs/phase4-conductors.md): building wire and cable as THWN copper, 75 C to 150 C; MV
	 * cable as XLP/EPR copper, 90 C to 250 C. 0 for a family the source gives no insulated withstand for.
	 */
	public double insulatedWithstand() {
		return switch (family) {
			case BUILDING -> FaultHeat.insulatedCopper(circularMils, dev.wildcatter.Tuning.THWN_OPERATING_C, dev.wildcatter.Tuning.THWN_SHORT_CIRCUIT_C);
			case MV_CABLE -> FaultHeat.insulatedCopper(circularMils, dev.wildcatter.Tuning.XLP_OPERATING_C, dev.wildcatter.Tuning.XLP_SHORT_CIRCUIT_C);
			default -> 0;
		};
	}

	/** Its short-circuit withstand, A²s, bare: stranded ACSR to 645 C. 0 for the others (no source for bare copper here). */
	public double bareWithstand() {
		return family == Family.ACSR ? FaultHeat.bareAcsr(circularMils) : 0;
	}

	/**
	 * Rated breaking strength, lbf, of a conductor strung as a span (protection-gaps 20): ACSR from its tables (Sparrow 2,850 to Drake
	 * 31,200); building wire as soft-drawn copper at about 36 ksi (proposed). 0 for what is never strung overhead.
	 */
	public double breakingLbf() {
		return breakingLbf;
	}

	@Override
	public String getSerializedName() {
		return id;
	}

	public String label() {
		return label;
	}

	public Family family() {
		return family;
	}

	/** Ampacity: past it the conductor heats. */
	public double amps() {
		return amps;
	}

	public double ohmsPerMeter() {
		return ohmsPerMeter;
	}

	/** The share of the tier's longest span this conductor may have: heavier conductors sag more. */
	public double spanFactor() {
		return spanFactor;
	}

	/** The sizes a conductor of this tier and kind comes in. Building wire up to 480 V; ACSR and MV cable above. */
	public static Family family(Voltage tier, Kind kind) {
		boolean building = tier == Voltage.LOW || tier == Voltage.INDUSTRIAL;
		return switch (kind) {
			case BUSWAY -> building ? Family.BUSWAY : Family.STATION_BUS;
			case WIRE -> building ? Family.BUILDING : Family.ACSR;
			case CABLE -> building ? Family.BUILDING : Family.MV_CABLE;
		};
	}

	public static List<ConductorSize> sizes(Family family) {
		return Arrays.stream(values()).filter(s -> s.family == family).toList();
	}

	public static List<ConductorSize> sizes(Voltage tier, Kind kind) {
		return sizes(family(tier, kind));
	}

	/** The size an unsized conductor of this tier takes: the one nearest the single rating each tier had before sizes. */
	public static ConductorSize standard(Voltage tier, Kind kind) {
		return switch (family(tier, kind)) {
			case BUILDING -> tier == Voltage.INDUSTRIAL ? AWG_2 : AWG_12;
			case ACSR -> switch (tier) {
				case DISTRIBUTION -> ACSR_PENGUIN;
				case HIGH -> ACSR_LINNET;
				default -> ACSR_SPARROW;
			};
			case MV_CABLE -> MV_500;
			case BUSWAY -> BUSWAY_800;
			case STATION_BUS -> tier == Voltage.GENERATOR ? BUS_DUCT_1200 : STATION_BUS_2000;
		};
	}

	/** {@code size} if it belongs with this tier and kind, otherwise the standard one. */
	public static ConductorSize orStandard(ConductorSize size, Voltage tier, Kind kind) {
		return size != null && size.family == family(tier, kind) ? size : standard(tier, kind);
	}

	/**
	 * How thick it is drawn (four visible steps): building wire 12 and 10 AWG small, 6 and 2 AWG medium, 4/0 large, 500 kcmil very
	 * large; ACSR Sparrow small, Raven and Penguin medium, Linnet large, Drake very large; MV cable 1/0 small, 4/0 medium, 500 kcmil
	 * large. Busway and bus duct have their own housings and are drawn one way.
	 */
	public Gauge gauge() {
		return switch (this) {
			case AWG_6, AWG_2, ACSR_RAVEN, ACSR_PENGUIN, MV_4_0 -> Gauge.MEDIUM;
			case AWG_4_0, ACSR_LINNET, MV_500 -> Gauge.LARGE;
			case KCMIL_500, ACSR_DRAKE -> Gauge.VERY_LARGE;
			default -> Gauge.SMALL;
		};
	}

	/** The drawn thickness of a conductor: a blockstate property of wire and cable, set from the size when it is placed. */
	public enum Gauge implements StringRepresentable {
		SMALL("small"), MEDIUM("medium"), LARGE("large"), VERY_LARGE("very_large");

		private final String id;

		Gauge(String id) {
			this.id = id;
		}

		@Override
		public String getSerializedName() {
			return id;
		}
	}

	/** The smallest size of this family that carries {@code amps}, or null if none does. */
	public static ConductorSize smallestFor(Family family, double amps) {
		for (ConductorSize size : sizes(family)) {
			if (size.amps >= amps) {
				return size;
			}
		}
		return null;
	}

	/**
	 * For a readout: empty while it carries no more than its ampacity, otherwise that it is undersized and the smallest size of its
	 * family that would carry the present current, e.g. "UNDERSIZED: carrying 48 A; needs 6 AWG or bigger". Wires never resize
	 * themselves: the player replaces the run.
	 */
	public String undersized(double amps) {
		if (!(amps > this.amps)) {
			return "";
		}
		ConductorSize needed = smallestFor(family, amps);
		return "UNDERSIZED: carrying " + Math.round(amps) + " A; " + (needed != null ? "needs " + needed.label() + " or bigger"
				: "more than any one " + sizes(family).get(sizes(family).size() - 1).label() + " carries: split the load");
	}

	public static ConductorSize byId(String id) {
		for (ConductorSize size : values()) {
			if (size.id.equals(id)) {
				return size;
			}
		}
		return null;
	}
}
