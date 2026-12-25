package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.nav.Stride.At;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player stands at 0 0, and the mob is 3 blocks to the south unless it says otherwise. The numbers of the mobs are those of vanilla. */
class PursuitTest {
	private static final At PLAYER = new At(0, 0);
	private static final At AT = new At(0, 3);
	private static final Foe ZOMBIE = foe(0.23, 0, 2);
	private static final Foe ENDERMAN = foe(0.45, 0, 2);
	private static final Foe HOGLIN = foe(0.3, 0.6, 2);

	/** Measured in the game, on flat ground. */
	@Test
	void walksAsFastAsInTheGame() {
		assertEquals(0.114, Pursuit.step(0.23), 0.001);
		assertEquals(0.194, Pursuit.step(0.3), 0.001);
		Pursuit zombie = Pursuit.walking(ZOMBIE, AT, PLAYER);
		assertEquals(3 - 0.114, zombie.next(PLAYER).z(), 0.001);
		assertEquals(3 - 5 * 0.114, after(zombie, 5).z(), 0.001);
	}

	/** Measured in the game. */
	@Test
	void theFirstTickAfterAHitMovesItAsInTheGame() {
		assertEquals(0.32, firstTickAfterAHit(ZOMBIE), 0.01);
		assertEquals(0.08, firstTickAfterAHit(ENDERMAN), 0.01);
		assertEquals(0.02, firstTickAfterAHit(HOGLIN), 0.01);
	}

	@Test
	void aHitThrowsItUpAndBackAndItComesAgain() {
		Pursuit hit = Pursuit.walking(ZOMBIE, AT, PLAYER).hit(PLAYER);
		assertTrue(after(hit, 3).y() > 0.7);
		assertTrue(after(hit, 8).z() > 4, "at " + after(hit, 8));
		assertEquals(0, after(hit, 12).y());
		assertTrue(after(hit, 30).z() < after(hit, 12).z());
	}

	/** Vanilla: on the ground it brakes and walks, and in the air it does neither. */
	@Test
	void belowACeilingItIsThrownLessFar() {
		Pursuit low = Pursuit.walking(foe(0.23, 0, 0.05), AT, PLAYER).hit(PLAYER);
		assertEquals(0.05, low.next(PLAYER).y());
		assertEquals(0, after(low, 2).y());
		assertTrue(after(low, 8).z() < after(Pursuit.walking(ZOMBIE, AT, PLAYER).hit(PLAYER), 8).z() - 0.5);
	}

	@Test
	void aSecondHitInTheAirLiftsItNoFurther() {
		Pursuit flying = Pursuit.walking(ZOMBIE, AT, PLAYER).hit(PLAYER).next(PLAYER);
		assertEquals(flying.vy(), flying.hit(PLAYER).vy());
		assertTrue(flying.hit(PLAYER).vz() > 0.5 * flying.vz() + 0.39);
	}

	@Test
	void oneThatWasHitBeforeGoesOnFromWhereItIsShown() {
		Pursuit hit = after(Pursuit.walking(ZOMBIE, AT, PLAYER).hit(PLAYER), 4);
		Pursuit shown = Pursuit.flying(ZOMBIE, AT, PLAYER, 4);
		assertEquals(3, shown.z());
		assertEquals(hit.y(), shown.y(), 0.001);
		assertEquals(hit.vz(), shown.vz(), 0.05);
	}

	@Test
	void stopsAtThePlayer() {
		assertEquals(0, after(Pursuit.walking(ZOMBIE, new At(0, 0.05), PLAYER), 20).z(), 0.05);
		Pursuit there = Pursuit.walking(ZOMBIE, PLAYER, PLAYER);
		assertEquals(there, there.hit(PLAYER).next(PLAYER).y() > 0 ? there : null, "a hit does not know where to throw it, but up");
		assertEquals(0, there.next(PLAYER).z());
	}

	/** Vanilla: the push of a sprint goes where the player has looked, so it can draw the mob to them. */
	@Test
	void aSprintPushesItAwayOnlyWhenThePlayerLooksThere() {
		assertTrue(Pursuit.isPushedAway(0));
		assertTrue(Pursuit.isPushedAway(-60));
		assertFalse(Pursuit.isPushedAway(70));
		assertFalse(Pursuit.isPushedAway(180));
	}

	/** As a warden. One that feels only a little of it loses half of its speed as well. */
	@Test
	void aHitChangesNothingForWhatFeelsNoPush() {
		Pursuit warden = Pursuit.walking(foe(0.3, 1, 2), AT, PLAYER);
		assertEquals(warden, warden.hit(PLAYER));
		Pursuit ravager = Pursuit.walking(foe(0.3, 0.75, 2), AT, PLAYER);
		assertEquals(ravager.vz() / 2 + 0.1, ravager.hit(PLAYER).vz(), 1e-9);
	}

	private static double firstTickAfterAHit(Foe foe) {
		return Pursuit.walking(foe, AT, PLAYER).hit(PLAYER).next(PLAYER).z() - AT.z();
	}

	private static Pursuit after(Pursuit mob, int ticks) {
		Pursuit now = mob;
		for (int t = 0; t < ticks; t++) now = now.next(PLAYER);
		return now;
	}

	private static Foe foe(double speed, double resistance, double above) {
		return Fights.foe(6, 3, speed, resistance, true, above, Attack.HITS, false);
	}
}
