package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Me;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Stride.At;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Fights.BLOCKED_ZOMBIE;
import static wayfarer.core.attacking.Fights.CHARGED;
import static wayfarer.core.attacking.Fights.FEET;
import static wayfarer.core.attacking.Fights.FLAT;
import static wayfarer.core.attacking.Fights.ZOMBIE;
import static wayfarer.core.attacking.Fights.foe;
import static wayfarer.core.attacking.Fights.melee;
import static wayfarer.core.attacking.Fights.worth;
import static wayfarer.core.attacking.Fights.zombie;

/** The player stands in the middle of the block at 0 0 on a floor at height 0, and looks south, unless it says otherwise. */
class FootworkTest {
	/** One block deep, so that the player cannot step anywhere. */
	private static final Ground PIT = new Ground((x, y, z) -> y == 0 || x != 0 || z != 0 ? Cell.SOLID : Cell.OPEN);
	/** Vanilla: half its width is 0.7, and its speed 0.3. It feels only 0.4 of a push. */
	private static final Foe HOGLIN = foe(11, 6, 0.3, 0.6, true, 2, Attack.HITS, false);

	@Test
	void standsWhenNothingIsToBeDone() {
		assertEquals(Step.NONE, best(around(List.of(), List.of(), List.of())));
		assertTrue(Step.NONE.stands());
	}

	@Test
	void sprintsToWhereThePlayerWantsToBe() {
		assertEquals(new Step(Keys.FORWARD, 0, true, false), best(to(0.5, 9.5, 0)));
		assertEquals(Step.NONE, best(to(0.5, 3.5, 3)), "it is near enough");
	}

	/** They can stop there, although a whole second would take them past it. */
	@Test
	void takesASmallStepToAPlaceNearby() {
		assertEquals(new Step(Keys.FORWARD, 0, false, false), best(to(0.5, 1.5, 0.3)));
		assertEquals(Step.NONE, best(to(0.5, 0.7, 0.3)));
	}

	@Test
	void walksWhenThePlayerMayNotSprint() {
		assertEquals(new Step(Keys.FORWARD, 0, false, false), Footwork.best(FLAT, FEET, standing(), 0, false, to(0.5, 9.5, 0)).step());
		assertEquals(new Step(Keys.BACK, 0, false, false), Footwork.best(FLAT, FEET, standing(), 0, false, to(0.5, -8.5, 0)).step());
	}

	@Test
	void turnsAroundToSprint() {
		assertEquals(new Step(Keys.FORWARD, 180, true, false), best(to(0.5, -8.5, 0)));
	}

	@Test
	void jumpsOntoAStep() {
		Ground step = new Ground((_, y, z) -> y == 0 || y == 1 && z > 0 ? Cell.SOLID : Cell.OPEN);
		assertTrue(Footwork.best(step, FEET, standing(), 0, true, to(0.5, 9.5, 0)).step().jumps());
	}

	@Test
	void waitsForWhatIsPushedFarEnoughAway() {
		assertEquals(Step.NONE, best(around(southern(1.9, 10))));
	}

	/** A hoglin is hardly pushed away, and faster than a zombie. */
	@Test
	void goesBackFromWhatIsHardlyPushed() {
		Melee hoglin = melee(new At(0.5, 0.5 + 3), 0.7, 1.83, 3, 10, 0, HOGLIN);
		assertTrue(leads(best(around(hoglin))).z() < 0);
	}

	/** An angry enderman, below a ceiling. */
	@Test
	void waitsBehindTheShieldForWhatIsTooFastToGetAwayFrom() {
		Foe enderman = foe(11, 7, 0.45, 0, true, 0, Attack.HITS, true);
		Melee near = melee(new At(0.5, 0.5 + 2), 0.3, 1.43, 3, 8, 0, enderman);
		assertTrue(best(Fights.around(List.of(near), List.of(), List.of(), null, false, 0)).stands());
	}

	@Test
	void hitsWhatIsInReachAtOnce() {
		Choice now = choose(FLAT, around(southern(2.5, 0)));
		assertEquals(0, now.hit());
		assertTrue(now.could());
		Choice far = choose(FLAT, around(southern(9, 0)));
		assertEquals(Choice.NOBODY, far.hit());
		assertFalse(far.could());
	}

	/** The shield is down for a while after a hit, so the best moment is right after a blow. */
	@Test
	void behindTheShieldHitsBetweenTheBlows() {
		assertEquals(Choice.NOBODY, inThePit(false, 0, 0).hit());
		assertEquals(0, inThePit(false, 15, 0).hit());
		assertEquals(Choice.NOBODY, inThePit(false, 15, 3).hit(), "the last hit has not been answered");
	}

	@Test
	void aShieldStopsNothingUntilItIsUp() {
		Around up = Fights.around(List.of(zombie(0.5, 0.5 + 1, 0, 0, BLOCKED_ZOMBIE)), List.of(), List.of(), null, false, 0);
		Around rising = Fights.around(List.of(zombie(0.5, 0.5 + 1, 0, 0, BLOCKED_ZOMBIE)), List.of(), List.of(), null, false, 5);
		assertEquals(0, choose(PIT, up).outlook().loss(), 1e-9);
		assertEquals(3, choose(PIT, rising).outlook().loss(), 1e-9);
	}

