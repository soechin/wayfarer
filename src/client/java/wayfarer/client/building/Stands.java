package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.building.Columns;
import wayfarer.core.building.InVain;
import wayfarer.core.building.PillarHeights;
import wayfarer.core.building.StandChoice;
import wayfarer.core.building.Vicinity;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.Around;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

/** Where the player goes to do more, on how many helper blocks they stand there, and where that was of no use. Client thread only. */
final class Stands {
	/** Estimated: how many ticks longer a block takes that the player leans out over an edge for, there and back. */
	private static final int LEAN = 20;

	/**
	 * A place to go to.
	 *
	 * @param grid   the world in which they walk there
	 * @param place  where they can do something
	 * @param way    the steps to it, or to the foot of the pillar over which they get there; none when the player is there
	 * @param higher how many helper blocks they need there
	 * @param up     over which pillar they get there then, or null
	 * @param down   whether they have to come down first from the one on which they stand, or on which they have come up
	 */
	record Stand(Grid grid, Pos place, List<Pos> way, int higher, WaysUp.WayUp up, boolean down) {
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
	private final boolean asksFirst;
	private final boolean ontoBuilding;
	private final boolean clearsDown;
	/** Where there was nothing to do in a stage, although it can seem so from elsewhere, until something is done. */
	private final Set<Bare> bare = new HashSet<>();
	private boolean upInVain;
	/** Whether to look for ways up all around, until a block of the work has come or gone. */
	private boolean farther;
	private Predicate<Pos> comesLater = _ -> false;
	/** What could not be done from where, although it seemed so. */
	private final InVain inVain;
	/** The same for what one leans out over an edge for. */
	private final InVain notOverEdge;
	/** From the top of which pillar the player did not get to where, and from the foot of which they could not get up at all: there, both are the foot. */
	private final InVain noWayUp;

	/**
	 * @param asksFirst    whether to ask what may be done before looking whether it is in sight, because there that is what takes less time
	 * @param ontoBuilding whether the player may step from a pillar onto what is there of a building
	 * @param clearsDown   whether they take away all that they get at on the way down from a pillar, so that one is worth it for more than the highest blocks
	 */
	Stands(LocalPlayer player, Helpers helpers, boolean asksFirst, boolean ontoBuilding, boolean clearsDown) {
		this.ontoBuilding = ontoBuilding;
		this.clearsDown = clearsDown;
		this.player = player;
		this.helpers = helpers;
		this.asksFirst = asksFirst;
		double range = player.blockInteractionRange();
		inVain = new InVain(range);
		notOverEdge = new InVain(range);
		noWayUp = new InVain(range);
		// A pillar of an earlier call can lead to somewhere all around as well. Whoever did not look there would take it away and put it up again.
		farther = !helpers.left().isEmpty();
	}

	/** Takes note that a block of the work has come or gone there, so that what was in vain around it need not be so any more. */
	void changed(Pos block) {
		inVain.changed(block);
		notOverEdge.changed(block);
		noWayUp.changed(block);
		farther = false;
	}

	/** From now on looks for ways up all around, too, when there is one; answers whether that is new. */
	boolean lookFarther(Look look, Reachable tasks) {
		if (farther) return false;
		farther = new WaysUp(look, near(tasks), helpers, this, true).isAny();
		return farther;
	}

