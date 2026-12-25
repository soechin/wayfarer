package wayfarer.core.cutting;

import org.junit.jupiter.api.Test;
import wayfarer.core.cutting.CutOrder.Cut;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CutRulesTest {
	private static final Cut SLABS = new Cut("stone_slab", 2);
	private static final List<Cut> CUTS = List.of(new Cut("stone_stairs", 1), SLABS);
	private static final CutOrder ORDER = new CutOrder("stone", 5, SLABS);

	@Test
	void whatAStonecutterDoesNotCutIsRefused() {
		String answer = "ERR NO_RECIPE | a stonecutter makes nothing out of dirt"
			+ " | hint=call craft for this one; a stonecutter takes for example stone, bricks, copper, concrete and packed_ice";
		assertEquals(answer, CutRules.unfit("dirt", null, List.of()).text());
		assertEquals(answer, CutRules.unfit("dirt", "stone_slab", List.of()).text());
	}

	@Test
	void whatItDoesNotMakeOfTheBlockIsRefused() {
		assertEquals("ERR NO_RECIPE | a stonecutter does not make oak_slab out of stone | hint=call cut_stone without result to see what it makes of stone",
			CutRules.unfit("stone", "oak_slab", CUTS).text());
		assertNull(CutRules.unfit("stone", "stone_slab", CUTS));
		assertNull(CutRules.unfit("stone", null, CUTS));
	}

	@Test
	void theListIsInOrderAndTellsHowManyComeOutOfOne() {
		assertEquals("OK item=stone carried=64\nresults\n- stone_slab n=2\n- stone_stairs n=1", CutRules.listed("stone", 64, CUTS).text());
	}

	@Test
	void fewerBlocksThanOrderedAreRefused() {
		String hint = " | hint=cut fewer, or get more first; blocks with a name do not count";
		assertEquals("ERR NO_ITEM | you carry no stone in the inventory that may be cut" + hint, CutRules.tooLittle(ORDER, 0).text());
		assertEquals("ERR NO_ITEM | you carry only 4 of 5 stone" + hint, CutRules.tooLittle(ORDER, 4).text());
		assertNull(CutRules.tooLittle(ORDER, 5));
	}

	@Test
	void everythingThatComesOutNeedsRoom() {
		assertEquals("ERR NOT_ALLOWED | you have room for only 9 of 10 stone_slab | hint=cut fewer, or put in, place or drop something you carry first",
			CutRules.noRoom(ORDER, 9).text());
		assertNull(CutRules.noRoom(ORDER, 10));
	}

	@Test
	void theReplyTellsWhatWasMadeAndWhatIsLeft() {
		assertEquals("OK made=stone_slab n=10 carry=12 cut=stone used=5 left=59", CutRules.done(ORDER, 12, 59).text());
	}

	@Test
	void whatTheServerHasNotCutIsTold() {
		assertEquals("ERR NOT_CUT | the server did not do it, so nothing is cut; it may not allow it | hint=call get_status to see what you carry",
			CutRules.partly(ORDER, 0).text());
		assertEquals("ERR NOT_CUT | only 3 of 5 stone are cut, into 6 stone_slab, because you picked up something and there was no room any more; "
			+ "some of it may lie on the ground | hint=make room with drop, then call cut_stone for the rest", CutRules.partly(ORDER, 3).text());
	}

	@Test
	void whatFellOnTheGroundIsTold() {
		assertEquals(1, CutRules.fallen(ORDER, 5, 9));
		assertEquals(2, CutRules.fallen(ORDER, 3, 4));
		assertEquals(0, CutRules.fallen(ORDER, 5, 10));
		assertEquals(0, CutRules.fallen(ORDER, 5, 11));
		assertEquals("ERR NOT_CUT | 5 stone became 10 stone_slab, but you picked up something and there was no room any more for 1 of them, "
			+ "which fell on the ground | hint=make room with drop, then call get_surroundings to see where it lies, and go there with goto to pick it up", CutRules.fell(ORDER, 1).text());
		assertNull(CutRules.fell(ORDER, 0));
	}

	@Test
	void anErrorAfterTakingItSaysWhatIsKnown() {
		assertEquals("you took the stone_slab, so it may be done already; it is not if you still carry 64 stone", CutRules.unconfirmed(ORDER, 64));
		assertEquals("before that 5 stone became 10 stone_slab", CutRules.confirmed(ORDER, 5, 0));
		assertEquals("before that 5 stone became 10 stone_slab, but you picked up something and there was no room any more for 1 of them, "
			+ "which fell on the ground", CutRules.confirmed(ORDER, 5, 1));
		assertNull(CutRules.confirmed(ORDER, 0, 0));
	}
}
