package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TargetRulesTest {
	@Test
	void boneMealMayBeUsedOnWhatGrows() {
		assertNull(TargetRules.boneMeal("wheat at 1,2,3", true, true));
	}

	@Test
	void boneMealIsNotUsedOnWhatNeverGrows() {
		assertEquals("ERR NOT_ALLOWED | bone_meal does nothing to stone at 1,2,3"
			+ " | hint=use it on something that grows, such as a crop, a sapling or a grass_block",
			TargetRules.boneMeal("stone at 1,2,3", false, false).text());
	}

	@Test
	void boneMealIsNotUsedOnWhatDoesNotGrowNow() {
		assertEquals("ERR NOT_ALLOWED | bone_meal does nothing to wheat at 1,2,3 as it is now"
			+ " | hint=it may be fully grown, or have a block above it; pick another one", TargetRules.boneMeal("wheat at 1,2,3", true, false).text());
	}

	@Test
	void anEyeMayBePutIntoAnEmptyFrame() {
		assertNull(TargetRules.enderEye("end_portal_frame at 1,2,3", true, false));
	}

	@Test
	void anEyeGoesOnlyIntoAFrame() {
		assertEquals("ERR NOT_ALLOWED | an ender_eye goes only into an end_portal_frame, and not into stone at 1,2,3"
			+ " | hint=end_portal_frame blocks are in strongholds", TargetRules.enderEye("stone at 1,2,3", false, false).text());
	}

	@Test
	void aFrameTakesOneEye() {
		assertEquals("ERR NOT_ALLOWED | end_portal_frame at 1,2,3 has an eye already | hint=pick another frame",
			TargetRules.enderEye("end_portal_frame at 1,2,3", true, true).text());
	}
}
