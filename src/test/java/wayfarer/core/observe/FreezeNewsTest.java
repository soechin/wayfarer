package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FreezeNewsTest {
	private static final List<String> FROZEN = List.of("world_frozen stopped=\"water, crops, redstone, furnaces, mobs, dropped items, weather and the time of day\""
		+ " hint=\"go on with what only you do, such as walking, placing and breaking blocks; for the rest, ask the user to end it with /tick unfreeze\"");
	private static final List<String> GOES_ON = List.of("world_goes_on");

	private final FreezeNews news = new FreezeNews();

	private List<String> takeWhen(boolean frozen) {
		news.see(frozen);
		return news.take();
	}

	@Test
	void theBeginningAndTheEndAreToldOnce() {
		assertEquals(List.of(), takeWhen(false));
		assertEquals(FROZEN, takeWhen(true));
		assertEquals(List.of(), takeWhen(true));
		assertEquals(GOES_ON, takeWhen(false));
		assertEquals(List.of(), takeWhen(false));
	}

	@Test
	void whatHasPassedByThenIsNotTold() {
		news.see(true);
		assertEquals(List.of(), takeWhen(false));
	}

	@Test
	void anAiThatConnectsHearsOfItToo() {
		takeWhen(true);
		news.connected();
		assertEquals(FROZEN, takeWhen(true));
	}

	@Test
	void anotherWorldBeginsAnew() {
		takeWhen(true);
		news.forget();
		assertEquals(List.of(), news.take());
		assertEquals(FROZEN, takeWhen(true));
	}
}
