package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Stride.At;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static wayfarer.core.attacking.Fights.path;

/** A creeper 3 blocks to the south of the player explodes in 10 ticks, and costs 10 health less one for each block. */
class BlastTest {
	private static final Blast BLAST = new Blast(0, 10, far -> 10 - far);
	private static final Path STANDING = path(0, 20);

	@Test
	void costsWhatItDoesWhereThePlayerIsThen() {
		Blow blow = BLAST.blows(STANDING, creeper(), Hits.NEVER).getFirst();
		assertEquals(11, blow.tick(), "a tick later than it is told to be, because that is seen late");
		assertEquals(10 - 3, blow.damage());
		assertTrue(blow.stops());
		assertEquals(10 - 3 - 11 * 0.2, BLAST.blows(path(-0.2, 20), creeper(), Hits.NEVER).getFirst().damage(), 1e-9);
	}

	@Test
	void doesNotComeToItWhenThePlayerHasGotAwayOrItIsDead() {
		assertEquals(List.of(), BLAST.blows(path(-0.5, 20), creeper(), Hits.NEVER));
		assertEquals(List.of(), BLAST.blows(STANDING, creeper(), 10));
		assertEquals(1, BLAST.blows(STANDING, creeper(), 11).size(), "too late");
	}

	@Test
	void whatIsLaterThanThePathGoesDoesNotMatterYet() {
		assertEquals(1, BLAST.blows(path(0, 11), creeper(), Hits.NEVER).size());
		assertEquals(List.of(), BLAST.blows(path(0, 10), creeper(), Hits.NEVER));
	}

	/** Otherwise there would always be time to go a moment later, until there is none. */
	@Test
	void itIsBetterToGetAwayAtOnceThanAtTheLastMoment() {
		assertEquals(3 - 7.4, BLAST.room(STANDING, creeper()), 1e-9);
		Path early = new Path(new At(0, 0), IntStream.rangeClosed(1, 20).mapToObj(t -> new At(0, t < 3 ? 0 : -5)).toList());
		Path late = new Path(new At(0, 0), IntStream.rangeClosed(1, 20).mapToObj(t -> new At(0, t < 9 ? 0 : -5)).toList());
		assertTrue(BLAST.room(early, creeper()) > BLAST.room(late, creeper()));
		assertEquals(0, BLAST.room(path(-9, 20), creeper()), "it leaves them alone");
	}

	private static List<Pursuit> creeper() {
		return Collections.nCopies(21, Pursuit.walking(Fights.ZOMBIE.standing(), new At(0, 3), new At(0, 0)));
	}
}
