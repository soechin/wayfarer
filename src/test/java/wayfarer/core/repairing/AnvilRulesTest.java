package wayfarer.core.repairing;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.Stack;
import wayfarer.core.items.Stack.Part;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AnvilRulesTest {
	/** How often an iron sword can be used in vanilla. It does not matter here, but makes the numbers easy to compare with the game. */
	private static final int LASTS = 250;
	private static final AnvilOrder REPAIR = new AnvilOrder("iron_sword", "iron_ingot", true, null, null, null);
	private static final AnvilOrder JOIN = new AnvilOrder("iron_sword", "iron_sword", false, null, null, null);
	private static final AnvilOrder BOOK = new AnvilOrder("iron_sword", "enchanted_book", false, null, null, null);
	private static final AnvilOrder NAME = new AnvilOrder("name_tag", null, false, null, null, "Bessie");
	private static final Piece SWORD = sword(50);

	private static Piece sword(int uses, String... enchantments) {
		return sword(null, uses, enchantments);
	}

	private static Piece sword(String name, int uses, String... enchantments) {
		return new Piece(new Stack("iron_sword", 1, enchantments.length, uses), LASTS, name, List.of(enchantments), 0, null);
	}

	private static Piece plain(String id, int count, String name) {
		return new Piece(new Stack(id, count, 0, null), null, name, List.of(), 0, null);
	}

	private static Piece ingots(int count) {
		return plain("iron_ingot", count, null);
	}

	private static Piece book(String name, String... enchantments) {
		return new Piece(new Stack("enchanted_book", 1, enchantments.length, null), null, name, List.of(enchantments), 0, null);
	}

	private static Choice choose(AnvilOrder order, Piece... carried) {
		return AnvilRules.choose(order, List.of(carried));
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

	private static String invalid(String with, Integer most, String enchantment, String name, String allowed) {
		return AnvilRules.invalid(new AnvilOrder("iron_sword", with, false, most, enchantment, name), allowed, 6).text();
	}

	@Test
	void anOrderNeedsSomethingToDo() {
		assertEquals("ERR INVALID_ARGUMENT | with and name are both missing"
			+ " | hint=give with= to repair, join or enchant the item, name= to give it a name, or both", invalid(null, null, null, null, null));
		assertNull(AnvilRules.invalid(REPAIR, null, 6));
		assertNull(AnvilRules.invalid(NAME, "Bessie", 6));
	}

	@Test
	void aCountBelowOneIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | count must be at least 1", invalid("iron_ingot", 0, null, null, null));
		assertNull(AnvilRules.invalid(new AnvilOrder("iron_sword", "iron_ingot", true, 1, null, null), null, 6));
	}

	@Test
	void onlyABookIsChosenByAnEnchantment() {
		assertEquals("ERR INVALID_ARGUMENT | enchantment is only for with=enchanted_book | hint=leave enchantment out, or give with=enchanted_book",
			invalid("iron_ingot", null, "mending", null, null));
		assertNull(AnvilRules.invalid(new AnvilOrder("iron_sword", "enchanted_book", false, null, "mending", null), null, 6));
	}

	@Test
	void aNameThatTheGameDoesNotAllowIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | the name has a character that the game does not allow in one"
			+ " | hint=write the name in one line, and leave out \u00a7", invalid(null, null, null, "a\nb", "ab"));
		assertEquals("ERR INVALID_ARGUMENT | the name has 7 characters, and the game allows 6 | hint=give a shorter name",
			invalid(null, null, null, "Bessie2", "Bessie2"));
	}

	@Test
	void whatIsNotInTheInventoryIsRefused() {
		assertRefused("ERR NO_ITEM | you carry no iron_sword in the inventory"
			+ " | hint=call get_status to see what you carry; when you wear it, take it off with equip first", choose(REPAIR, ingots(3)));
	}

	@Test
	void theMostEnchantedAndThenTheMostWornIsRepairedOutOfTheLargestStack() {
		assertChosen(3, 5, 4, "carried=9", choose(REPAIR, sword(10), sword(LASTS, "sharpness:1", "unbreaking:1"), sword(200, "sharpness:1"),
			sword(20, "sharpness:1"), ingots(2), ingots(7), plain("iron_ingot", 30, "mine")));
	}

	@Test
	void whatIsNotMeantStaysInTheInventory() {
		Piece pickaxe = new Piece(new Stack("iron_pickaxe", 1, 0, 10), LASTS, null, List.of(), 0, null);
		assertChosen(1, 2, 4, "carried=9", choose(REPAIR, pickaxe, SWORD, ingots(9)));
		assertChosen(0, 2, 1, "carried=2", choose(REPAIR, sword(200), plain("dirt", 64, null), ingots(2)));
		assertChosen(1, -1, 0, "has_name=0", choose(NAME, plain("dirt", 1, null), plain("name_tag", 1, null)));
	}

	@Test
	void noMoreIsUsedThanItTakesOrIsThereOrIsAllowed() {
		// A quarter of 250, rounded down, is 62.
		assertEquals(1, choose(REPAIR, sword(LASTS - 62), ingots(9)).count());
		assertEquals(2, choose(REPAIR, sword(LASTS - 63), ingots(9)).count());
		assertEquals(5, choose(REPAIR, sword(1), ingots(9)).count());
		assertEquals(3, choose(REPAIR, sword(1), ingots(3)).count());
		assertEquals(2, choose(new AnvilOrder("iron_sword", "iron_ingot", true, 2, null, null), sword(1), ingots(9)).count());
	}

	@Test
	void whatIsChangedGoesInFirst() {
		assertEquals(List.of(new Part(1, 1), new Part(0, 2)), choose(REPAIR, ingots(2), sword(1)).parts());
		assertEquals(List.of(new Part(0, 1)), choose(NAME, plain("name_tag", 3, null)).parts());
	}

	@Test
	void somethingThatLastsLessThanFourUsesIsRepairedOneByOne() {
		Piece brittle = new Piece(new Stack("iron_sword", 1, 0, 1), 3, null, List.of(), 0, null);
		assertEquals(2, choose(REPAIR, brittle, ingots(9)).count());
	}

	@Test
	void whatIsNotWornIsNotRepaired() {
		assertRefused("ERR NOT_ALLOWED | the iron_sword you carry is as good as new | hint=use it as it is",
			choose(REPAIR, sword(LASTS), ingots(9)));
	}

	@Test
	void whatDoesNotFitIsRefused() {
		String hint = " | hint=give with= the material of the item, such as iron_ingot for iron_pickaxe; or with=enchanted_book; or, for an item that wears out, "
			+ "with= the same id as item";
		assertRefused("ERR NOT_ALLOWED | an anvil does nothing with iron_sword and dirt" + hint,
			choose(new AnvilOrder("iron_sword", "dirt", false, null, null, null), SWORD, plain("dirt", 1, null)));
		assertRefused("ERR NOT_ALLOWED | an anvil does nothing with dirt and dirt" + hint,
			choose(new AnvilOrder("dirt", "dirt", false, null, null, null), plain("dirt", 2, null)));
	}

	@Test
	void whatIsNotCarriedCannotBeUsedUp() {
		String hint = " that may be used up | hint=get what is missing first; only things that have no name are used up";
		assertRefused("ERR NO_ITEM | you carry no iron_ingot" + hint, choose(REPAIR, SWORD, plain("iron_ingot", 5, "mine")));
		assertRefused("ERR NO_ITEM | you carry no second iron_sword" + hint, choose(JOIN, SWORD));
		assertRefused("ERR NO_ITEM | you carry no enchanted_book with mending" + hint,
			choose(new AnvilOrder("iron_sword", "enchanted_book", false, null, "mending", null), SWORD, book(null, "sharpness:1")));
	}

	@Test
	void theBetterOfTwoIsKeptAndThePlainestIsUsedUp() {
		assertChosen(1, 2, 1, "carried=3", choose(JOIN, sword(200), sword(20, "sharpness:1"), sword(30)));
		assertChosen(0, 1, 1, "carried=2", choose(JOIN, sword("mine", 20), sword(30), sword(200, "sharpness:1")));
	}

	@Test
	void theOneWithANameIsKept() {
		assertChosen(1, 0, 1, "carried=1", choose(JOIN, sword(200, "sharpness:1"), sword("mine", 20)));
		assertRefused("ERR NO_ITEM | you carry no second iron_sword that may be used up | hint=get what is missing first; only things that have no name are used up",
			choose(JOIN, sword("mine", 20), sword("yours", 20)));
	}

	@Test
	void theOnlyKindOfBookIsUsed() {
		assertChosen(0, 1, 1, "carried=2", choose(BOOK, SWORD, book(null, "sharpness:1"), book(null, "sharpness:1"), book("mine", "mending:1")));
	}

	@Test
	void ofSeveralKindsOfBooksTheAiHasToSayWhich() {
		assertRefused("ERR NOT_ALLOWED | you carry several kinds of enchanted_book: sharpness:1; looting:2,mending:1"
			+ " | hint=choose the book that you want, and call it again with enchantment= what that one holds, written as in this list, "
			+ "for example enchantment=sharpness:1",
			choose(BOOK, SWORD, book(null, "sharpness:1"), book(null, "looting:2", "mending:1")));
		for (String enchantment : List.of("mending", "minecraft:mending")) {
			assertChosen(0, 2, 1, "carried=2", choose(new AnvilOrder("iron_sword", "enchanted_book", false, null, enchantment, null), SWORD,
				book(null, "sharpness:1"), book(null, "looting:2", "mending:1")));
		}
	}

	private static Choice chooseBook(String enchantment, Piece... books) {
		return choose(new AnvilOrder("iron_sword", "enchanted_book", false, null, enchantment, null),
			Stream.concat(Stream.of(SWORD), Stream.of(books)).toArray(Piece[]::new));
	}

	@Test
	void ofBooksWithTheEnchantmentThePlainestIsUsed() {
		assertChosen(0, 2, 1, "carried=3", chooseBook("sharpness", book(null, "mending:1", "sharpness:5", "unbreaking:3"), book(null, "sharpness:1"),
			book(null, "looting:2", "sharpness:1")));
	}

	@Test
	void ofBooksThatAreAsPlainTheAiHasToSayWhich() {
		Piece three = book(null, "sharpness:3");
		Piece five = book(null, "sharpness:5");
		assertRefused("ERR NOT_ALLOWED | you carry several kinds of enchanted_book: sharpness:3; sharpness:5"
			+ " | hint=choose the book that you want, and call it again with enchantment= what that one holds, written as in this list, "
			+ "for example enchantment=sharpness:3", chooseBook("sharpness", three, five, book(null, "looting:2", "sharpness:1")));
		assertChosen(0, 2, 1, "carried=2", chooseBook("sharpness:5", three, five));
		assertChosen(0, 2, 1, "carried=2", chooseBook("minecraft:sharpness:5", three, five));
		assertRefused("ERR NO_ITEM | you carry no enchanted_book with sharpness:4 that may be used up"
			+ " | hint=get what is missing first; only things that have no name are used up", chooseBook("sharpness:4", three, five));
	}

	/** No single enchantment tells these apart, but what the refusal lists does. */
	@Test
	void aBookCanBeNamedByAllThatItHolds() {
		Piece[] books = {book(null, "looting:2", "mending:1"), book(null, "looting:2", "sharpness:1"), book(null, "mending:1", "sharpness:1")};
		assertRefused("ERR NOT_ALLOWED | you carry several kinds of enchanted_book: looting:2,mending:1; looting:2,sharpness:1"
			+ " | hint=choose the book that you want, and call it again with enchantment= what that one holds, written as in this list, "
			+ "for example enchantment=looting:2,mending:1", chooseBook("looting", books));
		assertChosen(0, 2, 1, "carried=3", chooseBook("looting:2,sharpness:1", books));
		assertChosen(0, 3, 1, "carried=3", chooseBook("sharpness, minecraft:mending", books));
	}

	@Test
	void ofTwoBooksBothHaveTheEnchantment() {
		AnvilOrder order = new AnvilOrder("enchanted_book", "enchanted_book", false, null, "sharpness", null);
		assertChosen(1, 2, 1, "carried=3", choose(order, book(null, "looting:2", "mending:1"), book(null, "sharpness:1"), book(null, "sharpness:1")));
	}

	@Test
	void whatHasNoNameYetIsNamedFirst() {
		assertChosen(1, -1, 0, "has_name=0", choose(NAME, plain("name_tag", 1, "Daisy"), plain("name_tag", 4, null)));
		assertChosen(1, -1, 0, "has_name=3", choose(NAME, plain("name_tag", 3, "Bessie"), plain("name_tag", 1, "Daisy"), plain("dirt", 1, "Bessie")));
	}

	@Test
	void whatHasTheNameAlreadyIsRefused() {
		assertRefused("ERR NOT_ALLOWED | the name_tag you carry is called that already | hint=use it as it is, or give another name",
			choose(NAME, plain("name_tag", 1, "Bessie")));
	}

	@Test
	void theNameThatItHasStaysWithoutAnotherOne() {
		assertEquals("Bessie", AnvilRules.name(NAME, plain("name_tag", 1, "Daisy")));
		assertEquals("mine", AnvilRules.name(REPAIR, sword("mine", 50)));
		assertEquals("", AnvilRules.name(REPAIR, SWORD));
	}

	@Test
	void whatIsTooExpensiveIsRefusedWithItsCost() {
		assertEquals("ERR NOT_ALLOWED | it would cost 47 levels, which is too expensive for an anvil"
			+ " | hint=put this iron_sword into a chest first, then call it again for another one that was never repaired or enchanted at an anvil, for example "
			+ "a newly crafted one; each repair and each enchantment at an anvil makes the next one for the same item cost more",
			AnvilRules.useless(REPAIR, SWORD, null, 47).text());
	}

	@Test
	void aNameThatChangesNothingIsRefused() {
		assertEquals("ERR NOT_ALLOWED | the name_tag you carry is called that already | hint=use it as it is, or give another name",
			AnvilRules.useless(NAME, plain("name_tag", 1, null), null, 0).text());
		assertNull(AnvilRules.useless(NAME, plain("name_tag", 1, null), plain("name_tag", 1, "Bessie"), 1));
	}

	@Test
	void onlyMoreUsesOrOtherEnchantmentsAreAChange() {
		String nothing = "ERR NOT_ALLOWED | enchanted_book would change nothing about the iron_sword"
			+ " | hint=use a book with an enchantment that fits the item and goes with its other enchantments, and that the item lacks, has at a lower level, "
			+ "or has at the same level, which gives the next level up to the highest";
		assertEquals(nothing, AnvilRules.useless(BOOK, SWORD, null, 0).text());
		assertEquals(nothing, AnvilRules.useless(BOOK, SWORD, sword("Edge", 50), 3).text());
		assertNull(AnvilRules.useless(BOOK, SWORD, sword(50, "sharpness:1"), 3));
		assertNull(AnvilRules.useless(REPAIR, SWORD, sword(112), 1));
		assertEquals("ERR NOT_ALLOWED | iron_sword would change nothing about the iron_sword | hint=keep both, and join them when they are worn",
			AnvilRules.useless(JOIN, sword(LASTS), null, 0).text());
	}

	@Test
	void twoBooksMakeABetterOneOrNothing() {
		AnvilOrder order = new AnvilOrder("enchanted_book", "enchanted_book", false, null, null, null);
		assertNull(AnvilRules.useless(order, book(null, "sharpness:1"), book(null, "sharpness:2"), 2));
		assertEquals("ERR NOT_ALLOWED | enchanted_book would change nothing about the enchanted_book"
			+ " | hint=use a book with an enchantment that fits the item and goes with its other enchantments, and that the item lacks, has at a lower level, "
			+ "or has at the same level, which gives the next level up to the highest",
			AnvilRules.useless(order, book(null, "mending:1"), book(null, "mending:1"), 2).text());
	}

	@Test
	void aLevelThatIsTooLowIsRefused() {
		Choice two = choose(REPAIR, sword(100), ingots(2));
		assertNull(AnvilRules.tooExpensive(two, 3, 3, false));
		assertNull(AnvilRules.tooExpensive(two, 3, 0, true));
		assertEquals("ERR NOT_ALLOWED | its cost in levels is 3, and you have 2"
			+ " | hint=get experience first, for example with attack on mobs, mine on coal_ore or smelt; or call it with a lower count, which costs less", AnvilRules.tooExpensive(two, 3, 2, false).text());
		assertEquals("ERR NOT_ALLOWED | its cost in levels is 3, and you have 2 | hint=get experience first, for example with attack on mobs, mine on coal_ore or smelt",
			AnvilRules.tooExpensive(choose(JOIN, SWORD, SWORD), 3, 2, false).text());
	}

	@Test
	void theOfferTellsWhatComesOutAndWhatItTakes() {
		Choice choice = choose(REPAIR, SWORD, ingots(2));
		assertEquals("OK done=false item=iron_sword uses=174 enchantments=sharpness:1 uses_now=50 costs_levels=2 level=12 takes=iron_ingot n=2 carried=2",
			AnvilRules.offered(REPAIR, choice, SWORD, sword(174, "sharpness:1"), 2, 12).text());
		Piece tag = plain("name_tag", 1, null);
		assertEquals("OK done=false item=name_tag named=true costs_levels=1 level=12 has_name=0",
			AnvilRules.offered(NAME, choose(NAME, tag), tag, plain("name_tag", 1, "Bessie"), 1, 12).text());
	}

	@Test
	void theReplyTellsWhatWasDoneAndHowTheAnvilIs() {
		Choice choice = choose(REPAIR, SWORD, ingots(2));
		assertEquals("OK done=true item=iron_sword uses=174 level=10 took=iron_ingot n=2 anvil=anvil",
			AnvilRules.done(REPAIR, choice, sword(174), 10, "anvil", false).text());
		assertEquals("OK done=true item=iron_sword uses=174 level=10 took=iron_ingot n=2 anvil=chipped_anvil damaged=true",
			AnvilRules.done(REPAIR, choice, sword(174), 10, "chipped_anvil", true).text());
		assertEquals("OK done=true item=name_tag named=true level=11 anvil=broken",
			AnvilRules.done(NAME, choose(NAME, plain("name_tag", 1, null)), plain("name_tag", 1, "Bessie"), 11, null, false).text());
	}

	@Test
	void whatComesOutNeedsRoom() {
		assertEquals("ERR NOT_ALLOWED | there is no room in the inventory for the name_tag | hint=make room with drop, then call it again",
			BenchRules.noRoom(plain("name_tag", 1, "Bessie")).text());
	}

	@Test
	void anErrorAfterTakingItSaysWhatIsKnown() {
		assertEquals("you took what came out, so it may be done already; it is not if anvil without apply still says carried=2",
			BenchRules.unconfirmed("anvil", choose(REPAIR, SWORD, ingots(2))));
		assertEquals("before that it was done: iron_sword uses=174 enchantments=sharpness:1", BenchRules.confirmed(sword(174, "sharpness:1")));
	}
}
