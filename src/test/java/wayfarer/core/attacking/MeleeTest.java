package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A zombie to the south of the player, who stands at 0 0 or walks away from it. It walks 0.114 blocks in a tick, and hits within 1.43. */
class MeleeTest {
	private static final Foe ZOMBIE = new Foe(6, 3, 0.23, 0, true, 2, Attack.HITS, false);
	private static final Path STANDING = path(0);
	private static final Path BACK = path(-0.2);

	@Test
	void onlyACreeperDoesNotHurtByComingClose() {
		assertEquals(3, at(3).damage());
		Foe creeper = new Foe(4, 20, 0.25, 0, true, 2, Attack.EXPLODES, false);
		assertEquals(0, new Melee(new At(0, 3), 0.3, 3, 3, 0, 0, creeper).damage());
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
		assertTrue(new Melee(new At(0, 3), 0.3, 1.43, 3, 8, 0, ZOMBIE).walk(STANDING).get(4).z() > 3.4);
	}

	@Test
	void isInReachWithTheNearestPartOfItsBody() {
		Melee zombie = at(3.2);
		assertTrue(zombie.isInReach(zombie.walk(STANDING).getFirst(), STANDING.now()));
		assertFalse(at(3.4).isInReach(at(3.4).walk(STANDING).getFirst(), STANDING.now()));
		Melee aside = new Melee(new At(2.6, 2.6), 0.3, 1.43, 3, 0, 0, ZOMBIE);
		assertFalse(aside.isInReach(aside.walk(STANDING).getFirst(), STANDING.now()), "over the corner");
	}

	/** It needs 7 ticks for the last 0.8 blocks, and is up to {@link Melee#UNSEEN} ticks ahead of what is shown. */
	@Test
	void theLongerTheNextHitTakesTheLikelierItGetsThere() {
		assertEquals(0, chance(at(2.2), STANDING, 2));
		assertEquals(0.6, chance(at(2.2), STANDING, 5), 1e-9);
		assertEquals(1, chance(at(2.2), STANDING, 8));
		assertEquals(0, chance(at(2.2), BACK, 8));
	}

	@Test
	void whatHitsPushesAwayUnlessItDoesNotFeelIt() {
		assertEquals(0, chance(at(2.5), STANDING, 3));
		Melee golem = new Melee(new At(0, 2.5), 0.3, 1.43, 3, 0, 0, new Foe(20, 15, 0.25, 1, true, 2, Attack.HITS, false));
		assertEquals(1, chance(golem, STANDING, 3), "it comes back before the next hit");
	}

	@Test
	void whatIsKeptFromMovingNeitherComesNorIsPushed() {
		Melee stands = new Melee(new At(0, 2), 0.3, 1.43, 3, 0, 0, ZOMBIE.standing());
		assertEquals(2, stands.walk(STANDING).getLast().z());
		Foe inAPit = new Foe(6, 3, 0.23, 0, false, 2, Attack.HITS, false);
		Pursuit hit = Pursuit.walking(inAPit, new At(0, 2), STANDING.now()).hit(STANDING.now()).next(STANDING.now());
		assertTrue(hit.z() < 2, "at " + hit);
	}

	@Test
	void doesNotHitAgainAtOnce() {
		assertEquals(0, chance(quiet(1, 20), STANDING, 8));
		assertEquals(1, chance(quiet(1, 5), STANDING, 8));
	}

	@Test
	void arrivesWhenItIsNearEnoughForTheTime() {
		assertTrue(at(2.2).arrives(STANDING.now(), 7));
		assertFalse(at(2.8).arrives(STANDING.now(), 7));
		assertFalse(quiet(1, 7).arrives(STANDING.now(), 7));
		assertFalse(new Melee(new At(0, 2.2), 0.3, 1.43, 3, Weapon.RECOVERY, 0, ZOMBIE).arrives(STANDING.now(), 7), "it is hit now");
	}

	@Test
	void aShieldThatIsUpInTimeStopsIt() {
		assertEquals(0, chanceBefore(at(1), 0));
		assertEquals(1, chanceBefore(at(1), 1));
		assertEquals(0, chanceBefore(at(2.2), 2));
		assertEquals(0.6, chanceBefore(at(2.2), 5), 1e-9);
	}

	private static double chance(Melee mob, Path player, int landing) {
		return mob.chance(mob.walk(player), player, landing);
	}

	private static double chanceBefore(Melee mob, int guard) {
		return mob.chanceBefore(mob.walk(STANDING), STANDING, guard);
	}

	private static Melee at(double z) {
		return new Melee(new At(0, z), 0.3, 1.43, 3, 0, 0, ZOMBIE);
	}

	private static Melee quiet(double z, int ticks) {
		return new Melee(new At(0, z), 0.3, 1.43, 3, 0, ticks, ZOMBIE);
	}

	private static Path path(double vz) {
		return new Path(new At(0, 0), IntStream.rangeClosed(1, 20).mapToObj(t -> new At(0, vz * t)).toList());
	}
}
