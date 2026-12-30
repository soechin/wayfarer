package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolWishTest {
	private static final List<String> FORTUNE = List.of("fortune:3");

	@Test
	void leftOutItIsAnyTool() {
		assertTrue(new ToolWish(null, null).isAny());
		assertTrue(ToolWish.ANY.fits("stone_axe", List.of()));
		assertFalse(new ToolWish("stone_axe", null).isAny());
		assertFalse(new ToolWish(null, "fortune").isAny());
	}

	@Test
	void theKindHasToBeTheSame() {
		for (String id : List.of("diamond_pickaxe", "minecraft:diamond_pickaxe", " diamond_pickaxe")) {
			assertTrue(new ToolWish(id, null).fits("diamond_pickaxe", FORTUNE), id);
			assertFalse(new ToolWish(id, null).fits("iron_pickaxe", FORTUNE), id);
		}
	}

	@Test
	void theEnchantmentAloneWillDo() {
		assertTrue(new ToolWish(null, "fortune").fits("iron_pickaxe", FORTUNE));
		assertFalse(new ToolWish(null, "silk_touch").fits("iron_pickaxe", FORTUNE));
	}

	@Test
	void bothHaveToFit() {
		ToolWish wish = new ToolWish("diamond_pickaxe", "fortune");
		assertTrue(wish.fits("diamond_pickaxe", FORTUNE));
		assertFalse(wish.fits("iron_pickaxe", FORTUNE));
		assertFalse(wish.fits("diamond_pickaxe", List.of("silk_touch:1")));
	}

	@Test
	void itIsToldAsItWasAskedFor() {
		assertEquals("diamond_pickaxe", new ToolWish("minecraft:diamond_pickaxe", null).text());
		assertEquals("tool with silk_touch", new ToolWish(null, "silk_touch").text());
		assertEquals("diamond_pickaxe with fortune:3", new ToolWish("diamond_pickaxe", "fortune:3").text());
	}
}
