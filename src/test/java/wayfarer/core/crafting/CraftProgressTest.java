package wayfarer.core.crafting;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.crafting.CraftProgress.State;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftProgressTest {
	/** The number of the menu's contents before the server answers, and after. */
	private static final int BEFORE = 7;
	private static final int AFTER = 8;

	/** Two crafts of four each. */
	private final CraftProgress byHand = new CraftProgress(false, 4, 2);
	private final CraftProgress atTable = new CraftProgress(true, 4, 1);

	private static State nothing(CraftProgress progress) {
		return progress.tick(false, false, false, BEFORE, 0);
	}

	/** The grid can be used, and the recipe is not laid out. */
	private static State ready(CraftProgress progress) {
		return progress.tick(true, false, false, BEFORE, 0);
	}

	/** The recipe is laid out. */
	private static State result(CraftProgress progress, int carried) {
		return progress.tick(true, false, true, BEFORE, carried);
	}

	@Test
	void everyCraftIsLaidOutAndTakenOnce() {
		assertEquals(State.LAYING, ready(byHand));
		assertEquals(State.WAITING, ready(byHand));
		assertEquals(State.TAKING, result(byHand, 1));
		assertEquals(State.WAITING, byHand.tick(true, false, false, BEFORE, 5));
		assertEquals(State.LAYING, byHand.tick(true, false, false, AFTER, 5));
		assertEquals(4, byHand.made());
		assertEquals(State.TAKING, result(byHand, 5));
		assertEquals(State.DONE, byHand.tick(true, false, false, AFTER, 9));
		assertEquals(byHand.wanted(), byHand.made());
	}

	@Test
	void aCraftingTableIsOpenedFirst() {
		assertEquals(State.OPENING, nothing(atTable));
		assertEquals(State.WAITING, atTable.tick(false, true, false, BEFORE, 0));
		assertEquals(State.LAYING, atTable.tick(true, true, false, BEFORE, 0));
	}

	@Test
	void aGridThatCannotBeUsedEndsIt() {
		for (int i = 0; i < WaitLimits.BLOCKED; i++) assertEquals(State.OPENING, nothing(byHand));
		assertEquals(State.BLOCKED, nothing(byHand));
	}

	@Test
	void aScreenOfThePlayerHoldsUpOnlyTheNextCraft() {
		ready(byHand);
		assertEquals(State.TAKING, byHand.tick(false, false, true, BEFORE, 0));
		assertEquals(State.OPENING, byHand.tick(false, false, false, AFTER, 4));
		assertEquals(State.LAYING, byHand.tick(true, false, false, AFTER, 4));
	}

	@Test
	void aClosedCraftingTableEndsIt() {
		ready(atTable);
		assertEquals(State.CLOSED, atTable.tick(false, true, false, BEFORE, 0));
	}

	@Test
	void whatWasTakenBeforeTheCraftingTableClosedCounts() {
		ready(atTable);
		result(atTable, 0);
		assertEquals(State.DONE, atTable.tick(false, true, false, BEFORE, 4));
	}

	@Test
	void whatTheServerTakesBackIsNotMade() {
		ready(byHand);
		result(byHand, 1);
		assertEquals(State.TAKEN_BACK, byHand.tick(true, false, true, AFTER, 1));
		assertEquals(0, byHand.made());
	}

	@Test
	void aServerThatDoesNotAnswerEndsIt() {
		ready(byHand);
		State state;
		int waited = 0;
		do {
			state = ready(byHand);
			waited++;
		} while (state == State.WAITING);
		assertEquals(State.UNCONFIRMED, state);
		assertTrue(waited > WaitLimits.UNCONFIRMED);
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		for (; ticks < WaitLimits.BLOCKED; ticks++) nothing(byHand);
		ready(byHand);
		result(byHand, 0);
		byHand.tick(true, false, false, AFTER, 4);
		byHand.tick(true, false, true, AFTER, 4);
		ticks += 4;
		State state;
		do {
			state = byHand.tick(true, false, false, AFTER, 8);
			ticks++;
		} while (state == State.WAITING);
		assertEquals(State.UNCONFIRMED, state);
		assertEquals(byHand.maxTicks(), ticks);
	}
}
