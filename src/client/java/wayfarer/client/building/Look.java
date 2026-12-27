package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoorBlock;
import wayfarer.client.nav.Walking;
import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The world around the player in one tick, and where they get to in it. Client thread only. */
final class Look {
	/**
	 * Design choice: how many places to look at for one to stand, the nearest ones. On flat ground these are about 30 blocks to each side. Estimated from
	 * the time that {@link wayfarer.core.nav.PathFinder#MAX_VISITED} takes, this is a tenth of a tick. Cost: for a place farther away there is another search.
	 */
	static final int AROUND = 2_000;

	/** The blocks, for one who goes around doors, open or not, and does not think of the way back. */
	final Grid blocks;
	/** The same for one who does. */
	final Grid grid;
	final Pos place;
	private final Plot plot;
	/** The world without the pillar on which the player stands, because it goes before they walk. */
	final Grid ground;
	private final Pos foot;
	private final Helpers helpers;
	/** The place where the lowest pillar stands of those over which the player has got up, or where they are without one. */
	private final Pos base;
	/** The place on top of the last pillar that they have left, or null. */
	private final Pos top;
	/** The world without the pillar on which the player stands, but with those that they have left. */
	private final Grid standing;
	private Map<Pos, WayBack> backs;
	/** Where each pillar stands but the lowest, with the top of the one before it. */
	private final Map<Pos, Pos> feet = new HashMap<>();
	private Region up;
	private Region lowest;
	private final Map<Pos, Boolean> closing = new HashMap<>();
	private final Map<Pos, Boolean> forGood = new HashMap<>();
	/** Where the player gets to on each level between the pillars that they have left, the lowest first, and where each of these begins. */
	private Map<Pos, Region> levels;
	private final Map<List<Region>, Region> together = new HashMap<>();
	private final Map<Pos, List<Region>> parts = new HashMap<>();
	private final List<Region> below = new ArrayList<>();
	private Region region;
	private Map<Pos, Double> level;

	Look(LocalPlayer player, Plot plot, Helpers helpers) {
		this(player, plot, helpers, Walking.around(player).withoutDoorways());
	}

	/** @param blocks as {@link #blocks} */
	Look(LocalPlayer player, Plot plot, Helpers helpers, Grid blocks) {
		this.plot = plot;
		this.blocks = blocks.remembered();
		grid = this.blocks.andBack();
		place = Walking.place(player, grid);
		this.helpers = helpers;
		helpers.look(this.blocks, place);
		foot = helpers.foot(place);
		List<List<Pos>> left = helpers.left();
		base = left.isEmpty() ? foot : left.getFirst().getFirst();
		top = left.isEmpty() ? null : left.getLast().getLast().up(1);
		Set<Pos> pillar = helpers.hold(place) ? Set.copyOf(helpers.pillar()) : Set.of();
		standing = without(pillar);
		ground = without(Stream.concat(left.stream().flatMap(List::stream), pillar.stream()).collect(Collectors.toSet()));
	}

	private Grid without(Set<Pos> gone) {
		return gone.isEmpty() ? blocks : blocks.with(gone.stream().collect(Collectors.toMap(block -> block, _ -> Cell.OPEN))).remembered();
	}

	/** Where the player gets to once they are down from the pillar, also over those that they have left before. */
	Region region() {
		if (region == null) {
			region = Region.around(ground.andBack(), foot, AROUND);
			levels = new LinkedHashMap<>();
			levels.put(foot, region);
			List<List<Pos>> left = helpers.left();
			if (!left.isEmpty()) {
				Map<Pos, Double> all = new LinkedHashMap<>(region.ticks());
				boolean whole = region.whole();
				double ticks = 0;
				for (List<Pos> pillar : left.reversed()) {
					ticks += pillar.size() * helpers.each(pillar.getFirst());
					double before = ticks;
					Region below = Region.around(ground.andBack(), pillar.getFirst(), AROUND);
					levels.put(pillar.getFirst(), below);
					below.ticks().forEach((place, way) -> all.putIfAbsent(place, before + way));
					whole &= below.whole();
				}
				region = new Region(all, whole);
			}
			if (helpers.hold(place) && !up().isEmpty()) {
				levels.put(up().keySet().iterator().next(), up);
				Map<Pos, Double> all = new LinkedHashMap<>(region.ticks());
				up().forEach(all::putIfAbsent);
				region = new Region(all, region.whole());
			}
		}
		return region;
	}

	/** Where they get to without going up or down over a pillar, each with how long the way there takes. */
	Map<Pos, Double> level() {
		if (level == null) {
			region();
			if (helpers.hold(place)) {
				level = levels.get(foot).ticks();
			} else if (helpers.left().isEmpty()) {
				level = region.ticks();
			} else {
				level = new LinkedHashMap<>(Region.around(standing.andBack(), place, AROUND).ticks());
				// On the pillar itself, the player is on the way down.
				level.remove(top);
			}
		}
		return level;
	}

