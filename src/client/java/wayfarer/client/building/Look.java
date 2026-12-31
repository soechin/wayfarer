package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoorBlock;
import wayfarer.client.nav.Walking;
import wayfarer.core.building.WaysOut;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The world around the player in one tick, and where they get to in it. Client thread only. */
final class Look {
	/**
	 * Design choice: how many places to look at for one to stand, the nearest ones, besides all of those at the building. On flat ground these are about 30
	 * blocks to each side. Estimated from the time that {@link wayfarer.core.nav.PathFinder#MAX_VISITED} takes, this is a tenth of a tick. Cost: for a place
	 * farther away there is another search.
	 */
	static final int AROUND = 2_000;

	/** The blocks, for one who does not think of the way back. Work that only digs goes around doors, open or not, and the other kind opens them. */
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
	private final Set<Pos> pillars;
	/** The other helper blocks. The player stands on them and walks over them, too, but they go as well before the work is done. */
	private final Set<Pos> beside;
	private final Box around;
	/** The world without the pillar on which the player stands, but with those that they have left. */
	private final Grid standing;
	private Grid cleared;
	/** For each world that was asked for, the same without what is farther from the building. */
	private final Map<Grid, Grid> near = new IdentityHashMap<>();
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
	/** Where they get to from each of these after a block has come, when they need not come back. */
	private final Map<Pos, Map<Region, Region>> leaving = new HashMap<>();
	private final List<Region> below = new ArrayList<>();
	/** Where they get to from the ground when they get away only without getting back; empty when that is not so, and null as long as nobody has asked. */
	private Optional<Region> last;
	private List<WaysUp.Top> tops;
	private Set<Pos> floors;
	private Region region;
	private Region farAround;
	private final Map<Region, Set<Pos>> firm = new IdentityHashMap<>();
	private Map<Pos, Double> level;

	/** @param blocks as {@link #blocks} */
	Look(LocalPlayer player, Plot plot, Helpers helpers, Grid blocks) {
		this.plot = plot;
		around = around(player, plot);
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
		pillars = Stream.concat(left.stream().flatMap(List::stream), pillar.stream()).collect(Collectors.toSet());
		ground = without(pillars);
		beside = helpers.beside();
	}

	/** What a building takes up, and the places from which the player does something there. */
	static Box around(LocalPlayer player, Plot plot) {
		int reach = (int) Math.ceil(player.blockInteractionRange());
		Box box = plot.box();
		return new Box(box.x1() - reach, box.y1(), box.z1() - reach, box.x2() + reach, box.y2(), box.z2() + reach);
	}

	/** The blocks of the pillar on which the player stands, and of those that they have left. */
	Set<Pos> pillars() {
		return pillars;
	}

	private Grid without(Set<Pos> gone) {
		return gone.isEmpty() ? blocks : blocks.with(gone.stream().collect(Collectors.toMap(block -> block, _ -> Cell.OPEN))).remembered();
	}

	/**
	 * Whether there is a block that is still there without the pillars. What comes first in the building goes by that, or it would be something else from the
	 * top of a pillar than from its foot, and the player would go up and down for nothing.
	 */
	boolean stands(Pos block) {
		return !pillars.contains(block) && plot.isSolid(block);
	}

	/**
	 * Where a player gets to from there and back: to the nearest places, and to all of those at the building, however large it is. Otherwise what they may do
	 * there would be something else from far away than from right beside it, and they would walk to and fro for nothing.
	 */
	private Region around(Grid world, Pos from) {
		return around(world, near(world), from);
	}

	/**
	 * The way to a place. Where a search all around is too long for it, such as from outside to a room high up in a large building, it leads to the building
	 * first and stays there from then on, as {@link #region} does. Otherwise the player would know that they get there, but not how.
	 */
	PathFinder.Result way(Pos to) {
		PathFinder.Result way = PathFinder.find(grid, place, Goal.at(to));
		if (way.failure() != PathFinder.Failure.TOO_FAR_TO_SEARCH) return way;
		return first(Region.around(grid, place, AROUND))
			.map(first -> PathFinder.find(grid, place, Goal.at(first)).then(PathFinder.search(near(grid), first, Goal.at(to), Integer.MAX_VALUE))).orElse(way);
	}

