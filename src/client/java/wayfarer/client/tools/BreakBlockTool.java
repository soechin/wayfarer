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
		props.add("x", Args.integerSchema("block x, such as 12; east is +x"));
		props.add("y", Args.integerSchema("block y, such as 63; the block you stand on is one below your feet, or at your feet if it is a partial one such as a slab"));
		props.add("z", Args.integerSchema("block z, such as -5; south is +z, north is -z"));
		registry.register("break_block",
			"Breaks one block of any kind with the best tool you carry: natural ones and those that a player has built or placed. Use it for example to take "
				+ "stone, sand or a ripe crop, to open a wall, to dig down, or to take a crafting_table with you. "
				+ "For ore and trees, call mine, which takes all of them and picks up what drops. To dig a way to a place, call make_path. "
				+ "Stand within reach of the block: at most 4 blocks away and in sight of it. Call goto first when you are farther away. "
				+ "Before you take stone or ore, carry a pickaxe that is good enough: they break also with a wrong tool, but then drop nothing. For obsidian, that "
				+ "is a diamond_pickaxe or netherite_pickaxe. Shears and tools with silk touch are used last, so leaves, vines and glass drop what they drop by "
				+ "hand. "
				+ "To dig down, break the block you stand on: you land on the floor below, when that is less than 4 blocks down. "
				+ "To keep you safe, a block stays when you would fall deeper or onto something that hurts, when water or lava would flow out, or when "
				+ "something such as gravel would fall on you. The error says which it is. When you would fall, call make_path to get down, or goto to a place "
				+ "beside the block to take it from there. When something would fall on you, call goto to a place that is not below it, then call break_block "
				+ "again. When water or lava would flow out, pick another block. "
				+ "The reply comes when the block is gone. The lines under drops are what it has dropped, and pos= and others= where that lies: go there with goto "
				+ "to pick it up. A line without pos= lies there no more, for example because you have picked it up. none=true means that nothing dropped. you= is where "
				+ "you are now, when you have fallen.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("breaking a block", cancelled, stop -> breaking.start(pos, stop));
			});
	}
}
