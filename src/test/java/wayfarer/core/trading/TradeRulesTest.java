package wayfarer.core.trading;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemDetails;
import wayfarer.core.trading.Deal.Made;
import wayfarer.core.trading.Offer.Cost;
import wayfarer.core.trading.TradeRules.Choice;
import wayfarer.core.trading.TradeRules.Stop;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TradeRulesTest {
	private static final Trader FARMER = new Trader("farmer", 2, "1,2,3");
	private static final Trader WANDERER = new Trader("wandering_trader", null, "4,5,6");
	private static final Goods EMERALD = plain("emerald", 1);
	private static final Offer WHEAT = new Offer(EMERALD, List.of(new Cost(plain("wheat", 20), 45)), 16);
	private static final Offer POTATO = new Offer(EMERALD, List.of(new Cost(plain("potato", 26), 0)), 16);
	private static final Offer BREAD = new Offer(plain("bread", 6), List.of(new Cost(EMERALD, 9)), 12);
	private static final Offer MENDING = book("mending:1", 30);
	private static final Offer EFFICIENCY = book("efficiency:3", 12);
	private static final Deal DEAL = new Deal(BREAD, 5);
	private static final Made NOTHING = new Made(0, List.of(0));
	private static final Made TWO = new Made(2, List.of(2));

	@Test
	void theListIsInTheOrderOfTheTrader() {
		assertEquals("OK trader=farmer level=2 pos=1,2,3\noffers\n- emerald n=1 price=wheat:20 left=16 can_pay=2\n- bread n=6 price=emerald:1 left=12 can_pay=9"
			+ "\n- enchanted_book n=1 enchantments=mending:1 price=emerald:30,book:1 left=12 can_pay=0", TradeRules.listed(FARMER, List.of(WHEAT, BREAD, MENDING)).text());
	}

	@Test
	void aWanderingTraderHasNoLevel() {
		assertEquals("OK trader=wandering_trader pos=4,5,6\noffers\n- bread n=6 price=emerald:1 left=12 can_pay=9", TradeRules.listed(WANDERER, List.of(BREAD)).text());
	}

	@Test
	void theOfferIsFoundByWhatItGives() {
		assertChosen(1, new Wish("bread", null, 9), WHEAT, BREAD);
		assertChosen(1, new Wish("enchanted_book[mending]", null, 1), EFFICIENCY, affordable(MENDING));
	}

	@Test
	void whatItDoesNotGiveIsRefused() {
		assertEquals("ERR NO_ITEM | the farmer at 1,2,3 does not give apple; it gives emerald, bread | hint=name one of these, or with trader another one that get_surroundings lists, "
				+ "such as trader=librarian; when you mean another farmer, go beside them with goto first",
			refused(new Wish("apple", null, 1), WHEAT, POTATO, BREAD));
	}

	@Test
	void severalWaysToGetItAreListedAndNoneIsTaken() {
		assertEquals("ERR INVALID_ARGUMENT | the farmer at 1,2,3 has several such offers: emerald:1 for wheat:20 or emerald:1 for potato:26"
			+ " | hint=say with pay what you give for it, such as pay=wheat", refused(new Wish("emerald", null, 1), WHEAT, POTATO, BREAD));
		assertEquals("ERR INVALID_ARGUMENT | the farmer at 1,2,3 has several such offers: enchanted_book[mending:1]:1 for emerald:30,book:1 or "
			+ "enchanted_book[efficiency:3]:1 for emerald:12,book:1 | hint=say which, such as item=enchanted_book[mending:1]",
			refused(new Wish("enchanted_book", null, 1), MENDING, EFFICIENCY));
	}

	@Test
	void whatIsPaidTellsThemApart() {
		assertChosen(1, new Wish("emerald", "wheat", 2), POTATO, WHEAT, BREAD);
		Offer withBooks = new Offer(BREAD.gives(), List.of(new Cost(EMERALD, 9), new Cost(plain("book", 1), 9)), 12);
		assertChosen(1, new Wish("bread", "book", 1), BREAD, withBooks);
	}

	@Test
	void whatItDoesNotTakeIsRefused() {
		assertEquals("ERR NO_ITEM | the farmer at 1,2,3 does not take carrot for that; it gives emerald:1 for wheat:20 or emerald:1 for potato:26"
			+ " | hint=leave out pay, or name what it takes", refused(new Wish("emerald", "carrot", 1), WHEAT, POTATO, BREAD));
	}

	@Test
	void thePlainOneIsMeantWhenThereIsAnEnchantedOneAsWell() {
		Offer enchanted = new Offer(new Goods("bow", 1, 1, new ItemDetails(null, List.of("power:1"), null)), List.of(new Cost(plain("emerald", 7), 64)), 3);
		assertChosen(1, new Wish("bow", null, 1), enchanted, new Offer(plain("bow", 1), List.of(new Cost(plain("emerald", 2), 64)), 12));
		assertChosen(0, new Wish("bow", null, 1), enchanted);
	}

	@Test
	void ofThoseThatDifferOnlyInTheNumbersTheCheapestIsTaken() {
		Offer dear = new Offer(plain("bread", 6), List.of(new Cost(plain("emerald", 3), 9)), 12);
		assertChosen(1, new Wish("bread", null, 1), dear, BREAD);
		assertChosen(0, new Wish("bread", null, 1), dear, new Offer(BREAD.gives(), BREAD.price(), 0));
	}

	@Test
	void whatIsSoldOutIsRefused() {
		String later = "go to another trader, or call trade again the next day: a villager that gets to its workstation makes its offers again"
			+ " up to twice a day, a wandering_trader never";
		assertEquals("ERR NO_ITEM | the farmer at 1,2,3 is sold out of bread:6 for emerald:1 | hint=" + later,
			refused(new Wish("bread", null, 1), new Offer(BREAD.gives(), BREAD.price(), 0)));
		assertEquals("ERR NO_ITEM | the farmer at 1,2,3 makes only 2 of 3 trades now: bread:6 for emerald:1 | hint=trade fewer times, or " + later,
			refused(new Wish("bread", null, 3), new Offer(BREAD.gives(), BREAD.price(), 2)));
		assertChosen(0, new Wish("bread", null, 3), new Offer(BREAD.gives(), BREAD.price(), 3));
	}

	@Test
	void tooLittleToPayWithIsRefused() {
		String hint = " | hint=trade fewer times, or get more first; renamed, enchanted and damaged items do not count";
		assertEquals("ERR NO_ITEM | you can pay for only 2 of 3 trades, emerald:1 for wheat:20 each: you carry 45 of 60 wheat" + hint,
			refused(new Wish("emerald", null, 3), WHEAT, BREAD));
		assertEquals("ERR NO_ITEM | you can pay for only 0 of 1 trades, enchanted_book[mending:1]:1 for emerald:30,book:1 each: you carry 7 of 30 emerald and 0 of 1 book"
			+ hint, refused(new Wish("enchanted_book", null, 1), MENDING));
		Offer withBooks = new Offer(MENDING.gives(), List.of(MENDING.price().getFirst(), new Cost(plain("book", 1), 3)), 12);
		assertEquals("ERR NO_ITEM | you can pay for only 0 of 2 trades, enchanted_book[mending:1]:1 for emerald:30,book:1 each: you carry 7 of 60 emerald" + hint,
			refused(new Wish("enchanted_book", null, 2), withBooks));
	}

	@Test
	void everythingThatComesOutNeedsRoom() {
		assertEquals("ERR NOT_ALLOWED | you have room for only 4 of 5 trades, bread:6 each | hint=trade fewer times, or make room with drop, then call it again",
			TradeRules.noRoom(DEAL, 4).text());
		assertNull(TradeRules.noRoom(DEAL, 5));
	}

	@Test
	void theReplyTellsWhatCameInAndWhatWasPaid() {
		assertEquals("OK got=bread n=30 carry=33 paid=emerald:5 left=7 trader=farmer level=2 pos=1,2,3",
			TradeRules.done(FARMER, DEAL, new Made(5, List.of(5)), 33).text());
		assertEquals("OK got=enchanted_book n=1 enchantments=mending:1 carry=1 paid=emerald:30,book:1 left=11 trader=wandering_trader pos=4,5,6",
			TradeRules.done(WANDERER, new Deal(MENDING, 1), new Made(1, List.of(30, 1)), 1).text());
	}

	/** Every trade can make the next one cheaper. */
	@Test
	void whatWasPaidIsNotReckonedFromThePrice() {
		assertEquals("OK got=enchanted_book n=2 enchantments=mending:1 carry=2 paid=emerald:59,book:2 left=10 trader=farmer level=2 pos=1,2,3",
			TradeRules.done(FARMER, new Deal(MENDING, 2), new Made(2, List.of(59, 2)), 2).text());
	}

	@Test
	void whyOnlyAPartWasTradedIsTold() {
		assertEquals("ERR NOT_TRADED | the server did not do more; it may not allow it, so nothing is traded | hint=call trade without item to see what is offered",
			TradeRules.partly(DEAL, NOTHING, Stop.REFUSED).text());
		assertEquals("ERR NOT_TRADED | you picked up something, and there is no room any more, so you made only 2 of 5 trades: bread:12 for emerald:2"
			+ " | hint=make room with drop, then call trade for the rest", TradeRules.partly(DEAL, TWO, Stop.NO_ROOM).text());
		assertEquals("ERR NOT_TRADED | the trader has changed its offers meanwhile, so you made only 4 of 5 trades: bread:24 for emerald:4"
			+ " | hint=call trade without item to see the offers now", TradeRules.partly(DEAL, new Made(4, List.of(4)), Stop.CHANGED).text());
	}

	@Test
	void whatFallsOnTheGroundIsTold() {
		String fell = "ERR NOT_TRADED | you picked up something, and there is no room any more for everything, so a part of it falls on the ground";
		assertEquals(fell + " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", TradeRules.falls(DEAL, NOTHING).text());
		assertEquals(fell + "; before that you made 5 of 5 trades: bread:30 for emerald:5"
				+ " | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", TradeRules.falls(DEAL, new Made(5, List.of(5))).text());
	}

	@Test
	void anErrorInBetweenSaysWhatIsKnown() {
		assertNull(TradeRules.confirmed(DEAL, NOTHING));
		assertEquals("before that you made 2 of 5 trades: bread:12 for emerald:2", TradeRules.confirmed(DEAL, TWO));
		assertEquals("you took bread:12 for emerald:2, so that may be done already; it is not if you still carry 9 emerald", TradeRules.unconfirmed(DEAL, NOTHING, BREAD, 2, 9));
		assertEquals("before that you made 2 of 5 trades: bread:12 for emerald:2; you took bread:18 for emerald:3, so that may be done already; "
			+ "it is not if you still carry 7 emerald", TradeRules.unconfirmed(DEAL, TWO, BREAD, 3, 7));
	}

	private static Goods plain(String id, int count) {
		return new Goods(id, count, 64, new ItemDetails(null, List.of(), null));
	}

	private static Offer book(String enchantment, int emeralds) {
		return new Offer(new Goods("enchanted_book", 1, 1, new ItemDetails(null, List.of(enchantment), null)),
			List.of(new Cost(plain("emerald", emeralds), 7), new Cost(plain("book", 1), 0)), 12);
	}

	private static Offer affordable(Offer offer) {
		return new Offer(offer.gives(), offer.price().stream().map(cost -> new Cost(cost.goods(), 64)).toList(), offer.left());
	}

	private static void assertChosen(int expected, Wish wish, Offer... offers) {
		Choice choice = TradeRules.choose(FARMER, wish, List.of(offers));
		assertNull(choice.refused());
		assertEquals(expected, choice.offer());
	}

	private static String refused(Wish wish, Offer... offers) {
		Choice choice = TradeRules.choose(FARMER, wish, List.of(offers));
		assertEquals(-1, choice.offer());
		return choice.refused().text();
	}
}
