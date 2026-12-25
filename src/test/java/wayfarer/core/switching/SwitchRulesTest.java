package wayfarer.core.switching;

import org.junit.jupiter.api.Test;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.Drops;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules.Block;
import wayfarer.core.switching.SwitchRules.Kind;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwitchRulesTest {
	private static final Block DOOR = door("closed");
	private static final Block IRON = new Block("iron_door", "1,2,3", Kind.DOOR, "closed", false);
	private static final Block LEVER = new Block("lever", "1,2,3", Kind.LEVER, "off", true);
	private static final Block BUTTON = button("off");
	private static final Block REPEATER = new Block("repeater", "1,2,3", Kind.REPEATER, "1", true);

	private static final BreakRules.Block SAFE = new BreakRules.Block(null, null, false, null, null);

	private static Block door(String state) {
		return new Block("oak_door", "1,2,3", Kind.DOOR, state, true);
	}

	private static Block button(String state) {
		return new Block("stone_button", "1,2,3", Kind.BUTTON, state, true);
	}

	@Test
	void eachKindHasItsOwnWords() {
		assertEquals("open", SwitchRules.state(Kind.DOOR, "true"));
		assertEquals("closed", SwitchRules.state(Kind.DOOR, "false"));
		assertEquals("on", SwitchRules.state(Kind.LEVER, "true"));
		assertEquals("off", SwitchRules.state(Kind.BUTTON, "false"));
		assertEquals("night", SwitchRules.state(Kind.DAYLIGHT_DETECTOR, "true"));
		assertEquals("3", SwitchRules.state(Kind.REPEATER, "3"));
		assertEquals("subtract", SwitchRules.state(Kind.COMPARATOR, "subtract"));
	}

	@Test
	void aClickGoesToTheNextState() {
		assertEquals("2", Kind.REPEATER.next("1"));
		assertEquals("1", Kind.REPEATER.next("4"));
		assertEquals("compare", Kind.COMPARATOR.next("subtract"));
	}

	@Test
	void aRepeaterTakesUpToThreeClicks() {
		assertEquals(3, Kind.REPEATER.maxClicks());
		assertEquals(1, Kind.DOOR.maxClicks());
	}

	@Test
	void eachClickHasItsTimeAndWhatComesOffInTheEnd() {
		assertEquals(ClickProgress.MAX_TICKS + Drops.MAX_TICKS, Kind.DOOR.maxTicks());
		assertEquals(3 * ClickProgress.MAX_TICKS + Drops.MAX_TICKS, Kind.REPEATER.maxTicks());
	}

	@Test
	void onlyWhatIsSetNeedsBuilding() {
		assertEquals(List.of(Kind.REPEATER, Kind.COMPARATOR, Kind.DAYLIGHT_DETECTOR), Stream.of(Kind.values()).filter(Kind::needsBuilding).toList());
	}

	@Test
	void aRepeaterHasToBeTold() {
		assertEquals("ERR INVALID_ARGUMENT | state is missing for repeater at 1,2,3, which is 1 now | hint=give the state 1 or 2 or 3 or 4",
			SwitchRules.invalid(REPEATER, null).text());
		assertEquals("ERR INVALID_ARGUMENT | repeater at 1,2,3 does not take the state 5 | hint=give the state 1 or 2 or 3 or 4",
			SwitchRules.invalid(REPEATER, "5").text());
		assertNull(SwitchRules.invalid(REPEATER, "4"));
	}

	@Test
	void aDoorHasToBeTold() {
		assertEquals("ERR INVALID_ARGUMENT | state is missing for oak_door at 1,2,3, which is closed now | hint=give the state closed or open",
			SwitchRules.invalid(DOOR, null).text());
		assertNull(SwitchRules.invalid(DOOR, "open"));
		assertNull(SwitchRules.invalid(DOOR, "closed"));
	}

	@Test
	void aLeverAndAButtonNeedNotBeTold() {
		assertNull(SwitchRules.invalid(LEVER, null));
		assertNull(SwitchRules.invalid(LEVER, "off"));
		assertNull(SwitchRules.invalid(BUTTON, null));
		assertNull(SwitchRules.invalid(BUTTON, "on"));
	}

	@Test
	void theStateHasToFitTheBlock() {
		assertEquals("ERR INVALID_ARGUMENT | oak_door at 1,2,3 does not take the state on | hint=give the state closed or open",
			SwitchRules.invalid(DOOR, "on").text());
		assertEquals("ERR INVALID_ARGUMENT | lever at 1,2,3 does not take the state open | hint=give the state off or on, or leave it out",
			SwitchRules.invalid(LEVER, "open").text());
	}

	@Test
	void aButtonCannotBeSwitchedOff() {
		assertEquals("ERR INVALID_ARGUMENT | stone_button at 1,2,3 does not take the state off"
			+ " | hint=give the state on, or leave it out; a button goes off by itself", SwitchRules.invalid(button("on"), "off").text());
	}

	@Test
	void whatTheAiWantsIsTheTarget() {
		assertEquals("closed", SwitchRules.target(DOOR, "closed"));
	}

	@Test
	void withoutAWishALeverChangesAndAButtonGoesOn() {
		assertEquals("on", SwitchRules.target(LEVER, null));
		assertEquals("off", SwitchRules.target(new Block("lever", "1,2,3", Kind.LEVER, "on", true), null));
		assertEquals("on", SwitchRules.target(BUTTON, null));
		assertEquals("on", SwitchRules.target(button("on"), null));
	}

	@Test
	void saysWhatThePlayerDoes() {
		assertEquals("switching oak_door at 1,2,3 to open", SwitchRules.doing(DOOR, "open"));
	}

	@Test
	void clicksWhenTheStateIsAnotherOne() {
		assertNull(SwitchRules.answer(DOOR, "open", SAFE));
	}

	@Test
	void doesNotClickWhenTheStateIsRight() {
		assertEquals("OK block=oak_door pos=1,2,3 state=open changed=false", SwitchRules.answer(door("open"), "open", SAFE).text());
		assertEquals("OK block=iron_door pos=1,2,3 state=closed changed=false", SwitchRules.answer(IRON, "closed", SAFE).text());
	}

	@Test
	void anIronDoorDoesNotOpenByHand() {
		assertEquals("ERR NOT_ALLOWED | iron_door at 1,2,3 does not open or close by hand"
			+ " | hint=call goto to walk through a door that has a pressure plate of wood or stone right in front of it; otherwise switch the lever beside it with"
			+ " switch_block, or place one there with place_block first",
			SwitchRules.answer(IRON, "open", SAFE).text());
	}

	@Test
	void nothingOpensUnderAPlayerWhoWouldGetHurt() {
		Block trapdoor = new Block("oak_trapdoor", "1,2,3", Kind.DOOR, "closed", true);
		assertEquals("ERR NOT_ALLOWED | you would fall 4 blocks or more | hint=step off oak_trapdoor at 1,2,3 with goto first, then call switch_block again",
			SwitchRules.answer(trapdoor, "open", new BreakRules.Block(null, "4 blocks or more", false, null, null)).text());
	}

	@Test
	void nothingIsSwitchedThatLetsGravelFallWhereThePlayerIs() {
		assertEquals("ERR NOT_ALLOWED | gravel at 1,4,3 would fall on you | hint=go somewhere else with goto first, then call switch_block again",
			SwitchRules.answer(door("open"), "closed", new BreakRules.Block(null, null, false, null, "gravel at 1,4,3")).text());
		assertEquals("ERR NOT_ALLOWED | gravel at 1,1,3 would give way under you | hint=go somewhere else with goto first, then call switch_block again",
			SwitchRules.answer(DOOR, "open", new BreakRules.Block("gravel at 1,1,3", "4 blocks or more", false, null, null)).text());
	}

	@Test
	void tellsTheStateThatTheServerHasConfirmed() {
		assertEquals("OK block=oak_door pos=1,2,3 state=open", SwitchRules.reply(DOOR, "open", null, List.of()).text());
	}

	@Test
	void tellsWhereThePlayerIsAfterAFall() {
		assertEquals("OK block=oak_door pos=1,2,3 state=open you=1,0,3", SwitchRules.reply(DOOR, "open", "1,0,3", List.of()).text());
	}

	@Test
	void tellsWhatCameOff() {
		assertEquals("OK block=oak_door pos=1,2,3 state=open\ndrops\n- torch pos=1,3,3",
			SwitchRules.reply(DOOR, "open", null, List.of("torch pos=1,3,3")).text());
	}

	@Test
	void anErrorAfterTheFirstClicksTellsWhatTheyHaveDone() {
		assertEquals("; repeater went from 1 to 3 before that", SwitchRules.soFar(REPEATER, "3"));
	}

	@Test
	void onlyAClickThatHasWorkedTellsOfAChange() {
		assertTrue(SwitchRules.tellsOfChange(SwitchRules.reply(DOOR, "open", null, List.of())));
		assertTrue(SwitchRules.tellsOfChange(SwitchRules.reply(DOOR, "open", "1,1,3", List.of("torch"))));
		assertFalse(SwitchRules.tellsOfChange(SwitchRules.answer(door("open"), "open", SAFE)), "open already");
		assertFalse(SwitchRules.tellsOfChange(ToolResult.error(ErrorCode.NOT_SWITCHED, "the server did not answer")));
	}
}
