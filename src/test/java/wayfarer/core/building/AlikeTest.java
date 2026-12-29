package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.placing.WantedBlock;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlikeTest {
	@Test
	void anItemDoesForItself() {
		assertEquals(List.of("stone"), Alike.of("stone"));
	}

	@Test
	void dirtAndGrassDoForEachOther() {
		assertEquals(List.of("dirt", "grass_block"), Alike.of("dirt"));
		assertEquals(List.of("grass_block", "dirt"), Alike.of("grass_block"));
		for (String wanted : List.of("dirt", "grass_block")) {
			assertTrue(isThere(wanted, "dirt", "dirt", Map.of()));
			assertTrue(isThere(wanted, "grass_block", "grass_block", Map.of("snowy", "true")));
			assertFalse(isThere(wanted, "stone", "stone", Map.of()));
		}
	}

	@Test
	void theBlockIsThereWithTheIdOfTheBlockOrOfItsItem() {
		assertTrue(isThere("stone", "stone", "stone", Map.of()));
		assertFalse(isThere("stone", "granite", "granite", Map.of()));
		assertTrue(isThere("torch", "torch", "torch", Map.of()));
		assertTrue(isThere("torch", "wall_torch", "torch", Map.of("facing", "south")));
		assertFalse(isThere("wall_torch", "torch", "torch", Map.of()));
	}

	@Test
	void aPlantThatHasGrownOnIsTheOneThatWasPlaced() {
		assertEquals("stone", Alike.placedAs("stone"));
		for (String plant : List.of("weeping_vines", "twisting_vines", "cave_vines", "kelp")) {
			assertEquals(plant, Alike.placedAs(plant));
			assertEquals(plant, Alike.placedAs(plant + "_plant"));
			for (String wanted : List.of(plant, plant + "_plant")) assertTrue(isThere(wanted, plant, plant, Map.of("age", "7")), wanted);
		}
	}

	@Test
	void bambooIsThereFromWhenItIsPlanted() {
		for (String wanted : List.of("bamboo", "bamboo_sapling")) {
			for (String there : List.of("bamboo", "bamboo_sapling")) assertTrue(isThere(wanted, Alike.placedAs(there), "bamboo", Map.of()), wanted + " as " + there);
		}
		assertFalse(isThere("bamboo", Alike.placedAs("bamboo_block"), "bamboo_block", Map.of()));
	}

	@Test
	void whatIsAskedForOfHowItStandsHasToBeSo() {
		assertTrue(isThere("oak_stairs[facing=east]", "oak_stairs", "oak_stairs", Map.of("facing", "east", "half", "top")));
		assertFalse(isThere("oak_stairs[facing=west]", "oak_stairs", "oak_stairs", Map.of("facing", "east", "half", "top")));
	}

	@Test
	void theOtherHalfOfADoorIsNotTheDoor() {
		assertTrue(isThere("oak_door", "oak_door", "oak_door", Map.of("half", "lower")));
		assertFalse(isThere("oak_door", "oak_door", "oak_door", Map.of("half", "upper")));
		assertTrue(isThere("red_bed", "red_bed", "red_bed", Map.of("part", "foot")));
		assertFalse(isThere("red_bed", "red_bed", "red_bed", Map.of("part", "head")));
	}

	private static boolean isThere(String wanted, String id, String item, Map<String, String> state) {
		return Alike.isThere(WantedBlock.parse(wanted), id, item, state);
	}
}