	/** The nearest of these places that is at the building. */
	private Optional<Pos> first(Region nearest) {
		return nearest.ticks().keySet().stream().filter(this::isNear).findFirst();
	}

	/** @param near the same world without what is farther from the building */
	private Region around(Grid world, Grid near, Pos from) {
		Region nearest = Region.around(world.andBack(), from, AROUND);
		if (nearest.whole()) return nearest;
		Pos first = first(nearest).orElse(null);
		if (first == null) return nearest;
		double before = nearest.ticks().get(first);
		Map<Pos, Double> all = new HashMap<>(nearest.ticks());
		Region.around(near.andBack(), first, Integer.MAX_VALUE).ticks().forEach((place, way) -> all.merge(place, before + way, Math::min));
		Map<Pos, Double> sorted = new LinkedHashMap<>();
		all.entrySet().stream().sorted(Map.Entry.comparingByValue()).forEach(way -> sorted.put(way.getKey(), way.getValue()));
		// Whoever gets nowhere but to the building gets to none that is missing here.
		return new Region(sorted, sorted.keySet().stream().allMatch(plot::isWithin));
	}

	/** Where the player gets to once they are down from the pillar, also over those that they have left before. */
	Region region() {
		if (region == null) {
			region = around(ground, foot);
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
					Region below = around(ground, pillar.getFirst());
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

	/** Where a player who stands on no pillar gets to far around. That takes about as long as a tick, so it is for when there is nothing to do nearer. */
	Region farAround() {
		if (farAround == null) farAround = Region.around(ground.andBack(), foot, PathFinder.MAX_VISITED);
		return farAround;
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
				level = new LinkedHashMap<>(around(standing, place).ticks());
				// On the pillar itself, the player is on the way down.
				level.remove(top);
			}
		}
		return level;
	}

	/** Where they get to from the ground, without any pillar. */
	private Region lowest() {
		if (lowest == null) lowest = base.equals(foot) && helpers.left().isEmpty() ? region() : around(ground, base);
		return lowest;
	}

	/** How many places these are. */
	int wide() {
		return lowest().ticks().size();
	}

	/** Where the player gets to from the top of the pillar on which they stand, and not without it, each with how long the way there takes. */
	Map<Pos, Double> up() {
		if (up == null) {
			Map<Pos, Double> all = new LinkedHashMap<>(around(blocks, place).ticks());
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
		return wayBack(blocks, to, reached);
	}

	/** The same in that world. It ends near the building, see {@link #near}, so that what is asked before there is a pillar and on top of it is answered alike. */
	private WayBack wayBack(Grid world, Pos to, Predicate<Pos> reached) {
		// A pillar can stand farther away, at the edge of a roof that is not part of the building.
		return new WayBack(isNear(to) ? near(world) : world, to, plot, reached);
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
			all.put(on, wayBack(without(Set.copyOf(gone)), on, region()::has));
			if (after != null) feet.put(after, on);
			after = pillar.getFirst();
			gone.addAll(pillar);
		}
		return all;
	}

	/** The places of a region but for those on top of a helper block. Another helper block that can be reached only from there would stay when that one goes first. */
	Set<Pos> firm(Region region) {
		return firm.computeIfAbsent(region, _ -> region.ticks().keySet().stream().filter(place -> !beside.contains(place.down(1))).collect(Collectors.toCollection(LinkedHashSet::new)));
	}

	/** The world without helper blocks. */
	Grid cleared() {
		if (cleared == null) cleared = without(Stream.concat(pillars.stream(), beside.stream()).collect(Collectors.toSet()));
		return cleared;
	}

	/**
	 * The same when the work is done.
	 *
	 * @param finished what the work means for walking by then
	 */
	Grid finished(Map<Pos, Cell> finished) {
		return finished.isEmpty() ? cleared() : cleared().with(finished).remembered();
	}

