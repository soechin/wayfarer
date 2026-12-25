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
		props.add("template", Args.textSchema("id of the smithing template: netherite_upgrade_smithing_template to upgrade, or one for a trim, such as "
			+ "coast_armor_trim_smithing_template"));
		props.add("material", Args.textSchema("id of the material: netherite_ingot to upgrade, or one that gives the trim its color, such as "
			+ "gold_ingot, copper_ingot, redstone, lapis_lazuli, emerald or diamond"));
		props.add("apply", Args.flagSchema(BenchText.APPLY));
		registry.register("smith",
			"Changes an item at a smithing_table: makes netherite out of any diamond tool, weapon or piece of armor, for example diamond_pickaxe, or "
				+ "puts a trim on a piece of armor of any material, which changes only how it looks. Each takes one smithing template and one material, "
				+ "which are used up, and costs no levels. The item keeps its enchantments, its name and its wear, and a new trim takes the place of the "
				+ "old one. " + BenchText.reach("smithing_table") + BenchText.INVENTORY + BenchText.PREVIEW
				+ "The reply has item=, uses= how often it can still be used, enchantments= and trim= of what comes out, uses_now= and trim_now= what the "
				+ "item has now, takes= what is used up, and templates= how many of these templates you carry. With apply=true it has done=true, and "
				+ "took= what was used up. "
				+ "Of several of the kind it changes one that does not have this trim first, then the one with the most enchantments, then the least "
				+ "worn. uses_now= shows which one it is. " + BenchText.ANOTHER + "It uses up only things that have no name. "
				+ BenchText.STOPPED,
			ToolRegistry.Hints.CRAFT, Args.schema(props, "apply"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				SmithingTable.Wish wish = new SmithingTable.Wish(Args.text(args, "item"), Args.text(args, "template"), Args.text(args, "material"),
					Args.flag(args, "apply"));
				return ActionCall.run("using a smithing table", cancelled, stop -> table.start(pos, wish, stop));
			});
	}
}
