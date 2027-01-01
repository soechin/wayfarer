package wayfarer.core.others;

import org.junit.jupiter.api.Test;
import wayfarer.core.control.JustTold;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OthersNewsTest {
	private static final Matter BED = new Matter("player_to_bed sleeping=1 needed=2", "call sleep");
	private static final Matter HIT = new Matter("player_attacked name=Alex by=zombie", "call attack");
	private static final ToolResult UNDONE = ToolResult.error(ErrorCode.NOT_MINED, "could not mine any stone", "call mine again");
	/** Milliseconds: longer than an AI needs to think. */
	private static final long THOUGHT = 5_000;

	private long now;
	private final OthersNews news = new OthersNews(new JustTold<>(() -> now));

	@Test
	void withoutNewsNothingIsToldOrRefused() {
		assertFalse(news.isUntold());
		assertNull(news.refusal());
		assertSame(UNDONE, news.explain(UNDONE));
		assertEquals(List.of(), news.take());
	}

	@Test
	void aMatterIsToldOnce() {
		news.happens("bed", BED);
		assertTrue(news.isUntold());
		assertEquals(List.of("player_to_bed sleeping=1 needed=2 hint=\"call sleep\""), news.take());
		assertFalse(news.isUntold());
		assertEquals(List.of(), news.take());
	}

	@Test
	void callsFromBeforeTheAiKnewAreRefused() {
		news.callBegins();
		news.happens("bed", BED);
		news.take();
		news.callEnds();
		news.callBegins();
		assertEquals("ERR INTERRUPTED | this call was sent before you knew of this: player_to_bed sleeping=1 needed=2 | hint=" + JustTold.DECIDE_ANEW, news.refusal().text());
		news.callEnds();
		now += THOUGHT;
		news.callBegins();
		assertNull(news.refusal());
	}

	@Test
	void longWorkDoesNotBeginBeforeTheAiKnows() {
		news.happens("bed", BED);
		news.happens("Alex", HIT);
		assertEquals("ERR INTERRUPTED | before you begin with fishing, decide about this: player_to_bed sleeping=1 needed=2; player_attacked name=Alex by=zombie"
			+ " | hint=call sleep; call attack; otherwise call it again", news.notBegun("fishing").text());
		assertFalse(news.isUntold());
		assertEquals("player_to_bed sleeping=1 needed=2; player_attacked name=Alex by=zombie", news.refusal().reason().replaceFirst(".*knew of this: ", ""));
	}

	@Test
	void anErrorOfWorkThatHasWoundUpSaysWhy() {
		news.happens("bed", BED);
		news.endsWork();
		ToolResult ok = ToolResult.ok("OK mined=stone");
		assertSame(ok, news.explain(ok));
		assertTrue(news.isUntold());
		assertEquals("ERR NOT_MINED | could not mine any stone; player_to_bed sleeping=1 needed=2 | hint=call mine again", news.explain(UNDONE).text());
		assertFalse(news.isUntold());
	}

	@Test
	void whatIsOverIsToldOnlyWhenWorkHasEndedForIt() {
		news.happens("bed", BED);
		assertTrue(news.isOver("bed"), "the AI does not hear of it");
		assertEquals(List.of(), news.take());
		news.happens("bed", BED);
		news.endsWork();
		assertFalse(news.isOver("bed"), "it does");
		assertEquals(1, news.take().size());
		assertFalse(news.isOver("bed"), "it has");
		news.happens("bed", BED);
		news.isOver("bed");
		assertFalse(news.isUntold());
	}

	@Test
	void workThatEndsForSomethingElseNeedsNoExplanation() {
		news.happens("bed", BED);
		news.happens("Alex", HIT);
		news.endsWork();
		news.isOver("bed");
		assertTrue(news.isUntold());
		news.endsOtherwise();
		assertTrue(news.isUntold(), "the fight still goes on");
		news.isOver("Alex");
		assertFalse(news.isUntold());
		assertEquals(List.of(), news.take());
	}

	@Test
	void howItGoesOnIsToldOnlyAsLongAsTheAiDoesNotKnow() {
		news.goesOn("Alex", HIT);
		assertFalse(news.isUntold());
		news.happens("Alex", new Matter("player_attacked name=Alex by=spider", "call attack"));
		news.goesOn("Alex", HIT);
		assertEquals(List.of("player_attacked name=Alex by=zombie hint=\"call attack\""), news.take());
	}

	@Test
	void deathsAreOnlyTold() {
		news.died("Alex", "lava", null);
		news.died("Sam", "mob", "zombie");
		assertFalse(news.isUntold());
		assertEquals(List.of("player_died name=Alex of=lava", "player_died name=Sam of=mob killer=zombie"), news.take());
		assertNull(news.refusal());
		assertEquals(List.of(), news.take());
	}

	@Test
	void onlyTheLastDeathOfEachIsTold() {
		news.died("Alex", "lava", null);
		news.died("Sam", "mob", "zombie");
		for (int i = 0; i < 100; i++) news.died("Alex", "fall", null);
		assertEquals(List.of("player_died name=Sam of=mob killer=zombie", "player_died name=Alex of=fall"), news.take());
	}

	@Test
	void anAiThatConnectsHearsOnlyOfWhatStillGoesOn() {
		news.died("Alex", "lava", null);
		news.joined("Sam");
		news.left("Kim");
		news.happens("bed", BED);
		news.happens("Alex", HIT);
		news.endsWork();
		news.isOver("Alex");
		news.connected();
		assertEquals(List.of("player_to_bed sleeping=1 needed=2 hint=\"call sleep\""), news.take());
	}

	@Test
	void whoComesAndGoesIsOnlyToldUnlessItChangesBack() {
		news.joined("Alex");
		news.left("Sam");
		news.joined("Robin");
		news.left("Robin");
		news.left("Kim");
		news.joined("Kim");
		assertFalse(news.isUntold());
		assertEquals(List.of("player_joined name=Alex", "player_left name=Sam"), news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void inAnotherWorldNothingOfItCounts() {
		news.happens("bed", BED);
		news.take();
		news.happens("bed", BED);
		news.endsWork();
		news.died("Alex", null, null);
		news.joined("Sam");
		news.forget();
		assertNull(news.refusal());
		assertFalse(news.isUntold());
		assertEquals(List.of(), news.take());
	}
}
