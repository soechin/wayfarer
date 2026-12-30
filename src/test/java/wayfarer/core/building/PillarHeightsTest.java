package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The player gets at what is up to 5 blocks higher than their feet, and up to 2 blocks to the side. */
class PillarHeightsTest {
	private static final Pos NEAR = new Pos(0, 64, 0);
	private static final Pos HIGHER = new Pos(4, 67, 0);
	private static final Pos LOW = new Pos(1, 70, 0);
	private static final Pos HIGH = new Pos(1, 76, 0);
	private static final Pos FAR = new Pos(9, 70, 0);

	private final List<Pos> looked = new ArrayList<>();

	/** Each of the blocks is a column of its own. */
	private PillarHeights heights(List<Pos> places, ToIntFunction<Pos> room) {
		return heights(places, room, block -> block);
	}

	private PillarHeights heights(List<Pos> places, ToIntFunction<Pos> room, UnaryOperator<Pos> column) {
		return new PillarHeights(places, room, column, (place, higher, isAsked) -> Stream.of(LOW, HIGH, FAR).filter(isAsked).peek(looked::add)
			.filter(block -> Math.abs(block.x() - place.x()) <= 2 && block.y() <= place.y() + higher + 5));
	}

	@Test
	void itTellsHowManyBlocksItTakesOnlyWhenTheyAreTooFew() {
		PillarHeights heights = heights(List.of(NEAR), _ -> 20);
		assertEquals(7, heights.lacking(HIGH, 6));
		assertEquals(0, heights.lacking(HIGH, 7));
	}

	@Test
	void itIsEnoughForAllForWhichTheyAreTooFew() {
		PillarHeights heights = heights(List.of(NEAR), _ -> 20);
		assertEquals(7, heights.lacking(LOW, 0));
		assertEquals(0, heights.lacking(LOW, 1), "it is out of reach for another reason");
	}

	@Test
	void whereAPillarDoesNotHelpNoneIsAskedFor() {
		assertEquals(0, heights(List.of(NEAR), _ -> 20).lacking(FAR, 0), "too far to a side");
		assertEquals(0, heights(List.of(NEAR), _ -> 6).lacking(HIGH, 0), "below a ceiling");
		assertEquals(0, heights(List.of(NEAR), _ -> -1).lacking(LOW, 0), "where nobody can stand");
	}

	@Test
	void thePlaceWithTheLowestPillarCounts() {
		for (List<Pos> places : List.of(List.of(NEAR, HIGHER.offset(-2, 0, 0)), List.of(HIGHER.offset(-2, 0, 0), NEAR))) {
			assertEquals(4, heights(places, _ -> 20).lacking(HIGH, 0));
		}
	}

	@Test
	void ofAColumnTheBlockCountsThatIsInReachFirst() {
		PillarHeights heights = heights(List.of(NEAR), _ -> 20, _ -> HIGH);
		assertEquals(1, heights.lacking(HIGH, 0));
		assertEquals(0, heights.lacking(HIGH, 1));
	}

	@Test
	void whatIsReachedFromLowerDownIsNotLookedForAgain() {
		heights(List.of(NEAR), _ -> 20);
		assertEquals(2, looked.stream().filter(LOW::equals).count());
	}
}
