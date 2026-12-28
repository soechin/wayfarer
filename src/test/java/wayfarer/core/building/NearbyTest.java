package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NearbyTest {
	private static final double RANGE = 4.2;

	private static final List<Pos> FIELD = IntStream.rangeClosed(-30, 30).boxed().flatMap(x -> IntStream.rangeClosed(-30, 30).mapToObj(z -> new Pos(x, 64 + x % 3, z))).toList();

	@Test
	void noneInRangeIsLeftOut() {
		Nearby nearby = new Nearby(FIELD, RANGE);
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				Pos block = new Pos(x, 70, z);
				List<Pos> near = FIELD.stream().filter(place -> Math.hypot(place.x() - block.x(), place.z() - block.z()) <= RANGE).toList();
				assertTrue(nearby.of(block).containsAll(near), "around " + block);
			}
		}
	}

	@Test
	void whatIsFarAwayIsLeftOut() {
		assertTrue(new Nearby(FIELD, RANGE).of(new Pos(-1, 70, 5)).stream().allMatch(place -> Math.abs(place.x() + 1) <= 12 && Math.abs(place.z() - 5) <= 12));
		assertEquals(List.of(), new Nearby(FIELD, RANGE).of(new Pos(50, 64, 0)));
	}

	@Test
	void theyStayInTheirOrder() {
		List<Pos> places = new ArrayList<>(List.of(new Pos(3, 64, 0), new Pos(0, 80, 1), new Pos(1, 64, 0), new Pos(0, 64, 1)));
		assertEquals(places, new Nearby(places, RANGE).of(new Pos(1, 64, 1)));
	}
}
