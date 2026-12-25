package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.repairing.SmithingTable;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code smith}: tell what a smithing table makes of an item, or do it, and answer when the player has it back. */
public final class SmithTool {
	private SmithTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		SmithingTable table = new SmithingTable(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("smithing table x"));
		props.add("y", Args.integerSchema("smithing table y"));
		props.add("z", Args.integerSchema("smithing table z"));
		props.add("item", Args.textSchema("id of the item to change, such as diamond_pickaxe or iron_chestplate"));
		props.add("template", Args.textSchema("id of the smithing template: netherite_upgrade_smithing_template, or one for a trim, such as "
			+ "coast_armor_trim_smithing_template"));
		props.add("material", Args.textSchema("id of what else it takes: netherite_ingot to upgrade; for a trim what gives it its color, such as "
			+ "gold_ingot, copper_ingot, redstone, lapis_lazuli, emerald or diamond"));
		props.add("apply", Args.flagSchema("true to do it; if left out you only hear what would come out, which costs nothing"));
		registry.register("smith",
			"Upgrade a diamond tool, weapon or piece of armor that you carry to netherite, or put a trim, which only changes how it looks, on a piece "
				+ "of armor, at a smithing_table that you see within reach of where you stand. Each takes one smithing template and one material, "
				+ "which are used up. Call it without apply first: it answers done=false with item=, uses=, enchantments= and trim= of what would "
				+ "come out, uses_now= what the item has now, trim_now= the trim that it has now, takes= what would be used up, and templates= how "
				+ "many of these templates you carry. Nothing is spent then. With apply=true and otherwise the same it does it, and answers "
				+ "done=true with took= what was used up. Enchantments, a name and the wear stay; a new trim takes the place of the old one. Of "
				+ "several items of the kind it changes one without this trim first, then the one with the most enchantments, and then the least worn; check "
				+ "it with uses_now=. "
				+ "When something stops you right after taking the item, such as a mob, the error says that it may be done already and which "
				+ "number would mean that it is not: call it without apply and compare before you do it again. Does not take what you wear or "
				+ "have in the off hand, so take armor off with equip first, and never uses up anything that has a name. Does not walk there or "
				+ "place a smithing table.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "apply"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				SmithingTable.Wish wish = new SmithingTable.Wish(Args.text(args, "item"), Args.text(args, "template"), Args.text(args, "material"),
					Args.flag(args, "apply"));
				return ActionCall.run("using a smithing table", cancelled, stop -> table.start(pos, wish, stop));
			});
	}
}
