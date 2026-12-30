package wayfarer.core.farming;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WishTest {
	@Test
	void withoutAnItemOnlyWhatIsHarvestedIsPlantedAgain() {
		assertNull(Wish.refusal(null, false));
		assertEquals(new Wish(null, true, false), Wish.of(null, false));
	}

	@Test
	void anItemIsPlantedWhereverTheGroundIsEmpty() {
		assertNull(Wish.refusal("potato", true));
		assertEquals(new Wish(Crop.POTATOES, true, true), Wish.of("potato", true));
		assertNull(Wish.refusal("minecraft:wheat_seeds", false));
		assertEquals(new Wish(Crop.WHEAT, true, false), Wish.of("minecraft:wheat_seeds", false));
	}

	@Test
	void noneLeavesTheGroundEmpty() {
		assertNull(Wish.refusal("none", false));
		assertEquals(new Wish(null, false, false), Wish.of("none", false));
	}

	@Test
	void whatAnEarlierCallHasHarvestedGivesWayToWhatIsNamedNowWhenItsSeedsAreGone() {
		assertTrue(Wish.of(null, false).goesOnWith(true));
		assertTrue(Wish.of(null, false).goesOnWith(false));
		assertTrue(Wish.of("carrot", false).goesOnWith(true));
		assertFalse(Wish.of("carrot", false).goesOnWith(false));
		assertFalse(Wish.of("none", false).goesOnWith(true));
	}

	@Test
	void whatLeavesNothingToDoIsRefused() {
		String refused = "ERR INVALID_ARGUMENT | leave_ripe=true with nothing to plant leaves nothing to do | hint=name in plant what to plant, one of these: "
			+ "wheat_seeds, carrot, potato, beetroot_seeds, nether_wart; or leave out leave_ripe to harvest";
		assertEquals(refused, Wish.refusal(null, true).text());
		assertEquals(refused, Wish.refusal("none", true).text());
	}

	@Test
	void whatIsNoCropIsRefusedAndACropIsNamedByItsItem() {
		assertEquals("ERR INVALID_ARGUMENT | carrots is planted with the item carrot | hint=write plant=carrot", Wish.refusal("carrots", false).text());
		assertEquals("ERR INVALID_ARGUMENT | farm does not plant melon_seeds | hint=write one of these: wheat_seeds, carrot, potato, beetroot_seeds, nether_wart, none; "
			+ "place anything else with place_block", Wish.refusal("melon_seeds", false).text());
	}
}
