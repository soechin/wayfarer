package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LastSeenTest {
	private static final Grid OUT_OF_SIGHT = (_, _, _) -> Cell.UNLOADED;
	private static final Pos LAND = new Pos(0, 64, 0);

	@Test
	void whatIsOutOfSightIsAsItWasSeenLast() {
		LastSeen seen = new LastSeen();
		assertEquals(Cell.OPEN, seen.in((_, _, _) -> Cell.OPEN).cell(LAND));
		assertEquals(Cell.SOLID, seen.in((_, _, _) -> Cell.SOLID).cell(LAND), "what is in sight is as it is now");
		assertEquals(Cell.SOLID, seen.in(OUT_OF_SIGHT).cell(LAND));
		assertEquals(Cell.SOLID, seen.in(OUT_OF_SIGHT).cell(LAND), "once more");
	}

	@Test
	void whatNobodyHasSeenIsNotKnown() {
		LastSeen seen = new LastSeen();
		seen.in((_, _, _) -> Cell.SOLID).cell(LAND);
		assertEquals(Cell.UNLOADED, seen.in(OUT_OF_SIGHT).cell(LAND.up(1)));
	}
}
