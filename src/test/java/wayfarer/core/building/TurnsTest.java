package wayfarer.core.building;

import org.junit.jupiter.api.Test;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnsTest {
	private static final Box BOX = ReachTest.BOX;
	private static final Pos OUTSIDE = new Pos(4, 1, 4);

	private static Scene scene(Box box, Grid cleared, int wayUp) {
		return new Scene(box, wayUp, (_, _) -> box.y2() + 1, cleared, Grid::remembered, () -> new LinkedHashSet<>(ReachTest.floors(box)));
	}

	private static Region region(Grid world, Pos from) {
		return Region.around(world.andBack(), from, Integer.MAX_VALUE);
	}

	/** The world by the turn of a layer. */
	private static Grid world(Grid cleared, Map<Pos, Cell> finished, int layer) {
		return cleared.with(finished.entrySet().stream().filter(block -> block.getKey().y() < layer).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue))).remembered();
	}

	/** What they are to tell, found by a look at all of the building for each layer. */
	private static Set<Pos> anew(Grid cleared, Map<Pos, Cell> finished, int first, int layer, Set<Pos> from) {
		return ReachTest.anew(world(cleared, finished, layer), layer <= first ? from : anew(cleared, finished, first, layer - 1, from));
	}

	/** Walls, floors and what stands in between, of which each place has a block or not. */
	private static Map<Pos, Cell> design(Random random) {
		Map<Pos, Cell> design = new HashMap<>();
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				for (int y = 1; y <= 6; y++) {
					boolean isWall = Math.max(Math.abs(x), Math.abs(z)) == 2;
					if (random.nextInt(8) < (isWall || y % 3 == 0 ? 7 : 1)) design.put(new Pos(x, y, z), ReachTest.KINDS.get(random.nextInt(ReachTest.KINDS.size())));
				}
			}
		}
		design.values().removeIf(cell -> cell.kind() == Cell.Kind.OPEN);
		return design;
	}

	/** Blocks come and go in an order that leaves gaps below, and helper blocks, and what is asked for is another layer each time. */
	@Test
	void theyAreWhatALookAtAllOfItFinds() {
		Grid ground = TestGrid.flat(-5, 5, 0);
		int inside = 0;
		for (int seed = 0; seed < 8; seed++) {
			Random random = new Random(seed);
			Map<Pos, Cell> design = design(random);
			Map<Pos, Cell> there = new HashMap<>();
			Set<Pos> heldUp = Set.of();
			Turns turns = new Turns(design, there::containsKey);
			List<Pos> order = new ArrayList<>(design.keySet());
			order.sort((one, other) -> Integer.compare(one.y(), other.y()));
			int wayUp = ReachTest.WAY_UP;
			for (int turn = 0; turn < 50 && !order.isEmpty(); turn++) {
				String when = "seed " + seed + ", turn " + turn;
				for (int more = random.nextInt(4); more >= 0 && !order.isEmpty(); more--) {
					// Most of them come from below, but some wait.
					Pos block = order.get(Math.min(order.size() - 1, random.nextInt(4) == 0 ? random.nextInt(40) : 1));
					order.remove(block);
					there.put(block, design.get(block));
					turns.changed(block);
				}
				if (random.nextInt(4) == 0) {
					Pos helper = new Pos(random.nextInt(-3, 4), random.nextInt(1, 7), random.nextInt(-3, 4));
					if (!there.containsKey(helper) && !design.containsKey(helper)) there.put(helper, Cell.SOLID);
					else if (there.remove(helper) != null && design.containsKey(helper)) order.addFirst(helper);
					turns.changed(helper);
				}
				if (random.nextInt(20) == 0) heldUp = order.isEmpty() ? Set.of() : Set.of(order.getFirst());
				Map<Pos, Cell> finished = new HashMap<>(design);
				finished.keySet().removeAll(heldUp);
				int lowest = finished.keySet().stream().filter(place -> !there.containsKey(place)).mapToInt(Pos::y).min().orElse(99);
				Grid cleared = ground.with(Map.copyOf(there)).remembered();
				Set<Pos> now = region(cleared, OUTSIDE).ticks().keySet();
				assertEquals(turns, turns.look(scene(BOX, cleared, wayUp), now, heldUp));
				int layer = random.nextInt(1, 8);
				Set<Pos> places = anew(cleared, finished, lowest, layer, now);
				assertEquals(places, ReachTest.all(turns.places(layer)), when);
				Grid world = world(cleared, finished, layer);
				assertTrue(ReachTest.floors(BOX).stream().allMatch(place -> world.cell(place).equals(turns.world(layer).cell(place))), when);
				if (places.stream().anyMatch(place -> place.y() > 1 && WaysOut.isAt(BOX, place))) inside++;
				Pos gap = new Pos(random.nextInt(-2, 3), random.nextInt(1, 7), random.nextInt(-2, 3));
				Region after = region(cleared.with(Map.of(gap, Cell.SOLID)), OUTSIDE);
				Set<Pos> then = layer <= gap.y() ? after.ticks().keySet() : anew(cleared, finished, Math.max(lowest, gap.y() + 1), layer, after.ticks().keySet());
				assertEquals(then, ReachTest.all(turns.places(layer, gap.y() + 1, after)), when);
				assertEquals(then, ReachTest.all(turns.places(layer, gap.y() + 1, after)), "the same when it is asked again");
			}
		}
		assertTrue(inside > 100, "only " + inside);
	}

	/** Who has more blocks for pillars gets up where they did not before. */
	@Test
	void withHigherPillarsTheyGetFartherUp() {
		Pos roof = new Pos(0, 4, 0);
		Grid cleared = TestGrid.flat(-5, 5, 0).column(0, 1, 0, 3);
		Set<Pos> now = region(cleared, OUTSIDE).ticks().keySet();
		Turns turns = new Turns(Map.of(), _ -> true);
		assertEquals(Set.of(), onThePost(turns.look(scene(BOX, cleared, 0), now, Set.of()).places(4), roof));
		assertEquals(Set.of(roof), onThePost(turns.look(scene(BOX, cleared, 2), now, Set.of()).places(4), roof));
	}

	private static Set<Pos> onThePost(Places places, Pos roof) {
		return new HashSet<>(places.between(roof, roof));
	}

	/** How many blocks are looked at when one comes to the top of a tower, at the bottom of which one is still missing, so that all layers have to be known. */
	private static int looks(int storeys) {
		Box box = new Box(-3, 1, -3, 3, storeys * 4, 3);
		TestGrid tower = ReachTest.tower(storeys);
		Map<Pos, Cell> design = ReachTest.floors(box).stream().filter(place -> WaysOut.isAt(box, place) && tower.cell(place).kind() != Cell.Kind.OPEN)
			.collect(Collectors.toMap(place -> place, tower::cell));
		Pos last = new Pos(0, storeys * 4, 0);
		Collection<Pos> missing = new ArrayList<>(List.of(new Pos(-3, 1, -3), last));
		Turns turns = new Turns(design, place -> !missing.contains(place));
		int looks = 0;
		for (int turn = 0; turn < 2; turn++) {
			Grid world = tower.with(missing.stream().collect(Collectors.toMap(place -> place, _ -> Cell.OPEN)));
			CountedGrid cleared = new CountedGrid(world);
			turns.look(scene(box, cleared, ReachTest.WAY_UP), region(world, new Pos(8, 1, 8)).ticks().keySet(), Set.of());
			assertTrue(turns.places(storeys * 4).has(new Pos(1, storeys * 4 - 3, 0)), "up to the last storey");
			looks = cleared.looks();
			missing.remove(last);
			turns.changed(last);
		}
		return looks;
	}

	/** As many layers more take as much more, however many there are already. So none of them takes longer because the tower is higher, and has more places in each world. */
	@Test
	void aBlockTakesAsLongAsThereAreLayersToKnow() {
		int low = looks(8);
		int middle = looks(16);
		assertEquals(middle - low, looks(24) - middle);
	}
}
