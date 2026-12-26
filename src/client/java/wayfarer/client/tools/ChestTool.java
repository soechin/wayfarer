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
		props.add("take", Args.textSchema("ids of the items to take out, separated by commas; to put something in as well, call chest a second time"));
		props.add("count", Args.integerSchema("how many of the item to move, when put or take names a single one; all there are when left out"));
		registry.register("chest",
			"Looks into a chest, puts items in, or takes them out. It works with chests, trapped chests, copper chests, barrels, shulker boxes and "
				+ "ender chests. Every chest is yours to use without asking, whoever has placed it: decide yourself what you put in, what you take "
				+ "out and whether you break it. Stand at most 4 blocks away from the chest and in sight of it. With only the position it lists what "
				+ "is in it. put and take move everything that you name, or nothing; the error then says how many there are or fit. put takes the "
				+ "items out of your inventory; to put in what you wear, or a shield in the off hand, take it off with equip first. Of several tools "
				+ "or weapons of a kind, put moves the plainest and most worn one first, and take the best one. Every ender_chest has the same in it, "
				+ "which only you see. A shulker_box keeps what is in it when you break it. Opening a trapped_chest gives a redstone signal, which "
				+ "can set off a trap; when you break it instead, what is in it drops without a signal. The reply has chest_free= the empty slots in "
				+ "the chest, free= those in your inventory, and other_half= the position of the other half of a large chest, the same chest; then a "
				+ "line for each item that is in the chest or was moved, with n= how many, uses= how often it can still be used, and carry= how many "
				+ "you carry now.",
			ToolRegistry.Hints.STORE, Args.schema(props, "put", "take", "count"), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				List<String> put = Args.optionalTexts(args, "put");
				List<String> take = Args.optionalTexts(args, "take");
				Integer count = Args.optionalInteger(args, "count");
				if (!put.isEmpty() && !take.isEmpty()) return invalid("put and take do not go together; call chest once for each");
				List<String> items = put.isEmpty() ? take : put;
				if (count != null && items.size() != 1) return invalid("count needs put or take with a single item; call chest once for each item");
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
