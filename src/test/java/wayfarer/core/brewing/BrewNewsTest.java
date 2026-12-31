package wayfarer.core.brewing;

import org.junit.jupiter.api.Test;
import wayfarer.core.brewing.BrewNews.Look;
import wayfarer.core.observe.BlockPlace;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BrewNewsTest {
	private static final BlockPlace HERE = new BlockPlace("overworld", 1, 64, -3);
	private static final Stand EMPTY = new Stand(List.of(), null, 0, 19, 0, 0);
	/** Done in 400 ticks. */
	private static final Stand WATER = new Stand(List.of("potion[water]", "potion[water]"), "nether_wart", 1, 19, 0, 400);
	private static final String DONE = "brew_done pos=1,64,-3 made=potion[awkward]:2";
	private static final String STOPPED = "brew_stopped pos=1,64,-3 brewing=potion[water]:2 ingredient=nether_wart reason=";

	private final BrewNews news = new BrewNews();
	private long now;

	/** The player closes a brewing stand, and it is some game time later. */
	private void close(Stand stand) {
		news.see(now, _ -> Look.FAR);
		news.closed(HERE, stand, true);
	}

	private void pass(int ticks, Look look) {
		now += ticks;
		news.see(now, _ -> look);
	}

	@Test
	void whenThePlayerHearsItThatIsToldOnce() {
		close(WATER);
		pass(405, Look.NEAR);
		assertEquals(List.of(), news.take());
		news.heard(HERE);
		news.heard(HERE);
		assertEquals(List.of(DONE), news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void aBrewingStandThatIsNotHeardInTimeHasStopped() {
		close(WATER);
		pass(499, Look.NEAR);
		assertEquals(List.of(), news.take());
		pass(1, Look.NEAR);
		assertEquals(List.of(STOPPED + "taken hint=\"call brew at pos= with only the position to get the rest\""), news.take());
		news.heard(HERE);
		assertEquals(List.of(), news.take());
	}

	@Test
	void whereItIsNotHeardItIsReckoned() {
		close(WATER);
		pass(399, Look.UNHEARD);
		assertEquals(List.of(), news.take());
		pass(1, Look.UNHEARD);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void whenThePlayerMayHaveMissedItItIsReckonedToo() {
		close(WATER);
		pass(10, Look.UNHEARD);
		pass(389, Look.NEAR);
		assertEquals(List.of(), news.take());
		pass(1, Look.NEAR);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void farAwayItStandsStill() {
		close(WATER);
		pass(100, Look.NEAR);
		pass(9999, Look.FAR);
		pass(299, Look.NEAR);
		assertEquals(List.of(), news.take());
		pass(1, Look.NEAR);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void aBrewingStandThatIsGoneHasStopped() {
		close(WATER);
		pass(100, Look.NEAR);
		pass(20, Look.GONE);
		assertEquals(List.of(), news.take());
		pass(1, Look.GONE);
		assertEquals(List.of(STOPPED + "gone hint=\"go to pos= with goto, then call get_surroundings to see whether what was in it lies there\""), news.take());
	}

	@Test
	void oneThatTheServerPutsBackIsNotGone() {
		close(WATER);
		pass(20, Look.GONE);
		pass(1, Look.NEAR);
		pass(20, Look.GONE);
		news.heard(HERE);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void usingItAgainReplacesWhatThereWasToTell() {
		close(WATER);
		news.heard(HERE);
		close(EMPTY);
		assertEquals(List.of(), news.take());
		pass(200, Look.NEAR);
		assertEquals(List.of(), news.take(), "an empty one does not brew");

		close(WATER);
		pass(300, Look.UNHEARD);
		close(new Stand(List.of("potion[awkward]"), "sugar", 1, 18, 0, 400));
		pass(399, Look.UNHEARD);
		assertEquals(List.of(), news.take());
		pass(1, Look.UNHEARD);
		assertEquals(List.of("brew_done pos=1,64,-3 made=potion[swiftness]:1"), news.take());
	}

	@Test
	void whatTheAiWasNotToldStaysToBeTold() {
		close(WATER);
		news.heard(HERE);
		news.closed(HERE, EMPTY, false);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void aBrewingStandThatWasBusyIsFollowedToo() {
		news.closed(HERE, WATER, false);
		news.heard(HERE);
		assertEquals(List.of(DONE), news.take());
	}

	@Test
	void eachBrewingStandHasItsOwnNews() {
		BlockPlace there = new BlockPlace("overworld", 5, 64, -3);
		close(WATER);
		news.closed(there, WATER, true);
		news.heard(there);
		assertEquals(List.of("brew_done pos=5,64,-3 made=potion[awkward]:2"), news.take());
		pass(500, Look.NEAR);
		assertEquals(List.of(STOPPED + "taken hint=\"call brew at pos= with only the position to get the rest\""), news.take());
	}

	@Test
	void anotherWorldBeginsWithoutNews() {
		BlockPlace there = new BlockPlace("overworld", 5, 64, -3);
		close(WATER);
		news.closed(there, WATER, true);
		news.heard(there);
		news.forget();
		pass(500, Look.NEAR);
		assertEquals(List.of(), news.take());
	}
}
