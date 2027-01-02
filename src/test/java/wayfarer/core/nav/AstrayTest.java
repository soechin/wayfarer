package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AstrayTest {
	private final Astray astray = new Astray();

	@Test
	void looksAgainAfterSteppingAside() {
		astray.steppedAside(0);
		assertTrue(astray.looksAgain(0));
		astray.steppedAside(3);
		assertTrue(astray.looksAgain(3));
	}

	@Test
	void doesNotLookAgainWhenSomethingElseHasMovedThem() {
		assertFalse(astray.looksAgain(0));
	}

	@Test
	void doesNotLookAgainOnceTheyHaveGotToAnotherStep() {
		astray.steppedAside(3);
		assertFalse(astray.looksAgain(4));
	}

	@Test
	void doesNotLookAgainOnceTheyAreBack() {
		astray.steppedAside(0);
		astray.isBack();
		assertFalse(astray.looksAgain(0));
	}
}
