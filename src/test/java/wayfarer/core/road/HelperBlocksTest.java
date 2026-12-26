package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HelperBlocksTest {
	private static final List<String> KINDS = List.of("cobblestone", "andesite", "dirt", "oak_log");
	private static final Map<String, Integer> TICKS = Map.of("cobblestone", 200, "andesite", 200, "dirt", 15, "oak_log", 60);

	@Test
	void whatIsGoneTheSoonestIsTaken() {
		check("dirt", Map.of("cobblestone", 9, "oak_log", 9, "dirt", 1));
		check("oak_log", Map.of("cobblestone", 9, "oak_log", 9));
	}

	@Test
	void ofTwoThatTakeEquallyLongTheFirstIsTaken() {
		check("cobblestone", Map.of("andesite", 9, "cobblestone", 9));
	}

	@Test
	void whatCannotBeSparedIsNotTaken() {
		check("cobblestone", Map.of("cobblestone", 1, "oak_log", 0, "dirt", 0));
		check(null, Map.of("dirt", 0));
	}

	@Test
	void withoutAFittingBlockThereIsNone() {
		check(null, Map.of("oak_planks", 9));
	}

	@Test
	void allKindsCountTogether() {
		assertEquals(5, blocks(Map.of("cobblestone", 3, "dirt", 2, "oak_planks", 9)).all());
		assertEquals(0, blocks(Map.of()).all());
	}

	private static HelperBlocks blocks(Map<String, Integer> spare) {
		return new HelperBlocks(KINDS, id -> spare.getOrDefault(id, 0));
	}

	private static void check(String expected, Map<String, Integer> spare) {
		assertEquals(Optional.ofNullable(expected), blocks(spare).choose(TICKS::get));
	}
}
