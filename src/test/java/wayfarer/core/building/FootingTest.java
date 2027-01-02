package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.CountedGrid;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.TestGrid;
import wayfarer.core.observe.Box;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FootingTest {
	private static final Box BOX = new Box(-2, 1, -2, 2, 5, 2);
	/** With a door, in which nobody stays, and a fence, on which one stands higher than on a block. */
	private static final List<Cell> KINDS = Stream.concat(ReachTest.KINDS.stream(), Stream.of(Cell.OPEN, Cell.OPEN, Cell.doorway(1, 0), Cell.of("fence", false, false, 1.5))).toList();

	/** Found by looking at each place. */
	private static List<Pos> anew(Box box, Grid world) {
		return ReachTest.floors(box).stream().filter(place -> world.standable(place) && !world.isDoorway(place)).toList();
	}

	/** In the same order as well, because what is done with them can depend on which comes first. */
	@Test
	void theyAreWhatALookAtAllOfItFinds() {
		int come = 0;
		int gone = 0;
		for (int seed = 0; seed < 20; seed++) {
			Random random = new Random(seed);
			TestGrid world = TestGrid.flat(-4, 4, 0);
			Footing footing = new Footing(BOX);
			Set<Pos> before = Set.of();
			for (int look = 0; look < 40; look++) {
				Set<Pos> changed = new HashSet<>();
				for (int block = random.nextInt(4); block > 0; block--) {
					Pos place = new Pos(random.nextInt(9) - 4, random.nextInt(9), random.nextInt(9) - 4);
					world.set(place.x(), place.y(), place.z(), KINDS.get(random.nextInt(KINDS.size())));
					changed.add(place);
				}
				footing.changed(changed);
				if (random.nextInt(4) == 0) continue;
				List<Pos> now = List.copyOf(footing.look(world));
				assertEquals(anew(BOX, world), now, "building " + seed + ", look " + look);
				Set<Pos> old = before;
				come += (int) now.stream().filter(place -> !old.contains(place)).count();
				gone += (int) before.stream().filter(place -> !now.contains(place)).count();
				before = Set.copyOf(now);
			}
		}
		assertTrue(come > 1000 && gone > 100, "such places come and go: " + come + ", " + gone);
	}

	@Test
	void whenNobodyKnowsWhatHasChangedAllIsLookedAtAgain() {
		TestGrid world = TestGrid.flat(-4, 4, 0);
		Footing footing = new Footing(BOX);
		assertEquals(anew(BOX, world), List.copyOf(footing.look(world)));
		world.column(0, 1, 0, 2).set(2, 0, 2, Cell.OPEN);
		footing.changed(null);
		assertEquals(anew(BOX, world), List.copyOf(footing.look(world)));
	}

	@Test
	void aBlockTakesNoLongerInAHighTowerThanInALowOne() {
		assertEquals(looks(8), looks(32));
	}

	/** At how many blocks somebody looks when one has come on top of a tower. */
	private static int looks(int storeys) {
		TestGrid tower = ReachTest.tower(storeys);
		Footing footing = new Footing(new Box(-3, 1, -3, 3, storeys * 4, 3));
		footing.look(tower);
		Pos block = new Pos(-3, storeys * 4 + 1, -3);
		tower.set(block.x(), block.y(), block.z(), Cell.SOLID);
		footing.changed(List.of(block));
		CountedGrid counted = new CountedGrid(tower);
		footing.look(counted);
		return counted.looks();
	}
}
