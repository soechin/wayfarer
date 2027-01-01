package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.attacking.FightOdds.Strikes;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Stride.At;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Fights.BLOCKED_ZOMBIE;
import static wayfarer.core.attacking.Fights.FEET;
import static wayfarer.core.attacking.Fights.ZOMBIE;
import static wayfarer.core.attacking.Fights.ZOMBIE_WITH_SPEAR;
import static wayfarer.core.attacking.Fights.foe;
import static wayfarer.core.attacking.Fights.melee;
import static wayfarer.core.attacking.Fights.noFalls;
import static wayfarer.core.attacking.Fights.path;
import static wayfarer.core.attacking.Fights.zombie;

/** A zombie to the south of the player, who stands at 0 0 or walks away from it. It walks 0.114 blocks in a tick, and hits within 1.43. */
class MeleeTest {
	private static final Path STANDING = path(0, 20);
	private static final Path BACK = path(-0.2, 20);

	@Test
	void onlyACreeperOrAnArcherDoesNotHurtByComingClose() {
		assertEquals(3, at(3).damage(0));
		assertEquals(0, kind(3, foe(4, 20, 0.25, 0, true, 2, Attack.EXPLODES, false)).damage(0));
		assertEquals(0, kind(3, foe(4, 4, 0.25, 0, true, 2, Attack.SHOOTS, false)).damage(0));
	}

	@Test
	void theMiddleOfTheWindowIsHalfwayBetweenBothReaches() {
		assertEquals((3 + 0.3 - 1.43) / 2, at(3).halfWindow(), 1e-9);
	}

	/** The server knows where the player was a moment ago as little as they know where the mob is, so it follows them late. */
	@Test
	void walksToWhereThePlayerWas() {
		List<Pursuit> walk = at(4).walk(STANDING);
		assertEquals(1 + 20 + Melee.UNSEEN, walk.size());
		assertEquals(4 - 0.114 * 10, walk.get(10).z(), 0.01);
		assertEquals(walk.get(20).z(), at(4).walk(BACK).get(20).z(), 0.001);
	}

	@Test
	void fliesOnWhenItWasHit() {
		assertTrue(zombie(0, 3, 8, 0, ZOMBIE).walk(STANDING).get(4).z() > 3.4);
	}

	@Test
	void isInReachWithTheNearestPartOfItsBody() {
		assertTrue(isInReach(at(3.2)));
		assertFalse(isInReach(at(3.4)));
		assertFalse(isInReach(zombie(2.6, 2.6, 0, 0, ZOMBIE)), "over the corner");
	}

	@Test
	void isInReachFromAsHighAsThePlayerIsThen() {
		Melee below = new Melee(new At(0, 3), 0.3, 1.43, higher -> higher > -1 ? 0.7 : 3, higher -> higher < -1, 0, 0, Melee.NOT_SENT, false, 0, ZOMBIE, Melee.Sight.CLEAR);
		Path down = new Path(new At(0, 0), List.of(new At(0, 0), new At(0, 0)), List.of(-0.5, -2.0));
		Pursuit there = below.walk(down).getFirst();
		assertFalse(below.isInReach(there, down, 0));
		assertFalse(below.isInReach(there, down, 1));
		assertTrue(below.isInReach(there, down, 2));
	}

	@Test
	void strikesOnlyWhoeverIsAsHighUp() {
		Melee below = new Melee(new At(0, 1), 0.3, 1.43, _ -> 3, higher -> higher < -1, 0, 0, Melee.NOT_SENT, false, 0, ZOMBIE.standing(), Melee.Sight.CLEAR);
		Path down = new Path(new At(0, 0), Collections.nCopies(3, new At(0, 0)), List.of(-0.5, -1.0, -2.0));
		assertEquals(List.of(3), below.blows(below.walk(down), down, noFalls(down), Hits.NEVER, false).stream().map(Blow::tick).toList());
		assertEquals(below.halfWindow(), below.room(below.walk(down), down, 0));
		assertEquals(Double.POSITIVE_INFINITY, below.room(below.walk(down), down, 2));
		assertEquals(1 - 1.43, below.room(below.walk(down), down, 3), 1e-9);
	}

