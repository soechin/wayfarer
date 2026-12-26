package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirTest {
	private static final Pos MIDDLE = new Pos(0, 64, 0);
	private static final Pos OUTSIDE = new Pos(5, 64, 0);

	/** Air in a closed room of so many blocks to each side of the middle. What {@code open} names is no wall. */
	private static Air room(int size, Predicate<Pos> open, Predicate<Pos> eyes) {
		return new Air((block, _) -> !open.test(block) && Math.max(Math.abs(block.x()), Math.max(Math.abs(block.y() - 64), Math.abs(block.z()))) == size + 1, eyes);
	}

	@Test
	void itLeadsToWhereThePlayerHasTheirEyes() {
		assertTrue(room(1, _ -> false, MIDDLE.offset(1, 1, -1)::equals).leadsFrom(MIDDLE));
		assertTrue(room(1, _ -> false, MIDDLE::equals).leadsFrom(MIDDLE), "and to the place itself");
	}

	@Test
	void itLeadsOutOfNoClosedRoom() {
		assertFalse(room(1, _ -> false, OUTSIDE::equals).leadsFrom(MIDDLE));
		assertTrue(room(1, new Pos(2, 64, 0)::equals, OUTSIDE::equals).leadsFrom(MIDDLE));
	}

	@Test
	void aSideThatIsShutFromWithinShutsAsWell() {
		assertFalse(new Air((block, _) -> block.equals(MIDDLE), OUTSIDE::equals).leadsFrom(MIDDLE));
	}

	@Test
	void whatIsKnownIsNotAskedAgain() {
		Set<Pos> asked = new HashSet<>();
		Air air = room(1, _ -> false, place -> {
			assertTrue(asked.add(place), place.toString());
			return false;
		});
		for (int x = -1; x <= 1; x++) assertFalse(air.leadsFrom(new Pos(x, 64, 0)));
		assertEquals(27, asked.size());
	}

	@Test
	void aPlaceBesideOneFromWhichItLeadsIsNotSearchedToTheEnd() {
		Set<Pos> asked = new HashSet<>();
		Air air = new Air((_, _) -> false, place -> {
			asked.add(place);
			return place.equals(MIDDLE);
		});
		assertTrue(air.leadsFrom(MIDDLE));
		assertTrue(air.leadsFrom(MIDDLE.offset(2, 0, 0)));
		assertTrue(asked.size() < 30, asked.size() + " places");
	}

	@Test
	void aHallThatIsTooLargeCountsAsOneWithAWayOut() {
		assertFalse(room(10, _ -> false, _ -> false).leadsFrom(MIDDLE));
		assertTrue(room(11, _ -> false, _ -> false).leadsFrom(MIDDLE));
	}
}
