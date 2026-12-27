package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.DoorWalk;
import wayfarer.client.road.WayAhead;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.going.Door;
import wayfarer.core.going.Doors;
import wayfarer.core.going.Journey;
import wayfarer.core.going.Route;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * How the player gets at the work: over the ground, up on helper blocks and down again, which they take away when nobody needs them any more. Each of
 * these is one of the {@link SmallThings}. Client thread only.
 */
final class Moving {
	/**
	 * Design choice: for so long the player looks for a place to stand in one tick, in nanoseconds, which is less than half of the tick. Cost: a search
	 * among many hidden blocks or far around takes some ticks in which they stand still. Without a limit the game would stand still for as long.
	 */
	private static final long LOOKING = 20_000_000;

	/** What a search is for. The same is asked again and again until something changes. */
	private record Question(Pos from, Stage stage, boolean arrived, int highest, Set<Pos> tasks, boolean here) {
	}

	private final LocalPlayer player;
	private final SmallThings doing;
	private final Helpers helpers;
	private final Stands stands;
	private final WorkProgress progress;
	/**
	 * What the player wants to do in a place.
	 *
	 * @param foot     where they walk to for it
	 * @param feet     the same, or the top of the pillar there
	 * @param blocks   for which blocks
	 * @param overEdge whether they lean out over an edge for them
	 */
	private record Aim(Pos foot, Pos feet, List<Pos> blocks, boolean overEdge) {
	}

	/** Those since something was done the last time. */
	private final List<Aim> aims = new ArrayList<>();
	/** Whether the player is on the way down over a pillar. Then they take away all of it, so that they do not go up and down in one place. */
	private boolean goesDown;
	/** Whether something was done since the player has stepped from a pillar onto the building. */
	private boolean busyUp;
	/** How many ticks the player has been in the air without doing anything. */
	private int unsettled;
	/** The pillar over which the player is about to get onto the building, or null. */
	private WaysUp.WayUp up;
	/** Knows the doors that did not open. */
	private final RouteSearch search = new RouteSearch();
	/** The world for a player who opens the doors on the way, or null for one who goes around them. */
	private Doors doors;
	/** The last walk through a door that they had to open, or null. */
	private DoorWalk through;
	/** The doors that they have left open. */
	private final Set<Door> leftOpen = new LinkedHashSet<>();
	/** The searches that go on, and those that have found nothing. */
	private final Map<Question, StandSearch> searches = new HashMap<>();

	Moving(LocalPlayer player, SmallThings doing, Helpers helpers, Stands stands, WorkProgress progress) {
		this.player = player;
		this.doing = doing;
		this.helpers = helpers;
		this.stands = stands;
		this.progress = progress;
	}

	/**
	 * Takes note that something is done, so that it can look different from everywhere.
	 *
	 * @param block the one of the work that has come or gone, or null for a helper block
	 */
	void worked(Pos block) {
		progress.worked();
		hasChanged();
		if (block != null) {
			stands.changed(block);
			helpers.changed(block);
		}
		aims.clear();
		busyUp = true;
	}

	/** Takes note that something is in the way that may go away. So it is not for nothing that the player is where they are. */
	void isHeldUp() {
		aims.clear();
	}

	/** Forgets where the player was for nothing, to try all of it once more. */
	void forget() {
		stands.forget();
		hasChanged();
	}

	/** From now on also looks for ways up all around, until something is done; answers whether there is one, and that is new. */
	boolean lookFarther(Look look, Reachable tasks) {
		if (!stands.lookFarther(look, tasks)) return false;
		searches.clear();
		return true;
	}

	/** Takes note of what the player goes there for. */
	private void aim(Stands.Stand stand, Reachable tasks, Stands.May may) {
		aim(stand.grid(), stand.place(), stand.higher(), tasks, may, stand.place());
	}

	private void aim(Grid grid, Pos place, int higher, Reachable tasks, Stands.May may, Pos foot) {
		List<Pos> blocks = stands.what(grid, tasks, may, place, higher);
		boolean overEdge = blocks.isEmpty() && higher == 0;
		aims.add(new Aim(foot, place.up(higher), overEdge ? stands.whatOverEdge(grid, tasks, may, place) : blocks, overEdge));
	}

