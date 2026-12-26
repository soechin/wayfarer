package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.mining.Mining;
import wayfarer.client.road.Torches;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code mine}: take a whole vein of ore or a whole tree, and answer when all of it is done or a part of it. */
public final class MineTool {
	private MineTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Mining mining = new Mining(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("x of one block of the vein, or of one log or stem, such as 12; east is +x"));
		props.add("y", Args.integerSchema("y of that block, such as 58"));
		props.add("z", Args.integerSchema("z of that block, such as -5; south is +z, north is -z"));
		registry.register("mine",
			"Mines a whole vein of ore or fells a whole tree, and picks up what drops. Name one ore block, one log of a tree with leaves, or one "
				+ "crimson_stem or warped_stem of a huge fungus, as find_blocks and get_surroundings list them, up to " + PathFinder.MAX_DISTANCE + " "
				+ "blocks away. It goes there by itself and takes that block and all of the same kind that touch it or each other, also at a corner; "
				+ "iron_ore and deepslate_iron_ore are one kind. To ore it digs its own way through natural blocks, to a tree it walks. When "
				+ "something else lies in between, such as a gap, water, lava or a building, call make_path to a place beside it first. For any other "
				+ "block, such as stone, sand or a melon, call break_block. Ore needs a pickaxe that is good enough: without one nothing is dug, and "
				+ "the error names the one to craft. On the way to ore it puts up a torch that you carry about every " + Torches.LIGHT + " blocks "
				+ "where it is dark, so that no monsters appear there. For the upper logs of a tree it stands on up to " + HelperBlocks.MAX_PILLAR + " "
				+ "blocks that you carry (" + String.join(", ", FloorBlocks.ALL) + " or its logs) and takes them away again. Where it digs a hole into a "
				+ "floor to get at ore, it puts such a block back. For logs that are higher "
				+ "still, build yourself up with place_block and take them with break_block. The reply comes within a minute: n= is how many it has "
				+ "mined, left= how many are still there, torches= how many torches it has put up. The lines under got are what has come into your "
				+ "inventory, those under left where the other blocks are and why= they stay, such as lava beside them, and those under drops what "
				+ "still lies there: go to it with goto. stopped= says why it ended early. When the reply says stopped=time_up, call it again with "
				+ "one of the blocks under left to go on. For inventory_full, make room with drop or chest first, and for no_tool or tool_wears_out, "
				+ "craft a new pickaxe first. For stuck, choose another vein or tree.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("mining", cancelled, stop -> mining.start(pos, stop));
			});
	}
}
