package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.dropping.Dropping;
import wayfarer.core.result.Count;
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
		props.add("item", Args.textSchema("id of the item to throw away, such as diorite"));
		props.add("count", Args.integerSchema("how many of it, such as 32; all that you carry when left out"));
		props.add("x", Args.integerSchema("x of a block to throw it toward, for example of lava that burns it; leave out x, y and z to throw it as far away from you as it goes"));
		props.add("y", Args.integerSchema("y of that block"));
		props.add("z", Args.integerSchema("z of that block"));
		registry.register("drop",
			"Throws away any item from your inventory. Use it for any purpose, for example to make room, to burn something in lava or to give "
				+ "something to another player. For another player, ask the user first for the x, y and z where that player stands, because get_surroundings "
				+ "does not list players. One call is for one kind of item: all of it, or count of it. It uses what is in your inventory. To throw away what you wear, or "
				+ "the shield in your off hand, take it off with equip first. It throws the items where they land farthest from you, or toward x, y and z. "
				+ "You pick them up again when you walk over them later. Call it wherever you are, also in a tunnel. When the items would land so close that "
				+ "you pick them up again, for example in a hole that is closed all around, it throws nothing, and the hint of the error names the next step. "
				+ "Small stacks go first, which makes the most room: of 138 cobblestone in stacks of 64, 64 and 10, count=10 frees a slot. Of several tools "
				+ "of the same kind, the one with the fewest enchantments goes first, then the most worn one. The reply has n= how many you threw away, pos= "
				+ "about where they lie, left= how many you still carry, and free= the number of empty inventory slots.",
			ToolRegistry.Hints.USE, Args.schema(props, "count", "x", "y", "z"), (args, cancelled) -> {
				String item = Args.text(args, "item");
				Integer count = Args.optionalInteger(args, "count");
				ToolResult refused = Count.refusal("count", count);
				if (refused != null) return refused;
				boolean anywhere = Stream.of("x", "y", "z").noneMatch(args::has);
				BlockPos target = anywhere ? null : new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("dropping items", cancelled, stop -> dropping.start(item, count, target, stop));
			});
	}
}
