package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Stride.At;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A creeper at 0 0 that is about to explode, which would cost 20 health. */
class BlastTest {
	private static final Blast BLAST = new Blast(0, 0, 15, 20);

	@Test
	void costsLessTheFartherAwayThePlayerIs() {
		assertEquals(20, BLAST.cost(List.of(new At(0, 0))));
		assertEquals(10, BLAST.cost(List.of(new At(3.7, 0))), 1e-9);
		assertEquals(0, BLAST.cost(List.of(new At(0, 8))));
	}

	@Test
	void costsLessThePlayerWhoGetsAwayAtOnce() {
		At near = new At(0, 2);
		At far = new At(0, 5);
		assertTrue(BLAST.cost(List.of(near, far, far)) < BLAST.cost(List.of(near, near, far)));
	}
}
