package wayfarer.core.building;

import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Where the player gets to when it is the turn of a layer: when all is there that belongs below it. From there they get at what comes to the layer, also when
 * it is out of their sight now and will be so again when the building is finished, such as the roof of a high tower. They go up with the building: where
 * they get to while they place one layer, they begin with the next one. One for each building.
 * <p>
 * What was found for a layer is kept from look to look. Only what has come or gone is looked at again, and what that changes for the layer above.
 */
public final class Turns {
	/** What was found for a layer, as things were when somebody asked for it last. */
	private static final class Turn {
		private Reach reach;
		/** Where the player gets to while they place the layer below, and begins with this one. Null when they begin where they are now. */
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
	/** On how many helper blocks the player got up then. */
	private int wayUp;
	private final Map<Integer, Turn> turns = new HashMap<>();
	/**
	 * The same for a player who gets only to some places from now on, for each layer with which they begin there. It is told by the region, because to tell it by
	 * its places takes long, and there are many blocks after which it is the same.
	 */
	private final Map<Region, Map<Integer, Map<Integer, Places>>> parted = new IdentityHashMap<>();
	private final Map<Set<Pos>, Map<Integer, Map<Integer, Places>>> partedBy = new HashMap<>();
	private final Map<Integer, Grid> worlds = new HashMap<>();
	private Scene scene;
	/** The world with all that is not held up. */
	private Grid done;
	/** Where the player gets to now. */
	private Set<Pos> from = Set.of();
	/** The lowest layer in which something is still to come. */
	private int lowest;

	/**
	 * @param finished what the whole building means for walking, but for its doors
	 * @param isThere  whether there is a block in that place
	 */
	public Turns(Map<Pos, Cell> finished, Predicate<Pos> isThere) {
		all = finished;
		this.finished = finished;
		this.isThere = isThere;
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
			turns.clear();
		}
		if (scene.wayUp() != wayUp) turns.clear();
		wayUp = scene.wayUp();
		done = scene.cleared().with(finished).remembered();
		lowest = finished.keySet().stream().filter(place -> !isThere.test(place)).mapToInt(Pos::y).min().orElse(Integer.MAX_VALUE);
		Set<Pos> others = new HashSet<>();
		now.stream().filter(place -> !from.contains(place)).forEach(others::add);
		from.stream().filter(place -> !now.contains(place)).forEach(others::add);
		from = now;
		turns.values().forEach(turn -> {
			turn.isUpToDate = false;
			if (turn.below == null) turn.others.addAll(others);
		});
		// They are done, and would keep how the world looked then.
		turns.keySet().removeIf(layer -> layer < lowest);
		parted.clear();
		partedBy.clear();
		worlds.clear();
		return this;
	}

	/** Takes note that something has come to that place, or gone from there, of the building or not. */
	public void changed(Pos block) {
		boolean isOfBuilding = finished.containsKey(block);
		turns.forEach((layer, turn) -> {
			// When it is the turn of a layer, what belongs below it is there anyway.
			if (!isOfBuilding || block.y() >= layer) turn.changed.add(block);
		});
	}

	/** The world when it is the turn of that layer. */
	public Grid world(int layer) {
		return worlds.computeIfAbsent(layer, _ -> {
			Grid cleared = scene.cleared();
			return cleared.with((x, y, z) -> (y < layer ? done : cleared).cell(x, y, z)).remembered();
		});
	}

	/** Where the player gets to in it, also over a pillar. These are the same places each time, which change with the world. */
	public Places places(int layer) {
		return reach(layer);
	}

	private Reach reach(int layer) {
		Turn turn = turns.get(layer);
		if (turn != null && turn.isUpToDate) return turn.reach;
		Reach below = layer <= lowest ? null : reach(layer - 1);
		Predicate<Pos> begins = below == null ? from::contains : below::has;
		if (turn == null) {
			turn = new Turn();
			turn.reach = scene.reach(world(layer), layer, finished.keySet().stream().filter(place -> place.y() < layer).toList(), begins, begun(below).toList());
			turns.put(layer, turn);
		} else {
			if (turn.below != below) Stream.of(turn.below, below).flatMap(this::begun).forEach(turn.others::add);
			if (!turn.changed.isEmpty() || !turn.others.isEmpty()) {
				Turn above = turns.get(layer + 1);
				Set<Pos> changed = turn.reach.change(scene.atWork(world(layer)), turn.changed, begins, turn.others);
				if (above != null && above.below == turn.reach) above.others.addAll(changed);
				turn.changed.clear();
				turn.others.clear();
			}
		}
		turn.below = below;
		turn.isUpToDate = true;
		return turn.reach;
	}

	/** Where the player begins with a layer, see {@link Turn#below}. */
	private Stream<Pos> begun(Reach below) {
		return below == null ? from.stream() : below.stream();
	}

	/**
	 * The same for a player who gets only to {@code after} from now on.
	 *
	 * @param first the first layer that they place from there
	 */
	public Places places(int layer, int first, Region after) {
		Map<Integer, Places> each = parted.computeIfAbsent(after, _ -> partedBy.computeIfAbsent(after.ticks().keySet(), _ -> new HashMap<>()))
			.computeIfAbsent(Math.max(first, lowest), _ -> new HashMap<>());
		Places known = each.get(Math.max(layer, first - 1));
		if (known == null) {
			known = layer < first ? new Nearby(after.ticks().keySet())
				: reach(layer).from(layer <= Math.max(first, lowest) ? after.ticks().keySet().stream() : places(layer - 1, first, after).stream());
			each.put(Math.max(layer, first - 1), known);
		}
		return known;
	}
}
