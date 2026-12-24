package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockKindTest {
	private static final Map<String, String> USUAL_DOOR = door("north", "lower", "false");

	@Test
	void aBlockWithoutPropertiesIsItsId() {
		assertEquals("stone", BlockKind.text("stone", Map.of(), Map.of()));
	}

	@Test
	void whatIsNotAsUsualIsTold() {
		assertEquals("oak_door[facing=east,open=true]", BlockKind.text("oak_door", door("east", "lower", "true"), USUAL_DOOR));
	}

	@Test
	void whatIsAsUsualIsLeftOut() {
		assertEquals("oak_door", BlockKind.text("oak_door", USUAL_DOOR, USUAL_DOOR));
	}

	@Test
	void theDistanceOfLeavesIsNotTold() {
		assertEquals("oak_leaves", BlockKind.text("oak_leaves", Map.of("distance", "2"), Map.of("distance", "7")));
	}

	private static Map<String, String> door(String facing, String half, String open) {
		Map<String, String> door = new LinkedHashMap<>();
		door.put("facing", facing);
		door.put("half", half);
		door.put("open", open);
		return door;
	}
}
