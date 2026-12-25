package wayfarer.core.repairing;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.Stack;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GrindstoneRulesTest {
	private static final int LASTS = 250;

	private static Piece plain(int uses) {
		return sword(null, uses, 0);
	}

	private static Piece sword(String name, int uses, int worth, String... enchantments) {
		return new Piece(new Stack("iron_sword", 1, enchantments.length, uses), LASTS, name, List.of(enchantments), worth, null);
	}

	private static Piece axe(int worth, String... enchantments) {
		return new Piece(new Stack("iron_axe", 1, enchantments.length, 1), LASTS, null, List.of(enchantments), worth, null);
	}

	private static Choice choose(boolean join, Piece... carried) {
		return GrindstoneRules.choose("iron_sword", join, List.of(carried));
	}

	private static void assertChosen(int first, int second, int count, String sign, Choice choice) {
		assertNull(choice.answer());
		assertEquals(List.of(first, second, count), List.of(choice.first(), choice.second(), choice.count()));
		assertEquals(sign, choice.sign().toString());
	}

	private static void assertRefused(String answer, Choice choice) {
		assertEquals(answer, choice.answer().text());
		assertEquals(-1, choice.first());
	}

	@Test
	void whatIsNotInTheInventoryIsRefused() {
		assertRefused("ERR NO_ITEM | you carry no iron_sword in the inventory"
			+ " | hint=call get_status to see what you carry; when you wear it, take it off with equip first", choose(false));
	}

	@Test
	void theOneThatIsMissedLeastLosesItsEnchantments() {
		assertChosen(3, -1, 0, "enchanted=4", choose(false, plain(5), sword(null, 10, 9, "sharpness:1", "unbreaking:1"), sword(null, 200, 5, "sharpness:1"),
			sword(null, 50, 5, "sharpness:1"), sword("mine", 5, 5, "sharpness:1"), sword(null, 5, 0, "vanishing_curse:1"),
			axe(5, "sharpness:1")));
	}

	@Test
	void betweenEqualOnesTheLowerLevelsAreMissedLess() {
		assertChosen(1, -1, 0, "enchanted=3", choose(false, sword(null, 10, 45, "sharpness:5"), sword(null, 10, 1, "sharpness:1"),
			sword(null, 10, 23, "sharpness:3")));
	}

	@Test
	void oneWithANameLosesThemOnlyWhenThereIsNoOther() {
		assertChosen(1, -1, 0, "enchanted=1", choose(false, plain(5), sword("mine", 5, 5, "sharpness:1")));
	}

	@Test
	void withoutEnchantmentsThereIsNothingToTakeOff() {
		String hint = " | hint=use it as it is; to make one item out of two worn ones, call it with join=true";
		assertRefused("ERR NOT_ALLOWED | the iron_sword you carry has no enchantments" + hint, choose(false, plain(5)));
		assertRefused("ERR NOT_ALLOWED | the iron_sword you carry has only curses, which a grindstone leaves" + hint,
			choose(false, plain(5), sword(null, 5, 0, "vanishing_curse:1")));
	}

	@Test
	void theTwoMostWornPlainOnesAreJoined() {
		assertChosen(3, 1, 1, "carried=3", choose(true, plain(200), plain(20), sword(null, 5, 5, "sharpness:1"), plain(30), sword("mine", 5, 0), axe(0)));
	}

	@Test
	void joiningNeedsTwoPlainOnes() {
		assertRefused("ERR NO_ITEM | you carry fewer than two iron_sword without enchantments and without a name"
			+ " | hint=get another one that has neither; or, when you carry two, call anvil with item=iron_sword and with=iron_sword, "
			+ "which costs levels and keeps the enchantments",
			choose(true, plain(200), sword(null, 5, 5, "sharpness:1"), sword("mine", 5, 0)));
	}

	@Test
	void whatDoesNotWearOutIsNotJoined() {
		Piece dirt = new Piece(new Stack("dirt", 2, 0, null), null, null, List.of(), 0, null);
		assertRefused("ERR NOT_ALLOWED | dirt does not wear out | hint=name a tool, a weapon or a piece of armor that you carry twice",
			GrindstoneRules.choose("dirt", true, List.of(dirt, dirt)));
	}

	@Test
	void joiningHasToGiveMoreUsesThanTheBetterOneHas() {
		String nothing = "ERR NOT_ALLOWED | a grindstone would not make the iron_sword any better | hint=keep both, and join them when they are worn";
		assertNull(GrindstoneRules.useless(true, plain(200), plain(201)));
		assertEquals(nothing, GrindstoneRules.useless(true, plain(LASTS), plain(LASTS)).text());
		assertEquals(nothing, GrindstoneRules.useless(true, plain(200), null).text());
	}

	@Test
	void anEnchantmentHasToBeGone() {
		String nothing = "ERR NOT_ALLOWED | a grindstone would not make the iron_sword any better | hint=use it as it is";
		Piece sharp = sword(null, 50, 5, "sharpness:1", "vanishing_curse:1");
		assertNull(GrindstoneRules.useless(false, sharp, sword(null, 50, 0, "vanishing_curse:1")));
		assertEquals(nothing, GrindstoneRules.useless(false, sharp, sharp).text());
		assertEquals(nothing, GrindstoneRules.useless(false, sharp, null).text());
	}

	@Test
	void theReplyListsWhatIsTakenOffAndWhatStays() {
		Piece sharp = sword(null, 50, 21, "sharpness:2", "unbreaking:1", "vanishing_curse:1");
		Piece cursed = sword(null, 50, 0, "vanishing_curse:1");
		Choice choice = choose(false, sharp);
		assertEquals("OK done=false item=iron_sword uses=50 enchantments=vanishing_curse:1 takes_off=sharpness:2,unbreaking:1 xp=11-21 enchanted=1",
			GrindstoneRules.offered(false, choice, sharp, cursed).text());
		assertEquals("OK done=true item=iron_sword uses=50 enchantments=vanishing_curse:1 took_off=sharpness:2,unbreaking:1 xp=11-21",
			GrindstoneRules.done(false, choice, sharp, cursed).text());
	}

	@Test
	void theExperienceIsAtLeastHalfOfWhatTheyAreWorth() {
		assertEquals("OK done=true item=iron_sword uses=50 took_off=sharpness:1 xp=1", stripped(1));
		assertEquals("OK done=true item=iron_sword uses=50 took_off=sharpness:1 xp=1", stripped(2));
		assertEquals("OK done=true item=iron_sword uses=50 took_off=sharpness:1 xp=2-3", stripped(3));
		assertEquals("OK done=true item=iron_sword uses=50 took_off=sharpness:1 xp=2-3", stripped(4));
	}

	private static String stripped(int worth) {
		Piece sharp = sword(null, 50, worth, "sharpness:1");
		return GrindstoneRules.done(false, choose(false, sharp), sharp, plain(50)).text();
	}

	@Test
	void theReplyTellsWhatBecomesOfTwo() {
		Choice choice = choose(true, plain(60), plain(70));
		assertEquals("OK done=false item=iron_sword uses=142 uses_now=70 takes=iron_sword n=1 carried=2",
			GrindstoneRules.offered(true, choice, plain(70), plain(142)).text());
		assertEquals("OK done=true item=iron_sword uses=142 took=iron_sword n=1", GrindstoneRules.done(true, choice, plain(70), plain(142)).text());
	}
}
