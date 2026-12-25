package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A route from the start 3 blocks to the east and then south, over ground whose floor is at height 1. */
class WalkerStraightTest {
	private static final Pos START = new Pos(0, 1, 0);
	private static final List<Pos> CORNER = List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0), new Pos(3, 1, 1), new Pos(3, 1, 2), new Pos(3, 1, 3));
	/** Another one, 6 blocks to the east. */
	private static final List<Pos> ROW = List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0), new Pos(4, 1, 0), new Pos(5, 1, 0), new Pos(6, 1, 0));
	private static final float EAST = -90;
	private static final float SOUTH_EAST = -45;

	private final TestGrid ground = TestGrid.flat(-12, 14, 0);

	@Test
	void goesStraightAcrossOpenGround() {
		assertEquals(SOUTH_EAST, firstYaw(CORNER));
	}

	@Test
	void looksSixStepsAheadAtMost() {
		List<Pos> longer = List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0), new Pos(3, 1, 1), new Pos(3, 1, 2), new Pos(3, 1, 3), new Pos(3, 1, 4));
		assertEquals(SOUTH_EAST, firstYaw(longer));
	}

	/** Two blocks to the east for each one to the south. */
	@Test
	void facesTheSameWayUpToTheTarget() {
		Walker w = walker(List.of(new Pos(1, 1, 0), new Pos(1, 1, 1), new Pos(2, 1, 1), new Pos(3, 1, 1), new Pos(3, 1, 2), new Pos(4, 1, 2)));
		for (int i = 0; i < 19; i++) {
			Walker.Move m = w.tick(at(0.5 + i * 0.2, 0.5 + i * 0.1));
			assertEquals(Keys.FORWARD, m.keys());
			assertEquals(yaw(2, 1), m.yaw(), 1e-3, "after " + i + " ticks");
		}
	}

	@Test
	void goesOnStraightFromWhereverItIs() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		assertEquals(SOUTH_EAST, w.tick(at(1.7, 1.7)).yaw(), 1e-3, "beside the route");
	}

	@Test
	void keepsToTheStepsWhenItHasTo() {
		assertEquals(EAST, new Walker(ground, START, CORNER, true).tick(at(0.5, 0.5)).yaw(), 1e-3);
	}

	@Test
	void goesFromStepToStepWhereTheGroundIsNotOpen() {
		assertStepByStep("a wall", g -> g.column(1, 1, 1, 2));
		assertStepByStep("a step up", g -> g.set(1, 1, 1, Cell.SOLID));
		assertStepByStep("a slab", g -> g.set(1, 1, 1, Cell.floor(0.5)));
		assertStepByStep("a step down", g -> g.set(1, 0, 1, Cell.OPEN).set(1, -1, 1, Cell.SOLID));
		assertStepByStep("soul sand, which is lower by an eighth of a block", g -> g.set(1, 0, 1, Cell.floor(0.875)));
		assertStepByStep("a deep drop", g -> g.set(1, 0, 1, Cell.OPEN));
		assertStepByStep("fire", g -> g.set(1, 1, 1, Cell.HARMFUL));
		assertStepByStep("water", g -> g.set(1, 0, 1, Cell.AVOID));
	}

	@Test
	void theGroundIsOpenWhereItIsHardlyLower() {
		assertHeadsFor(new Pos(3, 1, 3), "a dirt path", g -> g.set(1, 0, 1, Cell.floor(0.9375)));
	}

	/** The body gets over the blocks beside the ones on the diagonal, too, such as those at 1, 2 and at 2, 3. */
	@Test
	void keepsABlockAwayFromDangerBesideTheStraightWay() {
		assertHeadsFor(new Pos(3, 1, 1), "a deep drop beside the first", g -> g.set(1, 0, 3, Cell.OPEN).set(0, 0, 3, Cell.OPEN));
		assertHeadsFor(new Pos(3, 1, 2), "fire beside the second", g -> g.set(1, 1, 4, Cell.HARMFUL));
		assertHeadsFor(new Pos(3, 1, 3), "with a block in between", g -> g.set(0, 1, 4, Cell.HARMFUL).set(-1, 0, 3, Cell.OPEN));
	}

	/** The body would pass 0.28 blocks beside the wall; it slides 0.31 blocks to that side. */
	@Test
	void setsOutOnlyWhereItsSlideHasRoom() {
		ground.column(0, 1, 2, 2);
		assertEquals(SOUTH_EAST, firstYaw(CORNER), 1e-3);
		Walker.Move m = walker(CORNER).tick(moving(0.5, 0.5, 0, 0.2));
		assertEquals(Keys.FORWARD, m.keys());
		assertEquals(yaw(3, 2), m.yaw(), 1e-3, "farther away from the wall");
	}

	@Test
	void brakesASlideTowardWhatIsBesideTheStraightWay() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		Motion pushed = moving(0.5, 0.5, 0, 0.2);
		assertEquals(Keys.FORWARD, w.tick(pushed).keys(), "nothing is there");
		ground.column(0, 1, 2, 2);
		Walker.Move m = w.tick(pushed);
		assertEquals(Keys.BACK, m.keys());
		assertEquals(45, m.yaw(), 1e-3, "facing south-west, the way it slides");
		assertEquals(Keys.FORWARD, w.tick(moving(0.5, 0.5, 0.1, 0.1)).keys(), "it moves along the way");
	}

	@Test
	void doesNotGoStraightWhileItBounces() {
		Motion bouncing = new Motion(0.5, 1, 0.5, 0, 0.3, 0, true, false, 0.098, 0.546);
		assertEquals(EAST, walker(CORNER).tick(bouncing).yaw(), 1e-3);
	}

	@Test
	void goesPastWhatAppearsOnTheStraightWay() {
		Walker w = walker(CORNER);
		assertEquals(SOUTH_EAST, w.tick(at(0.5, 0.5)).yaw(), 1e-3);
		ground.column(2, 1, 2, 2);
		Walker.Move m = w.tick(at(0.7, 0.7));
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(yaw(3.5 - 0.7, 1.5 - 0.7), m.yaw(), 1e-3, "to the last step that it gets straight to now");
	}

	@Test
	void getsBackOntoTheRouteWhenTheStraightWayEndsBesideIt() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		ground.set(1, 1, 2, Cell.HARMFUL);
		Walker.Move m = w.tick(at(1.3, 1.3));
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(yaw(1.5 - 1.3, 0.5 - 1.3), m.yaw(), 1e-3, "away from the fire, to the first step");
	}

	@Test
	void endsWhenTheRouteIsGoneWhereTheStraightWayEnds() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		for (int x = 1; x <= 3; x++) ground.set(x, 0, 0, Cell.OPEN);
		for (int z = 1; z <= 3; z++) ground.set(3, 0, z, Cell.OPEN);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(at(1.5, 1.5)).state());
	}

	@Test
	void endsWhenAWallComesBetweenItAndTheRoute() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		for (int i = 0; i <= 5; i++) ground.column(i, 1, 1, 2).column(2, 1, i, 2);
		assertEquals(Walker.State.WAY_CHANGED, w.tick(at(1.3, 2.4)).state());
	}

	@Test
	void walksOnOutOfAFireThatComesToWhereItIsBesideTheRoute() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		ground.set(1, 1, 1, Cell.HARMFUL);
		assertEquals(SOUTH_EAST, w.tick(at(1.5, 1.5)).yaw(), 1e-3);
	}

	@Test
	void goesOnWhenItIsPushedAsideOnOpenGround() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		Walker.Move m = w.tick(at(-1.5, 2.5));
		assertEquals(Walker.State.WALKING, m.state());
		assertEquals(yaw(5, 1), m.yaw(), 1e-3, "straight to the last step");
	}

	@Test
	void goesOnWhenItIsPushedIntoTheAirAboveOpenGround() {
		Motion inTheAir = new Motion(0.5, 1.4, 2.5, 0, 0, 0, false, false, 0.026, 0.91);
		assertEquals(Walker.State.WALKING, walker(CORNER).tick(inTheAir).state());
	}

	/** Beside the fire, the way straight back has 0.05 blocks of room, and the player still slides 0.09 blocks toward the fire. */
	@Test
	void goesBackWhereItsSlideHasRoom() {
		ground.set(2, 1, 1, Cell.HARMFUL);
		assertEquals(yaw(3.5 - 3.35, -2), walker(ROW).tick(at(3.35, 2.5)).yaw(), 1e-3, "straight back, past the steps behind the fire");
		Walker.Move m = walker(ROW).tick(moving(3.35, 2.5, -0.04, 0));
		assertEquals(Keys.FORWARD, m.keys());
		assertEquals(yaw(4.5 - 3.35, -2), m.yaw(), 1e-3, "farther away from the fire");
	}

	@Test
	void brakesFirstWhenNoWayBackHasRoomForItsSlide() {
		ground.set(2, 1, 1, Cell.HARMFUL).set(4, 1, 1, Cell.HARMFUL);
		Walker w = walker(ROW);
		Walker.Move m = w.tick(moving(3.5, 2.5, -0.2, 0));
		assertEquals(Keys.BACK, m.keys());
		assertEquals(90, m.yaw(), 1e-3, "facing west, the way it slides");
		assertEquals(new Walker.Move(Walker.State.WALKING, yaw(0.1, -2), Keys.FORWARD, false), w.tick(at(3.4, 2.5)), "back between the fires");
	}

	@Test
	void endsRatherThanGoBackThroughTheCornerOfAFire() {
		ground.set(1, 1, 2, Cell.HARMFUL);
		assertEquals(Walker.State.OFF_ROUTE, walker(ROW).tick(at(1.9, 3.3)).state());
	}

	@Test
	void endsWhenItIsPushedToWhereNoStraightWayLeadsBack() {
		assertOffRoute("onto something higher", g -> g.set(0, 1, 2, Cell.SOLID), new Pos(0, 2, 2));
		assertOffRoute("down a step", g -> g.set(0, 0, 2, Cell.OPEN).set(0, -1, 2, Cell.SOLID), new Pos(0, 0, 2));
		assertOffRoute("over a deep drop", g -> g.set(0, 0, 2, Cell.OPEN), new Pos(0, 1, 2));
		assertOffRoute("past everything it looks ahead to", UnaryOperator.identity(), new Pos(-8, 1, 0));
		assertOffRoute("behind a wall", g -> {
			for (int z = -12; z <= 14; z++) g.column(-1, 1, z, 2);
			return g;
		}, new Pos(-3, 1, 0));
	}

	@Test
	void isStuckWhenItDoesNotGetOnOnAStraightWay() {
		Walker w = walker(CORNER);
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, w.tick(at(0.5, 0.5)).state());
		assertEquals(Walker.State.STUCK, w.tick(at(0.5, 0.5)).state());
	}

	@Test
	void eachStepThatItPassesGetsItsOwnTimeOnAStraightWay() {
		Walker w = walker(CORNER);
		for (int i = 1; i < Walker.STEP_TICKS; i++) w.tick(at(0.5, 0.5));
		// Nearer to the end of the straight way than the first three steps are.
		for (int i = 0; i < Walker.STEP_TICKS; i++) assertEquals(Walker.State.WALKING, w.tick(at(1.6, 1.6)).state());
	}

	@Test
	void theWayLeadsFromTheStepPassedLastOverTheNextOnes() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		assertEquals("0/6", w.way(3).progress());
		w.tick(at(1.6, 1.6));
		Way.Spot goal = new Way.Spot(3.5, 1, 3.5);
		assertEquals(new Way(List.of(new Way.Spot(3.5, 1, 0.5), new Way.Spot(3.5, 1, 1.5), new Way.Spot(3.5, 1, 2.5)), goal, 3, 6), w.way(2));
	}

	@Test
	void turnsTowardTheNextStepsAsSoonAsTheyAreOpen() {
		Walker w = walker(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, 1, 0), new Pos(4, 1, 0), new Pos(5, 1, 0), new Pos(6, 1, 0), new Pos(6, 1, 1)));
		assertEquals(EAST, w.tick(at(0.5, 0.5)).yaw(), 1e-3);
		w.tick(at(1.6, 0.5));
		assertEquals(yaw(6.5 - 1.6, 1), w.tick(at(1.6, 0.5)).yaw(), 1e-3, "one step on, the seventh is in reach");
	}

	@Test
	void brakesAtTheEndOfAStraightWay() {
		Walker w = walker(CORNER);
		w.tick(at(0.5, 0.5));
		assertEquals(Keys.FORWARD, w.tick(moving(2.9, 2.9, 0.08, 0.08)).keys());
		assertEquals(Keys.BACK, w.tick(moving(3.6, 3.6, 0.08, 0.08)).keys(), "it would slide out of the goal");
		assertEquals(Walker.State.ARRIVED, w.tick(at(3.6, 3.6)).state());
	}

	/** The player slides on for ten times its speed. */
	@Test
	void brakesEarlyOnIceBeforeTheEndOfAStraightWay() {
		Walker w = walker(ROW);
		assertEquals(Keys.FORWARD, w.tick(onIce(3.5, 0.3)).keys(), "it comes to rest in the last step");
		assertEquals(Keys.BACK, w.tick(onIce(3.5, 0.35)).keys(), "it would slide past it");
	}

	@Test
	void doesNotBrakeOnIceWhereTheRouteGoesStraightOn() {
		ground.set(4, 1, 0, Cell.floor(0.5));
		Walker w = walker(ROW);
		w.tick(onIce(0.5, 0));
		w.tick(onIce(2.6, 0));
		assertEquals(Keys.FORWARD, w.tick(onIce(2.9, 0.15)).keys(), "it would slide past the last step before the slab");
	}

	private Walker walker(List<Pos> steps) {
		return new Walker(ground, START, steps, false);
	}

	private float firstYaw(List<Pos> steps) {
		return walker(steps).tick(at(0.5, 0.5)).yaw();
	}

	/** The route itself stays as it is. */
	private static void assertStepByStep(String what, UnaryOperator<TestGrid> change) {
		assertHeadsFor(CORNER.getFirst(), what, change);
	}

	private static void assertHeadsFor(Pos step, String what, UnaryOperator<TestGrid> change) {
		TestGrid grid = change.apply(TestGrid.flat(-12, 14, 0));
		assertEquals(yaw(step.x(), step.z()), new Walker(grid, START, CORNER, false).tick(at(0.5, 0.5)).yaw(), 1e-3, what);
	}

	private static void assertOffRoute(String where, UnaryOperator<TestGrid> change, Pos feet) {
		TestGrid grid = change.apply(TestGrid.flat(-12, 14, 0));
		Motion m = new Motion(feet.x() + 0.5, feet.y(), feet.z() + 0.5, 0, 0, 0, true, false, 0.098, 0.546);
		assertEquals(Walker.State.OFF_ROUTE, new Walker(grid, START, CORNER, false).tick(m).state(), where);
	}

	private static float yaw(double dx, double dz) {
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}

	private static Motion at(double x, double z) {
		return moving(x, z, 0, 0);
	}

	/** In the middle of the row to the east on blue ice. */
	private static Motion onIce(double x, double vx) {
		double friction = 0.989;
		return new Motion(x, 1, 0.5, vx, 0, 0, true, false, Body.push(true, Body.MOVEMENT_SPEED, friction), Body.keep(true, friction));
	}

	/** On ordinary ground. */
	private static Motion moving(double x, double z, double vx, double vz) {
		return new Motion(x, 1, z, vx, 0, vz, true, false, Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(true, Body.FRICTION));
	}
}
