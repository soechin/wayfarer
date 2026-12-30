package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnbeatenTest {
	/** When the last fight ended. */
	private static final int END = 100;

	private final Unbeaten<String> unbeaten = new Unbeaten<>();
	private int looks;

	@Test
	void whatNoFightHasLeftAliveIsFought() {
		assertFalse(isLeftAlone(false, false, false, END));
		assertFalse(unbeaten.isInVain("skeleton"));
	}

	@Test
	void whatIsOutOfReachIsLeftAloneUntilThereIsAWayToIt() {
		unbeaten.outOfReach(List.of("skeleton"), END);
		assertFalse(unbeaten.isInVain("skeleton"));
		assertTrue(isLeftAlone(true, false, false, END + Unbeaten.NEXT_FIGHT));
		assertFalse(isLeftAlone(false, false, true, END + Unbeaten.NEXT_FIGHT + Unbeaten.BETWEEN_LOOKS));
		assertFalse(isLeftAlone(false, false, false, END + Unbeaten.NEXT_FIGHT + Unbeaten.BETWEEN_LOOKS + 1), "from then on it is fought");
	}

	@Test
	void theAiHasTimeToGetAwayBeforeTheNextFight() {
		unbeaten.outOfReach(List.of("skeleton"), END);
		assertTrue(isLeftAlone(false, false, true, END + Unbeaten.NEXT_FIGHT - 1));
		assertFalse(isLeftAlone(false, false, true, END + Unbeaten.NEXT_FIGHT));
	}

	@Test
	void whatComesIntoReachIsFoughtAtOnce() {
		unbeaten.outOfReach(List.of("skeleton"), END);
		assertFalse(isLeftAlone(false, true, false, END + 1));
		assertEquals(0, looks, "no need to look for a way");
	}

	@Test
	void looksForAWayOnlyNowAndThen() {
		unbeaten.outOfReach(List.of("skeleton"), END);
		for (int t = 0; t < 3 * Unbeaten.BETWEEN_LOOKS; t++) assertTrue(isLeftAlone(false, false, false, END + Unbeaten.NEXT_FIGHT + t));
		assertEquals(3, looks);
	}

	@Test
	void whatHitsDoNothingToIsLeftAloneUntilSomethingHurtsIt() {
		unbeaten.inVain(List.of("skeleton"));
		assertTrue(unbeaten.isInVain("skeleton"));
		assertTrue(isLeftAlone(false, true, true, END + 100 * Unbeaten.NEXT_FIGHT));
		assertFalse(isLeftAlone(true, false, false, END));
		assertFalse(unbeaten.isInVain("skeleton"));
	}

	private boolean isLeftAlone(boolean isHurt, boolean inReach, boolean canFight, long now) {
		return unbeaten.isLeftAlone("skeleton", isHurt, inReach, () -> {
			looks++;
			return canFight;
		}, now);
	}
}
