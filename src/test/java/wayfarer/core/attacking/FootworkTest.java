package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.attacking.FightOdds.Strikes;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Me;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.attacking.Weapon.Charge;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Guide;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride;
import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Fights.BLOCKED_ZOMBIE;
import static wayfarer.core.attacking.Fights.CHARGED;
import static wayfarer.core.attacking.Fights.FEET;
import static wayfarer.core.attacking.Fights.FLAT;
import static wayfarer.core.attacking.Fights.ZOMBIE;
import static wayfarer.core.attacking.Fights.ZOMBIE_ON_STAIRS;
import static wayfarer.core.attacking.Fights.foe;
import static wayfarer.core.attacking.Fights.melee;
import static wayfarer.core.attacking.Fights.worth;
import static wayfarer.core.attacking.Fights.zombie;

/** The player stands in the middle of the block at 0 0 on a floor at height 0, and looks south, unless it says otherwise. */
class FootworkTest {
	/** One block deep, so that the player cannot step anywhere. */
	private static final Ground PIT = new Ground((x, y, z) -> y == 0 || x != 0 || z != 0 ? Cell.SOLID : Cell.OPEN);
	/** How long a mob is quiet that strikes once in 20 ticks, when the player sees its blow. */
	private static final int JUST_STRUCK = Patience.ROUND - 2;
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

	/** Straight on, and to a side after each step, where so many steps ahead are nearest. */
	@Test
	void sprintsAllAlongARoute() {
		assertSprintsAlong(IntStream.rangeClosed(1, 80).mapToObj(i -> new Pos(0, 1, i)).toList());
		assertSprintsAlong(IntStream.rangeClosed(1, 80).mapToObj(i -> new Pos(i / 2, 1, (i + 1) / 2)).toList());
	}

