package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The numbers are those of vanilla. */
class MobKindTest {
	/** Each kind of monster begins with 2 unless it says otherwise. */
	private static final double MONSTER = 2;

	@Test
	void endermenAndBreezesFeelNoArrows() {
		assertFalse(grown("enderman").feelsArrows());
		assertFalse(grown("breeze").feelsArrows());
		assertTrue(grown("ghast").feelsArrows());
	}

	@Test
	void mostDoWhatAllOfTheirKindDo() {
		assertEquals(3, grown("zombie").damage(3));
		assertEquals(3, young("zombie").damage(3));
		assertEquals(MONSTER, grown("skeleton").damage(MONSTER));
	}

	@Test
	void aWitherSkeletonDoesMoreThanOtherSkeletons() {
		assertEquals(4, grown("wither_skeleton").damage(MONSTER));
	}

	@Test
	void theBiggerOnesDoMore() {
		assertEquals(6, sized("phantom", 0).damage(MONSTER));
		assertEquals(9, sized("phantom", 3).damage(MONSTER));
		assertEquals(4, sized("slime", 4).damage(MONSTER));
		assertEquals(2, sized("slime", 2).damage(MONSTER));
		assertEquals(6, sized("magma_cube", 4).damage(MONSTER));
		assertEquals(3, sized("magma_cube", 1).damage(MONSTER));
	}

	@Test
	void theSmallestSlimesHurtNobody() {
		assertFalse(sized("slime", 1).hurtsPlayers(true));
		assertTrue(sized("slime", 2).hurtsPlayers(true));
		assertTrue(sized("magma_cube", 1).hurtsPlayers(true));
	}

	@Test
	void hostileAndNeutralMobsHurtPlayers() {
		assertTrue(grown("shulker").hurtsPlayers(true));
		assertTrue(grown("wolf").hurtsPlayers(true));
	}

	/** Both of the last have an attack damage. */
	@Test
	void ofTheAnimalsOnlySomeHurtPlayers() {
		assertTrue(grown("goat").hurtsPlayers(false));
		assertFalse(grown("cow").hurtsPlayers(false));
		assertFalse(grown("frog").hurtsPlayers(false));
		assertFalse(grown("fox").hurtsPlayers(false));
	}

	@Test
	void theYoungOfSomeDoLess() {
		assertEquals(0.5, young("hoglin").damage(6));
		assertEquals(6, grown("hoglin").damage(6));
		assertEquals(0.5, young("zoglin").damage(6));
		assertEquals(6, grown("zoglin").damage(6));
		assertEquals(1, young("goat").damage(2));
		assertEquals(2, grown("goat").damage(2));
	}

	/** A skeleton does so only with a bow, and a frostbite only with an ice ball. */
	@Test
	void someAttackFromAfarWhateverTheyHold() {
		assertTrue(grown("blaze").alwaysShoots());
		assertTrue(grown("shulker").alwaysShoots());
		assertFalse(grown("skeleton").alwaysShoots());
		assertFalse(grown("frostbite").alwaysShoots());
		assertFalse(grown("zombie").alwaysShoots());
	}

	@Test
	void someDoNotShowThatTheyAreAfterThePlayer() {
		assertTrue(grown("slime").showsNothing());
		assertTrue(grown("witch").showsNothing());
		assertFalse(grown("zombie").showsNothing());
		assertFalse(grown("warden").showsNothing());
	}

	@Test
	void whatIsNoArrowHasADamageOfItsOwn() {
		assertEquals(MobKind.ARROW, grown("skeleton").shot());
		assertEquals(5, grown("blaze").shot());
		assertEquals(3, grown("frostbite").shot());
	}

	@Test
	void mostComeAsFastAsTheirSpeedSays() {
		assertEquals(1, grown("zombie").pace(false, true));
		assertEquals(1, grown("wolf").pace(false, false));
	}

	/** As fast as a hoglin, whose movement speed is 0.3. */
	@Test
	void aSkeletonWithoutABowComesFaster() {
		assertEquals(0.194, Pursuit.step(0.25 * grown("wither_skeleton").pace(false, true)), 0.001);
		assertEquals(1, grown("skeleton").pace(true, true), "it shoots");
	}

	@Test
	void aPolarBearComesFasterAlsoBeforeItIsAngry() {
		assertEquals(1.25, grown("polar_bear").pace(false, true));
		assertEquals(1.25, grown("polar_bear").pace(false, false));
	}

	/** Once they are angry, their movement speed is higher itself. */
	@Test
	void someGetFasterWhenTheyGetAngry() {
		assertEquals(0.45, 0.3 * grown("enderman").pace(false, false), 1e-9);
		assertEquals(1, grown("enderman").pace(false, true));
		assertEquals(0.28, 0.23 * grown("zombified_piglin").pace(false, false), 1e-9);
		assertEquals(1, young("zombified_piglin").pace(false, false), "not the young ones");
	}

	/** Hardly slower than a player who sprints, 0.281. */
	@Test
	void aWardenComesFaster() {
		assertEquals(0.280, Pursuit.step(0.3 * grown("warden").pace(false, true)), 0.001);
	}

	/** Between two jumps they stand still. A player who walks goes 0.216 blocks a tick. */
	@Test
	void slimesAndMagmaCubesAreSlowerThanTheirSpeedSays() {
		assertEquals(0.12, Pursuit.step(0.6 * sized("slime", 4).pace(false, true)), 0.02);
		assertEquals(0.08, Pursuit.step(0.6 * sized("magma_cube", 4).pace(false, true)), 0.01);
	}

	/** They wait for a while and then draw the bow, which takes a second. */
	@Test
	void whatShootsWithABowDoesSoMoreOftenOnHard() {
		assertEquals(60, grown("skeleton").shotEvery(false));
		assertEquals(40, grown("skeleton").shotEvery(true));
		assertEquals(90, grown("bogged").shotEvery(false));
		assertEquals(70, grown("parched").shotEvery(true));
		assertEquals(40, grown("drowned").shotEvery(true));
	}

	private static MobKind grown(String id) {
		return new MobKind(id, false, 0);
	}

	private static MobKind young(String id) {
		return new MobKind(id, true, 0);
	}

	private static MobKind sized(String id, int size) {
		return new MobKind(id, false, size);
	}
}
