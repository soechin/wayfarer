package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.ArrivalProgress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BarterProgressTest {
	private final BarterProgress progress = new BarterProgress(2);
	private final Barters barters = new Barters();

	@Test
	void goesOnUntilThereAreEnough() {
		assertNull(progress.end(barters, 5));
		barters.give();
		assertNull(progress.end(barters, 4));
		barters.give();
		assertEquals("OK given=2 left=3 for_nothing=2", progress.end(barters, 3).text());
	}

	@Test
	void enoughIsNotStoppedByAnythingElse() {
		barters.give();
		barters.give();
		pass(BarterProgress.LAST_GIFT);
		assertEquals("OK given=2 left=0 for_nothing=2", progress.end(barters, 0).text());
	}

	@Test
	void givesNoMoreWhenTheTimeIsNearlyUp() {
		barters.give();
		pass(BarterProgress.LAST_GIFT - 1);
		assertNull(progress.end(barters, 5));
		progress.tick();
		assertEquals("OK given=1 left=5 for_nothing=1 stopped=time_up hint=\"call barter again to go on\"", progress.end(barters, 5).text());
	}

	@Test
	void withoutGoldItDoesNotBegin() {
		assertEquals("ERR NO_ITEM | you carry no gold_ingot | hint=smelt raw_gold, or craft it from 9 gold_nugget", progress.end(barters, 0).text());
	}

	@Test
	void norGoOn() {
		barters.give();
		assertEquals("OK given=1 left=0 for_nothing=1 stopped=no_gold hint=\"smelt raw_gold, or craft it from 9 gold_nugget, then call barter again\"", progress.end(barters, 0).text());
	}

	@Test
	void theLastOneIsAnsweredInTime() {
		assertEquals(BarterProgress.MAX_TICKS, BarterProgress.LAST_GIFT + GiftProgress.MAX_TICKS + ArrivalProgress.MAX_TICKS);
	}

	private void pass(int ticks) {
		for (int i = 0; i < ticks; i++) progress.tick();
	}

	@Test
	void whenSomethingHasHappenedItGivesNoMore() {
		barters.give();
		progress.windUp();
		assertEquals("OK given=1 left=5 for_nothing=1 stopped=event hint=\"decide first what to do about what has happened; to go on, call barter again\"",
			progress.end(barters, 5).text());
	}
}
