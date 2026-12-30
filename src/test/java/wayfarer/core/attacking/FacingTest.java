package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FacingTest {
	@Test
	void looksWhereItDidWhenNothingComesThatAShieldStops() {
		assertEquals(30, face(1));
		assertEquals(30, face(1, new Blow(3, 90, 0, 3, List.of(), 1, false)));
		assertEquals(30, face(1, blow(3, 90, 0)), "it costs nothing");
	}

	@Test
	void looksBetweenThoseThatAreAllInFrontThen() {
		assertEquals(0, face(1, blow(3, -80, 3), blow(9, 80, 3)), 1e-9);
	}

	@Test
	void looksAtWhatComesFirstAndThenAtTheNextOne() {
		Blow[] opposite = {blow(3, 0, 3), blow(9, 180, 3)};
		assertEquals(0, face(0, opposite));
		assertEquals(0, face(3, opposite));
		assertEquals(180, Math.abs(face(4, opposite)));
	}

	@Test
	void ofTwoThatComeTogetherItStopsTheWorseOne() {
		assertEquals(180, Math.abs(face(2, blow(3, 0, 3), blow(4, 180, 7))));
	}

	@Test
	void directionsThatAreAboutTheSameCountAsOne() {
		assertEquals(10, face(1, blow(3, 10, 3), blow(4, 11, 3)));
	}

	/** With less than half in front, the arrow could get past the shield. */
	@Test
	void looksRightAtAnArrow() {
		assertEquals(40, face(1, new Blow(3, 40, 90, 4, List.of(), 1, true), new Blow(12, -40, 90, 4, List.of(), 1, true)));
	}

	private static double face(int tick, Blow... blows) {
		return Facing.of(List.of(List.of(blows)), 20, 30)[tick];
	}

	private static Blow blow(int tick, double toward, double cost) {
		return new Blow(tick, toward, 0, cost, List.of(), 1, true);
	}
}