	/** Without that they would stand there as long as the mob does. */
	@Test
	void whoHasWaitedLongEnoughHitsAnyway() {
		assertEquals(0, inThePit(true, 0, 0).hit());
	}

	@Test
	void whoLeavesDoesNotStandBehindTheShieldToHit() {
		Melee mob = zombie(0.5, 0.5 + 1, 0, 15, BLOCKED_ZOMBIE);
		Step step = best(Fights.around(List.of(mob), List.of(), List.of(), new Goal(0.5, -8.5, 1), true, 0));
		assertTrue(leads(step).z() < 0, "but was " + step);
	}

	@Test
	void looksAtTheArrowBehindTheShield() {
		Shot fromTheWest = Shot.coming(-7.5, 0.5, 3, 0, 0.1, 4);
		Step step = Footwork.best(PIT, FEET, standing(), 0, true, Fights.around(List.of(), List.of(), List.of(fromTheWest), null, false, 0)).step();
		assertEquals(90, step.yaw(), 1e-9);
	}

	@Test
	void goesToAMobToHitItSooner() {
		Step step = best(around(southern(5, 0)));
		assertTrue(leads(step).z() > 0, "but was " + step);
	}

	@Test
	void goesOutOfTheWayOfAnArrow() {
		assertNotEquals(0, leads(best(around(List.of(), List.of(), List.of(Shot.flying(0.5, 10.5, 0, -1.6, 9, 4))))).x(), 0.1);
	}

	/** To begin with it earlier only takes the player out of their way, but a shield needs its time. */
	@Test
	void anArcherMattersWhenItIsAboutToShoot() {
		assertEquals(1, due(Footwork.RUN_UP, Footwork.UNGUARDED));
		assertEquals(0, due(Footwork.RUN_UP + 1, Footwork.UNGUARDED));
		assertEquals(1, due(Footwork.OPEN, 0));
		assertEquals(0, due(Footwork.OPEN + 1, 0));
	}

	@Test
	void getsAwayFromACreeperThatSwells() {
		assertTrue(leads(best(around(List.of(), List.of(new Blast(0.5, 3.5, 20, 20)), List.of()))).z() < 0);
		assertEquals(Step.NONE, best(around(List.of(), List.of(new Blast(0.5, 8.5, 20, 20)), List.of())), "it stops by itself");
	}

	@Test
	void ratherTakesABlowThanFallsIntoADrop() {
		Ground block = new Ground((x, y, z) -> y == 0 && x == 0 && z == 0 ? Cell.SOLID : Cell.OPEN);
		Step step = Footwork.best(block, FEET, new Motion(0.5, 1, 0.31, 0, 0, 0, true, false, push(), keep()), 0, true, around(southern(1.5, 10))).step();
		assertFalse(leads(step).z() < 0, "but was " + step);
	}

	@Test
	void aHitAfterASprintPushesAwayOnlyWhatThePlayerHasLookedAt() {
		assertTrue(Footwork.pushesAway(true, 0));
		assertFalse(Footwork.pushesAway(true, 180));
		assertTrue(Footwork.pushesAway(false, 180), "without a sprint it does not matter");
	}

	private static int due(int in, int guard) {
		return Fights.around(List.of(), List.of(), List.of(Shot.coming(0.5, 8.5, in, 0, 0.1, 4)), null, false, guard).dueShots().size();
	}

	private static Step best(Around around) {
		return choose(FLAT, around).step();
	}

	private static Choice choose(Ground ground, Around around) {
		return Footwork.best(ground, FEET, standing(), 0, true, around);
	}

	/** Behind the shield, with a zombie beside them that has just struck. */
	private static Choice inThePit(boolean presses, int quiet, int ready) {
		Melee mob = worth(1, zombie(0.5, 0.5 + 1, 0, quiet, BLOCKED_ZOMBIE));
		return choose(PIT, new Around(List.of(mob), List.of(), List.of(), null, false, new Me(0, ready, CHARGED, 20, Hurt.NOT), presses));
	}

	private static Around around(Melee mob) {
		return around(List.of(mob), List.of(), List.of());
	}

	private static Around around(List<Melee> mobs, List<Blast> blasts, List<Shot> shots) {
		return Fights.around(mobs, blasts, shots, null, false, Footwork.UNGUARDED);
	}

	private static Around to(double x, double z, double within) {
		return Fights.around(List.of(), List.of(), List.of(), new Goal(x, z, within), false, Footwork.UNGUARDED);
	}

	/** To the south of the player. */
	private static Melee southern(double z, int recovering) {
		return zombie(0.5, 0.5 + z, recovering, 0, ZOMBIE);
	}

	/** Which way the step leads, one block long. */
	private static At leads(Step step) {
		double way = Math.toRadians(step.yaw() - Math.toDegrees(Math.atan2(step.keys().left(), step.keys().ahead())));
		return step.stands() ? new At(0, 0) : new At(-Math.sin(way), Math.cos(way));
	}

	private static Motion standing() {
		return new Motion(0.5, 1, 0.5, 0, 0, 0, true, false, push(), keep());
	}

	private static double push() {
		return Body.push(true, 0.1, 0.6);
	}

	private static double keep() {
		return Body.keep(true, 0.6);
	}
}
