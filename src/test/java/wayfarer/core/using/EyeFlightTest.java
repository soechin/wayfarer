package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.Kv;
import wayfarer.core.using.EyeFlight.Point;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EyeFlightTest {
	/** How high the player stands. */
	private static final int HEIGHT = 64;

	@Test
	void anEyeThatHasHardlyMovedTellsNothing() {
		assertFalse(flown(0.5, 0.25, 0.5, false).clear());
	}

	@Test
	void afterABlockItTellsTheDirection() {
		assertTrue(flown(0.9, 0.45, 0, false).clear());
	}

	@Test
	void anEyeThatDivesStraightDownIsClearToo() {
		assertTrue(flown(0, -1, 0, false).clear());
	}

	@Test
	void namesAPointFarAlongTheWay() {
		assertEquals("OK dir=e toward=1010,64,-20", told(flown(12, 8, 0, true)));
		assertEquals("OK dir=nw toward=-698,64,-728", told(flown(-6, 5, -6, false)));
	}

	@Test
	void theDirectionIsTheSameAfterTheFirstBlock() {
		assertEquals(told(flown(9.6, 8, 7.2, true)), told(flown(0.8, 0.5, 0.6, false)));
	}

	@Test
	void anEyeThatDivesIsNearTheStronghold() {
		assertEquals("OK near=true stronghold=16,-32", told(flown(6.4, -7, -11.6, true)));
		assertTrue(flown(0.9, -0.45, 0, false).near());
	}

	@Test
	void anEyeThatRisesFasterThanItFliesToTheSideIsNear() {
		assertTrue(flown(0.4, 1, 0, false).near());
	}

	@Test
	void anEyeThatStopsNearerIsNear() {
		assertTrue(flown(8, 8, 0, true).near());
		assertFalse(flown(8, 6, 0, false).near(), "it is still on its way");
	}

	@Test
	void anEyeThatStopsHigherOrLowerIsNear() {
		assertTrue(flown(11.9, 10.6, 0, true).near());
		assertTrue(flown(11.9, 4, 0, true).near());
	}

	@Test
	void anEyeThatIsSeenLateIsNotNear() {
		assertFalse(flown(9.2, 6.6, 0, true).near());
	}

	/** An eye that has flown this far from a place that is not in the middle of the world. */
	private static EyeFlight flown(double east, double up, double south, boolean ended) {
		Point from = new Point(9.6, HEIGHT + 0.9, -20.4);
		return new EyeFlight(from, new Point(from.x() + east, from.y() + up, from.z() + south), ended);
	}

	private static String told(EyeFlight flight) {
		Kv reply = Kv.of("OK");
		new EyeWays().tell(reply, flight, "minecraft:overworld", HEIGHT);
		return reply.toString();
	}
}
