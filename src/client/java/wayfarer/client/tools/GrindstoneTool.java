package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.repairing.Grindstone;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code grindstone}: tell what a grindstone makes of an item, or do it, and answer when the player has it back. */
public final class GrindstoneTool {
	private GrindstoneTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Grindstone grindstone = new Grindstone(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("grindstone x"));
		props.add("y", Args.integerSchema("grindstone y"));
		props.add("z", Args.integerSchema("grindstone z"));
		props.add("item", Args.textSchema("id of the item, such as iron_sword or enchanted_book"));
		props.add("join", Args.flagSchema("true to make one item out of two worn ones; leave it out to take the enchantments off one"));
		props.add("apply", Args.flagSchema(BenchText.APPLY));
		registry.register("grindstone",
			"Takes all enchantments except curses off an item at a grindstone, which gives you experience; an enchanted_book becomes a book. With "
				+ "join=true it makes one item out of two worn ones of the same kind instead, which gives it the uses of both and costs no levels. It "
				+ "joins only items that have no enchantments and no name; to join others, or to repair an item and keep its enchantments, call anvil. "
				+ BenchText.reach("grindstone") + BenchText.INVENTORY + BenchText.PREVIEW + "What apply=true does is final. "
				+ "The reply has item=, uses= how often it can still be used, and enchantments= of what comes out, which are the curses that stay; "
				+ "takes_off= the enchantments that it loses, xp= how much experience that gives, from the least to the most, and enchanted= how many of "
				+ "the item you carry that have enchantments to take off. With join=true it has uses_now= the uses that the better one of the two has now, "
				+ "takes= and n= what is used up, and carried= how many you carry that can be joined. With apply=true it has done=true, and took_off= or "
				+ "took= what is gone. The experience comes as orbs, which fly to you after the reply. "
				+ "Of several items of the kind it takes the one that you would miss least: one that has no name first, then the one with the fewest "
				+ "enchantments, then the most worn, then the one with the lowest levels; with join=true the two most worn. uses= and takes_off= show "
				+ "which one it is. " + BenchText.ANOTHER + BenchText.STOPPED,
			ToolRegistry.Hints.CRAFT, Args.schema(props, "join", "apply"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.text(args, "item");
				boolean join = Args.flag(args, "join");
				boolean apply = Args.flag(args, "apply");
				return ActionCall.run("using a grindstone", cancelled, stop -> grindstone.start(pos, item, join, apply, stop));
			});
	}
}
