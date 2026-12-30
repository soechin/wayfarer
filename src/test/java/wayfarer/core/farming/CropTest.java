package wayfarer.core.farming;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CropTest {
	@Test
	void aCropIsKnownByItsBlockAndByWhatPlantsIt() {
		assertEquals(Crop.CARROTS, Crop.ofBlock("carrots"));
		assertEquals(Crop.CARROTS, Crop.ofSeed("carrot"));
		assertNull(Crop.ofBlock("carrot"));
		assertNull(Crop.ofSeed("carrots"));
		assertNull(Crop.ofBlock("melon_stem"));
		assertEquals("wheat_seeds, carrot, potato, beetroot_seeds, nether_wart", Crop.SEEDS);
	}

	@Test
	void eachStandsOnItsOwnGround() {
		assertEquals("farmland", Crop.WHEAT.soil());
		assertTrue(Crop.WHEAT.isTilled());
		assertEquals("soul_sand", Crop.NETHER_WART.soil());
		assertFalse(Crop.NETHER_WART.isTilled());
	}

	@Test
	void onlyWhatACropDropsIsPickedUp() {
		assertEquals(List.of("beetroot", "beetroot_seeds"), Crop.BEETROOTS.drops());
		assertEquals(List.of("potato"), Crop.POTATOES.drops());
		for (String item : List.of("wheat", "wheat_seeds", "potato", "poisonous_potato", "nether_wart")) assertTrue(Crop.gives(item), item);
		for (String item : List.of("melon_seeds", "dirt", "wheats")) assertFalse(Crop.gives(item), item);
	}
}
