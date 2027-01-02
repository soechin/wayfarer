package wayfarer.core.picturing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PictureSizeTest {
	@Test
	void aLargeWindowIsMadeSmallerInTheSameShape() {
		assertEquals(new PictureSize(853, 480), PictureSize.of(1920, 1080));
		assertEquals(new PictureSize(854, 480), PictureSize.of(1708, 960));
		assertEquals(new PictureSize(480, 854), PictureSize.of(960, 1708));
	}

	@Test
	void aSmallOneStaysAsItIs() {
		assertEquals(new PictureSize(320, 240), PictureSize.of(320, 240));
		assertEquals(new PictureSize(854, 480), PictureSize.of(854, 480));
	}

	@Test
	void noSideIsEverNothing() {
		assertEquals(1, PictureSize.of(10_000_000, 1).height());
	}
}
