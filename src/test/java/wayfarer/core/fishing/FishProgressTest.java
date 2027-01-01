package wayfarer.core.fishing;

import org.junit.jupiter.api.Test;
import wayfarer.core.fishing.FishRules.Choice;
import wayfarer.core.items.ArrivalProgress;
import wayfarer.core.items.Stack;
import wayfarer.core.observe.ItemList.Item;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FishProgressTest {
	private static final Choice ROD = new Choice(0, null);
	private static final Choice NONE = FishRules.rod(List.<Stack>of(), 0);

	private final FishProgress progress = new FishProgress(2);
	private final Catches catches = new Catches();

	@Test
	void goesOnUntilThereAreEnough() {
		assertNull(end(1, ROD));
		catchOne();
		assertNull(end(1, ROD));
		catchOne();
		assertEquals("OK caught=2 uses=62\n- cod n=2", end(1, ROD).text());
	}

	@Test
	void enoughIsNotStoppedByAnythingElse() {
		catchOne();
		catchOne();
		pass(FishProgress.LAST_CAST);
		assertEquals("OK caught=2 uses=62\n- cod n=2", end(0, NONE).text());
	}

	@Test
	void castsNoMoreWhenTheTimeIsNearlyUp() {
		pass(FishProgress.LAST_CAST - 1);
		assertNull(end(1, ROD));
		progress.tick();
		assertEquals("OK caught=0 uses=62 stopped=time_up hint=\"call fish again to go on\"", end(1, ROD).text());
	}

	@Test
	void withoutRoomItDoesNotBegin() {
		assertEquals("ERR NOT_CAUGHT | there is no room for a catch in the inventory | hint=make room with drop, then call it again", end(0, ROD).text());
	}

	@Test
	void norGoOn() {
		catchOne();
		assertEquals("OK caught=1 uses=62 stopped=inventory_full hint=\"make room with drop, then call it again\"\n- cod", end(0, ROD).text());
	}

	@Test
	void withoutARodItDoesNotBegin() {
		assertEquals(NONE.answer(), end(1, NONE));
	}

	@Test
	void norGoOnWithoutOne() {
		catchOne();
		assertEquals("OK caught=1 uses=62 stopped=no_rod hint=\"craft one from 3 stick and 2 string, then call fish again\"\n- cod", end(1, NONE).text());
	}

	@Test
	void theLineComesInWhileThereIsTimeToAnswer() {
		pass(FishProgress.BRING_IN - 1);
		assertFalse(progress.late());
		progress.tick();
		assertTrue(progress.late());
	}

	@Test
	void theLongestCourseEndsWithinTheMostTicks() {
		assertEquals(FishProgress.BRING_IN, FishProgress.LAST_CAST + CastProgress.CAST_TICKS);
		assertEquals(FishProgress.MAX_TICKS, FishProgress.BRING_IN + CastProgress.REEL_TICKS + ArrivalProgress.MAX_TICKS);
	}

	private void catchOne() {
		catches.items().carried(new Item("cod", 1, null));
	}

	private void pass(int ticks) {
		for (int i = 0; i < ticks; i++) progress.tick();
	}

	private ToolResult end(int free, Choice rod) {
		return progress.end(catches, free, rod, 62);
	}

	@Test
	void whenSomethingHasHappenedTheLineComesInAndIsNotCastAgain() {
		progress.windUp();
		assertTrue(progress.late());
		assertEquals("OK caught=0 uses=62 stopped=event hint=\"decide first what to do about what has happened; to go on, call fish again\"", end(1, ROD).text());
	}
}
