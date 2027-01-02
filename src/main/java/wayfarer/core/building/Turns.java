package wayfarer.core.building;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Where the player gets to when it is the turn of a layer: when all is there that belongs below it. From there they get at what comes to the layer, also when
 * it is out of their sight now and will be so again when the building is finished, such as the roof of a high tower. They go up with the building: where
 * they get to while they place one layer, they begin with the next one. One for each building.
 * <p>
 * Only a layer to which something is still to come makes a difference for those above it. So for each of these there is one {@link Turn}, and none for the others:
 * it takes no longer when there are more layers that are finished. What was found is kept from look to look. Only what has come or gone is looked at again, and what
 * that changes for the next turn.
 */
public final class Turns {
	/** Derived: what stands for the turn of the lowest layers, below which nothing is missing. It is lower than any layer. */
	private static final int NOW = Integer.MIN_VALUE;

	/** What was found for when a layer is finished and all below it, as things were when somebody asked for it last. */
	private static final class Turn {
		private Reach reach;
		/** Where the player gets to while they place that layer, and begins with the next one. Null when they begin where they are now. */
		private Reach below;
		/** Where something has come or gone since in the world by then. */
		private final Set<Pos> changed = new HashSet<>();
		/** Where they begin now and did not do so before, or the other way round, and some others. */
		private final Set<Pos> others = new HashSet<>();
		private boolean isUpToDate;
	}

	private final Map<Pos, Cell> all;
	private Set<Pos> heldUp = Set.of();
	/** The same without what is held up. */
	private Map<Pos, Cell> finished;
	private final Predicate<Pos> isThere;
	/**
	 * What is still to come to each layer, and what it means for walking, also when it is there and means something else now. There is an entry for each layer to
	 * which something is to come. Each of these maps stays as it is, because a world that somebody still has can go by it.
	 */
	private final NavigableMap<Integer, Map<Pos, Cell>> missing = new TreeMap<>();
	/** Where it is still to be seen whether something is missing. */
	private final Set<Pos> unsure = new HashSet<>();
	/** On how many helper blocks the player got up then. */
	private int wayUp;
	/** Those of the layers in {@link #missing}, and {@link #NOW}, as far as somebody has asked for them. */
	private final Map<Integer, Turn> turns = new HashMap<>();
	/**
	 * The same for a player who gets only to some places from now on, for each layer with which they begin there. It is told by the region, because to tell it by
	 * its places takes long, and there are many blocks after which it is the same.
	 */
	private final Map<Region, Map<Integer, Map<Integer, Places>>> parted = new IdentityHashMap<>();
	private final Map<Set<Pos>, Map<Integer, Map<Integer, Places>>> partedBy = new HashMap<>();
	private final Map<Region, Places> only = new IdentityHashMap<>();
	private final Map<Integer, Grid> worlds = new HashMap<>();
	private Scene scene;
	/** Where the player gets to now. */
	private Set<Pos> from = Set.of();

	/**
	 * @param finished what the whole building means for walking, but for its doors
	 * @param isThere  whether there is a block in that place
	 */
	public Turns(Map<Pos, Cell> finished, Predicate<Pos> isThere) {
		all = finished;
		this.finished = finished;
		this.isThere = isThere;
		unsure.addAll(finished.keySet());
	}

	/**
	 * Goes by how the world looks now.
	 *
	 * @param now    where the player gets to
	 * @param heldUp where no block comes for now, such as where a mob is in the way: nobody gets up over what may never be there
	 */
	public Turns look(Scene scene, Set<Pos> now, Set<Pos> heldUp) {
		this.scene = scene;
		if (!heldUp.equals(this.heldUp)) {
			this.heldUp = heldUp;
			finished = new HashMap<>(all);
			finished.keySet().removeAll(heldUp);
			missing.clear();
			unsure.addAll(finished.keySet());
			turns.clear();
		}
		if (scene.wayUp() != wayUp) turns.clear();
		wayUp = scene.wayUp();
		findMissing();
		Set<Pos> others = new HashSet<>();
		now.stream().filter(place -> !from.contains(place)).forEach(others::add);
		from.stream().filter(place -> !now.contains(place)).forEach(others::add);
		from = now;
		turns.values().forEach(turn -> {
			turn.isUpToDate = false;
			if (turn.below == null) turn.others.addAll(others);
		});
		// They are done, and would keep how the world looked then.
		turns.keySet().removeIf(layer -> layer != NOW && !missing.containsKey(layer));
		parted.clear();
		partedBy.clear();
		only.clear();
		worlds.clear();
		return this;
	}

