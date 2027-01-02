package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;
import wayfarer.core.building.Air;
import wayfarer.core.building.Clicks;
import wayfarer.core.building.Hold;
import wayfarer.core.building.Nearby;
import wayfarer.core.building.Places;
import wayfarer.core.building.Turns;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Edge;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * From where the player can place which block in one tick, or take away which helper block, also after another block has come, which is not there yet.
 * Helper blocks hide nothing, because they will be gone. Client thread only.
 */
final class Views {
	/**
	 * One look at a side to click on, or at what is in the place itself.
	 *
	 * @param feet    where the player stands
	 * @param higher  on how many helper blocks
	 * @param support the block to which the side belongs
	 * @param over    which way they lean out over the edge there, or null
	 */
	record View(Pos feet, int higher, Vec3 eye, Vec3 point, Pos support, Pos over) {
	}

	/**
	 * Blocks that are not there yet.
	 *
	 * @param places where they go
	 * @param cells  what they mean for walking, in each place that they take
	 * @param boxes  what they hide
	 */
	private record Come(List<Pos> places, Map<Pos, Cell> cells, List<AABB> boxes) {
		static final Come NOTHING = helpers(List.of());

		/** Helper blocks, which fill their places, whatever the design has there. */
		static Come helpers(List<Pos> places) {
			return new Come(places, places.stream().collect(Collectors.toMap(place -> place, _ -> Cell.SOLID)), places.stream().map(place -> new AABB(BlockSurroundings.at(place))).toList());
		}

		Come and(Come other) {
			Map<Pos, Cell> all = new HashMap<>(cells);
			all.putAll(other.cells);
			return new Come(Stream.concat(places.stream(), other.places.stream()).toList(), all, Stream.concat(boxes.stream(), other.boxes.stream()).toList());
		}
	}

	/** When a block is placed: what is there to click on by then, and where the player can stand. */
	private enum When {
		/** On what is there, from where they get to now. */
		NOW,
		/** On what is still to be placed as well, from where they get to now. */
		SOON,
		/**
		 * On what is to hold it as soon as that is there, such as the first block of a ceiling for a lamp below it, when all is there that belongs below the layer of
		 * that one: the room is still open then.
		 */
		HELD,
		/** On what is there or belongs below its layer when all of that is there, from where they get to by then, see {@link Turns}. */
		FIRST_IN_TURN,
		/** The same also on others of its layer. */
		IN_TURN,
		/** The same as the last one of its layer, such as the edge of a roof that hangs on to the rest of it, on which the player stands. */
		LAST_IN_TURN,
		/** The same as {@link #SOON} from where they still get to when the building is finished, whose floors, walls and roof can be in the way then. */
		LATER
	}

	/** A row, told by one of its places, and the block that has come before it. */
	private record Begun(Pos row, Pos block) {
	}

	/**
	 * That there was no view of a place.
	 *
	 * @param from from where it was looked for
	 * @param time when, see {@link Places#hasGrown}
	 */
	private record None(Places from, int time) {
	}

	/** A view of each place, for each time, or null where there is none. */
	static final class Found {
		private final Map<When, Map<Pos, View>> views = new EnumMap<>(When.class);
		/** From where there was none, for each time but now. That stays so while the building grows: what is still to come counts as there already. */
		private final Map<When, Map<Pos, None>> none = new EnumMap<>(When.class);
		/** From where, and on how many helper blocks at the most, they were looked for last. */
		private Places from = new Nearby(Set.of());
		private Places lasting = from;
		private int highest;

		private Map<Pos, View> of(When when) {
			return views.computeIfAbsent(when, _ -> new HashMap<>());
		}

		private Map<Pos, None> none(When when) {
			return none.computeIfAbsent(when, _ -> new HashMap<>());
		}

		/** The same places as last time are told by the same object. */
		private void lookFrom(Places from, Places lasting, int highest) {
			if (highest != this.highest) forget();
			this.highest = highest;
			if (!from.equals(this.from)) this.from = from;
			if (!lasting.equals(this.lasting)) this.lasting = lasting;
		}

		/** Forgets where there was none, because something has gone that was in the way. */
		void forget() {
			none.clear();
		}

		/** Forgets that of the places beside a block that has come, against which they can be placed now. */
		void comesBeside(Pos block) {
			none.values().forEach(places -> places.keySet().removeAll(Hold.around(block)));
		}
	}

