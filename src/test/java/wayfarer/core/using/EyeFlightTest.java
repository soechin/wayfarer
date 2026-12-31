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
		assertEquals("OK dir=e toward=1010,64,-20 side=10,180", told(flown(12, 8, 0, true)));
		assertEquals("OK dir=nw toward=-698,64,-728 side=151,-162", told(flown(-6, 5, -6, false)));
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

	/** Only one below y=0 does. Toward the east there is no corner of a chunk on its way, which would make it near as well. */
	@Test
	void anEyeThatRisesFasterThanItFliesToTheSideIsNear() {
		assertTrue(rising(-60, 0.4, 1, 0, false).near());
	}

	@Test
	void anEyeThatIsStillOnItsWayTellsTheSamePlace() {
		assertEquals("OK near=true stronghold=16,-16", told(flown(1.6, -1.8, 1.1, false)));
		assertEquals("OK near=true stronghold=16,-16", told(flown(6.4, -9, 4.4, true)));
	}

	@Test
	void anEyeRightAboveAStrongholdTellsThePlaceToo() {
		assertEquals("OK near=true stronghold=16,-32", told(new EyeFlight(new Point(16, 65, -32), new Point(16, 64, -32), false)));
	}

	@Test
	void anEyeThatRisesToTheCornerOfAChunkIsNear() {
		assertEquals("OK near=true stronghold=0,-16", told(rising(-60, -2.4, 1.2, 1.1, false)));
		assertEquals("OK near=true stronghold=0,-16", told(rising(-7, -9.6, 8, 4.4, true)), "also when it stops as high as those that show the way");
		assertTrue(rising(0.5, -4.8, 0.02, 2.2, false).near(), "it swings around y=0");
	}

	@Test
	void anEyeThatPassesACornerElsewhereIsNotNear() {
		assertFalse(rising(HEIGHT, -2.4, 1.2, 1.1, false).near(), "above y=0 it would dive");
		assertFalse(rising(-60, 1.6, 1.4, -2.9, false).near(), "it is more than 12 blocks away");
		assertFalse(rising(-60, 2.4, 1.2, -1.1, false).near(), "it is behind the eye");
		assertFalse(rising(-60, -2.4, 1.2, 1.12, false).near(), "it is beside the way");
	}

	@Test
	void withoutACornerOnItsWayAnEyeThatIsNotAtTheEndTellsOnlyThatItIsNear() {
		assertEquals("OK near=true dir=e", told(flown(2, -1, 0, false)));
	}

	@Test
	void anEyeThatIsSeenLateIsNotNear() {
		assertFalse(flown(9.2, 6.6, 0, true).near());
	}

	/** An eye that has flown this far from a place that is not in the middle of the world. */
	private static EyeFlight flown(double east, double up, double south, boolean ended) {
		return rising(HEIGHT + 0.9, east, up, south, ended);
	}

	/** The same from any height. A corner of a chunk is 10.6 blocks away toward -9.6 and 4.4, and one 13.2 blocks toward 6.4 and -11.6. */
	private static EyeFlight rising(double height, double east, double up, double south, boolean ended) {
		Point from = new Point(9.6, height, -20.4);
		return new EyeFlight(from, new Point(from.x() + east, from.y() + up, from.z() + south), ended);
	}

	private static String told(EyeFlight flight) {
		Kv reply = Kv.of("OK");
		new EyeWays().tell(reply, flight, "minecraft:overworld", HEIGHT);
		return reply.toString();
	}
}
