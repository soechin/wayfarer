package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeysTest {
	private static final int SOUTH = 0;
	private static final int WEST = 90;

	@Test
	void leadWhereThePlayerLooksOrToASideOfIt() {
		assertWay(0, 1, Keys.FORWARD, SOUTH);
		assertWay(1, 0, Keys.LEFT, SOUTH);
		assertWay(0, -1, Keys.BACK, SOUTH);
		assertWay(-1, 0, Keys.RIGHT, SOUTH);
		assertWay(-1, 0, Keys.FORWARD, WEST);
		assertWay(0, 1, Keys.LEFT, WEST);
	}

	@Test
	void twoTogetherLeadInBetweenAndNoFarther() {
		double part = Math.sqrt(0.5);
		assertWay(part, part, Keys.FORWARD_LEFT, SOUTH);
		assertWay(-part, part, Keys.FORWARD_RIGHT, SOUTH);
		assertWay(part, -part, Keys.BACK_LEFT, SOUTH);
		assertWay(-part, -part, Keys.BACK_RIGHT, SOUTH);
	}

	@Test
	void noneLeadsNowhere() {
		assertWay(0, 0, Keys.NONE, WEST);
	}

	@Test
	void tellWhichOnesToPress() {
		assertEquals(1, Keys.FORWARD_LEFT.ahead());
		assertEquals(1, Keys.FORWARD_LEFT.left());
		assertEquals(-1, Keys.BACK_RIGHT.ahead());
		assertEquals(-1, Keys.BACK_RIGHT.left());
	}

	private static void assertWay(double x, double z, Keys keys, double yaw) {
		assertEquals(x, keys.x(yaw), 1e-9, keys + ", x");
		assertEquals(z, keys.z(yaw), 1e-9, keys + ", z");
	}
}
