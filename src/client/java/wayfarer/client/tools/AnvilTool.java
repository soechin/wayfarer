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
		props.add("item", Args.textSchema("id of the item to change, such as iron_pickaxe, enchanted_book or name_tag"));
		props.add("with", Args.textSchema("id of what to use up for it: the material of the item, such as iron_ingot for iron_pickaxe; the same id as item "
			+ "for a second one; or enchanted_book. Only things that have no name are used up. Leave it out to only give a name"));
		props.add("count", Args.integerSchema("how many of the material to use up at most, such as 2; as many as it takes when left out"));
		props.add("enchantment", Args.textSchema("what the enchanted_book must hold, such as mending, sharpness:5 with the level, or looting:2,mending:1 "
			+ "for several; needed when you carry several kinds of books. Of the books that hold it, the one with the fewest enchantments is used up"));
		props.add("name", Args.textSchema("name to give the item, such as Old Faithful, up to " + AnvilMenu.MAX_NAME_LENGTH + " characters. It works alone "
			+ "or at the same time as with=; alone it does not make the next repair cost more. Leave it out to keep the name that it has"));
		props.add("apply", Args.flagSchema(BenchText.APPLY));
		registry.register("anvil",
			"Changes an item at an anvil, chipped_anvil or damaged_anvil, for levels of your experience: repairs it with its material; adds the fitting "
				+ "enchantments of an enchanted_book, or those and the uses of a second one of its kind; or gives it a name. To join two worn ones that have "
				+ "no enchantments and no name, call grindstone with join=true, which costs no levels. "
				+ BenchText.reach("anvil") + BenchText.INVENTORY + BenchText.PREVIEW
				+ "The reply has item=, uses= how often it can still be used, and enchantments= of what comes out, named=true with a new name, uses_now= "
				+ "what the item has now, costs_levels= what it costs, level= what you have, takes= and n= what is used up, and carried= how many "
				+ "of that you carry, or for a name alone has_name= how many have it already. With apply=true it has done=true, took= and n=, and anvil= "
				+ "what the anvil is now, broken when it is gone. damaged=true: this use wore it down, as about one in eight does. "
				+ "Of several of the kind it repairs the one with the most enchantments, then the most worn. With a second one or an enchanted_book it "
				+ "changes one that has a name first, for a name alone one that has none; then the one with the most enchantments, then the least worn. "
				+ "uses_now= shows which one it is. " + BenchText.ANOTHER
				+ "Each repair and enchantment makes the next one for the same item cost more, until an anvil refuses it. " + BenchText.STOPPED,
			ToolRegistry.Hints.CRAFT, Args.schema(props, "with", "count", "enchantment", "name", "apply"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				Anvil.Wish wish = new Anvil.Wish(Args.text(args, "item"), Args.optionalText(args, "with"), Args.optionalInteger(args, "count"),
					Args.optionalText(args, "enchantment"), Args.optionalText(args, "name"), Args.flag(args, "apply"));
				return ActionCall.run("using an anvil", cancelled, stop -> anvil.start(pos, wish, stop));
			});
	}
}
