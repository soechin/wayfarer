package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.SpawnLight.Dark;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpawnLightTest {
	/** Of vanilla, as the data of its dimension types has it. */
	private static final SpawnLight OVERWORLD = new SpawnLight(0, 7);
	private static final SpawnLight NETHER = new SpawnLight(15, 7);
	private static final SpawnLight END = new SpawnLight(0, 15);

	@Test
	void withoutAnyLightItIsAlwaysDark() {
		assertEquals(Dark.ALWAYS, OVERWORLD.in(0, 0));
	}

	@Test
	void theFaintestLightOfABlockKeepsMonstersAway() {
		assertEquals(Dark.NEVER, OVERWORLD.in(1, 0));
	}

	@Test
	void aLittleDaylightDoesNot() {
		assertEquals(Dark.ALWAYS, OVERWORLD.in(0, 7));
		assertEquals(Dark.AT_NIGHT, OVERWORLD.in(0, 8));
	}

	@Test
	void theOpenIsDarkOnlyAtNight() {
		assertEquals(Dark.AT_NIGHT, OVERWORLD.in(0, 15));
	}

	@Test
	void aTorchLightsTheOpenAtNight() {
		assertEquals(Dark.NEVER, OVERWORLD.in(1, 15));
	}

	@Test
	void inTheNetherTheLightOfABlockHasToBeStronger() {
		assertEquals(Dark.ALWAYS, NETHER.in(7, 0));
		assertEquals(Dark.NEVER, NETHER.in(8, 0));
	}

	@Test
	void theSkyOfTheEndKeepsNoneAway() {
		assertEquals(Dark.ALWAYS, END.in(0, 15));
		assertEquals(Dark.NEVER, END.in(1, 15));
	}

	@Test
	void whereMonstersNeedItDarkerTheNightCanBeTooBright() {
		assertEquals(Dark.NEVER, new SpawnLight(0, 3).in(0, 15));
	}
}
