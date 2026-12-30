package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A way that leads 9 blocks to the east, and from there 3 to the south. */
class GuideTest {
	private static final Guide GUIDE = new Guide(Stream.concat(IntStream.rangeClosed(1, 9).mapToObj(x -> new Pos(x, 1, 0)),
		IntStream.rangeClosed(1, 3).mapToObj(z -> new Pos(9, 1, z))).toList(), 6);

	@Test
	void leadsAsFarAheadAsItIsClear() {
		assertNext(new Pos(7, 1, 0), flat(), 0.5, 0.5);
		assertNext(new Pos(9, 1, 2), flat(), 5.5, 0.5);
		assertNext(GUIDE.end(), flat(), 9.5, 2.5);
		assertNext(GUIDE.end(), flat(), 9.5, 3.5);
	}

	@Test
	void doesNotCutACornerThatIsInTheWay() {
		assertNext(new Pos(9, 1, 0), flat().column(8, 1, 1, 2), 7.5, 0.5);
	}

	@Test
	void leadsThroughADoorwayStepByStep() {
		TestGrid door = flat().door(5, 1, 0, 0, 1);
		assertNext(new Pos(4, 1, 0), door, 0.5, 0.5);
		assertNext(new Pos(5, 1, 0), door, 4.5, 0.5);
		assertNext(new Pos(6, 1, 0), door, 5.5, 0.5);
		assertNext(GUIDE.end(), door, 6.5, 0.5);
	}

	/** After a push, the next place counts even when something is in between: the player has to get back somehow. */
	@Test
	void leadsToTheNextPlaceInAnyCase() {
		TestGrid wall = flat();
		for (int x = -8; x <= 12; x++) wall.column(x, 1, 1, 2);
		assertNext(new Pos(3, 1, 0), wall, 2.5, 2.5);
	}

	/** The way goes down 3 blocks behind (2, 1), too far from the block beside it. */
	@Test
	void leadsBackOntoTheWayFromWhereTheNextPlaceIsTooFarDown() {
		TestGrid steps = TestGrid.flat(-8, 2, 0).column(2, 1, 1, 1);
		for (int x = 3; x <= 9; x++) for (int z = -8; z <= 8; z++) steps.column(x, z, -3, -3);
		Guide down = new Guide(List.of(new Pos(1, 1, 0), new Pos(2, 1, 0), new Pos(3, -2, 0)), 6);
		assertEquals(new Pos(2, 1, 0), down.next(new Ground(steps), new Pos(2, 2, 1), 2.6, 1.4));
		assertEquals(new Pos(3, -2, 0), down.next(new Ground(steps), new Pos(2, 1, 0), 2.6, 0.5));
	}

	@Test
	void doesNotLookAheadFromHighAboveTheGround() {
		assertEquals(new Pos(2, 1, 0), GUIDE.next(new Ground(flat()), new Pos(0, 9, 0), 0.5, 0.5));
	}

	@Test
	void aWayOfOnePlaceLeadsThere() {
		assertEquals(new Pos(1, 1, 0), new Guide(List.of(new Pos(1, 1, 0)), 6).next(new Ground(flat()), new Pos(0, 1, 0), 0.5, 0.5));
	}

	@Test
	void looksSoManyStepsAheadOfWhereThePlayerIs() {
		List<Pos> steps = IntStream.range(0, 9).mapToObj(x -> new Pos(x, 1, 0)).toList();
		assertEquals(5, Guide.ahead(steps, -1, 6, _ -> true), "before the first step");
		assertEquals(8, Guide.ahead(steps, 4, 6, _ -> true), "no farther than the last");
		assertEquals(4, Guide.ahead(steps, 1, 6, to -> to.x() <= 4), "the farthest one that is straight");
		assertEquals(2, Guide.ahead(steps, 1, 6, _ -> false), "the next one in any case");
	}

	private static TestGrid flat() {
		return TestGrid.flat(-8, 12, 0);
	}

	private static void assertNext(Pos expected, Grid grid, double x, double z) {
		assertEquals(expected, GUIDE.next(new Ground(grid), new Pos((int) Math.floor(x), 1, (int) Math.floor(z)), x, z));
	}
}
