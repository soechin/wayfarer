package wayfarer.core.going;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Finds the way for one call, and another one when a door on it stays closed, a fire cannot be put out or a wall cannot be climbed, which then count as in the
 * way for good until the call ends.
 */
public final class RouteSearch {
	/**
	 * What came of it.
	 *
	 * @param route  the way, or null if there is none, or if the player had better not go to the end of the one that was found, see {@link PartWay#ofWhole}
	 * @param result the same as the path finder tells it, with the reason when there is none
	 * @param there  the closed door at the goal, in which no way ends, or null if there is none or the player has no place to set out from
	 */
	public record Found(Route route, PathFinder.Result result, Door there) {
	}

	/** The doors that stay closed, and why, in words that follow the name of the door. */
	private final Map<Door, String> shut = new LinkedHashMap<>();
	/** The places from which the player did not get up a wall, and why. */
	private final Map<Pos, String> tooHigh = new LinkedHashMap<>();
	/** The fires that the player did not put out, and why. */
	private final Map<Pos, String> burning = new LinkedHashMap<>();
	/** The closed fence gates on the way that there would be if they were open. */
	private final Set<Pos> gates = new LinkedHashSet<>();
	/** Whether it has seen a closed fence gate while it looked in vain. */
	private boolean gated;
	/** Whether dragon's breath is all that was in the way when it looked last. */
	private boolean breathes;

	/**
	 * Looks for the way that takes the least time. Cost: the search begins anew for each door on it that would let something come off or down. Design choice:
	 * when that way takes more blocks than the player has, it looks for one without any wall to climb. Cost: one with fewer walls is not found.
	 *
	 * @param world  for a player where they are now
	 * @param closed the closed door that has a half in that place, or null
	 * @param lift   how the player gets up walls
	 * @param start  where the player is
	 */
	public Found find(Grid world, Function<Pos, Door> closed, Lift lift, Pos start, Goal goal) {
		return find(world, closed, lift, start, doors -> PathFinder.find(doors, start, doors.nearestPlace(goal)), doors -> doors.at(doors.nearestPlace(goal)), true);
	}

	/**
	 * The same for a goal that can be too far away for one call, or not loaded yet: the way ends before it then, see {@link PartWay}. Where the way to the goal is
	 * found, it is a part of that one, so it does not lead into a dead end. Otherwise it leads to the nearest place to the goal that was found, which can be one.
	 *
	 * @param anyway whether the way may end where whoever slips dies
	 */
	public Found findPart(Grid world, Function<Pos, Door> closed, Lift lift, Pos start, Goal goal, boolean anyway) {
		boolean far = PathFinder.tooFar(start, goal);
		Found found = find(world, closed, lift, start, goal);
		if (found.route() != null) return new Found(new PartWay(world, found.route(), goal, anyway).ofWhole(far), found.result(), null);
		if (found.result().failure() == PathFinder.Failure.GOAL_NOT_LOADED) {
			found = find(world, closed, lift, start, doors -> PathFinder.searchAfloat(doors, start, goal, PathFinder.MAX_VISITED), _ -> null, true);
		} else if (!far || found.result().failure() != PathFinder.Failure.TOO_FAR_TO_SEARCH) return found;
		Pos nearest = found.result().nearest();
		if (nearest == null) return found;
		Found way = find(world, closed, lift, start, Goal.at(nearest));
		Route part = way.route() == null ? null : new PartWay(world, way.route(), goal, anyway).ofKnown();
		return part == null ? found : new Found(part, way.result(), null);
	}

	/**
	 * The same as {@link #find} for a target that is not one certain place, and for a player who climbs no walls. It asks only for places that the player gets to,
	 * and so finds out nothing about trapdoors that stay closed: goto to a certain place names these.
	 */
	public Found find(Grid world, Function<Pos, Door> closed, Pos start, PathFinder.Target target) {
		return find(world, closed, Lift.NONE, start, doors -> PathFinder.searchAfloat(doors, start, target, PathFinder.MAX_VISITED), _ -> null, false);
	}

