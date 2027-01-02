package wayfarer.core.picturing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PictureTargetTest {
	private static final Pos MIDDLE = new Pos(1, 2, 3);

	@Test
	void withoutUpItIsFromTheEyes() {
		assertEquals(new PictureTarget(MIDDLE, 0), PictureTarget.of(MIDDLE, null));
		assertFalse(PictureTarget.of(MIDDLE, null).isFromAbove());
		assertFalse(PictureTarget.of(MIDDLE, 0).isFromAbove());
		assertTrue(PictureTarget.of(MIDDLE, 1).isFromAbove());
	}

	@Test
	void theCameraGoesUpOnlySoFarAndNeverDown() {
		assertNull(PictureTarget.of(MIDDLE, 0).refusal());
		assertNull(PictureTarget.of(MIDDLE, 64).refusal());
		assertEquals("ERR INVALID_ARGUMENT | up must be 0 to 64", PictureTarget.of(MIDDLE, 65).refusal().text());
		assertEquals("ERR INVALID_ARGUMENT | up must be 0 to 64", PictureTarget.of(MIDDLE, -1).refusal().text());
	}

	@Test
	void aBlockInPlaceOfTheCameraIsNamed() {
		assertEquals("ERR NOT_ALLOWED | the camera would be inside stone | hint=call take_picture again with another up; without up, the picture is from your eyes",
			PictureTarget.blocked("stone").text());
	}
}
