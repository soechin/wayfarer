package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.item.Item;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.crafting.Crafting;
import wayfarer.core.going.Approach;
import wayfarer.core.result.Count;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code craft}: craft an item with the player's recipe book and answer when the server has confirmed it. */
public final class CraftTool {
	/** Design choice: a full stack of most items, which can take as many crafts one by one. Cost: more than that takes another call. */
	private static final int MAX_COUNT = Item.DEFAULT_MAX_STACK_SIZE;

	private CraftTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Crafting crafting = new Crafting(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of the item to make, such as oak_planks, stick or wooden_pickaxe"));
		props.add("count", Args.integerSchema("how many to make, 1 to " + MAX_COUNT + "; 1 when left out. A recipe is always done as a whole: one "
			+ "that makes 4 at once makes 8 for count=5"));
		registry.register("craft",
			"Crafts one kind of item out of what is in your inventory, with any recipe that your recipe book has unlocked. Other tools make the rest: "
				+ "smelt what takes a furnace, such as iron_ingot, charcoal or cooked food; brew makes potions; cut_stone makes stone stairs out of "
				+ "fewer blocks; smith makes netherite gear; anvil and grindstone repair. It makes only the item that you name: when a material is "
				+ "missing, craft that first, with a call of its own. A recipe that is larger than 2x2 needs a crafting_table, which this tool opens "
				+ "by itself: when you reach none from where you are, you first walk up to " + Approach.MOST_BLOCKS + " blocks to one. " + ReachText.WALK
				+ "When there is none near, place one with place_block first. When you carry too little for count, nothing is made, and the "
				+ "error lists what is needed and how much of it you carry. Damaged, enchanted and renamed items, and what get_status marks with "
				+ "offhand=true, do not count. The reply has n= how many were made, and carry= how many you carry now.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "count"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				Integer count = Args.optionalInteger(args, "count");
				ToolResult refused = Count.refusal("count", count, MAX_COUNT);
				if (refused != null) return refused;
				return ActionCall.runInReach(control, "crafting", cancelled, stop -> crafting.start(item, count == null ? 1 : count, stop));
			});
	}
}