	/** Where they get to from the ground, without any pillar. */
	private Region lowest() {
		if (lowest == null) lowest = base.equals(foot) && helpers.left().isEmpty() ? region() : Region.around(ground.andBack(), base, AROUND);
		return lowest;
	}

	/** How many places these are. */
	int wide() {
		return lowest().ticks().size();
	}

	/** Where the player gets to from the top of the pillar on which they stand, and not without it, each with how long the way there takes. */
	Map<Pos, Double> up() {
		if (up == null) {
			Map<Pos, Double> all = new LinkedHashMap<>(Region.around(grid, place, AROUND).ticks());
			all.keySet().removeIf(to -> levels.values().stream().anyMatch(level -> level.has(to)) || to.equals(place));
			up = new Region(all, true);
		}
		return up.ticks();
	}

	/** Whether that is one to which they get only over a pillar. */
	boolean isUp(Pos to) {
		return !lowest().has(to);
	}

	/**
	 * Whether a player who is up there does not get down any more when that block is there: back to the pillar over which they have got up, or from the foot
	 * of one that stands on the building back to the one before it.
	 */
	boolean cutsPillar(Pos at, Pos block) {
		// Whoever is on top of a pillar takes it away under their feet, and goes back from where it stood.
		Pos from = at.equals(place) ? foot : at;
		boolean beside = helpers.hold(place) && up().containsKey(from);
		if (!beside && top == null || !isUp(from)) return false;
		if (backs == null) backs = backs();
		return backs.get(beside ? place : top).isCut(from, block) || feet.entrySet().stream().anyMatch(foot -> backs.get(foot.getValue()).isCut(foot.getKey(), block));
	}

	/** The way back from the building to {@code to}, which is where a pillar that is not there yet would lead to. */
	WayBack wayBack(Pos to, Predicate<Pos> reached) {
		return new WayBack(blocks, to, plot, reached);
	}

	/** Whether that is the place on top of the last pillar that the player has left, from which they only come down. */
	boolean isTop(Pos at) {
		return at.equals(top);
	}

	/** The way back to the top of each pillar. */
	private Map<Pos, WayBack> backs() {
		Map<Pos, WayBack> all = new HashMap<>();
		Set<Pos> gone = new HashSet<>();
		Pos after = null;
		List<List<Pos>> pillars = new ArrayList<>(helpers.left());
		if (helpers.hold(place)) pillars.add(helpers.pillar());
		for (List<Pos> pillar : pillars.reversed()) {
			Pos on = pillar.getLast().up(1);
			all.put(on, new WayBack(without(Set.copyOf(gone)), on, plot, region()::has));
			if (after != null) feet.put(after, on);
			after = pillar.getFirst();
			gone.addAll(pillar);
		}
		return all;
	}

	/**
	 * The world without helper blocks when the work is done.
	 *
	 * @param finished what the work means for walking by then
	 */
	Grid finished(Map<Pos, Cell> finished) {
		return ground.with(finished).remembered();
	}

	/**
	 * The places at the building to which the player gets when the work is done, but for its doors: from outside when there is one there.
	 *
	 * @param finished what the work means for walking by then
	 * @param near     how far from the building a place can be at the most
	 */
	List<Pos> lasting(Map<Pos, Cell> finished, int near) {
		Grid then = finished(finished);
		Box box = plot.box();
		Box all = new Box(box.x1() - near, box.y1(), box.z1() - near, box.x2() + near, box.y2(), box.z2() + near);
		Grid around = then.with((x, y, z) -> WaysOut.isAt(all, new Pos(x, y, z)) ? then.cell(x, y, z) : Cell.AVOID).andBack();
		List<Pos> places = region().ticks().keySet().stream().filter(around::standable).toList();
		if (places.isEmpty()) return List.of();
		Region reached = Region.around(around, places.stream().filter(place -> !plot.isWithin(place)).findFirst().orElse(places.getFirst()), AROUND);
		return Stream.concat(reached.ticks().keySet().stream(), WaysUp.onTop(around, reached, box, helpers.wayUp()).stream()).toList();
	}

	/**
	 * Whether the player gets there without the pillar on which they stand. A way that is there only as long as they stand on it is none to leave open. Without
	 * a pillar nobody would think of it, so whoever plans one would not do up there what they have planned.
	 */
	private boolean isReached(Pos at) {
		return region().has(at) && !(helpers.hold(place) && up().containsKey(at));
	}

