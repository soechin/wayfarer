package wayfarer.client.penning;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Walking;
import wayfarer.core.going.Lift;
import wayfarer.core.going.Route;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

/**
 * One walk of a player who leads an animal. When the goal is too far away for one, it is the first part of the way, which is the same as that of {@code goto}, and
 * they go on from there with another one. An animal gets through no door and up no wall, so the way leads around these.
 *
 * @param walk  null when there is no way
 * @param whole whether it ends at the goal
 * @param none  the answer when there is no way, otherwise null
 */
record Stage(Action walk, boolean whole, ToolResult none) {
	/** @param otherwise as for {@link Walking#noPath} */
	static Stage toward(LocalPlayer player, Grid grid, Goal goal, String otherwise) {
		Pos start = Walking.place(player, grid);
		if (!PathFinder.tooFar(start, goal)) {
			Ready ready = Walking.to(player, grid, goal, otherwise);
			return new Stage(ready.action(), true, ready.answer());
		}
		ToolResult unable = Walking.unable(player);
		if (unable == null) unable = Walking.beyondBorder(player, goal);
		if (unable != null) return new Stage(null, false, unable);
		RouteSearch search = new RouteSearch();
		// They do not stay at the end of a part, so it may be anywhere on the way.
		RouteSearch.Found found = search.findPart(grid, _ -> null, Lift.NONE, start, goal, true);
		Route route = found.route();
		if (route == null) {
			ToolResult none = Walking.noPath(player, start, goal, found.result(), other -> PathFinder.find(grid, start, other), otherwise);
			return new Stage(null, false, search.withReasons(none));
		}
		return new Stage(Walking.along(player, grid, goal, start, route.places().subList(1, route.places().size()), false), route.left() == 0, null);
	}
}
