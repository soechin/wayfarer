package wayfarer.core.equipping;

import org.junit.jupiter.api.Test;
import wayfarer.core.equipping.EquipRules.Choice;
import wayfarer.core.equipping.EquipRules.Piece;
import wayfarer.core.observe.Durability;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipRulesTest {
	private static final Piece BOOTS = piece("iron_boots", 100);
	private static final Piece HELMET = helmet(100);
	private static final Piece BETTER = new Piece("diamond_helmet", 1, 363, true, 0, false);
	private static final Piece CURSED_HELMET = new Piece("iron_helmet", 1, 165, false, 0, true);
	private static final Piece PUMPKINS = new Piece("carved_pumpkin", 5, null, false, 0, false);

	private static Piece piece(String id, Integer uses) {
		return new Piece(id, 1, uses, false, 0, false);
	}

	private static Piece helmet(Integer uses) {
		return piece("iron_helmet", uses);
	}

	private static Piece enchanted(int uses, int enchantments) {
		return new Piece("iron_helmet", 1, uses, false, enchantments, false);
	}

	private static String answer(String item, List<Piece> carried, Piece worn) {
		return EquipRules.putOn(item, carried, worn).answer().text();
	}

	@Test
	void whatIsAskedForIsPutOn() {
		assertEquals(new Choice(null, 1), EquipRules.putOn("iron_helmet", List.of(BOOTS, HELMET), null));
	}

	@Test
	void itChangesPlacesWithWhatIsWorn() {
		assertEquals(new Choice(null, 0), EquipRules.putOn("iron_helmet", List.of(HELMET), BETTER));
	}

	@Test
	void ofSeveralTheOneWithTheMostEnchantmentsIsPutOn() {
		assertEquals(1, EquipRules.putOn("iron_helmet", List.of(enchanted(100, 1), enchanted(20, 2), HELMET), null).piece());
	}

	@Test
	void ofThoseTheOneThatLastsLongestIsPutOn() {
		assertEquals(1, EquipRules.putOn("iron_helmet", List.of(helmet(20), helmet(30), helmet(30)), null).piece());
		assertEquals(1, EquipRules.putOn("iron_helmet", List.of(helmet(20), helmet(null)), null).piece());
	}

	@Test
	void whatIsToBeRepairedIsPutOnOnlyWhenThereIsNoOther() {
		Piece toRepair = enchanted(Durability.LAST_USES, 2);
		assertEquals(1, EquipRules.putOn("iron_helmet", List.of(toRepair, helmet(1)), null).piece());
		assertEquals(0, EquipRules.putOn("iron_helmet", List.of(toRepair), null).piece());
		Piece precious = new Piece("diamond_helmet", 1, Durability.LAST_USES, true, 0, false);
		Piece both = new Piece("diamond_helmet", 1, 1, true, 1, false);
		assertEquals(1, EquipRules.putOn("diamond_helmet", List.of(precious, both), null).piece(), "neither is spared for the other");
	}

	@Test
	void whatIsWornIsChangedOnlyForABetterOne() {
		assertEquals("OK worn=iron_helmet uses=100", answer("iron_helmet", List.of(helmet(100)), HELMET));
		assertEquals(0, EquipRules.putOn("iron_helmet", List.of(helmet(101)), HELMET).piece());
		assertEquals(0, EquipRules.putOn("iron_helmet", List.of(enchanted(20, 1)), HELMET).piece());
	}

	@Test
	void whatIsWornNeedNotBeCarried() {
		assertEquals("OK worn=iron_helmet uses=100", answer("iron_helmet", List.of(), HELMET));
	}

	@Test
	void whatIsNotCarriedCannotBePutOn() {
		assertEquals("ERR NO_ITEM | you carry no iron_helmet, nor anything else to wear | hint=get it first, for example with craft",
			answer("iron_helmet", List.of(), null));
		assertEquals("ERR NO_ITEM | you carry no iron_helmet; you carry to wear: iron_boots, carved_pumpkin"
				+ " | hint=name one of these, or get it first, for example with craft",
			answer("iron_helmet", List.of(BOOTS, PUMPKINS, BOOTS), null));
	}

	@Test
	void whatCannotBeTakenOffAgainIsNotPutOn() {
		assertEquals("ERR NOT_ALLOWED | iron_helmet has the curse of binding: once you wear it, you cannot take it off again | hint=name another piece to wear",
			answer("iron_helmet", List.of(CURSED_HELMET), null));
		assertEquals(1, EquipRules.putOn("iron_helmet", List.of(CURSED_HELMET, helmet(20)), null).piece());
	}

	@Test
	void whatIsCursedStaysOn() {
		String stuck = "ERR NOT_ALLOWED | the iron_helmet you wear has the curse of binding, so you cannot take it off | hint=leave it on until it breaks";
		assertEquals(stuck, answer("carved_pumpkin", List.of(PUMPKINS), CURSED_HELMET));
		assertEquals(stuck, EquipRules.takeOff("iron_helmet", List.of(CURSED_HELMET)).text());
	}

	@Test
	void aStackCannotChangePlacesWithWhatIsWorn() {
		assertEquals(new Choice(null, 0), EquipRules.putOn("carved_pumpkin", List.of(PUMPKINS), null));
		assertEquals("ERR NOT_ALLOWED | your 5 carved_pumpkin are in one stack, which cannot change places with the iron_helmet you wear"
			+ " | hint=call equip with iron_helmet and take_off=true first, then call it again", answer("carved_pumpkin", List.of(PUMPKINS), HELMET));
	}

	@Test
	void itIsOnOnceWhatIsWornHasChanged() {
		assertTrue(EquipRules.isOn("iron_helmet", null, HELMET));
		assertTrue(EquipRules.isOn("iron_helmet", BETTER, HELMET));
		assertTrue(EquipRules.isOn("iron_helmet", HELMET, helmet(101)));
		assertTrue(EquipRules.isOn("iron_helmet", HELMET, enchanted(20, 1)));
		assertFalse(EquipRules.isOn("iron_helmet", null, null));
		assertFalse(EquipRules.isOn("iron_helmet", BETTER, BETTER));
		assertFalse(EquipRules.isOn("iron_helmet", HELMET, helmet(99)), "the one worn before, after a hit");
	}

	@Test
	void whatIsWornCanBeTakenOff() {
		assertNull(EquipRules.takeOff("iron_helmet", List.of(BOOTS, HELMET)));
	}

	@Test
	void whatIsNotWornCannotBeTakenOff() {
		String hint = " | hint=go on without taking it off, or name something you wear";
		assertEquals("ERR NO_ITEM | you do not wear iron_helmet, nor anything else" + hint, EquipRules.takeOff("iron_helmet", List.of()).text());
		assertEquals("ERR NO_ITEM | you do not wear iron_helmet; you wear iron_boots" + hint, EquipRules.takeOff("iron_helmet", List.of(BOOTS)).text());
	}

	@Test
	void theReplyNamesWhatWasTakenOffForIt() {
		assertEquals("OK worn=iron_helmet uses=100 took_off=leather_helmet", EquipRules.wears(HELMET, "leather_helmet").text());
	}
}
