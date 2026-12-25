package wayfarer.client.tools;

import com.google.gson.JsonObject;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.nav.Walking;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

/** {@code goto}: walk to a block position and answer when the walk ends. */
public final class GotoTool {
	private GotoTool() {
	}

	public static void register(ToolRegistry registry, PlayerControl control) {
		Walking walking = new Walking(control);
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y of your feet when standing there; leave it out unless the height matters, and you "
			+ "go to the place at x,z that is reached soonest, whatever its height"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("goto",
			"Walk to a block position (where your feet will be, as pos in get_status). Walks around obstacles and through open doors, "
				+ "climbs " + Body.CLIMB + " block and drops up to " + Body.MAX_DROP + "; does not open doors, dig, place, swim or jump over gaps, "
				+ "does not walk into portals (enter_portal does), and stands only on stairs and blocks with a flat top. The target must be "
				+ "at most " + PathFinder.MAX_DISTANCE + " blocks away horizontally. Answers when you arrive, get stuck, or the player pauses you.",
			ToolRegistry.Hints.MOVE, Args.schema(props, "y"), (args, cancelled) -> {
				Goal goal = new Goal(Args.integer(args, "x"), Args.optionalInteger(args, "y"), Args.integer(args, "z"));
				return ActionCall.run("walking", cancelled, stop -> walking.start(goal, stop));
			});
	}
}
