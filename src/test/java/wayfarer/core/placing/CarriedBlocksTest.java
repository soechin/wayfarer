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
}
