package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LargeChestsTest {
	private static final Pos PLACE = new Pos(5, 64, -3);
	private static final Pos EAST = PLACE.offset(1, 0, 0);
	private static final Pos SOUTH = PLACE.offset(0, 0, 1);

	private static Map<Pos, String> types(String design) {
		return LargeChests.types(Blueprint.read(design).design().blocks());
	}

	@Test
	void twoSideBySideBecomeOneWhicheverWayTheyFace() {
		assertEquals(Map.of(PLACE, "left", EAST, "right"), types("chest[facing=north] at=5..6,64,-3"));
		assertEquals(Map.of(PLACE, "right", EAST, "left"), types("chest[facing=south] at=5..6,64,-3"));
		assertEquals(Map.of(PLACE, "left", SOUTH, "right"), types("chest[facing=east] at=5,64,-3..-2"));
		assertEquals(Map.of(PLACE, "right", SOUTH, "left"), types("chest[facing=west] at=5,64,-3..-2"));
	}

	@Test
	void ofARowEachTwoBecomeOneAndTheLastStaysAlone() {
		assertEquals(Map.of(PLACE, "left", EAST, "right"), types("chest[facing=north] at=5..7,64,-3"));
		assertEquals(Map.of(PLACE, "right", EAST, "left"), types("chest[facing=south] at=5..7,64,-3"));
		assertEquals(Map.of(PLACE, "left", EAST, "right", PLACE.offset(2, 0, 0), "left", PLACE.offset(3, 0, 0), "right"), types("chest[facing=north] at=5..8,64,-3"));
	}

	@Test
	void whatDoesNotStandSideBySideStaysAlone() {
		assertEquals(Map.of(), types("chest[facing=north] at=5,64,-3..-2"), "one behind the other");
		assertEquals(Map.of(), types("chest[facing=north] at=5,64..65,-3"), "one above the other");
		assertEquals(Map.of(), types("chest[facing=north] at=5,64,-3 chest[facing=south] at=6,64,-3"), "facing another way");
		assertEquals(Map.of(), types("chest[facing=north] at=5,64,-3 trapped_chest[facing=north] at=6,64,-3"), "of another kind");
		assertEquals(Map.of(), types("chest at=5..6,64,-3"), "facing no way that is known");
	}

	@Test
	void whatTheDesignSaysCounts() {
		assertEquals(Map.of(PLACE, "single", EAST, "single"), types("chest[facing=north,type=single] at=5..6,64,-3"));
		assertEquals(Map.of(PLACE, "single"), types("chest[facing=north,type=single] at=5,64,-3 chest[facing=north] at=6,64,-3"), "beside a single one");
		assertEquals(Map.of(PLACE, "single"), types("chest[facing=south,type=single] at=5,64,-3 chest[facing=south] at=6,64,-3"), "on its other side");
		assertEquals(Map.of(PLACE, "right"), types("chest[facing=north,type=right] at=5,64,-3 chest[facing=north] at=6,64,-3"), "beside a half that belongs to another one");
	}

	@Test
	void aChestBecomesTheHalfThatIsMissingBesideOneThatIsSaidToBeAHalf() {
		Pos third = PLACE.offset(2, 0, 0);
		assertEquals(Map.of(EAST, "left", third, "right"), types("chest[facing=north] at=5..6,64,-3 chest[facing=north,type=right] at=7,64,-3"), "and not of the first one of the row");
		assertEquals(Map.of(PLACE, "left", EAST, "right"), types("chest[facing=north,type=left] at=5,64,-3 chest[facing=north] at=6..7,64,-3"));
	}
}
