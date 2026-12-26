package wayfarer.core.road;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HelperBlocksTest {
	private static final List<String> KINDS = List.of("cobblestone", "andesite", "dirt", "oak_log");
	private static final Map<String, Integer> TICKS = Map.of("cobblestone", 200, "andesite", 200, "dirt", 15, "oak_log", 60);

	@Test
	void whatIsGoneTheSoonestIsTaken() {
		check("dirt", Set.of(), "cobblestone", "oak_log", "dirt");
		check("oak_log", Set.of(), "cobblestone", "oak_log");
	}

	@Test
	void ofTwoThatTakeEquallyLongTheFirstIsTaken() {
		check("cobblestone", Set.of(), "andesite", "cobblestone");
	}

	@Test
	void whatIsNeededForSomethingElseComesLast() {
		check("cobblestone", Set.of("dirt", "oak_log"), "cobblestone", "oak_log", "dirt");
		check("dirt", Set.of("dirt", "oak_log"), "oak_log", "dirt");
	}

	@Test
	void withoutAFittingBlockThereIsNone() {
		check(null, Set.of(), "oak_planks");
	}

	private static void check(String expected, Set<String> kept, String... carried) {
		assertEquals(Optional.ofNullable(expected), new HelperBlocks(KINDS, kept).choose(List.of(carried)::contains, TICKS::get));
	}
}
