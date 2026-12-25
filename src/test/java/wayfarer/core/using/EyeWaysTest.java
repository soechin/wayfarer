package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.Kv;
import wayfarer.core.using.EyeFlight.Point;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EyeWaysTest {
	private static final String OVERWORLD = "minecraft:overworld";
	/** How far an eye flies to the side, and how far beside its true way it was seen at most when that was measured. */
	private static final double FAR = 12;
	private static final double BESIDE = 0.00023;

	private final EyeWays ways = new EyeWays();

	@Test
	void theFirstEyeTellsOnlyTheWay() {
		assertEquals("OK dir=n toward=0,64,-1000", told(toward(0, 0, 0, -1600)));
	}

	@Test
	void theSecondFromTheSideTellsWhereTheStrongholdBegins() {
		told(toward(0.5, 0.5, -304, -1728));
		assertEquals("OK dir=nw stronghold=-304,-1728", told(toward(800.5, 0.5, -304, -1728)));
	}

	@Test
	void itIsTheExactPlaceAlthoughTheEyesAreSeenALittleBesideTheirWay() {
		told(seen(0, 0, 0, -1600, FAR, BESIDE));
		assertEquals("OK dir=n stronghold=0,-1600", told(seen(80, 0, 0, -1600, FAR, -BESIDE)));
	}

	@Test
	void anEyeFromNearlyTheSameWayTellsOnlyTheWay() {
		told(toward(0, 0, 0, -1600));
		assertEquals("OK dir=n toward=0,64,-1000", told(toward(0, 0, 0, -1600)), "from the same place");
		assertEquals("OK dir=n toward=0,64,-1500", told(toward(0, -500, 0, -1600)), "from farther along the way");
		assertEquals("OK dir=n toward=11,64,-1000", told(toward(30, 0, 0, -1600)), "from too little to the side");
	}

	@Test
	void anEyeThatWasNotFollowedFarIsLessExact() {
		told(toward(0, 0, 0, -1600));
		assertEquals("OK dir=n toward=30,64,-999", told(seen(80, 0, 0, -1600, 1, 0)));
	}

	@Test
	void waysToTwoStrongholdsDoNotCrossAtTheCornerOfAChunk() {
		told(toward(0, 0, 0, -1600));
		assertEquals("OK dir=nw toward=-507,64,-707", told(toward(200, 0, -808, -1008)));
	}

	@Test
	void waysThatCrossBehindTheEyesTellOnlyTheWay() {
		told(toward(0, -160, 0, -1600));
		assertEquals("OK dir=ne toward=867,64,-659", told(toward(160, 48, 1600, -1392)));
	}

	@Test
	void waysThatCrossBehindOnlyOneOfTheEyesTellOnlyTheWayToo() {
		told(toward(0, 0, 0, -1600));
		assertEquals("OK dir=se toward=867,64,67", told(toward(160, -640, 1600, 800)));
	}

	@Test
	void anEyeIsComparedWithAllThatWereThrownBefore() {
		told(toward(0, 0, 0, -1600));
		told(toward(30, 0, 0, -1600));
		assertEquals("OK dir=n stronghold=0,-1600", told(toward(75, 0, 0, -1600)));
	}

	@Test
	void theMostExactCrossingCounts() {
		told(toward(300, 1000, 0, -1600));
		told(toward(400, 1000, 0, 0));
		assertEquals("OK dir=n stronghold=0,0", told(toward(0, 1000, 0, -1600)));
	}

	@Test
	void theWaysAreForgottenWhenThePlayerLeavesTheWorld() {
		told(toward(0, 0, 0, -1600));
		ways.forget();
		assertEquals("OK dir=n toward=76,64,-992", told(toward(200, 0, 0, -1600)));
	}

	@Test
	void theyAreForgottenInAnotherDimension() {
		told(toward(0, 0, 0, -1600));
		assertEquals("OK dir=n toward=76,64,-992", told(toward(200, 0, 0, -1600), "example:deep"));
	}

	@Test
	void theyAreForgottenWhenAStrongholdIsFound() {
		told(toward(0, 0, 0, -1600));
		Point from = new Point(3, 65, -1595);
		assertEquals("OK near=true stronghold=0,-1600", told(new EyeFlight(from, new Point(0, 40, -1600), true)));
		assertEquals("OK dir=n toward=76,64,-992", told(toward(200, 0, 0, -1600)));
	}

	/** An eye that is thrown at a place and flies toward another one. */
	private static EyeFlight toward(double x, double z, double strongholdX, double strongholdZ) {
		return seen(x, z, strongholdX, strongholdZ, FAR, 0);
	}

	/** The same, last seen after so many blocks, and so far to the right of the true way. */
	private static EyeFlight seen(double x, double z, double strongholdX, double strongholdZ, double after, double beside) {
		double far = Math.hypot(strongholdX - x, strongholdZ - z);
		double east = (strongholdX - x) / far;
		double south = (strongholdZ - z) / far;
		return new EyeFlight(new Point(x, 65, z), new Point(x + east * after - south * beside, 65 + after * 0.66, z + south * after + east * beside), after == FAR);
	}

	private String told(EyeFlight flight) {
		return told(flight, OVERWORLD);
	}

	private String told(EyeFlight flight, String dimension) {
		Kv reply = Kv.of("OK");
		ways.tell(reply, flight, dimension, 64);
		return reply.toString();
	}
}
