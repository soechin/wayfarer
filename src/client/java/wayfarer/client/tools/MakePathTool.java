package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.road.RoadMaking;
import wayfarer.client.road.Torches;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.RoadProgress;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code make_path}: walk to a block position, dig and place blocks where walking is not enough, and answer there or after a part of the way. */
public final class MakePathTool {
	private MakePathTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		RoadMaking roads = new RoadMaking(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x where your feet are to be, such as 12; east is +x"));
		props.add("y", Args.integerSchema("block y where your feet are to be, such as -54; up in the air, it builds stairs of blocks to there"));
		props.add("z", Args.integerSchema("block z where your feet are to be, such as -5; south is +z, north is -z"));
		registry.register("make_path",
			"Makes a way to a block position that goto finds no way to, at any distance, on the surface, underground or in the Nether: digs through "
				+ "rock, earth and trees, places blocks over gaps, lakes and seas of lava, and walks along it. To get somewhere, call goto first. When it "
				+ "finds no way, such as out of a pit, down to ores, through a hill or across a ravine, call make_path with the same target. It leads "
				+ "around water and lava that flows. It leads around doors, too, and digs through the wall of a room instead when that is natural, such as "
				+ "stone, so the room is open afterwards. To leave a room, go out through its door with goto first, then make the path from there. To get "
				+ "into one, make the path to a place in front of its door, then call goto. "
				+ "To go into a portal, make the path to a place beside it, then call enter_portal. To gather ore, wood, stone or dirt, call mine, which "
				+ "picks up what drops. To get to a place right below or right above you, up to 3 blocks away, dig down with break_block or build up "
				+ "with place_block. It digs only natural blocks, such as stone, dirt, ores, logs and leaves, with the best tool you carry. To go "
				+ "through others, such as cobblestone, planks or glass, break them with break_block first. It places these blocks if you "
				+ "carry them, and in creative mode without that: " + String.join(", ", FloorBlocks.ALL) + ". The way is 3 blocks wide on a bridge "
				+ "and beside a deep drop or lava, so each "
				+ "step over a gap takes about 3 blocks. Underground it puts up a torch that you carry about every " + Torches.LIGHT + " blocks where "
				+ "it is dark, so that no monsters appear there. It leaves a way that can be walked in both directions: call goto to come back. Each "
				+ "torch that make_path or mine puts up stands in the middle of such a way, and its position can be the target. When you have got off "
				+ "your way, for example into a cave or a pit, and goto finds no way back, call find_blocks with torch, make the path to a torch that "
				+ "stands on your way, then go on with goto. The reply comes when you are there, or after a part of a long way, about "
				+ RoadProgress.WORK_TICKS / WaitLimits.SECOND / 60 + " minutes or " + RoadProgress.MAX_DISTANCE + " blocks. When it says left=, which is the least number of steps still to go, call it "
				+ "again with the same target. dug=, placed= and torches= are how many blocks it has dug and placed and how many torches it has put "
				+ "up.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos target = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("making a path", cancelled, stop -> roads.start(target, stop));
			});
	}
}
