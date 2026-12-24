package wayfarer.core.respawning;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeathNewsTest {
	private static final String DIM = "minecraft:overworld";
	private final DeathNews news = new DeathNews();

	@Test
	void aDeathIsToldOnce() {
		assertEquals(List.of(), news.take());
		news.died(new DeathCause("mob", "zombie"), DIM, "1,2,3");
		assertEquals(List.of("died of=mob killer=zombie dim=minecraft:overworld pos=1,2,3"), news.take());
		assertEquals(List.of(), news.take());
	}

	@Test
	void itIsAlsoToldWithoutACause() {
		news.died(new DeathCause(null, null), DIM, "1,2,3");
		assertEquals(List.of("died dim=minecraft:overworld pos=1,2,3"), news.take());
	}

	@Test
	void onlyTheLastOfSeveralIsTold() {
		news.died(new DeathCause("lava", null), DIM, "1,2,3");
		news.died(new DeathCause("fall", null), DIM, "4,5,6");
		assertEquals(List.of("died of=fall dim=minecraft:overworld pos=4,5,6"), news.take());
	}

	@Test
	void nothingIsToldOnceItIsForgotten() {
		news.died(new DeathCause("lava", null), DIM, "1,2,3");
		news.forget();
		assertEquals(List.of(), news.take());
	}
}
