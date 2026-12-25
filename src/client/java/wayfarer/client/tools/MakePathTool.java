package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.road.RoadMaking;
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
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y of your feet when standing there; in the air, it builds stairs of blocks up to it"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("make_path",
			"Get to a block position (where your feet will be, as pos in get_status), however far away, on the surface, underground or in "
				+ "the Nether: walks where it can, digs where walking does not get you there, such as out of a pit, down to ores or through a "
				+ "hill, and places blocks to cross gaps, lakes and lava. Leaves a way that can be walked in both directions, so goto brings "
				+ "you back. Digs only natural blocks, such as stone, dirt, ores, logs and leaves, with the best tool you carry, and leaves "
				+ "alone what holds back water or lava. Places the first of these that you carry: " + String.join(", ", FloorBlocks.ALL)
				+ ". The way is 3 blocks wide on a bridge and beside a deep drop or lava, so a gap takes about 3 blocks for each step: carry "
				+ "a few stacks in the Nether. Underground it puts up torches that you carry where it is dark, about one every 14 blocks, so that no "
				+ "monsters appear there: craft some before you go down. Gets you out of water first. Goes around water and lava that flows, and does not go and pick up what drops. Does not watch out "
				+ "for mobs: a hit or an arrow while you place a bridge can throw you off, so look with get_surroundings before you cross a gap. "
				+ "If goto can walk there, use goto. Answers when you arrive, when there is no way, when the player pauses you, or after a part "
				+ "of a long way, about 2 minutes or " + RoadProgress.MAX_DISTANCE + " blocks: left= is then the least number of steps still to go, "
				+ "and you call it again with the same target. dug=, placed= and torches= are how many blocks it dug and placed, and how many torches it put up.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos target = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("making a path", cancelled, stop -> roads.start(target, stop));
			});
	}
}
