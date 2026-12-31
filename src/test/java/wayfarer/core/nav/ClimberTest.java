package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A ladder on the south side of its block, from the floor at height 1 up to one at height 4 on the wall behind it. */
class ClimberTest {
	private static final Pos FOOT = new Pos(0, 1, 0);
	private static final Pos TOP = new Pos(0, 4, 1);
	/** Derived: the middle between the ladder, 3/16 thick, and the other side of the block. */
	private static final double MIDDLE = 13.0 / 32;

	private final TestGrid grid = TestGrid.flat(-3, 3, 0).column(0, 1, 1, 3).set(0, 1, 0, Cell.climbable(0, 1)).set(0, 2, 0, Cell.climbable(0, 1))
		.set(0, 3, 0, Cell.climbable(0, 1));
	private final Follower up = Follower.of(grid, FOOT, FOOT, List.of(FOOT.up(1), FOOT.up(2), TOP), false);
	private final Follower down = Follower.of(grid, FOOT.up(2), FOOT.up(2), List.of(FOOT.up(1), FOOT), false);

	@Test
	void getsUpWithJumpAndLooksAtTheLadder() {
		up.tick(at(1, MIDDLE, true));
		assertMove(Keys.NONE, true, false, up.tick(at(1.5, MIDDLE, false)));
		assertEquals(Keys.BACK, up.tick(at(1.6, 0.6, false)).keys(), "back to the middle");
	}

	/** Derived: beside the ladder they have 0.106 blocks to spare on either side, which is less than one push with a key gets them. */
	@Test
	void keepsTheHeadAwayFromTheEdgeOnTheWayUp() {
		up.tick(at(1, MIDDLE, true));
		assertMove(Keys.NONE, true, false, up.tick(at(1.5, MIDDLE - 0.1, false)));
		assertMove(Keys.FORWARD, true, false, up.tick(at(1.6, MIDDLE - 0.11, false)));
		assertMove(Keys.NONE, false, false, down.tick(at(3.5, MIDDLE - 0.11, false)));
	}

	@Test
	void slidesDownWithoutAKey() {
		assertMove(Keys.NONE, false, false, down.tick(at(3.5, MIDDLE, false)));
	}

	@Test
	void stepsOverTheEdgeToTheFloorOnTopOfTheWall() {
		up.tick(at(1, MIDDLE, true));
		assertMove(Keys.FORWARD, true, false, up.tick(at(3.9, MIDDLE, false)));
		assertMove(Keys.FORWARD, false, false, up.tick(at(4.05, MIDDLE, false)));
	}

	@Test
	void thePartsOfTheWayCountAsOne() {
		up.tick(at(1, MIDDLE, true));
		assertEquals("0/3", up.way().progress());
		up.tick(at(2.1, MIDDLE, false));
		assertEquals("1/3", up.way().progress());
		assertEquals(List.of(new Way.Spot(0.5, 2, 0.5), new Way.Spot(0.5, 3, 0.5), new Way.Spot(0.5, 4, 1.5)), up.way().ahead());
		assertEquals(new Way.Spot(0.5, 4, 1.5), up.way().goal());
	}

	/** The rung below is gone, and what they would fall onto now hurts. */
	@Test
	void endsWhereTheLadderEndsNow() {
		down.tick(at(3.5, MIDDLE, false));
		grid.set(0, 2, 0, Cell.OPEN).set(0, 1, 0, Cell.OPEN).set(0, 0, 0, Cell.HARMFUL);
		assertEquals(Walker.State.WAY_CHANGED, down.tick(at(3.4, MIDDLE, false)).state());
	}

	@Test
	void endsWhenDragonsBreathComesToWhereTheyClimbTo() {
		up.tick(at(1, MIDDLE, true));
		grid.breathing(TOP);
		assertEquals(Walker.State.IN_BREATH, up.tick(at(1.5, MIDDLE, false)).state());
	}

	@Test
	void endsWhenAFloorIsGoneWhileTheyAreOnTheWayToIt() {
		up.tick(at(1, MIDDLE, true));
		up.tick(at(3.9, MIDDLE, false));
		grid.set(0, 3, 1, Cell.OPEN);
		assertEquals(Walker.State.WAY_CHANGED, up.tick(new Motion(0.5, 4.05, 1.05, 0, 0, 0, false, false, 0, 0)).state());
	}

	@Test
	void endsWhenSomethingPushesThemOff() {
		assertEquals(Walker.State.OFF_ROUTE, down.tick(new Motion(1.5, 3.5, 0.5, 0, 0, 0, false, false, 0, 0)).state(), "aside");
		Follower other = Follower.of(grid, FOOT, FOOT, List.of(FOOT.up(1), FOOT.up(2), TOP), false);
		other.tick(at(1, MIDDLE, true));
		other.tick(at(3.5, MIDDLE, false));
		assertEquals(Walker.State.OFF_ROUTE, other.tick(at(1.5, MIDDLE, false)).state(), "down");
	}

	@Test
	void endsWhenItGetsThemNoFurther() {
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, down.tick(at(3.5, MIDDLE, false)).state());
		assertEquals(Walker.State.STUCK, down.tick(at(3.5, MIDDLE, false)).state());
	}

	/** The head is out of the block two above that one, which a trapdoor can be in. */
	@Test
	void endsInTheMiddleOfTheLadderWhereTheyAreToHang() {
		Follower to = Follower.of(grid, FOOT, FOOT, List.of(FOOT.up(1)), false);
		to.tick(at(1, MIDDLE, true));
		assertEquals(Walker.State.WALKING, to.tick(at(1.95, MIDDLE, false)).state());
		assertEquals(Walker.State.ARRIVED, to.tick(at(2.05, MIDDLE, false)).state());
		assertEquals("0/1", to.way().progress());
		Follower from = Follower.of(grid, FOOT.up(2), FOOT.up(2), List.of(FOOT.up(1)), false);
		assertEquals(Walker.State.WALKING, from.tick(at(2.25, MIDDLE, false)).state(), "from above until they are low enough");
		assertEquals(Walker.State.ARRIVED, from.tick(at(2.1, MIDDLE, false)).state());
	}

	@Test
	void whoHangsThereAlreadyIsThere() {
		Follower there = Follower.of(grid, FOOT.up(1), FOOT.up(1), List.of(), false);
		assertEquals("0/0", there.way().progress());
		assertEquals(Walker.State.ARRIVED, there.tick(at(2.7, MIDDLE, false)).state());
	}

	@Test
	void whereNothingIsClimbedTheyOnlyWalk() {
		assertTrue(Follower.of(grid, FOOT, FOOT, List.of(new Pos(1, 1, 0)), false) instanceof Walker);
		assertFalse(up instanceof Walker);
	}

	private static void assertMove(Keys keys, boolean jump, boolean sneak, Walker.Move move) {
		assertEquals(0, move.yaw(), 1e-3, "south");
		assertEquals(List.of(Walker.State.WALKING, keys, jump, sneak), List.of(move.state(), move.keys(), move.jump(), move.sneak()));
	}

	private static Motion at(double y, double z, boolean onGround) {
		return new Motion(0.5, y, z, 0, 0, 0, onGround, false, Body.push(onGround, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(onGround, Body.FRICTION));
	}
}
