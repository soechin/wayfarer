package wayfarer.core.enchanting;

import org.junit.jupiter.api.Test;
import wayfarer.core.enchanting.EnchantRules.Choice;
import wayfarer.core.enchanting.EnchantRules.Piece;
import wayfarer.core.enchanting.EnchantRules.Purse;
import wayfarer.core.items.Stack;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EnchantRulesTest {
	private static final Purse PURSE = new Purse(12, 5);
	private static final List<Offer> OFFERS = List.of(new Offer(1, 2, "unbreaking:1"), new Offer(2, 5, "sharpness:1"), new Offer(3, 0, null));

	private static Piece plain(String id, int count, Integer uses) {
		return new Piece(new Stack(id, count, 0, uses), true, List.of());
	}

	private static Piece enchanted(String id, int uses, String... enchantments) {
		return new Piece(new Stack(id, 1, enchantments.length, uses), false, List.of(enchantments));
	}

	private static void assertChosen(int piece, Choice choice) {
		assertNull(choice.answer());
		assertEquals(piece, choice.piece());
	}

	private static void assertRefused(String answer, Choice choice) {
		assertEquals(answer, choice.answer().text());
		assertEquals(-1, choice.piece());
	}

	@Test
	void theLeastWornOneThatIsNotEnchantedYetIsChosen() {
		assertChosen(2, EnchantRules.choose("iron_sword", List.of(enchanted("iron_sword", 250, "sharpness:1"), plain("iron_sword", 1, 20),
			plain("iron_sword", 1, 200), plain("iron_axe", 1, 250), plain("iron_sword", 1, 200))));
	}

	@Test
	void aBookComesOutOfTheSmallestStack() {
		assertChosen(1, EnchantRules.choose("book", List.of(plain("book", 5, null), plain("book", 2, null))));
	}

	@Test
	void whatIsNotInTheInventoryIsRefused() {
		assertRefused("ERR NO_ITEM | you carry no iron_sword in the inventory"
			+ " | hint=call get_status to see what you carry; to enchant what you wear, take it off with equip first",
			EnchantRules.choose("iron_sword", List.of(plain("iron_axe", 1, 250))));
	}

	@Test
	void whatIsEnchantedAlreadyIsRefusedWithItsEnchantments() {
		assertRefused("ERR NOT_ALLOWED | the iron_sword you carry is enchanted already: sharpness:2,unbreaking:1 | hint=enchant something else",
			EnchantRules.choose("iron_sword", List.of(enchanted("iron_sword", 250, "sharpness:2", "unbreaking:1"))));
	}

	@Test
	void whatNoTableEnchantsIsRefused() {
		assertRefused("ERR NOT_ALLOWED | an enchanting table does not enchant dirt | hint=enchant a tool, a weapon, armor or a book",
			EnchantRules.choose("dirt", List.of(new Piece(new Stack("dirt", 3, 0, null), false, List.of()))));
	}

	@Test
	void theOffersAreListedWithWhatTheyNeedAndCost() {
		assertEquals("OK item=iron_sword level=12 lapis=5 bookshelves=0\noffers\n"
			+ "- option=1 needs_level=2 costs_levels=1 costs_lapis=1 shows=unbreaking:1\n"
			+ "- option=2 needs_level=5 costs_levels=2 costs_lapis=2 shows=sharpness:1", EnchantRules.offered("iron_sword", 0, OFFERS, PURSE).text());
	}

	@Test
	void aLevelForWhichThereIsNoEnchantmentIsNoOffer() {
		assertEquals("OK item=fishing_rod level=12 lapis=5 bookshelves=3\noffers none=true",
			EnchantRules.offered("fishing_rod", 3, List.of(new Offer(1, 1, null), new Offer(2, 0, null), new Offer(3, 0, null)), PURSE).text());
	}
}
