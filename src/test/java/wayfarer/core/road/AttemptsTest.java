package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttemptsTest {
	private static final Pos BLOCK = new Pos(0, 60, 0);
	private static final Pos PLACE = new Pos(3, 60, 0);
	private final Attempts attempts = new Attempts();

	@Test
	void aBlockIsTriedOnceFromEachPlace() {
		assertTrue(attempts.mayTry(BLOCK, PLACE));
		assertNull(attempts.why(BLOCK));
		attempts.failed(BLOCK, PLACE, "gravel would fall on you");
		assertFalse(attempts.mayTry(BLOCK, PLACE));
		assertTrue(attempts.mayTry(BLOCK, PLACE.up(1)));
		assertTrue(attempts.mayTry(BLOCK.up(1), PLACE));
		assertTrue(attempts.isOpen(BLOCK));
		assertEquals("gravel would fall on you", attempts.why(BLOCK));
	}

	@Test
	void afterSomePlacesItIsLeft() {
		for (int i = 0; i < Attempts.MAX_PLACES; i++) {
			assertTrue(attempts.isOpen(BLOCK));
			attempts.failed(BLOCK, PLACE.up(i), "try " + i);
		}
		assertFalse(attempts.isOpen(BLOCK));
		assertFalse(attempts.mayTry(BLOCK, PLACE.up(Attempts.MAX_PLACES)));
		assertEquals("try 2", attempts.why(BLOCK));
	}

	@Test
	void aBlockCanBeLeftAtOnce() {
		attempts.giveUp(BLOCK, "there is lava beside it");
		assertFalse(attempts.isOpen(BLOCK));
		assertEquals("there is lava beside it", attempts.why(BLOCK));
	}

	@Test
	void aBlockWithoutAWayToItIsStillTriedFromAPlaceOnTheWayToAnother() {
		assertTrue(attempts.mayApproach(BLOCK));
		attempts.noWay(BLOCK, "no way leads to it");
		assertFalse(attempts.mayApproach(BLOCK));
		assertTrue(attempts.mayTry(BLOCK, PLACE));
		assertEquals("no way leads to it", attempts.why(BLOCK));
		attempts.giveUp(BLOCK.up(1), "there is lava beside it");
		assertFalse(attempts.mayApproach(BLOCK.up(1)));
	}

	@Test
	void whatWentWrongStaysTheReasonWhenThereIsNowhereLeft() {
		attempts.failed(BLOCK, PLACE, "a cow is in the way");
		attempts.nowhereLeft(BLOCK, "no way leads to it");
		attempts.nowhereLeft(BLOCK.up(1), "no way leads to it");
		assertFalse(attempts.isOpen(BLOCK));
		assertFalse(attempts.isOpen(BLOCK.up(1)));
		assertEquals("a cow is in the way", attempts.why(BLOCK));
		assertEquals("no way leads to it", attempts.why(BLOCK.up(1)));
	}
}
