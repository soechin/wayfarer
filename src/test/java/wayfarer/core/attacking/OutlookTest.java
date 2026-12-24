package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Stride.At;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player is at 0 0 and looks south, and a zombie comes from there that would cost 3 health. */
class OutlookTest {
	private static final Foe ZOMBIE = new Foe(6, 3, 0.23, 0, true, 2, Attack.HITS, false);
	private static final Path STANDING = path(0);
	private static final Step WALK = new Step(Keys.BACK, 0, false, false);
	private static final Step RUN = new Step(Keys.FORWARD, 180, true, false);

	@Test
	void whatMattersMoreIsComparedFirst() {
		List<Outlook> order = List.of(new Outlook(0, false, 0, 5, 0, 1), new Outlook(0, false, 0, 5, 0, 2), new Outlook(0, false, 0, 5, -1, 0),
			new Outlook(0, false, 0, 6, 0, 0), new Outlook(0, false, 1, 2, 0, 0), new Outlook(0, true, 0, 2, 0, 0), new Outlook(0.5, false, 0, 2, 0, 0));
		for (int i = 1; i < order.size(); i++) assertTrue(order.get(i - 1).compareTo(order.get(i)) < 0, "at " + i);
	}

	@Test
	void roundingDoesNotMatter() {
		assertEquals(0, new Outlook(0, false, 1, 5, 0, 1).compareTo(new Outlook(0, false, 1 + 1e-9, 5, 1e-9, 1)));
	}

	@Test
	void aHitLandsAsSoonAsTheMobIsInReachAndItCounts() {
		assertEquals(1 + 2, of(STANDING, WALK, around(zombie(2.5, 0))).landing());
		assertEquals(6 + 2, of(STANDING, WALK, around(zombie(2.5, 6))).landing());
		assertEquals(20, of(STANDING, WALK, around(zombie(9, 0))).landing(), "never");
	}

	@Test
	void oneMobIsHitAfterTheOther() {
		Outlook two = of(STANDING, WALK, around(zombie(1.8, 0), zombie(1.7, 0)));
		assertEquals(1 + 2, two.landing());
		assertTrue(two.loss() > of(STANDING, WALK, around(zombie(1.8, 0))).loss(), "the farther one gets closer meanwhile");
	}

	@Test
	void whoTurnsAwayDoesNotHit() {
		Outlook away = of(path(-0.28), RUN, around(zombie(2.5, 0)));
		assertEquals(20, away.landing());
		assertTrue(away.evades());
		assertFalse(of(STANDING, WALK, around(zombie(2.5, 0))).evades());
	}

	/** Those are over by themselves. */
	@Test
	void toGetOutOfTheWayOfAnArrowOrABlastIsNoEvasion() {
		Shot shot = Shot.coming(0, 8, 2, 0, 4);
		assertFalse(of(STANDING, WALK, new Around(List.of(), List.of(), List.of(shot), null, false, Footwork.UNGUARDED)).evades());
		assertFalse(of(STANDING, WALK, new Around(List.of(), List.of(new Blast(0, 3, 20, 20)), List.of(), null, false, Footwork.UNGUARDED)).evades());
		assertTrue(of(STANDING, WALK, new Around(List.of(), List.of(), List.of(Shot.coming(0, 8, 12, 0, 4)), null, false, Footwork.UNGUARDED)).evades(), "it is not due yet");
	}

	@Test
	void whoLeavesDoesNotCareAboutHits() {
		Outlook leaving = of(STANDING, WALK, new Around(List.of(zombie(9, 0)), List.of(), List.of(), new Goal(0, -9, 2), true, Footwork.UNGUARDED));
		assertFalse(leaving.evades());
		assertEquals(0, leaving.landing());
		assertEquals(7, leaving.far());
	}

	@Test
	void whatIsNearEnoughToTheGoalIsAsGood() {
		assertEquals(0, of(STANDING, WALK, new Around(List.of(), List.of(), List.of(), new Goal(0, 2, 3), false, Footwork.UNGUARDED)).far());
	}

	@Test
	void theMobHadBetterStayInTheMiddleOfTheWindow() {
		assertEquals(0, of(STANDING, WALK, around(zombie(3.2, 0))).room());
		assertTrue(of(STANDING, WALK, around(zombie(2, 0))).room() < 0);
	}

	@Test
	void behindAShieldOnlyWhatComesBeforeItIsUpCosts() {
		assertEquals(3, behind(1, zombie(1, 0)).loss());
		assertEquals(0, behind(0, zombie(1, 0)).loss());
		assertEquals(3, behind(0, zombie(-1, 0)).loss(), "it comes from behind");
		assertEquals(3, of(STANDING, WALK, new Around(List.of(zombie(1, 0)), List.of(), List.of(), null, false, 0)).loss(), "they do not stand");
	}

	@Test
	void aShieldAlsoStopsArrowsAndBlasts() {
		Shot arrow = Shot.coming(0, 8, 0, 0, 4);
		Shot fromBehind = Shot.coming(0, -8, 0, 0, 4);
		assertEquals(0, shielded(5, List.of(), List.of(arrow)));
		assertEquals(4, shielded(6, List.of(), List.of(arrow)));
		assertEquals(4, shielded(5, List.of(), List.of(fromBehind)));
		assertEquals(0, shielded(7, List.of(new Blast(0, 3, 7, 20)), List.of()));
		assertTrue(shielded(7, List.of(new Blast(0, 3, 6, 20)), List.of()) > 0);
		assertTrue(shielded(7, List.of(new Blast(0, -3, 7, 20)), List.of()) > 0);
	}

	private static double shielded(int guard, List<Blast> blasts, List<Shot> shots) {
		return of(STANDING, Step.NONE, new Around(List.of(), blasts, shots, null, false, guard)).loss();
	}

	private static Outlook behind(int guard, Melee mob) {
		return of(STANDING, Step.NONE, new Around(List.of(mob), List.of(), List.of(), null, false, guard));
	}

	private static Outlook of(Path path, Step step, Around around) {
		return Outlook.of(0, path, 0, step, around);
	}

	private static Around around(Melee... mobs) {
		return new Around(List.of(mobs), List.of(), List.of(), null, false, Footwork.UNGUARDED);
	}

	private static Melee zombie(double z, int recovering) {
		return new Melee(new At(0, z), 0.3, 1.43, 3, recovering, 0, ZOMBIE);
	}

	private static Path path(double vz) {
		return new Path(new At(0, 0), IntStream.rangeClosed(1, 20).mapToObj(t -> new At(0, vz * t)).toList());
	}
}
