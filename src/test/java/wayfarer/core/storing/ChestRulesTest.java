package wayfarer.core.storing;

import org.junit.jupiter.api.Test;
import wayfarer.core.items.Stack;
import wayfarer.core.items.Stack.Part;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ToolResult;
import wayfarer.core.storing.ChestRules.Choice;
import wayfarer.core.storing.ChestRules.Load;
import wayfarer.core.storing.ChestRules.Moved;
import wayfarer.core.storing.ChestRules.Outcome;
import wayfarer.core.storing.ChestRules.Room;
import wayfarer.core.storing.ChestRules.Way;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChestRulesTest {
	private static final String CHEST = "chest at 1,2,3";
	private static final List<Stack> STACKS = List.of(stack("dirt", 64), stack("bread", 5), stack("dirt", 10), new Stack("bow", 1, 0, 9),
		new Stack("bow", 1, 1, 300));

	@Test
	void aChestThatOpensAndThatNobodyGuardsIsNotRefused() {
		assertNull(ChestRules.refusal(CHEST, null, List.of()));
	}

	@Test
	void aLidThatCannotOpenIsRefused() {
		assertEquals("ERR NOT_ALLOWED | stone at 1,3,3 keeps the chest at 1,2,3 shut | hint=get that out of the way first, or use another chest",
			ChestRules.refusal(CHEST, "stone at 1,3,3", List.of()).text());
	}

	@Test
	void piglinsThatWouldSeeItAreNamed() {
		assertEquals("ERR NOT_ALLOWED | opening the chest at 1,2,3 angers the piglins that see you: piglin n=2 pos=5,2,3 dir=e dist=4"
			+ " | hint=place blocks with place_block so that they no longer see you,"
			+ " or call chest again when get_surroundings no longer lists them",
			ChestRules.refusal(CHEST, null, List.of("piglin n=2 pos=5,2,3 dir=e dist=4")).text());
	}

	@Test
	void withoutANumberAllOfEachItemGoes() {
		Choice choice = choose(Way.PUT, null, "dirt", "bread");
		assertNull(choice.answer());
		assertEquals(List.of(new Load("dirt", List.of(new Part(2, 10), new Part(0, 64))), new Load("bread", List.of(new Part(1, 5)))), choice.loads());
		assertEquals(74, choice.loads().getFirst().count());
	}

	@Test
	void withANumberJustSoManyGo() {
		assertEquals(List.of(new Load("dirt", List.of(new Part(2, 10), new Part(0, 2)))), choose(Way.TAKE, 12, "dirt").loads());
		assertEquals(74, choose(Way.TAKE, 74, "dirt").loads().getFirst().count());
	}

	@Test
	void theWorstIsPutInAndTheBestIsTakenOut() {
		assertEquals(List.of(new Load("bow", List.of(new Part(3, 1)))), choose(Way.PUT, 1, "bow").loads());
		assertEquals(List.of(new Load("bow", List.of(new Part(4, 1)))), choose(Way.TAKE, 1, "bow").loads());
	}

	@Test
	void whatIsNotThereIsNamed() {
		assertRefused("ERR NO_ITEM | you carry no sand or clay in the inventory | hint=call get_status to see what you carry",
			choose(Way.PUT, null, "sand", "dirt", "clay"));
		assertRefused("ERR NO_ITEM | there is no sand in the chest at 1,2,3 | hint=call chest with only the position to see what is in it",
			choose(Way.TAKE, 3, "sand"));
	}

	@Test
	void whenThereAreTooFewNoneGoes() {
		assertRefused("ERR NO_ITEM | you carry only 74 dirt | hint=leave out count to put in all of it", choose(Way.PUT, 75, "dirt"));
		assertRefused("ERR NO_ITEM | the chest at 1,2,3 has only 5 bread | hint=leave out count to take all of it", choose(Way.TAKE, 6, "bread"));
	}

	@Test
	void whatAChestDoesNotTakeIsNamed() {
		assertNull(ChestRules.notTaken(CHEST, List.of()));
		assertEquals("ERR NOT_ALLOWED | the shulker_box at 1,2,3 does not take shulker_box or red_shulker_box | hint=put it into another kind of chest",
			ChestRules.notTaken("shulker_box at 1,2,3", List.of("shulker_box", "red_shulker_box")).text());
	}

	@Test
	void whatFitsIsNotRefused() {
		assertNull(ChestRules.tooFull(Way.PUT, CHEST, List.of(new Room("dirt", 74, 74), new Room("bread", 5, 5))));
	}

	@Test
	void withoutRoomTheReasonSaysHowMuchThereIs() {
		List<Room> rooms = List.of(new Room("dirt", 74, 64), new Room("clay", 3, 3), new Room("bread", 5, 0));
		assertEquals("ERR NOT_ALLOWED | the chest at 1,2,3 has room for only 64 of 74 dirt, 0 of 5 bread"
			+ " | hint=put in fewer, take something out first, or use another chest", ChestRules.tooFull(Way.PUT, CHEST, rooms).text());
		assertEquals("ERR NOT_ALLOWED | you have room for only 64 of 74 dirt, 0 of 5 bread"
			+ " | hint=take fewer, or put in, place or drop something you carry first", ChestRules.tooFull(Way.TAKE, CHEST, rooms).text());
	}

	@Test
	void aLookListsWhatIsInIt() {
		List<ItemList.Item> items = List.of(new ItemList.Item("dirt", 64, null, ItemList.Place.INVENTORY),
			new ItemList.Item("bow", 1, 9, ItemList.Place.INVENTORY), new ItemList.Item("dirt", 10, null, ItemList.Place.INVENTORY));
		assertEquals(ToolResult.ok("OK chest_free=51 free=30 other_half=1,2,4\nitems\n- dirt n=74\n- bow uses=9"),
			ChestRules.looked("1,2,4", 51, 30, items));
		assertEquals(ToolResult.ok("OK chest_free=27 free=30\nitems none=true"), ChestRules.looked(null, 27, 30, List.of()));
	}

	@Test
	void theReplyTellsWhatWasMovedAndWhatIsCarriedNow() {
		List<Moved> moved = List.of(new Moved("dirt", 12, 62), new Moved("bread", 5, 0));
		assertEquals(ToolResult.ok("OK chest_free=25 free=31\nput\n- dirt n=12 carry=62\n- bread n=5 carry=0"), ChestRules.moved(Way.PUT, 25, 31, moved));
		assertEquals(ToolResult.ok("OK chest_free=25 free=31\ntook\n- dirt n=12 carry=62\n- bread n=5 carry=0"), ChestRules.moved(Way.TAKE, 25, 31, moved));
	}

	@Test
	void whatIsOnlyMissingOrTooManyOnOneSideIsNotPutBack() {
		assertEquals(0, new Outcome("dirt", 10, 0, 0).back());
		assertEquals(0, new Outcome("dirt", 10, 4, 0).back(), "picked up");
		assertEquals(0, new Outcome("dirt", 10, 0, 4).back(), "taken by a hopper");
		assertEquals(0, new Outcome("dirt", 10, -2, 4).back());
		assertEquals(4, new Outcome("dirt", 10, 4, 6).back());
		assertEquals(4, new Outcome("dirt", 10, 6, 4).back());
		assertEquals(10, new Outcome("dirt", 10, 12, 11).back(), "no more than went");
	}

	@Test
	void whatWasTakenBeforeThePlayerCouldIsNotTakenOut() {
		assertEquals(10, new Outcome("dirt", 10, 0, 0).went(Way.TAKE));
		assertEquals(9, new Outcome("dirt", 10, 0, 1).went(Way.TAKE));
		assertEquals(10, new Outcome("dirt", 10, 0, -5).went(Way.TAKE), "picked up");
		assertEquals(0, new Outcome("dirt", 10, 0, 12).went(Way.TAKE));
	}

	@Test
	void whatAHopperTakesOutOfTheChestWasPutInAllTheSame() {
		assertEquals(10, new Outcome("dirt", 10, 0, 1).went(Way.PUT));
		assertEquals(7, new Outcome("dirt", 10, 3, 4).went(Way.PUT));
	}

	@Test
	void anErrorSaysWhatIsPutBackAndWhatIsNot() {
		assertEquals("the server put the items back", ChestRules.putBack(Way.PUT, List.of(new Outcome("dirt", 10, 10, 10), new Outcome("clay", 2, 2, 2))));
		List<Outcome> some = List.of(new Outcome("dirt", 10, 10, 10), new Outcome("clay", 5, 2, 2), new Outcome("sand", 4, 0, 0));
		assertEquals("the server put back 10 dirt, 2 clay, but not 3 clay, 4 sand, which the chest has now", ChestRules.putBack(Way.PUT, some));
		assertEquals("the server put back 10 dirt, 2 clay, but not 3 clay, 4 sand, which you carry now", ChestRules.putBack(Way.TAKE, some));
	}

	@Test
	void anErrorAfterTheMoveSaysWhatWasMoved() {
		assertEquals("before that you put in 74 dirt, 5 bread, which the server has not confirmed: look into it with chest before you do that again",
			ChestRules.unconfirmed(Way.PUT, choose(Way.PUT, null, "dirt", "bread").loads()));
		assertEquals("before that you took out 12 dirt, which the server has not confirmed: look into it with chest before you do that again",
			ChestRules.unconfirmed(Way.TAKE, choose(Way.TAKE, 12, "dirt").loads()));
		assertNull(ChestRules.unconfirmed(Way.PUT, List.of()));
		assertNull(ChestRules.unconfirmed(null, List.of()));
	}

	private static void assertRefused(String expected, Choice choice) {
		assertEquals(expected, choice.answer().text());
		assertEquals(List.of(), choice.loads());
	}

	private static Choice choose(Way way, Integer count, String... items) {
		return ChestRules.choose(way, CHEST, List.of(items), count, STACKS);
	}

	private static Stack stack(String id, int count) {
		return new Stack(id, count, 0, null);
	}
}
