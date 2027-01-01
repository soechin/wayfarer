package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.PathFinder.Target;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefugeTest {
	private static final Pos MOB = new Pos(0, 64, 0);
	/** How high it is. */
	private static final double ZOMBIE = 1.95;
	private static final Pos OTHER = new Pos(10, 64, 0);
	private static final Pos START = new Pos(-3, 64, 0);

	@Test
	void besideAMobThePlayerReachesIt() {
		Target beside = Refuge.beside(MOB, ZOMBIE, _ -> true);
		assertTrue(beside.reachedAt(new Pos(1, 66, 1)));
		assertTrue(beside.reachedAt(new Pos(0, 62, 2)));
		assertFalse(beside.reachedAt(new Pos(1, 64, 2)), "too far");
		assertFalse(beside.reachedAt(new Pos(1, 67, 0)), "too high");
		assertFalse(beside.reachedAt(new Pos(1, 61, 0)), "too low");
		assertFalse(Refuge.beside(MOB, ZOMBIE, p -> p.x() != 1).reachedAt(new Pos(1, 64, 1)), "behind glass");
	}

	/** From eyes 1.62 above the floor, 3 blocks lead to a point 2.23 lower that is 2 blocks to a side. */
	@Test
	void fromAboveThePlayerGetsCloserToALowMob() {
		Target silverfish = Refuge.beside(MOB, 0.3, _ -> true);
		assertTrue(silverfish.reachedAt(new Pos(2, 64, 0)));
		assertFalse(silverfish.reachedAt(new Pos(2, 65, 0)));
		assertTrue(silverfish.reachedAt(new Pos(1, 65, 0)));
		assertFalse(silverfish.reachedAt(new Pos(1, 66, 0)), "they have to get down");
	}

	@Test
	void theWayToAMobIsAtLeastTheStepsUntilItIsInReach() {
		Target beside = Refuge.beside(MOB, ZOMBIE, _ -> true);
		assertEquals(5, beside.distance(new Pos(2, 64, 3)));
		assertEquals(3 * Moves.ticks(0), beside.estimate(new Pos(2, 64, 3)));
		assertEquals(0, beside.estimate(new Pos(1, 70, 0)));
		assertEquals(1, beside.factor(new Pos(1, 64, 0)), "it is there to be near");
	}

	@Test
	void awayIsFarFromAllOfThem() {
		Target away = Refuge.awayFrom(List.of(MOB, OTHER), START, null);
		assertTrue(away.reachedAt(new Pos(-20, 64, 0)));
		assertFalse(away.reachedAt(new Pos(-19, 64, 0)));
		assertFalse(away.reachedAt(new Pos(29, 64, 0)), "near the other one");
		assertEquals(4, away.distance(new Pos(-16, 64, 0)));
	}

	@Test
	void theWayAwayDoesNotLeadPastThem() {
		Target away = Refuge.awayFrom(List.of(MOB, OTHER), START, null);
		assertEquals(5, away.factor(new Pos(11, 64, 0)), "beside a mob");
		assertEquals(5, away.factor(new Pos(20, 64, 0)), "behind it");
		assertEquals(1, away.factor(new Pos(-10, 64, 0)));
	}

	/** Also when it is near, and the player was going to a place far behind it. */
	@Test
	void whoeverGetsAwayTurnsBackFromAMobOnTheirWay() {
		Grid flat = (_, y, _) -> y < 64 ? Cell.SOLID : Cell.OPEN;
		for (int far : new int[]{2, 5, 8}) {
			Pos start = new Pos(-far, 64, 0);
			List<Pos> way = PathFinder.search(flat, start, Refuge.awayFrom(List.of(MOB), start, new Goal(40, null, 0)), 2000).steps();
			assertTrue(way.stream().allMatch(p -> Goal.at(MOB).distance(p) >= Goal.at(MOB).distance(start)), far + " blocks before it, they went along " + way);
		}
	}

	@Test
	void awayIsRatherWhereThePlayerWasGoing() {
		assertEquals(0, Refuge.awayFrom(List.of(MOB), START, null).estimate(OTHER));
		assertEquals(5 * Moves.ticks(0), Refuge.awayFrom(List.of(MOB), START, Goal.at(OTHER)).estimate(MOB));
	}

	@Test
	void hiddenIsWhereNobodySeesThem() {
		Target hidden = Refuge.hidden(MOB::equals);
		assertFalse(hidden.reachedAt(MOB));
		assertTrue(hidden.reachedAt(OTHER));
		assertEquals(0, hidden.distance(MOB));
		assertEquals(0, hidden.estimate(MOB));
	}

	@Test
	void aroundAPlaceThePlayerIsNeitherTooNearNorTooFar() {
		Target around = Refuge.around(MOB, 5, 8, _ -> true, _ -> false);
		assertTrue(around.reachedAt(new Pos(3, 70, 4)));
		assertFalse(around.reachedAt(new Pos(4, 64, 0)));
		assertFalse(around.reachedAt(new Pos(9, 64, 0)));
		assertEquals(Moves.ticks(0), around.estimate(new Pos(9, 64, 0)));
		assertEquals(2, around.distance(new Pos(3, 64, 0)));
	}

	@Test
	void aroundAPlaceNothingHurtsWhereThePlayerStands() {
		Target around = Refuge.around(MOB, 0, 20, new Pos(1, 64, 0)::equals, OTHER::equals);
		assertTrue(around.reachedAt(new Pos(1, 64, 0)));
		assertFalse(around.reachedAt(new Pos(2, 64, 0)), "it does not fit");
		assertFalse(Refuge.around(MOB, 0, 20, _ -> true, OTHER::equals).reachedAt(OTHER));
		assertEquals(5, around.factor(OTHER));
		assertEquals(1, around.factor(MOB));
	}

	/** On a floor of 7 blocks, of which the one in the middle is where they are. */
	@Test
	void safestIsWhereTheLeastHappens() {
		Grid beam = (x, y, z) -> y < 64 && z == 0 && Math.abs(x) <= 3 ? Cell.SOLID : Cell.OPEN;
		Refuge.Safest none = new Refuge.Safest(p -> p.x() <= -2 ? 1 : p.x() == 3 ? Double.POSITIVE_INFINITY : 2);
		assertFalse(PathFinder.search(beam, MOB, none, 2000).found());
		assertEquals(new Pos(-2, 64, 0), none.best(), "the nearer one of the two with the least");
		assertEquals(1, none.least());
		Refuge.Safest one = new Refuge.Safest(p -> p.x() < 2 ? 1 : 0);
		assertEquals(new Pos(2, 64, 0), PathFinder.search(beam, MOB, one, 2000).steps().getLast(), "the next one where nothing happens");
		assertEquals(0, one.distance(OTHER), "nobody knows where it is");
	}

	@Test
	void anyOfSeveralPlacesWillDo() {
		Target oneOf = Refuge.oneOf(Set.of(MOB, OTHER));
		assertTrue(oneOf.reachedAt(OTHER));
		assertFalse(oneOf.reachedAt(new Pos(1, 64, 0)));
		assertEquals(0, oneOf.distance(MOB));
		assertFalse(Refuge.oneOf(Set.of()).reachedAt(MOB));
		Pos nearer = OTHER.offset(1, 0, 0);
		assertEquals(1, oneOf.distance(nearer), "to the nearer one");
		assertEquals(Moves.ticks(0), oneOf.estimate(nearer));
	}
}
