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
			"Gets you to a block position at any distance, on the surface, underground or in the Nether: walks where it can, digs through rock, earth and trees, and "
				+ "places blocks over gaps, lakes and seas of lava. It leads around water and lava that flows. Use it for example to get out of a pit, down to "
				+ "ores, through a hill or across a ravine. "
				+ "When the way is open, call goto instead, and also to go through a door. To go into a portal, make the path to a place beside it, then call "
				+ "enter_portal. To gather ore or wood, call mine, which picks up what drops. To get to a place right below or right above you, up to 3 blocks away, dig "
				+ "down with break_block or build up with place_block. "
				+ "It digs only natural blocks, such as stone, dirt, ores, logs and leaves, with the best tool you carry. To go through others, such as cobblestone, "
				+ "planks or glass, break them with break_block first. "
				+ "It places the first of these that you carry: " + String.join(", ", FloorBlocks.ALL) + ". The way is 3 blocks wide on a bridge and beside a deep drop or "
				+ "lava, so each step over a gap takes about 3 blocks. Before a long way through the Nether, get at least 192 of them, which is 3 stacks. "
				+ "Underground it puts up a torch about every " + Torches.LIGHT + " blocks where it is dark, so that no monsters appear there: craft torches "
				+ "before you go down. A hit can throw you off a bridge: before you cross a gap, call get_surroundings. When it lists a mob that attacks by "
				+ "itself, such as a skeleton, a zombie or a blaze, call attack for it first; when attack answers CANNOT_REACH, make the path all the same. "
				+ "Pass by zombified_piglin and enderman, which fight only when provoked. "
				+ "It leaves a way that can be walked in both directions: call goto to come back. "
				+ "The reply comes when you are there, or after a part of a long way, about " + RoadProgress.WORK_TICKS / WaitLimits.SECOND / 60 + " minutes or "
				+ RoadProgress.MAX_DISTANCE + " blocks. When it says left=, which is the least number of steps still to go, call it again with the same target. dug=, "
				+ "placed= and torches= are how many blocks it has dug and placed and how many torches it has put up.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos target = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("making a path", cancelled, stop -> roads.start(target, stop));
			});
	}
}
