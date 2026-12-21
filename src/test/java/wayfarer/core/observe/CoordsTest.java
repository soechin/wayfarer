package wayfarer.core.observe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CoordsTest {
	@Test
	void roundsDownLikeBlockPositions() {
		assertEquals("12,64,-5", Coords.block(12.5, 64, -4.5));
		assertEquals("-1,-60,0", Coords.block(-0.1, -59.9, 0.99));
	}
}
