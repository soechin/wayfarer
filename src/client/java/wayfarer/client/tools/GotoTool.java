package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.going.Going;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code goto}: walk to a block position, through doors on the way, and answer when the walk ends. */
public final class GotoTool {
	private GotoTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Going going = new Going(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y of your feet when standing there; leave it out unless the height matters, and you "
			+ "go to the place at x,z that is reached soonest, whatever its height"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("goto",
			"Walk to a block position (where your feet will be, as pos in get_status). Walks around obstacles, climbs " + Body.CLIMB + " block and "
				+ "drops up to " + Body.MAX_DROP + ". Opens doors of wood or copper on the way and closes them behind you; one that was open stays "
				+ "open, and left_open= tells of one that would not close. Goes through an iron door only over a pressure plate of wood or stone "
				+ "right in front of it, and one_way= tells of one that has none on the side where you came out, so that you cannot go back "
				+ "through it. Does not open other iron doors, fence gates or trapdoors, nor a door with something on it that would come off, "
				+ "such as a torch. Gets you out of water, but never into it. Does not dig, place or jump over gaps, does not walk into portals "
				+ "(enter_portal does), and stands only on stairs and blocks with a flat top. The target must be at most " + PathFinder.MAX_DISTANCE
				+ " blocks away horizontally. Answers when you arrive, get stuck, or the player pauses you, and after "
				+ WaitLimits.LONGEST_CALL / WaitLimits.SECOND + " seconds at the latest: call it again with the same target to go on.",
			ToolRegistry.Hints.MOVE, Args.schema(props, "y"), (args, cancelled) -> {
				Goal goal = new Goal(Args.integer(args, "x"), Args.optionalInteger(args, "y"), Args.integer(args, "z"));
				return ActionCall.runOnceDown("walking", cancelled, stop -> going.start(goal, stop));
			});
	}
}