	/** How far in front of a side to look at, and to go on behind a helper block, in blocks. Any length does that is not lost by rounding. */
	private static final double BEFORE = 0.001;
	/**
	 * Derived: how far above a place the eyes of who stands there can be at the most, in blocks: the body, up to a block of floor, and the block that they build up
	 * under themselves.
	 */
	private static final double HIGHEST_EYES = Body.HEIGHT + 2;
	/**
	 * Derived: how much farther than those eyes something can be above or below a place that is in the way there: a block can be two high, and the one of a row that
	 * comes first is at most two lower or higher, because the layers of whose turn they come are the same, and that is no more than two above a place, see {@link Site#turn}.
	 */
	private static final int UP_OR_DOWN = 4;
	/** To which sides of the middle to look as well, along each of the two axes of a side. */
	private static final int[][] ASIDE = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
	/** The ways in which they can lean out over an edge. */
	private static final List<Pos> WAYS = Direction.Plane.HORIZONTAL.stream().map(way -> new Pos(way.getStepX(), 0, way.getStepZ())).toList();

	private final LocalPlayer player;
	private final Site site;
	private final Helpers helpers;
	private final Grid grid;
	private final Grid finished;
	private final Places from;
	private final Places lasting;
	private final Turns turns;
	private final int highest;
	private final double range;
	private final Found before;
	/** What was looked at already, with null where there is no view. */
	private final Found found = new Found();
	/** Those from where the player can walk now, as far as they were asked for. */
	private final Map<Pos, Optional<View>> walking = new HashMap<>();
	private final Air air;
	private final Map<Grid, Map<Pos, Integer>> heights = new IdentityHashMap<>();
	/** The same for all places from which something was looked for. */
	private final Map<Collection<Pos>, Places> near = new IdentityHashMap<>();
	/** The world when it is the turn of a layer, but without what belongs to a place below that. */
	private final Map<Integer, Map<Pos, Grid>> without = new HashMap<>();
	private final Map<Pos, Set<Pos>> rows = new HashMap<>();
	/** Whether one of a row can still be placed in its turn when a block has come before it, and the player gets only to a region, or null for all. */
	private final Map<Region, Map<Begun, Boolean>> begun = new IdentityHashMap<>();
	private final Map<Pos, Map<Pos, Cell>> cells = new HashMap<>();
	private final Map<Pos, List<AABB>> boxes = new HashMap<>();
	private final Map<Pos, List<AABB>> taken = new HashMap<>();
	/** For each place that was asked for, the room that is to stay free for it. */
	private final Map<Pos, Optional<AABB>> rooms = new HashMap<>();
	private final Map<Pos, Turning> turnings = new HashMap<>();

	/**
	 * @param grid    the world in which the player walks
	 * @param finished the same with the whole building in it
	 * @param from    the places where they can stand
	 * @param lasting those to which they get when the building is finished, also on top of what is still to be placed
	 * @param turns   where they get to when it is the turn of a layer; null for whoever asks only for what they can do now
	 * @param highest on how many helper blocks they can do so
	 * @param before  what was found last, because it is good for the next tick as a rule. What is found now is added to it
	 */
	Views(LocalPlayer player, Site site, Helpers helpers, Grid grid, Grid finished, Places from, Places lasting, Turns turns,
			int highest, Found before) {
		this.player = player;
		this.site = site;
		this.helpers = helpers;
		this.grid = grid;
		this.finished = finished;
		this.from = from;
		this.lasting = lasting;
		this.turns = turns;
		this.highest = highest;
		this.before = before;
		before.lookFrom(from, lasting, highest);
		range = player.blockInteractionRange() - Reachable.OFF_MIDDLE;
		// Under the open sky there is more air than Air ever looks at, which counts as a way out. High up on a tower, it would look at so much of it each time.
		air = new Air((block, beside) -> !helpers.has(block) && site.shuts(block, beside), at -> at.y() >= site.surface(at.x(), at.z()) || from.has(at.down(1)));
	}

	/** The same for a player who gets to other places. */
	Views from(Set<Pos> places) {
		return in(grid, near(places), new Found());
	}

	/** The same in another world. */
	Views in(Grid world, Places places, Found before) {
		return new Views(player, site, helpers, world, finished, places, lasting, turns, highest, before);
	}

