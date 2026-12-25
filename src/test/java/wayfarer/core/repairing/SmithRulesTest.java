package wayfarer.core.repairing;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.Stack;
import wayfarer.core.items.Stack.Part;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SmithRulesTest {
	/** How often an iron chestplate can be used in vanilla. It does not matter here, but makes the numbers easy to compare with the game. */
	private static final int LASTS = 240;
	private static final String COAST = "coast_armor_trim_smithing_template";
	private static final String UPGRADE = "netherite_upgrade_smithing_template";
	private static final SmithOrder TRIM = new SmithOrder("iron_chestplate", COAST, "gold_ingot", "gold");
	private static final SmithOrder NETHERITE = new SmithOrder("diamond_sword", UPGRADE, "netherite_ingot", "netherite");
	private static final String HOW = " | hint=for netherite, give a diamond tool, weapon or piece of armor as item, "
		+ "netherite_upgrade_smithing_template as template and netherite_ingot as material; for a trim, give a piece of armor, a template such as "
		+ "coast_armor_trim_smithing_template and a material such as gold_ingot";

	private static Piece armor(int uses, String trim, String... enchantments) {
		return new Piece(new Stack("iron_chestplate", 1, enchantments.length, uses), LASTS, null, List.of(enchantments), 0, trim);
	}

	private static Piece some(String id, int count, String name) {
		return new Piece(new Stack(id, count, 0, null), null, name, List.of(), 0, null);
	}

	private static Choice choose(Piece... carried) {
		return SmithRules.choose(TRIM, List.of(carried));
	}

	private static void assertRefused(String answer, Choice choice) {
		assertEquals(answer, choice.answer().text());
		assertEquals(-1, choice.first());
	}

	@Test
	void whatTheTableDoesNotTakeIsNamed() {
		assertNull(SmithRules.unfit(TRIM, true, true, true));
		assertEquals("ERR NOT_ALLOWED | a smithing table does not take gold_ingot as material" + HOW, SmithRules.unfit(TRIM, true, true, false).text());
		assertEquals("ERR NOT_ALLOWED | a smithing table does not take iron_chestplate as item or " + COAST + " as template" + HOW,
			SmithRules.unfit(TRIM, false, false, true).text());
	}

	@Test
	void whatIsNotInTheInventoryIsRefused() {
		assertRefused("ERR NO_ITEM | you carry no iron_chestplate in the inventory | hint=call get_status to see what you carry; when you wear it, take it off with equip first",
			choose(some(COAST, 1, null), some("gold_ingot", 1, null)));
	}

	@Test
	void whatIsNotCarriedCannotBeUsedUp() {
		String hint = " that may be used up | hint=get what is missing first; only things that have no name are used up";
		assertRefused("ERR NO_ITEM | you carry no " + COAST + " and no gold_ingot" + hint, choose(armor(9, null)));
		assertRefused("ERR NO_ITEM | you carry no " + COAST + hint, choose(armor(9, null), some("gold_ingot", 1, null), some(COAST, 1, "mine")));
		assertRefused("ERR NO_ITEM | you carry no gold_ingot" + hint, choose(armor(9, null), some("gold_ingot", 1, "mine"), some(COAST, 1, null)));
	}

	@Test
	void oneOfEachGoesInOutOfTheSmallestStacks() {
		Choice choice = choose(some(COAST, 3, null), some("gold_ingot", 9, null), some("gold_ingot", 2, "mine"), armor(9, null), some("gold_ingot", 4, null),
			some(COAST, 2, null), some(COAST, 1, "mine"));
		assertNull(choice.answer());
		assertEquals(List.of(new Part(3, 1), new Part(4, 1), new Part(5, 1)), choice.parts());
		assertEquals("templates=5", choice.sign().toString());
	}

	/** The first slot has the number 0, and what is not there -1. */
	@Test
	void whatIsInTheFirstSlotIsUsedUpToo() {
		assertNull(choose(some(COAST, 1, null), some("gold_ingot", 1, null), armor(9, null)).answer(), "the template");
		assertNull(choose(some("gold_ingot", 1, null), some(COAST, 1, null), armor(9, null)).answer(), "the material");
	}

	private static int first(Piece... armor) {
		return SmithRules.choose(TRIM, Stream.concat(Stream.of(armor), Stream.of(some(COAST, 1, null), some("gold_ingot", 1, null))).toList()).first();
	}

	@Test
	void theBestOneIsChanged() {
		assertEquals(1, first(armor(200, null), armor(5, null, "protection:1"), armor(240, null)));
		assertEquals(2, first(armor(5, null), armor(200, null), armor(240, "coast:iron")));
	}

	@Test
	void oneThatHasTheTrimAlreadyIsChangedLast() {
		assertEquals(1, first(armor(200, "coast:gold", "protection:1"), armor(5, null)));
		assertEquals(0, first(armor(200, "coast:gold", "protection:1"), armor(5, "coast:gold")));
	}

	@Test
	void whatChangesNothingIsRefused() {
		Piece plain = armor(9, null);
		Piece trimmed = armor(9, "coast:gold");
		String nothing = "ERR NOT_ALLOWED | a smithing table makes nothing new out of iron_chestplate with " + COAST + " and gold_ingot" + HOW;
		assertNull(SmithRules.useless(TRIM, plain, trimmed));
		assertEquals(nothing, SmithRules.useless(TRIM, plain, plain).text());
		assertEquals(nothing, SmithRules.useless(TRIM, plain, null).text());
		assertEquals("ERR NOT_ALLOWED | the iron_chestplate you carry has this trim already | hint=use it as it is, or give another template or another material",
			SmithRules.useless(TRIM, trimmed, null).text());
	}

	@Test
	void theReplyTellsWhatBecomesOfTheTrim() {
		Choice choice = choose(armor(9, "eye:iron"), some(COAST, 2, null), some("gold_ingot", 1, null));
		Piece now = armor(9, "coast:gold");
		assertEquals("OK done=false item=iron_chestplate uses=9 trim=coast:gold uses_now=9 trim_now=eye:iron takes=" + COAST + ",gold_ingot templates=2",
			SmithRules.offered(TRIM, choice, armor(9, "eye:iron"), now).text());
		assertEquals("OK done=true item=iron_chestplate uses=9 trim=coast:gold took=" + COAST + ",gold_ingot", SmithRules.done(TRIM, now).text());
		assertEquals("before that it was done: iron_chestplate uses=9 trim=coast:gold", BenchRules.confirmed(now));
	}

	@Test
	void theReplyTellsWhatBecomesOfDiamondGear() {
		Piece diamond = new Piece(new Stack("diamond_sword", 1, 1, 1000), 1561, null, List.of("sharpness:3"), 0, null);
		Piece netherite = new Piece(new Stack("netherite_sword", 1, 1, 1470), 2031, null, List.of("sharpness:3"), 0, null);
		Choice choice = SmithRules.choose(NETHERITE, List.of(diamond, some(UPGRADE, 1, null), some("netherite_ingot", 1, null)));
		assertNull(SmithRules.useless(NETHERITE, diamond, netherite));
		assertEquals("OK done=false item=netherite_sword uses=1470 enchantments=sharpness:3 uses_now=1000 takes=" + UPGRADE + ",netherite_ingot templates=1",
			SmithRules.offered(NETHERITE, choice, diamond, netherite).text());
		assertEquals("OK done=true item=netherite_sword uses=1470 enchantments=sharpness:3 took=" + UPGRADE + ",netherite_ingot",
			SmithRules.done(NETHERITE, netherite).text());
	}
}
