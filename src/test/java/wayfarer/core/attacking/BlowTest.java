package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Ground.Landing;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlowTest {
	/** As in the game: 0 is south, 90 is west and -90 is east. */
	@Test
	void theDirectionIsWhereThePlayerWouldHaveToLook() {
		assertEquals(0, Blow.toward(0, 5), 1e-9);
		assertEquals(-90, Blow.toward(5, 0));
		assertEquals(90, Blow.toward(-5, 0));
	}

	@Test
	void turnsTheShorterWayAround() {
		assertEquals(20, Blow.turn(170, -170), 1e-9);
		assertEquals(-20, Blow.turn(-170, 170), 1e-9);
	}

	@Test
	void aShieldStopsWhatComesFromTheHalfInFront() {
		assertEquals(1, blow(1, 0, 3).stopped(89));
		assertEquals(0, blow(1, 0, 3).stopped(91));
		assertEquals(0, new Blow(1, 0, 0, 3, List.of(), 1, false).stopped(0), "a shield does not stop it");
	}

	@Test
	void whatMayStrikeBesideItsDirectionIsStoppedInPart() {
		Blow arrow = new Blow(1, 0, 90, 4, List.of(), 1, true);
		assertEquals(1, arrow.stopped(0));
		assertEquals(1 - 0.5 * 0.5 / 2, arrow.stopped(45), 1e-9);
		assertEquals(0.5, arrow.stopped(90), 1e-9);
		assertEquals(0.5 * 0.5 / 2, arrow.stopped(135), 1e-9);
		assertEquals(0, arrow.stopped(180));
	}

	/** Vanilla: within 10 ticks only what is more counts. */
	@Test
	void ofTwoBlowsAtOnceOnlyTheWorseOneCounts() {
		assertEquals(3, loss(Hurt.NOT, blow(1, 0, 3), blow(10, 0, 3)));
		assertEquals(6, loss(Hurt.NOT, blow(1, 0, 3), blow(11, 0, 3)));
		assertEquals(7, loss(Hurt.NOT, blow(1, 0, 3), blow(5, 0, 7), blow(10, 0, 7)));
		assertEquals(3, loss(Hurt.NOT, blow(1, 0, 3), blow(5, 0, 1), blow(10, 0, 3)));
	}

	@Test
	void theLastHitStillCovers() {
		assertEquals(1, loss(new Hurt(5, 3), blow(5, 0, 4)));
		assertEquals(4, loss(new Hurt(5, 3), blow(6, 0, 4)));
	}

	@Test
	void whatTheShieldStopsNeitherCostsNorCovers() {
		assertEquals(3, Blow.toll(List.of(blow(1, 0, 3), blow(5, 180, 3)), blow -> blow.stopped(0), Hurt.NOT, 20).loss());
	}

	@Test
	void whatHardlyEverLandsCostsLittleAndDoesNotCover() {
		assertEquals(0.3 + 3, loss(Hurt.NOT, new Blow(1, 0, 0, 3, List.of(), 0.1, true), blow(5, 0, 3)), 1e-9);
	}

	/** Vanilla: within 10 ticks after another hit it does not throw them. */
	@Test
	void onlyWhatHitsThemAnewThrowsThem() {
		Blow overTheEdge = new Blow(5, 0, 0, 3, List.of(new Landing(1, 20)), 1, true);
		assertEquals(23, loss(Hurt.NOT, overTheEdge));
		assertEquals(3, loss(Hurt.NOT, blow(1, 0, 3), overTheEdge));
		assertEquals(3 + 1, loss(Hurt.NOT, new Blow(1, 0, 0, 3, List.of(), 1, true), blow(5, 0, 4)), "a fall does not cover");
	}

	@Test
	void theyDieAsLikelyAsWhatIsLeftIsLost() {
		assertEquals(0.4, dies(4, maybe(1, 4, 0.4)), 1e-9);
		assertEquals(0, dies(4.2, maybe(1, 4, 0.9)));
		assertEquals(0.5 * 0.5, dies(8, maybe(1, 4, 0.5), maybe(20, 4, 0.5)), 1e-9);
		assertEquals(1 - 0.5 * 0.5, dies(4, maybe(1, 4, 0.5), maybe(20, 4, 0.5)), 1e-9);
		assertEquals(1, dies(9, maybe(1, 3, 1), maybe(20, 3, 1), maybe(40, 3, 1)), 1e-9);
	}

	/** It throws them over one edge in three of ten directions, and over another one in two. */
	@Test
	void aFallIsTheirEndAsLikelyAsItCostsAllThatIsLeft() {
		List<Landing> falls = List.of(new Landing(0.3, 20), new Landing(0.2, 6));
		Blow hurls = new Blow(1, 0, 0, 3, falls, 1, true);
		assertEquals(3 + 0.3 * 20 + 0.2 * 6, loss(Hurt.NOT, hurls), 1e-9);
		assertEquals(0.3, dies(20, hurls), 1e-9);
		assertEquals(0.3 + 0.2, dies(9, hurls), 1e-9, "together with the blow");
		assertEquals(0.3, dies(9.3, hurls), 1e-9);
		assertEquals(0.5 * 0.3, dies(20, new Blow(1, 0, 0, 3, falls, 0.5, true)), 1e-9);
		assertEquals(0, dies(20, blow(1, 0, 3), new Blow(5, 0, 0, 3, falls, 1, true)), "it does not throw them so soon after another hit");
	}

	private static double dies(double health, Blow... blows) {
		return Blow.toll(List.of(blows), _ -> 0, Hurt.NOT, health).dies();
	}

	private static Blow maybe(int tick, double damage, double likely) {
		return new Blow(tick, 0, 0, damage, List.of(), likely, true);
	}

	private static double loss(Hurt hurt, Blow... blows) {
		return Blow.toll(List.of(blows), _ -> 0, hurt, 20).loss();
	}

	private static Blow blow(int tick, double toward, double cost) {
		return new Blow(tick, toward, 0, cost, List.of(), 1, true);
	}
}
