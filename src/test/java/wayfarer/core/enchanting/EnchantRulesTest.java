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
	private static final Purse PURSE = new Purse(12, 5, false);
	private static final List<Offer> OFFERS = List.of(new Offer(1, 2, "unbreaking:1"), new Offer(2, 5, "sharpness:1"), new Offer(3, 0, null));

	private static Piece plain(String id, int count, Integer uses) {
		return new Piece(new Stack(id, count, 0, uses), true, List.of());
	}

	private static Piece enchanted(String id, int uses, String... enchantments) {
		return new Piece(new Stack(id, 1, enchantments.length, uses), false, List.of(enchantments));
	}

	private static Choice look(String item, List<Piece> carried) {
		return EnchantRules.choose(item, null, carried, new Purse(0, 0, false), 0);
	}

	private static Choice take(int option, Piece piece, Purse purse, int free) {
		return EnchantRules.choose(piece.stack().id(), option, List.of(piece), purse, free);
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
		assertChosen(2, look("iron_sword", List.of(enchanted("iron_sword", 250, "sharpness:1"), plain("iron_sword", 1, 20),
			plain("iron_sword", 1, 200), plain("iron_axe", 1, 250), plain("iron_sword", 1, 200))));
	}

	@Test
	void aBookComesOutOfTheSmallestStack() {
		assertChosen(1, look("book", List.of(plain("book", 5, null), plain("book", 2, null))));
	}

	@Test
	void whatIsNotInTheInventoryIsRefused() {
		assertRefused("ERR NO_ITEM | you carry no iron_sword in the inventory"
			+ " | hint=call get_status to see what you carry; when you wear it, take it off with equip first",
			look("iron_sword", List.of(plain("iron_axe", 1, 250))));
	}

	@Test
	void whatIsEnchantedAlreadyIsRefusedWithItsEnchantments() {
		assertRefused("ERR NOT_ALLOWED | the iron_sword you carry is enchanted already: sharpness:2,unbreaking:1"
			+ " | hint=use it as it is; to add an enchantment, call anvil and give with=enchanted_book",
			look("iron_sword", List.of(enchanted("iron_sword", 250, "sharpness:2", "unbreaking:1"))));
	}

	@Test
	void whatNoTableEnchantsIsRefused() {
		assertRefused("ERR NOT_ALLOWED | an enchanting table does not enchant dirt"
			+ " | hint=name a tool, a weapon, armor or a book; for something else that wears out, for example shears, flint_and_steel, "
			+ "a shield or an elytra, call anvil and give with=enchanted_book",
			look("dirt", List.of(new Piece(new Stack("dirt", 3, 0, null), false, List.of()))));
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

	@Test
	void anOfferThatCostsTooMuchLapisLazuliIsRefused() {
		Piece sword = plain("iron_sword", 1, 250);
		assertChosen(0, take(3, sword, new Purse(0, 3, false), 0));
		assertRefused("ERR NO_ITEM | option 3 costs 3 lapis_lazuli, and you carry 2 | hint=take an option that costs less, or get lapis_lazuli first",
			take(3, sword, new Purse(30, 2, false), 0));
		assertRefused("ERR NO_ITEM | option 1 costs 1 lapis_lazuli, and you carry 0 | hint=get lapis_lazuli first",
			take(1, sword, new Purse(30, 0, false), 0));
		assertEquals("ERR NO_ITEM | option 2 costs 2 lapis_lazuli, and you carry 1 | hint=take an option that costs less, or get lapis_lazuli first",
			EnchantRules.refusal("iron_sword", 2, OFFERS, new Purse(12, 1, false)).text());
	}

	@Test
	void aBookOutOfAStackNeedsAFreeSlotOnceItIsEnchanted() {
		assertChosen(0, take(1, plain("book", 2, null), PURSE, 1));
		assertChosen(0, take(1, plain("book", 1, null), PURSE, 0));
		assertRefused("ERR NOT_ALLOWED | there is no room in the inventory for the enchanted book | hint=make room with drop, then call it again",
			take(1, plain("book", 2, null), PURSE, 0));
	}

	@Test
	void anOfferThatIsThereIsTakenFromItsLevelOn() {
		assertNull(EnchantRules.refusal("iron_sword", 2, OFFERS, new Purse(5, 2, false)));
		assertEquals("ERR NOT_ALLOWED | option 2 needs level 5, and you have 4"
			+ " | hint=take an option that needs a lower level, or get experience first, for example with attack on mobs, mine on coal_ore or smelt",
			EnchantRules.refusal("iron_sword", 2, OFFERS, new Purse(4, 2, false)).text());
	}

	@Test
	void anOfferThatIsNotThereIsRefusedWithThoseThatAre() {
		String shelves = "place bookshelves two blocks away from the table to the side, as high as the table or one block higher, with air in between";
		assertEquals("ERR NOT_ALLOWED | the table does not offer option 3 for iron_sword, only 1 and 2"
			+ " | hint=take one of these, or " + shelves, EnchantRules.refusal("iron_sword", 3, OFFERS, PURSE).text());
		assertEquals("ERR NOT_ALLOWED | the table offers nothing for fishing_rod | hint=" + shelves,
			EnchantRules.refusal("fishing_rod", 1, List.of(new Offer(1, 1, null), new Offer(2, 0, null), new Offer(3, 0, null)), PURSE).text());
	}

	@Test
	void inCreativeModeItCostsNothingAndNeedsNoLevel() {
		Purse creative = new Purse(0, 0, true);
		assertChosen(0, take(3, plain("iron_sword", 1, 250), creative, 0));
		assertNull(EnchantRules.refusal("iron_sword", 2, OFFERS, creative));
	}

	@Test
	void theReplyNamesEveryEnchantmentAndWhatIsLeft() {
		assertEquals("OK item=enchanted_book level=12 lapis=5 enchantments=sharpness:2,unbreaking:1",
			EnchantRules.enchanted("enchanted_book", List.of("sharpness:2", "unbreaking:1"), PURSE).text());
	}

	@Test
	void inCreativeModeTheLapisLazuliDoesNotTellWhetherItIsEnchanted() {
		assertEquals("you took option 2, so the iron_sword may be enchanted already", EnchantRules.unconfirmed("iron_sword", 2, new Purse(12, 5, true)));
	}

	@Test
	void anErrorAfterTheButtonSaysWhatIsKnown() {
		assertEquals("you took option 2, so the iron_sword may be enchanted already; it is not if enchant without option still says lapis=5",
			EnchantRules.unconfirmed("iron_sword", 2, PURSE));
		assertEquals("before that the iron_sword was enchanted: sharpness:2,unbreaking:1",
			EnchantRules.confirmed("iron_sword", List.of("sharpness:2", "unbreaking:1")));
	}
}