	/** The same for a player who is in these places when the building is finished. */
	Views within(Places places, Found before) {
		return new Views(player, site, helpers, grid, finished, from, places, turns, highest, before);
	}

	/** One of a place that needs a block, or that has a helper block, as things are now, or null: one without helper blocks where there is one. */
	View of(Pos place) {
		return of(place, When.NOW);
	}

	/** The same for one that waits for another block. */
	View soon(Pos place) {
		return of(place, When.SOON);
	}

	/** Whether that place can still get its block when the floors, the walls and the roof of the building are there. */
	boolean comesLater(Pos place) {
		return of(place, When.LATER) != null;
	}

	/** Whether that place can get its block sooner or later. */
	boolean comes(Pos place) {
		return comesLater(place) || of(place, When.SOON) != null || comesInTurn(place);
	}

	/** Whether that place can get its block when it is the turn of its layer. */
	boolean comesInTurn(Pos place) {
		return (of(place, When.IN_TURN) != null || of(place, When.LAST_IN_TURN) != null) && begins(row(place), first -> of(first, When.FIRST_IN_TURN) != null);
	}

	/** Whether one of a row can be the first, because then the others can come after it. A row that touches nothing else begins with helper blocks. */
	private boolean begins(Set<Pos> row, Predicate<Pos> canBeFirst) {
		return row.stream().anyMatch(canBeFirst) || helpers.wayUp() > 0
			&& row.stream().noneMatch(one -> Hold.touches(one, beside -> site.isSolid(beside) || site.isWanted(beside) && site.turn(beside) < site.turn(one)));
	}

	/** Those that are still to come to the same layer and touch it, or one another. */
	private Set<Pos> row(Pos place) {
		Set<Pos> known = rows.get(place);
		if (known != null) return known;
		Set<Pos> row = new LinkedHashSet<>(Set.of(place));
		Deque<Pos> next = new ArrayDeque<>(row);
		while (!next.isEmpty()) {
			for (Pos beside : Hold.around(next.remove())) {
				if (site.isWanted(beside) && !site.isSolid(beside) && site.turn(beside) == site.turn(place) && row.add(beside)) next.add(beside);
			}
		}
		row.forEach(one -> rows.put(one, row));
		return row;
	}

	private View of(Pos place, When when) {
		Map<Pos, View> known = found.of(when);
		if (known.containsKey(place)) return known.get(place);
		// What is found of a helper block says nothing of the one that comes to its place after it.
		Map<Pos, View> last = isThere(place) ? new HashMap<>() : before.of(when);
		Places places = when == When.NOW || isThere(place) ? null : told(when, place);
		if (places != null && isNone(before.none(when).get(place), places, place)) return null;
		View view = isStillThere(place, last.get(place), when) ? last.get(place) : search(from(when, place), place, Come.NOTHING, when, 0, (_, _) -> true);
		if (view == null && highest > 0) view = search(from(when, place), place, Come.NOTHING, when, highest, (_, _) -> true);
		known.put(place, view);
		last.put(place, view);
		// Whether the air leads there depends on where the player gets to now as well.
		if (view == null && places != null && air.leadsFrom(place)) before.none(when).put(place, new None(places, places.time()));
		return view;
	}

	/** Whether the player does something to the block that is in that place: a helper block, or one of the design that is only to be set. */
	boolean isThere(Pos place) {
		return helpers.has(place) || site.isWanted(place) && site.isUnset(place);
	}

	/** Whether there is still no view of that place, because there is nowhere else to look for it from. */
	private boolean isNone(None last, Places from, Pos place) {
		return last != null && last.from() == from && !from.hasGrown(low(place, highest), high(place), last.time());
	}

	/** The lowest corner of where the feet can be for the hand to get to a place, on so many helper blocks at the most. */
	private Pos low(Pos place, int highest) {
		int aside = (int) Math.ceil(range);
		return place.offset(-aside, -highest - (int) Math.ceil(range + HIGHEST_EYES), -aside);
	}

	/** The highest corner of that. */
	private Pos high(Pos place) {
		int aside = (int) Math.ceil(range);
		return place.offset(aside, aside + 1, aside);
	}

	private Places near(Collection<Pos> places) {
		return near.computeIfAbsent(places, Nearby::new);
	}

