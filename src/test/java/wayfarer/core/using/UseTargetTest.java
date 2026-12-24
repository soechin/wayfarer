package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UseTargetTest {
	private static final List<String> MILKED = List.of("cow", "goat");
	private static final UseTarget PLACE = new UseTarget(1, 2, 3, null);
	private static final UseTarget COW = new UseTarget(null, null, null, "cow");
	private static final UseTarget NOTHING = new UseTarget(null, null, null, null);

	@Test
	void anItemForPlacesTakesAPosition() {
		assertNull(PLACE.refusal("bone_meal", true, List.of(), null));
	}

	@Test
	void anItemForAnimalsTakesAnAnimalOfThatKind() {
		assertNull(COW.refusal("wheat", false, MILKED, null));
	}

	@Test
	void theKindMayBeWrittenInFull() {
		assertNull(new UseTarget(null, null, null, "minecraft:cow").refusal("wheat", false, MILKED, null));
	}

	@Test
	void anItemForBothTakesEither() {
		assertNull(PLACE.refusal("bucket", true, MILKED, null));
		assertNull(COW.refusal("bucket", true, MILKED, null));
	}

	@Test
	void anItemForPlacesTakesNoAnimal() {
		assertEquals("ERR INVALID_ARGUMENT | bone_meal is not used on cow | hint=give x, y and z of the place that is to change",
			COW.refusal("bone_meal", true, List.of(), null).text());
	}

	@Test
	void anItemForAnimalsTakesNoPosition() {
		assertEquals("ERR INVALID_ARGUMENT | shears is used on an animal, and not on a position | hint=give entity: sheep",
			PLACE.refusal("shears", false, List.of("sheep"), null).text());
	}

	@Test
	void anotherKindOfAnimalIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | shears is not used on cow | hint=give entity: sheep", COW.refusal("shears", false, List.of("sheep"), null).text());
	}

	@Test
	void namesTheToolThatDoesSomethingElseWithTheItem() {
		assertEquals("ERR INVALID_ARGUMENT | carrot is used on an animal, and not on a position"
			+ " | hint=give entity: pig, rabbit; or call place_block for it", PLACE.refusal("carrot", false, List.of("pig", "rabbit"), "place_block").text());
	}

	@Test
	void withoutATargetTheHintNamesAllThatTheItemTakes() {
		assertEquals("ERR INVALID_ARGUMENT | nothing is named to use bucket on"
			+ " | hint=give x, y and z of the place that is to change, or entity: cow, goat", NOTHING.refusal("bucket", true, MILKED, null).text());
	}

	@Test
	void whatIsThrownNeedsNoTarget() {
		assertNull(NOTHING.refusal("ender_eye", true, List.of(), null));
	}

	@Test
	void theHintSaysThatItCanBeThrown() {
		assertEquals("ERR INVALID_ARGUMENT | ender_eye is not used on cow | hint=give x, y and z of the place that is to change, or none of them to throw it",
			COW.refusal("ender_eye", true, List.of(), null).text());
	}

	@Test
	void anyPartOfATargetIsMoreThanNothing() {
		assertTrue(NOTHING.isNothing());
		assertFalse(COW.isNothing());
		assertFalse(new UseTarget(1, null, null, null).isNothing());
		assertFalse(new UseTarget(null, 2, null, null).isNothing());
		assertFalse(new UseTarget(null, null, 3, null).isNothing());
	}

	@Test
	void onlyAWholePositionAloneIsAPlace() {
		assertTrue(new UseTarget(1, 2, 3, null).isPlace());
		assertFalse(new UseTarget(null, 2, 3, null).isPlace());
		assertFalse(new UseTarget(1, null, 3, null).isPlace());
		assertFalse(new UseTarget(1, 2, null, null).isPlace());
		assertFalse(new UseTarget(1, 2, 3, "cow").isPlace());
	}

	@Test
	void twoTargetsAreRefused() {
		assertEquals("ERR INVALID_ARGUMENT | both a position and an entity are named, but bucket is used on one thing"
			+ " | hint=give x, y and z of the place that is to change, or entity: cow, goat",
			new UseTarget(1, null, null, "cow").refusal("bucket", true, MILKED, null).text());
	}

	@Test
	void aPartOfAPositionIsRefused() {
		assertEquals("ERR INVALID_ARGUMENT | the position is incomplete, without x and z | hint=give x, y and z of the place that is to change",
			new UseTarget(null, 2, null, null).refusal("bone_meal", true, List.of(), null).text());
		assertEquals("ERR INVALID_ARGUMENT | the position is incomplete, without y | hint=give x, y and z of the place that is to change",
			new UseTarget(1, null, 3, null).refusal("bone_meal", true, List.of(), null).text());
	}
}
