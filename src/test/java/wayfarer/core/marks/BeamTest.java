package wayfarer.core.marks;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Way.Spot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeamTest {
	private static final Spot GOAL = new Spot(10.5, 64, 20.5);

	@Test
	void theFartherAwayTheHigherAndWider() {
		Beam near = Beam.at(GOAL, 9);
		Beam between = Beam.at(GOAL, 25);
		Beam far = Beam.at(GOAL, 40);
		assertEquals(Beam.LOWEST, near.height(), 1e-9);
		assertEquals(12.5, between.height(), 1e-9);
		assertEquals(Beam.HIGHEST, far.height(), 1e-9);
		assertEquals(Beam.HIGHEST, Beam.at(GOAL, 64).height(), 1e-9, "no higher from any farther");
		assertTrue(near.radius() < between.radius() && between.radius() < far.radius());
		assertTrue(near.motes() < between.motes() && between.motes() < far.motes());
	}

	@Test
	void onlyTheRingRightInFrontOfThePlayer() {
		Beam beam = Beam.at(GOAL, Beam.TOO_NEAR - 0.1);
		assertEquals(0, beam.motes());
		assertEquals(Beam.at(GOAL, 9).ring(), beam.ring());
		assertTrue(Beam.at(GOAL, Beam.TOO_NEAR).motes() > 0);
	}

	@Test
	void theRingIsOnTheFloorInsideTheBlock() {
		for (Mote mote : Beam.at(GOAL, 9).ring()) {
			assertEquals(0.45, Math.hypot(mote.x() - GOAL.x(), mote.z() - GOAL.z()), 1e-9);
			assertEquals(GOAL.y() + Trail.ABOVE_FLOOR, mote.y(), 1e-9);
		}
	}

	@Test
	void theBeamGetsNarrowerAndItsLightsSmallerTowardTheTop() {
		Beam beam = Beam.at(GOAL, 40);
		Mote foot = beam.mote(0, 0, 1, 1);
		Mote top = beam.mote(1, 0, 1, 1);
		assertEquals(GOAL.y() + Trail.ABOVE_FLOOR, foot.y(), 1e-9);
		assertEquals(GOAL.x() + beam.radius(), foot.x(), 1e-9);
		assertEquals(foot.y() + beam.height(), top.y(), 1e-9);
		assertTrue(top.x() < foot.x() && top.x() > GOAL.x());
		assertTrue(top.size() < foot.size());
		assertTrue(beam.mote(0, 0, 1, 0).size() < foot.size(), "they differ in size at the same height, too");
	}

	@Test
	void thereAreFewerLightsTowardTheTop() {
		Beam beam = Beam.at(GOAL, 40);
		double half = GOAL.y() + Trail.ABOVE_FLOOR + beam.height() / 2;
		int lower = 0;
		for (int i = 0; i < 1000; i++) {
			if (beam.mote(i / 1000.0, 0, 0, 0).y() < half) lower++;
		}
		assertEquals(750, lower, 1, "three quarters of them are in the lower half");
	}
}
