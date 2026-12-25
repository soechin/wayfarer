package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AnvilMenu;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.repairing.Anvil;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code anvil}: tell what an anvil makes of an item and what it costs, or do it, and answer when the player has it back. */
public final class AnvilTool {
	private AnvilTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Anvil anvil = new Anvil(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("anvil x"));
		props.add("y", Args.integerSchema("anvil y"));
		props.add("z", Args.integerSchema("anvil z"));
		props.add("item", Args.textSchema("id of the item to change, such as iron_pickaxe or name_tag"));
		props.add("with", Args.textSchema("id of what to use up for it: what it is made of, such as iron_ingot, to repair it; the same id as item for a "
			+ "second one of its kind; or enchanted_book. Leave it out to only give it a name"));
		props.add("count", Args.integerSchema("with what it is made of: how many of that to use up at most; as many as it takes if left out"));
		props.add("enchantment", Args.textSchema("with enchanted_book, when you carry several kinds: what the book must hold, such as mending, with the "
			+ "level sharpness:5, or several with commas in between. Of those the plainest one is used up"));
		props.add("name", Args.textSchema("name to give the item, up to " + AnvilMenu.MAX_NAME_LENGTH + " characters"));
		props.add("apply", Args.flagSchema("true to do it; if left out you only hear what would come out, which costs nothing"));
		registry.register("anvil",
			"Repair an item that you carry, join it with a second one of its kind or with an enchanted book, or give it a name, such as a name_tag for "
				+ "an animal, at an anvil that you see within reach of where you stand; a chipped_anvil or damaged_anvil works as well. Call it "
				+ "without apply first: it answers done=false with item=, uses= and enchantments= of what would come out, uses_now= what the item "
				+ "has now, costs_levels= and your level=, and takes= n= what would be used up, or that it is too expensive or changes nothing. Nothing "
				+ "is spent then. With apply=true and otherwise the same it does it, and answers done=true with your level= after that, and anvil= what the "
				+ "anvil is now: one use in eight makes it worse, damaged=true says so, and in the end it is broken. Of several items of "
				+ "the kind it repairs the one with the most enchantments, and of those the most worn. To join, it changes one that has a name first, and to "
				+ "give a name, one without a name first, and of those the one with the most enchantments. Check it with uses_now=. Each use makes "
				+ "the next one for the same item cost more, up to too expensive, but not one that only gives a name. When something stops you right after taking the item, such as "
				+ "a mob, the error says that it may be done already and which number would mean that it is not: call it without apply and "
				+ "compare before you do it again. Does not take what you wear or have in the off hand, and never uses up anything that has a "
				+ "name. Does not walk there or place an anvil.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "with", "count", "enchantment", "name", "apply"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				Anvil.Wish wish = new Anvil.Wish(Args.text(args, "item"), Args.optionalText(args, "with"), Args.optionalInteger(args, "count"),
					Args.optionalText(args, "enchantment"), Args.optionalText(args, "name"), Args.flag(args, "apply"));
				return ActionCall.run("using an anvil", cancelled, stop -> anvil.start(pos, wish, stop));
			});
	}
}