	/** What tells from where the player looks then, the same object as long as these are the same places, or it knows itself when they have changed. */
	private Places told(When when, Pos place) {
		return switch (when) {
			case NOW, SOON -> before.from;
			case HELD, FIRST_IN_TURN, IN_TURN, LAST_IN_TURN -> from(when, place);
			case LATER -> before.lasting;
		};
	}

	/** The world in which the player stands then. */
	private Grid world(When when, Pos place) {
		return switch (when) {
			case NOW, SOON -> grid;
			case FIRST_IN_TURN, IN_TURN -> turns.world(site.turn(place));
			case HELD, LAST_IN_TURN -> without.computeIfAbsent(layer(when, place), _ -> new HashMap<>()).computeIfAbsent(place, _ -> turns.world(layer(when, place)).with(gone(place)));
			case LATER -> finished;
		};
	}

	private Map<Pos, Cell> gone(Pos block) {
		return cells(block).keySet().stream().collect(Collectors.toMap(place -> place, _ -> Cell.OPEN));
	}

	/** Below which layer all is there then, but for that place. */
	private int layer(When when, Pos place) {
		return switch (when) {
			case NOW, SOON -> Integer.MIN_VALUE;
			case HELD -> Math.max(place.y(), site.turn(place) - 1);
			case FIRST_IN_TURN, IN_TURN -> site.turn(place);
			case LAST_IN_TURN -> site.turn(place) + 1;
			case LATER -> Integer.MAX_VALUE;
		};
	}

	private Places from(When when, Pos place) {
		return switch (when) {
			case NOW, SOON -> from;
			case FIRST_IN_TURN, IN_TURN -> turns.places(site.turn(place));
			case HELD, LAST_IN_TURN -> turns.places(layer(when, place));
			case LATER -> lasting;
		};
	}

	private boolean isStillThere(Pos place, View last, When when) {
		return last != null && last.higher() <= highest && from(when, place).has(last.feet()) && !world(when, place).isDoorway(last.feet()) && isSupport(last.support(), when)
			&& (last.over() == null ? last.higher() == 0 || helpers.fit(world(when, place), last.feet(), last.higher()) : world(when, place).isEdge(last.feet(), last.over()))
			&& isClear(last.eye(), last.point(), place, when);
	}

	private boolean isSupport(Pos block, When when) {
		return site.isSolid(block) || when != When.NOW && site.has(block);
	}

	/**
	 * Whether a place still gets its block as things are now when {@code block} has got its block before it. One that cannot get it yet does so as soon as
	 * there is something to place it against.
	 *
	 * @param then where the player can stand by then
	 */
	boolean isLeft(Places then, Pos place, Pos block) {
		return isLeft(then, place, block, of(place) != null ? When.NOW : When.SOON);
	}

	boolean isLeft(Collection<Pos> then, Pos place, Pos block) {
		return isLeft(near(then), place, block);
	}

	/**
	 * Whether the player gets at a place from where they can walk now, but only up or down over helper blocks when {@code block} has got its block before it.
	 *
	 * @param level where they can walk
	 */
	boolean isHarder(Collection<Pos> level, Pos place, Pos block) {
		View view = walking(level, place);
		return view != null && isCut(view, block) && search(near(level), place, come(block), When.NOW, 0, (_, _) -> true) == null;
	}

	private View walking(Collection<Pos> level, Pos place) {
		return walking.computeIfAbsent(place, _ -> {
			View now = of(place);
			return Optional.ofNullable(now != null && now.higher() == 0 && level.contains(now.feet()) ? now : search(near(level), place, Come.NOTHING, When.NOW, 0, (_, _) -> true));
		}).orElse(null);
	}

	/**
	 * Whether {@code block} is out of the way of a player who places the other one: that one gets its block after it just as before, and with no more trouble.
	 * This is told at once, and holds for nearly all of the blocks around.
	 *
	 * @param level where they can walk, when it matters whether they get there without helper blocks
	 */
	boolean isAside(Pos block, Pos place, Collection<Pos> level) {
		// So it is with most places in a tower. To look for the room of each takes much longer, and needs the turns of all their layers.
		if (isFarAway(Math.abs(block.y() - place.y()))) return true;
		AABB room = rooms.computeIfAbsent(place, _ -> Optional.ofNullable(room(place, level))).orElse(null);
		if (room == null) return true;
		for (AABB taken : taken(block)) if (taken.intersects(room)) return false;
		return true;
	}

