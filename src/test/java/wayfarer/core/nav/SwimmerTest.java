package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwimmerTest {
	/** Two blocks of water below each other, more to the east at the surface, and then the shore. */
	private static final Pos BOTTOM = new Pos(0, -1, 0);
	private static final Pos SURFACE = new Pos(0, 0, 0);
	private static final Pos MIDDLE = new Pos(1, 0, 0);
	private static final Pos SHORE = new Pos(2, 1, 0);
	private static final Pos GOAL = new Pos(3, 1, 0);
	private static final float EAST = -90;

	private final TestGrid pool = TestGrid.flat(-5, 5, 0).set(0, -1, 0, Cell.WATER).set(0, 0, 0, Cell.WATER).set(1, 0, 0, Cell.WATER);
	private final Follower swimmer = Follower.of(pool, BOTTOM, BOTTOM, List.of(SURFACE, MIDDLE, SHORE, GOAL), false);

	@Test
	void risesFirst() {
		assertMove(Float.NaN, Keys.NONE, true, swims(0.5, -0.9));
		assertMove(Float.NaN, Keys.NONE, true, swims(0.5, -0.1));
		assertMove(EAST, Keys.FORWARD, true, swims(0.5, 0.1));
	}

	@Test
	void swimsToTheSideWhileRisingWhereNothingIsInTheWay() {
		pool.set(1, -1, 0, Cell.WATER);
		assertMove(EAST, Keys.FORWARD, true, swims(0.5, -0.9));
		assertMove(EAST, Keys.FORWARD, true, swims(0.8, -0.5));
		assertMove(Float.NaN, Keys.NONE, true, swims(1.2, -0.3));
		assertMove(EAST, Keys.FORWARD, true, swims(1.3, 0.1));
	}

	@Test
	void whoeverIsCarriedAsideWhileRisingSwimsBack() {
		assertMove(EAST, Keys.FORWARD, true, swims(-0.2, -0.5));
	}

	@Test
	void holdsJumpAlongTheSurface() {
		swims(0.5, 0.1);
		assertMove(EAST, Keys.FORWARD, true, swims(0.8, 0.9));
		assertMove(EAST, Keys.FORWARD, false, swims(0.8, 1.05));
	}

	@Test
	void climbsOntoTheShoreAndWalksOn() {
		swims(0.5, 0.1);
		assertMove(EAST, Keys.FORWARD, true, swims(1.5, 0.4));
		assertMove(EAST, Keys.FORWARD, true, swims(1.7, 1.05));
		assertMove(EAST, Keys.FORWARD, false, swimmer.tick(motion(1.8, 1, true)));
		assertMove(EAST, Keys.FORWARD, false, swimmer.tick(motion(2.1, 1, true)));
		assertEquals(Walker.State.ARRIVED, swimmer.tick(motion(3.5, 1, true)).state());
	}

	@Test
	void walksOntoAShoreThatIsLowerThanTheWater() {
		pool.set(2, 0, 0, Cell.OPEN).set(2, -1, 0, Cell.SOLID);
		Follower wades = Follower.of(pool, MIDDLE, MIDDLE, List.of(new Pos(2, 0, 0)), false);
		assertMove(EAST, Keys.FORWARD, true, wades.tick(motion(1.5, -0.2, false)));
		assertMove(EAST, Keys.FORWARD, false, wades.tick(motion(1.5, 0, true)));
	}

	/** On a wall whose top is three blocks above the water. */
	@Test
	void climbsUpALadderAboveTheWater() {
		pool.column(2, 0, 0, 3).set(1, 1, 0, Cell.climbable(1, 0)).set(1, 2, 0, Cell.climbable(1, 0));
		Follower follower = Follower.of(pool, SURFACE, SURFACE, List.of(MIDDLE, new Pos(1, 1, 0), new Pos(1, 2, 0), new Pos(2, 3, 0)), false);
		assertMove(EAST, Keys.FORWARD, true, follower.tick(motion(0.5, 0.1, false)));
		assertTrue(follower.tick(motion(1.4, 0.8, false)).jump());
		assertEquals("1/4", follower.way().progress());
		assertMove(EAST, Keys.NONE, true, follower.tick(motion(1.4, 1.1, false)));
		assertEquals("2/4", follower.way().progress());
		assertMove(EAST, Keys.FORWARD, true, follower.tick(motion(1.4, 2.5, false)));
		assertEquals(Walker.State.ARRIVED, follower.tick(motion(2.5, 3, true)).state());
		pool.set(1, 1, 0, Cell.OPEN);
		assertMoveEnds(Walker.State.WAY_CHANGED, Follower.of(pool, SURFACE, SURFACE, List.of(MIDDLE, new Pos(1, 1, 0)), false).tick(motion(0.5, 0.1, false)));
	}

	@Test
	void theFloorOfThePoolIsNoShore() {
		swims(0.5, 0.1);
		assertTrue(swimmer.tick(motion(1.5, 0, true)).jump());
	}

	@Test
	void whoeverIsCarriedOnGoesOnFromThere() {
		assertMove(EAST, Keys.FORWARD, true, swims(1.2, 0.5));
		assertEquals("2/4", swimmer.way().progress());
	}

	@Test
	void endsWhenTheShoreIsGone() {
		pool.set(2, 1, 0, Cell.SOLID);
		assertMoveEnds(Walker.State.WAY_CHANGED, swims(0.5, 0.1));
	}

	@Test
	void endsWhenDragonsBreathComesToTheShore() {
		pool.breathing(SHORE);
		assertMoveEnds(Walker.State.IN_BREATH, swims(0.5, 0.1));
	}

	@Test
	void eachPartOfTheWayGetsItsOwnTime() {
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, swims(0.5, -0.9).state());
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, swims(0.5, 0.1).state());
		assertMoveEnds(Walker.State.STUCK, swims(0.5, 0.1));
		assertEquals(3 * Walker.STEP_TICKS + Walker.maxTicks(2), swimmer.maxTicks(), "to the shore, into the middle of it and to the goal");
	}

	@Test
	void theWayLeadsThroughTheWaterToTheGoal() {
		assertEquals("0/4", swimmer.way().progress());
		assertEquals(new Way.Spot(0.5, -1, 0.5), swimmer.way().ahead().getFirst());
		assertEquals(new Way.Spot(3.5, 1, 0.5), swimmer.way().goal());
		swims(0.5, 0.1);
		assertEquals("1/4", swimmer.way().progress());
		swimmer.tick(motion(2.5, 1, true));
		assertEquals("3/4", swimmer.way().progress());
		assertEquals(List.of(new Way.Spot(2.5, 1, 0.5), new Way.Spot(3.5, 1, 0.5)), swimmer.way().ahead());
	}

	@Test
	void theWayTellsToWhichStepTheySprintAshore() {
		TestGrid wide = TestGrid.flat(-5, 12, 0).set(0, 0, 0, Cell.WATER).set(1, 0, 0, Cell.WATER);
		List<Pos> route = Stream.concat(Stream.of(MIDDLE, SHORE), IntStream.rangeClosed(3, 11).mapToObj(x -> new Pos(x, 1, 0))).toList();
		Follower follower = Follower.of(wide, SURFACE, SURFACE, route, false);
		follower.tick(motion(0.5, 0.1, false));
		assertEquals(0, follower.way().sprinted(), "in the water");
		assertTrue(follower.tick(motion(2.5, 1, true)).sprint());
		assertEquals(new Way.Spot(7.5, 1, 0.5), follower.way().ahead().get(follower.way().sprinted()));
	}

	@Test
	void whoeverSetsOutAshoreOnlyWalks() {
		assertFalse(Follower.of(pool, SHORE, SHORE, List.of(GOAL), false) instanceof Swimmer);
	}

	private Walker.Move swims(double x, double y) {
		return swimmer.tick(motion(x, y, false));
	}

	private static void assertMove(float yaw, Keys keys, boolean jump, Walker.Move move) {
		assertEquals(new Walker.Move(Walker.State.WALKING, yaw, keys, jump), move);
	}

	private static void assertMoveEnds(Walker.State why, Walker.Move move) {
		assertEquals(new Walker.Move(why, Float.NaN, Keys.NONE, false), move);
	}

	private static Motion motion(double x, double y, boolean onGround) {
		return new Motion(x, y, 0.5, 0, 0, 0, onGround, false, Body.push(onGround, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(onGround, Body.FRICTION));
	}
}
