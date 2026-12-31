package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class VoyageTest {
	private static final Pos SHORE = new Pos(200, 1, 0);

	/** Straight to the east. */
	private static Voyage of(int from, int to) {
		return over(IntStream.rangeClosed(from, to).mapToObj(x -> new Pos(x, 0, 0)).toList());
	}

	private static Voyage over(List<Pos> corners) {
		return new Voyage(new Voyage.Start(corners.getFirst(), null, 0), corners, Voyage.End.SHORE, SHORE);
	}

	@Test
	void aShortOneIsTakenAsAWhole() {
		Voyage voyage = of(0, 20);
		assertSame(voyage, voyage.part(new Goal(200, null, 0), 20, 200));
	}

	@Test
	void aLongOneEndsOnTheWay() {
		Voyage part = of(0, 199).part(new Goal(200, null, 0), Voyage.FARTHEST, 200);
		assertEquals(new Pos(128, 0, 0), part.last());
		assertEquals(Voyage.End.PART, part.end());
		assertNull(part.shore());
	}

	/** Otherwise two calls could lead back and forth. */
	@Test
	void aPartEndsNearerToTheTargetThanThePlayerWas() {
		Voyage away = of(0, 199);
		assertSame(away, away.part(new Goal(-50, null, 0), Voyage.FARTHEST, 50));
		assertEquals(new Pos(111, 0, 0), away.part(new Goal(200, null, 0), 10, 90).last());
	}

	/** Otherwise they would get out in the middle of the water. */
	@Test
	void oneThatIsCutShortEndsAtNoShore() {
		Voyage cut = of(0, 20).cutShort();
		assertEquals(Voyage.End.PART, cut.end());
		assertNull(cut.shore());
	}
}