	/** Whether that many blocks up or down are too many for one block to be in the way of another. */
	private boolean isFarAway(int blocks) {
		return blocks > range + highest + HIGHEST_EYES + UP_OR_DOWN;
	}

	/** Whether {@code block} is so far below what comes with a layer that it is in the way of nothing there. A place is at most two lower than that, see {@link Site#turn}. */
	boolean isFarBelow(Pos block, int layer) {
		return isFarAway(layer - 2 - block.y());
	}

	/** The room that is to stay free so that a place gets its block just as before: for one view of it, the first time that there is one. Null when there is none. */
	private AABB room(Pos place, Collection<Pos> level) {
		View now = of(place);
		View walking = now == null || level.isEmpty() ? null : walking(level, place);
		if (now != null) return walking == null ? room(now) : room(now).minmax(room(walking));
		View view = Stream.of(When.LATER, When.SOON).map(when -> of(place, when)).filter(Objects::nonNull).findFirst().orElse(null);
		if (view != null || !comesInTurn(place)) return view == null ? null : room(view);
		// The others of its row come after the first one, so there has to be room for that one, too, when it needs any.
		return Stream.concat(Stream.of(When.IN_TURN, When.LAST_IN_TURN).map(when -> of(place, when)).filter(Objects::nonNull).limit(1),
			row(place).stream().map(first -> of(first, When.FIRST_IN_TURN)).filter(Objects::nonNull).limit(1)).map(Views::room).reduce(AABB::minmax).orElseThrow();
	}

	/** All the room in which something could be in the way of that view, and a little more, see {@link #isCut}. */
	private static AABB room(View view) {
		AABB body = new AABB(BlockSurroundings.at(view.feet())).expandTowards(0, view.higher() + 1, 0);
		if (view.over() != null) body = body.expandTowards(view.over().x(), 0, view.over().z());
		return body.minmax(new AABB(view.eye(), view.point())).inflate(BEFORE);
	}

	/** The same when it is the turn of its layer. */
	boolean isLeftInTurn(Pos place, Pos block) {
		return isLeftInTurn(place, block, null);
	}

	/**
	 * The same when {@code block}, which belongs below that layer, has closed a way.
	 *
	 * @param after where the player gets to from then on, or null when it has closed none
	 */
	boolean isLeftInTurn(Pos place, Pos block, Region after) {
		return (isLeft(place, block, after, When.IN_TURN) || isLeft(place, block, after, When.LAST_IN_TURN))
			&& begun.computeIfAbsent(after, _ -> new HashMap<>()).computeIfAbsent(new Begun(row(place).iterator().next(), block),
				_ -> begins(row(place), first -> isLeft(first, block, after, When.FIRST_IN_TURN)));
	}

	/**
	 * Whether a place in a higher layer still has its turn when {@code block} has come before it: when it is the turn of that layer, or as soon as the block is
	 * there that is to hold it.
	 */
	boolean hasItsTurn(Pos place, Pos block) {
		return site.turn(place) > block.y() && (isLeftInTurn(place, block) || block.y() < layer(When.HELD, place) && of(place, When.HELD) != null);
	}

	/** The same for a block that is {@link #isFarBelow}. */
	boolean hasItsTurn(Pos place) {
		return comesInTurn(place) || of(place, When.HELD) != null;
	}

	private boolean isLeft(Pos place, Pos block, Region after, When when) {
		return of(place, when) != null && isLeft(after == null ? from(when, place) : turns.places(layer(when, place), block.y() + 1, after), place, block, when);
	}

	/** The same when the building is finished. */
	boolean isLeftLater(Pos place, Pos block) {
		return isLeft(lasting, place, block, When.LATER);
	}

	private boolean isLeft(Places then, Pos place, Pos block, When when) {
		View view = of(place, when);
		return view != null && (then.has(view.feet()) && !isCut(view, block) || search(then, place, come(block), when, highest, (_, _) -> true) != null);
	}

	/**
	 * Whether there is one when helper blocks have come to {@code there}. The player does not stand on these.
	 *
	 * @param may whether the place may get its block from there, on so many helper blocks
	 */
	boolean isHelped(Pos place, List<Pos> there, BiPredicate<Pos, Integer> may) {
		return search(from, place, Come.helpers(there), When.NOW, highest - there.size(), may) != null;
	}

