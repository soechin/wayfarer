package wayfarer.core.placing;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WantedBlockTest {
	private static final WantedBlock STAIRS = WantedBlock.parse("oak_stairs[facing=east,half=top]");

	@Test
	void readsABlockAsInCommands() {
		assertEquals(new WantedBlock("dirt", Map.of()), WantedBlock.parse("dirt"));
		assertEquals(new WantedBlock("dirt", Map.of()), WantedBlock.parse("minecraft:dirt"));
		assertEquals(new WantedBlock("oak_stairs", Map.of("facing", "east", "half", "top")), STAIRS);
		assertEquals(STAIRS, WantedBlock.parse("minecraft:oak_stairs [Facing = EAST, half = top]"));
	}

	@Test
	void doesNotReadWhatIsWrittenInAnotherWay() {
		for (String text : List.of("oak_stairs[facing=east", "oak_stairs[facing]", "oak_stairs[]", "[facing=east]", "oak_stairs[facing=east]top")) {
			assertNull(WantedBlock.parse(text), text);
		}
	}

	@Test
	void matchesOnlyByWhatItNames() {
		assertTrue(STAIRS.matches(stairs("east", "top")));
		assertFalse(STAIRS.matches(stairs("east", "bottom")));
		assertTrue(WantedBlock.parse("oak_stairs").matches(stairs("east", "bottom")));
	}

	@Test
	void tellsOnlyWhatItNames() {
		assertEquals("oak_stairs[facing=west]", WantedBlock.parse("oak_stairs[facing=east]").describe("oak_stairs", stairs("west", "top")));
		assertEquals("oak_stairs", WantedBlock.parse("oak_stairs").describe("oak_stairs", stairs("west", "top")));
	}

	@Test
	void saysThatABlockHasNoSuchProperty() {
		assertEquals("oak_stairs has no axis; it has facing, half", WantedBlock.parse("oak_stairs[axis=x]").unknown(List.of("facing", "half")));
		assertEquals("dirt has no facing", WantedBlock.parse("dirt[facing=east]").unknown(List.of()));
	}

	@Test
	void aPropertyThatTheBlockHasIsKnown() {
		assertNull(WantedBlock.parse("oak_stairs[half=top]").unknown(List.of("facing", "half")));
	}

	@Test
	void listsWhatThereIsToChooseFrom() {
		assertEquals("from where you stand, oak_stairs can only get facing=west,half=top or facing=west,half=bottom",
			STAIRS.instead(List.of(stairs("west", "top"), Map.of(), stairs("west", "bottom"), stairs("west", "top"))));
	}

	/** A torch on the floor has no facing, but one on a wall has. */
	@Test
	void saysWhenThereIsNothingToChooseFrom() {
		assertEquals("from where you stand, torch gets no facing", WantedBlock.parse("torch[facing=east]").instead(List.of(Map.of())));
	}

	@Test
	void saysWhatTheItemWouldBecomeInstead() {
		assertEquals("from where you stand, oak_wall_sign would become oak_sign", WantedBlock.parse("oak_wall_sign").becomes(List.of("oak_sign")));
	}

	private static Map<String, String> stairs(String facing, String half) {
		Map<String, String> state = new LinkedHashMap<>();
		state.put("facing", facing);
		state.put("half", half);
		return state;
	}
}
