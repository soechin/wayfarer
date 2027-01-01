package wayfarer.core.breaking;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.ItemDetails;
import wayfarer.core.observe.ItemList;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolRulesTest {
	private static final ToolWish FORTUNE = new ToolWish("diamond_pickaxe", "fortune");
	private static final List<ItemList.Item> TOOLS = List.of(
		new ItemList.Item("diamond_pickaxe", 1, 900, ItemList.Place.INVENTORY, new ItemDetails(null, List.of("silk_touch:1"), null)),
		new ItemList.Item("stone_axe", 1, 131, ItemList.Place.INVENTORY));
	private static final String CARRIED = "; the tools you carry are diamond_pickaxe uses=900 enchantments=silk_touch:1; stone_axe uses=131"
		+ " | hint=give tool and enchantment of one of these that is good enough, or get one first";

	@Test
	void whatIsNoToolIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | stick is no tool | hint=write the id of a pickaxe, axe, shovel, hoe, sword or shears, such as diamond_pickaxe,"
			+ " or leave tool out for the best one", ToolRules.noTool("stick").text());
	}

	@Test
	void forAToolThatIsNotCarriedThoseAreNamedThatAre() {
		assertEquals("ERR NO_ITEM | you carry no diamond_pickaxe with fortune" + CARRIED, ToolRules.missing(FORTUNE, TOOLS).text());
	}

	@Test
	void whoCarriesNoToolAtAllIsToldSo() {
		assertEquals("ERR NO_ITEM | you carry no diamond_pickaxe with fortune, and no other tool | hint=get such a tool first,"
			+ " or leave tool and enchantment out for a block that drops something by hand",
			ToolRules.missing(FORTUNE, List.of()).text());
	}

	@Test
	void aToolThatGetsNothingOutOfTheBlockIsRefusedWithTheOneItTakes() {
		ToolWish axe = new ToolWish("stone_axe", null);
		assertEquals("ERR NO_ITEM | with your stone_axe, diamond_ore would break and drop nothing; it takes iron_pickaxe or better" + CARRIED,
			ToolRules.noDrop(axe, "diamond_ore", "iron_pickaxe", TOOLS).text());
		assertEquals("ERR NO_ITEM | with your stone_axe, other:ore would break and drop nothing" + CARRIED, ToolRules.noDrop(axe, "other:ore", null, TOOLS).text());
	}

	@Test
	void whatABlockThatIsGoneWouldHaveTakenIsTold() {
		assertEquals("without iron_pickaxe or better, diamond_ore drops nothing of its own", ToolRules.lost("diamond_ore", "iron_pickaxe"));
		assertEquals("with what you carry, other:ore drops nothing of its own", ToolRules.lost("other:ore", null));
	}

	@Test
	void aToolThatBreaksNothingIsRefused() {
		assertEquals("ERR NOT_ALLOWED | your iron_sword cannot break stone | hint=leave tool and enchantment out, so that you take what can break it",
			ToolRules.breaksNothing(new ToolWish("iron_sword", null), "stone").text());
	}
}
