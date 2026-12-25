package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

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
		assertEquals(0, new Blow(1, 0, 0, 3, 1, false).stopped(0), "a shield does not stop it");
	}

	@Test
	void whatMayStrikeBesideItsDirectionIsStoppedInPart() {
		Blow arrow = new Blow(1, 0, 90, 4, 1, true);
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
		assertEquals(3, Blow.loss(List.of(blow(1, 0, 3), blow(5, 180, 3)), blow -> blow.stopped(0), Hurt.NOT));
	}

	@Test
	void whatHardlyEverLandsCostsLittleAndDoesNotCover() {
		assertEquals(0.3 + 3, loss(Hurt.NOT, new Blow(1, 0, 0, 3, 0.1, true), blow(5, 0, 3)), 1e-9);
	}

	private static double loss(Hurt hurt, Blow... blows) {
		return Blow.loss(List.of(blows), _ -> 0, hurt);
	}

	private static Blow blow(int tick, double toward, double cost) {
		return new Blow(tick, toward, 0, cost, 1, true);
	}
}
