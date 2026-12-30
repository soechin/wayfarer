package wayfarer.core.penning;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FootprintTest {
	private static final double CHICKEN = 0.2;
	private static final double COW = 0.45;

	@Test
	void isInTheBlockOfItsMiddle() {
		assertEquals(new Pos(-1, 64, 2), new Footprint(-0.1, 64.5, 2.9, COW).block());
		assertEquals(5, new Footprint(0.5, 64, 0.5, COW).distance(new Pos(3, 70, 4)), 1e-9);
	}

	@Test
	void aMobStopsBeforeTheMiddleOfTheBlockThatItGoesTo() {
		Pos to = new Pos(3, 64, 0);
		assertEquals(new Footprint(3.15, 64, 0.5, COW), new Footprint(0.5, 65, 0.5, COW).stoppedIn(to), "half of its width, and 0.1 less as it slides on");
		assertEquals(new Footprint(3.05, 64, 0.5, CHICKEN), new Footprint(0.5, 65, 0.5, CHICKEN).stoppedIn(to), "a narrow one sooner");
		assertEquals(new Footprint(3.6, 64, 0.4, COW), new Footprint(3.6, 64, 0.4, COW).stoppedIn(to), "it is there already");
	}
}
