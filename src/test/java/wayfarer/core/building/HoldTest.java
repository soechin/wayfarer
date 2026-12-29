package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoldTest {
	private static final Pos PLACE = new Pos(5, 64, -3);

	@Test
	void aBlockOnAnyOfTheSixSidesHoldsAPlace() {
		for (Pos beside : List.of(PLACE.up(1), PLACE.down(1), PLACE.offset(1, 0, 0), PLACE.offset(-1, 0, 0), PLACE.offset(0, 0, 1), PLACE.offset(0, 0, -1))) {
			assertTrue(Hold.touches(PLACE, beside::equals), beside.toString());
			assertEquals(Map.of(PLACE, PLACE), Hold.begins(List.of(PLACE), beside::equals), beside.toString());
		}
		for (Pos other : List.of(PLACE, PLACE.offset(1, 1, 0), PLACE.offset(1, 0, 1), PLACE.up(2))) {
			assertFalse(Hold.touches(PLACE, other::equals), other.toString());
			assertEquals(Map.of(), Hold.begins(List.of(PLACE), other::equals), other.toString());
		}
	}

	@Test
	void aRowBeginsWhereItIsHeld() {
		List<Pos> column = List.of(PLACE, PLACE.up(1), PLACE.up(2), PLACE.up(2).offset(1, 0, 0));
		Map<Pos, Pos> all = column.stream().collect(Collectors.toMap(place -> place, _ -> PLACE));
		assertEquals(all, Hold.begins(column, PLACE.down(1)::equals));
		assertEquals(all, Hold.begins(column.reversed(), PLACE.down(1)::equals), "whatever their order");
	}

	@Test
	void eachBelongsToTheNearestBeginning() {
		Pos other = PLACE.up(3);
		assertEquals(Map.of(PLACE, PLACE, PLACE.up(1), PLACE, PLACE.up(2), other, other, other),
			Hold.begins(List.of(PLACE, PLACE.up(1), PLACE.up(2), other), pos -> pos.equals(PLACE.down(1)) || pos.equals(other.up(1))));
	}

	@Test
	void whatIsPartedFromThemFloats() {
		Pos apart = PLACE.up(3);
		assertEquals(Set.of(PLACE, PLACE.up(1)), Hold.begins(List.of(PLACE, PLACE.up(1), apart, apart.up(1)), PLACE.down(1)::equals).keySet());
	}

	/** Each hands on to the next one in the list, and can be placed against that one alone. */
	@Test
	void whatIsPlacedInARingAgainstTheNextOneIsNeverHeld() {
		List<Pos> ring = List.of(new Pos(0, 5, 0), new Pos(1, 5, 0), new Pos(1, 5, 1), new Pos(0, 5, 1));
		Pos intoIt = new Pos(-1, 5, 0);
		List<Pos> all = Stream.concat(ring.stream(), Stream.of(intoIt)).toList();
		BiPredicate<Pos, Pos> holds = (place, beside) -> beside.equals(place.equals(intoIt) ? ring.getFirst() : ring.get((ring.indexOf(place) + 1) % ring.size()));
		assertEquals(Set.copyOf(all), Hold.neverHeld(all, _ -> false, holds));
		assertEquals(Set.of(), Hold.neverHeld(all, ring.get(2)::equals, holds));
	}

	@Test
	void whatWaitsForARowThatIsHeldAtItsEndIsHeldInTheEnd() {
		List<Pos> row = List.of(new Pos(0, 5, 0), new Pos(1, 5, 0), new Pos(2, 5, 0));
		assertEquals(Set.of(), Hold.neverHeld(row, row.getLast()::equals, (place, beside) -> beside.x() > place.x()));
		assertEquals(Set.of(row.get(1), row.getLast()), Hold.neverHeld(row, row.getFirst()::equals, (place, beside) -> beside.x() > place.x()));
	}

	/** The lamp hangs from the middle of nine blocks that are still to come, and all of them wait for it. */
	@Test
	void nobodyWaitsForALampThatNeedsThemFirst() {
		Pos ceiling = PLACE.up(1);
		Predicate<Pos> comes = pos -> pos.y() == ceiling.y() && Math.abs(pos.x() - ceiling.x()) <= 2 && Math.abs(pos.z() - ceiling.z()) <= 2;
		Predicate<Pos> near = pos -> pos.y() == ceiling.y() && Math.abs(pos.x() - ceiling.x()) <= 1 && Math.abs(pos.z() - ceiling.z()) <= 1;
		Predicate<Pos> wall = pos -> pos.x() == ceiling.x() + 3;
		assertFalse(Hold.comesFirst(PLACE, List.of(ceiling), wall, comes, near));
		assertTrue(Hold.comesFirst(PLACE, List.of(ceiling), wall, comes, _ -> false), "a row of the ceiling leads to it");
		assertTrue(Hold.comesFirst(PLACE, List.of(ceiling), ceiling::equals, comes, near), "what holds it is there");
		assertFalse(Hold.comesFirst(PLACE, List.of(ceiling), wall, ceiling::equals, _ -> false), "nothing leads to what holds it");
	}

	@Test
	void theRowDoesNotLeadOverTheBlockItself() {
		Pos holder = PLACE.up(1), floor = PLACE.down(1);
		assertFalse(Hold.comesFirst(PLACE, List.of(holder), floor::equals, Set.of(PLACE, holder)::contains, _ -> false));
	}

	/** The place is beside the top of a post, which holds a helper block at its side, and that one the next on top of it. */
	@Test
	void aRowOfHelperBlocksLeadsAroundACorner() {
		Pos post = PLACE.down(1), last = PLACE.offset(1, 0, 0);
		Predicate<Pos> free = pos -> pos.y() >= post.y() && !pos.equals(post);
		Predicate<Pos> held = pos -> Hold.touches(pos, post::equals);
		assertEquals(List.of(post.offset(1, 0, 0), last), Hold.row(PLACE, last, free, held, 3));
		assertEquals(List.of(), Hold.row(PLACE, last, free, held, 1), "it is too long");
		assertEquals(List.of(), Hold.row(PLACE, last, pos -> free.test(pos) && !pos.equals(last), held, 3), "the place beside it is taken");
		assertEquals(List.of(), Hold.row(PLACE, last, free, _ -> false, 3), "there is nothing to begin with");
	}

	@Test
	void aRowIsAsShortAsPossibleAndLeavesThePlaceFree() {
		Pos last = PLACE.offset(1, 0, 0), other = PLACE.offset(-1, 0, 0);
		assertEquals(List.of(last), Hold.row(PLACE, last, _ -> true, _ -> true, 3));
		assertEquals(List.of(last.up(1), last), Hold.row(PLACE, last, _ -> true, last.up(1)::equals, 3));
		assertEquals(List.of(), Hold.row(PLACE, last, _ -> true, other::equals, 3), "the way through the place itself would be short enough");
	}
}
