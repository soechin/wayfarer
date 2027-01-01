package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NearbyTest {
	private static final List<Pos> FIELD = IntStream.rangeClosed(-30, 30).boxed().flatMap(x -> IntStream.rangeClosed(-30, 30).mapToObj(z -> new Pos(x, 64 + x % 3, z))).toList();

	@Test
	void noneIsLeftOutBetweenTwoCorners() {
		Nearby nearby = new Nearby(FIELD);
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				Pos low = new Pos(x - 4, 65, z - 7);
				Pos high = new Pos(x + 3, 66, z + 1);
				List<Pos> between = FIELD.stream().filter(place -> place.y() >= 65 && place.x() >= low.x() && place.x() <= high.x() && place.z() >= low.z() && place.z() <= high.z()).toList();
				assertEquals(between, nearby.between(low, high), "from " + low);
			}
		}
		assertEquals(List.of(), nearby.between(new Pos(50, 64, 0), new Pos(60, 64, 9)));
	}

	@Test
	void theyStayInTheirOrder() {
		List<Pos> places = List.of(new Pos(3, 64, 0), new Pos(0, 80, 1), new Pos(1, 64, 0), new Pos(0, 64, 1));
		assertEquals(places, new Nearby(places).between(new Pos(0, 0, 0), new Pos(9, 99, 9)));
		assertEquals(places, new Nearby(places).stream().toList());
	}

	@Test
	void theyAreTheSameInAnotherOrder() {
		Nearby nearby = new Nearby(FIELD);
		assertEquals(nearby, new Nearby(FIELD.reversed()));
		assertEquals(nearby.hashCode(), new Nearby(FIELD.reversed()).hashCode());
		assertNotEquals(nearby, new Nearby(FIELD.subList(1, FIELD.size())));
		assertNotEquals(nearby, (Object) FIELD);
	}

	@Test
	void theyStayAsTheyAre() {
		Nearby nearby = new Nearby(FIELD);
		assertTrue(nearby.has(new Pos(0, 64, 0)));
		assertFalse(nearby.has(new Pos(0, 65, 0)));
		assertFalse(nearby.hasGrown(new Pos(-99, 0, -99), new Pos(99, 99, 99), nearby.time()));
	}
}