	/** Tick by tick, as somebody who gets away from a fight. */
	private static void assertSprintsAlong(List<Pos> steps) {
		Guide guide = new Guide(steps, Footwork.AHEAD);
		Motion m = standing();
		for (int t = 0; t < 100; t++) {
			Pos place = new Pos((int) Math.floor(m.x()), 1, (int) Math.floor(m.z()));
			Pos next = guide.next(FLAT, place, m.x(), m.z());
			Goal goal = new Goal(next.x() + 0.5, next.z() + 0.5, Body.HALF_WIDTH);
			Step step = Footwork.best(FLAT, place, m, 0, true, Fights.around(List.of(), List.of(), List.of(), goal, true, Footwork.UNGUARDED)).step();
			assertTrue(step.sprints(), "in tick " + t + " at " + m);
			At at = Stride.of(FLAT, place, m, step.keys(), step.yaw(), true, 1).path().getFirst();
			m = new Motion(at.x(), 1, at.z(), (at.x() - m.x()) * keep(), 0, (at.z() - m.z()) * keep(), true, false, push(), keep());
		}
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

	/** From the edge they hardly reach the zombie, which is 3 blocks deeper, but they do on the way down. Behind it is a deep drop. */
	@Test
	void getsDownToWhatTheyReachOnlyFromBelow() {
		Ground ledge = new Ground((_, y, z) -> y == 0 && z <= 0 || y == -3 && z > 0 && z <= 6 ? Cell.SOLID : Cell.OPEN);
		Melee below = new Melee(new At(0.5, 3.5), 0.3, 1.43, higher -> higher > -1 ? 0.7 : 3, higher -> higher < -1, 0, 0, Melee.NOT_SENT, false, 3, ZOMBIE.standing(), Melee.Sight.CLEAR);
		Around around = new Around(List.of(below), List.of(), List.of(), new Goal(0.5, 3.5, 0.75), false, Fights.me(Footwork.UNGUARDED), Patience.ANY_TIME);
		Choice choice = choose(ledge, around);
		assertTrue(leads(choice.step()).z() > 0, "but was " + choice);
		assertFalse(choice.could(), "they still have to go to the edge, which holds them up until all of them is over the drop");
		Motion atTheEdge = new Motion(0.5, 1, 1.25, 0, 0, 0, true, false, push(), keep());
		assertTrue(Footwork.best(ledge, FEET, atTheEdge, 0, true, around).could());
	}

	/**
	 * It is 3 blocks deeper, on a ledge as wide as one block, and throws whoever it strikes anywhere. However long they have waited, they do not take a way to it
	 * on which that would be their end.
	 */
	@Test
	void doesNotGetDownToWhereABlowThrowsThemIntoTheDeep() {
		Ground ledge = new Ground((x, y, z) -> y == 0 && z <= 0 || y == -3 && x == 0 && z > 0 && z <= 2 ? Cell.SOLID : Cell.OPEN);
		Around around = hurlerBelow();
		Choice choice = choose(ledge, around);
		assertEquals(0, choice.outlook().dies(), "but was " + choice);
		Outlook down = Footwork.outlook(ledge, FEET, standing(), new Step(Keys.FORWARD, 0, false, false), around);
		assertTrue(down.dies() > 0, "but was " + down);
	}

	/** The same with ground 5 blocks below the ledge, where a fall costs some health, but does not kill them. */
	@Test
	void getsDownToWhereABlowThrowsThemOnlyALittleDeeper() {
		Ground ledge = new Ground((x, y, z) -> y == 0 && z <= 0 || y == -3 && x == 0 && z > 0 && z <= 2 || y == -8 ? Cell.SOLID : Cell.OPEN);
		Choice choice = choose(ledge, hurlerBelow());
		assertEquals(0, choice.outlook().far(), "but was " + choice);
		assertTrue(choice.outlook().dies() < 0.01, "but was " + choice);
	}

	/**
	 * A zombie that nothing pushes away strikes them against a wall, and they have nothing to hit it with. The only way out is down. A blow costs 3 health, and a fall
	 * what is more than 3 blocks.
	 */
	@Test
	void ratherGoesDownADropThanBeStruckWhenThatCostsLess() {
		assertGoesDown(true, 4, Cell.SOLID, 20, "the blow costs more");
		assertGoesDown(false, 8, Cell.SOLID, 20, "the fall costs more");
		assertGoesDown(false, 4, Cell.HARMFUL, 20, "it is lava");
		assertGoesDown(true, 5, Cell.SOLID, 3, "the blow would kill them");
	}

	private static void assertGoesDown(boolean goes, int blocks, Cell floor, double health, String why) {
		Ground corner = Ground.withDrops((x, y, z) -> x < 0 || x == 0 && (z < 0 || y == 0) ? Cell.SOLID : x > 0 && y == -blocks ? floor : Cell.OPEN);
		Melee zombie = new Melee(new At(0.5, 1.7), 0.3, 1.43, _ -> 0, higher -> higher > -2, 0, JUST_STRUCK, Melee.NOT_SENT, false, 0, ZOMBIE_ON_STAIRS.standing(), Melee.Sight.CLEAR);
		Me me = new Me(Footwork.UNGUARDED, 0, CHARGED, health, Hurt.NOT);
		Choice choice = choose(corner, new Around(List.of(zombie), List.of(), List.of(), null, false, me, Patience.ANY_TIME));
		assertEquals(goes, choice.down(), blocks + " blocks, " + why + ": " + choice);
	}

	/** It throws whoever it strikes anywhere, and they have waited long enough. */
	private static Around hurlerBelow() {
		Foe hurler = new Foe(8, 0, 0.6, true, 0, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 3, 20, false, Hurl.ANYWHERE));
		Melee below = new Melee(new At(0.5, 1.9), 0.7, 1.83, higher -> higher > -1 ? 0 : 3, higher -> higher < -1.6, 0, 0, Melee.NOT_SENT, false, 3, hurler, Melee.Sight.CLEAR);
		return new Around(List.of(below), List.of(), List.of(), new Goal(0.5, 1.5, 0.2), false, Fights.me(Footwork.UNGUARDED), 0);
	}

