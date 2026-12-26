package wayfarer.core.building;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class AimTest {
	@Test
	void theHorizonHasSixteenPartsFromTheSouthTowardTheWest() {
		int[][] ways = {{0, 1, 0}, {-1, 1, 2}, {-1, 0, 4}, {0, -1, 8}, {1, 0, 12}, {1, 1, 14}};
		for (int[] way : ways) assertEquals(way[2], Aim.of(way[0], 0, way[1]).part(), way[0] + ", " + way[1]);
		assertEquals(0, Aim.of(1, 0, 6).part(), "less than half a part to the east is still the south");
	}

	@Test
	void howFarSomethingIsDoesNotMatter() {
		assertEquals(Aim.of(1, -2, 3), Aim.of(10, -20, 30));
	}

	@Test
	void theOtherSideAndTheLongerWayMatter() {
		Aim aim = Aim.of(3, -2, 1);
		for (Aim other : List.of(Aim.of(-3, -2, 1), Aim.of(3, 2, 1), Aim.of(3, -2, -1), Aim.of(3, -4, 1), Aim.of(3, -0.5, 1), Aim.of(1, -2, 3))) assertNotEquals(aim, other);
	}
}
