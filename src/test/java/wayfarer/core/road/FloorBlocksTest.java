package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FloorBlocksTest {
	@Test
	void onTheGroundTheNaturalOnesComeFirst() {
		List<Boolean> natural = FloorBlocks.ON_GROUND.stream().map(NaturalBlocks.ALL::contains).toList();
		assertEquals(List.of(true, true, true, true, true, true, true, true, true, false, false), natural);
		assertEquals(Set.copyOf(FloorBlocks.ALL), Set.copyOf(FloorBlocks.ON_GROUND));
	}

	@Test
	void whatTheFireballOfAGhastDestroysHangsOnlyWithoutAnyOther() {
		assertEquals(List.of("dirt", "netherrack"), FloorBlocks.ALL.subList(FloorBlocks.ALL.size() - 2, FloorBlocks.ALL.size()));
	}

	@Test
	void aBlockIsLikeWhatItDrops() {
		assertEquals("cobblestone", FloorBlocks.like("stone"));
		assertEquals("dirt", FloorBlocks.like("grass_block"));
		assertEquals("diorite", FloorBlocks.like("diorite"));
	}
}
