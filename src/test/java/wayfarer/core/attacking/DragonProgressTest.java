package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.DragonProgress.Dragon;
import wayfarer.core.attacking.DragonProgress.Next;
import wayfarer.core.control.WaitLimits;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DragonProgressTest {
	private final DragonProgress progress = new DragonProgress();

	private void pass(int ticks, Dragon dragon) {
		for (int i = 0; i < ticks; i++) progress.tick(dragon, false, false);
	}

	@Test
	void theyWaitUntilItSitsAndHitItThen() {
		assertEquals(Next.WAIT, progress.tick(Dragon.FLIES, false, false));
		assertEquals(Next.WAIT, progress.tick(Dragon.LANDS, false, false));
		assertEquals(Next.HIT, progress.tick(Dragon.SITS, false, false));
	}

	@Test
	void withTooLittleHealthTheyGoAwayWhateverItDoesAndStopThere() {
		for (Dragon dragon : new Dragon[]{Dragon.LANDS, Dragon.SITS, Dragon.FLIES, Dragon.GONE}) {
			assertEquals(Next.LEAVE, progress.tick(dragon, true, false));
			assertEquals(Next.WEAK, progress.tick(dragon, true, true));
		}
	}

	@Test
	void whenTheyHaveHealedOnTheWayTheyGoOn() {
		assertEquals(Next.LEAVE, progress.tick(Dragon.SITS, true, false));
		assertEquals(Next.HIT, progress.tick(Dragon.SITS, false, false));
	}

	@Test
	void afterAWhileTheyGoAwayOnceItFliesAndStopThere() {
		pass(DragonProgress.ENOUGH - 1, Dragon.FLIES);
		assertEquals(Next.WAIT, progress.tick(Dragon.FLIES, false, false));
		assertEquals(Next.WAIT, progress.tick(Dragon.LANDS, false, false));
		assertEquals(Next.HIT, progress.tick(Dragon.SITS, false, false));
		assertEquals(Next.LEAVE, progress.tick(Dragon.FLIES, false, false));
		assertEquals(Next.ENOUGH, progress.tick(Dragon.FLIES, false, true));
	}

	@Test
	void noCallTakesLongerThanTheAiWaits() {
		pass(WaitLimits.LONGEST_CALL - 1, Dragon.SITS);
		assertEquals(Next.ENOUGH, progress.tick(Dragon.SITS, false, false));
		assertEquals(Next.WEAK, progress.tick(Dragon.SITS, true, false));
	}

	@Test
	void whatTheyNeedToGetOutOfItsWayCountsToo() {
		pass(WaitLimits.LONGEST_CALL - 10, Dragon.FLIES);
		for (int i = 0; i < 9; i++) progress.waited();
		assertEquals(Next.ENOUGH, progress.tick(Dragon.FLIES, false, false));
	}

	@Test
	void whenItIsDeadTheyWaitForTheWayBack() {
		assertEquals(Next.WAIT, progress.tick(Dragon.DIES, true, false), "it still hurts them");
		assertEquals(Next.WATCH, progress.tick(Dragon.DEAD, true, false));
		assertEquals(Next.WATCH, progress.tick(Dragon.DEAD, false, false));
		pass(DragonProgress.OPENING, Dragon.GONE);
		assertEquals(Next.WON, progress.tick(Dragon.GONE, false, false));
	}

	@Test
	void theyDoNotWaitForTheWayBackLongerThanTheAiWaits() {
		pass(WaitLimits.LONGEST_CALL - 1, Dragon.SITS);
		assertEquals(Next.WON, progress.tick(Dragon.DIES, false, false));
	}

	@Test
	void oneThatIsGoneForAMomentComesBack() {
		pass(DragonProgress.COMING, Dragon.GONE);
		assertEquals(Next.WAIT, progress.tick(Dragon.FLIES, false, false));
		pass(DragonProgress.COMING, Dragon.GONE);
		assertEquals(Next.LOST, progress.tick(Dragon.GONE, false, false));
	}
}
