package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.mining.Mining;
import wayfarer.client.road.Torches;
import wayfarer.core.mining.GatherRules;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.stream.Stream;

/** {@code mine}: take a whole vein of ore, a whole tree or what the ground around is made of, and answer when all of it is done or a part of it. */
public final class MineTool {
	private MineTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Mining mining = new Mining(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("for a vein or a tree: x of one block of the vein, or of one log or stem, such as 12; east is +x"));
		props.add("y", Args.integerSchema("y of that block, such as 58"));
		props.add("z", Args.integerSchema("z of that block, such as -5; south is +z, north is -z"));
		props.add("block", Args.textSchema("for ground or rock, without x, y and z: the id of the kind of block to gather around you, such as stone"));
		registry.register("mine",
			"Mines a whole vein of ore, fells a whole tree, or gathers up to " + GatherRules.MOST + " blocks of ground or rock around you, and picks up what drops. For a "
				+ "vein or a tree, give x, y and z of one ore block, one log of a tree with leaves, or one "
				+ "crimson_stem or warped_stem of a huge fungus, as find_blocks and get_surroundings list them, up to " + PathFinder.MAX_DISTANCE + " "
				+ "blocks away. It goes there by itself and takes that block and all of the same kind that touch it or each other, also at a corner; "
				+ "iron_ore and deepslate_iron_ore are one kind. To ore it digs its own way through natural blocks, to a tree it walks. When "
				+ "something else lies in between, such as a gap, water, lava or a building, call goto to a place beside it first, and make_path when goto finds no way. "
				+ "For ground or rock, give only block, such as stone, dirt, sand, gravel or clay; stone drops cobblestone, and dirt includes grass_block. It takes those within " + GatherRules.NEAR
				+ " blocks of you that are as high as your feet or higher and that it can walk to, and leaves those with water, lava or something that may be built "
				+ "beside them. When these are fewer than " + GatherRules.MOST + ", the reply says stopped=none_near, and nearest= is the nearest place beside more of "
				+ "them: to get these, call goto with it, then mine again. For any other block, such as a melon, call break_block. "
				+ "Ore and rock need a pickaxe that is good enough: without one nothing is dug, and "
				+ "the error names the one to craft. On the way to ore it puts up a torch that you carry about every " + Torches.LIGHT + " blocks "
				+ "where it is dark, so that no monsters appear there. For the upper logs of a tree it stands on up to " + HelperBlocks.MAX_PILLAR + " "
				+ "blocks that you carry (" + String.join(", ", FloorBlocks.ALL) + " or its logs) and takes them away again. Where it digs a hole into a "
				+ "floor to get at ore, it puts such a block back. For logs that are higher "
				+ "still, build yourself up with place_block and take them with break_block. The reply comes within a minute: n= is how many it has "
				+ "mined, left= how many of the vein or tree are still there, torches= how many torches it has put up. The lines under got are what has come into your "
				+ "inventory, those under left where the other blocks are and why= they stay, such as lava beside them, and those under drops what "
				+ "still lies there: go to it with goto. stopped= says why it ended early. When the reply says stopped=time_up, call it again to go on, for a vein or tree with "
				+ "one of the blocks under left. For inventory_full, make room with drop or chest first, and for no_tool or tool_wears_out, "
				+ "craft a new tool first. For stuck, choose another vein, tree or place.",
			ToolRegistry.Hints.BREAK, Args.schema(props, "x", "y", "z", "block"), (args, cancelled) -> {
				String block = Args.optionalText(args, "block");
				if (block == null) {
					BlockPos pos = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
					return ActionCall.runOnceDown("mining", cancelled, stop -> mining.start(pos, stop));
				}
				if (Stream.of("x", "y", "z").anyMatch(args::has)) {
					return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "block and x, y and z exclude each other",
						"give x, y and z for a vein of ore or a tree, or only block for ground or rock");
				}
				return ActionCall.runOnceDown("mining", cancelled, stop -> mining.gather(block, stop));
			});
	}
}
