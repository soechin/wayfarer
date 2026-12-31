package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DangerTest {
	private static final Pos FEET = new Pos(0, 5, 0);
	/** On all four sides of the floor. */
	private static final List<Pos> GUARDS = FEET.down(1).beside();

	/** One block over a sea of lava. */
	private final TestGrid pillar = lava(new TestGrid(-3, 3), 3).set(0, 4, 0, Cell.SOLID);

	@Test
	void whatIsBelowTheGuardsIsNoDanger() {
		assertEquals(10, Danger.factor(pillar, FEET));
		assertEquals(1, Danger.factor(pillar, FEET, GUARDS));
	}

	@Test
	void aSideWithoutAGuardIsAsBadAsBefore() {
		for (Pos missing : GUARDS) {
			List<Pos> others = new ArrayList<>(GUARDS);
			others.remove(missing);
			assertEquals(10, Danger.factor(pillar, FEET, others), "without " + missing);
		}
	}

	@Test
	void guardsAreTooLowForWhatIsBesideTheBody() {
		for (int up = 0; up <= 1; up++) {
			assertEquals(10, Danger.factor(lava(new TestGrid(-3, 3), 3).set(0, 4, 0, Cell.SOLID).set(1, 5 + up, 1, Cell.HARMFUL), FEET, GUARDS), up + " above the feet");
		}
		assertEquals(1, Danger.factor(lava(new TestGrid(-3, 3), 3).set(0, 4, 0, Cell.SOLID).set(1, 7, 1, Cell.HARMFUL), FEET, GUARDS), "over the head");
	}

	private static TestGrid lava(TestGrid grid, int y) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) grid.set(x, y, z, Cell.HARMFUL);
		}
		return grid;
	}
}
