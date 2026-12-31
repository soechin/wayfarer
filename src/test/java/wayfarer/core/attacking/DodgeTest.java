package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.nav.Keys;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DodgeTest {
	private static final Choice ASIDE = choice(new Step(Keys.LEFT, 0, false, false), 0);
	private static final Step BEHIND_THE_SHIELD = new Step(Keys.NONE, 45, false, false);

	private final Dodge dodge = new Dodge();

	@Test
	void goesOnWhenNothingComes() {
		assertFalse(dodge.isNeeded(loss(0), true));
		assertFalse(dodge.isNeeded(loss(0), false), "also when something else has moved them");
	}

	@Test
	void stepsAsideFromAnArrowAndGoesBack() {
		assertTrue(dodge.isNeeded(loss(3), true));
		assertEquals(ASIDE, dodge.next(loss(3), ASIDE, null));
		assertTrue(dodge.isAway());
		assertTrue(dodge.isNeeded(loss(0), false));
		Choice there = choice(new Step(Keys.RIGHT, 0, false, false), 0);
		assertEquals(there, dodge.next(loss(0), there, null));
		assertFalse(dodge.isNeeded(loss(0), true));
		assertFalse(dodge.isAway());
	}

	@Test
	void goesOnFromWhereTheyAreWhenTheyDoNotGetBack() {
		dodge.isNeeded(loss(3), true);
		dodge.next(loss(3), ASIDE, null);
		for (int i = 0; i < Dodge.BACK; i++) assertTrue(dodge.isNeeded(loss(0), false));
		assertFalse(dodge.isNeeded(loss(0), false));
	}

	@Test
	void theTimeToGetBackBeginsAfterTheLastArrow() {
		dodge.isNeeded(loss(3), true);
		dodge.next(loss(3), ASIDE, null);
		for (int i = 0; i < Dodge.BACK; i++) dodge.isNeeded(loss(0), false);
		assertTrue(dodge.isNeeded(loss(3), false));
		assertTrue(dodge.isNeeded(loss(0), false));
	}

	@Test
	void takesTheShieldWhereToStepAsideDoesNotHelp() {
		Choice hit = choice(new Step(Keys.LEFT, 0, false, false), 2);
		Choice guarded = choice(BEHIND_THE_SHIELD, 0);
		assertEquals(guarded, dodge.next(loss(3), hit, guarded));
		assertFalse(dodge.isAway(), "they stay where they are");
		assertEquals(ASIDE, dodge.next(loss(3), ASIDE, guarded), "it wears out");
	}

	@Test
	void goesOnWhenNothingHelps() {
		Choice hit = choice(new Step(Keys.LEFT, 0, false, false), 3);
		assertNull(dodge.next(loss(3), hit, null));
		assertNull(dodge.next(loss(3), hit, choice(BEHIND_THE_SHIELD, 3)));
		assertNull(dodge.next(loss(2), hit, choice(BEHIND_THE_SHIELD, 2)), "the shield is better than to step aside, but no better than to go on");
	}

	/** Such as to stop before an arrow that crosses their way. */
	@Test
	void whoOnlyStopsIsNotAway() {
		Choice stop = choice(Step.NONE, 0);
		assertEquals(stop, dodge.next(loss(3), stop, null));
		assertFalse(dodge.isAway());
	}

	private static Choice choice(Step step, double loss) {
		return new Choice(step, Choice.NOBODY, false, loss(loss), false);
	}

	private static Outlook loss(double loss) {
		return new Outlook(0, 0, 0, loss, 0, 0, 0, 0);
	}
}
