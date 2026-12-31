package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StepTest {
	@Test
	void besideDangerOnlyTheWalkCountsForMore() {
		assertEquals(50 + 30, new Step(new Pos(0, 1, 0), new Pos(1, 1, 0), List.of(), List.of(), List.of(), 5, 30).cost(10));
	}

	@Test
	void whatIsDugAndPlacedMattersAndTheFloorItLeadsTo() {
		Pos to = new Pos(1, 1, 0);
		Pos dug = new Pos(1, 2, 0);
		Pos floor = new Pos(1, -1, 0);
		Pos side = new Pos(2, 0, 0);
		Step step = new Step(new Pos(0, 1, 0), to, List.of(dug), List.of(floor), List.of(side), 5, 30);
		assertEquals(Set.of(dug, floor, side, to, to.down(1)), Set.copyOf(step.blocks()));
	}
}
