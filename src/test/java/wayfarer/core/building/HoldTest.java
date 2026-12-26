package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
}
