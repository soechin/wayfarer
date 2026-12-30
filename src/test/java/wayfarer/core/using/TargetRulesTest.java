package wayfarer.core.using;

import org.junit.jupiter.api.Test;
import wayfarer.core.result.NextStep;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TargetRulesTest {
	@Test
	void saysWhatAToolIsForWhenItDoesNothing() {
		assertEquals("ERR NOT_ALLOWED | stone_hoe does nothing to stone at 1,2,3"
			+ " | hint=use it on another block: a hoe makes farmland of dirt, grass_block and dirt_path, and dirt of coarse_dirt and rooted_dirt",
			TargetRules.transform("stone_hoe", "stone at 1,2,3", null, false).text());
		assertEquals("ERR NOT_ALLOWED | honeycomb does nothing to stone at 1,2,3 | hint=use it on another block: honeycomb waxes copper that has no wax yet",
			TargetRules.transform("honeycomb", "stone at 1,2,3", null, false).text());
		assertEquals("ERR NOT_ALLOWED | shears does nothing to stone at 1,2,3 | hint=use it on something else: shears carve a pumpkin, take the wool of a sheep, and take honeycomb out of a full beehive or bee_nest",
			TargetRules.transform("shears", "stone at 1,2,3", null, false).text());
	}

	@Test
	void anotherItemThatDoesNothingIsForAnotherBlock() {
		assertEquals("ERR NOT_ALLOWED | sandpaper does nothing to stone at 1,2,3 | hint=use it on another block",
			TargetRules.transform("sandpaper", "stone at 1,2,3", null, false).text());
	}

	@Test
	void namesWhatLiesOnTheGround() {
		assertEquals("ERR NOT_ALLOWED | stone_hoe does nothing to dirt at 1,2,3 with short_grass at 1,3,3 on it"
			+ " | hint=break that first, or pick another block",
			TargetRules.transform("stone_hoe", "dirt at 1,2,3", "short_grass at 1,3,3", true).text());
	}

	@Test
	void doesNotSendToBreakWhatThePlayerMayNot() {
		assertEquals("ERR NOT_ALLOWED | stone_hoe does nothing to dirt at 1,2,3 with water at 1,3,3 on it | hint=pick another block",
			TargetRules.transform("stone_hoe", "dirt at 1,2,3", "water at 1,3,3", false).text());
	}

	@Test
	void aToolThatDoesNothingFromBelowNeedsAnotherSide() {
		assertEquals("ERR CANNOT_REACH | stone_hoe does nothing to the bottom of dirt at 1,2,3, and you see too little of its other sides"
			+ " | hint=" + NextStep.from("a place from which you see its top"), TargetRules.notFromBelow("stone_hoe", "dirt at 1,2,3").text());
	}

	@Test
	void aComposterTakesPlants() {
		assertNull(TargetRules.composter("wheat_seeds", "composter at 1,2,3", true));
	}

	@Test
	void aComposterTakesNothingElse() {
		assertEquals("ERR NOT_ALLOWED | stick does nothing to composter at 1,2,3 | hint=use a plant on it, such as wheat_seeds, a sapling or leaves; once it is full"
			+ " (level=8), any item gets the bone meal out", TargetRules.composter("stick", "composter at 1,2,3", false).text());
	}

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
			+ " | hint=pick another one; this one may be fully grown, or have a block above it", TargetRules.boneMeal("wheat at 1,2,3", true, false).text());
	}

	@Test
	void anEyeMayBePutIntoAnEmptyFrame() {
		assertNull(TargetRules.enderEye("end_portal_frame at 1,2,3", true, false));
	}

	@Test
	void anEyeGoesOnlyIntoAFrame() {
		assertEquals("ERR NOT_ALLOWED | an ender_eye goes only into an end_portal_frame, and not into stone at 1,2,3"
			+ " | hint=look for end_portal_frame with find_blocks; they are in strongholds", TargetRules.enderEye("stone at 1,2,3", false, false).text());
	}

	@Test
	void aFrameTakesOneEye() {
		assertEquals("ERR NOT_ALLOWED | end_portal_frame at 1,2,3 has an eye already | hint=pick another frame",
			TargetRules.enderEye("end_portal_frame at 1,2,3", true, true).text());
	}
}
