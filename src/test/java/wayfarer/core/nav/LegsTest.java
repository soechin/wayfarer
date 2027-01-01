package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Finds a way that climbs and moves a player along it as vanilla does. The floor is at height 1, and what is climbed in the column at 0, 0. */
class LegsTest {
	private static final int HIGH = 6;
	private static final Pos FOOT = new Pos(0, 1, 0);

	/** On which side the wall is. */
	private static final List<Pos> SIDES = new Pos(0, 0, 0).beside();

	@Test
	void climbsALadderToAFloorThroughAHoleAndDownAgain() {
		for (Pos wall : SIDES) {
			TestGrid grid = tower(wall, Cell.climbable(wall.x(), wall.z()), HIGH);
			for (Pos far : List.of(new Pos(2, 0, 0), new Pos(-2, 0, 0), new Pos(0, 0, 2), new Pos(0, 0, -2), new Pos(2, 0, 2))) {
				Pos below = new Pos(far.x(), 1, far.z());
				Pos above = new Pos(-far.z(), HIGH + 1, far.x());
				if (!grid.standable(below) || !grid.standable(above)) continue;
				go(grid, below, above);
				go(grid, above, below);
			}
		}
	}

	@Test
	void climbsVinesOnAWallAndSuchThatHangFree() {
		for (Pos wall : SIDES) {
			TestGrid grid = tower(wall, Cell.climbable(0, 0), HIGH);
			Pos below = new Pos(-2 * wall.x(), 1, -2 * wall.z());
			Pos above = new Pos(2 * wall.x(), HIGH + 1, 2 * wall.z());
			go(grid, below, above);
			go(grid, above, below);
			for (int y = 1; y < HIGH; y++) grid.set(wall.x(), y, wall.z(), Cell.OPEN);
			go(grid, below, above);
			go(grid, above, below);
		}
	}

	@Test
	void climbsScaffoldingAndStandsOnIt() {
		TestGrid grid = TestGrid.flat(-3, 3, 0);
		for (int y = 1; y <= HIGH; y++) grid.set(0, y, 0, Cell.SCAFFOLDING);
		for (Pos side : SIDES) {
			go(grid, side.up(1), new Pos(0, HIGH + 1, 0));
			go(grid, new Pos(0, HIGH + 1, 0), side.up(1));
		}
	}

	@Test
	void walksOverScaffoldingThatHasNothingBelow() {
		TestGrid grid = TestGrid.flat(-3, 3, 0);
		for (int y = 1; y <= HIGH; y++) grid.set(0, y, 0, Cell.SCAFFOLDING);
		grid.set(1, HIGH, 0, Cell.PLATFORM).set(2, HIGH, 0, Cell.PLATFORM);
		go(grid, new Pos(-2, 1, 0), new Pos(2, HIGH + 1, 0));
		go(grid, new Pos(2, HIGH + 1, 0), new Pos(2, 1, 0));
	}

	@Test
	void getsOffToALedgeInTheMiddle() {
		for (Pos wall : SIDES) {
			for (Pos ledge : SIDES) {
				if (ledge.equals(wall)) continue;
				for (double top : new double[] {1, 0.5}) {
					for (Cell what : List.of(Cell.climbable(wall.x(), wall.z()), Cell.climbable(0, 0))) {
						TestGrid grid = tower(wall, what, HIGH).set(ledge.x(), 3, ledge.z(), Cell.floor(top));
						Pos on = new Pos(ledge.x(), top == 1 ? 4 : 3, ledge.z());
						go(grid, FOOT, on);
						go(grid, on, FOOT);
						go(grid, new Pos(2 * wall.x(), HIGH + 1, 2 * wall.z()), on);
						if (top < 1) continue;
						grid.set(ledge.x(), on.y() + 2, ledge.z(), Cell.SOLID);
						go(grid, FOOT, on);
						go(grid, new Pos(2 * wall.x(), HIGH + 1, 2 * wall.z()), on);
					}
				}
			}
		}
	}

	@Test
	void jumpsUpToTheLowestRungAndLetsGoOfIt() {
		for (Pos wall : SIDES) {
			for (Cell what : List.of(Cell.climbable(wall.x(), wall.z()), Cell.climbable(0, 0))) {
				Pos far = new Pos(-2 * wall.x(), 1, -2 * wall.z());
				Pos top = new Pos(2 * wall.x(), HIGH + 1, 2 * wall.z());
				TestGrid grid = tower(wall, what, HIGH).set(0, 1, 0, Cell.OPEN);
				go(grid, far, top);
				go(grid, top, far);
				grid.set(0, 2, 0, Cell.OPEN);
				go(grid, top, far);
				assertTrue(!PathFinder.find(grid, far, Goal.at(top)).found(), "two blocks up are too high");
			}
		}
	}

