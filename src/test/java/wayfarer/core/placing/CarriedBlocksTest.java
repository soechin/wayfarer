package wayfarer.core.placing;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CarriedBlocksTest {
	@Test
	void namesWhatThereIsInstead() {
		Map<String, Integer> carried = new LinkedHashMap<>();
		carried.put("dirt", 17);
		carried.put("oak_log", 2);
		assertEquals("you carry no stone; the blocks you carry: dirt n=17, oak_log n=2", CarriedBlocks.missing("stone", carried));
	}

	@Test
	void saysWhenThereIsNoBlockAtAll() {
		assertEquals("you carry no stone, nor any other block", CarriedBlocks.missing("stone", Map.of()));
	}

	@Test
	void pointsToUseForWhatNoItemPlaces() {
		assertEquals("call use with water_bucket", CarriedBlocks.instead("water"));
		assertEquals("call use with lava_bucket", CarriedBlocks.instead("lava_bucket"));
		assertEquals("call use with flint_and_steel", CarriedBlocks.instead("fire"));
		assertNull(CarriedBlocks.instead("stone"));
	}

	@Test
	void whoCanTakeEveryBlockIsToldThatThereIsNoneOfThatName() {
		assertEquals("ERR INVALID_ARGUMENT | no item oak_plank places a block | hint=write the id of the item that places it, such as oak_planks, torch or wheat_seeds",
			CarriedBlocks.unknown("oak_plank").text());
		assertEquals("ERR INVALID_ARGUMENT | no item water places a block | hint=call use with water_bucket", CarriedBlocks.unknown("water").text());
	}

	@Test
	void aFullInventoryIsToldWithTheNextStep() {
		assertEquals("ERR NO_ITEM | there is no room in your inventory for stone | hint=call drop with something that you no longer need, then call it again",
			CarriedBlocks.noRoom("stone").text());
	}

	@Test
	void asManyAsOneLikesIsNoNumber() {
		assertEquals("0", CarriedBlocks.told(0));
		assertEquals("999999", CarriedBlocks.told(CarriedBlocks.UNLIMITED - 1));
		assertEquals("unlimited", CarriedBlocks.told(CarriedBlocks.UNLIMITED));
		assertEquals("unlimited", CarriedBlocks.told(2 * CarriedBlocks.UNLIMITED), "of dirt and grass together");
	}
}
