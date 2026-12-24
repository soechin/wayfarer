package wayfarer.core.notes;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotesNewsTest {
	private static final List<String> THREE = List.of("notes n=3");

	private final NotesNews news = new NotesNews();

	private void enterWith(int notes) {
		news.enter(() -> OptionalInt.of(notes));
	}

	@Test
	void theNotesOfAWorldAreToldOnce() {
		enterWith(3);
		assertEquals(THREE, news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void aWorldWithoutNotesIsNoNews() {
		enterWith(0);
		assertEquals(List.of(), news.take());
	}

	@Test
	void notesThatCannotBeReadAreTold() {
		news.enter(OptionalInt::empty);
		assertEquals(List.of("notes unreadable=true"), news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void whatTheAiHasReadIsNotTold() {
		enterWith(3);
		news.told();
		assertEquals(List.of(), news.take());
	}

	@Test
	void anAiThatConnectsLaterIsToldToo() {
		enterWith(3);
		news.told();
		news.connected();
		assertEquals(THREE, news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void outsideAWorldNothingIsTold() {
		assertFalse(news.inWorld());
		assertEquals(List.of(), news.take());
		enterWith(3);
		assertTrue(news.inWorld());
		news.forget();
		assertFalse(news.inWorld());
		assertEquals(List.of(), news.take());
	}

	@Test
	void eachWorldIsToldByItself() {
		enterWith(3);
		news.take();
		news.forget();
		news.take();
		enterWith(3);
		assertEquals(THREE, news.take());
	}

	@Test
	void theGameDoesNotWaitWhileTheNotesAreCounted() {
		news.enter(() -> {
			assertTrue(CompletableFuture.supplyAsync(news::inWorld).orTimeout(5, TimeUnit.SECONDS).join());
			return OptionalInt.of(3);
		});
		assertEquals(THREE, news.take());
	}
}