	/**
	 * The places at the building to which the player gets when the work is done, but for its doors: from outside as soon as they get there now, be it down from
	 * a wall, so that they do not get back.
	 *
	 * @param finished what the work means for walking by then
	 * @param areas    those of that world, as far as they are known
	 */
	Set<Pos> lasting(Map<Pos, Cell> finished, Areas areas) {
		Grid then = near(finished(finished)).andBack();
		Pos outside = Stream.<Supplier<Region>>of(this::region, () -> Region.around(ground, base, AROUND)).flatMap(from -> from.get().ticks().keySet().stream())
			.filter(place -> !plot.isWithin(place) && then.standable(place)).findFirst().orElse(null);
		return onward(then, finished.keySet(), outside == null ? region().ticks().keySet() : List.of(outside), areas);
	}

	/**
	 * The places at the building to which the player gets in that world from outside and back, also over a pillar. Outside is the farthest place to which they get
	 * now, because the nearest one can be in a room of which only a part belongs to the building.
	 *
	 * @param blocks what of the building is there other than now
	 */
	Set<Pos> fromOutside(Grid then, Collection<Pos> blocks) {
		Grid world = near(then).andBack();
		return region().ticks().keySet().stream().filter(place -> !plot.isWithin(place) && world.standable(place)).reduce((_, farther) -> farther)
			.map(outside -> onward(world, blocks, List.of(outside), new Areas())).orElse(Set.of());
	}

	/**
	 * The places in rooms into which nobody gets when the work is done, also when a part of such a room is there already. A place under the open sky is in none.
	 *
	 * @param finished what the work means for walking by then
	 * @param lasting  where the player gets to by then
	 */
	Set<Pos> closedRooms(Map<Pos, Cell> finished, Set<Pos> lasting) {
		Grid then = near(finished(finished)).andBack();
		return Stream.of(region().ticks().keySet(), floors(), finished.keySet()).flatMap(Set::stream).flatMap(place -> Stream.of(place, place.up(1)))
			.filter(place -> !lasting.contains(place) && then.standable(place) && (!isOutside(then, place) || plot.isCovered(place))).collect(Collectors.toSet());
	}

	/**
	 * The places at the building to which the player gets from any of these when a part of the work is done, and from which they get away again: nobody stays
	 * under a roof that closes, for something that they could have placed before. Whoever is closed in already gets to what is there.
	 *
	 * @param then  the {@link #finished} world by then
	 * @param done  where the blocks of that part are
	 * @param from  where they can be while they do it; whoever builds up what they stand on goes up with it
	 * @param areas those of that world, as far as they are known
	 */
	Set<Pos> goingOn(Grid then, Collection<Pos> done, Collection<Pos> from, Areas areas) {
		return onward(near(then).andBack(), done, from, areas);
	}

	/**
	 * @param then   a world that ends near the building, so that there is no need to end the search anywhere else
	 * @param blocks what of the building is there by then
	 */
	private Set<Pos> onward(Grid then, Collection<Pos> blocks, Collection<Pos> from, Areas areas) {
		return areas.from(then, from, place -> isNear(place) ? onTop(then, place, plot.box().y2() + 1) : place, at -> isOutside(then, at), reached -> {
			Set<Pos> floors = new LinkedHashSet<>(floors());
			blocks.forEach(block -> floors.addAll(List.of(block, block.up(1))));
			reached.addAll(WaysUp.onTop(then, floors, reached, helpers.wayUp()));
			return reached;
		});
	}

	/** The places at the building, and right beside it, where there can be something to stand on now, also on a pillar: those with a block, and those above one. */
	Set<Pos> floors() {
		if (floors == null) {
			floors = new LinkedHashSet<>();
			Box box = plot.box();
			for (int x = box.x1() - 1; x <= box.x2() + 1; x++) {
				for (int z = box.z1() - 1; z <= box.z2() + 1; z++) {
					int highest = Math.min(box.y2() + 1, plot.surface(x, z));
					boolean below = highest >= box.y1() && blocks.cell(x, box.y1() - 1, z).kind() != Cell.Kind.OPEN;
					for (int y = box.y1(); y <= highest; y++) {
						boolean here = blocks.cell(x, y, z).kind() != Cell.Kind.OPEN;
						if (below || here) floors.add(new Pos(x, y, z));
						below = here;
					}
				}
			}
		}
		return floors;
	}

