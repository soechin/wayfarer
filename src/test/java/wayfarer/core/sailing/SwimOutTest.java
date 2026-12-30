package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.sailing.SwimOut.At;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SwimOutTest {
	private static final At SHORE = new At(0.5, 0.5);
	/** Close to the block beside the one that it is in. */
	private static final At ITEM = new At(4.95, 2.1);

	private static At toward(String... rows) {
		return toward(SHORE, rows);
	}

	private static At toward(At from, String... rows) {
		Sea sea = Sea.of(rows);
		return SwimOut.toward(sea, sea.land(), from, ITEM, 0);
	}

	/** To the middle of its block, where the body has room beside a wall. */
	@Test
	void swimsStraightToItOverOpenWater() {
		assertEquals(new At(4.5, 2.5), toward("##~~~", "#~~~~", "~~~~~H"));
	}

	@Test
	void alsoFromAShoreThatIsLowerThanTheWater() {
		Sea sea = Sea.of("  ~~~", " ~~~~", "~~~~~");
		Grid low = TestGrid.flat(-1, 9, -1);
		assertEquals(new At(4.5, 2.5), SwimOut.toward(sea, low, SHORE, ITEM, 0));
	}

	/** To the last place that they see from where they are, and from there on to the item. */
	@Test
	void goesAroundACorner() {
		String[] rows = {"#HHHH", "~HHHH", "~~~~~"};
		assertEquals(new At(0.5, 2.5), toward(rows));
		assertEquals(new At(4.5, 2.5), toward(new At(0.5, 2.5), rows));
	}

	/** Derived: the body is 0.6 wide, so at 0.2 from the block to the east it does not fit past that. */
	@Test
	void firstGoesToTheMiddleOfItsOwnBlockWhereThatIsTooNarrow() {
		String[] rows = {"##HHH", "~HHHH", "~~~~~"};
		assertEquals(new At(0.5, 2.5), toward(rows));
		assertEquals(SHORE, toward(new At(0.8, 0.5), rows));
	}

	@Test
	void leavesItWhereNoWayLeadsThereAndBack() {
		assertNull(toward("#HHHH", "~HHHH", "~~!~~"), "over bubbles");
		assertNull(toward("#HHHH", "~HHHH", "~~H~~"), "behind a wall");
		assertNull(toward("#~~~~", "~~~~~", "~~~~!"), "in bubbles");
		assertNull(toward("#~~~~", "~~~~~", "~~~~ "), "where nothing is loaded");
	}

	/** Somebody who swims meets those that a boat breaks. */
	@Test
	void doesNotSwimIntoLilyPads() {
		assertNull(toward("#HHHH", "~HHHH", "~~o~~"));
	}

	/** Derived: 10 blocks are all that they swim in 5 seconds. */
	@Test
	void leavesWhatIsTooFarAway() {
		String water = "#" + "~".repeat(12);
		Sea sea = Sea.of(water);
		assertEquals(new At(10.5, 0.5), SwimOut.toward(sea, sea.land(), SHORE, new At(10.5, 0.5), 0));
		Sea walled = Sea.of("#H~~~", "~H~H~", "~H~H~", "~H~H~", "~~~H~");
		assertNull(SwimOut.toward(walled, walled.land(), SHORE, new At(4.5, 4.5), 0), "16 blocks around the corners");
	}
}
