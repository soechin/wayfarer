package wayfarer.core.trading;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemDetails;
import wayfarer.core.trading.Offer.Cost;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfferTest {
	private static final ItemDetails PLAIN = new ItemDetails(null, List.of(), null);
	private static final Goods SWORD = new Goods("iron_sword", 1, 1, new ItemDetails(null, List.of("sharpness:2", "unbreaking:1"), null));
	private static final Goods ARROWS = new Goods("tipped_arrow", 5, 64, new ItemDetails("healing", List.of(), null));

	@Test
	void whatAPotionHoldsAndTheEnchantmentsAreInBrackets() {
		assertEquals("bread:12", plain("bread", 6, 64).text(2));
		assertEquals("tipped_arrow[healing]:5", ARROWS.text(1));
		assertEquals("iron_sword[sharpness:2,unbreaking:1]:3", SWORD.text(3));
	}

	@Test
	void theIdOrOneOfTheEnchantmentsIsEnoughToNameIt() {
		for (String name : List.of("iron_sword", "iron_sword[sharpness:2,unbreaking:1]", "iron_sword[sharpness:2]", "iron_sword[unbreaking]")) {
			assertTrue(SWORD.isMeantBy(name), name);
		}
		for (String name : List.of("sword", "iron_sword[sharpness:1]", "iron_sword[sharp]", "stone_sword[unbreaking]")) assertFalse(SWORD.isMeantBy(name), name);
		assertTrue(ARROWS.isMeantBy("tipped_arrow[healing]"));
		assertFalse(ARROWS.isMeantBy("tipped_arrow[poison]"));
	}

	@Test
	void whatRunsOutFirstLimitsHowOftenItCanBePaid() {
		assertEquals(3, offer(SWORD, cost("emerald", 5, 19), cost("book", 1, 64)).payable());
		assertEquals(2, offer(SWORD, cost("emerald", 5, 19), cost("book", 1, 2)).payable());
	}

	/** The smallest of the three: what one slot holds of each thing to pay, and what the mouse holds of what comes out. */
	@Test
	void theSlotsLimitHowManyTradesAreDoneAtOnce() {
		Offer bread = offer(plain("bread", 6, 64), cost("emerald", 1, 64));
		assertEquals(4, bread.atOnce(4));
		assertEquals(10, bread.atOnce(16));
		assertEquals(3, offer(plain("emerald", 1, 64), cost("wheat", 20, 64)).atOnce(16));
		assertEquals(2, offer(plain("bread", 1, 64), cost("emerald", 1, 64), new Cost(plain("ender_pearl", 8, 16), 16)).atOnce(16));
		assertEquals(1, offer(SWORD, cost("emerald", 1, 64)).atOnce(16));
	}

	/** A data pack can give more than one stack at once. */
	@Test
	void oneTradeIsAlwaysDone() {
		assertEquals(1, offer(plain("bread", 99, 64), cost("emerald", 1, 64)).atOnce(5));
	}

	@Test
	void itIsAsGoodAsBeforeUnlessItCostsMoreOrIsAnotherOne() {
		Offer chosen = offer(SWORD, cost("emerald", 5, 19));
		assertTrue(new Offer(SWORD, List.of(cost("emerald", 5, 3)), 1).isAsGoodAs(chosen));
		assertTrue(offer(SWORD, cost("emerald", 4, 19)).isAsGoodAs(chosen));
		assertFalse(offer(SWORD, cost("emerald", 6, 19)).isAsGoodAs(chosen));
		assertFalse(offer(SWORD, cost("diamond", 5, 19)).isAsGoodAs(chosen));
		assertFalse(offer(ARROWS, cost("emerald", 5, 19)).isAsGoodAs(chosen));
	}

	private static Goods plain(String id, int count, int stack) {
		return new Goods(id, count, stack, PLAIN);
	}

	private static Cost cost(String id, int count, int carried) {
		return new Cost(plain(id, count, 64), carried);
	}

	private static Offer offer(Goods gives, Cost... price) {
		return new Offer(gives, List.of(price), 12);
	}
}
