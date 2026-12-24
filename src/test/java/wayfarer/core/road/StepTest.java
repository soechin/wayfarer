package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StepTest {
	@Test
	void besideDangerOnlyTheWalkCountsForMore() {
		assertEquals(50 + 30, new Step(new Pos(0, 1, 0), new Pos(1, 1, 0), List.of(), List.of(), List.of(), 5, 30).cost(10));
	}
}