	@Test
	void goesOnFromWhereverTheyHang() {
		for (Pos wall : SIDES) {
			for (Cell what : List.of(Cell.climbable(wall.x(), wall.z()), Cell.climbable(0, 0))) {
				TestGrid grid = tower(wall, what, HIGH);
				Pos far = new Pos(-2 * wall.x(), 1, -2 * wall.z());
				Pos top = new Pos(2 * wall.x(), HIGH + 1, 2 * wall.z());
				for (double y : new double[] {2.3, 4, 5.95, 6.99}) {
					for (Pos goal : List.of(far, top)) go(grid, goal, 0.5 - 0.15 * wall.x(), y, 0.5 - 0.15 * wall.z());
				}
			}
		}
	}

	/** As below a closed trapdoor, for which the head has to be out of the block two above. */
	@Test
	void endsWhereTheyAreToHang() {
		for (Pos wall : SIDES) {
			TestGrid grid = tower(wall, Cell.climbable(wall.x(), wall.z()), HIGH);
			Pos hangs = FOOT.up(HIGH - 3);
			for (Pos from : List.of(new Pos(-2 * wall.x(), 1, -2 * wall.z()), new Pos(2 * wall.x(), HIGH + 1, 2 * wall.z()))) {
				Goal through = Goal.at(from.y() == 1 ? new Pos(2 * wall.x(), HIGH + 1, 2 * wall.z()) : new Pos(-2 * wall.x(), 1, -2 * wall.z()));
				List<Pos> route = PathFinder.find(grid, from, through).steps();
				ClimbingBody body = new ClimbingBody(grid, from.x() + 0.5, grid.floor(from), from.z() + 0.5);
				Follower follower = Follower.of(grid, from, from, route.subList(0, route.indexOf(hangs) + 1), false);
				assertEquals(Walker.State.ARRIVED, body.follow(follower), "from " + from + ", now at " + body.motion());
				assertEquals(hangs, body.motion().feet());
				assertTrue(body.motion().y() + Body.HEIGHT <= hangs.y() + 2, "the head is at " + (body.motion().y() + Body.HEIGHT));
			}
		}
	}

	@Test
	void climbsTwoLaddersOneAfterTheOther() {
		TestGrid grid = tower(new Pos(1, 0, 0), Cell.climbable(1, 0), HIGH);
		for (int y = HIGH + 1; y <= 2 * HIGH; y++) grid.set(3, y, 0, Cell.SOLID).set(2, y, 0, Cell.climbable(1, 0));
		go(grid, new Pos(-2, 1, 0), new Pos(3, 2 * HIGH + 1, 0));
		go(grid, new Pos(3, 2 * HIGH + 1, 0), new Pos(-2, 1, 0));
	}

	/** It heads for the sixth step, or for the fifth after one into the middle of the place where it starts. */
	@Test
	void theWayTellsToWhichStepTheySprintToALadder() {
		TestGrid grid = TestGrid.flat(-12, 3, 0);
		grid.column(1, 1, 0, HIGH);
		for (int y = 1; y <= HIGH; y++) grid.set(0, y, 0, Cell.climbable(1, 0));
		Pos start = new Pos(-9, 1, 0);
		List<Pos> route = PathFinder.find(grid, start, Goal.at(new Pos(1, HIGH + 1, 0))).steps();
		assertEquals(new Way.Spot(-3.5, 1, 0.5), sprintsTo(Follower.of(grid, start, start, route, false), 0.5));
		assertEquals(new Way.Spot(-4.5, 1, 0.5), sprintsTo(Follower.of(grid, new Pos(-9, 1, 1), start, route, false), 1.1));
	}

	/** For a player who stands at this z beside the start. */
	private static Way.Spot sprintsTo(Follower follower, double z) {
		assertTrue(follower.tick(new Motion(-8.5, 1, z, 0, 0, 0, true, false, Body.push(true, Body.MOVEMENT_SPEED, Body.FRICTION), Body.keep(true, Body.FRICTION))).sprint());
		assertEquals(0, follower.way().done());
		return follower.way().ahead().get(follower.way().sprinted());
	}

