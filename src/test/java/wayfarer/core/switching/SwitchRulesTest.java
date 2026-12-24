package wayfarer.core.switching;

import org.junit.jupiter.api.Test;
import wayfarer.core.switching.SwitchRules.Block;
import wayfarer.core.switching.SwitchRules.Kind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SwitchRulesTest {
	private static final Block DOOR = door("closed");
	private static final Block IRON = new Block("iron_door", "1,2,3", Kind.DOOR, "closed", false);
	private static final Block LEVER = new Block("lever", "1,2,3", Kind.LEVER, "off", true);
	private static final Block BUTTON = button("off");

	private static Block door(String state) {
		return new Block("oak_door", "1,2,3", Kind.DOOR, state, true);
	}

	private static Block button(String state) {
		return new Block("stone_button", "1,2,3", Kind.BUTTON, state, true);
	}

	@Test
	void eachKindHasItsOwnWords() {
		assertEquals("open", SwitchRules.state(Kind.DOOR, true));
		assertEquals("closed", SwitchRules.state(Kind.DOOR, false));
		assertEquals("on", SwitchRules.state(Kind.LEVER, true));
		assertEquals("off", SwitchRules.state(Kind.BUTTON, false));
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
		assertNull(SwitchRules.answer(DOOR, "open", null));
	}

	@Test
	void doesNotClickWhenTheStateIsRight() {
		assertEquals("OK block=oak_door pos=1,2,3 state=open changed=false", SwitchRules.answer(door("open"), "open", null).text());
		assertEquals("OK block=iron_door pos=1,2,3 state=closed changed=false", SwitchRules.answer(IRON, "closed", null).text());
	}

	@Test
	void anIronDoorDoesNotOpenByHand() {
		assertEquals("ERR NOT_ALLOWED | iron_door at 1,2,3 does not open or close by hand"
			+ " | hint=it takes a redstone signal: switch a button or lever beside it, or step on a pressure plate beside it",
			SwitchRules.answer(IRON, "open", null).text());
	}

	@Test
	void nothingOpensUnderAPlayerWhoWouldGetHurt() {
		Block trapdoor = new Block("oak_trapdoor", "1,2,3", Kind.DOOR, "closed", true);
		assertEquals("ERR NOT_ALLOWED | you would fall 4 blocks or more | hint=step off oak_trapdoor at 1,2,3 first",
			SwitchRules.answer(trapdoor, "open", "4 blocks or more").text());
	}

	@Test
	void whatClosesDropsNobody() {
		assertNull(SwitchRules.answer(door("open"), "closed", "4 blocks or more"));
	}

	@Test
	void tellsTheStateThatTheServerHasConfirmed() {
		assertEquals("OK block=oak_door pos=1,2,3 state=open", SwitchRules.reply(door("open"), true).text());
	}
}