	private void findMissing() {
		unsure.stream().filter(finished::containsKey).collect(Collectors.groupingBy(Pos::y)).forEach((layer, places) -> {
			Map<Pos, Cell> now = new HashMap<>(missing.getOrDefault(layer, Map.of()));
			places.forEach(place -> {
				Cell then = finished.get(place);
				if (isThere.test(place) && then.equals(scene.cleared().cell(place))) now.remove(place);
				else now.put(place, then);
			});
			if (now.isEmpty()) missing.remove(layer);
			else missing.put(layer, now);
		});
		unsure.clear();
	}

	/** Takes note that something has come to that place, or gone from there, of the building or not. */
	public void changed(Pos block) {
		unsure.add(block);
		boolean isOfBuilding = finished.containsKey(block);
		turns.forEach((layer, turn) -> {
			// By then, what belongs to that layer or below it is there anyway.
			if (!isOfBuilding || block.y() > layer) turn.changed.add(block);
		});
	}

	/** The layer that is the last one to be finished before it is the turn of that one. */
	private int before(int layer) {
		return Objects.requireNonNullElse(missing.lowerKey(layer), NOW);
	}

	/** The world when it is the turn of that layer. */
	public Grid world(int layer) {
		return worldAfter(before(layer));
	}

	/** The same when that one is finished: the one before it, with what is missing in the layer. So what is known of that one is known of this one, too. */
	private Grid worldAfter(int last) {
		if (last == NOW) return scene.cleared();
		Grid known = worlds.get(last);
		if (known == null) {
			known = worldAfter(before(last)).with(missing.get(last)).remembered();
			worlds.put(last, known);
		}
		return known;
	}

	/** Where the player gets to in it, also over a pillar. These are the same places each time, which change with the world. */
	public Places places(int layer) {
		return reach(before(layer));
	}

	private Reach reach(int last) {
		Turn turn = turns.get(last);
		if (turn != null && turn.isUpToDate) return turn.reach;
		Reach below = last == NOW ? null : reach(before(last));
		Predicate<Pos> begins = below == null ? from::contains : below::has;
		if (turn == null) {
			turn = new Turn();
			int air = Math.max(last, scene.box().y1()) + 1;
			turn.reach = scene.reach(worldAfter(last), air, finished.keySet().stream().filter(place -> place.y() <= last).toList(), begins,
				below == null ? from : below.stream().toList());
			turns.put(last, turn);
		} else {
			Reach before = turn.below;
			if (before != below) Stream.of(before, below).flatMap(Reach::stream).filter(place -> before.has(place) != below.has(place)).forEach(turn.others::add);
			if (!turn.changed.isEmpty() || !turn.others.isEmpty()) {
				Set<Pos> changed = turn.reach.change(scene.atWork(worldAfter(last)), turn.changed, begins, turn.others);
				Reach reach = turn.reach;
				turns.values().stream().filter(next -> next.below == reach).forEach(next -> next.others.addAll(changed));
				turn.changed.clear();
				turn.others.clear();
			}
		}
		turn.below = below;
		turn.isUpToDate = true;
		return turn.reach;
	}

	/**
	 * The same for a player who gets only to {@code after} from now on.
	 *
	 * @param first the first layer that they place from there
	 */
	public Places places(int layer, int first, Region after) {
		if (layer < first) return only.computeIfAbsent(after, _ -> new Nearby(after.ticks().keySet()));
		int last = before(layer);
		Map<Integer, Places> each = parted.computeIfAbsent(after, _ -> partedBy.computeIfAbsent(after.ticks().keySet(), _ -> new HashMap<>()))
			.computeIfAbsent(Objects.requireNonNullElse(missing.ceilingKey(first), NOW), _ -> new HashMap<>());
		Places known = each.get(last);
		if (known == null) {
			known = reach(last).from(last < first ? after.ticks().keySet().stream() : places(last, first, after).stream());
			each.put(last, known);
		}
		return known;
	}
}
