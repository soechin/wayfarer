package wayfarer.core.picturing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ViewTest {
	@Test
	void turnsToTheMiddleOfTheBlockAsMinecraftCounts() {
		look(0, 0, "s", 0, 64, 9);
		look(90, 0, "w", -9, 64, 0);
		look(-90, 0, "e", 9, 64, 0);
		look(-180, 0, "n", 0, 64, -9);
		look(-45, 0, "se", 9, 64, 9);
	}

	@Test
	void looksDownAndUp() {
		look(0, 45, "s", 0, 55, 9);
		look(0, -45, "s", 0, 73, 9);
	}

	@Test
	void straightDownAndUpTheTopIsNorth() {
		look(-180, 90, "n", 0, 55, 0);
		look(-180, -90, "n", 0, 73, 0);
	}

	@Test
	void countsTheWayToTheMiddleOfTheBlock() {
		assertEquals(3, new View(0.5, 64.5, 0.5, new Pos(1, 66, 2)).distance(), 1e-9);
	}

	/** From the middle of the block 0,64,0. */
	private static void look(double yaw, double pitch, String direction, int x, int y, int z) {
		View view = new View(0.5, 64.5, 0.5, new Pos(x, y, z));
		assertEquals(yaw, view.yaw(), 1e-9);
		assertEquals(pitch, view.pitch(), 1e-9);
		assertEquals(direction, view.direction());
	}
}
