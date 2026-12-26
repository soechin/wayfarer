package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VicinityTest {
	private static final double RANGE = 4.5;

	@Test
	void wherePlayersReachABlockIsNeverLeftOut() {
		for (int at = -7; at <= 7; at++) {
			Vicinity vicinity = new Vicinity(Stream.of(new Pos(at, 64, -at)), RANGE);
			for (int aside = -5; aside <= 5; aside++) {
				assertTrue(vicinity.has(new Pos(at + aside, 60, -at)), at + " to the east by " + aside);
				assertTrue(vicinity.has(new Pos(at, 72, aside - at)), at + " to the south by " + aside);
			}
		}
	}

	@Test
	void whatIsFarFromAllOfThemIsLeftOut() {
		Vicinity vicinity = new Vicinity(Stream.of(new Pos(0, 64, 0), new Pos(40, 64, 0)), RANGE);
		assertTrue(vicinity.has(new Pos(40, 64, 3)));
		assertFalse(vicinity.has(new Pos(20, 64, 0)));
		assertFalse(vicinity.has(new Pos(0, 64, -12)));
	}
}