	/** Whether nothing of the building is around the player there, or above them, so that they get away, be it over helper blocks. */
	private boolean isOutside(Grid grid, Pos at) {
		return !plot.isWithin(at) || IntStream.rangeClosed(at.y() + 2, plot.box().y2()).allMatch(y -> grid.cell(at.x(), y, at.z()).kind() == Cell.Kind.OPEN);
	}

	/**
	 * That world without what is farther from the building, so that looking for ways ends there. Design choice. Cost: where the only way leads farther around,
	 * such as along a cliff, there is none for the building.
	 */
	private Grid near(Grid world) {
		return near.computeIfAbsent(world, _ -> world.within(new Pos(around.x1(), around.y1(), around.z1()), new Pos(around.x2(), around.y2(), around.z2())).remembered());
	}

	private boolean isNear(Pos place) {
		return WaysOut.isAt(around, place);
	}

	/** The place on top of what has come to where the feet were, from there up to {@code highest}. */
	private static Pos onTop(Grid grid, Pos place, int highest) {
		while (place.y() < highest && !grid.open(List.of(place)) && !grid.standable(place)) place = place.up(1);
		return place;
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
		return closing.computeIfAbsent(block, _ -> plot.bars(block) || WaysOut.parts(near(ground), plot.cells(block), this::isReached) || closesLastWay(block) || closesWayUp(block));
	}

	/** Where the player gets to, also over a pillar that is not there yet, of so many blocks at the most. */
	Set<Pos> alsoUp(int highest) {
		Set<Pos> all = new LinkedHashSet<>(region().ticks().keySet());
		tops().stream().filter(top -> top.higher() <= highest).forEach(top -> all.addAll(top.places()));
		return all;
	}

	private List<WaysUp.Top> tops() {
		if (tops == null) tops = WaysUp.tops(ground.andBack(), floors(), region().ticks().keySet(), helpers.wayUp(), true);
		return tops;
	}

	/** Whether the block goes into the last gap through which the player gets up on the building over a pillar, such as the one in a floor above them. */
	private boolean closesWayUp(Pos block) {
		return tops().stream().anyMatch(top -> top.isCut(plot.cells(block).keySet()));
	}

	/**
	 * Whether the block parts places up on the building between which the player walks only once they are up there over a pillar, also the one on which they
	 * stand, such as a room from the top of its wall by the last gap in that.
	 */
	boolean partsUp(Pos block) {
		return Stream.concat(tops().stream().map(WaysUp.Top::places), helpers.hold(place) ? Stream.of(up().keySet()) : Stream.of())
			.anyMatch(up -> WaysOut.parts(near(ground), plot.cells(block), up::contains));
	}

	/** Where the player gets to with a pillar and without one when that block is there, which has closed no way between places to which they get without one. */
	Set<Pos> upAfter(Pos block) {
		Map<Pos, Cell> come = plot.cells(block);
		Set<Pos> floors = new LinkedHashSet<>(floors());
		come.keySet().forEach(place -> floors.add(place.up(1)));
		Set<Pos> after = region().ticks().keySet().stream().filter(this::isReached).collect(Collectors.toCollection(LinkedHashSet::new));
		after.addAll(WaysUp.onTop(ground.with(come).andBack(), floors, after, helpers.wayUp()));
		return after;
	}

	/** Whether the player gets away only without getting back, such as through a hole in the floor, and no more when that block is there. */
	private boolean closesLastWay(Pos block) {
		if (last == null) {
			Region away = isClosedIn(lowest()) ? Region.around(ground, base, AROUND) : null;
			last = Optional.ofNullable(away == null || isClosedIn(away) ? null : away);
		}
		return last.isPresent() && plot.cells(block).keySet().stream().anyMatch(place -> isPassed(last.get(), place))
			&& isClosedIn(Region.around(ground.with(plot.cells(block)), base, AROUND));
	}

	/** Whether a player who gets to these places is with a part of the body in that one, also while they fall. */
	private boolean isPassed(Region places, Pos at) {
		Pos feet = at;
		while (!places.has(feet)) {
			if (feet.y() < plot.box().y1() || ground.cell(feet).kind() != Cell.Kind.OPEN) return false;
			feet = feet.down(1);
		}
		return true;
	}

