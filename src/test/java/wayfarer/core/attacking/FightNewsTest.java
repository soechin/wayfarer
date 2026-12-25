package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FightNewsTest {
	private static final String KILLED = "attacked by=zombie killed=zombie with=none health=20";

	/** Milliseconds: longer than any of these tests waits. */
	private static final long LONG = 60_000;
	/** Milliseconds: enough to see that something waits. */
	private static final long SHORT = 50;
	/** Seconds: far more than another thread needs to go on. */
	private static final long SOON = 10;

	private final FightNews news = new FightNews();

	@Test
	void withoutAnAttackNothingIsToldOrRefused() {
		assertNull(news.fighting());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	@Test
	void duringAFightNoActionStarts() {
		news.begin("zombie,spider");
		assertEquals("zombie,spider", news.fighting());
		assertEquals("ERR ATTACKED | you are fighting off zombie,spider | hint=call get_status until the fight is over, then look around and go on",
			news.refusal().text());
	}

	@Test
	void aFightThatGoesOnIsToldEachTime() {
		news.begin("zombie");
		assertEquals(List.of("attacked by=zombie fighting=true"), news.take());
		assertEquals(List.of("attacked by=zombie fighting=true"), news.take());
	}

	@Test
	void afterAFightNoActionStartsUntilTheAiHasBeenTold() {
		news.begin("zombie");
		news.take();
		news.over(KILLED);
		assertNull(news.fighting());
		assertEquals("ERR ATTACKED | you have been attacked by zombie | hint=call get_status to see how it went, then go on", news.refusal().text());
		assertEquals(List.of(KILLED), news.take());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	@Test
	void aSecondFightIsToldWithTheFirst() {
		news.begin("zombie");
		news.over(KILLED);
		news.begin("spider");
		assertEquals(List.of(KILLED, "attacked by=spider fighting=true"), news.take());
	}

	@Test
	void whatIsNotFoughtDoesNotKeepTheAiFromGoingOn() {
		news.tell("attacked by=hoglin fought=false cost=33");
		assertNull(news.refusal());
		assertEquals(List.of("attacked by=hoglin fought=false cost=33"), news.take());
	}

	@Test
	void withoutAFightNobodyWaits() throws Exception {
		assertTrue(waits(LONG, new CompletableFuture<>()).get(SOON, TimeUnit.SECONDS));
	}

	@Test
	void whoeverWaitsGoesOnWhenTheFightIsOver() throws Exception {
		news.begin("zombie");
		CompletableFuture<Boolean> waiting = waits(LONG, new CompletableFuture<>());
		assertThrows(TimeoutException.class, () -> waiting.get(SHORT, TimeUnit.MILLISECONDS));
		news.over(KILLED);
		assertTrue(waiting.get(SOON, TimeUnit.SECONDS));
		assertEquals(List.of(KILLED), news.take());
	}

	@Test
	void whoeverWaitsGoesOnAfterTheLongestTime() throws Exception {
		news.begin("zombie");
		assertTrue(waits(SHORT, new CompletableFuture<>()).get(SOON, TimeUnit.SECONDS));
		assertEquals("zombie", news.fighting());
	}

	@Test
	void whoeverWaitsGoesOnWhenTheCallIsCancelledOrTheWorldIsLeft() throws Exception {
		news.begin("zombie");
		CompletableFuture<Void> cancelled = new CompletableFuture<>();
		CompletableFuture<Boolean> waiting = waits(LONG, cancelled);
		cancelled.complete(null);
		assertTrue(waiting.get(SOON, TimeUnit.SECONDS));
		CompletableFuture<Boolean> other = waits(LONG, new CompletableFuture<>());
		news.forget();
		assertTrue(other.get(SOON, TimeUnit.SECONDS));
	}

	/** Waits on another thread, as a call does; true when it is over. */
	private CompletableFuture<Boolean> waits(long most, CompletableFuture<Void> cancelled) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				news.awaitEnd(most, cancelled);
				return true;
			} catch (InterruptedException | ExecutionException e) {
				throw new AssertionError(e);
			}
		});
	}

	@Test
	void anotherWorldBeginsAnew() {
		news.begin("zombie");
		news.over(KILLED);
		news.begin("spider");
		news.forget();
		assertNull(news.fighting());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}
}
