package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoldTest {
	private static final Pos PLACE = new Pos(5, 64, -3);

	@Test
	void aBlockOnAnyOfTheSixSidesHoldsAPlace() {
		for (Pos beside : List.of(PLACE.up(1), PLACE.down(1), PLACE.offset(1, 0, 0), PLACE.offset(-1, 0, 0), PLACE.offset(0, 0, 1), PLACE.offset(0, 0, -1))) {
			assertTrue(Hold.touches(PLACE, beside::equals), beside.toString());
			assertEquals(Set.of(), Hold.floating(List.of(PLACE), beside::equals), beside.toString());
		}
		for (Pos other : List.of(PLACE, PLACE.offset(1, 1, 0), PLACE.offset(1, 0, 1), PLACE.up(2))) {
			assertFalse(Hold.touches(PLACE, other::equals), other.toString());
			assertEquals(Set.of(PLACE), Hold.floating(List.of(PLACE), other::equals), other.toString());
		}
	}

	@Test
	void whatHangsOnOthersThatAreHeldIsHeld() {
		List<Pos> column = List.of(PLACE, PLACE.up(1), PLACE.up(2), PLACE.up(2).offset(1, 0, 0));
		assertEquals(Set.of(), Hold.floating(column, PLACE.down(1)::equals));
		assertEquals(Set.of(), Hold.floating(column.reversed(), PLACE.down(1)::equals), "whatever their order");
	}

	@Test
	void aRowBeginsWhereItIsHeld() {
		List<Pos> column = List.of(PLACE.up(2), PLACE.up(1), PLACE);
		assertEquals(PLACE, Hold.before(PLACE.up(2), column, PLACE.down(1)::equals));
		assertEquals(PLACE, Hold.before(PLACE.up(1), column, PLACE.down(1)::equals));
		assertNull(Hold.before(PLACE, column, PLACE.down(1)::equals), "it needs no other");
		assertNull(Hold.before(PLACE.up(2), column, PLACE.down(2)::equals), "none of them is held");
	}

	@Test
	void whatIsPartedFromThemFloats() {
		Pos apart = PLACE.up(3);
		assertEquals(Set.of(apart, apart.up(1)), Hold.floating(List.of(PLACE, PLACE.up(1), apart, apart.up(1)), PLACE.down(1)::equals));
	}
}