	/** Whether the player can place a helper block there when others have come to {@code there}, whatever the design has in that place. */
	boolean takesHelper(Pos place, List<Pos> there) {
		return search(grid, from, place, around(place, there, When.NOW), null, Come.helpers(there), Math.max(0, highest - there.size() - 1), When.NOW, (_, _) -> true) != null;
	}

	/** The block that the design has there. */
	private Come come(Pos block) {
		return new Come(List.of(block), cells(block), boxes(block));
	}

	private Map<Pos, Cell> cells(Pos block) {
		return cells.computeIfAbsent(block, site::cells);
	}

	/** Whether {@code block} would be in the way of that one, or of the player there. */
	boolean isCut(View view, Pos block) {
		return isIn(view.feet(), view.higher(), cells(block)) || view.over() != null && isIn(view.feet().offset(view.over().x(), 0, view.over().z()), 0, cells(block)) || boxes(block).stream().anyMatch(box -> box.clip(view.eye(), view.point()).isPresent());
	}

	/** Whether blocks in these places would take the room of a player who stands there on so many helper blocks. */
	private static boolean isIn(Pos feet, int higher, Map<Pos, Cell> cells) {
		return cells.entrySet().stream().anyMatch(taken -> taken.getKey().x() == feet.x() && taken.getKey().z() == feet.z()
			&& taken.getKey().y() >= feet.y() && taken.getKey().y() <= feet.y() + higher + 1 && (higher > 0 || taken.getValue().kind() != Cell.Kind.OPEN));
	}

	/** The places that the block takes, and what one sees of it there, which can reach a little farther. */
	private List<AABB> taken(Pos block) {
		return taken.computeIfAbsent(block, _ -> Stream.concat(cells(block).keySet().stream().map(place -> new AABB(BlockSurroundings.at(place))), boxes(block).stream()).toList());
	}

	private List<AABB> boxes(Pos block) {
		return boxes.computeIfAbsent(block, _ -> site.places(block).stream().map(taken -> {
			BlockPos at = BlockSurroundings.at(taken);
			VoxelShape shape = site.shape(block);
			return shape.isEmpty() || !taken.equals(block) ? new AABB(at) : shape.bounds().move(at);
		}).toList());
	}

	/** Whether the player can take away the helper block that has come to {@code place} when there is the block that they were for, and others of them in {@code there}, too. */
	boolean isRid(Pos place, Pos block, List<Pos> there) {
		return search(grid, from, place, outside(place), null, come(block).and(Come.helpers(there)), 0, When.NOW, (_, _) -> true) != null;
	}

	/** Whether the player can place something there, whichever way it stands then. */
	boolean isReached(Pos place) {
		return search(grid, from, place, isThere(place) ? outside(place) : around(place, List.of(), When.NOW), null, Come.NOTHING, highest, When.NOW, (_, _) -> true) != null;
	}

	private View search(Places from, Pos place, Come there, When when, int highest, BiPredicate<Pos, Integer> may) {
		Grid blocks = world(when, place);
		if (isThere(place)) return search(blocks, from, place, outside(place), null, there, 0, when, may);
		Turning turn = turnings.computeIfAbsent(place, site::turning);
		View view = search(blocks, from, place, around(place, there.places(), when).stream().filter(side -> turn == null || turn.canCome(side)).toList(), turn, there, highest, when, may);
		return view != null || when == When.NOW ? view : search(blocks, from, place, site.holding(place), null, there, highest, when, may);
	}

	/** The sides of what is in that place itself. */
	private static List<Clicks.Side> outside(Pos place) {
		return sides(_ -> place);
	}

	/** Those of the blocks around it that face to it, and of those in {@code there}, too. The other half of a bed comes only with it. */
	private List<Clicks.Side> around(Pos place, List<Pos> there, When when) {
		List<Pos> own = site.places(place);
		return sides(way -> place.offset(-way.x(), -way.y(), -way.z())).stream()
			.filter(side -> !own.contains(side.block()) && (isSupport(side.block(), when) || there.contains(side.block()))).toList();
	}