	/** Forgets all that was in vain. */
	void forget() {
		inVain.clear();
		notOverEdge.clear();
		noWayUp.clear();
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

	/** Takes note that the player does not get onto the building like that. */
	void noWay(WaysUp.WayUp way) {
		noWayUp.add(way.foot().up(way.higher()), way.to());
	}

	/** Whether that is so of a pillar with its top there. */
	boolean isNoWay(Pos top, Pos to) {
		return noWayUp.has(top, to);
	}

	/** Takes note that no pillar can be placed there. */
	void noPillar(Pos foot) {
		noWayUp.add(foot, foot);
	}

	/** Whether that is so. */
	boolean isNoPillar(Pos foot) {
		return noWayUp.has(foot, foot);
	}

	/** What the player would go there for. */
	List<Pos> what(Grid grid, Reachable tasks, May may, Pos place, int higher) {
		return tasks.from(grid, place, higher, task -> may.place(task, place, higher)).map(Task::pos).filter(block -> !inVain.has(place.up(higher), block)).toList();
	}

	/** Takes note that these cannot be done from there. */
	void inVain(Pos feet, List<Pos> blocks) {
		blocks.forEach(block -> inVain.add(feet, block));
	}

	/**
	 * Takes note of what a player who is in the middle of that place cannot do there, although it seems so, such as when they look right between two ways that
	 * a block can face. They do not come back for it after each block that they place elsewhere.
	 */
	void inVain(Look look, Reachable tasks, May may, Pos place, int higher) {
		tasks.from(look.grid, place, higher, task -> may.place(task, place, higher)).forEach(task -> inVain.add(place.up(higher), task.pos()));
	}

	void failedOverEdge(Pos block, Pos place) {
		notOverEdge.add(place, block);
	}

	/** Whether to lean out over the edge there to place that block. */
	boolean mayOverEdge(Pos block, Pos place) {
		return !notOverEdge.has(place, block);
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
		WaysUp up = ontoBuilding ? new WaysUp(look, near, helpers, this, farther && helpers.hold(look.place)) : null;
		Map<Pos, Double> places = up == null ? look.region().ticks() : up.ticks();
		List<Supplier<? extends StandSearch.Way>> ways = new ArrayList<>();
		if (clearsDown) ways.add(() -> new Sooner(choice(look, tasks, stage, may, places, 0, null).get(), sooner -> pillars(look, tasks, stage, may, places, highest, sooner)));
		else ways.addAll(choices(look, tasks, stage, may, places, highest, up));
		if (helpers.hold(look.place)) return new StandSearch(ways);
		Predicate<Pos> elsewhere = end -> near.has(end) && !look.region().has(end) && !look.isTop(end);
		ways.add(overEdge(look, tasks, may, look.region().ticks()));
		if (!look.region().whole()) ways.add(() -> new Far(look, look.grid, tasks, place -> elsewhere.test(place) ? higher(look.grid, tasks, stage, may, highest, place) : -1));
		ways.add(() -> new Far(look, look.blocks, tasks, place -> {
			int higher = elsewhere.test(place) ? higher(look.blocks, tasks, stage, may, highest, place) : -1;
			return arrived && higher >= 0 && !look.leavesWayOut(place) ? -1 : higher;
		}));
		if (farther && ontoBuilding && helpers.left().isEmpty()) ways.add(() -> new FarUp(farUp(look, tasks, stage, may, near, highest)));
		return new StandSearch(ways);
	}

	/** Looks for a pillar anywhere over which the player gets to where something can be done, be it from a second pillar up there. */
	private StandSearch farUp(Look look, Reachable tasks, Stage stage, May may, Vicinity near, int highest) {
		WaysUp up = new WaysUp(look, near, helpers, this, true);
		Map<Pos, Double> places = new LinkedHashMap<>(up.ticks());
		places.keySet().removeIf(place -> up.to(place) == null);
		return new StandSearch(choices(look, tasks, stage, may, places, highest, up));
	}

	/**
	 * The same without any helper block, and without getting down from the building over a pillar. Leaning out over an edge is as good as any other place here:
	 * nobody walks down from a roof and around the house for what they get at from its edge.
	 */
	StandSearch here(Look look, Reachable tasks, Stage stage, May may) {
		if (tasks.touching().findAny().isEmpty() || !look.grid.standable(look.place)) return new StandSearch(List.of());
		return new StandSearch(List.of(() -> new Better(choice(look, tasks, stage, may, look.level(), 0, null).get(), overEdge(look, tasks, may, look.level()).get())));
	}

	/** The same only for the places on the building to which a player gets over the pillar on which they stand. */
	StandSearch over(Look look, Reachable tasks, Stage stage, May may) {
		if (!ontoBuilding || tasks.touching().findAny().isEmpty()) return new StandSearch(List.of());
		WaysUp up = new WaysUp(look, near(tasks), helpers, this, farther);
		Map<Pos, Double> places = new LinkedHashMap<>(up.ticks());
		places.keySet().removeIf(place -> up.to(place) == null || !up.to(place).foot().equals(helpers.foot(look.place)));
		return new StandSearch(choices(look, tasks, stage, may, places, 0, up));
	}

	private Supplier<Choice> overEdge(Look look, Reachable tasks, May may, Map<Pos, Double> places) {
		return () -> new Choice(look, helpers, _ -> null, new StandChoice.Search(places, 0, 0, (place, _) -> overEdge(look.grid, tasks, may, place), (_, _) -> true));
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
	private List<Supplier<Choice>> choices(Look look, Reachable tasks, Stage stage, May may, Map<Pos, Double> places, int highest, WaysUp up) {
		May comesBack = up == null ? may : (task, place, higher) -> may.place(task, place, higher) && !up.cuts(place, task.pos());
		List<Reachable> layers = (ontoBuilding ? tasks.layers() : List.of(tasks)).stream().filter(layer -> layer.touching().findAny().isPresent()).toList();
		return layers.stream().flatMap(layer -> (up == null || highest <= 0 ? Stream.of(highest) : Stream.of(0, highest))
			.map(most -> choice(look, layer, stage, comesBack, places, most, up))).toList();
	}

	/** The best of these places for all of the tasks alike. */
	private Supplier<Choice> choice(Look look, Reachable tasks, Stage stage, May may, Map<Pos, Double> places, int highest, WaysUp up) {
		return () -> {
			Vicinity near = near(tasks);
			return new Choice(look, helpers, place -> up == null || up.to(place) == null ? null : wayUp(look.grid, tasks, may, place, up), new StandChoice.Search(places, highest, helpers.each(look.place),
				(place, higher) -> near.has(place) && (higher == 0 || up == null || up.to(place) == null || isEnoughForBoth(up.to(place), higher)) ? count(look.grid, tasks, stage, place, higher) : 0,
				(place, higher) -> isUseful(look.grid, tasks, may, place, higher)));
		};
	}

	/** Whether the player has the blocks for that pillar and another one of so many up there. Only when nothing else helps, because both stand at the same time. */
	private boolean isEnoughForBoth(WaysUp.WayUp up, int higher) {
		return farther && up.higher() + higher <= helpers.spare();
	}

	/** The best of these places for a pillar from which the player digs. */
	private Choice pillars(Look look, Reachable tasks, Stage stage, May may, Map<Pos, Double> places, int highest, double sooner) {
		Vicinity near = near(tasks);
		return new Choice(look, helpers, _ -> null, new StandChoice.Pillars(places, highest, helpers.each(look.place),
			(place, higher) -> near.has(place) ? count(look.grid, tasks, stage, place, higher) : 0, (place, higher) -> isUseful(look.grid, tasks, may, place, higher), sooner));
	}

	/** The soonest way up to that place for something that can be done there. */
	private WaysUp.WayUp wayUp(Grid grid, Reachable tasks, May may, Pos place, WaysUp up) {
		return tasks.from(grid, place, 0, task -> !inVain.has(place, task.pos()) && may.place(task, place, 0)).map(task -> up.to(place, task.pos()))
			.min(Comparator.comparingDouble(WaysUp.WayUp::ticks)).orElseGet(() -> up.to(place));
	}

	/**
	 * The best of the places around.
	 *
	 * @param ways the way up to each of those to which there is none without a pillar, for the others null
	 */
	private record Choice(Look look, Helpers helpers, Function<Pos, WaysUp.WayUp> ways, StandChoice.Search search) implements StandSearch.Way {
		@Override
		public boolean goOn(BooleanSupplier hasTime) {
			return search.goOn(hasTime);
		}

		@Override
		public Stand found() {
			StandChoice best = search.best();
			if (best == null) return null;
			WaysUp.WayUp up = ways.apply(best.place());
			Pos foot = helpers.foot(look.place);
			if (up != null && up.foot().equals(foot)) return new Stand(look.grid, best.place(), List.of(), 0, up, false);
			if (helpers.hold(look.place)) return new Stand(look.grid, best.place(), List.of(), 0, null, true);
			PathFinder.Result way = look.way(up == null ? best.place() : up.foot());
			return new Stand(look.grid, best.place(), way.steps(), up == null ? best.higher() : 0, up, !way.found());
		}
	}

	/** The better one of two of these, where the player leans out over an edge for the other one. */
	private record Better(Choice one, Choice other) implements StandSearch.Way {
		@Override
		public boolean goOn(BooleanSupplier hasTime) {
			return one.goOn(hasTime) && other.goOn(hasTime);
		}

		@Override
		public Stand found() {
			return (other.search().least() + LEAN < one.search().least() ? other : one).found();
		}
	}

	/** The place from which something can be done without a pillar, or the one for a pillar when the player is at work sooner on that. */
	private static final class Sooner implements StandSearch.Way {
		private final Choice onFoot;
		private final DoubleFunction<Choice> pillars;
		private Choice up;

		/** @param pillars the best place for a pillar on which the player is at work in less than so many ticks */
		Sooner(Choice onFoot, DoubleFunction<Choice> pillars) {
			this.onFoot = onFoot;
			this.pillars = pillars;
		}

		@Override
		public boolean goOn(BooleanSupplier hasTime) {
			if (up == null) {
				if (!onFoot.goOn(hasTime)) return false;
				up = pillars.apply(onFoot.search().best() == null ? Double.POSITIVE_INFINITY : onFoot.search().ticks());
			}
			return up.goOn(hasTime);
		}

		@Override
		public Stand found() {
			return (up.search().best() == null ? onFoot : up).found();
		}
	}

	/** The nearest place from which something can be done, of those farther away. */
	private final class Far implements StandSearch.Way {
		private final Look look;
		private final Grid grid;
		private final PathFinder.Search search;
		/** On how many helper blocks they stand there. */
		private int higher;
		private List<Pos> way;

		/** @param highest on how many helper blocks something can be done in a place, or -1 when it does not count */
		Far(Look look, Grid grid, Reachable tasks, ToIntFunction<Pos> highest) {
			this.look = look;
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
			return way == null ? null : new Stand(grid, way.isEmpty() ? look.place : way.getLast(), way, higher, null, false);
		}
	}

	/** The same for one to which they get only over a pillar. */
	private record FarUp(StandSearch search) implements StandSearch.Way {
		@Override
		public boolean goOn(BooleanSupplier hasTime) {
			return search.goOn(hasTime);
		}

		@Override
		public Stand found() {
			return search.stand();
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
		return bare.contains(new Bare(feet, stage)) || higher > 0 && isNoPillar(place) ? 0 : tasks.count(grid, place, higher);
	}

	private boolean isUseful(Grid grid, Reachable tasks, May may, Pos place, int higher) {
		if (higher > 0 && !helpers.fit(grid, place, higher)) return false;
		Predicate<Task> mayDo = task -> !inVain.has(place.up(higher), task.pos()) && may.place(task, place, higher);
		return tasks.from(grid, place, higher, task -> !asksFirst || mayDo.test(task)).anyMatch(task -> asksFirst || mayDo.test(task));
	}

	private int overEdge(Grid grid, Reachable tasks, May may, Pos place) {
		return whatOverEdge(grid, tasks, may, place).size();
	}

	/** What the player would lean out over an edge there for. */
	List<Pos> whatOverEdge(Grid grid, Reachable tasks, May may, Pos place) {
		return tasks.overEdge(grid, place, task -> mayOverEdge(task.pos(), place) && may.place(task, place, 0)).map(Task::pos).toList();
	}

	/**
	 * How high a pillar has to be from which each of these can be done, however few blocks the player carries.
	 *
	 * @param columns those in which the blocks are
	 */
	PillarHeights heights(Look look, Reachable tasks, Columns columns, May may) {
		Vicinity near = near(tasks);
		List<Pos> places = look.region().ticks().keySet().stream().filter(place -> near.has(place) && !isNoPillar(place)).toList();
		return new PillarHeights(places, place -> helpers.room(look.grid, place), columns::top, (place, higher, isAsked) -> tasks.from(look.grid, place, higher,
			task -> isAsked.test(task.pos()) && may.place(task, place, higher)).map(Task::pos));
	}

	/** How many more helper blocks the player needs under their feet where they stand, or 0 when that does not help. */
	int higherHere(Look look, Reachable tasks, Stage stage, May may) {
		for (int higher = 1; higher <= helpers.onwards(); higher++) {
			if (count(look.grid, tasks, stage, look.place, higher) > 0 && isUseful(look.grid, tasks, may, look.place, higher)) return higher;
		}
		return 0;
	}
}
