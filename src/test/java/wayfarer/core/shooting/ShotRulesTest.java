package wayfarer.core.shooting;

import org.junit.jupiter.api.Test;
import wayfarer.core.shooting.ShotRules.Crystal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ShotRulesTest {
	@Test
	void needsABowAndAnArrow() {
		assertNull(ShotRules.unarmed(true, true));
		assertEquals("ERR NO_ITEM | you carry no arrow | hint=get some: craft makes 4 arrow of flint, stick and feather", ShotRules.unarmed(true, false).text());
		assertEquals("ERR NO_ITEM | you carry no bow to shoot with; one that is about to break is spared when it is enchanted | hint=get one: craft makes a bow of 3 "
			+ "stick and 3 string", ShotRules.unarmed(false, false).text());
	}

	@Test
	void letsACrystalExplodeOnlyFarAway() {
		assertNull(new Crystal("1,2,3", 12.1, false, null).refusal());
		assertEquals("ERR NOT_ALLOWED | the end_crystal at 1,2,3 is 12 blocks away, and its explosion hurts you up to 12 blocks away | hint=go with goto to a place 13 "
			+ "blocks or more away from it, then call shoot again", new Crystal("1,2,3", 12, false, null).refusal().text());
	}

	@Test
	void letsNoneExplodeBesideWhatIsNotToBeHurt() {
		assertEquals("ERR NOT_ALLOWED | the explosion of the end_crystal at 1,2,3 would hurt wolf at 1,2,5 | hint=call shoot again when that is more than 12 blocks "
			+ "away from it", new Crystal("1,2,3", 40, false, "wolf at 1,2,5").refusal().text());
	}

	@Test
	void leavesTheCrystalsOfPlayersAlone() {
		assertEquals("ERR NOT_ALLOWED | the end_crystal at 1,2,3 was put there by a player | hint=leave it, and go on with something else",
			new Crystal("1,2,3", 40, true, null).refusal().text());
	}

	@Test
	void sparesBlocksThatAnArrowBreaksOrLights() {
		assertNull(ShotRules.block("target", "1,2,3"));
		assertEquals("ERR NOT_ALLOWED | an arrow can break or light the tnt at 1,2,3 | hint=shoot at something else; to take that away, call break_block",
			ShotRules.block("tnt", "1,2,3").text());
	}

	@Test
	void byHandTheDistanceDoesNotMatter() {
		assertNull(new Crystal("1,2,3", 3, false, null).spared("attack"));
		assertEquals("ERR NOT_ALLOWED | the explosion of the end_crystal at 1,2,3 would hurt wolf at 1,2,5 | hint=call attack again when that is more than 12 blocks "
			+ "away from it", new Crystal("1,2,3", 3, false, "wolf at 1,2,5").spared("attack").text());
	}

	@Test
	void saysThatThereIsNoCrystal() {
		assertEquals("ERR CANNOT_REACH | there is no end_crystal within 64 blocks of you | hint=they are on top of the obsidian pillars around the middle of the end; "
			+ "when you are there, all of them may be gone", ShotRules.noCrystal().text());
	}

	@Test
	void saysThatTheTargetIsGone() {
		assertEquals("ERR CANNOT_REACH | the end_crystal at 1,2,3 is gone | hint=call get_surroundings to see what is there now",
			ShotRules.gone("end_crystal at 1,2,3").text());
	}

	@Test
	void saysWhyNoArrowGetsThere() {
		assertEquals("ERR CANNOT_REACH | the target at 1,2,3 is too far away; an arrow gets 64 blocks far | hint=go closer with goto, then call shoot again",
			ShotRules.outOfReach("target at 1,2,3", null).text());
		assertEquals("ERR CANNOT_REACH | stone at 1,2,2 is in the way of an arrow to the target at 1,2,3 | hint=go with goto to where nothing is between you and it, "
			+ "then call shoot again", ShotRules.outOfReach("target at 1,2,3", "stone at 1,2,2").text());
		assertEquals("ERR CANNOT_REACH | iron_bars at 1,2,2 is in the way of an arrow to the end_crystal at 1,2,3 | hint=go with goto to where nothing is between you "
			+ "and it, then call shoot again; when iron_bars are all around it, call attack with entity=end_crystal, which breaks "
			+ "those in its way", ShotRules.outOfReach("end_crystal at 1,2,3", "iron_bars at 1,2,2").text());
	}

	@Test
	void tellsWhatCameOfIt() {
		String again = " left | hint=call shoot again, with count= how many arrows to shoot at most; from nearer, fewer miss";
		assertEquals("ERR NOT_HIT | the arrow has missed the target at 1,2,3; you have 7" + again, ShotRules.missed("target at 1,2,3", 1, 7).text());
		assertEquals("ERR NOT_HIT | none of 3 arrows has hit the target at 1,2,3; you have 1" + again, ShotRules.missed("target at 1,2,3", 3, 1).text());
		assertEquals("ERR NOT_HIT | the arrow has missed the target at 1,2,3; you have 0 left | hint=get some: craft makes 4 arrow of flint, stick and feather",
			ShotRules.missed("target at 1,2,3", 1, 0).text());
		assertEquals("OK hit=end_crystal pos=1,2,3 left=7 shots=2 arrows=40", ShotRules.hit("end_crystal", "1,2,3", null, 7, 2, 40).toString());
		assertEquals("OK hit=oak_button pos=1,2,3 now=oak_button[powered=true] shots=1 arrows=0",
			ShotRules.hit("oak_button", "1,2,3", "oak_button[powered=true]", null, 1, 0).toString());
	}
}
