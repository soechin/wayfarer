package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.world.item.Item;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.crafting.Crafting;
import wayfarer.core.result.ErrorCode;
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
		props.add("count", Args.integerSchema("how many to make, 1 to " + MAX_COUNT + "; 1 if left out. A recipe that makes several at once "
			+ "can make more than that"));
		registry.register("craft",
			"Craft an item from what you carry, with the recipes in your recipe book. Makes only that item: craft what it is made of "
				+ "first, such as planks and sticks for a pickaxe. A recipe that is too large for the 2x2 grid of the inventory needs a "
				+ "crafting table that you see within reach of where you stand; it is used by itself. Does not walk there or place one. "
				+ "If what you carry is not enough for count, nothing is made, and the error lists what is needed. Damaged, enchanted and "
				+ "renamed items are not used up. Most recipes unlock when you first get something they are made of, some only with "
				+ "something else, for example torch with a stone_pickaxe, boats when you are in water, cauldron with a water_bucket, rail "
				+ "with a minecart, chest once 10 of your slots have something in them. Answers when everything is made, with n= how many, and carry= how many you carry now, or why it stopped, or "
				+ "when the player pauses you.",
			ToolRegistry.Hints.CRAFT, Args.schema(props, "count"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				Integer count = Args.optionalInteger(args, "count");
				if (count != null && (count < 1 || count > MAX_COUNT)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count must be from 1 to " + MAX_COUNT);
				}
				return ActionCall.run("crafting", cancelled, stop -> crafting.start(item, count == null ? 1 : count, stop));
			});
	}
}
