package wayfarer.core.smelting;

import org.junit.jupiter.api.Test;
import wayfarer.core.smelting.Furnace.Stack;
import wayfarer.core.smelting.Order.Load;
import wayfarer.core.smelting.Order.Supply;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrderTest {
	/** Each burns for 8 items. */
	private static final int COAL = 1600;
	/** Each burns for one and a half. */
	private static final int WOOD = 300;
	private static final Furnace EMPTY = furnace(null, null, null, 0, 0);

	/** A plain furnace. */
	private static Furnace furnace(Stack input, Stack fuel, Stack result, int lit, int cooked) {
		return new Furnace(FurnaceKind.FURNACE, input, fuel, result, lit, cooked);
	}

	private static Supply iron(int carried) {
		return new Supply("raw_iron", carried, 64, 0);
	}

	private static Supply coal(int carried) {
		return new Supply("coal", carried, 64, COAL);
	}

	private static Supply planks(int carried) {
		return new Supply("oak_planks", carried, 64, WOOD);
	}

	/** Smelting some of 64 raw iron with one of these fuels. */
	private static Load load(Furnace furnace, int count, Supply fuel, Supply... others) {
		List<Supply> fuels = new ArrayList<>(List.of(others));
		if (fuel != null) fuels.addFirst(fuel);
		return new Order(iron(64), count, fuel, fuels).load(furnace);
	}

	private static void expectRefused(String expected, Load load) {
		assertEquals(expected, load.refused().text());
	}

	@Test
	void takesJustEnoughFuel() {
		assertEquals(new Load(null, false, 1), load(EMPTY, 8, coal(4)));
		assertEquals(new Load(null, false, 2), load(EMPTY, 9, coal(4)));
	}

	@Test
	void whatTheFurnaceHasIsCountedIn() {
		Furnace half = furnace(new Stack("raw_iron", 6, 0), new Stack("coal", 1, COAL), null, 0, 0);
		assertEquals(new Load(null, false, 0), load(half, 2, coal(4)));
		assertEquals(new Load(null, false, 1), load(half, 3, coal(4)));
	}

	@Test
	void aFurnaceThatBurnsForNothingBurnsOnUntilItIsFilled() {
		assertEquals(new Load(null, false, 0), load(furnace(null, null, null, 221, 0), 1, coal(4)));
		assertEquals(new Load(null, false, 1), load(furnace(null, null, null, 220, 0), 1, coal(4)));
	}

	@Test
	void aLastItemThatIsNearlyDoneLeavesTheFurnaceBurningForNothing() {
		// One coal is for 8 items, of which the furnace has smelted nearly one.
		Furnace nearly = furnace(new Stack("raw_iron", 1, 0), null, null, COAL - 198, 199);
		assertEquals(new Load(null, false, 1), load(nearly, 7, coal(4)));
		assertEquals(new Load(null, false, 0), new Order(null, 0, coal(4), List.of(coal(4))).load(furnace(nearly.input(), null, null, 2, 199)));
	}

	@Test
	void anotherFuelIsTakenOutOnlyWhenMoreIsNeeded() {
		Furnace wood = furnace(null, new Stack("oak_planks", 2, WOOD), null, 0, 0);
		assertEquals(new Load(null, false, 0), load(wood, 3, coal(4)));
		assertEquals(new Load(null, true, 1), load(wood, 4, coal(4)));
		assertEquals(new Load(null, true, 2), load(wood, 10, coal(4)));
	}

	@Test
	void whatDoesNotBurnIsAlwaysTakenOut() {
		Furnace bucket = furnace(null, new Stack("bucket", 1, 0), null, 0, 0);
		assertEquals(new Load(null, true, 0), new Order(null, 0, null, List.of()).load(bucket));
		assertEquals(new Load(null, true, 0), load(furnace(null, bucket.fuel(), null, 1000, 0), 1, null));
		assertEquals(new Load(null, true, 1), load(bucket, 1, coal(4)));
	}

	@Test
	void fuelAloneIsForWhatIsInTheFurnace() {
		Order order = new Order(null, 0, coal(4), List.of(coal(4)));
		assertEquals(new Load(null, false, 2), order.load(furnace(new Stack("raw_iron", 9, 0), null, null, 0, 0)));
		assertEquals(new Load(null, false, 0), order.load(furnace(null, null, null, 10, 0)));
		expectRefused("ERR NO_ITEM | 64 raw_iron take 8 coal more, and you carry 4; you carry the fuels coal n=4 (for 32)"
			+ " | hint=use another fuel, or get more fuel first", order.load(furnace(new Stack("raw_iron", 64, 0), null, null, 0, 0)));
	}

	@Test
	void takingOutNeedsNoFuel() {
		assertNull(new Order(null, 0, null, List.of()).load(furnace(new Stack("raw_iron", 9, 0), null, null, 0, 0)).refused());
	}

	@Test
	void withoutFuelNothingIsPutIn() {
		expectRefused("ERR NO_ITEM | the furnace has no fuel for 9 raw_iron; you carry the fuels coal n=1 (for 8), oak_planks n=3 (for 4)"
			+ " | hint=call smelt again with fuel", load(EMPTY, 9, null, coal(1), planks(3)));
		expectRefused("ERR NO_ITEM | the furnace has no fuel for 9 raw_iron; you carry no fuel | hint=get fuel first, such as coal, charcoal or oak_planks, or smelt fewer", load(EMPTY, 9, null));
		expectRefused("ERR NO_ITEM | the furnace has fuel for only 8 of 9 raw_iron; you carry no fuel | hint=get fuel first, such as coal, charcoal or oak_planks, or smelt fewer",
			load(furnace(null, new Stack("coal", 1, COAL), null, 0, 0), 9, null));
	}

	@Test
	void withTooLittleFuelTheChoicesAreNamed() {
		expectRefused("ERR NO_ITEM | 9 raw_iron take 2 coal more, and you carry 1; you carry the fuels coal n=1 (for 8), oak_planks n=100 (for 96)"
			+ " | hint=use another fuel, or get more fuel first, or smelt fewer", load(EMPTY, 9, coal(1), planks(100)));
	}

	@Test
	void whatIsSmeltedCannotBurnAsWell() {
		Supply logs = new Supply("oak_log", 4, 64, WOOD);
		assertEquals(new Load(null, false, 2), new Order(logs, 2, logs, List.of(logs)).load(EMPTY));
		expectRefused("ERR NO_ITEM | 3 oak_log take 2 oak_log more, and you carry 1 besides; you carry the fuels oak_log n=1 (for 1)"
			+ " | hint=use another fuel, or get more fuel first, or smelt fewer", new Order(logs, 3, logs, List.of(logs)).load(EMPTY));
		expectRefused("ERR NO_ITEM | the furnace has no fuel for 4 oak_log; you carry no fuel besides the 4 oak_log to smelt"
			+ " | hint=get fuel first, such as coal, charcoal or oak_planks, or smelt fewer", new Order(logs, 4, null, List.of(logs)).load(EMPTY));
	}

	@Test
	void fuelThatDoesNotFitIsRefused() {
		Supply bamboo = new Supply("bamboo", 200, 64, 50);
		expectRefused("ERR NOT_ALLOWED | 17 raw_iron take 68 bamboo more, and the furnace has room for 64"
			+ " | hint=use a fuel that burns longer, or smelt fewer", load(EMPTY, 17, bamboo));
		assertEquals(new Load(null, true, 64), load(furnace(null, new Stack("bucket", 1, 0), null, 0, 0), 16, bamboo));
		Furnace some = furnace(null, new Stack("bamboo", 60, 50), null, 0, 0);
		assertEquals(new Load(null, false, 4), load(some, 16, bamboo));
		expectRefused("ERR NOT_ALLOWED | 17 raw_iron take 8 bamboo more, and the furnace has room for 4"
			+ " | hint=use a fuel that burns longer, or smelt fewer", load(some, 17, bamboo));
	}

	@Test
	void aFurnaceWithSomethingElseIsLeftAlone() {
		Stack copper = new Stack("raw_copper", 5, 0);
		expectRefused("ERR NOT_ALLOWED | the furnace still has 5 raw_copper to smelt"
			+ " | hint=use another furnace, or call smelt again when a reply has ended with smelt_done", load(furnace(copper, null, null, 1600, 0), 1, coal(4)));
		expectRefused("ERR NOT_ALLOWED | the furnace still has 5 raw_copper to smelt, and fuel for only 2 of them"
			+ " | hint=call smelt with only fuel to finish that first, or use another furnace", load(furnace(copper, null, null, 401, 0), 1, coal(4)));
		expectRefused("ERR NOT_ALLOWED | the furnace still has 5 raw_copper to smelt, and fuel for none of them"
			+ " | hint=call smelt with only fuel to finish that first, or use another furnace", load(furnace(copper, null, null, 0, 0), 1, coal(4)));
	}

	@Test
	void whatDoesNotFitIsNotPutIn() {
		Furnace full = furnace(new Stack("raw_iron", 60, 0), null, null, 0, 0);
		assertNull(load(full, 4, coal(8)).refused());
		expectRefused("ERR NOT_ALLOWED | the furnace still has 60 raw_iron to smelt, and fuel for none of them, and room for 4 more"
			+ " | hint=call smelt with count=4 or less, or use another furnace", load(full, 5, coal(8)));
		Stack fuel = new Stack("coal", 8, COAL);
		expectRefused("ERR NOT_ALLOWED | the furnace still has 60 raw_iron to smelt, and room for 4 more"
			+ " | hint=call smelt with count=4 or less, or use another furnace", load(furnace(full.input(), fuel, null, 0, 0), 5, coal(8)));
		expectRefused("ERR NOT_ALLOWED | the furnace still has 64 raw_iron to smelt, and room for 0 more"
			+ " | hint=use another furnace, or call smelt again when a reply has ended with smelt_done", load(furnace(new Stack("raw_iron", 64, 0), fuel, null, 0, 0), 5, coal(8)));
	}

	@Test
	void anEmptyFurnaceTakesNoMoreThanAStack() {
		Supply swords = new Supply("iron_sword", 2, 1, 0);
		expectRefused("ERR NOT_ALLOWED | a furnace has room for only 1 iron_sword | hint=smelt fewer at a time",
			new Order(swords, 2, coal(4), List.of(coal(4))).load(EMPTY));
	}

	@Test
	void whatThePlayerDoesNotCarryIsRefusedAtOnce() {
		assertNull(new Order(iron(5), 5, null, List.of()).impossible(FurnaceKind.FURNACE));
		assertEquals("ERR NO_ITEM | you carry 5 raw_iron to smelt, not 6 | hint=smelt fewer, or get more first",
			new Order(iron(5), 6, null, List.of()).impossible(FurnaceKind.FURNACE).text());
	}

	@Test
	void whatDoesNotBurnIsNoFuel() {
		assertNull(new Order(null, 0, coal(4), List.of(coal(4))).impossible(FurnaceKind.FURNACE));
		assertEquals("ERR INVALID_ARGUMENT | raw_iron is no fuel; you carry the fuels coal n=4 (for 32) | hint=name another fuel;"
			+ " when you carry none, get some first, such as coal, charcoal or oak_planks",
			new Order(null, 0, iron(1), List.of(coal(4))).impossible(FurnaceKind.FURNACE).text());
	}

	@Test
	void anErrorTellsWhatWasMoved() {
		String unconfirmed = ", which the server has not confirmed";
		Order nothing = new Order(null, 0, null, List.of());
		Order iron = new Order(iron(64), 7, coal(4), List.of(coal(4)));
		assertNull(nothing.unconfirmed(EMPTY, new Load(null, false, 0)));
		assertEquals("before that you put in 7 raw_iron and 1 coal as fuel" + unconfirmed, iron.unconfirmed(EMPTY, new Load(null, false, 1)));

		Furnace full = furnace(null, new Stack("oak_planks", 2, WOOD), new Stack("iron_ingot", 3, 0), 0, 0);
		assertEquals("before that you took out 3 iron_ingot" + unconfirmed, nothing.unconfirmed(full, new Load(null, false, 0)));
		assertEquals("before that you took out 3 iron_ingot and put in 7 raw_iron" + unconfirmed, iron.unconfirmed(full, new Load(null, false, 0)));
		assertEquals("before that you took out 3 iron_ingot and 2 oak_planks and put in 7 raw_iron and 1 coal as fuel" + unconfirmed,
			iron.unconfirmed(full, new Load(null, true, 1)));
	}

	@Test
	void aFasterFurnaceTakesAsManyOfAFuelThatBurnsHalfAsLong() {
		Furnace blast = new Furnace(FurnaceKind.BLAST_FURNACE, null, null, null, 0, 0);
		Supply coal = new Supply("coal", 1, 64, COAL / 2);
		assertEquals(new Load(null, false, 1), new Order(iron(64), 8, coal, List.of(coal)).load(blast));
		expectRefused("ERR NO_ITEM | 9 raw_iron take 2 coal more, and you carry 1; you carry the fuels coal n=1 (for 8)"
			+ " | hint=use another fuel, or get more fuel first, or smelt fewer", new Order(iron(64), 9, coal, List.of(coal)).load(blast));
		expectRefused("ERR NO_ITEM | the blast_furnace has fuel for only 8 of 9 raw_iron; you carry the fuels coal n=1 (for 8) | hint=call smelt again with fuel",
			new Order(iron(64), 9, null, List.of(coal)).load(new Furnace(FurnaceKind.BLAST_FURNACE, null, null, null, COAL / 2 + 21, 0)));
		assertEquals("ERR INVALID_ARGUMENT | raw_iron is no fuel; you carry the fuels coal n=1 (for 8) | hint=name another fuel;"
			+ " when you carry none, get some first, such as coal, charcoal or oak_planks",
			new Order(null, 0, iron(1), List.of(coal)).impossible(FurnaceKind.BLAST_FURNACE).text());
	}

	@Test
	void theKindOfFurnaceIsNamed() {
		Supply sticks = new Supply("stick", 64, 64, 50);
		Furnace smoker = new Furnace(FurnaceKind.SMOKER, new Stack("beef", 30, 0), null, null, 0, 0);
		expectRefused("ERR NOT_ALLOWED | the smoker still has 30 beef to smelt, and fuel for none of them"
			+ " | hint=call smelt with only fuel to finish that first, or use another furnace", load(smoker, 1, null));
		expectRefused("ERR NOT_ALLOWED | 33 beef take 66 stick more, and the smoker has room for 64 | hint=use a fuel that burns longer, or smelt fewer",
			new Order(new Supply("beef", 3, 64, 0), 3, sticks, List.of(sticks)).load(smoker));
		expectRefused("ERR NOT_ALLOWED | a smoker has room for only 64 beef | hint=smelt fewer at a time",
			new Order(new Supply("beef", 65, 64, 0), 65, sticks, List.of(sticks)).load(new Furnace(FurnaceKind.SMOKER, null, null, null, 0, 0)));
	}
}
