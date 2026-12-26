package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SwimmerWaterfallTest {
	/** A stream from the east runs over an edge and falls 3 blocks, into a pool that is right below the stream. The shore is east of the pool. */
	private static final Pos STREAM = new Pos(1, 4, 0);
	private static final Pos EDGE = new Pos(0, 4, 0);
	private static final Pos FOOT = new Pos(0, 1, 0);
	private static final Pos POOL = new Pos(1, 1, 0);
	private static final Pos SHORE = new Pos(2, 1, 0);
	private static final float EAST = -90;
	private static final float WEST = 90;

	private final TestGrid grid = TestGrid.flat(-5, 5, 0).set(1, 4, 0, Cell.WATER).set(0, 4, 0, Cell.WATER).set(0, 3, 0, Cell.WATERFALL)
		.set(0, 2, 0, Cell.WATERFALL).set(0, 1, 0, Cell.WATERFALL).set(1, 1, 0, Cell.WATER);
	private final Follower swimmer = Follower.of(grid, STREAM, STREAM, List.of(EDGE, EDGE.down(1), EDGE.down(2), FOOT, POOL, SHORE), false);

	@Test
	void thePoolBelowDoesNotCountBeforeThePlayerIsThere() {
		assertMove(WEST, Keys.FORWARD, true, swims(1.5, 4.1));
		assertEquals("0/6", swimmer.way().progress());
	}

	@Test
	void divesInTheMiddleOfTheWaterfall() {
		assertMove(WEST, Keys.FORWARD, false, swims(0.9, 4.1));
		assertDives(swims(0.6, 4.1));
		assertDives(swims(0.6, 2.5));
		assertEquals("3/6", swimmer.way().progress());
	}

	@Test
	void fromTheFootItGoesOnToTheSide() {
		swims(0.5, 4.1);
		assertMove(EAST, Keys.FORWARD, true, swims(0.5, 1.9));
		assertEquals("4/6", swimmer.way().progress());
	}

	@Test
	void whoeverSlipsOutHighUpGetsBackIn() {
		swims(0.5, 4.1);
		assertMove(EAST, Keys.FORWARD, false, swims(-0.6, 3.5));
	}

	@Test
	void whoeverHasFallenBesideItGoesOnFromThere() {
		swims(0.5, 4.1);
		assertMove(EAST, Keys.FORWARD, false, swims(1.2, 1.3));
		assertEquals("5/6", swimmer.way().progress());
	}

	@Test
	void eachBlockDownGetsItsOwnTime() {
		for (int y = 4; y > 1; y--) {
			for (int i = 0; i < Walker.STEP_TICKS; i++) assertDives(swims(0.5, y + 0.5));
		}
		assertEquals(Walker.State.STUCK, stuckAbove(FOOT));
	}

	/** What comes of not getting any deeper there. */
	private Walker.State stuckAbove(Pos place) {
		return swims(0.5, place.y() + 1.5).state();
	}

	private Walker.Move swims(double x, double y) {
		return swimmer.tick(new Motion(x, y, 0.5, 0, 0, 0, false, false, Body.push(false, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(false, Body.FRICTION)));
	}

	private static void assertDives(Walker.Move move) {
		assertEquals(new Walker.Move(Walker.State.WALKING, Float.NaN, Keys.NONE, false, true, false), move);
	}

	private static void assertMove(float yaw, Keys keys, boolean jump, Walker.Move move) {
		assertEquals(new Walker.Move(Walker.State.WALKING, yaw, keys, jump), move);
	}
}
