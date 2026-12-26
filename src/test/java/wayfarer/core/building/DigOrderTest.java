package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DigOrderTest {
	@Test
	void nothingIsDugUnderThePlayerNorDeeperThanAStep() {
		Pos place = new Pos(0, 64, 0);
		assertFalse(DigOrder.mayDigFrom(place, new Pos(0, 63, 0)));
		assertTrue(DigOrder.mayDigFrom(place, new Pos(1, 63, 0)));
		assertFalse(DigOrder.mayDigFrom(place, new Pos(1, 62, 0)));
		assertTrue(DigOrder.mayDigFrom(place, new Pos(0, 66, 0)));
	}

	@Test
	void theHighestLayersComeFirst() {
		assertEquals(64, DigOrder.lowestWith(69));
	}

	@Test
	void aColumnWhoseTopIsOutOfReachIsNotBegunFromBelow() {
		assertFalse(DigOrder.isTooHigh(64, 69));
		assertTrue(DigOrder.isTooHigh(64, 70));
	}

	@Test
	void theHighestBlockComesFirstAndThenTheNearest() {
		Pos high = new Pos(4, 66, 0);
		Pos near = new Pos(1, 65, 0);
		Pos far = new Pos(3, 65, 0);
		Pos low = new Pos(1, 64, 0);
		assertEquals(List.of(high, near, far, low), Stream.of(low, far, near, high).sorted(DigOrder.order(new Pos(0, 64, 0))).toList());
	}
}