	/** It needs 7 ticks for the last 0.8 blocks, and the server may be up to {@link Melee#UNSEEN} ticks ahead of what is shown. */
	@Test
	void strikesAsSoonAsItIsNearEnough() {
		assertEquals(7, strikes(at(2.2), STANDING, 0, Hits.NEVER).getFirst());
		assertEquals(7 - Melee.UNSEEN, strikes(at(2.2), STANDING, Melee.UNSEEN, Hits.NEVER).getFirst());
		assertEquals(List.of(), strikes(at(2.2), BACK, 0, Hits.NEVER));
	}

	@Test
	void strikesAgainAfterItsOwnInterval() {
		Path longer = path(0, 27);
		assertEquals(List.of(1, 21), strikes(at(1), longer, 0, Hits.NEVER));
		Foe slow = new Foe(6, 0.23, 0, true, 2, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 3, 25, false, Hurl.AS_USUAL));
		assertEquals(List.of(1, 26), strikes(kind(1, slow), longer, 0, Hits.NEVER));
		assertEquals(List.of(6), strikes(zombie(0, 1, 0, 5, ZOMBIE), STANDING, 0, Hits.NEVER), "it has just struck");
	}

	/** It comes 2.3 blocks in a second, and the player 4 more or away from it. */
	@Test
	void aSpearHurtsMoreTheFasterTheyGetCloserToEachOther() {
		assertEquals(3 + 2, hurtByASpear(STANDING));
		assertEquals(3 + 5, hurtByASpear(path(0.2, 20)));
		assertEquals(0, hurtByASpear(BACK));
	}

	private static double hurtByASpear(Path path) {
		Melee mob = melee(new At(0, 2.5), 0.3, 0.3 + ZOMBIE_WITH_SPEAR.reach() + 0.3, 3, 0, 0, ZOMBIE_WITH_SPEAR);
		return blows(mob, path, noFalls(path), 0, Hits.NEVER).stream().findFirst().map(Blow::damage).orElse(0.0);
	}

	/** As a slime, which hurts whoever it touches. */
	@Test
	void strikesAllTheTimeWhenItNeedsNoPause() {
		Foe slime = new Foe(6, 0.23, 0, true, 2, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 3, 1, false, Hurl.AS_USUAL));
		assertEquals(IntStream.rangeClosed(1, STANDING.ticks()).boxed().toList(), strikes(kind(1, slime), STANDING, 0, Hits.NEVER));
	}

	@Test
	void whatDoesNotStrikeOnlyComesClose() {
		Melee creeper = kind(1, foe(4, 20, 0.25, 0, true, 2, Attack.EXPLODES, false));
		assertEquals(List.of(), blows(creeper, STANDING, noFalls(STANDING), 0, Hits.NEVER));
	}

	/** The mob stays where it is, 2 blocks away. They touch at 0.6. */
	@Test
	void tellsWhenThePlayerRunsIntoIt() {
		Melee mob = kind(2, ZOMBIE.standing());
		assertEquals(5, mob.meets(path(0.3, 20)));
		assertEquals(Hits.NEVER, mob.meets(path(0.3, 4)), "not yet");
		assertEquals(Hits.NEVER, mob.meets(path(-0.2, 20)));
		assertEquals(Hits.NEVER, kind(0.5, ZOMBIE.standing()).meets(path(-0.2, 20)), "they get away from one that touches them");
	}

	/** From the 6th tick on they are as low as it is, and as high up they would have run into it in the 5th. */
	@Test
	void whatIsFarBelowIsNotInTheWay() {
		Melee below = new Melee(new At(0, 2), 0.3, 1.43, _ -> 3, higher -> higher < -1, 0, 0, Melee.NOT_SENT, false, 0, ZOMBIE.standing(), Melee.Sight.CLEAR);
		Path above = path(0.3, 20);
		assertEquals(Hits.NEVER, below.meets(above));
		List<Double> falling = IntStream.rangeClosed(1, 20).mapToObj(t -> t < 6 ? 0.0 : -2.0).toList();
		assertEquals(6, below.meets(new Path(above.now(), above.after(), falling)));
	}

	@Test
	void whatIsKilledDoesNotStrikeAgain() {
		Melee golem = kind(1, new Foe(1, 0.23, 1, true, 2, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 3, 5, false, Hurl.AS_USUAL)));
		List<Pursuit> course = golem.course(golem.walk(STANDING), STANDING, 0, 7);
		assertEquals(List.of(1, 6), golem.blows(course, STANDING, noFalls(STANDING), 7, true).stream().map(Blow::tick).toList());
		assertEquals(List.of(1, 6, 11, 16), golem.blows(course, STANDING, noFalls(STANDING), 7, false).stream().map(Blow::tick).toList());
	}

	@Test
	void whatIsCalmNeitherStrikesNorHasToBeKeptAway() {
		Melee calm = zombie(0, 1, 0, Melee.CALM, ZOMBIE.standing());
		assertEquals(List.of(), blows(calm, STANDING, noFalls(STANDING), 0, Hits.NEVER));
		assertEquals(calm.halfWindow(), calm.room(calm.walk(STANDING), STANDING, 20));
	}

	@Test
	void whatIsNotToHitStillStrikes() {
		Melee mob = zombie(0, 1, 0, 5, ZOMBIE);
		Melee not = mob.notToHit();
		assertEquals(blows(mob, STANDING, noFalls(STANDING), 0, Hits.NEVER), blows(not, STANDING, noFalls(STANDING), 0, Hits.NEVER));
		assertEquals(0, not.worth());
	}

	/** Those that strike in another rhythm do it in another way. */
	@Test
	void onlyWhatStrikesOnceInARoundDoesSoTooEarly() {
		Path longer = path(0, 27);
		Foe hoglin = new Foe(6, 0.23, 0, true, 2, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 3, 40, false, Hurl.AS_USUAL));
		assertEquals(1, blows(kind(1, hoglin), longer, noFalls(longer), 0, Hits.NEVER).size());
	}

	/** Measured, see {@code Melee.EARLY}: 33 of 195 blows in a round, whenever they come. */
	@Test
	void sometimesStrikesAgainBeforeItsTime() {
		List<Blow> early = blows(at(1), STANDING, noFalls(STANDING), 0, Hits.NEVER).stream().filter(blow -> blow.likely() < 1).toList();
		assertEquals(IntStream.rangeClosed(7, 20).boxed().toList(), early.stream().map(Blow::tick).toList(), "the next one is due in the 21st tick");
		assertEquals(33 / 195.0, early.stream().mapToDouble(Blow::likely).sum(), 1e-9);
	}

	@Test
	void aHitPushesItAwayUnlessItDoesNotFeelIt() {
		assertEquals(List.of(), strikes(at(2.2), STANDING, 0, 3));
		assertEquals(List.of(), strikes(at(1.4), STANDING, 0, 0), "it lands now");
		Melee golem = kind(2.2, foe(20, 15, 0.25, 1, true, 2, Attack.HITS, false));
		assertEquals(1, strikes(golem, STANDING, 0, 3).size(), "it comes back before the next hit");
	}

	@Test
	void whatIsKeptFromMovingNeitherComesNorIsPushed() {
		assertEquals(2, kind(2, ZOMBIE.standing()).walk(STANDING).getLast().z());
		Foe inAPit = foe(6, 3, 0.23, 0, false, 2, Attack.HITS, false);
		Pursuit hit = Pursuit.walking(inAPit, new At(0, 2), STANDING.now()).hit(STANDING.now()).next(STANDING.now());
		assertTrue(hit.z() < 2, "at " + hit);
	}

	/** It walks on in thought, but in the game it stops at the body of the player. */
	@Test
	void whatTouchesThePlayerStillComesFromTheSameSide() {
		Path towards = path(0.1, 20);
		for (Blow blow : blows(at(0.8), towards, noFalls(towards), 0, Hits.NEVER)) assertEquals(0, blow.toward(), 1e-9);
	}

	@Test
	void aShieldStopsWhatItCanStop() {
		assertFalse(blows(at(1), STANDING, noFalls(STANDING), 0, Hits.NEVER).getFirst().stops());
		assertTrue(blows(kind(1, BLOCKED_ZOMBIE), STANDING, noFalls(STANDING), 0, Hits.NEVER).getFirst().stops());
	}

	/** Vanilla: a hoglin hurls whoever it strikes in any direction, also behind a shield. Behind the player, to the north, there is no ground. */
	@Test
	void whatHurlsThePlayerOverADropDoesSoBehindAShieldToo() {
		Ground edge = new Ground((_, y, z) -> y == 0 && z >= 0 ? Cell.SOLID : Cell.OPEN);
		assertEquals(1, atTheEdge(edge, Hurl.AS_USUAL).size());
		assertEquals(20, Falls.cost(atTheEdge(edge, Hurl.AS_USUAL).getFirst().falls()), 1e-9);
		List<Blow> hurled = atTheEdge(edge, Hurl.ANYWHERE);
		assertEquals(2, hurled.size());
		assertEquals(20, Falls.cost(hurled.getFirst().falls()), 1e-9);
		assertFalse(hurled.getLast().stops());
		assertEquals(0, hurled.getLast().damage(), "the shield stops the rest");
		double fall = Falls.cost(hurled.getLast().falls());
		assertTrue(fall > 5 && fall < 15, "in any direction, but was " + fall);
		assertEquals(1, atTheEdge(Fights.FLAT, Hurl.ANYWHERE).size(), "nothing is lost by it");
	}

	/** The drop is 6 blocks behind the player. Vanilla: a ravager throws them that far only behind a shield, and only every other time. */
	@Test
	void aRavagerThrowsThePlayerFarBehindAShieldEveryOtherTime() {
		Ground edge = new Ground((_, y, z) -> y == 0 && z >= -6 ? Cell.SOLID : Cell.OPEN);
		assertEquals(1, atTheEdge(edge, Hurl.ANYWHERE).size(), "a hoglin does not throw them that far");
		List<Blow> blows = atTheEdge(edge, Hurl.FAR);
		assertEquals(List.of(), blows.getFirst().falls());
		assertEquals(20, Falls.cost(blows.getLast().falls()), 1e-9);
		assertEquals(List.of(1.0, 0.5), blows.stream().map(Blow::likely).toList());
		assertEquals(List.of(true, false), blows.stream().map(Blow::stops).toList());
	}

	@Test
	void theRoomIsTheLeastUntilThen() {
		assertEquals(4 - 0.114 * 14 - 1.43, at(4).room(at(4).walk(STANDING), STANDING, 10), 0.02);
		assertEquals(at(4).halfWindow(), zombie(0, 4, 0, 10, ZOMBIE).room(at(4).walk(STANDING), STANDING, 10), "it cannot strike yet");
		Melee archer = kind(1, foe(4, 4, 0.25, 0, true, 2, Attack.SHOOTS, false));
		assertEquals(archer.halfWindow(), archer.room(archer.walk(STANDING), STANDING, 10));
	}

	private static List<Blow> atTheEdge(Ground ground, Hurl hurl) {
		Path path = path(0, 1);
		Melee mob = kind(1, new Foe(6, 0.23, 0, true, 2, new Strikes(Attack.HITS, Melee.MOB_REACH, _ -> 3, 20, true, hurl)));
		return blows(mob, path, new Falls(ground, FEET, path, 20), 0, Hits.NEVER);
	}

	private static List<Blow> blows(Melee mob, Path player, Falls falls, int age, int landing) {
		return mob.blows(mob.course(mob.walk(player), player, age, landing), player, falls, landing, false);
	}

	/** When its blows land that come for sure. */
	private static List<Integer> strikes(Melee mob, Path player, int age, int landing) {
		return blows(mob, player, noFalls(player), age, landing).stream().filter(blow -> blow.likely() == 1).map(Blow::tick).toList();
	}

	private static boolean isInReach(Melee mob) {
		return mob.isInReach(mob.walk(STANDING).getFirst(), STANDING, 0);
	}

	private static Melee at(double z) {
		return kind(z, ZOMBIE);
	}

	private static Melee kind(double z, Foe foe) {
		return melee(new At(0, z), 0.3, 1.43, 3, 0, 0, foe);
	}
}
