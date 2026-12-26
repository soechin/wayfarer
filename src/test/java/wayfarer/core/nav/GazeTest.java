package wayfarer.core.nav;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Way.Spot;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GazeTest {
	@Test
	void onLevelGroundThePlayerLooksStraightAhead() {
		assertEquals(0, settled(way(64, 64, 64, 64, 64, 64, 64, 64)));
	}

	@Test
	void upStairsTheyLookUpAndDownStairsDown() {
		assertEquals(-45, settled(way(64, 65, 66, 67, 68, 69, 70, 71)));
		assertEquals(45, settled(way(71, 70, 69, 68, 67, 66, 65, 64)));
	}

	@Test
	void whatIsFartherAwayDoesNotCountYet() {
		assertEquals(0, settled(way(64, 64, 64, 64, 64, 64, 64, 70)));
	}

	/** Two more steps up, and no more, although they are as steep as stairs. */
	@Test
	void nearTheEndTheLookLevelsOut() {
		assertEquals(-Math.toDegrees(Math.atan2(2, 6)), settled(way(64, 65, 66)), 1e-4);
		assertEquals(0, settled(way(66)));
	}

	@Test
	void theLookTurnsSlowly() {
		Way level = way(64, 64);
		assertEquals(85, Gaze.pitch(level, 90));
		assertEquals(-85, Gaze.pitch(level, -90));
		assertEquals(0, Gaze.pitch(level, 3));
	}

	/** Where the player looks once the look has come to rest. */
	private static float settled(Way way) {
		float pitch = 90;
		for (int i = 0; i < 40; i++) pitch = Gaze.pitch(way, pitch);
		return pitch;
	}

	/** A way with a step at each of these heights. */
	private static Way way(double... heights) {
		List<Spot> spots = new ArrayList<>();
		for (double height : heights) spots.add(new Spot(spots.size(), height, 0));
		return new Way(spots, spots.getLast(), 0, spots.size());
	}
}
