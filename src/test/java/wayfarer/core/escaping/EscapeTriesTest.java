package wayfarer.core.escaping;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EscapeTriesTest {
	private static final int LEFT_ALONE = 200;
	private static final long NOW = 5000;
	private final EscapeTries tries = new EscapeTries(LEFT_ALONE);

	@Test
	void whoeverGetsIntoLavaLooksAtOnce() {
		assertTrue(tries.looks(NOW));
	}

	@Test
	void withoutAWayTheyLookAgainAfterAWhile() {
		tries.inVain(NOW);
		assertFalse(tries.looks(NOW + 1));
		assertFalse(tries.looks(NOW + LEFT_ALONE - 1));
		assertTrue(tries.looks(NOW + LEFT_ALONE));
	}

	@Test
	void whoeverIsStillInLavaAfterTryingWaitsFromThenOn() {
		tries.begin();
		long over = NOW + 70;
		assertFalse(tries.looks(over));
		assertFalse(tries.looks(over + LEFT_ALONE - 1));
		assertTrue(tries.looks(over + LEFT_ALONE));
	}

	@Test
	void bobbingUpDoesNotEndTheWait() {
		tries.inVain(NOW);
		tries.out(true);
		assertFalse(tries.looks(NOW + 25));
		assertTrue(tries.looks(NOW + LEFT_ALONE));
	}

	@Test
	void whoeverWasOutLooksAtOnce() {
		tries.inVain(NOW);
		tries.out(false);
		assertTrue(tries.looks(NOW + 25));
	}

	@Test
	void whoeverGotOutByThemselvesLooksAtOnceToo() {
		tries.begin();
		tries.out(true);
		assertTrue(tries.looks(NOW), "falls back into it from the air");
	}
}
