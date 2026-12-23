package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.road.RoadMaking;
import wayfarer.core.road.RoadProgress;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code make_path}: walk to a block position, dig where walking is not enough, and answer there or after a part of the way. */
public final class MakePathTool {
	private MakePathTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		RoadMaking roads = new RoadMaking(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y of your feet when standing there"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("make_path",
			"Get to a block position (where your feet will be, as pos in get_status), however far away, on the surface, underground or in "
				+ "the Nether: walks where it can and digs where walking does not get you there, such as out of a pit, down to ores or "
				+ "through a hill. Leaves a way that can be walked in both directions, so goto brings you back. Digs only natural blocks, "
				+ "such as stone, dirt, ores, logs and leaves, with the best tool you carry, and leaves alone what holds back water or lava. "
				+ "Does not place anything, so it does not get across gaps, water or lava; does not go and pick up what drops. If goto can "
				+ "walk there, use goto. Answers when you arrive, when there is no way, when the player pauses you, or after a part of a "
				+ "long way, about 2 minutes or " + RoadProgress.MAX_DISTANCE + " blocks: left= is then the least number of steps still to go, and you call it again with "
				+ "the same target.",
			ToolRegistry.Hints.BREAK, Args.schema(props), (args, cancelled) -> {
				BlockPos target = new BlockPos(Args.integer(args, "x"), Args.integer(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("making a path", cancelled, stop -> roads.start(target, stop));
			});
	}
}
