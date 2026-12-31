package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrailTest {
	/** The way winds around in a room of so many blocks in each direction, so that it often comes back to the same one. */
	private static final int ROOM = 8;

	/** A place, and the blocks that matter for it. */
	private record Stop(int number, List<Pos> blocks) {
	}

	@Test
	void findsEveryPlaceForWhichABlockMatters() {
		Random random = new Random(1);
		Trail<Stop> way = null;
		Pos at = new Pos(0, 0, 0);
		for (int number = 0; number < 1000; number++) {
			at = new Pos(beside(random, at.x()), beside(random, at.y()), beside(random, at.z()));
			way = then(way, number, at, at.offset(random.nextInt(3), random.nextInt(3), 0));
			List<Pos> wanted = List.of(new Pos(random.nextInt(ROOM), random.nextInt(ROOM), random.nextInt(ROOM)), at.up(1));
			List<Stop> all = new ArrayList<>();
			for (Trail<Stop> back = way; back != null; back = back.before()) all.add(back.last());
			List<Stop> found = way.near(wanted);
			assertTrue(found.containsAll(all.stream().filter(stop -> !Collections.disjoint(stop.blocks(), wanted)).toList()), "of " + all.size());
			assertEquals(all.stream().filter(found::contains).toList(), found, "each once, the last one first");
		}
	}

	@Test
	void leavesOutWhatIsSomewhereElse() {
		Trail<Stop> way = null;
		for (int x = 0; x < 1000; x++) way = then(way, x, new Pos(x, 0, 0));
		assertEquals(List.of(), way.near(List.of(new Pos(500, 1, 0))));
		// Where the block is in the box around a stretch, one place of this stretch and of each half of it can be among them.
		assertTrue(way.near(List.of(new Pos(500, 0, 0))).size() <= 10, "2 to the power of 10 are more than 1000");
	}

	@Test
	void severalGoOnFromTheSamePlace() {
		Pos fork = new Pos(0, 0, 0);
		Trail<Stop> way = then(null, 0, fork);
		Trail<Stop> left = then(way, 1, fork.offset(1, 0, 0));
		Trail<Stop> right = then(way, 2, fork.offset(-1, 0, 0));
		assertSame(way, left.before());
		assertSame(way, right.before());
		assertNull(way.before());
		assertEquals(List.of(), left.near(right.last().blocks()));
		assertEquals(List.of(way.last()), right.near(way.last().blocks()));
	}

	private static Trail<Stop> then(Trail<Stop> way, int number, Pos... blocks) {
		return new Trail<>(way, new Stop(number, List.of(blocks)), List.of(blocks));
	}

	private static int beside(Random random, int number) {
		return Math.clamp(number + random.nextInt(-1, 2), 0, ROOM - 1);
	}
}
