package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApproachTest {
	private static final ToolResult TOO_FAR = ToolResult.error(ErrorCode.CANNOT_REACH, "1,2,3 is too far away");
	private static final ToolResult HIDDEN = ToolResult.error(ErrorCode.CANNOT_REACH, "stone at 1,3,3 is in front of 1,2,3", "break that first");
	private static final ToolResult THERE = ToolResult.ok("OK pos=4,5,6");
	private static final String YOU = "4,5,6";

	private final Approach approach = new Approach();

	@Test
	void allWalksOfACallTogetherHaveOneLimit() {
		assertTrue(approach.allows(Approach.MOST_BLOCKS));
		assertFalse(approach.allows(Approach.MOST_BLOCKS + 1));
		approach.walked(10, THERE);
		assertTrue(approach.allows(Approach.MOST_BLOCKS - 10));
		assertFalse(approach.allows(Approach.MOST_BLOCKS - 9));
		assertFalse(approach.allows(Integer.MAX_VALUE), "as far away as a number can say");
	}

	@Test
	void aCallSetsOutThreeTimes() {
		approach.walked(1, THERE);
		approach.walked(1, THERE);
		assertFalse(approach.isOver());
		approach.walked(1, THERE);
		assertTrue(approach.isOver());
	}

	@Test
	void afterAMobThatWalksAwayLaterItSetsOutAsOftenAgain() {
		for (int i = 0; i < 3; i++) approach.walked(1, THERE);
		approach.arrived();
		assertFalse(approach.isOver());
		assertFalse(approach.allows(Approach.MOST_BLOCKS - 2), "no farther in all");
		assertEquals("OK used=bone you=1,2,3", approach.ended(ToolResult.ok("OK used=bone"), "1,2,3").text());
		for (int i = 0; i < 3; i++) approach.walked(1, THERE);
		assertTrue(approach.isOver());
	}

	@Test
	void theReplyOfWhoDidNotWalkStaysAsItIs() {
		ToolResult reply = ToolResult.ok("OK broke=stone");
		assertEquals(reply, approach.ended(reply, YOU));
		assertEquals(TOO_FAR, approach.ended(TOO_FAR, YOU));
	}

	@Test
	void theReplySaysWhereThePlayerHasWalkedTo() {
		approach.walked(5, THERE);
		assertEquals("OK broke=stone you=4,5,6", approach.ended(ToolResult.ok("OK broke=stone"), YOU).text());
		assertEquals("OK chest_free=26 you=4,5,6\nitems\n- dirt n=1", approach.ended(ToolResult.ok("OK chest_free=26\nitems\n- dirt n=1"), YOU).text());
		assertEquals("ERR NOT_BROKEN | gone; you walked for this call and are at 4,5,6 now | hint=look",
			approach.ended(ToolResult.error(ErrorCode.NOT_BROKEN, "gone", "look"), YOU).text());
	}

	@Test
	void whoHasOnlyComeDownToTheGroundIsSomewhereElseToo() {
		approach.walked(0, ToolResult.ok("landed"));
		assertEquals("OK broke=stone you=4,5,6", approach.ended(ToolResult.ok("OK broke=stone"), YOU).text());
		assertTrue(approach.allows(Approach.MOST_BLOCKS));
	}

	@Test
	void whatSaysSoAlreadyDoesNotSayItTwice() {
		approach.walked(5, THERE);
		assertEquals("OK broke=stone you=7,8,9\ngot none=true", approach.ended(ToolResult.ok("OK broke=stone you=7,8,9\ngot none=true"), YOU).text());
		assertEquals("OK text=\"where are you=\" you=4,5,6", approach.ended(ToolResult.ok("OK text=\"where are you=\""), YOU).text(), "a text that only looks like it");
	}

	@Test
	void whereTheDeadAreIsOfNoUse() {
		approach.walked(5, THERE);
		ToolResult dead = ToolResult.error(ErrorCode.DEAD, "you died");
		assertEquals(dead, approach.ended(dead, null));
	}

	@Test
	void theDoorsThatStayOpenAreTold() {
		approach.walked(5, ToolResult.ok("OK pos=4,5,6 left_open=1,1,1"));
		approach.walked(2, ToolResult.ok("OK pos=4,5,8 one_way=2,2,2"));
		assertEquals("OK slept=true you=4,5,8 left_open=1,1,1 one_way=2,2,2", approach.ended(ToolResult.ok("OK slept=true"), "4,5,8").text());
		assertEquals("ERR CANNOT_REACH | 1,2,3 is too far away; you walked for this call and are at 4,5,8 now (left_open=1,1,1 one_way=2,2,2)"
			+ " | hint=go closer with goto, then call it again", approach.ended(TOO_FAR, "4,5,8").text());
	}

	@Test
	void saysHowFarItIsWhenThatIsTooMuch() {
		assertEquals("ERR CANNOT_REACH | 1,2,3 is too far away; the way there is at least 40 blocks long, and one call walks at most 32 to get closer"
			+ " | hint=go closer with goto, then call it again", Approach.tooFar(TOO_FAR, 40).text());
	}

	@Test
	void namesThePlaceWhereItWorksWhenTheWayThereIsTooLong() {
		assertEquals("ERR CANNOT_REACH | stone at 1,3,3 is in front of 1,2,3; it works from 4,5,6, but the way there is 40 blocks long, and one call walks at most 32 for this"
			+ " | hint=call goto to 4,5,6, then call it again", Approach.tooFar(HIDDEN, 40, YOU).text());
	}

	@Test
	void whereNothingElseHelpsTheNextStepIsThatOfTheTool() {
		assertEquals("ERR CANNOT_REACH | stone at 1,3,3 is in front of 1,2,3; no way was found to a safe place from which it works | hint=break that first",
			Approach.nowhere(HIDDEN).text());
	}

	@Test
	void withoutAWayTheNextStepIsGoto() {
		assertEquals("ERR CANNOT_REACH | 1,2,3 is too far away; no way was found to a safe place from which you reach it | hint=call goto to a place beside it, then call"
			+ " it again", Approach.noWay(TOO_FAR).text());
	}

	@Test
	void saysWhatElseIsInTheWayThere() {
		assertEquals("ERR CANNOT_REACH | 1,2,3 is too far away; from the nearest place that you can walk to, stone at 1,3,3 is in front of 1,2,3 | hint=break that first",
			Approach.noUse(TOO_FAR, HIDDEN).text());
	}

	@Test
	void saysWhyThePlayerCannotWalk() {
		ToolResult riding = ToolResult.error(ErrorCode.NO_PATH, "you are riding something", "ask the user");
		assertEquals("ERR CANNOT_REACH | 1,2,3 is too far away; you cannot walk to another place: you are riding something | hint=ask the user", Approach.unable(TOO_FAR, riding).text());
	}

	@Test
	void whatEndsTheWalkSaysThatNothingIsDone() {
		assertEquals("ERR PAUSED | the user paused you; stopped at 4,5,6; you were on the way to it, and this call has done nothing else yet"
			+ " | hint=call get_status until it no longer says paused=true, then go on",
			Approach.stopped(ToolResult.error(ErrorCode.PAUSED, "the user paused you; stopped at 4,5,6"), null).text());
	}

	@Test
	void whatEndsALaterWalkSaysWhatWasDoneBefore() {
		assertEquals("ERR PAUSED | the user paused you; stopped at 4,5,6; you were on the way to it; before that, the server had confirmed 2 uses"
			+ " | hint=call get_status until it no longer says paused=true, then go on",
			Approach.stopped(ToolResult.error(ErrorCode.PAUSED, "the user paused you; stopped at 4,5,6"), "the server had confirmed 2 uses").text());
	}
}
