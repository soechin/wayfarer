package wayfarer.core.others;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.SeenPlayer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssaultsTest {
	private static final int OVER = 300;

	private final Assaults assaults = new Assaults(OVER);

	@Test
	void aFightIsToldOnceAndNotWithEachHit() {
		assertTrue(assaults.begins("Alex", 10, 0));
		assertFalse(assaults.begins("Alex", 10, OVER - 1));
		assertEquals(List.of(), assaults.over(2 * OVER - 2));
		assertTrue(assaults.begins("Sam", 10, OVER));
	}

	@Test
	void afterAWhileWithoutAHitTheNextOneIsAnotherFight() {
		assaults.begins("Alex", 10, 0);
		assertEquals(List.of(), assaults.over(OVER - 1));
		assertEquals(List.of("Alex"), assaults.over(OVER));
		assertEquals(List.of(), assaults.over(OVER));
		assertTrue(assaults.begins("Alex", 10, OVER));
	}

	@Test
	void whoIsDeadOrGoneCanBeAttackedAnew() {
		assaults.begins("Alex", 10, 0);
		assaults.ends("Alex");
		assertTrue(assaults.begins("Alex", 10, 1));
	}

	@Test
	void aFightFarAwayIsNotTold() {
		assertFalse(assaults.begins("Alex", Assaults.NEAR + 0.1, 0));
		assertTrue(assaults.begins("Alex", Assaults.NEAR, 1));
		assertFalse(assaults.begins("Alex", Assaults.NEAR + 0.1, 2));
		assertEquals(List.of("Alex"), assaults.over(2 + OVER));
	}

	@Test
	void saysWhoIsAttackedByWhatAndWhere() {
		SeenPlayer alex = new SeenPlayer("Alex", new SeenPlayer.Where.At(10.5, 64, 0.5), new SeenPlayer.Body(13, 20, false));
		assertEquals("player_attacked name=Alex by=zombie pos=10,64,0 dir=e dist=10 health=13/20 hint=\"to help them, call attack with that mob\"",
			Assaults.matter(alex, "zombie", 0.5, 64, 0.5).line());
	}
}
