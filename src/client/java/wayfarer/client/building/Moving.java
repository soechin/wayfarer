package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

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
	/** Whether something was done since the player has stepped up on their last helper block. */
	private boolean useful;
	/** Whether the player is on the way down over a pillar. Then they take away all of it, so that they do not go up and down in one place. */
	private boolean goesDown;
	/** Whether something was done since the player has stepped from a pillar onto the building. */
	private boolean busyUp;
	/** How many ticks the player has been in the air without doing anything. */
	private int unsettled;
	/** The pillar over which the player is about to get onto the building, or null. */
	private WaysUp.WayUp up;
	/** The searches that go on, and those that have found nothing. */
	private final Map<Question, StandSearch> searches = new HashMap<>();

	Moving(LocalPlayer player, SmallThings doing, Helpers helpers, Stands stands, WorkProgress progress) {
		this.player = player;
		this.doing = doing;
		this.helpers = helpers;
		this.stands = stands;
		this.progress = progress;
	}

	/** Takes note that something is done, so that it can look different from everywhere. */
	void worked() {
		progress.worked();
		hasChanged();
		useful = true;
		busyUp = true;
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
		return true;
	}

	/** Begins to walk back to the pillar on which the player has come up; answers whether there is one. */
	boolean back(Look look) {
		if (helpers.left().isEmpty()) return false;
		if (!busyUp) stands.upInVain();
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
		if (!there || size < way.higher()) return false;
		PathFinder.Result step = PathFinder.find(look.grid, look.place, Goal.at(way.to()));
		if (!step.found()) {
			stands.wasted(look.place);
			return false;
		}
		helpers.leave();
		goesDown = false;
		busyUp = false;
		walk(look.grid, look.place, step.steps());
		return true;
	}

	/**
	 * Goes one block up on the pillar on which the player stands, or down.
	 *
	 * @param higher whether it helps to go up
	 * @param stage  to which stage the tasks belong for which that was looked at
	 */
	void climb(Look look, boolean higher, Stage stage) {
		if (higher) {
			raise(look.place);
			return;
		}
		goesDown = true;
		if (!isUpright()) return;
		if (!useful) stands.wasted(look.place);
		stands.isBare(look.place, stage);
		useful = true;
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
		useful = false;
		goesDown = false;
		doing.begin(helpers.place(place, null), result -> {
			if (result.ok()) {
				helpers.raised(place);
				return;
			}
			stands.noPillar(place);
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
		doing.begin(Breaking.ready(player, BlockSurroundings.at(block), false), result -> {
			searches.clear();
			if (result.ok()) helpers.cleared(block);
			else helpers.giveUp(block);
		});
		return true;
	}

	/** The same for one that is farther away. */
	boolean clear(Look look, Predicate<Pos> isNeeded) {
		List<Pos> way = helpers.wayToClear(look.grid, look.place, PlayerMotion.of(player).isInside(look.place), isNeeded);
		if (way == null) return false;
		walk(look.grid, look.place, way);
		return true;
	}

	/** Begins to walk along these places, or with none only to the middle of {@code place}, where the player is. */
	void walk(Grid grid, Pos place, List<Pos> steps) {
		Pos end = steps.isEmpty() ? place : steps.getLast();
		doing.begin(Ready.to(Walking.along(player, grid, Goal.at(end), place, steps, true)), result -> {
			if (!result.ok()) progress.failed(place);
		});
	}
}
