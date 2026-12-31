package wayfarer.core.respawning;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeathNewsTest {
	private static final String DIM = "minecraft:overworld";
	private static final String LIES = " hint=\"when health=0, call respawn first; call get_status to see what you still have; the rest of what you carried lies at pos= in the dimension dim=, and disappears after 5"
		+ " minutes, which pass only while a player is near: go there with goto, first through a portal with enter_portal when you are in another dimension\"";
	private final DeathNews news = new DeathNews();

	@Test
	void aDeathIsToldOnce() {
		assertEquals(List.of(), news.take());
		news.died(new DeathCause("mob", "zombie"), DIM, "1,2,3");
		assertEquals(List.of("died of=mob killer=zombie dim=minecraft:overworld pos=1,2,3" + LIES), news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void itIsAlsoToldWithoutACause() {
		news.died(new DeathCause(null, null), DIM, "1,2,3");
		assertEquals(List.of("died dim=minecraft:overworld pos=1,2,3" + LIES), news.take());
	}

	@Test
	void onlyTheLastOfSeveralIsTold() {
		news.died(new DeathCause("lava", null), DIM, "1,2,3");
		news.died(new DeathCause("fall", null), DIM, "4,5,6");
		assertEquals(List.of("died of=fall dim=minecraft:overworld pos=4,5,6" + LIES), news.take());
	}

	@Test
	void nothingIsToldOnceItIsForgotten() {
		news.died(new DeathCause("lava", null), DIM, "1,2,3");
		news.forget();
		assertEquals(List.of(), news.take());
	}
}