	/** Takes note that the player goes away again without having done any of that. */
	private void leave(Predicate<Aim> which) {
		aims.stream().filter(which).forEach(aim -> {
			if (aim.overEdge()) aim.blocks().forEach(block -> stands.failedOverEdge(block, aim.feet()));
			else stands.inVain(aim.feet(), aim.blocks());
		});
		aims.removeIf(which);
	}

	/** Takes note that the place looks different now, so that there can be something to do where there was nothing. */
	void hasChanged() {
		stands.worked();
		searches.clear();
	}

	/** Like {@link #go}, but without any helper block, and without getting down from the building over a pillar. */
	boolean goHere(Look look, Reachable tasks, Stage stage, Stands.May may) {
		if (PlayerMotion.of(player).isInside(look.place)) stands.isBare(look.place, stage);
		Question question = new Question(look.place, stage, true, 0, tasks.touching().map(Task::pos).collect(Collectors.toSet()), true);
		searches.keySet().removeIf(before -> !before.from().equals(look.place));
		StandSearch search = searches.computeIfAbsent(question, _ -> stands.here(look, tasks, stage, may));
		long until = System.nanoTime() + LOOKING;
		if (!search.goOn(() -> System.nanoTime() < until)) return true;
		Stands.Stand stand = search.stand();
		if (stand == null || stand.down()) return false;
		searches.clear();
		walk(stand.grid(), look.place, stand.way());
		aim(stand, tasks, may);
		return true;
	}

	/**
	 * Goes to the best place for these tasks, or steps up on a helper block there; answers whether there is one, or the player still looks for it. Whoever has
	 * to come down from the building for it first takes away the helper blocks up there, because they do not get at them from below. The other arguments are
	 * those of {@link Stands#search}.
	 *
	 * @param isNeeded as for {@link #clearHere}
	 */
	boolean go(Look look, Reachable tasks, Stage stage, Stands.May may, boolean arrived, int highest, Predicate<Pos> isNeeded) {
		boolean here = PlayerMotion.of(player).isInside(look.place);
		if (here) stands.isBare(look.place, stage);
		Question question = new Question(look.place, stage, arrived, highest, tasks.touching().map(Task::pos).collect(Collectors.toSet()), false);
		searches.keySet().removeIf(before -> !before.from().equals(look.place));
		StandSearch search = searches.computeIfAbsent(question, _ -> stands.search(look, tasks, stage, may, arrived, highest));
		long until = System.nanoTime() + LOOKING;
		if (!search.goOn(() -> System.nanoTime() < until)) return true;
		Stands.Stand stand = search.stand();
		if (stand == null) return false;
		searches.clear();
		if (stand.down()) return clear(look, isNeeded) || back(look);
		up = stand.up();
		if (up != null && stand.way().isEmpty() && here) return ascend(look);
		if (!stand.way().isEmpty() || !here) walk(stand.grid(), look.place, stand.way());
		else if (stand.higher() > 0) raise(look.place);
		aim(stand, tasks, may);
		return true;
	}

	/** Begins to walk back to the pillar on which the player has come up; answers whether there is one. */
	boolean back(Look look) {
		if (helpers.left().isEmpty()) return false;
		if (!busyUp) {
			stands.upInVain();
			leave(_ -> true);
		}
		// They need not get up again from there, so that it does not matter when the building has grown higher than the pillar meanwhile.
		PathFinder.Result way = PathFinder.find(look.blocks, look.place, Goal.at(helpers.left().getLast().getLast().up(1)));
		if (!way.found()) return false;
		goesDown = true;
		walk(look.blocks, look.place, way.steps());
		return true;
	}

