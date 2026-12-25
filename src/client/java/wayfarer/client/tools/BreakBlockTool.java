package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.PlayerControl;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code break_block}: break one block within reach and answer when the server has confirmed it. */
public final class BreakBlockTool {
	private BreakBlockTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Breaking breaking = new Breaking(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y; the block you stand on is one below your feet, or at your feet if it is a partial one such as a slab"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("break_block",
			"Break one block that you can see and reach from where you stand, with the best tool you carry. Breaks any kind of block, "
				+ "also what a player built, and even if nothing drops, as from stone without a pickaxe. Does not walk there or pick up "
				+ "what drops; for ore and trees, mine does. You can dig down: the block you stand on breaks when you fall less than 4 "
				+ "blocks, onto something you can stand on; you= is where you are then. Refuses, to keep you safe, blocks without which you would fall deeper or onto "
				+ "something bad, that hold back water or lava, or that keep something such as gravel from falling on you. Answers "
				+ "when the block is gone, with the items it dropped and where they lie, or when it cannot be broken, or the player "
				+ "pauses you.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("breaking a block", cancelled, stop -> breaking.start(pos, stop));
			});
	}
}
