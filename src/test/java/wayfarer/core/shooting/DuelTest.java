package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;
import wayfarer.core.shooting.Duel.Archer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DuelTest {
	/** Two arrows of the player take them as long as one shot of an archer. */
	private static final int TICKS = Duel.EVERY / 2;
	private static final Archer SKELETON = new Archer(4, 3);

	@Test
	void eachArcherShootsUntilThePlayerHasKilledIt() {
		assertEquals(3 * (2 + 1), Duel.cost(List.of(SKELETON), TICKS), "two shots, and one more");
		assertEquals(3 * (2 + 4 + 1), Duel.cost(List.of(SKELETON, SKELETON), TICKS), "the second one shoots four times");
	}

	@Test
	void aShotThatHasBegunCounts() {
		assertEquals(3 * (1 + 1), Duel.cost(List.of(new Archer(1, 3)), TICKS));
	}

	@Test
	void whatDoesNotShootCostsNothing() {
		assertEquals(0, Duel.cost(List.of(), TICKS));
	}
}
