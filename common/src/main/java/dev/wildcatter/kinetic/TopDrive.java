package dev.wildcatter.kinetic;

/**
 * How the land rig's top drive is drawn (docs/top-drive-plan.md, docs/multiblocks/land-rig.md): an NOV TDS-10SH (250 t, 400 hp),
 * sizes from its brochure (5931_ENG_v01, 2019). Plain Java, no Minecraft, so the moving geometry has a unit test.
 * Heights are in metres above S, the stand's top (the saver sub's pin), unless named otherwise.
 */
public final class TopDrive {
	private TopDrive() {
	}

	/** Unit height, bail top to the saver sub: 18 ft-3 in (5,561 mm). */
	public static final double UNIT_HEIGHT = 5.561;
	/** Stack-up height with the hook and traveling block: 27 ft-10 in (8,482 mm). */
	public static final double STACK_UP = 8.482;
	/** The 120 in elevator links (3,048 mm). */
	public static final double LINK = 3.048;
	/** The link adapter's pins, where the links hang (proposed: the PH-55's rotating link adapter under the gearbox). */
	public static final double LINK_PIN = 1.35;
	/** From the link pins to the elevator's bottom: the links and a 350 T elevator under their eyes (0.35 m, proposed). */
	public static final double PIN_TO_ELEVATOR = LINK + 0.35;
	/** The elevator is kept this far over the drill floor by the link tilt (D4). */
	public static final double ELEVATOR_CLEARANCE = 0.3;
	/** Well centre to the guide beam (the torque frame anchor): 1 ft-11½ in (599 mm). */
	public static final double GUIDE_BEAM = 0.599;

	/**
	 * The links' tilt toward the V-door, in radians (D4): hanging straight while the elevator clears the floor by
	 * {@link #ELEVATOR_CLEARANCE}; below that, tilted just enough to keep it there, as a driller drilling down uses the link tilt.
	 *
	 * @param pinAboveFloor the link pins' height above the drill floor, metres
	 */
	public static double linkTilt(double pinAboveFloor) {
		double reach = (pinAboveFloor - ELEVATOR_CLEARANCE) / PIN_TO_ELEVATOR;
		if (reach >= 1) {
			return 0;
		}
		return Math.acos(Math.max(0, reach));   // at most 90 degrees: the links level
	}

	/**
	 * How far the head has come down within the current metre (D3), after {@code seconds} more at the drilling rate: never back up
	 * (a rate that drops to 0 holds it where it is) and never past the next metre (the server's next block moves it on).
	 *
	 * @param within metres already come down within this metre (0 when the stand changes)
	 * @param metresPerSecond the drilling rate the server last sent
	 * @param seconds time since the last frame
	 */
	public static double within(double within, double metresPerSecond, double seconds) {
		return Math.min(0.999, Math.max(0, within) + Math.max(0, metresPerSecond) * Math.max(0, seconds));
	}

	/** The head's drawn height while drilling: from where the last metre put it, {@code within} further down. */
	public static double drillingHead(double top, int stand, double within) {
		return top - stand - within;
	}
}
