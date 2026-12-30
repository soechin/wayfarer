package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColumnsTest {
	private static final Pos LOW = new Pos(0, 64, 0);

	/** So many blocks on top of each other, from {@link #LOW} up. */
	private static List<Pos> pole(int high) {
		return IntStream.range(0, high).mapToObj(LOW::up).toList();
	}

	@Test
	void aColumnWhoseTopIsOutOfReachIsNotBegunFromBelow() {
		assertTrue(new Columns(pole(6)).mayBegin(64, LOW));
		assertFalse(new Columns(pole(7)).mayBegin(64, LOW));
		assertTrue(new Columns(pole(7)).mayBegin(65, LOW), "from one step up");
	}

	@Test
	void whatIsAboveAGapIsNoPartOfTheColumn() {
		Columns columns = new Columns(List.of(LOW, LOW.up(9), LOW.up(8)));
		assertTrue(columns.mayBegin(64, LOW));
		assertFalse(columns.mayBegin(64, LOW.up(8)));
	}

	@Test
	void aBlockCarriesTheOneRightOnTopOfIt() {
		Columns columns = new Columns(pole(2));
		assertTrue(columns.carries(LOW));
		assertFalse(columns.carries(LOW.up(1)));
		assertFalse(columns.carries(LOW.down(1)), "it is none of them");
	}

	@Test
	void theTopOfAColumnIsItsHighestBlock() {
		Columns columns = new Columns(pole(3));
		assertEquals(LOW.up(2), columns.top(LOW));
		assertEquals(LOW.up(2), columns.top(LOW.up(2)));
		assertEquals(LOW.up(4), columns.top(LOW.up(4)), "it is none of them");
	}

	@Test
	void whatIsAboveAGapIsLeftInTheAir() {
		Columns columns = new Columns(List.of(LOW, LOW.up(2), LOW.up(3), LOW.up(5)));
		assertEquals(List.of(LOW.up(2), LOW.up(3)), columns.above(LOW.up(1)));
		assertEquals(List.of(), columns.above(LOW.up(5)));
	}

	@Test
	void itKnowsWhichBlocksAreLeft() {
		assertTrue(new Columns(pole(1)).has(LOW));
		assertFalse(new Columns(pole(1)).has(LOW.up(1)));
		assertFalse(new Columns(pole(1)).isEmpty());
		assertTrue(new Columns(List.of()).isEmpty());
	}
}