	/** Whatever stands beside each other, wherever a route is found that climbs, vanilla gets the player along it without a fall that hurts. */
	@Test
	void everyRouteThatClimbsCanBeWalked() {
		int climbed = 0;
		for (int seed = 0; seed < 20_000; seed++) {
			Random random = new Random(seed);
			TestGrid grid = jumble(random);
			Pos from = anyPlace(grid, random);
			Pos to = anyPlace(grid, random);
			PathFinder.Result route = PathFinder.find(grid, from, Goal.at(to));
			List<Pos> places = Stream.concat(Stream.of(from), route.steps().stream()).toList();
			if (IntStream.range(1, places.size()).noneMatch(i -> Climb.leads(grid, places.get(i - 1), places.get(i)))) continue;
			ClimbingBody body = new ClimbingBody(grid, from.x() + 0.5, grid.floor(from), from.z() + 0.5);
			Follower follower = Follower.of(grid, from, from, route.steps(), false);
			String way = "seed " + seed + " along " + places;
			assertEquals(Walker.State.ARRIVED, body.follow(follower), way + ", now at " + body.motion());
			assertFalse(Fall.hurts(body.deepest(), Body.MAX_DROP), way);
			assertTrue(body.ticks() < follower.maxTicks(), way);
			climbed++;
		}
		assertTrue(climbed > 2_000, "only " + climbed);
	}

	/** Walls of any height with ladders on them, vines and scaffolding that begin anywhere, with gaps, and half slabs in between. */
	private static TestGrid jumble(Random random) {
		TestGrid grid = TestGrid.flat(-3, 3, 0);
		for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (random.nextInt(3) == 0) grid.column(x, 1, z, random.nextInt(7));
		for (int n = 0; n < 6; n++) {
			Pos at = new Pos(random.nextInt(7) - 3, 1 + random.nextInt(3), random.nextInt(7) - 3);
			Pos wall = SIDES.get(random.nextInt(4));
			Cell climbed = List.of(Cell.climbable(wall.x(), wall.z()), Cell.climbable(0, 0), Cell.SCAFFOLDING).get(random.nextInt(3));
			for (int high = 2 + random.nextInt(6); high > 0; high--, at = at.up(1)) {
				boolean holds = climbed.isWide() || grid.cell(at.x() + wall.x(), at.y(), at.z() + wall.z()).equals(Cell.SOLID);
				if (holds && !grid.cell(at).equals(Cell.SOLID) && random.nextInt(12) > 0) grid.set(at.x(), at.y(), at.z(), climbed);
			}
		}
		for (int n = 0; n < 2; n++) grid.set(random.nextInt(7) - 3, 1 + random.nextInt(6), random.nextInt(7) - 3, Cell.floor(0.5));
		return grid;
	}

	private static Pos anyPlace(TestGrid grid, Random random) {
		return Stream.generate(() -> new Pos(random.nextInt(7) - 3, 1 + random.nextInt(8), random.nextInt(7) - 3)).filter(grid::standable).findFirst().orElseThrow();
	}

	/** A wall, or something as high to hang on, with a floor on top of it that has a hole for whoever climbs. */
	private static TestGrid tower(Pos wall, Cell climbed, int high) {
		TestGrid grid = TestGrid.flat(-3, 3, 0);
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) if (x * wall.x() + z * wall.z() >= 0 && (x != 0 || z != 0)) grid.set(x, high, z, Cell.SOLID);
		}
		grid.column(wall.x(), 1, wall.z(), high);
		for (int y = 1; y <= high; y++) grid.set(0, y, 0, climbed);
		return grid;
	}

	private static void go(TestGrid grid, Pos from, Pos to) {
		go(grid, to, from.x() + 0.5, grid.floor(from), from.z() + 0.5);
	}

	private static void go(TestGrid grid, Pos to, double x, double y, double z) {
		ClimbingBody body = new ClimbingBody(grid, x, y, z);
		Pos feet = body.motion().feet();
		String way = "from " + x + ", " + y + ", " + z + " to " + to + " on " + grid.cell(0, HIGH - 1, 0);
		PathFinder.Result route = PathFinder.find(grid, feet, Goal.at(to));
		assertTrue(route.found(), way);
		Follower follower = Follower.of(grid, feet, feet, route.steps(), false);
		assertEquals(Walker.State.ARRIVED, body.follow(follower), way + " along " + route.steps() + ", now at " + body.motion());
		assertEquals(to, body.motion().feet(), way);
		assertFalse(Fall.hurts(body.deepest(), Body.MAX_DROP), way);
		assertTrue(body.ticks() < follower.maxTicks(), way);
	}
}
