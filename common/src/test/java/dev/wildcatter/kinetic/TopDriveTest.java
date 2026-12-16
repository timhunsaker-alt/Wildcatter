package dev.wildcatter.kinetic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TopDriveTest {
	@Test
	void linksHangStraightWhileTheElevatorClearsTheFloor() {
		assertEquals(0, TopDrive.linkTilt(30), 1e-9);
		assertEquals(0, TopDrive.linkTilt(TopDrive.PIN_TO_ELEVATOR + TopDrive.ELEVATOR_CLEARANCE), 1e-9);
	}

	@Test
	void belowThatTheTiltKeepsTheElevatorJustOverTheFloor() {
		for (double pin = 0.31; pin < TopDrive.PIN_TO_ELEVATOR + TopDrive.ELEVATOR_CLEARANCE; pin += 0.05) {
			double tilt = TopDrive.linkTilt(pin);
			double elevator = pin - TopDrive.PIN_TO_ELEVATOR * Math.cos(tilt);
			assertEquals(TopDrive.ELEVATOR_CLEARANCE, elevator, 1e-6, "the elevator stays 0.3 m up with the pins " + pin + " m up");
			assertTrue(tilt > 0 && tilt <= Math.PI / 2, "tilted toward the V-door, never past level");
		}
	}

	@Test
	void neverPastLevel() {
		assertEquals(Math.PI / 2, TopDrive.linkTilt(0.1), 1e-9);
		assertEquals(Math.PI / 2, TopDrive.linkTilt(-5), 1e-9);
	}

	@Test
	void theHeadMovesDownSmoothlyWithinTheMetre() {
		// 0.5 m/s (a power-limited rig), frames of 1/60 s: a quarter metre down after half a second
		double w = 0, last = Double.MAX_VALUE;
		for (int frame = 0; frame < 30; frame++) {
			w = TopDrive.within(w, 0.5, 1.0 / 60);
			double h = TopDrive.drillingHead(36, 12, w);
			assertTrue(h < last, "it moves down every frame while it drills");
			last = h;
		}
		assertEquals(36 - 12 - 0.25, last, 1e-9);
	}

	@Test
	void aRateThatStopsHoldsItWhereItIs() {
		double w = TopDrive.within(0, 0.5, 1.0);
		assertEquals(w, TopDrive.within(w, 0, 5), 1e-12, "the rate drops to 0 (power lost, the bit held): no move back up");
		assertEquals(w, TopDrive.within(w, 0.5, -1), 1e-12, "no time: no move");
	}

	@Test
	void neverPastTheNextMetre() {
		assertTrue(TopDrive.drillingHead(36, 12, TopDrive.within(0, 0.5, 60)) > 36 - 13, "held within the metre until the server's next block");
	}
}
