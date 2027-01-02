package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.CountedGrid;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.observe.Box;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReachTest {
	private static final int SIDE = 5;
	static final Box BOX = new Box(-2, 1, -2, 2, 6, 2);
	static final int WAY_UP = 3;
	private static final Pos LOW = new Pos(-99, -99, -99);
	private static final Pos HIGH = new Pos(99, 999, 99);
	/** All steps lead back between these, so that a plain search tells what an area is. */
	static final List<Cell> KINDS = List.of(Cell.SOLID, Cell.SOLID, Cell.SOLID, Cell.SOLID, Cell.OPEN, Cell.OPEN, Cell.of("slab", false, false, 0.5), Cell.stairs(1, 0), Cell.AVOID);

	static List<Pos> floors(Box box) {
		return IntStream.rangeClosed(box.x1() - 1, box.x2() + 1).boxed().flatMap(x -> IntStream.rangeClosed(box.z1() - 1, box.z2() + 1).boxed()
			.flatMap(z -> IntStream.rangeClosed(box.y1(), box.y2() + 1).mapToObj(y -> new Pos(x, y, z)))).toList();
	}

	private static Reach reach(Box box, int wayUp, Grid grid, Collection<Pos> from) {
		return reach(box, wayUp, 99, grid, from);
	}

	private static Reach reach(Box box, int wayUp, int air, Grid grid, Collection<Pos> from) {
		return new Reach(new Reach.Work(box, wayUp, (_, _) -> air), grid.andBack(), floors(box), from::contains, from);
	}

	private static Reach reach(Grid grid, Pos... from) {
		return reach(BOX, WAY_UP, grid, List.of(from));
	}

	static Set<Pos> all(Places places) {
		return places.stream().collect(Collectors.toSet());
	}

	private static boolean isFree(Grid grid, Pos place) {
		return grid.cell(place).kind() == Cell.Kind.OPEN;
	}

	/** What it is to tell, found by a look at all of the building, whatever that takes. */
	static Set<Pos> anew(Grid grid, Collection<Pos> from) {
		Grid world = grid.andBack();
		Set<Set<Pos>> begun = new HashSet<>();
		for (Pos place : from) {
			while (place.y() >= BOX.y1() && place.y() <= BOX.y2() && !world.standable(place) && !world.open(List.of(place))) place = place.up(1);
			if (world.standable(place)) begun.add(Region.around(world, place, Integer.MAX_VALUE).ticks().keySet());
		}
		Predicate<Pos> isOutside = place -> !WaysOut.isAt(BOX, place) || IntStream.rangeClosed(place.y() + 2, BOX.y2()).allMatch(y -> isFree(world, new Pos(place.x(), y, place.z())));
		Set<Pos> away = begun.stream().filter(area -> area.stream().anyMatch(isOutside)).flatMap(Set::stream).collect(Collectors.toSet());
		if (away.isEmpty()) return begun.stream().flatMap(Set::stream).collect(Collectors.toSet());
		Set<Pos> all = new HashSet<>(away);
		for (Pos to : floors(BOX)) {
			if (!world.standable(to) || world.isDoorway(to)) continue;
			for (Pos beside : to.beside()) {
				Pos top = world.floor(to) - beside.down(1).y() > Body.JUMP_HEIGHT ? beside : beside.down(1);
				if (!Stream.of(top, top.up(1), top.up(2)).allMatch(place -> isFree(world, place))) continue;
				for (int higher = 1; higher <= WAY_UP && isFree(world, top.down(higher)); higher++) {
					if (away.contains(top.down(higher))) all.addAll(Region.around(world, to, Integer.MAX_VALUE).ticks().keySet());
				}
			}
		}
		return all;
	}

	/** The places at the building in rooms into which nobody gets, found the same way. */
	private static Set<Pos> closedAnew(Grid world, Set<Pos> reached, int air) {
		return floors(BOX).stream().filter(place -> !reached.contains(place) && world.standable(place)
			&& IntStream.range(place.y() + 2, air).anyMatch(y -> !isFree(world, new Pos(place.x(), y, place.z())))).collect(Collectors.toSet());
	}

	private static Set<Pos> atTheBuilding(Places places) {
		return all(places).stream().filter(floors(BOX)::contains).collect(Collectors.toSet());
	}

	@Test
	void theyAreWhatALookAtAllOfItFinds() {
		int changed = 0;
		int closedIn = 0;
		int closedOnes = 0;
		for (int seed = 0; seed < 30; seed++) {
			Random random = new Random(seed);
			Map<Pos, Cell> built = new HashMap<>();
			Grid ground = TestGrid.flat(-SIDE, SIDE, 0);
			Set<Pos> from = new HashSet<>(Set.of(new Pos(random.nextInt(-SIDE, SIDE), 1, random.nextInt(-SIDE, SIDE))));
			int air = BOX.y2() + 1;
			Reach reach = new Reach(new Reach.Work(BOX, WAY_UP, (_, _) -> air), ground.andBack(), floors(BOX), from::contains, from);
			Places closed = reach.closed(Set.of());
			assertEquals(Set.of(), all(closed));
			for (int turn = 0; turn < 60; turn++) {
				String when = "seed " + seed + ", turn " + turn;
				Set<Pos> before = all(reach);
				int time = reach.time();
				Set<Pos> blocks = new HashSet<>();
				for (int more = random.nextInt(3); more >= 0; more--) {
					Pos at = new Pos(random.nextInt(-2, 3), random.nextInt(1, 7), random.nextInt(-2, 3));
					built.put(at, KINDS.get(random.nextInt(KINDS.size())));
					blocks.add(at);
				}
				Set<Pos> others = new HashSet<>();
				if (random.nextInt(3) == 0) {
					Pos at = new Pos(random.nextInt(-3, 4), random.nextInt(1, 7), random.nextInt(-3, 4));
					if (!from.remove(at)) from.add(at);
					others.add(at);
				}
				Grid grid = ground.with(built).remembered();
				Set<Pos> told = reach.change(grid.andBack(), blocks, from::contains, others);
				Set<Pos> now = anew(grid, from);
				assertEquals(now, all(reach), when);
				assertEquals(now, all(reach(BOX, WAY_UP, grid, from)), "without an earlier look, " + when);
				assertEquals(now, new HashSet<>(reach.between(LOW, HIGH)), when);
				assertTrue(floors(BOX).stream().allMatch(place -> reach.has(place) == now.contains(place)), when);
				Set<Pos> come = now.stream().filter(place -> !before.contains(place)).collect(Collectors.toSet());
				assertTrue(told.containsAll(come) && told.containsAll(before.stream().filter(place -> !now.contains(place)).toList()), when);
				assertTrue(come.stream().allMatch(place -> reach.hasGrown(place, place, time)), when);
				assertFalse(reach.hasGrown(LOW, HIGH, reach.time()), when);
				assertTrue(now.stream().allMatch(place -> reach.hasGrown(place, place, 0)), when);
				List<Pos> other = List.of(new Pos(random.nextInt(-3, 4), random.nextInt(1, 7), random.nextInt(-3, 4)), new Pos(0, 1, 0));
				Places then = reach.from(other.stream());
				Set<Pos> thenAnew = anew(grid, other);
				assertEquals(thenAnew, all(then), when);
				assertEquals(thenAnew, new HashSet<>(then.between(LOW, HIGH)), when);
				Map<Pos, Cell> more = Map.of(new Pos(random.nextInt(-2, 3), random.nextInt(1, 7), random.nextInt(-2, 3)), Cell.SOLID);
				Places with = reach.with(grid.with(more).andBack(), more.keySet());
				Set<Pos> withAnew = anew(grid.with(more), from);
				assertEquals(withAnew, all(with), when);
				assertEquals(withAnew, new HashSet<>(with.between(LOW, HIGH)), when);
				assertTrue(floors(BOX).stream().allMatch(place -> with.has(place) == withAnew.contains(place) && with.between(place, place).contains(place) == withAnew.contains(place)), when);
				assertEquals(now, all(reach), when);
				assertFalse(reach.hasGrown(LOW, HIGH, reach.time()), when);
				if (!now.equals(before)) changed++;
				if (now.size() < 30) closedIn++;
				if (random.nextInt(3) == 0) continue;
				Set<Pos> closedBefore = atTheBuilding(closed);
				int closedTime = closed.time();
				assertSame(closed, reach.closed(Set.of()), when);
				Set<Pos> closedNow = closedAnew(grid, now, air);
				assertEquals(closedNow, atTheBuilding(closed), when);
				assertTrue(floors(BOX).stream().allMatch(place -> closed.has(place) == closedNow.contains(place) && closed.between(place, place).contains(place) == closedNow.contains(place)), when);
				assertTrue(closedNow.stream().allMatch(place -> closedBefore.contains(place) || closed.hasGrown(place, place, closedTime)), when);
				assertFalse(closed.hasGrown(LOW, HIGH, closed.time()), when);
				if (!closedNow.equals(closedBefore)) closedOnes++;
			}
		}
		assertTrue(changed > 500 && closedIn > 20 && closedOnes > 50, changed + ", " + closedIn + " and " + closedOnes);
	}

	/** Four walls around the middle, so many blocks high, and a roof on them. */
	private static TestGrid hut() {
		TestGrid grid = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (x != 0 || z != 0) grid.column(x, 1, z, 3);
				grid.set(x, 4, z, Cell.SOLID);
			}
		}
		return grid;
	}

	@Test
	void onlyOverAPillarThePlayerGetsOntoARoof() {
		Pos outside = new Pos(4, 1, 4);
		assertFalse(reach(BOX, 2, hut(), List.of(outside)).has(new Pos(0, 5, 0)), "one of 2 blocks is too low");
		assertTrue(reach(BOX, 3, hut(), List.of(outside)).has(new Pos(0, 5, 0)));
	}

	/** So nobody looks again from where they have looked already. */
	@Test
	void onlyWhereAPlaceHasComeTheyHaveGrown() {
		Set<Pos> from = Set.of(new Pos(4, 1, 4));
		Grid ground = TestGrid.flat(-SIDE, SIDE, 0);
		Reach reach = reach(BOX, WAY_UP, ground, from);
		int time = reach.time();
		Pos block = new Pos(0, 1, 0);
		reach.change(ground.with(Map.of(block, Cell.SOLID)).andBack(), List.of(block), from::contains, Set.of());
		assertTrue(reach.hasGrown(block.up(1), block.up(1), time));
		assertFalse(reach.hasGrown(new Pos(-5, 1, -5), new Pos(5, 1, 5), time), "on the ground around it, where there is one less");
		assertTrue(reach.hasGrown(new Pos(-5, 1, -5), new Pos(5, 1, 5), 0), "since there were none at all");
		int then = reach.time();
		Pos slab = new Pos(2, 1, 0);
		reach.change(ground.with(Map.of(block, Cell.SOLID, slab, Cell.of("oak_slab", false, false, 0.5))).andBack(), List.of(slab), from::contains, Set.of());
		assertTrue(reach.hasGrown(slab, slab, then), "on a slab, where the floor is higher now");
	}

	/** A pillar does not stand in a doorway, and nobody steps from one into it, because the door is in the way. */
	@Test
	void noPillarLeadsToADoorway() {
		TestGrid post = TestGrid.flat(-SIDE, SIDE, 0).column(0, 1, 0, 3);
		Pos top = new Pos(0, 4, 0);
		assertTrue(reach(post, new Pos(4, 1, 4)).has(top));
		assertFalse(reach(post.door(0, 4, 0, 1, 0), new Pos(4, 1, 4)).has(top));
	}

	/** What is above or below the building or farther to a side belongs to it only for who begins there. */
	@Test
	void noPillarLeadsToWhatIsNotAtTheBuilding() {
		for (Pos foot : List.of(new Pos(4, 1, 0), new Pos(-4, 1, 0), new Pos(0, 1, 4), new Pos(0, 1, -4))) {
			TestGrid post = TestGrid.flat(-SIDE, SIDE, 0).column(foot.x(), foot.y(), foot.z(), 3);
			assertFalse(reach(post, new Pos(4, 1, 4)).has(foot.up(3)), "a post at " + foot);
			assertTrue(reach(post, foot.up(3)).has(foot.up(3)));
		}
		TestGrid high = TestGrid.flat(-SIDE, SIDE, 0).column(0, 1, 0, 9);
		assertTrue(reach(high, new Pos(0, 10, 0)).has(new Pos(0, 10, 0)));
		TestGrid pit = TestGrid.flat(-SIDE, SIDE, 0).set(0, 0, 0, Cell.OPEN).set(0, -1, 0, Cell.OPEN).set(0, -2, 0, Cell.SOLID);
		assertTrue(reach(pit, new Pos(0, -1, 0)).has(new Pos(0, -1, 0)));
	}

	@Test
	void whoeverIsClosedInGetsToWhatIsThere() {
		Pos inside = new Pos(0, 1, 0);
		assertEquals(Set.of(inside), all(reach(hut(), inside)));
		assertFalse(reach(hut(), inside, new Pos(4, 1, 4)).has(inside), "when they can be outside as well, they do not stay there");
	}

	/** Whoever builds a tower that is too high for a pillar does not get onto its top, but nothing would be closed in there. */
	@Test
	void aRoomUnderTheOpenSkyIsNotClosed() {
		Pos inside = new Pos(0, 1, 0);
		Set<Pos> from = Set.of(new Pos(4, 1, 4));
		Reach reach = reach(BOX, 0, 9, hut(), from);
		Places closed = reach.closed(Set.of());
		assertEquals(Set.of(inside), all(closed), "the room, and not the roof");
		Pos above = new Pos(0, 4, 0);
		reach.change(hut().set(0, 4, 0, Cell.OPEN).andBack(), List.of(above), from::contains, Set.of());
		assertEquals(Set.of(), all(reach.closed(Set.of())));
		reach.change(hut().set(0, 4, 0, Cell.OPEN).set(0, 8, 0, Cell.SOLID).andBack(), List.of(new Pos(0, 8, 0)), from::contains, Set.of());
		assertEquals(Set.of(inside), all(reach.closed(Set.of())), "under what is there above the building, such as a tree");
	}

	/** So whoever found nothing there looks again from a floor that is another one now. */
	@Test
	void aClosedRoomIsLookedAtAgainOnlyWhereSomethingHasChanged() {
		Set<Pos> from = Set.of(new Pos(4, 1, 4));
		TestGrid two = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -2; x <= 2; x++) {
			for (int z = -1; z <= 1; z++) {
				if (z != 0 || x % 2 == 0) two.column(x, 1, z, 2);
				two.set(x, 3, z, Cell.SOLID);
			}
		}
		Pos one = new Pos(-1, 1, 0);
		Pos other = new Pos(1, 1, 0);
		Reach reach = reach(BOX, 0, 9, two, from);
		Places closed = reach.closed(Set.of());
		assertEquals(Set.of(one, other), all(closed));
		int time = closed.time();
		reach.change(two.with(Map.of(one, Cell.of("oak_carpet", false, false, 0.0625))).andBack(), List.of(one), from::contains, Set.of());
		assertSame(closed, reach.closed(Set.of()));
		assertTrue(closed.hasGrown(one, one, time));
		assertFalse(closed.hasGrown(other, other, time));
		int then = closed.time();
		reach.closed(Set.of());
		assertEquals(then, closed.time(), "nothing has changed");
	}

	/** Steps lead down through a hole in the ground into a cave, and the floor of the building goes over the hole. */
	@Test
	void aCaveThatTheBuildingClosesIsClosed() {
		TestGrid cave = TestGrid.flat(-9, 9, 0);
		for (int x = 0; x <= 2; x++) cave.set(x, 0, 0, Cell.OPEN);
		cave.set(0, -1, 0, Cell.SOLID).set(1, -2, 0, Cell.SOLID);
		for (int x = 2; x <= 5; x++) cave.set(x, -3, 0, Cell.SOLID);
		Set<Pos> from = Set.of(new Pos(8, 1, 8));
		Set<Pos> inside = Set.of(new Pos(1, -1, 0), new Pos(2, -2, 0), new Pos(3, -2, 0), new Pos(4, -2, 0), new Pos(5, -2, 0));
		assertTrue(all(reach(new Box(0, 1, -1, 3, 1, 1), 0, 9, cave, from)).containsAll(inside));
		List<Pos> floor = IntStream.rangeClosed(0, 3).boxed().flatMap(x -> IntStream.rangeClosed(-1, 1).mapToObj(z -> new Pos(x, 1, z))).toList();
		floor.forEach(block -> cave.set(block.x(), block.y(), block.z(), Cell.SOLID));
		assertEquals(inside, all(reach(new Box(0, 1, -1, 3, 1, 1), 0, 9, cave, from).closed(floor)), "also farther away than the building");
	}

	/** Two places closed in, one of which is opened and closed again. */
	@Test
	void whoeverGetsAwayFromSomewhereIsNotElsewhere() {
		Pos one = new Pos(-1, 1, 0);
		Pos other = new Pos(1, 1, 0);
		TestGrid closed = TestGrid.flat(-SIDE, SIDE, 0);
		for (int x = -2; x <= 2; x++) {
			for (int z = -1; z <= 1; z++) {
				if (z != 0 || x % 2 == 0) closed.column(x, 1, z, 2);
				closed.set(x, 3, z, Cell.SOLID);
			}
		}
		Set<Pos> from = Set.of(one, other);
		Reach reach = reach(BOX, 0, closed, from);
		assertEquals(from, all(reach));
		List<Pos> door = List.of(new Pos(-2, 1, 0), new Pos(-2, 2, 0));
		reach.change(closed.with(Map.of(door.getFirst(), Cell.OPEN, door.getLast(), Cell.OPEN)).andBack(), door, from::contains, Set.of());
		assertTrue(reach.has(one) && reach.has(new Pos(4, 1, 4)));
		assertFalse(reach.has(other));
		reach.change(closed.andBack(), door, from::contains, Set.of());
		assertEquals(from, all(reach));
	}

	/** A tower with a room of 5 by 5 in each storey and a window in it, which is the door in the lowest. Steps along a wall lead up through a hole in each ceiling. */
	static TestGrid tower(int storeys) {
		TestGrid grid = TestGrid.flat(-9, 9, 0);
		for (int storey = 0; storey < storeys; storey++) {
			int floor = storey * 4;
			int steps = storey % 2 == 0 ? -2 : 2;
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					if (Math.max(Math.abs(x), Math.abs(z)) == 3) grid.column(x, floor + (x == 0 && z == 3 ? 3 : 1), z, x == 0 && z == 3 ? 1 : 3);
					if (x != steps || z < -1 || z > 1) grid.set(x, floor + 4, z, Cell.SOLID);
				}
			}
			for (int step = 1; step <= 3; step++) grid.column(steps, floor + 1, 2 - step, step);
		}
		return grid;
	}

	/** How many blocks are looked at when these come, and when they are gone again, also for the closed rooms. */
	private static List<Integer> looks(Reach reach, Grid grid, Set<Pos> from, List<Pos> blocks) {
		List<Integer> looks = new ArrayList<>();
		for (Grid then : List.of(grid.with(blocks.stream().collect(Collectors.toMap(block -> block, _ -> Cell.SOLID))), grid)) {
			CountedGrid counted = new CountedGrid(then);
			reach.change(counted.andBack(), blocks, from::contains, Set.of());
			reach.closed(Set.of());
			looks.add(counted.looks());
		}
		return looks;
	}

	@Test
	void aBlockTakesNoLongerInAHighTowerThanInALowOne() {
		List<List<List<Integer>>> looks = new ArrayList<>();
		List<Integer> onTheWall = new ArrayList<>();
		for (int storeys : List.of(8, 32)) {
			TestGrid grid = tower(storeys);
			Set<Pos> from = Set.of(new Pos(8, 1, 8));
			Reach reach = reach(new Box(-3, 1, -3, 3, storeys * 4, 3), WAY_UP, grid, from);
			assertTrue(reach.has(new Pos(0, storeys * 4 + 1, 0)), "the steps lead up to the roof");
			assertTrue(reach.has(new Pos(0, 17, 3)), "and to the sill of a window");
			reach.closed(Set.of());
			looks.add(Stream.of(List.of(new Pos(0, 17, 0)), List.of(new Pos(0, 17, 3)), List.of(new Pos(0, 17, 2), new Pos(0, 18, 2))).map(blocks -> looks(reach, grid, from, blocks)).toList());
			onTheWall.addAll(looks(reach, grid, from, List.of(new Pos(3, storeys * 4 + 1, 3))));
		}
		assertEquals(looks.get(0), looks.get(1), "in the room, on the sill, and where it parts the sill from the room");
		// Whoever began in what the wall fills would be on top of it, so the wall below it is looked at as well, each block of it a few times.
		assertTrue(onTheWall.get(2) - onTheWall.get(0) <= 24 * 4 * 10, onTheWall.toString());
	}

	/** What is farther away than the surroundings of the building is no room for anybody, all the way up, but nothing of the building has come there. */
	@Test
	void whoeverBeginsFarAwayTakesNoLongerBecauseTheTowerIsHigh() {
		assertEquals(looksFromFarAway(8), looksFromFarAway(32));
	}

	private static int looksFromFarAway(int storeys) {
		CountedGrid world = new CountedGrid(tower(storeys).within(new Pos(-5, 0, -5), new Pos(5, 0, 5)));
		Reach reach = reach(new Box(-3, 1, -3, 3, storeys * 4, 3), WAY_UP, world, Set.of(new Pos(4, 1, 4)));
		int before = world.looks();
		assertEquals(Set.of(), all(reach.from(Stream.of(new Pos(8, 1, 8)))));
		return world.looks() - before;
	}
}
