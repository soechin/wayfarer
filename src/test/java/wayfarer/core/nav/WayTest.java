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
	void whoWalksDoesNotSprintWhereThereIsRoomForIt() {
		assertEquals(new Way(List.of(SPOT, SPOT), SPOT, 14, 25, 0), new Way(List.of(SPOT, SPOT), SPOT, 14, 25, 1).walked());
	}
}
