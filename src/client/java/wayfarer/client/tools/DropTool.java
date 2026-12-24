package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.dropping.Dropping;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.stream.Stream;

/** {@code drop}: throw away items and answer when the server has confirmed it. */
public final class DropTool {
	private DropTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Dropping dropping = new Dropping(control);
		JsonObject props = new JsonObject();
		props.add("item", Args.textSchema("id of what to throw away, such as diorite, gravel or stone_pickaxe"));
		props.add("count", Args.integerSchema("how many of it; all that you carry if left out"));
		props.add("x", Args.integerSchema("x of a block to throw it toward, such as lava to get rid of it; leave out x, y and z unless it matters where it goes"));
		props.add("y", Args.integerSchema("y of that block"));
		props.add("z", Args.integerSchema("z of that block"));
		registry.register("drop",
			"Throw away items that you carry, to make room in the inventory. By itself it picks the direction in which they land farthest away, so "
				+ "that you do not pick them up again; you do when you walk over them later. In a narrow place, such as a hole you have dug, it can "
				+ "refuse because they would come back. One kind of item for each call. Small stacks go first, which makes the most room, and "
				+ "of several tools the most worn one. Does not drop what you wear or have in the off hand. Answers when it is done, with n= how many "
				+ "were dropped, pos= about where they land, left= how many you still carry, and free= the number of empty inventory slots.",
			ToolRegistry.Hints.USE, Args.schema(props, "count", "x", "y", "z"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				Integer count = Args.optionalInteger(args, "count");
				if (count != null && count < 1) return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "count must be at least 1");
				boolean anywhere = Stream.of("x", "y", "z").noneMatch(args::has);
				BlockPos target = anywhere ? null : new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("dropping items", cancelled, stop -> dropping.start(item, count, target, stop));
			});
	}
}