	/** @param most how many places to try, at most {@link PathFinder#MAX_VISITED} */
	public Found find(Grid world, Function<Pos, Door> closed, Lift lift, Pos start, PathFinder.Target target, int most) {
		return find(world, closed, lift, start, doors -> PathFinder.searchAfloat(doors, start, target, most), _ -> null, true);
	}

	/** @param names whether to name the trapdoors that are in the way, for which it searches once more */
	private Found find(Grid around, Function<Pos, Door> closed, Lift lift, Pos start, Function<Doors, PathFinder.Result> way, Function<Doors, Door> there,
			boolean names) {
		Grid world = around.with(burning.keySet().stream().collect(Collectors.toMap(Function.identity(), _ -> Cell.HARMFUL)));
		while (true) {
			Lift climbs = without(lift);
			Doors doors = new Doors(world, closed, shut.keySet(), climbs);
			PathFinder.Result result = way.apply(doors);
			breathes = !result.found() && world.isBarredByBreath(through -> way.apply(new Doors(through, closed, shut.keySet(), climbs)).found());
			if (!result.found()) {
				if (names && doors.isBarred()) nameWhatBars(world, closed, lift, start, way);
				gated |= doors.isGated();
				boolean stands = result.failure() != PathFinder.Failure.START_NOT_STANDABLE;
				return new Found(null, result, stands ? there.apply(doors) : null);
			}
			Route route = Route.of(doors, start, result.steps());
			if (route.blocks() > lift.spare()) {
				lift = Lift.NONE;
				continue;
			}
			List<Door> refused = route.doors().stream().map(Route.Passage::door).filter(door -> door.refusal(door.holds()) != null).toList();
			if (refused.isEmpty()) return new Found(route, result, null);
			for (Door door : refused) shut.put(door, " stays closed, because " + door.refusal(door.holds()).reason());
		}
	}

	/** Takes note of the trapdoors that stay closed on the way that there would be if they did not. */
	private void nameWhatBars(Grid world, Function<Pos, Door> closed, Lift lift, Pos start, Function<Doors, PathFinder.Result> way) {
		Doors open = new Doors(world, half -> {
			Door door = closed.apply(half);
			return door == null || !door.isHatch() ? door : door.asIfItLedOn();
		}, shut.keySet(), without(lift));
		PathFinder.Result result = way.apply(open);
		if (!result.found()) return;
		Route.of(open, start, result.steps()).doors().stream().filter(passage -> passage.door().isHatch()).map(passage -> closed.apply(passage.door().pos()))
			.filter(hatch -> hatch.staysClosed() != null).forEach(hatch -> shut.put(hatch, hatch.staysClosed()));
	}

	/**
	 * Takes note of the closed fence gates on the way that {@link #findPart} would find if they were open, after it has found none. They stay closed, because animals
	 * could get out. Cost: a second search, but only when it has seen one in the first.
	 */
	public void nameGates(Grid world, Function<Pos, Door> closed, Lift lift, Pos start, Goal goal) {
		gates.clear();
		if (!gated) return;
		Grid open = world.with((x, y, z) -> {
			Cell cell = world.cell(x, y, z);
			return cell.isGate() ? Cell.OPEN : cell;
		});
		RouteSearch search = new RouteSearch();
		search.shut.putAll(shut);
		search.tooHigh.putAll(tooHigh);
		search.burning.putAll(burning);
		Route route = search.findPart(open, closed, lift, start, goal, true).route();
		if (route == null) return;
		for (Pos place : route.places()) Stream.of(place, place.up(1)).filter(part -> world.cell(part).isGate()).forEach(gates::add);
	}

