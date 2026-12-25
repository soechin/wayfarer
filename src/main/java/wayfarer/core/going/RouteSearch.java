package wayfarer.core.going;

import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Finds the way for one call, and another one when a door on it stays closed, which then counts as a wall until the call ends. */
public final class RouteSearch {
	/**
	 * What came of it.
	 *
	 * @param route  the way, or null if there is none
	 * @param result the same as the path finder tells it, with the reason when there is none
	 * @param there  the closed door at the goal, in which no way ends, or null if there is none or the player has no place to set out from
	 */
	public record Found(Route route, PathFinder.Result result, Door there) {
	}

	/** The doors that stay closed, and why, in words that follow the name of the door. */
	private final Map<Door, String> shut = new LinkedHashMap<>();

	/**
	 * Looks for the way that takes the least time. Cost: the search begins anew for each door on it that would let something come off or down.
	 *
	 * @param world  for a player where they are now
	 * @param closed the closed door that has a half in that place, or null
	 * @param start  where the player is
	 */
	public Found find(Grid world, Function<Pos, Door> closed, Pos start, Goal goal) {
		while (true) {
			Doors doors = new Doors(world, closed, shut.keySet());
			Goal end = doors.nearestPlace(goal);
			PathFinder.Result result = PathFinder.find(doors, start, end);
			if (!result.found()) {
				boolean stands = result.failure() != PathFinder.Failure.START_NOT_STANDABLE;
				return new Found(null, result, stands ? doors.at(end) : null);
			}
			Route route = Route.of(doors, start, result.steps());
			List<Door> refused = route.doors().stream().map(Route.Passage::door).filter(door -> door.refusal(door.holds()) != null).toList();
			if (refused.isEmpty()) return new Found(route, result, null);
			for (Door door : refused) shut.put(door, " stays closed, because " + door.refusal(door.holds()).reason());
		}
	}

	/** Leads around the door from now on, because it did not open. */
	void shut(Door door, String why) {
		shut.put(door, " did not open: " + why);
	}

	/**
	 * What else there is to do when no way was found to walk to the goal. A door that stays closed comes first, because behind it no block has to be
	 * dug or placed.
	 */
	public String otherwise(Goal goal) {
		String target = goal.y() != null ? "the same target" : "the same x and z and with the y where your feet are to be";
		String dig = "call make_path with " + target + ", which digs and places blocks";
		return shut.isEmpty() ? dig : opening() + ", then call goto again; when that fails too, " + dig;
	}

	/** How to get a door open that stays closed, or out of the way what keeps it so. Nobody opens one of iron by hand. */
	private String opening() {
		if (shut.keySet().stream().anyMatch(Door::byHand)) return "open the door that is named here with switch_block";
		boolean holds = shut.keySet().stream().anyMatch(door -> door.holds() != null);
		return holds ? "call break_block for what would come off or down with the door that is named here"
			: "switch the lever beside the door that is named here with switch_block, or place one right beside it with place_block first";
	}

	/** An error that there is no way, with the doors that stay closed. */
	public ToolResult withDoors(ToolResult error) {
		StringBuilder doors = new StringBuilder();
		shut.forEach((door, why) -> doors.append("; ").append(door.name()).append(why));
		return error.adding(doors.toString());
	}
}
