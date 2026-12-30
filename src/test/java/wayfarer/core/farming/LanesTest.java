package wayfarer.core.farming;

import org.junit.jupiter.api.Test;
import wayfarer.core.farming.Lanes.Patch;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanesTest {
	/** The middles of all patches, in the order in which one goes over the field who finishes each. */
	private static List<String> order(Box ground, Pos from) {
		Lanes lanes = new Lanes(ground, from);
		Set<Patch> done = new HashSet<>();
		int count = Math.ceilDiv(ground.x2() - ground.x1() + 1, 3) * Math.ceilDiv(ground.z2() - ground.z1() + 1, 3);
		return IntStream.range(0, count).mapToObj(_ -> {
			Patch next = lanes.next(patch -> !done.contains(patch), from);
			done.add(next);
			return next.middle().x() + "," + next.middle().z();
		}).toList();
	}

	@Test
	void oneLaneGoesUpAndTheNextOneDown() {
		assertEquals(List.of("1,1", "4,1", "7,1", "7,4", "4,4", "1,4", "1,7", "4,7", "7,7"), order(new Box(0, 63, 0, 8, 63, 8), new Pos(-1, 64, -1)));
	}

	@Test
	void itBeginsInTheCornerWhereThePlayerIs() {
		assertEquals(List.of("7,4", "4,4", "1,4", "1,1", "4,1", "7,1"), order(new Box(0, 63, 0, 8, 63, 5), new Pos(20, 64, 20)));
	}

	@Test
	void theLanesGoAlongTheLongerSide() {
		assertEquals(List.of("1,1", "1,4", "1,7", "4,7", "4,4", "4,1"), order(new Box(0, 63, 0, 5, 63, 8), new Pos(0, 64, 0)));
	}

	@Test
	void whatIsLeftOverIsAtTheFarEnd() {
		assertEquals(List.of("1,0", "3,0"), order(new Box(0, 63, 0, 3, 63, 0), new Pos(0, 64, 0)));
		assertEquals(List.of("2,0", "0,0"), order(new Box(0, 63, 0, 3, 63, 0), new Pos(9, 64, 0)));
	}

	@Test
	void aPatchHasTheGroundAroundItsMiddle() {
		Patch patch = new Patch(new Box(0, 63, 0, 2, 63, 2));
		assertEquals(new Pos(1, 63, 1), patch.middle());
		for (Pos in : List.of(new Pos(0, 63, 0), new Pos(2, 63, 2))) assertTrue(patch.has(in), in.toString());
		for (Pos out : List.of(new Pos(-1, 63, 1), new Pos(3, 63, 1), new Pos(1, 63, -1), new Pos(1, 63, 3))) assertFalse(patch.has(out), out.toString());
	}

	@Test
	void whatIsBehindComesWhenNothingIsAheadTheNearestFirst() {
		Lanes lanes = new Lanes(new Box(0, 63, 0, 14, 63, 0), new Pos(0, 64, 0));
		Pos behind = new Pos(1, 63, 0);
		Pos nearer = new Pos(7, 63, 0);
		Pos ahead = new Pos(13, 63, 0);
		assertEquals(new Pos(10, 63, 0), lanes.next(patch -> patch.has(new Pos(10, 63, 0)), new Pos(0, 64, 0)).middle());
		assertEquals(ahead, lanes.next(patch -> patch.has(behind) || patch.has(nearer) || patch.has(ahead), new Pos(10, 64, 0)).middle());
		assertEquals(nearer, lanes.next(patch -> patch.has(behind) || patch.has(nearer), new Pos(13, 64, 0)).middle());
	}
}
