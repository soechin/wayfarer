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
		props.add("join", Args.flagSchema("true to make one out of two worn ones; if left out it takes the enchantments off one"));
		props.add("apply", Args.flagSchema("true to do it; if left out you only hear what would come out, which costs nothing"));
		registry.register("grindstone",
			"Take the enchantments off an item that you carry, for experience, at a grindstone that you see within reach of where you stand; or with "
				+ "join=true make one item out of two worn ones of the same kind, which costs no levels, unlike an anvil. Call it without apply "
				+ "first: it answers done=false with item= and uses= of what would come out, takes_off= the enchantments that would be gone and "
				+ "xp= about how much experience that gives, or for join uses_now= of the better one of the two. Nothing is lost then. With "
				+ "apply=true and otherwise the same it does it, and answers done=true; that cannot be undone. The experience comes as orbs, which fly to you. "
				+ "Curses stay on the item, and an enchanted_book becomes a book. Of several items of the kind it takes the one that you would miss "
				+ "least: without a name, with the fewest enchantments, the most worn, and with the lowest levels; check uses= and takes_off= before you apply. join only uses "
				+ "items without enchantments and without a name. When something stops you right after taking the item, such as a mob, the error "
				+ "says that it may be done already and which number would mean that it is not: call it without apply and compare before you do it "
				+ "again. Does not take what you wear or have in the off hand. Does not walk there or place a grindstone.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "join", "apply"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				String item = Args.text(args, "item");
				boolean join = Args.flag(args, "join");
				boolean apply = Args.flag(args, "apply");
				return ActionCall.run("using a grindstone", cancelled, stop -> grindstone.start(pos, item, join, apply, stop));
			});
	}
}
