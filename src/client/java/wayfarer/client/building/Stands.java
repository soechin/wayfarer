package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.StandChoice;
import wayfarer.core.building.Vicinity;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;
import wayfarer.core.road.Around;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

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
	 * @param up     over which pillar they get there then, or null
	 * @param down   whether they have to come down first from the one on which they stand, or on which they have come up
	 */
	record Stand(Grid grid, List<Pos> way, int higher, WaysUp.WayUp up, boolean down) {
	}

	/** Whether a block may be placed by a player who stands in that place on so many helper blocks. */
	@FunctionalInterface
	interface May {
		boolean place(Task task, Pos place, int higher);
	}

	private record Bare(Pos feet, Stage stage) {
	}

	/** A task that could not be done from a place, although it seemed so. */
	private record Vain(Pos block, Pos feet) {
	}

	private final LocalPlayer player;
	private final Helpers helpers;
	private final boolean asksFirst;
	/** What the building takes up onto which the player may step from a pillar, or null. */
	private final Box box;
	/** Where there was nothing to do in a stage, although it can seem so from elsewhere, until something is done. */
	private final Set<Bare> bare = new HashSet<>();
	private boolean upInVain;
	private Predicate<Pos> comesLater = _ -> false;
	/** How often there was nothing to do on top of so many helper blocks. */
	private final Map<Pos, Integer> wasted = new HashMap<>();
	/** The places to which no block came over the edge, each with where the player stood. */
	private final Map<Pos, Set<Pos>> notOverEdge = new HashMap<>();
	private final Set<Vain> inVain = new HashSet<>();

	/**
	 * @param asksFirst whether to ask what may be done before looking whether it is in sight, because there that is what takes less time
	 * @param box       what the building takes up onto which the player may step from a pillar, or null for none
	 */
	Stands(LocalPlayer player, Helpers helpers, boolean asksFirst, Box box) {
		this.box = box;
		this.player = player;
		this.helpers = helpers;
		this.asksFirst = asksFirst;
	}

	/** Takes note that something is done, so that it can look different from everywhere. */
	void worked() {
		bare.clear();
		upInVain = false;
	}

	/** Takes note of which places can still get their block when the rest of the building is there. */
	void comeLater(Predicate<Pos> places) {
		comesLater = places;
	}

	/** Whether that place can still get its block when the rest of the building is there. */
	boolean comesLater(Pos place) {
		return comesLater.test(place);
	}

	/** Takes note that the player has got onto the building over a pillar and found nothing to do there. */
	void upInVain() {
		upInVain = true;
	}

	/** Whether that was so, and nothing has been done since. */
	boolean isUpInVain() {
		return upInVain;
	}

	/** Takes note that there is nothing to do from there. */
	void isBare(Pos feet, Stage stage) {
		bare.add(new Bare(feet, stage));
	}

	/** Takes note that the player was on top of the pillar there for nothing. */
	void wasted(Pos feet) {
		wasted.merge(feet, 1, Integer::sum);
	}

	/** Whether the player was up there for nothing too often. */
	boolean isWasted(Pos feet) {
		return wasted.getOrDefault(feet, 0) >= MAX_WASTED;
	}

	/** Takes note that no pillar can be placed there. */
	void noPillar(Pos place) {
		for (int higher = 1; higher <= BuildRules.WAY_UP; higher++) wasted.put(place.up(higher), MAX_WASTED);
	}

	/**
	 * Takes note of what a player who is in the middle of that place cannot do there, although it seems so, such as when they look right between two ways that
	 * a block can face. They do not come back for it after each block that they place elsewhere.
	 */
	void inVain(Look look, Reachable tasks, May may, Pos place, int higher) {
		tasks.from(look.grid, place, higher, task -> may.place(task, place, higher)).forEach(task -> inVain.add(new Vain(task.pos(), place.up(higher))));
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
		Vicinity near = near(tasks);
		WaysUp up = box == null ? null : new WaysUp(look, box, near, helpers, this);
		Map<Pos, Double> places = up == null ? look.region().ticks() : up.ticks();
		List<Supplier<StandSearch.Way>> ways = new ArrayList<>(choices(look, tasks, stage, may, places, highest, up));
		if (helpers.hold(look.place)) return new StandSearch(ways);
		Predicate<Pos> elsewhere = end -> near.has(end) && !look.region().has(end) && !look.isTop(end);
		ways.add(overEdge(look, tasks, may, look.region().ticks()));
		if (!look.region().whole()) ways.add(() -> new Far(look, look.grid, tasks, place -> elsewhere.test(place) ? higher(look.grid, tasks, stage, may, highest, place) : -1));
		ways.add(() -> new Far(look, look.blocks, tasks, place -> {
			int higher = elsewhere.test(place) ? higher(look.blocks, tasks, stage, may, highest, place) : -1;
			return arrived && higher >= 0 && !look.leavesWayOut(place) ? -1 : higher;
		}));
		return new StandSearch(ways);
	}

	/** The same without any helper block, and without getting down from the building over a pillar. */
	StandSearch here(Look look, Reachable tasks, Stage stage, May may) {
		if (tasks.touching().findAny().isEmpty() || !look.grid.standable(look.place)) return new StandSearch(List.of());
		List<Supplier<StandSearch.Way>> ways = new ArrayList<>(choices(look, tasks, stage, may, look.level(), 0, null));
		ways.add(overEdge(look, tasks, may, look.level()));
		return new StandSearch(ways);
	}

	/** The same only for the places on the building to which a player gets over the pillar on which they stand. */
	StandSearch over(Look look, Reachable tasks, Stage stage, May may) {
		if (box == null || tasks.touching().findAny().isEmpty()) return new StandSearch(List.of());
		WaysUp up = new WaysUp(look, box, near(tasks), helpers, this);
		Map<Pos, Double> places = new LinkedHashMap<>(up.ticks());
		places.keySet().removeIf(place -> up.to(place) == null || !up.to(place).foot().equals(helpers.foot(look.place)));
		return new StandSearch(choices(look, tasks, stage, may, places, 0, up));
	}

	private Supplier<StandSearch.Way> overEdge(Look look, Reachable tasks, May may, Map<Pos, Double> places) {
		return () -> new Choice(look, helpers, null, new StandChoice.Search(places, 0, 0, (place, _) -> overEdge(look.grid, tasks, may, place), (_, _) -> true));
	}

	private Vicinity near(Reachable tasks) {
		return new Vicinity(tasks.touching().map(Task::pos), player.blockInteractionRange());
	}

	/**
	 * The best of these places for the lowest layer, then for the one above it, and so on: whoever builds goes to where something is still missing further
	 * down, and places there what else is in reach. They get onto the building for it where that helps, and stand on a pillar only for the rest. Work that
	 * only digs has an order of its own.
	 *
	 * @param up over which pillars the player gets to some of them, or null
	 */
	private List<Supplier<StandSearch.Way>> choices(Look look, Reachable tasks, Stage stage, May may, Map<Pos, Double> places, int highest, WaysUp up) {
		May comesBack = up == null ? may : (task, place, higher) -> may.place(task, place, higher) && !up.cuts(place, task.pos());
		List<Reachable> layers = (box == null ? List.of(tasks) : tasks.layers()).stream().filter(layer -> layer.touching().findAny().isPresent()).toList();
		return layers.stream().flatMap(layer -> (up == null || highest <= 0 ? Stream.of(highest) : Stream.of(0, highest)).<Supplier<StandSearch.Way>>map(most -> () -> {
			Vicinity near = near(layer);
			return new Choice(look, helpers, up, new StandChoice.Search(places, most, helpers.each(look.place),
				(place, higher) -> near.has(place) && (higher == 0 || up == null || up.to(place) == null) ? count(look.grid, layer, stage, place, higher) : 0,
				(place, higher) -> isUseful(look.grid, layer, comesBack, place, higher)));
		})).toList();
	}

	/** The best of the places around. */
	private record Choice(Look look, Helpers helpers, WaysUp ways, StandChoice.Search search) implements StandSearch.Way {
		@Override
		public boolean goOn(BooleanSupplier hasTime) {
			return search.goOn(hasTime);
		}

		@Override
		public Stand found() {
			StandChoice best = search.best();
			if (best == null) return null;
			WaysUp.WayUp up = ways == null ? null : ways.to(best.place());
			Pos foot = helpers.foot(look.place);
			if (up != null && up.foot().equals(foot)) return new Stand(look.grid, List.of(), 0, up, false);
			if (helpers.hold(look.place)) return new Stand(look.grid, List.of(), 0, null, true);
			PathFinder.Result way = PathFinder.find(look.grid, look.place, Goal.at(up == null ? best.place() : up.foot()));
			return new Stand(look.grid, way.steps(), up == null ? best.higher() : 0, up, !way.found());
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
			return way == null ? null : new Stand(grid, way, higher, null, false);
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
		if (higher > 0 && !helpers.fit(grid, place, higher)) return false;
		Predicate<Task> mayDo = task -> !inVain.contains(new Vain(task.pos(), place.up(higher))) && may.place(task, place, higher);
		return tasks.from(grid, place, higher, task -> !asksFirst || mayDo.test(task)).anyMatch(task -> asksFirst || mayDo.test(task));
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
}
