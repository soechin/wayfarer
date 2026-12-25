package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.enchanting.Enchanting;
import wayfarer.core.result.Count;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code enchant}: list what an enchanting table offers for an item, or take one of the offers, and answer when the player has the item back. */
public final class EnchantTool {
	/** Vanilla: more bookshelves than that change nothing ({@code EnchantmentHelper.getEnchantmentCost}). */
	private static final int MOST_SHELVES = 15;
	/** Derived: with that many, the last offer always needs twice as many levels (the same). */
	private static final int HIGHEST_LEVEL = 2 * MOST_SHELVES;

	private EnchantTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Enchanting enchanting = new Enchanting(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("enchanting table x"));
		props.add("y", Args.integerSchema("enchanting table y"));
		props.add("z", Args.integerSchema("enchanting table z"));
		props.add("item", Args.textSchema("id of the item to enchant, such as iron_sword, bow or book"));
		props.add("option", Args.integerSchema("number of the offer to take, 1 to " + Enchanting.OPTIONS + "; leave it out to only see the offers"));
		registry.register("enchant",
			"Enchants an item at an enchanting_table, for levels of your experience and lapis_lazuli. It takes tools, weapons, armor and books, for "
				+ "example iron_pickaxe, bow or diamond_chestplate; a book becomes an enchanted_book. It takes only items that have no "
				+ "enchantment yet. To add an enchantment to an item that has one, or to one that the table refuses, for example shears, flint_and_steel, a "
				+ "shield or an elytra, call anvil and give with=enchanted_book. " + BenchText.reach("enchanting_table") + BenchText.INVENTORY
				+ "Call it without option first: it lists what the table offers for the item, and nothing is spent. When you want one of the offers, call "
				+ "it with the same arguments and the option= of that offer. "
				+ "Each offer has needs_level= the level that you need, costs_levels= and costs_lapis= what it takes from you, and shows= one enchantment "
				+ "that the item gets; it can get more. The reply also has level= and lapis= what you have, and bookshelves= how many count for the "
				+ "table. With option it has enchantments= every enchantment that the item got. "
				+ "Of several of the kind it takes the least worn one. " + BenchText.ANOTHER
				+ "The same item gets the same offers until you enchant something or the bookshelves change. When you want stronger enchantments, place "
				+ "up to " + MOST_SHELVES + " blocks of bookshelf: they raise needs_level= of the offers, which is " + HIGHEST_LEVEL + " for the last one with all "
				+ MOST_SHELVES + ". A bookshelf counts two blocks away from the table to the side, as high as the table or one block higher, with air in between. "
				+ "When an error says that the item may be enchanted already, call enchant without option. When that still tells the lapis= in the error, "
				+ "call it with option again. A lower lapis=, or an error that the item is enchanted already or that you carry none, means that it is done.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "option"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.text(args, "item");
				Integer option = Args.optionalInteger(args, "option");
				ToolResult refused = Count.refusal("option", option, Enchanting.OPTIONS);
				if (refused != null) return refused;
				return ActionCall.run("using an enchanting table", cancelled, stop -> enchanting.start(pos, item, option, stop));
			});
	}
}
