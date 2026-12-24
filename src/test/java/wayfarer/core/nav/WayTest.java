package wayfarer.core.nav;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Way.Spot;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WayTest {
	private static final Spot SPOT = new Spot(1.5, 64, 2.5);

	@Test
	void progressIsWhatIsDoneOfAll() {
		assertEquals("14/25", new Way(List.of(SPOT), SPOT, 14, 25).progress());
	}

	@Test
	void theDistanceCountsAllDirections() {
		assertEquals(7, SPOT.distance(1.5 + 2, 64 - 3, 2.5 + 6), 1e-9);
	}
}
