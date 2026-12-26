package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.building.StandChoice;
import wayfarer.core.building.Vicinity;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.Around;
import wayfarer.core.road.HelperBlocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

/** Where the player goes to do more, on how many helper blocks they stand there, and where that was of no use. Client thread only. */
final class Stands {
	/** Design choice: how often the player gets up on helper blocks in one place for nothing. Cost: what could be done from there later is left. */
	private static final int MAX_WASTED = 2;

	/**
	 * A place to go to.
	 *
	 * @param grid   the world in which they walk there
	 * @param way    the steps to it; none when the player is there
	 * @param higher how many helper blocks they need there
	 */
	record Stand(Grid grid, List<Pos> way, int higher) {
	}

	/** Whether a block may be placed by a player who stands in that place on so many helper blocks. */
	@FunctionalInterface
	interface May {
		boolean place(Task task, Pos place, int higher);
	}

	private record Bare(Pos feet, Stage stage) {
	}

	private final LocalPlayer player;
	private final Helpers helpers;
	/** Where there was nothing to do in a stage, although it can seem so from elsewhere, until something is done. */
	private final Set<Bare> bare = new HashSet<>();
	/** How often there was nothing to do on top of so many helper blocks. */
	private final Map<Pos, Integer> wasted = new HashMap<>();
	/** The places to which no block came over the edge, each with where the player stood. */
	private final Map<Pos, Set<Pos>> notOverEdge = new HashMap<>();

	Stands(LocalPlayer player, Helpers helpers) {
		this.player = player;
		this.helpers = helpers;
	}

	/** Takes note that something is done, so that it can look different from everywhere. */
	void worked() {
		bare.clear();
	}

	/** Takes note that there is nothing to do from there. */
	void isBare(Pos feet, Stage stage) {
		bare.add(new Bare(feet, stage));
	}

	/** Takes note that the player was on top of the pillar there for nothing. */
	void wasted(Pos feet) {
		wasted.merge(feet, 1, Integer::sum);
	}

	/** Takes note that no pillar can be placed there. */
	void noPillar(Pos place) {
		for (int higher = 1; higher <= HelperBlocks.MAX_PILLAR; higher++) wasted.put(place.up(higher), MAX_WASTED);
	}

	void failedOverEdge(Pos block, Pos place) {
		notOverEdge.computeIfAbsent(block, _ -> new HashSet<>()).add(place);
	}

	/** Whether to lean out over the edge there to place that block. */
	boolean mayOverEdge(Pos block, Pos place) {
		return !notOverEdge.getOrDefault(block, Set.of()).contains(place);
	}

	/**
	 * The place from which the work goes on the soonest, or null. To lean out over an edge is for what cannot be done otherwise.
	 *
	 * @param stage   to which stage the tasks belong
	 * @param arrived whether the player is at the building, so that they go farther down than they get up again only to where they can walk away from it
	 */
	Stand next(Look look, Reachable tasks, Stage stage, May may, boolean arrived) {
		StandSearch search = search(look, tasks, stage, may, arrived, helpers.growth());
		search.goOn(() -> true);
		return search.stand();
	}

	/**
	 * Begins to look for that place, which can take longer than one tick.
	 *
	 * @param highest on how many helper blocks they stand at most
	 */
	StandSearch search(Look look, Reachable tasks, Stage stage, May may, boolean arrived, int highest) {
		if (tasks.touching().findAny().isEmpty() || !look.grid.standable(look.place)) return new StandSearch(List.of());
		Vicinity near = new Vicinity(tasks.touching().map(Task::pos), player.blockInteractionRange());
		Map<Pos, Double> places = look.region().ticks();
		Predicate<Pos> elsewhere = end -> near.has(end) && !look.region().has(end);
		List<Supplier<StandSearch.Way>> ways = new ArrayList<>();
		ways.add(() -> new Choice(look, new StandChoice.Search(places, highest, helpers.each(look.place),
			(place, higher) -> near.has(place) ? count(look.grid, tasks, stage, place, higher) : 0, (place, higher) -> isUseful(look.grid, tasks, may, place, higher))));
		ways.add(() -> new Choice(look, new StandChoice.Search(places, 0, 0, (place, _) -> overEdge(look.grid, tasks, may, place), (_, _) -> true)));
		if (!look.region().whole()) ways.add(() -> new Far(look, look.grid, tasks, place -> elsewhere.test(place) ? higher(look.grid, tasks, stage, may, highest, place) : -1));
		ways.add(() -> new Far(look, look.blocks, tasks, place -> {
			int higher = elsewhere.test(place) ? higher(look.blocks, tasks, stage, may, highest, place) : -1;
			return arrived && higher >= 0 && !look.leavesWayOut(place) ? -1 : higher;
		}));
		return new StandSearch(ways);
	}