	/**
	 * Looks for a view.
	 *
	 * @param blocks  the world in which the player stands
	 * @param sides   on which the player can click
	 * @param turn    or null when it is all the same how
	 * @param there   which blocks are there then, too
	 * @param highest on how many helper blocks they can stand
	 * @param when    when the block is placed
	 * @param may     whether it can be from there, on so many of them
	 */
	private View search(Grid blocks, Places from, Pos place, List<Clicks.Side> sides, Turning turn, Come there, int highest, When when,
			BiPredicate<Pos, Integer> may) {
		if (isInTurn(when)) {
			int top = when == When.FIRST_IN_TURN ? site.turn(place) - 1 : Math.max(place.y(), site.turn(place) - 1);
			sides = sides.stream().filter(side -> side.block().y() <= top || when == When.FIRST_IN_TURN && site.isSolid(side.block())).toList();
		}
		if (sides.isEmpty()) return null;
		boolean isTaken = sides.stream().allMatch(side -> side.block().equals(place));
		Map<Pos, Cell> filled = there.cells();
		Grid world = blocks.with(filled);
		if (!air.leadsFrom(place)) return null;
		List<Pos> around = from.between(low(place, highest), high(place));
		for (Pos at : around) {
			if (isFar(at, place, highest)) continue;
			Pos feet = goneUp(at, filled);
			if (!filled.isEmpty() && !world.standable(feet)) continue;
			double floor = world.floor(feet);
			if (Double.isNaN(floor) || world.isDoorway(feet)) continue;
			// To place something the player sneaks, but not to take something away or to set it.
			Vec3 low = isTaken ? eyes(feet, floor).add(0, player.getEyeHeight(Pose.STANDING) - player.getEyeHeight(Pose.CROUCHING), 0) : eyes(feet, floor);
			if (Clicks.isTooFar(place, low.x, low.y, low.z, highest, range)) continue;
			for (int higher = 0; higher <= highest && !isIn(feet, higher, filled); higher++) {
				Vec3 eye = low.add(0, higher, 0);
				Clicks.Eye eyes = new Clicks.Eye(eye.x, eye.y, eye.z, Reachable.OFF_EACH);
				// How high a pillar can be there takes longer to tell than all that is asked before.
				if (eyes.isAbove(place) || higher > 0 && higher > height(when == When.HELD || when == When.LAST_IN_TURN ? turns.world(layer(when, place)) : blocks, at)) break;
				View view = isTaken ? look(feet, eye, place, there.boxes(), when) : look(feet, higher, null, eye, eyes, place, sides, turn, there.boxes(), when);
				if (view != null && may.test(feet, higher)) return view;
			}
		}
		// Nobody leans out to take something away.
		if (isTaken) return null;
		for (Pos at : around) {
			if (isFar(at, place, 0)) continue;
			Pos feet = goneUp(at, filled);
			// What is to come to the place is there already in the finished building, but nobody can lean out from on top of it.
			if (!world.standable(feet) || world.isDoorway(feet) || Stream.of(feet.down(1), feet, feet.up(1)).anyMatch(place::equals)) continue;
			for (Pos over : WAYS) {
				Vec3 eye = eyes(feet, world.floor(feet)).add(new Vec3(over.x(), 0, over.z()).scale(0.5 + Edge.OUT));
				if (Clicks.isTooFar(place, eye.x, eye.y, eye.z, 0, range)) continue;
				Clicks.Eye eyes = new Clicks.Eye(eye.x, eye.y, eye.z, 0, world.floor(feet));
				if (eyes.isAbove(place) || !world.isEdge(feet, over)) continue;
				View view = look(feet, 0, over, eye, eyes, place, sides, turn, there.boxes(), when);
				if (view != null && may.test(feet, 0)) return view;
			}
		}
		return null;
	}

	private static boolean isInTurn(When when) {
		return when == When.HELD || when == When.FIRST_IN_TURN || when == When.IN_TURN || when == When.LAST_IN_TURN;
	}

	/** Whether the hand does not get there from those feet, on so many helper blocks at the most, as far as that can be told without looking at the world. */
	private boolean isFar(Pos feet, Pos place, int highest) {
		if (place.y() - feet.y() - highest > range + HIGHEST_EYES || feet.y() - place.y() > range + 1) return true;
		// Without a root, because this is asked for all of the places around each block.
		return Mth.square(feet.x() - place.x()) + Mth.square(feet.z() - place.z()) > Mth.square(range);
	}

	/** Whoever builds up what they stand on goes up with it. */
	private static Pos goneUp(Pos feet, Map<Pos, Cell> filled) {
		return filled.containsKey(feet) ? feet.up(1) : feet;
	}

