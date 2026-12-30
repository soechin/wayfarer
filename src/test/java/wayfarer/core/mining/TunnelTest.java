package wayfarer.core.mining;

import org.junit.jupiter.api.Test;
import wayfarer.core.mining.Rock.Spot;
import wayfarer.core.nav.Pos;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TunnelTest {
	/** Three below the ground, so that the first row is just covered. */
	private static final Pos END = new Pos(0, -3, 0);
	private static final Tunnel EAST = new Tunnel(END, 1, 0, false);
	private final TestRock rock = new TestRock();

	private static Set<Pos> box(Pos low, Pos high) {
		Set<Pos> box = new HashSet<>();
		for (int x = low.x(); x <= high.x(); x++) {
			for (int y = low.y(); y <= high.y(); y++) {
				for (int z = low.z(); z <= high.z(); z++) box.add(new Pos(x, y, z));
			}
		}
		return box;
	}

	@Test
	void aRowIsThreeWideAndThreeHigh() {
		assertEquals(box(new Pos(1, -3, -1), new Pos(1, -1, 1)), Set.copyOf(EAST.row()));
		assertEquals(box(new Pos(-1, -3, -1), new Pos(1, -1, -1)), Set.copyOf(new Tunnel(END, 0, -1, false).row()));
		assertEquals(Tunnel.ROW, EAST.row().size());
	}

	@Test
	void theNextRowIsStraightAheadAndAtTheSameHeight() {
		assertEquals(new Tunnel(END.offset(1, 0, 0), 1, 0, false), EAST.begin().next());
	}

	@Test
	void itCanLeadInFourDirectionsAndBeginBelowStairs() {
		assertEquals(Set.of(EAST, new Tunnel(END, -1, 0, false), new Tunnel(END, 0, 1, false), new Tunnel(END, 0, -1, false)), Set.copyOf(Tunnel.from(END)));
		assertEquals(new Tunnel(new Pos(2, -5, 0), 1, 0, false), EAST.below(2));
	}

	@Test
	void itGoesOnThroughALittleOfSomethingElse() {
		assertEquals(9, EAST.worth(rock));
		rock.set(new Pos(1, -1, -1), new Pos(1, -1, 1), Spot.OTHER);
		assertEquals(6, EAST.worth(rock));
		assertTrue(EAST.goesOn(rock));
	}

	@Test
	void itEndsWhereMostOfTheRowIsSomethingElse() {
		rock.set(new Pos(1, -2, -1), new Pos(1, -1, 1), Spot.OTHER);
		assertEquals(0, EAST.worth(rock));
		assertFalse(EAST.goesOn(rock));
	}

	@Test
	void itEndsWhereSomethingHasToStay() {
		rock.set(new Pos(1, -1, 1), Spot.KEPT);
		assertEquals(0, EAST.worth(rock));
		assertFalse(EAST.goesOn(rock));
		assertFalse(EAST.begin().goesOn(rock));
	}

	@Test
	void itEndsWhereAPartOfTheFloorIsMissing() {
		rock.set(new Pos(1, -4, -1), Spot.FREE);
		assertFalse(EAST.goesOn(rock));
	}

	@Test
	void itDoesNotTakeAwayTheFloorOfACave() {
		rock.caveFloor(new Pos(1, -1, 1));
		assertFalse(EAST.goesOn(rock), "three blocks below it");
		assertFalse(new Tunnel(END.up(1), 1, 0, false).goesOn(rock), "two blocks below it");
		assertTrue(new Tunnel(END.up(2), 1, 0, false).goesOn(rock), "one block below it, which is a step up");
		assertTrue(new Tunnel(END.down(1), 1, 0, false).goesOn(rock), "with a roof below it");
		assertTrue(EAST.begin().goesOn(rock), "in a row that was begun");
	}

	@Test
	void itEndsWhereThereIsNothingToDig() {
		rock.set(new Pos(1, -3, -1), new Pos(1, -1, 1), Spot.FREE);
		assertTrue(EAST.isThrough(rock));
		assertFalse(EAST.goesOn(rock));
		assertFalse(EAST.begin().goesOn(rock));
	}

	@Test
	void aRowThatWasBegunIsFinishedWhateverIsLeftOfIt() {
		rock.set(new Pos(1, -3, -1), new Pos(1, -1, 1), Spot.FREE).set(new Pos(1, -1, 1), Spot.OTHER);
		assertFalse(EAST.goesOn(rock));
		assertTrue(EAST.begin().goesOn(rock));
		assertFalse(EAST.isThrough(rock));
	}

	@Test
	void theKindIsCountedWhetherItMayBeDugOrNot() {
		assertEquals(9, EAST.kind(rock));
		assertEquals(0, new Tunnel(new Pos(0, 1, 0), 1, 0, false).kind(rock));
	}

	@Test
	void aStairNeedsAFloorAndRoomToComeDown() {
		Tunnel foot = new Tunnel(new Pos(0, 1, 0), 1, 0, false).below(1);
		assertTrue(foot.isBelowAStair(rock));
		rock.set(new Pos(1, 2, 0), Spot.KEPT);
		assertFalse(foot.isBelowAStair(rock), "with something over the head on the way down");
		rock.set(new Pos(1, 2, 0), Spot.FREE).set(new Pos(1, -1, 0), Spot.FREE);
		assertFalse(foot.isBelowAStair(rock), "without a floor");
	}
}
