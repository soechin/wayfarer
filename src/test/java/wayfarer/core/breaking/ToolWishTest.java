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
	void ofThoseThatItIsForThePlainestGoesFirst() {
		ToolWish wish = new ToolWish("iron_pickaxe", null);
		assertTrue(wish.turn(true, 0) < wish.turn(true, 1));
		assertEquals(ToolWish.ANY.turn(true, 3), ToolWish.ANY.turn(true, 0), "nothing was chosen");
	}

	@Test
	void whatIsInTheWayIsDugWithAPlainOneAndNotWithAnEnchantedOne() {
		ToolWish rest = new ToolWish("iron_pickaxe", null).forTheRest();
		assertTrue(rest.isAny());
		assertTrue(rest.turn(true, 0) < rest.turn(false, 0));
		assertTrue(rest.turn(false, 2) < rest.turn(true, 1));
		ToolWish fortune = new ToolWish(null, "fortune").forTheRest();
		assertTrue(fortune.turn(false, 0) < fortune.turn(true, 1), "chosen by its enchantment alone");
		assertEquals(ToolWish.ANY, ToolWish.ANY.forTheRest());
	}

	@Test
	void itIsToldAsItWasAskedFor() {
		assertEquals("diamond_pickaxe", new ToolWish("minecraft:diamond_pickaxe", null).text());
		assertEquals("tool with silk_touch", new ToolWish(null, "silk_touch").text());
		assertEquals("diamond_pickaxe with fortune:3", new ToolWish("diamond_pickaxe", "fortune:3").text());
	}
}