	private Vec3 eyes(Pos feet, double floor) {
		return SneakInput.eyes(player, new Vec3(feet.x() + 0.5, floor, feet.z() + 0.5));
	}

	/** The first side that they can click on with the eyes there, or null. */
	private View look(Pos feet, int higher, Pos over, Vec3 eye, Clicks.Eye eyes, Pos place, List<Clicks.Side> sides, Turning turn, List<AABB> between, When when) {
		for (Clicks.Side side : sides) {
			// Only then the player tries it once they are there.
			if (!Clicks.isInReach(side, eyes, range, turn)) continue;
			for (Vec3 point : points(side)) {
				// Some of a side can be in reach, and this point of it not.
				if (!point.closerThan(eye, range)) continue;
				Vec3 look = point.subtract(eye);
				if (turn != null && !turn.comes(side, point.y > place.y() + 0.5, look.x, look.y, look.z)) continue;
				if (between.stream().noneMatch(box -> box.clip(eye, point).isPresent()) && isClear(eye, point, place, when)) {
					return new View(feet, higher, eye, point, side.block(), over);
				}
			}
		}
		return null;
	}

	/** The first point of the block in that place itself that they can see with the eyes there, as {@link Sight} looks for it when it is their turn, or null. */
	private View look(Pos feet, Vec3 eye, Pos place, List<AABB> between, When when) {
		AABB box = Sight.box(player, BlockSurroundings.at(place));
		for (Vec3 to : Sight.points(box)) {
			Vec3 point = box.clip(eye, to).orElse(null);
			if (point == null || !point.closerThan(eye, range) || between.stream().anyMatch(other -> other.clip(eye, point).isPresent()) || !isClear(eye, point, place, when)) continue;
			return new View(feet, 0, eye, point, place, null);
		}
		return null;
	}

	/** The sides that face in each way, of the block that is there for it. */
	private static List<Clicks.Side> sides(UnaryOperator<Pos> block) {
		return Stream.of(Direction.values()).map(way -> new Pos(way.getStepX(), way.getStepY(), way.getStepZ())).map(way -> new Clicks.Side(block.apply(way), way)).toList();
	}

	/** On how many helper blocks the player can stand there. */
	private int height(Grid blocks, Pos feet) {
		return heights.computeIfAbsent(blocks, _ -> new HashMap<>()).computeIfAbsent(feet, _ -> Math.max(0, helpers.most(blocks, feet, highest)));
	}

	/** Points right in front of that side. */
	private static List<Vec3> points(Clicks.Side side) {
		Vec3 out = new Vec3(side.way().x(), side.way().y(), side.way().z());
		Vec3 middle = Vec3.atCenterOf(BlockSurroundings.at(side.block())).add(out.scale(0.5 + BEFORE));
		List<Vec3> points = new ArrayList<>(List.of(middle));
		Vec3 along = (side.way().x() == 0 ? new Vec3(1, 0, 0) : new Vec3(0, 0, 1)).scale(Sight.ASIDE);
		Vec3 up = (side.way().y() == 0 ? new Vec3(0, 1, 0) : new Vec3(0, 0, 1)).scale(Sight.ASIDE);
		for (int[] aside : ASIDE) points.add(middle.add(along.scale(aside[0])).add(up.scale(aside[1])));
		return points;
	}

	private boolean isClear(Vec3 eye, Vec3 point, Pos place, When when) {
		int layer = layer(when, place);
		return isClear(eye, point, place) && (when == When.NOW || when == When.SOON || BlockGetter.traverseBlocks(eye, point, place, (own, at) -> {
			Pos there = BlockSurroundings.pos(at);
			return !there.equals(own) && there.y() < layer && site.closesIn(there) && boxes(there).stream().anyMatch(box -> box.clip(eye, point).isPresent()) ? false : null;
		}, _ -> true));
	}

	/** Whether no block is between these points, other than one in {@code place}. */
	private boolean isClear(Vec3 from, Vec3 to, Pos place) {
		BlockHitResult hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		if (hit.getType() == HitResult.Type.MISS || BlockSurroundings.pos(hit.getBlockPos()).equals(place)) return true;
		if (!helpers.has(BlockSurroundings.pos(hit.getBlockPos()))) return false;
		Vec3 behind = new AABB(hit.getBlockPos()).clip(to, from).orElse(null);
		return behind == null || isClear(behind.add(to.subtract(from).normalize().scale(BEFORE)), to, place);
	}
}