	/** Whether the block that goes there would close a way that is open now, or one that is to be left open for as long as there is something to do: a doorway. */
	boolean closes(Pos block) {
		return closing.computeIfAbsent(block, _ -> plot.isDoor(block) || WaysOut.parts(ground, plot.cells(block), this::isReached));
	}

	/** The same, but not for a way over what is only half built, such as the steps of a wall whose layers are not finished, because that one goes anyway. */
	boolean closesForGood(Pos block) {
		return closes(block) && forGood.computeIfAbsent(block, _ -> plot.isDoor(block)
			|| WaysOut.parts(ground, plot.cells(block), place -> isReached(place) && !plot.fills(place) && !plot.fills(place.up(1))));
	}

	/** Whether the work puts a block there that is in the way of a player. */
	boolean isFilled(Pos at) {
		return plot.fills(at);
	}

	/** Whether a player at {@code from} can still get away from the building when that block is there. */
	boolean leavesWayOut(Pos from, Pos block) {
		return !WaysOut.isClosedIn(part(parts(block), ground.with(plot.cells(block)), exit(from)), wide(), plot::isWithin);
	}

	/** From where they walk away once they are down. */
	private Pos exit(Pos from) {
		return (top != null || helpers.hold(place)) && isUp(from) ? base : from;
	}

	/** The same as the world is now, for a place from which they may not get back to where they are. */
	boolean leavesWayOut(Pos from) {
		return !WaysOut.isClosedIn(part(below, ground, from), wide(), plot::isWithin);
	}

	/**
	 * Whether a player who comes down to {@code last}, because the blocks under their feet go one after the other, gets away from there, or does not get
	 * away from where they are now, either.
	 */
	boolean leavesWayDown(Pos last) {
		Grid after = blocks.with((x, y, z) -> x == last.x() && z == last.z() && y >= last.y() && y <= place.y() ? Cell.OPEN : blocks.cell(x, y, z));
		Region now = Region.around(blocks, place, AROUND);
		return WaysOut.isClosedIn(now, 0, plot::isWithin) || !WaysOut.isClosedIn(Region.around(after, last, AROUND), now.ticks().size(), plot::isWithin);
	}

	/**
	 * Whether a player at {@code from} gets no more to where others of these blocks are under their feet once that one is gone, although they do now.
	 *
	 * @param isLeft whether a block is one of them
	 */
	boolean cutsOff(Pos from, Pos block, Predicate<Pos> isLeft) {
		Grid after = ground.with(plot.cells(block)).andBack();
		Predicate<Pos> isOn = place -> isLeft.test(place.down(1)) || isLeft.test(place);
		return WaysOut.cutOff(after, block, region()::has, after(from, block)).stream()
			.anyMatch(place -> after(place, block).ticks().keySet().stream().anyMatch(isOn));
	}

	/** Where the player gets to from there when that block has closed a way, also over the pillars that they have left. */
	Region after(Pos from, Pos block) {
		Grid world = ground.with(plot.cells(block));
		region();
		if (levels.size() == 1) return part(parts(block), world, from);
		List<Region> each = levels.entrySet().stream().map(level -> part(parts(block), world, level.getValue().has(from) ? from : level.getKey())).distinct().toList();
		return together.computeIfAbsent(each, _ -> {
			Map<Pos, Double> all = new LinkedHashMap<>();
			each.forEach(level -> all.putAll(level.ticks()));
			return new Region(all, each.stream().allMatch(Region::whole));
		});
	}

	private List<Region> parts(Pos block) {
		return parts.computeIfAbsent(block, _ -> new ArrayList<>());
	}

	/** Where the player gets to from there in that world. Each part of it is searched once, and is one of the {@code known} ones then. */
	private static Region part(List<Region> known, Grid world, Pos from) {
		return known.stream().filter(part -> part.has(from)).findFirst().orElseGet(() -> {
			Region part = Region.around(world.andBack(), from, AROUND);
			known.add(part);
			return part;
		});
	}

	/** The world as it is now for one who opens the doors on their way, as goto does. One that no hand opens is as it is. */
	static Grid throughDoors(LocalPlayer player) {
		Grid blocks = Walking.around(player);
		return blocks.with((x, y, z) -> {
			Cell cell = blocks.cell(x, y, z);
			return cell.kind() == Cell.Kind.DOORWAY && player.level().getBlockState(new BlockPos(x, y, z)).getBlock() instanceof DoorBlock door
				&& door.type().canOpenByHand() ? Cell.doorway(0, 0) : cell;
		});
	}

	/** Whether the player is in a closed room now. They can open its doors. */
	static boolean isClosedIn(LocalPlayer player, Plot plot, int widest) {
		Grid blocks = throughDoors(player);
		return WaysOut.isClosedIn(Region.around(blocks, Walking.place(player, blocks), AROUND), widest, plot.box());
	}
}