	/**
	 * Goes on up the pillar and onto the building when there is something to do; answers whether there is, or the player still looks for it. Whoever is up
	 * already does what is to be done up there before they come down, so that they need no second pillar for it.
	 */
	boolean over(Look look, Reachable tasks, Stage stage, Stands.May may) {
		searches.keySet().removeIf(before -> !before.from().equals(look.place));
		Question over = new Question(look.place, stage, true, -1, tasks.touching().map(Task::pos).collect(Collectors.toSet()), true);
		StandSearch here = searches.computeIfAbsent(over, _ -> stands.over(look, tasks, stage, may));
		long limit = System.nanoTime() + LOOKING;
		if (!here.goOn(() -> System.nanoTime() < limit)) return true;
		if (here.stand() == null) return false;
		searches.clear();
		up = here.stand().up();
		return ascend(look);
	}

	/** Whether there is something to do for these tasks anywhere else, for a player on a pillar; null while they still look for it. */
	Boolean elsewhere(Look look, Reachable tasks, Stage stage, Stands.May may) {
		stands.isBare(look.place, stage);
		Question question = new Question(look.place, stage, true, -1, tasks.touching().map(Task::pos).collect(Collectors.toSet()), false);
		StandSearch search = searches.computeIfAbsent(question, _ -> stands.search(look, tasks, stage, may, true, helpers.elsewhere()));
		long until = System.nanoTime() + LOOKING;
		return search.goOn(() -> System.nanoTime() < until) ? search.stand() != null : null;
	}

	/** Goes on with the pillar over which the player gets onto the building; answers whether there is one, and it can still be done. */
	boolean ascend(Look look) {
		if (up == null) return false;
		WaysUp.WayUp way = up;
		int size = helpers.hold(look.place) ? helpers.pillar().size() : 0;
		boolean there = helpers.foot(look.place).equals(way.foot()) && size <= way.higher() && look.grid.standable(way.to());
		if (there && size < way.higher() && helpers.haveSpare() && helpers.fit(look.grid, look.place, way.higher() - size)) {
			raise(look.place);
			return true;
		}
		up = null;
		if (!there || size < way.higher()) {
			if (helpers.foot(look.place).equals(way.foot())) stands.noWay(way);
			return false;
		}
		PathFinder.Result step = PathFinder.find(look.grid, look.place, Goal.at(way.to()));
		if (!step.found()) {
			stands.noWay(way);
			return false;
		}
		stepOff();
		walk(look.grid, look.place, step.steps());
		return true;
	}

	/**
	 * Goes one block up on the pillar on which the player stands when that helps for these tasks; answers whether it does.
	 *
	 * @param stage to which stage they belong
	 */
	boolean higher(Look look, Reachable tasks, Stage stage, Stands.May may) {
		int higher = stands.higherHere(look, tasks, stage, may);
		if (higher == 0) return false;
		raise(look.place);
		aim(look.grid, look.place, higher, tasks, may, helpers.foot(look.place));
		return true;
	}

	/**
	 * Goes one block down on it.
	 *
	 * @param stage in which there is nothing to do any more from up there
	 */
	void lower(Look look, Stage stage) {
		goesDown = true;
		if (!isUpright()) return;
		leave(_ -> true);
		stands.isBare(look.place, stage);
		doing.begin(helpers.lower(), result -> {
			if (result.ok()) {
				helpers.lowered();
			} else {
				progress.failed(look.place);
				helpers.fallen();
			}
		});
	}

	private void raise(Pos place) {
		goesDown = false;
		doing.begin(helpers.place(place, null), result -> {
			if (result.ok()) {
				helpers.raised(place);
				return;
			}
			stands.noPillar(place);
			if (up != null) stands.noWay(up);
			up = null;
			progress.failed(place);
		});
	}

	/** Whether the player is on the way down, and takes the pillar away under their feet. */
	boolean goesDown(Look look) {
		goesDown &= helpers.hold(look.place) || !helpers.left().isEmpty();
		return goesDown && helpers.hold(look.place);
	}

	/** Whether the player is in the air and comes down in a moment. To be asked in each tick in which they do nothing. */
	boolean comesDown() {
		unsettled = player.onGround() ? 0 : unsettled + 1;
		return unsettled > 0 && unsettled <= WaitLimits.LANDING;
	}

