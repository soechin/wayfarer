package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.nav.Keys;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvasionTest {
	private static final Step ASIDE = new Step(Keys.FORWARD, 90, true, false);
	private static final Step BEHIND_THE_SHIELD = new Step(Keys.NONE, 45, false, false);
	private static final Choice NOTHING_COMES = choice(Step.NONE, 0);

	private final Evasion evasion = new Evasion();

	@Test
	void goesOnWithTheBowWhenNothingComes() {
		assertNull(evasion.next(NOTHING_COMES, NOTHING_COMES, NOTHING_COMES));
		assertNull(evasion.next(null, NOTHING_COMES, null), "also before it is drawn, and without a shield");
	}

	@Test
	void stepsAsideFromAnArrow() {
		assertEquals(ASIDE, evasion.next(null, choice(ASIDE, 0), null));
		assertEquals(ASIDE, evasion.next(null, choice(ASIDE, 0), choice(BEHIND_THE_SHIELD, 0)), "rather than to take the shield");
	}

	@Test
	void shootsFirstWhenThereIsTimeToStepAsideAfterwards() {
		assertNull(evasion.next(choice(ASIDE, 0), choice(ASIDE, 0), null));
		assertEquals(ASIDE, evasion.next(choice(ASIDE, 1), choice(ASIDE, 0), null), "it would hit them then");
	}

	@Test
	void takesTheShieldWhereThereIsNoRoom() {
		assertEquals(BEHIND_THE_SHIELD, evasion.next(null, choice(ASIDE, 2), choice(BEHIND_THE_SHIELD, 0)));
		assertEquals(ASIDE, evasion.next(null, choice(ASIDE, 2), null), "without one they do what they can");
		assertEquals(ASIDE, evasion.next(null, choice(ASIDE, 2), choice(ASIDE, 1)), "it comes too soon to raise the shield");
		assertEquals(ASIDE, evasion.next(null, choice(ASIDE, 2), choice(BEHIND_THE_SHIELD, 2)), "it is not any better");
	}

	@Test
	void shootsWhateverComesAfterTheyHaveWaitedForLong() {
		for (int i = 0; i < Evasion.LONG; i++) {
			assertFalse(evasion.isHeldUp());
			assertEquals(ASIDE, evasion.next(null, choice(ASIDE, 0), null));
		}
		assertTrue(evasion.isHeldUp());
		assertNull(evasion.next(null, choice(ASIDE, 0), null));
		evasion.shot();
		assertFalse(evasion.isHeldUp());
		assertEquals(ASIDE, evasion.next(null, choice(ASIDE, 0), null));
	}

	private static Choice choice(Step step, double loss) {
		return new Choice(step, Choice.NOBODY, false, new Outlook(0, 0, 0, loss, 0, 0, 0, 0), false);
	}
}
