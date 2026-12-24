package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.enchanting.Enchanting;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code enchant}: list what an enchanting table offers for an item, or take one of the offers, and answer when the player has the item back. */
public final class EnchantTool {
	private EnchantTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Enchanting enchanting = new Enchanting(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("enchanting table x"));
		props.add("y", Args.integerSchema("enchanting table y"));
		props.add("z", Args.integerSchema("enchanting table z"));
		props.add("item", Args.textSchema("id of the item, such as iron_sword or book"));
		props.add("option", Args.integerSchema("which offer to take, 1 to " + Enchanting.OPTIONS + "; leave it out to only see them"));
		registry.register("enchant",
			"Enchant a tool, a weapon, armor or a book that you carry, at an enchanting table that you see within reach of where you stand. "
				+ "Without option it only lists what the table offers for the item, which costs nothing. There are up to three offers, each with "
				+ "needs_level= the level you need, costs_levels= and costs_lapis= what it takes, and shows= one enchantment that the item gets; "
				+ "there can be more, which the game does not tell. The offers stay the same until you enchant something or the bookshelves change. "
				+ "With option it takes that offer, and the reply has enchantments= everything that the item got; a book becomes an enchanted_book. "
				+ "When something stops you right after that, such as a mob, the error says that the item may be enchanted already, and which "
				+ "lapis= would mean that it is not: call enchant without option and compare before you do it again, because the next call takes "
				+ "another one if you carry several. "
				+ "bookshelves= is how many count for the table: each raises the levels, up to 15 for level 30, when it is two blocks away to the "
				+ "side, as high as the table or one higher, with nothing in between. Does not take what you wear or have in the off hand, "
				+ "or what is enchanted already. Does not walk there or place a table. The reply also has level= and lapis= what you have.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "option"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.text(args, "item");
				Integer option = Args.optionalInteger(args, "option");
				if (option != null && (option < 1 || option > Enchanting.OPTIONS)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "option must be from 1 to " + Enchanting.OPTIONS);
				}
				return ActionCall.run("using an enchanting table", cancelled, stop -> enchanting.start(pos, item, option, stop));
			});
	}
}
