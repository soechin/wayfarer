package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WatersTest {
	private static final Sea SEA = Sea.of(
		"#####",
		"#~~~#",
		"#~~o#",
		"#####");

	@Test
	void aBoatNeedsTheFourBlocksAroundACorner() {
		assertEquals(Set.of(new Pos(1, 0, 1), new Pos(2, 0, 1), new Pos(1, 0, 2), new Pos(2, 0, 2)), Waters.around(new Pos(2, 0, 2)).collect(Collectors.toSet()));
		assertTrue(SEA.carries(new Pos(2, 0, 2)));
		for (Pos corner : new Pos[] {new Pos(1, 0, 2), new Pos(4, 0, 2), new Pos(2, 0, 1), new Pos(2, 0, 3)}) assertFalse(SEA.carries(corner), corner + " is on the shore");
	}

	@Test
	void aCornerOfLandIsEnoughToBeInTheWay() {
		assertFalse(Sea.of("~#", "~~").carries(new Pos(1, 0, 1)));
		assertFalse(Sea.of("~~", "#~").carries(new Pos(1, 0, 1)));
	}

	@Test
	void anyOfTheFourCanHaveALilyPad() {
		assertFalse(SEA.hasPads(new Pos(2, 0, 2)));
		assertTrue(SEA.hasPads(new Pos(3, 0, 2)));
	}

	@Test
	void looksAtEachBlockOnlyOnce() {
		AtomicInteger looks = new AtomicInteger();
		Waters waters = ((Waters) (_, _, _) -> {
			looks.incrementAndGet();
			return Water.OPEN;
		}).remembered();
		assertTrue(waters.carries(new Pos(1, 0, 1)));
		assertTrue(waters.carries(new Pos(1, 0, 1)));
		assertEquals(4, looks.get());
	}
}