	/** Begins to swim to the shore from which {@code target} seems soonest reached; answers whether there is one. */
	boolean ashore(Look look, Pos target) {
		PathFinder.Result way = PathFinder.ashore(look.grid, look.place, place -> place.distance(target) * Moves.ticks(0));
		if (way.found()) walk(look.grid, look.place, way.steps());
		return way.found();
	}

	/** Whether the player stands, and not still bent down from placing a block, when they do not reach as far. */
	boolean isUpright() {
		return player.getPose() == Pose.STANDING;
	}

	/**
	 * Begins to take away a helper block that is in reach and no longer needed; answers whether there is one.
	 *
	 * @param isNeeded whether there is still something to do in the place that one was for
	 */
	boolean clearHere(Look look, Predicate<Pos> isNeeded) {
		Pos block = helpers.toClear(look.place, isNeeded);
		if (block == null) return false;
		if (!isUpright()) return true;
		doing.begin(Breaking.ready(player, BlockSurroundings.at(block)), result -> {
			searches.clear();
			if (result.ok()) {
				helpers.cleared(block);
				busyUp = true;
			} else {
				helpers.giveUp(block);
			}
		});
		return true;
	}

	/** The same for one that is farther away. */
	boolean clear(Look look, Predicate<Pos> isNeeded) {
		return clear(look, look.grid, isNeeded, null);
	}

	/** The same when there is nothing else to do any more, so that the player need not get back from there: it is enough that they get away. */
	boolean clearAtLast(Look look, Predicate<Pos> isNeeded) {
		return clear(look, look.blocks, isNeeded, look::leavesWayOut);
	}

	private boolean clear(Look look, Grid grid, Predicate<Pos> isNeeded, Predicate<Pos> leaves) {
		List<Pos> way = helpers.wayToClear(grid, look.place, PlayerMotion.of(player).isInside(look.place), isNeeded, leaves);
		if (way == null) return false;
		if (helpers.hold(look.place) && !way.isEmpty()) stepOff();
		walk(grid, look.place, way);
		return true;
	}

	/** Takes note that the player steps from the pillar onto the building. */
	private void stepOff() {
		helpers.leave();
		goesDown = false;
		busyUp = false;
	}

	/** The world as it is now, for a player who opens the doors on the way from now on. */
	Grid throughDoors() {
		LevelGrid blocks = new LevelGrid(player);
		doors = search.doors(Walking.around(player, blocks), WayAhead.closedDoors(player.level(), blocks));
		return doors;
	}

	/** Where the doors are that the player has opened on the way and could not close again. */
	List<String> leftOpen() {
		if (through != null) leftOpen.addAll(through.leftOpen());
		through = null;
		return leftOpen.stream().filter(door -> DoorWalk.isOpen(player, door)).map(Door::text).toList();
	}

	/** Begins to walk along these places, or with none only to the middle of {@code place}, where the player is. */
	void walk(Grid grid, Pos place, List<Pos> steps) {
		Pos end = steps.isEmpty() ? place : steps.getLast();
		leave(aim -> aim.foot().equals(place) && !end.equals(place));
		Goal goal = Goal.at(end);
		Route route = doors == null || Stream.concat(Stream.of(place), steps.stream()).noneMatch(doors::isDoorway) ? null : Route.of(doors, place, steps);
		if (route == null || route.doors().isEmpty()) {
			doing.begin(Ready.to(Walking.along(player, grid, goal, place, steps, true)), result -> {
				if (!result.ok()) progress.failed(place);
			});
			return;
		}
		if (through != null) leftOpen.addAll(through.leftOpen());
		// With a door that did not open, the work looks for what else there is to do.
		through = new DoorWalk(player, goal, new Journey(search, route), (world, start, way) -> Walking.along(player, world, goal, start, way, true),
			() -> new WayAhead(null, ToolResult.error(ErrorCode.STUCK, "a door on the way did not open")));
		doing.begin(Ready.to(through), result -> {
			if (!result.ok()) progress.failed(place);
		});
	}
}
