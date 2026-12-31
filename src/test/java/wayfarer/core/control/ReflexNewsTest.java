package wayfarer.core.control;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ErrorCode;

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

	private long now;
	private final ReflexNews news = new ReflexNews(() -> now);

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
		assertEquals("ERR ATTACKED | you are fighting off zombie,spider | hint=call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on",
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
		think();
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	/** The AI has sent several calls together, and the first of them has told it how the fight went. */
	@Test
	void whatWasSentBeforeTheAiKnewStartsNoAction() {
		news.callBegins();
		news.begin(Reaction.fight("zombie"));
		news.over(KILLED);
		news.take();
		news.callEnds();
		for (int i = 0; i < 3; i++) {
			news.callBegins();
			assertEquals("ERR ATTACKED | you have been attacked by zombie, and this call was sent before you knew how that went"
				+ " | hint=read the events in the replies before this one, decide what to do now, and call again what you still need", news.refusal().text());
			news.callEnds();
		}
		think();
		assertNull(news.refusal());
	}

	@Test
	void anAiThatIsAlwaysFastIsNotRefusedForever() {
		news.begin(Reaction.fight("zombie"));
		news.over(KILLED);
		news.take();
		now += ReflexNews.LONGEST_MS - 1;
		assertEquals(ErrorCode.ATTACKED, news.refusal().code());
		now++;
		assertNull(news.refusal());
	}

	@Test
	void whatIsSentAtOnceIsRefusedByTheRealClockToo() {
		ReflexNews real = new ReflexNews();
		real.begin(Reaction.fight("zombie"));
		real.over(KILLED);
		real.take();
		real.callBegins();
		assertEquals(ErrorCode.ATTACKED, real.refusal().code());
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
		assertEquals(List.of(KILLED, "in_lava escaping=true hint=\"call get_status until it no longer says escaping=true\""), news.take());
		news.over("in_lava out=true");
		assertEquals("ERR IN_LAVA | you have been in lava | hint=call get_status to see how it went, then go on", news.refusal().text());
	}

	@Test
	void theWayOutOfDragonsBreathIsToldAsAnAttack() {
		String out = "attacked by=ender_dragon with=dragon_breath out=true";
		news.begin(Reaction.leaveBreath());
		assertEquals("ERR ATTACKED | you are getting out of the breath of the ender_dragon | hint=call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings"
			+ " and go on", news.refusal().text());
		assertEquals(List.of("attacked by=ender_dragon with=dragon_breath escaping=true hint=\"call get_status until it no longer says escaping=true\""), news.take());
		news.over(out);
		assertEquals("ERR ATTACKED | you have been in the breath of the ender_dragon | hint=call get_status to see how it went, then go on", news.refusal().text());
		assertEquals(List.of(out), news.take());
	}

	@Test
	void whatIsNotFoughtDoesNotKeepTheAiFromGoingOn() {
		news.tell(Reaction.notFought("hoglin", "go away from it with goto"));
		assertNull(news.refusal());
		assertEquals(List.of("attacked by=hoglin fought=false hint=\"you do not fight this one now, and what you were doing went on; when it keeps hurting you, go"
			+ " away from it with goto\""), news.take());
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
		assertEquals(List.of(fought, "in_lava escaping=true hint=\"call get_status until it no longer says escaping=true\""), news.take());
		assertEquals("ERR IN_LAVA | you are getting out of lava | hint=call get_status until it says that you are out, then call get_surroundings and go on", news.refusal().text());
		assertThrows(TimeoutException.class, () -> waiting.get(SHORT, TimeUnit.MILLISECONDS));
		news.over("in_lava out=true");
		assertTrue(waiting.get(SOON, TimeUnit.SECONDS));
		assertFalse(news.goesOn());
		assertEquals("ERR IN_LAVA | you have been in lava | hint=call get_status to see how it went, then go on", news.refusal().text());
		assertEquals(List.of("in_lava out=true"), news.take());
		think();
		assertNull(news.refusal());
	}

	/** The next call comes after the AI has read the answers. */
	private void think() {
		now += Thinking.PAUSE_MS;
		news.callBegins();
		news.callEnds();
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
