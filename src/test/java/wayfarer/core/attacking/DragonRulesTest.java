package wayfarer.core.attacking;

import org.junit.jupiter.api.Test;
import wayfarer.core.attacking.DragonRules.Stand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DragonRulesTest {
	private static final String REST = "hint=stay 17 to 19 blocks away from the middle of the end, call eat until food is 18 or more, call get_status until health is 15 or more,"
		+ " then call attack again";

	@Test
	void aPassIsAllThatItDoesAtOnce() {
		assertEquals(12, DragonRules.pass(6, 6));
	}

	@Test
	void whomAPassCouldKillDoesNotBegin() {
		assertNull(DragonRules.refusal(14.5, 14.6, 20));
		assertEquals("ERR NOT_ALLOWED | the ender_dragon can take 15 health at once from you with what you wear, and you have 13 | " + REST
			+ "; better armor helps, too. To fight although it may kill you, call attack again with anyway=true", DragonRules.refusal(14.5, 13.5, 20).text());
	}

	@Test
	void whoCannotGetThereIsToldWhereItLands() {
		assertEquals("ERR CANNOT_REACH | the ender_dragon lands at 0,64,0, and there is no way from here to near that | hint=go within 19 blocks of it with goto or make_path,"
			+ " then call attack again", DragonRules.noWay("0,64,0").text());
	}

	@Test
	void whenItGoesOnTheReplySaysHowItIs() {
		assertEquals("ERR NOT_KILLED | the ender_dragon still has 142 of its health; your health is 17 | hint=call attack again to go on",
			new Stand(141.2, 17.8, 14.5, 20).goesOn().text());
	}

	@Test
	void endCrystalsComeFirst() {
		assertNull(DragonRules.healed(0));
		assertEquals("ERR NOT_ALLOWED | 3 end_crystal on the pillars heal the ender_dragon, so that it gets back what you take from it | hint=with a bow, go to where you see one"
			+ " and call shoot with entity=end_crystal; without a bow, or where no arrow gets to it, call attack with entity=end_crystal; when none is left, call attack again. To"
			+ " fight it all the same, although it may kill you, call attack again with anyway=true", DragonRules.healed(3).text());
	}

	@Test
	void whoeverStopsWithLittleHealthIsToldHowMuchIsEnough() {
		assertEquals("ERR NOT_KILLED | the ender_dragon still has 50 of its health; you have stopped with health=9, because it can take 15 at once | " + REST,
			new Stand(50, 9, 14.5, 20).isWeak().text());
	}

	@Test
	void whomEvenFullHealthDoesNotSaveIsToldToWearBetterArmor() {
		String armor = "hint=stay 17 to 19 blocks away from the middle of the end, call eat until food is 18 or more, call get_status until health is 20. That is still too little with"
			+ " what you wear, so put on better armor with equip, then call attack again. To fight although it may kill you, call attack again with anyway=true";
		assertEquals("ERR NOT_ALLOWED | the ender_dragon can take 24 health at once from you with what you wear, and you have 20 | " + armor, DragonRules.refusal(24, 20, 20).text());
		assertEquals("ERR NOT_KILLED | the ender_dragon still has 50 of its health; you have stopped with health=20, because it can take 24 at once | " + armor,
			new Stand(50, 20, 24, 20).isWeak().text());
	}

	@Test
	void oneThatIsOutOfSightIsLookedForInTheMiddle() {
		assertEquals("ERR NOT_KILLED | the ender_dragon is out of sight | hint=it flies in wide circles around the middle of the end: go within 19 blocks of that with goto, then"
			+ " call attack again. When it is out of sight from there, too, it is dead, and get_surroundings tells where the end_portal is",
			DragonRules.lost().text());
	}

	@Test
	void afterItsDeathTheReplyNamesTheWayBack() {
		assertEquals("OK killed=ender_dragon with=iron_sword health=12.5 end_portal=1,63,0"
			+ " hint=\"the end_portal takes you back to your spawn: call enter_portal there when you are done here\"",
			DragonRules.won(null, "iron_sword", 12.5F, "1,63,0").toString());
		assertEquals("OK killed=ender_dragon also=enderman with=bow health=3"
			+ " hint=\"the end_portal in the middle opens a few seconds after its death: look for it with get_surroundings\"",
			DragonRules.won("enderman", "bow", 3, null).toString());
	}
}