	/** The best of the places around. */
	private record Choice(Look look, StandChoice.Search search) implements StandSearch.Way {
		@Override
		public boolean goOn(BooleanSupplier hasTime) {
			return search.goOn(hasTime);
		}

		@Override
		public Stand found() {
			StandChoice best = search.best();
			return best == null ? null : new Stand(look.grid, PathFinder.find(look.grid, look.place, Goal.at(best.place())).steps(), best.higher());
		}
	}

	/** The nearest place from which something can be done, of those farther away. */
	private final class Far implements StandSearch.Way {
		private final Grid grid;
		private final PathFinder.Search search;
		/** On how many helper blocks they stand there. */
		private int higher;
		private List<Pos> way;

		/** @param highest on how many helper blocks something can be done in a place, or -1 when it does not count */
		Far(Look look, Grid grid, Reachable tasks, ToIntFunction<Pos> highest) {
			this.grid = grid;
			Pos nearest = tasks.touching().map(Task::pos).min(Comparator.comparingDouble(look.place::distance)).orElseThrow();
			search = new PathFinder.Search(grid, look.place, new Around(nearest, player.blockInteractionRange(), end -> {
				higher = highest.applyAsInt(end);
				return higher >= 0;
			}), PathFinder.MAX_VISITED);
		}

		@Override
		public boolean goOn(BooleanSupplier hasTime) {
			PathFinder.Result end = search.goOn(hasTime);
			if (end != null && end.found()) way = end.steps();
			return end != null;
		}

		@Override
		public Stand found() {
			return way == null ? null : new Stand(grid, way, higher);
		}
	}

	/** On how many helper blocks something can be done there, or -1. */
	private int higher(Grid grid, Reachable tasks, Stage stage, May may, int highest, Pos place) {
		for (int higher = 0; higher <= highest; higher++) {
			if (count(grid, tasks, stage, place, higher) > 0 && isUseful(grid, tasks, may, place, higher)) return higher;
		}
		return -1;
	}

	private int count(Grid grid, Reachable tasks, Stage stage, Pos place, int higher) {
		Pos feet = place.up(higher);
		return bare.contains(new Bare(feet, stage)) || wasted.getOrDefault(feet, 0) >= MAX_WASTED ? 0 : tasks.count(grid, place, higher);
	}

	private boolean isUseful(Grid grid, Reachable tasks, May may, Pos place, int higher) {
		return (higher == 0 || helpers.fit(grid, place, higher)) && tasks.from(grid, place, higher).anyMatch(task -> may.place(task, place, higher));
	}

	private int overEdge(Grid grid, Reachable tasks, May may, Pos place) {
		return (int) tasks.overEdge(grid, place).filter(task -> mayOverEdge(task.pos(), place) && may.place(task, place, 0)).count();
	}

	/** How many more helper blocks the player needs under their feet where they stand, or 0 when that does not help. */
	int higherHere(Look look, Reachable tasks, Stage stage, May may) {
		for (int higher = 1; higher <= helpers.growth(); higher++) {
			if (count(look.grid, tasks, stage, look.place, higher) > 0 && isUseful(look.grid, tasks, may, look.place, higher)) return higher;
		}
		return 0;
	}

	/** Whether one of the tasks could be done from somewhere if that block were there, as far as that can be told without looking what is in between. */
	boolean wouldHelp(Look look, Pos target, Pos block) {
		Reachable then = new Reachable(player, List.of(Task.placing(target, "")), other -> other.equals(block));
		// The side to click on is half a block from the middle of the target.
		double near = player.blockInteractionRange() + 0.5;
		return look.region().ticks().keySet().stream().filter(place -> place.distance(target) < near)
			.anyMatch(place -> IntStream.rangeClosed(0, helpers.growth() - 1).anyMatch(higher -> then.count(look.grid, place, higher) > 0));
	}
}