	/** The zombie stands where they want to be, and they do not reach it before it reaches them. */
	@Test
	void whoHasWaitedLongEnoughGoesTheShortestWay() {
		Melee inTheWay = new Melee(new At(0.5, 3.5), 0.3, 1.43, _ -> 1, _ -> true, 0, 0, Melee.NOT_SENT, false, 3, ZOMBIE.standing(), Melee.Sight.CLEAR);
		Goal goal = new Goal(0.5, 3.5, 1);
		assertTrue(choose(FLAT, new Around(List.of(inTheWay), List.of(), List.of(), goal, false, Fights.me(Footwork.UNGUARDED), Patience.ANY_TIME)).outlook().far() > 0);
		Choice choice = choose(FLAT, new Around(List.of(inTheWay), List.of(), List.of(), goal, false, Fights.me(Footwork.UNGUARDED), 0));
		assertEquals(0, choice.outlook().late(), "but was " + choice);
		assertTrue(leads(choice.step()).z() > 0.9, "but was " + choice);
	}

	/** The floor on which they stand is between them and the zombie, so the hit that seems to be next never comes. They have to go around. */
	@Test
	void whoHasWaitedLongEnoughDoesNotWaitForAHitToGoOnAfterIt() {
		Melee hidden = new Melee(new At(0.5, 0), 0.3, 1.43, _ -> 1, _ -> false, 0, 0, Melee.NOT_SENT, false, 3, ZOMBIE.standing(), Melee.Sight.CLEAR);
		Around around = new Around(List.of(hidden), List.of(), List.of(), new Goal(0.5, 2.5, 0.2), false, Fights.me(Footwork.UNGUARDED), 0);
		for (int yaw = 0; yaw < 360; yaw += 5) {
			Choice choice = Footwork.best(FLAT, FEET, standing(), yaw, true, around);
			assertTrue(leads(choice.step()).z() > 0.5, "looks to " + yaw + " but was " + choice);
		}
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

	/**
	 * On a strip of ground 7 blocks wide, with a drop on both sides. The hoglin gets back to them before the next hit wherever they go on in the same way,
	 * so they have to step back after the hit. Whoever does not think of that goes back before it, until there is no ground left.
	 */
	@Test
	void waitsForWhatIsHardlyPushedBecauseTheyCanStepBackAfterTheHit() {
		Ground strip = new Ground((x, y, _) -> y == 0 && Math.abs(x) <= 3 ? Cell.SOLID : Cell.OPEN);
		for (double far = 5; far <= 6; far += 0.25) {
			Choice choice = choose(strip, around(melee(new At(0.5, 0.5 + far), 0.7, 1.83, 3, 0, 0, HOGLIN)));
			assertTrue(leads(choice.step()).z() >= -1e-9, "at " + far + " but was " + choice);
			assertEquals(0, choice.outlook().loss(), 1e-9, "at " + far);
			assertTrue(choice.outlook().landing() < Hits.NEVER, "at " + far);
		}
	}

	/** An angry enderman, below a ceiling. */
	@Test
	void waitsBehindTheShieldForWhatIsTooFastToGetAwayFrom() {
		Foe enderman = foe(11, 7, 0.45, 0, true, 0, Attack.HITS, true);
		Melee near = melee(new At(0.5, 0.5 + 2), 0.3, 1.43, 3, 8, 0, enderman);
		assertTrue(best(Fights.around(List.of(near), List.of(), List.of(), null, false, 0)).stands());
	}

	/** The drop is 6 blocks behind them. The same mob would not throw them that far if it did it as a hoglin does. */
	@Test
	void doesNotStandBehindTheShieldWhereARavagerThrowsThemOverADrop() {
		for (int quiet : new int[] {0, 10}) {
			assertTrue(beforeADrop(Hurl.ANYWHERE, quiet).stands(), "at " + quiet);
			assertFalse(beforeADrop(Hurl.FAR, quiet).stands(), "at " + quiet);
		}
	}

	private static Step beforeADrop(Hurl hurl, int quiet) {
		Ground edge = new Ground((_, y, z) -> y == 0 && z >= -6 ? Cell.SOLID : Cell.OPEN);
		Foe ravager = new Foe(20, 0.35, 0.75, true, 2, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 12, 20, true, hurl));
		Melee mob = worth(FightOdds.worth(List.of(ravager))[0], melee(new At(0.5, 0.5 + 3), 0.975, 2.1, 3, 0, quiet, ravager));
		return choose(edge, Fights.around(List.of(mob), List.of(), List.of(), null, false, 0)).step();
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

	/** The shield is down for a while after a hit, so the best moment is right after a blow, which is seen a tick late. */
	@Test
	void behindTheShieldHitsRightAfterABlow() {
		assertEquals(0, onStairs(Patience.ANY_TIME, JUST_STRUCK, 0, 20).hit());
		assertEquals(Choice.NOBODY, onStairs(Patience.ANY_TIME, JUST_STRUCK, 1, 20).hit(), "the last hit has not been answered");
		for (int quiet = 0; quiet < JUST_STRUCK; quiet++) assertEquals(Choice.NOBODY, onStairs(Patience.ANY_TIME, quiet, 0, 20).hit(), "at " + quiet);
	}

	/** With a bare hand, right after a hit, at the end of a corridor. Behind the mob they would be safe, but they do not get there. */
	@Test
	void doesNotTryToRunThroughAMob() {
		Melee mob = worth(FightOdds.worth(List.of(ZOMBIE_ON_STAIRS))[0], zombie(0.5, 0.5 + 0.7, 10, 16, ZOMBIE_ON_STAIRS));
		Me me = new Me(5, 0, new Charge(4, 2), 20, Hurt.NOT);
		Ground corridor = new Ground((x, y, z) -> y == 0 || x != 0 || z < 0 ? Cell.SOLID : Cell.OPEN);
		assertTrue(choose(corridor, new Around(List.of(mob), List.of(), List.of(), null, false, me, Patience.ANY_TIME)).step().stands());
	}

	/** It may strike again before its time, but so seldom that to wait for something better would be to wait forever. */
	@Test
	void takesThatMomentAlsoWithLittleHealth() {
		assertEquals(0, onStairs(Patience.ANY_TIME, JUST_STRUCK, 0, 3).hit());
	}

	/** Tick by tick, as in the game: the player sees a blow a tick after it, and the server hears of what they do in the next one. */
	@Test
	void aWholeFightBehindTheShieldCostsNothing() {
		int raised = -Footwork.OPEN;
		int hit = -Patience.ROUND;
		int blow = -Patience.ROUND;
		int hits = 0;
		for (int t = 0; t < 7 * Patience.ROUND; t++) {
			int since = t - hit;
			int recovering = since < 2 ? 0 : Math.max(0, 2 + Weapon.RECOVERY - since);
			Melee mob = new Melee(new At(0.5, 1.5), 0.3, 1.43, _ -> 3, _ -> true, recovering, Math.max(0, blow + 1 + JUST_STRUCK - t), since < 2 ? 2 - since : Melee.NOT_SENT,
				since >= 2 && recovering == 0, FightOdds.worth(List.of(ZOMBIE_ON_STAIRS))[0], ZOMBIE_ON_STAIRS, Melee.Sight.CLEAR);
			Me me = new Me(Math.max(0, Footwork.OPEN - (t - raised)), since < 2 ? 1 : 0, new Charge(1.6, since), 20, Hurt.NOT);
			Choice choice = choose(PIT, new Around(List.of(mob), List.of(), List.of(), null, false, me, Patience.ANY_TIME));
			assertTrue(choice.step().stands());
			if (choice.hit() == 0) {
				hits++;
				hit = t;
				raised = t;
			}
			if (t % Patience.ROUND == 5) {
				blow = t;
				assertTrue(t - raised > 5, "the shield is not up at " + t);
			}
		}
		assertEquals(7, hits, "one in each round");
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
		assertEquals(0, onStairs(0, 0, 0, 20).hit());
		assertEquals(Choice.NOBODY, onStairs(Patience.ROUND, 0, 0, 20).hit(), "a better moment comes in time");
	}

	/** As a vindicator with a wall behind it, whose next blow would kill the player. */
	@Test
	void hitsRatherThanFleesWhatTheHitKills() {
		assertEquals(0, vindicator(1).hit());
		assertEquals(Choice.NOBODY, vindicator(2).hit());
	}

	/** Behind the shield, with a wall behind the mob, so that a hit does not push it away. */
	@Test
	void hitsACalmMobAtOnce() {
		Melee calm = zombie(0.5, 0.5 + 2.5, 0, Melee.CALM, ZOMBIE_ON_STAIRS.standing());
		assertEquals(0, choose(FLAT, Fights.around(List.of(calm), List.of(), List.of(), null, false, 0)).hit());
	}

	/** As in water or on a ladder. */
	@Test
	void staysWhereThereIsNoGroundToGoOn() {
		Ground nowhere = new Ground((_, _, _) -> Cell.AVOID);
		assertEquals(Step.NONE, choose(nowhere, around(southern(1.9, 10))).step());
		assertEquals(0, choose(nowhere, around(southern(1.9, 0))).hit());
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

	@Test
	void foreseesWhatComesOfGoingOn() {
		Around arrow = around(List.of(), List.of(), List.of(Shot.flying(0.5, 10.5, 0, -1.6, 9, 4)));
		assertTrue(Footwork.outlook(FLAT, FEET, standing(), Step.NONE, arrow).loss() > 0);
		assertEquals(0, Footwork.outlook(FLAT, FEET, standing(), best(arrow), arrow).loss(), 0.01);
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
	void isUnderFireOfWhatIsShotNowOrExplodesButNotOfBlows() {
		assertFalse(around(List.of(zombie(0.5, 2.5, 5, 0, HOGLIN)), List.of(), List.of()).isUnderFire());
		assertTrue(around(List.of(), List.of(), List.of(Shot.coming(0.5, 10.5, Footwork.RUN_UP, 0, 0, 4))).isUnderFire());
		assertFalse(around(List.of(), List.of(), List.of(Shot.coming(0.5, 10.5, Footwork.RUN_UP + 1, 0, 0, 4))).isUnderFire());
		assertTrue(swelling(3, Footwork.UNGUARDED).isUnderFire());
	}

	@Test
	void aStepLeadsToWhatIsAheadOfItAndNotToTheSide() {
		Step south = new Step(Keys.FORWARD, 0, false, false);
		assertTrue(south.leadsTo(0, 3));
		assertTrue(south.leadsTo(2, 2), "half to the side");
		assertFalse(south.leadsTo(3, 0), "to the side");
		assertFalse(south.leadsTo(0, -3));
		assertTrue(new Step(Keys.BACK, 180, false, false).leadsTo(0, 3), "backward, looking away");
		assertFalse(Step.NONE.leadsTo(0, 3));
	}

	@Test
	void getsAwayFromACreeperThatSwells() {
		assertTrue(leads(best(swelling(3, Footwork.UNGUARDED))).z() < 0);
		assertTrue(leads(best(swelling(3, 0))).z() < 0, "also behind the shield, because it takes the blocks with it");
		Around far = swelling(8, Footwork.UNGUARDED);
		assertEquals(best(around(far.mobs(), List.of(), List.of())), best(far), "it stops by itself");
	}

	/** It explodes in 20 ticks. */
	private static Around swelling(double z, int guard) {
		Melee creeper = zombie(0.5, 0.5 + z, 5, 0, foe(4, 8, 0, 0, true, 2, Attack.EXPLODES, guard == 0));
		return Fights.around(List.of(creeper), List.of(new Blast(0, 20, far -> FightOdds.blast(3, far))), List.of(), null, false, guard);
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

	/** Behind the shield, with a zombie beside them that nothing pushes away. */
	private static Choice onStairs(int within, int quiet, int ready, double health) {
		Melee mob = worth(FightOdds.worth(List.of(ZOMBIE_ON_STAIRS))[0], zombie(0.5, 0.5 + 1, 0, quiet, ZOMBIE_ON_STAIRS));
		return choose(PIT, new Around(List.of(mob), List.of(), List.of(), null, false, new Me(0, ready, CHARGED, health, Hurt.NOT), within));
	}

	private static Choice vindicator(int hits) {
		Foe foe = foe(hits, 13, 0.35, 0, false, 2, Attack.HITS, false);
		Melee mob = worth(FightOdds.worth(List.of(foe))[0], zombie(0.5, 0.5 + 1.9, 0, 4, foe));
		return choose(FLAT, new Around(List.of(mob), List.of(), List.of(), null, false, new Me(Footwork.UNGUARDED, 0, CHARGED, 10, Hurt.NOT), Patience.ANY_TIME));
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
