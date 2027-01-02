package wayfarer.core.picturing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.DayTime;
import wayfarer.core.observe.Sky;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShotTest {
	private static final Sky NIGHT = new Sky(DayTime.NIGHT, Sky.Weather.RAIN);
	/** From 20 blocks above the eyes. */
	private static final View VIEW = new View(0.5, 85.6, 0.5, new Pos(0, 64, -20));

	@Test
	void tellsWhereThePlayerStandsWhereTheCameraLooksAndTheTime() {
		assertEquals("OK pos=0,64,0 dir=n dist=29 time=night weather=rain", shot(false, NIGHT, true, true));
	}

	@Test
	void tellsWhereTheCameraIsWhenItIsAbove() {
		assertEquals("OK pos=0,64,0 camera=0,85,0 dir=n dist=29 time=night weather=rain", shot(true, NIGHT, true, true));
	}

	@Test
	void outsideTheOverworldThereIsNeitherTimeNorWeather() {
		assertEquals("OK pos=0,64,0 dir=n dist=29", shot(false, null, true, true));
	}

	@Test
	void tellsWhatIsMissing() {
		assertEquals("OK pos=0,64,0 dir=n dist=29 incomplete=true hint=\"parts of the land are missing in the picture: call take_picture again with the same arguments\"",
			shot(false, null, true, false));
		String far = " hint=\"the game has not loaded the block in the middle of the picture: go closer to it with goto, then call take_picture again\"";
		assertEquals("OK pos=0,64,0 dir=n dist=29 not_loaded=true" + far, shot(false, null, false, true));
		assertEquals("OK pos=0,64,0 dir=n dist=29 not_loaded=true incomplete=true" + far, shot(false, null, false, false));
	}

	private static String shot(boolean above, Sky sky, boolean loaded, boolean complete) {
		return new Shot("0,64,0", VIEW, above, sky, loaded, complete).text();
	}
}
