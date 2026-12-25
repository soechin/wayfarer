package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.storing.Order;
import wayfarer.client.storing.Storing;
import wayfarer.core.result.Count;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.storing.ChestRules.Way;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.List;

/** {@code chest}: look into a chest, put items in or take them out, and answer when the server has confirmed it. */
public final class ChestTool {
	private ChestTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Storing storing = new Storing(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("chest x"));
		props.add("y", Args.integerSchema("chest y"));
		props.add("z", Args.integerSchema("chest z"));
		props.add("put", Args.textSchema("ids of the items to put in, separated by commas, such as cobblestone or iron_ingot,coal"));
		props.add("take", Args.textSchema("ids of the items to take out, separated by commas; not together with put"));
		props.add("count", Args.integerSchema("how many of the item to move, only when put or take names a single one; all there are if left out"));
		registry.register("chest",
			"Look into a chest that you see within reach of where you stand, put items in, or take items out. Any chest will do, also one of copper, a "
				+ "trapped chest, a barrel, a shulker box and an ender chest. With only the position it lists what is in it. put and take move "
				+ "everything you name, or nothing: if there are too few, or there is no room, the error says how many there are or fit. "
				+ "When something stops you after they were moved, such as a mob, the error says what you moved: look into the chest before you do it again. "
				+ "What is in a chest stays there when you die, so keep spare gear and food in one beside your bed before a dangerous trip, and "
				+ "put away what you do not need on the way. Every ender chest has the same in it, which only you see; a shulker box keeps what "
				+ "is in it when you break it; opening a trapped chest gives a redstone signal, which can set off a trap. "
				+ "This tool cannot know whose chest it is: when others play in this world, or you find a chest that you did not place, go by what "
				+ "the player told you. Of several tools or weapons of a kind, the most worn one goes in first and the best one comes out first. "
				+ "Does not move what you wear or have in the off hand. Refuses while piglins see you, because that makes them attack, and when "
				+ "something keeps the chest shut. Does not walk there or place a chest. The reply has chest_free= the number of empty "
				+ "slots in the chest, free= that in your inventory, and other_half= for a large chest, whose halves are one; then the items in "
				+ "it, or those that were moved, with n= how many and carry= how many you carry now.",
			ToolRegistry.Hints.STORE, Args.schema(props, "put", "take", "count"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				List<String> put = Args.optionalTexts(args, "put");
				List<String> take = Args.optionalTexts(args, "take");
				Integer count = Args.optionalInteger(args, "count");
				if (!put.isEmpty() && !take.isEmpty()) return invalid("put and take do not go together; call chest once for each");
				List<String> items = put.isEmpty() ? take : put;
				if (count != null && items.size() != 1) return invalid("count needs put or take with a single item");
				ToolResult refused = Count.refusal("count", count);
				if (refused != null) return refused;
				Order order = new Order(!put.isEmpty() ? Way.PUT : !take.isEmpty() ? Way.TAKE : null, items, count);
				return ActionCall.run("using a chest", cancelled, stop -> storing.start(pos, order, stop));
			});
	}

	private static ToolResult invalid(String reason) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, reason);
	}
}
