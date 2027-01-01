package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SailReportTest {
	@Test
	void ashoreAtTheTarget() {
		assertEquals("OK pos=1,2,3", SailReport.ashore("1,2,3", 0, null, null));
	}

	@Test
	void ashoreWithTheRestOnFoot() {
		assertEquals("OK pos=1,2,3 left=7 hint=\"call goto with the same target to go the rest of the way on foot; when water is in the way again, call sail again\"", SailReport.ashore("1,2,3", 7, null, null));
	}

	@Test
	void ashoreWithoutTheBoat() {
		assertEquals("OK pos=1,2,3 left_boat=\"oak_boat at 1,2,5\" why=\"somebody else sits in it\"",
			SailReport.ashore("1,2,3", 0, "oak_boat at 1,2,5", SailReport.whyLeft(true, false, true)));
	}

	@Test
	void onTheWater() {
		assertEquals("OK pos=1,2,3 riding=oak_boat", SailReport.afloat("1,2,3", 0, "oak_boat"));
		assertEquals("OK pos=1,2,3 left=70 riding=oak_boat hint=\"call sail again with the same target to go on from there\"", SailReport.afloat("1,2,3", 70, "oak_boat"));
	}

	@Test
	void whyABoatIsLeftThere() {
		assertNull(SailReport.whyLeft(false, false, true));
		assertEquals("somebody else sits in it", SailReport.whyLeft(true, true, false));
		assertEquals("there may be something in its chest", SailReport.whyLeft(false, true, false));
		assertEquals("there is no room for it in the inventory", SailReport.whyLeft(false, false, false));
	}

	@Test
	void onTheWayWhenSomethingHasHappened() {
		String hint = " hint=\"decide first what to do about what has happened; to go on, call sail again with the same target to go on from there\"";
		assertEquals("OK pos=1,2,3 left=70 riding=oak_boat stopped=event" + hint, SailReport.stopped("1,2,3", 70, "oak_boat"));
		assertEquals("OK pos=1,2,3 left=70 stopped=event" + hint, SailReport.stopped("1,2,3", 70, null));
	}
}
