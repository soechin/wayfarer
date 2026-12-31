package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoomNewsTest {
	private static final List<String> FULL = List.of("inventory_full hint=\"make room with drop, chest or place_block\"");

	private final RoomNews news = new RoomNews();

	private List<String> takeWith(int free) {
		news.see(free);
		return news.take();
	}

	@Test
	void theLastEmptySlotIsToldOnce() {
		assertEquals(List.of(), takeWith(2));
		assertEquals(List.of(), takeWith(1));
		assertEquals(FULL, takeWith(0));
		assertEquals(List.of(), takeWith(0));
	}

	@Test
	void itIsToldAgainAfterThereHasBeenRoom() {
		takeWith(1);
		takeWith(0);
		news.see(1);
		assertEquals(FULL, takeWith(0));
	}

	@Test
	void whatHasPassedByThenIsNotTold() {
		takeWith(1);
		news.see(0);
		assertEquals(List.of(), takeWith(1));
	}

	@Test
	void anInventoryThatWasFullFromTheStartIsNoNews() {
		assertEquals(List.of(), news.take());
		assertEquals(List.of(), takeWith(0));
	}

	@Test
	void anotherWorldBeginsAnew() {
		takeWith(1);
		news.see(0);
		news.forget();
		assertEquals(List.of(), news.take());
		assertEquals(List.of(), takeWith(0));
	}
}