	/** The same, but not for a way over what is only half built, such as the steps of a wall whose layers are not finished, because that one goes anyway. */
	boolean closesForGood(Pos block) {
		return closes(block) && forGood.computeIfAbsent(block, _ -> plot.bars(block) || closesLastWay(block)
			|| WaysOut.parts(near(ground), plot.cells(block), place -> isReached(place) && !plot.fills(place) && !plot.fills(place.up(1))));
	}

	/** Whether the work puts a block there that is in the way of a player. */
	boolean isFilled(Pos at) {
		return plot.fills(at);
	}

	/** The places that the block at {@code block} takes. */
	Set<Pos> taken(Pos block) {
		return plot.cells(block).keySet();
	}

	/** Whether a player at {@code from} can still get away from the building when that block is there, be it down from a roof, so that they do not get back. */
	boolean leavesWayOut(Pos from, Pos block) {
		Region after = part(parts(block), plot.cells(block), exit(from));
		return !isClosedIn(after) || !isClosedIn(away(after, block));
	}

	private boolean isClosedIn(Region now) {
		return WaysOut.isClosedIn(now, wide(), plot::isWithin);
	}

	/** From where they walk away once they are down. */
	private Pos exit(Pos from) {
		return (top != null || helpers.hold(place)) && isUp(from) ? base : from;
	}

	/** The same as the world is now, for a place from which they may not get back to where they are. */
	boolean leavesWayOut(Pos from) {
		return !isClosedIn(part(below, Map.of(), from)) || !isClosedIn(Region.around(ground, from, AROUND));
	}

	/** Whether a player at {@code from} still gets away once that block is gone, such as a helper block over which they have come, or does not get away now, either. */
	boolean leavesWayWithout(Pos from, Pos block) {
		return leavesWay(from, blocks.with(Map.of(block, Cell.OPEN)), from);
	}

	private boolean leavesWay(Pos from, Grid after, Pos then) {
		Region now = Region.around(blocks, from, AROUND);
		return WaysOut.isClosedIn(now, 0, plot::isWithin) || !WaysOut.isClosedIn(Region.around(after, then, AROUND), now.ticks().size(), plot::isWithin);
	}

	/**
	 * Whether a player who comes down to {@code last}, because the blocks under their feet go one after the other, gets away from there, or does not get
	 * away from where they are now, either.
	 */
	boolean leavesWayDown(Pos last) {
		return leavesWay(place, blocks.with((x, y, z) -> x == last.x() && z == last.z() && y >= last.y() && y <= place.y() ? Cell.OPEN : blocks.cell(x, y, z)), last);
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
		Map<Pos, Cell> come = plot.cells(block);
		region();
		if (levels.size() == 1) return part(parts(block), come, from);
		List<Region> each = levels.entrySet().stream().map(level -> part(parts(block), come, level.getValue().has(from) ? from : level.getKey())).distinct().toList();
		return together.computeIfAbsent(each, _ -> {
			Map<Pos, Double> all = new LinkedHashMap<>();
			each.forEach(level -> all.putAll(level.ticks()));
			return new Region(all, each.stream().allMatch(Region::whole));
		});
	}

	/**
	 * Where the player gets to when that block is there and they need not come back.
	 *
	 * @param after where they get to in both ways, which is not empty
	 */
	private Region away(Region after, Pos block) {
		return leaving.computeIfAbsent(block, _ -> new IdentityHashMap<>())
			.computeIfAbsent(after, _ -> Region.around(ground.with(plot.cells(block)), after.ticks().keySet().iterator().next(), AROUND));
	}

	private List<Region> parts(Pos block) {
		return parts.computeIfAbsent(block, _ -> new ArrayList<>());
	}

	/** Where the player gets to from there when these blocks have come. Each part is searched once, and is one of the {@code known} ones then. */
	private Region part(List<Region> known, Map<Pos, Cell> come, Pos from) {
		return known.stream().filter(part -> part.has(from)).findFirst().orElseGet(() -> {
			Region part = come.isEmpty() ? around(ground, from) : around(ground.with(come), near(ground).with(come), from);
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
