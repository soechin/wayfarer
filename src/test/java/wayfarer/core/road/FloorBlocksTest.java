package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FloorBlocksTest {
	@Test
	void whatALaterRoadDoesNotDigAwayComesFirst() {
		List<Boolean> natural = FloorBlocks.ALL.stream().map(NaturalBlocks.ALL::contains).toList();
		assertEquals(natural.stream().sorted().toList(), natural);
	}
}
