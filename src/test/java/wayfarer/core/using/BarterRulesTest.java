package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BarterRulesTest {
	@Test
	void givesFromOneToAStack() {
		assertNull(BarterRules.count(null));
		assertNull(BarterRules.count(1));
		assertNull(BarterRules.count(64));
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", BarterRules.count(0).text());
		assertEquals("ERR INVALID_ARGUMENT | count must be from 1 to 64", BarterRules.count(65).text());
	}

	@Test
	void needsSomethingThatCalmsPiglins() {
		assertNull(BarterRules.armor(true, null));
		assertEquals("ERR NOT_ALLOWED | piglins attack you, because you wear no gold armor | hint=equip golden_helmet first",
			BarterRules.armor(false, "golden_helmet").text());
		assertEquals("ERR NOT_ALLOWED | piglins attack you, because you wear no gold armor | hint=craft golden_boots from 4 gold_ingot and equip them first",
			BarterRules.armor(false, null).text());
	}

	@Test
	void saysThatThereIsNoPiglin() {
		assertEquals("ERR CANNOT_REACH | there is no piglin near you"
				+ " | hint=call find_mobs with piglin to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again", BarterRules.nobody().text());
	}

	@Test
	void saysWhatKeepsThePlayerFromClicking() {
		assertEquals("ERR NOT_BARTERED | the user has a screen open | hint=call barter again; when that fails too, go to another piglin",
			BarterRules.blocked("the user has a screen open").text());
		assertEquals("ERR NOT_BARTERED | something is in the way of the piglin | hint=call barter again; when that fails too, go to another piglin",
			BarterRules.blocked(null).text());
	}

	@Test
	void saysWhyAPiglinCanLeaveTheGold() {
		assertEquals("ERR NOT_BARTERED | the piglin at 1,2,3 did not take the gold_ingot | hint=go to another piglin; when there is no other,"
			+ " call barter again after 20 seconds: a piglin takes no gold for 20 seconds after a player has hit it, or while it goes for gold on the ground", BarterRules.refused("1,2,3").text());
	}

	@Test
	void saysThatThePiglinKeepsLooking() {
		assertEquals("ERR NOT_BARTERED | the piglin at 1,2,3 has looked at the gold_ingot for too long; the server may be slow"
			+ " | hint=stay near it, and call get_surroundings to see what it throws", BarterRules.unanswered("1,2,3").text());
	}
}