	/**
	 * The world for a player who walks around in it for longer, and opens on the way what a click opens. Design choice: around all other closed doors they go,
	 * those with a pressure plate, too, because these do not open from both sides, and without a word around those that hold something, and around trapdoors. Cost:
	 * what is behind one of these is not reached.
	 *
	 * @param closed as for {@link #find}
	 */
	public Doors doors(Grid world, Function<Pos, Door> closed) {
		return new Doors(world, half -> {
			Door door = closed.apply(half);
			return door == null || door.isHatch() || !door.byHand() || door.holds() != null ? null : door;
		}, shut.keySet(), Lift.NONE);
	}

	/** The same without the walls that the player did not get up. */
	private Lift without(Lift lift) {
		return new Lift(lift.spare(), (foot, blocks) -> tooHigh.containsKey(foot) ? Double.POSITIVE_INFINITY : lift.ticks().of(foot, blocks));
	}

	/** Climbs no wall from that place from now on, because the player did not get up there. */
	public void tooHigh(Pos foot, String why) {
		tooHigh.put(foot, why);
	}

	/** Leads around that fire from now on, because it was not put out. */
	public void burns(Pos fire, String why) {
		burning.put(fire, why);
	}

	/** Leads around the door from now on, because it did not open. */
	public void shut(Door door, String why) {
		shut.put(door, " did not open: " + why);
	}

	/**
	 * What else there is to do when no way was found to walk to the goal. A door or a fence gate that stays closed comes first, because behind it no block has to
	 * be dug or placed.
	 */
	public String otherwise(Goal goal) {
		String target = goal.y() != null ? "the same target" : "the same x and z and with the y where your feet are to be";
		String dig = "call sail when water is in the way, otherwise make_path with " + target + ", which digs and places blocks";
		List<Door> toOpen = shut.keySet().stream().filter(Door::leadsOn).toList();
		List<String> first = new ArrayList<>();
		if (!toOpen.isEmpty()) first.add(opening(toOpen));
		if (!gates.isEmpty()) first.add("open " + (gates.size() == 1 ? "the fence gate that is" : "the fence gates that are") + " named here with switch_block");
		return first.isEmpty() ? dig : String.join(", and ", first) + ", then call goto again; when that fails too, " + dig;
	}

	/** How to get a door open that stays closed, or out of the way what keeps it so. Nobody opens one of iron by hand. */
	private static String opening(List<Door> doors) {
		String named = (doors.stream().allMatch(Door::isHatch) ? "trapdoor" : "door") + " that is named here";
		if (doors.stream().anyMatch(Door::byHand)) return "open the " + named + " with switch_block";
		boolean holds = doors.stream().anyMatch(door -> door.holds() != null);
		return holds ? "call break_block for what would come off or down with the " + named
			: "switch the lever beside the " + named + " with switch_block, or place one right beside it with place_block first";
	}

	/**
	 * An error that there is no way, with the doors and fence gates that stay closed, the walls that the player did not get up and the fires that they did not put
	 * out, or with dragon's breath when only that is in the way.
	 */
	public ToolResult withReasons(ToolResult error) {
		if (breathes) return ToolResult.error(error.code(), error.reason() + "; " + Fumes.IN_THE_WAY, Fumes.GOES_AWAY + "call it again, or pick another target");
		StringBuilder reasons = new StringBuilder();
		shut.forEach((door, why) -> reasons.append("; ").append(door.name()).append(why));
		gates.forEach(gate -> reasons.append("; the fence gate at ").append(Coords.block(gate.x(), gate.y(), gate.z())).append(" stays closed, because animals could get out"));
		tooHigh.forEach((foot, why) -> reasons.append("; you did not get up the wall from ").append(Coords.block(foot.x(), foot.y(), foot.z())).append(": ").append(why));
		burning.forEach((fire, why) -> reasons.append("; you did not put out the fire at ").append(Coords.block(fire.x(), fire.y(), fire.z())).append(": ").append(why));
		return error.adding(reasons.toString());
	}
}
