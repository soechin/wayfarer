package wayfarer.core.crafting;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.crafting.CraftProgress.Grid;
import wayfarer.core.crafting.CraftProgress.Laid;
import wayfarer.core.crafting.CraftProgress.State;
import wayfarer.core.crafting.CraftProgress.Taking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftProgressTest {
	/** The number of the menu's contents before the server answers, and after. */
	private static final int BEFORE = 7;
	private static final int AFTER = 8;
	/** One craft lies there, and there is room for what it makes. */
	private static final Laid ONE = new Laid(1, 1);
	/** One craft lies there, and there is no room for what it makes. */
	private static final Laid NO_ROOM_FOR_ONE = new Laid(1, 0);

	/** Two crafts of four each. */
	private final CraftProgress byHand = new CraftProgress(false, 4, 2);
	private final CraftProgress atTable = new CraftProgress(true, 4, 1);

	private static State nothing(CraftProgress progress) {
		return progress.tick(Grid.BUSY, false, Laid.NOTHING, Taking.WAITING, BEFORE, 0);
	}

	/** The grid can be used, and the recipe is not laid out. */
	private static State ready(CraftProgress progress) {
		return progress.tick(Grid.READY, false, Laid.NOTHING, Taking.WAITING, BEFORE, 0);
	}

	/** The recipe is laid out. */
	private static State result(CraftProgress progress, int carried) {
		return laid(progress, ONE, carried);
	}

	private static State laid(CraftProgress progress, Laid there, int carried) {
		return progress.tick(Grid.READY, false, there, Taking.WAITING, BEFORE, carried);
	}

	@Test
	void everyCraftIsLaidOutAndTakenOnce() {
		assertEquals(State.LAYING, ready(byHand));
		assertEquals(State.WAITING, ready(byHand));
		assertEquals(State.TAKING, result(byHand, 1));
		assertEquals(State.WAITING, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.WAITING, BEFORE, 5));
		assertEquals(State.LAYING, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER, 5));
		assertEquals(4, byHand.made());
		assertEquals(State.TAKING, result(byHand, 5));
		assertEquals(State.DONE, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER, 9));
		assertEquals(byHand.wanted(), byHand.made());
	}

	@Test
	void withoutRoomForOneAsManyAsPossibleAreLaidOutAndTakenAtOnce() {
		CraftProgress three = new CraftProgress(false, 4, 3);
		ready(three);
		assertEquals(State.LAYING_ALL, laid(three, NO_ROOM_FOR_ONE, 1));
		assertEquals(State.WAITING, laid(three, NO_ROOM_FOR_ONE, 1));
		assertEquals(3, three.left());
		assertEquals(State.TAKING, laid(three, new Laid(16, 2), 1));
		assertEquals(2, three.batch());
		assertEquals(8, three.unconfirmed());
		assertEquals(State.WAITING, three.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER, 5));
		assertEquals(State.LAYING, three.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER, 9));
		assertEquals(8, three.made());
		assertEquals(1, three.left());
		assertEquals(State.LAYING_ALL, laid(three, NO_ROOM_FOR_ONE, 9));
	}

	@Test
	void withoutRoomForAnyOfThemItEnds() {
		ready(byHand);
		laid(byHand, NO_ROOM_FOR_ONE, 0);
		assertEquals(State.FULL, laid(byHand, new Laid(2, 0), 0));
		assertEquals(0, byHand.made());
		assertEquals(0, byHand.unconfirmed());
	}

	@Test
	void whereNoSecondOneComesThereAreNoMaterialsForIt() {
		ready(byHand);
		laid(byHand, NO_ROOM_FOR_ONE, 0);
		for (int i = 0; i < WaitLimits.REACTION; i++) assertEquals(State.WAITING, laid(byHand, NO_ROOM_FOR_ONE, 0));
		assertEquals(State.FULL, laid(byHand, NO_ROOM_FOR_ONE, 0));
	}

	@Test
	void aCraftingTableIsOpenedFirst() {
		assertEquals(State.OPENING, nothing(atTable));
		assertEquals(State.WAITING, atTable.tick(Grid.BUSY, true, Laid.NOTHING, Taking.WAITING, BEFORE, 0));
		assertEquals(State.LAYING, atTable.tick(Grid.READY, true, Laid.NOTHING, Taking.WAITING, BEFORE, 0));
	}

	@Test
	void aGridThatCannotBeUsedEndsIt() {
		assertEquals(State.OPENING, nothing(byHand));
		ready(byHand);
		result(byHand, 0);
		for (int i = 1; i < WaitLimits.BLOCKED; i++) assertEquals(State.OPENING, byHand.tick(Grid.BUSY, false, Laid.NOTHING, Taking.DONE, AFTER, 4));
		assertEquals(State.BLOCKED, byHand.tick(Grid.BUSY, false, Laid.NOTHING, Taking.DONE, AFTER, 4));
	}

	@Test
	void aScreenOfThePlayerHoldsUpOnlyTheNextCraft() {
		ready(byHand);
		assertEquals(State.TAKING, byHand.tick(Grid.BUSY, false, ONE, Taking.WAITING, BEFORE, 0));
		assertEquals(State.OPENING, byHand.tick(Grid.BUSY, false, Laid.NOTHING, Taking.DONE, AFTER, 4));
		assertEquals(State.OPENING, byHand.tick(Grid.GONE, false, Laid.NOTHING, Taking.DONE, AFTER, 4));
		assertEquals(State.LAYING, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER, 4));
	}

	@Test
	void aClosedCraftingTableEndsIt() {
		ready(atTable);
		assertEquals(State.CLOSED, atTable.tick(Grid.GONE, true, Laid.NOTHING, Taking.WAITING, BEFORE, 0));
	}

	@Test
	void aCraftingTableThatClosesBeforeTheRecipeIsLaidOutEndsIt() {
		nothing(atTable);
		assertEquals(State.CLOSED, atTable.tick(Grid.GONE, true, Laid.NOTHING, Taking.WAITING, BEFORE, 0));
	}

	@Test
	void anotherContainerEndsTheCraftThatHasBegun() {
		ready(byHand);
		assertEquals(State.CLOSED, byHand.tick(Grid.GONE, false, Laid.NOTHING, Taking.WAITING, BEFORE, 0));
	}

	@Test
	void whatWasTakenBeforeTheCraftingTableClosedCounts() {
		ready(atTable);
		result(atTable, 0);
		assertEquals(State.DONE, atTable.tick(Grid.GONE, true, Laid.NOTHING, Taking.DONE, BEFORE, 4));
	}

	@Test
	void whatIsNotThereWhenTheCraftingTableClosesDoesNotCount() {
		ready(atTable);
		result(atTable, 5);
		assertEquals(State.CLOSED, atTable.tick(Grid.GONE, true, Laid.NOTHING, Taking.DONE, BEFORE, 5));
		assertEquals(0, atTable.made());
	}

	@Test
	void whatIsStillPutAwayIsWaitedFor() {
		ready(byHand);
		result(byHand, 1);
		assertEquals(State.WAITING, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.WAITING, AFTER, 5));
		assertEquals(State.LAYING, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER + 1, 5));
	}

	@Test
	void whatHasNoRoomAnyMoreIsMadeAndEndsIt() {
		ready(byHand);
		result(byHand, 1);
		assertEquals(State.NO_ROOM, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.STUCK, AFTER, 3));
		assertEquals(4, byHand.made());
		assertEquals(0, byHand.unconfirmed());
	}

	@Test
	void whatHasNoRoomAnyMoreIsToldAlsoWhenTheCraftingTableCloses() {
		ready(atTable);
		result(atTable, 0);
		assertEquals(State.NO_ROOM, atTable.tick(Grid.GONE, true, Laid.NOTHING, Taking.STUCK, AFTER, 3));
		assertEquals(4, atTable.made());
	}

	@Test
	void whatTheServerHasNotToldMayBeMade() {
		ready(atTable);
		assertEquals(0, atTable.unconfirmed());
		result(atTable, 0);
		assertEquals(State.CLOSED, atTable.tick(Grid.GONE, true, Laid.NOTHING, Taking.WAITING, BEFORE, 0));
		assertEquals(0, atTable.made());
		assertEquals(4, atTable.unconfirmed());
	}

	@Test
	void whatTheServerTakesBackIsNotMade() {
		ready(byHand);
		result(byHand, 5);
		State state;
		do {
			state = byHand.tick(Grid.READY, false, ONE, Taking.DONE, AFTER, 5);
		} while (state == State.WAITING);
		assertEquals(State.TAKEN_BACK, state);
		assertEquals(0, byHand.made());
	}

	@Test
	void anAnswerToSomethingElseIsWaitedOut() {
		ready(byHand);
		result(byHand, 5);
		assertEquals(State.WAITING, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER, 6));
		assertEquals(State.LAYING, byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER + 1, 10));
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
		assertTrue(waited > WaitLimits.UNCONFIRMED + 2 * WaitLimits.SECOND);
	}

	@Test
	void aCraftingTableThatDoesNotOpenEndsIt() {
		assertEquals(State.OPENING, nothing(atTable));
		State state;
		do {
			state = atTable.tick(Grid.BUSY, true, Laid.NOTHING, Taking.WAITING, BEFORE, 0);
		} while (state == State.WAITING);
		assertEquals(State.UNCONFIRMED, state);
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		int ticks = 0;
		for (; ticks < WaitLimits.BLOCKED; ticks++) nothing(byHand);
		ready(byHand);
		laid(byHand, NO_ROOM_FOR_ONE, 0);
		laid(byHand, new Laid(2, 1), 0);
		byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.DONE, AFTER, 4);
		laid(byHand, NO_ROOM_FOR_ONE, 4);
		laid(byHand, new Laid(2, 1), 4);
		ticks += 6;
		State state;
		do {
			state = byHand.tick(Grid.READY, false, Laid.NOTHING, Taking.WAITING, BEFORE, 4);
			ticks++;
		} while (state == State.WAITING);
		assertEquals(State.UNCONFIRMED, state);
		assertEquals(byHand.maxTicks(), ticks);
	}
}
