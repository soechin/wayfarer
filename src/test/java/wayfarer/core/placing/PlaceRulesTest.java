package wayfarer.core.placing;

import org.junit.jupiter.api.Test;
import wayfarer.core.placing.PlaceRules.Half;
import wayfarer.core.placing.PlaceRules.Jump;
import wayfarer.core.placing.PlaceRules.Lean;
import wayfarer.core.placing.PlaceRules.Place;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlaceRulesTest {
	private static final String GRAVEL = "gravel at 1,2,3";
	/** A jump against everything that can be wrong with one. */
	private static final Jump BLOCKED = new Jump(true, false, "stone at 1,2,3", "magma_block");

	@Test
	void aBlockThatFitsMayBePlaced() {
		assertNull(PlaceRules.refusal(new Place("dirt", null, false, true, null, null, null, false, null, null, null)));
	}

	@Test
	void aPlaceThatIsTakenIsRefused() {
		assertEquals("stone is already there", PlaceRules.refusal(new Place("dirt", "stone", false, false, null, null, null, false, null, null, null)));
	}

	@Test
	void aPlaceOutsideTheWorldIsRefused() {
		assertEquals("that is outside the world", PlaceRules.refusal(new Place("dirt", null, true, true, null, null, null, false, null, null, null)));
	}

	@Test
	void aBlockGoesWhereThePlayerStandsOnceTheyJump() {
		assertNull(afterAJump(new Jump(true, true, null, null)));
	}

	@Test
	void aPlaceThatThePlayerIsOnlyPartlyInIsRefused() {
		assertEquals("you are partly in that place", afterAJump(new Jump(false, true, null, null)));
	}

	@Test
	void theHintLeadsOutOfAPlaceThatThePlayerIsPartlyInAndElseToAnother() {
		assertEquals("call goto with the pos= of get_status, which takes you out of it, then call it again",
			PlaceRules.hint(jumping(new Jump(false, true, null, null))));
		assertEquals("pick another place", PlaceRules.hint(jumping(new Jump(true, false, null, null))));
	}

	@Test
	void aJumpThatIsTooLowIsRefused() {
		assertEquals("you are in that place, and a jump does not get you out of it", afterAJump(new Jump(true, false, null, null)));
	}

	@Test
	void aJumpIntoSomethingIsRefused() {
		assertEquals("you are in that place, and would jump into lava at 1,2,3", afterAJump(new Jump(true, true, "lava at 1,2,3", null)));
	}

	@Test
	void aJumpOntoABlockThatIsNoFloorIsRefused() {
		assertEquals("you are in that place, and would come down on magma_block", afterAJump(new Jump(true, true, null, "magma_block")));
	}

	@Test
	void aBlockThatDoesNotHoldIsRefused() {
		assertEquals("torch does not hold there; it may need a certain block below or beside it",
			PlaceRules.refusal(new Place("torch", null, false, false, null, null, null, false, null, null, null)));
	}

	@Test
	void whatIsInTheWayOfTheOtherHalfIsNamedWithWhatToDo() {
		Place bed = halved("red_bed", new Half("1,2,3", "dirt", true));
		assertEquals("the other half of red_bed would come to 1,2,3, and dirt is there", PlaceRules.refusal(bed));
		assertEquals("a bed lies the way you look: for one that lies to the north of the place, stand to the south of it; call goto to another side of the place,"
			+ " then call it again", PlaceRules.hint(bed));
		assertEquals("pick a place with room for two blocks above each other", PlaceRules.hint(halved("oak_door", new Half("1,3,2", "dirt", false))));
	}

	@Test
	void theHintIsAboutTheReasonThatIsTold() {
		assertEquals("pick another place", PlaceRules.hint(new Place("red_bed", "stone", false, false, null, null, null, false, null, null, new Half("1,2,3", "dirt", true))));
	}

	private static Place halved(String block, Half half) {
		return new Place(block, null, false, false, null, null, null, false, null, null, half);
	}

	@Test
	void aBlockThatWouldHurtThePlayerIsRefused() {
		assertEquals("you are in that place, and wither_rose would hurt you",
			PlaceRules.refusal(new Place("wither_rose", null, false, true, null, null, "wither_rose", false, null, null, null)));
	}

	@Test
	void aMobInThePlaceMayGoAway() {
		assertNull(PlaceRules.refusal(new Place("dirt", null, false, false, null, null, null, true, null, null, null)));
	}

	@Test
	void aChestThatCannotJoinTheOneBesideItIsToldHowItStaysSingle() {
		String reason = "from where you stand, you do not see the side of the chest at 1,2,3 against which this one becomes the other half of a large chest";
		assertEquals(ToolResult.error(ErrorCode.CANNOT_REACH, reason, "to place it as a single chest, call place_block with chest[type=single]"),
			PlaceRules.staysSingle(WantedBlock.parse("chest"), "1,2,3"));
		assertEquals("to place it as a single chest, call place_block with trapped_chest[facing=north,type=single]",
			PlaceRules.staysSingle(WantedBlock.parse("trapped_chest[facing=north]"), "1,2,3").hint());
	}

	@Test
	void aBlockGoesWhereThePlayerSeesItsPlaceFromTheEdge() {
		assertNull(fromTheEdge(new Lean(null, false)));
	}

	@Test
	void leaningOutIntoSomethingIsRefused() {
		assertEquals("you would have to lean out over the edge to see where to place it, and into lava at 1,2,3",
			fromTheEdge(new Lean("lava at 1,2,3", false)));
	}

	@Test
	void aBlockThatThePlayerWouldLeanIntoIsRefused() {
		assertEquals("you would have to lean out over the edge to see where to place it, and be in the way yourself",
			fromTheEdge(new Lean(null, true)));
	}

	@Test
	void aFloorThatWouldGiveWayIsRefused() {
		assertEquals("gravel at 1,2,3 would give way under you",
			PlaceRules.refusal(new Place("torch", null, false, true, null, null, null, false, GRAVEL, "sand at 1,5,3", null)));
	}

	@Test
	void whatWouldFallOnThePlayerIsRefused() {
		assertEquals("gravel at 1,2,3 would fall on you", PlaceRules.refusal(new Place("dirt", null, false, true, null, null, null, false, null, GRAVEL, null)));
	}

	@Test
	void aJumpAndLeaningOutAreNoReasonToLetSomethingFall() {
		String reason = "gravel at 1,2,3 would fall on you";
		assertEquals(reason, PlaceRules.refusal(new Place("dirt", null, false, false, new Jump(true, true, null, null), null, null, false, null, GRAVEL, null)));
		assertEquals(reason, PlaceRules.refusal(new Place("dirt", null, false, true, null, new Lean(null, false), null, false, null, GRAVEL, null)));
	}

	@Test
	void theFirstRuleThatAppliesIsTheReason() {
		assertEquals("stone is already there", PlaceRules.refusal(new Place("dirt", "stone", true, false, BLOCKED, null, null, true, null, GRAVEL, null)));
		assertEquals("that is outside the world", PlaceRules.refusal(new Place("dirt", null, true, false, BLOCKED, null, null, true, null, GRAVEL, null)));
		assertEquals(afterAJump(new Jump(true, false, null, null)), PlaceRules.refusal(new Place("dirt", null, false, false, BLOCKED, null, null, true, null, GRAVEL, null)));
		assertEquals(afterAJump(new Jump(true, true, "stone at 1,2,3", null)), afterAJump(new Jump(true, true, "stone at 1,2,3", "magma_block")));
		assertEquals("you are in that place, and powder_snow would hurt you",
			PlaceRules.refusal(new Place("powder_snow_bucket", null, false, true, null, new Lean(null, true), "powder_snow", false, GRAVEL, GRAVEL, null)));
		assertEquals(fromTheEdge(new Lean("lava at 1,2,3", false)),
			PlaceRules.refusal(new Place("dirt", null, false, true, null, new Lean("lava at 1,2,3", true), null, false, null, GRAVEL, null)));
	}

	private static String fromTheEdge(Lean lean) {
		return PlaceRules.refusal(new Place("dirt", null, false, true, null, lean, null, false, null, null, null));
	}

	private static String afterAJump(Jump jump) {
		return PlaceRules.refusal(jumping(jump));
	}

	private static Place jumping(Jump jump) {
		return new Place("dirt", null, false, false, jump, null, null, false, null, null, null);
	}
}
