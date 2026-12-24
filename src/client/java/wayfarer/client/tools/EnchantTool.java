package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.enchanting.Enchanting;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code enchant}: list what an enchanting table offers for an item, and answer when the player has the item back. */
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
		registry.register("enchant",
			"See what an enchanting table that you see within reach of where you stand offers for a tool, a weapon, armor or a book that you "
				+ "carry. That costs nothing, and you get the item back. There are up to three offers, each with needs_level= the level you need, "
				+ "costs_levels= and costs_lapis= what it takes, and shows= one enchantment that the item gets; there can be more, which "
				+ "the game does not tell. The offers stay the same until you enchant something or the bookshelves change. "
				+ "bookshelves= is how many count for the table: each raises the levels, up to 15 for level 30, when it is two blocks away to the "
				+ "side, as high as the table or one higher, with nothing in between. Does not take what you wear or have in the off hand, "
				+ "or what is enchanted already. Does not walk there or place a table. The reply also has level= and lapis= what you have.",
			ToolRegistry.Hints.MOVE, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.text(args, "item");
				return ActionCall.run("using an enchanting table", cancelled, stop -> enchanting.start(pos, item, stop));
			});
	}
}
