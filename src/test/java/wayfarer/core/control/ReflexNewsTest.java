package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReflexNewsTest {
	private static final String KILLED = "attacked by=zombie killed=zombie with=none health=20";

	/** Milliseconds: longer than any of these tests waits. */
	private static final long LONG = 60_000;
	/** Milliseconds: enough to see that something waits. */
	private static final long SHORT = 50;
	/** Seconds: far more than another thread needs to go on. */
	private static final long SOON = 10;

	private final ReflexNews news = new ReflexNews();

	@Test
	void withoutAnAttackNothingIsToldOrRefused() {
		assertFalse(news.goesOn());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	@Test
	void duringAFightNoActionStarts() {
		news.begin(Reaction.fight("zombie,spider"));
		assertTrue(news.goesOn());
		assertEquals("ERR ATTACKED | you are fighting off zombie,spider | hint=call get_status until it no longer says fighting=true, then call get_surroundings and go on",
			news.refusal().text());
	}

	@Test
	void aFightThatGoesOnIsToldEachTime() {
		news.begin(Reaction.fight("zombie"));
		assertEquals(List.of("attacked by=zombie fighting=true"), news.take());
		assertEquals(List.of("attacked by=zombie fighting=true"), news.take());
	}

	@Test
	void afterAFightNoActionStartsUntilTheAiHasBeenTold() {
		news.begin(Reaction.fight("zombie"));
		news.take();
		news.over(KILLED);
		assertFalse(news.goesOn());
		assertEquals("ERR ATTACKED | you have been attacked by zombie | hint=call get_status to see how it went, then go on", news.refusal().text());
		assertEquals(List.of(KILLED), news.take());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	@Test
	void aSecondFightIsToldWithTheFirst() {
		news.begin(Reaction.fight("zombie"));
		news.over(KILLED);
		news.begin(Reaction.fight("spider"));
		assertEquals(List.of(KILLED, "attacked by=spider fighting=true"), news.take());
	}

	@Test
	void theWayOutOfLavaIsToldInTheSameWay() {
		news.begin(Reaction.fight("zombie"));
		news.over(KILLED);
		news.begin(Reaction.escape());
		assertEquals("ERR IN_LAVA | you are getting out of lava | hint=call get_status until it says that you are out, then call get_surroundings and go on", news.refusal().text());
		assertEquals(List.of(KILLED, "in_lava escaping=true"), news.take());
		news.over("in_lava out=true");
		assertEquals("ERR IN_LAVA | you have been in lava | hint=call get_status to see how it went, then go on", news.refusal().text());
	}

	@Test
	void theWayOutOfDragonsBreathIsToldAsAnAttack() {
		String out = "attacked by=ender_dragon with=dragon_breath out=true";
		news.begin(Reaction.leaveBreath());
		assertEquals("ERR ATTACKED | you are getting out of the breath of the ender_dragon | hint=call get_status until it no longer says fighting=true, then call get_surroundings"
			+ " and go on", news.refusal().text());
		assertEquals(List.of("attacked by=ender_dragon with=dragon_breath escaping=true"), news.take());
		news.over(out);
		assertEquals("ERR ATTACKED | you have been in the breath of the ender_dragon | hint=call get_status to see how it went, then go on", news.refusal().text());
		assertEquals(List.of(out), news.take());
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
		news.begin(Reaction.fight("zombie"));
		CompletableFuture<Boolean> waiting = waits(LONG, new CompletableFuture<>());
		assertThrows(TimeoutException.class, () -> waiting.get(SHORT, TimeUnit.MILLISECONDS));
		news.over(KILLED);
		assertTrue(waiting.get(SOON, TimeUnit.SECONDS));
		assertEquals(List.of(KILLED), news.take());
	}

	@Test
	void whoeverWaitsGoesOnAfterTheLongestTime() throws Exception {
		news.begin(Reaction.fight("zombie"));
		assertTrue(waits(SHORT, new CompletableFuture<>()).get(SOON, TimeUnit.SECONDS));
		assertTrue(news.goesOn());
	}

	@Test
	void whoeverWaitsGoesOnWhenTheCallIsCancelledOrTheWorldIsLeft() throws Exception {
		news.begin(Reaction.fight("zombie"));
		CompletableFuture<Void> cancelled = new CompletableFuture<>();
		CompletableFuture<Boolean> waiting = waits(LONG, cancelled);
		cancelled.complete(null);
		assertTrue(waiting.get(SOON, TimeUnit.SECONDS));
		CompletableFuture<Boolean> other = waits(LONG, new CompletableFuture<>());
		news.forget();
		assertTrue(other.get(SOON, TimeUnit.SECONDS));
	}

	/** The way out of the lava begins before the fight that it ends is over. */
	@Test
	void lavaDuringAFightKeepsTheAiWaitingUntilThePlayerIsOut() throws Exception {
		String fought = "attacked by=zombie stopped=in_lava";
		news.begin(Reaction.fight("zombie"));
		CompletableFuture<Boolean> waiting = waits(LONG, new CompletableFuture<>());
		assertThrows(TimeoutException.class, () -> waiting.get(SHORT, TimeUnit.MILLISECONDS));
		news.begin(Reaction.escape());
		news.over(fought);
		assertTrue(news.goesOn());
		assertEquals(List.of(fought, "in_lava escaping=true"), news.take());
		assertEquals("ERR IN_LAVA | you are getting out of lava | hint=call get_status until it says that you are out, then call get_surroundings and go on", news.refusal().text());
		assertThrows(TimeoutException.class, () -> waiting.get(SHORT, TimeUnit.MILLISECONDS));
		news.over("in_lava out=true");
		assertTrue(waiting.get(SOON, TimeUnit.SECONDS));
		assertFalse(news.goesOn());
		assertEquals("ERR IN_LAVA | you have been in lava | hint=call get_status to see how it went, then go on", news.refusal().text());
		assertEquals(List.of("in_lava out=true"), news.take());
		assertNull(news.refusal());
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
		news.begin(Reaction.fight("zombie"));
		news.over(KILLED);
		news.begin(Reaction.fight("spider"));
		news.forget();
		assertFalse(news.goesOn());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}
}
