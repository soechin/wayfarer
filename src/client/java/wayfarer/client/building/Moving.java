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
	private record Question(Pos from, Stage stage, boolean arrived, int highest, Set<Pos> tasks) {
	}

	private final LocalPlayer player;
	private final SmallThings doing;
	private final Helpers helpers;
	private final Stands stands;
	private final WorkProgress progress;
	/** Whether something was done since the player has stepped up on their last helper block. */
	private boolean useful;
	/** How many ticks the player has been in the air without doing anything. */
	private int unsettled;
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
	}

	/** Takes note that the place looks different now, so that there can be something to do where there was nothing. */
	void hasChanged() {
		stands.worked();
		searches.clear();
	}

	/**
	 * Goes to the best place for these tasks, or steps up on a helper block there; answers whether there is one, or the player still looks for it. The
	 * arguments are those of {@link Stands#search}.
	 */
	boolean go(Look look, Reachable tasks, Stage stage, Stands.May may, boolean arrived, int highest) {
		boolean here = PlayerMotion.of(player).isInside(look.place);
		if (here) stands.isBare(look.place, stage);
		Question question = new Question(look.place, stage, arrived, highest, tasks.touching().map(Task::pos).collect(Collectors.toSet()));
		searches.keySet().removeIf(before -> !before.from().equals(look.place));
		StandSearch search = searches.computeIfAbsent(question, _ -> stands.search(look, tasks, stage, may, arrived, highest));
		long until = System.nanoTime() + LOOKING;
		if (!search.goOn(() -> System.nanoTime() < until)) return true;
		Stands.Stand stand = search.stand();
		if (stand == null) return false;
		searches.clear();
		if (!stand.way().isEmpty() || !here) walk(stand.grid(), look.place, stand.way());
		else if (stand.higher() > 0) raise(look.place);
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
		doing.begin(helpers.place(place, null), result -> {
			if (result.ok()) {
				helpers.raised(place);
				return;
			}
			stands.noPillar(place);
			progress.failed(place);
		});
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
