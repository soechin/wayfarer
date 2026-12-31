package wayfarer.core.sailing;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;
import wayfarer.core.sailing.Voyage.End;
import wayfarer.core.sailing.WaterSearch.Gain;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterSearchTest {
	private static final Gain ANY = Gain.afloat(Double.POSITIVE_INFINITY);

	private static Voyage find(Sea sea, Pos start, Goal target, Gain gain) {
		return WaterSearch.find(sea, sea.land(), List.of(new Voyage.Start(start, null, 0)), target, gain).voyage();
	}

	@Test
	void crossesARiverToTheShoreNearestToTheTarget() {
		Voyage voyage = find(Sea.open(9, 9), new Pos(4, 0, 2), new Goal(4, null, 30), ANY);
		assertEquals(End.SHORE, voyage.end());
		assertEquals(new Pos(4, 1, 8), voyage.shore());
		assertEquals(new Pos(4, 0, 2), voyage.corners().getFirst());
		assertEquals(new Pos(4, 0, 7), voyage.last());
		assertEquals(6, voyage.corners().size());
	}

	@Test
	void goesAroundAnIsland() {
		Sea sea = Sea.of(
			"HHHHHHHHHHHH",
			"H~~~~~~~~~~H",
			"H~~~~~~~~~~H",
			"HHHHHHHHH~~H",
			"H~~~~~~~~~~H",
			"H~~~~~~~~~~H",
			"H##HHHHHHHHH");
		Voyage voyage = find(sea, new Pos(2, 0, 2), new Goal(2, null, 6), ANY);
		assertEquals(new Pos(2, 1, 6), voyage.shore());
		assertTrue(voyage.corners().contains(new Pos(10, 0, 3)), "through the gap");
	}

	@Test
	void cutsNoCorners() {
		Sea sea = Sea.of(
			"HHHHHHH",
			"H~~~~HH",
			"H~~~~HH",
			"H~~~~~~",
			"HHH~~~~",
			"HHH~~~~");
		List<Pos> corners = find(sea, new Pos(2, 0, 2), new Goal(5, null, 5), ANY).corners();
		for (int i = 1; i < corners.size(); i++) {
			Pos from = corners.get(i - 1);
			Pos to = corners.get(i);
			assertTrue(sea.carries(new Pos(from.x(), 0, to.z())) && sea.carries(new Pos(to.x(), 0, from.z())), from + " to " + to);
		}
	}

	@Test
	void doesNotFitThroughACanalOfOneBlock() {
		Sea sea = Sea.of(
			"HHHHHHHH",
			"H~~HH~~H",
			"H~~~~~~H",
			"H##HHHHH");
		assertEquals(new Pos(2, 1, 3), find(sea, new Pos(2, 0, 2), new Goal(6, null, 2), ANY).shore());
	}

	@Test
	void takesALittleDetourAroundLilyPads() {
		Sea few = Sea.of(
			"HHHHHHHH",
			"H~~oo~~H",
			"H~~oo~~H",
			"H~~~~~~H",
			"H~~~~~~H",
			"HHHHHHHH");
		assertTrue(find(few, new Pos(2, 0, 2), new Goal(6, null, 1), ANY).corners().stream().noneMatch(few::hasPads));
		Sea row = Sea.of(
			"HHHHHHHH",
			"H~~oo~~H",
			"H~~oo~~H",
			"HHHHHHHH");
		assertTrue(find(row, new Pos(2, 0, 2), new Goal(6, null, 1), ANY).corners().stream().anyMatch(row::hasPads), "through them when there is no other way");
	}

	@Test
	void aTargetOnTheWaterIsTheEnd() {
		Voyage voyage = find(Sea.open(20, 20), new Pos(2, 0, 2), new Goal(10, null, 10), ANY);
		assertEquals(End.THERE, voyage.end());
		assertNull(voyage.shore());
		assertTrue(Waters.around(voyage.last()).anyMatch(new Pos(10, 0, 10)::equals));
	}

	@Test
	void goesAsFarAsTheWorldIsLoaded() {
		Voyage voyage = find(Sea.of("~~~~~~", "~~~~~~", "~~~~~~"), new Pos(1, 0, 1), new Goal(50, null, 1), ANY);
		assertEquals(End.ONWARD, voyage.end());
		assertNull(voyage.shore());
		assertEquals(5, voyage.last().x());
	}

	/** Derived: a block by boat takes 2.5 ticks, and one on foot 4.6. */
	@Test
	void landsWhereThePlayerIsAtTheTargetSoonest() {
		Sea sea = Sea.of(
			"HHHHHHHHHHHHHHHHHHHH",
			"H~~~~~~~~~~~~~~~~~~H",
			"H~~~~~~~~~~~~~~~~~~H",
			"H##HHHHHHHHHHHHHH##H");
		assertEquals(new Pos(17, 1, 3), find(sea, new Pos(2, 0, 2), new Goal(18, null, 10), ANY).shore());
		assertEquals(new Pos(2, 1, 3), find(sea, new Pos(2, 0, 2), new Goal(3, null, 10), ANY).shore());
	}

	/** Derived: to row 2 blocks on takes 5 ticks, and to walk them 9. */
	@Test
	void goesAllTheWayToATargetThatIsTheShoreItself() {
		Voyage voyage = find(Sea.open(9, 9), new Pos(7, 0, 2), new Goal(4, null, 0), ANY);
		assertEquals(new Pos(4, 1, 0), voyage.shore());
		assertEquals(new Pos(5, 0, 2), voyage.last());
	}

	/** To the corner of its block that is straight ahead, and not across to the one behind that. */
	@Test
	void takesTheShortestWayToATargetOnTheWater() {
		Voyage voyage = find(Sea.open(9, 9), new Pos(7, 0, 7), new Goal(6, null, 5), ANY);
		assertEquals(List.of(new Pos(7, 0, 7), new Pos(7, 0, 6)), voyage.corners());
	}

	@Test
	void whoIsOnLandGoesByBoatOnlyToGetNearer() {
		Sea river = Sea.open(9, 9);
		Goal target = new Goal(4, null, 30);
		assertEquals(new Pos(4, 1, 8), find(river, new Pos(4, 0, 2), target, Gain.onFoot(23, Map.of())).shore());
		assertNull(find(river, new Pos(4, 0, 2), target, Gain.onFoot(22, Map.of())));
		Sea edge = Sea.of("~~~~~~", "~~~~~~", "~~~~~~");
		assertEquals(End.ONWARD, find(edge, new Pos(1, 0, 1), new Goal(50, null, 1), Gain.onFoot(46, Map.of())).end());
		assertNull(find(edge, new Pos(1, 0, 1), new Goal(50, null, 1), Gain.onFoot(45, Map.of())));
	}

	/** Otherwise they would get into the boat and out of it again on the same shore. Derived: it takes 13 ticks to row there and 80 for all the rest. */
	@Test
	void whereTheyGetToOnFootTheyGoByBoatOnlyWhenThatIsQuicker() {
		Sea river = Sea.open(9, 9);
		Pos across = new Pos(4, 1, 8);
		assertEquals(across, find(river, new Pos(4, 0, 2), new Goal(4, null, 30), Gain.onFoot(50, Map.of(across, 94.0))).shore());
		assertEquals(new Pos(3, 1, 8), find(river, new Pos(4, 0, 2), new Goal(4, null, 30), Gain.onFoot(50, Map.of(across, 92.0))).shore(), "beside it");
	}

	@Test
	void whoSitsInABoatGetsOutSomewhereAlsoFartherAway() {
		Voyage voyage = find(Sea.open(9, 9), new Pos(4, 0, 7), new Goal(4, null, 30), Gain.afloat(1));
		assertEquals(new Pos(4, 1, 8), voyage.shore());
	}

	@Test
	void thereIsNoneWithoutWaterOrAShore() {
		assertNull(find(Sea.open(9, 9), new Pos(0, 0, 0), new Goal(4, null, 30), ANY), "not on water");
		Sea pond = Sea.of("WWWWWW", "W~~~~W", "W~~~~W", "WWWWWW");
		assertNull(find(pond, new Pos(2, 0, 2), new Goal(4, null, 30), ANY), "the banks are too high");
		assertNull(WaterSearch.find(pond, pond.land(), List.of(), new Goal(2, null, 2), ANY).voyage(), "nowhere to begin");
	}

	@Test
	void landsOnABankOneBlockHigher() {
		Sea river = Sea.of("HHHHHH", "H~~~~H", "H~~~~H", "HHHHHH");
		Voyage voyage = find(river, new Pos(3, 0, 2), new Goal(3, null, 30), ANY);
		assertEquals(End.SHORE, voyage.end());
		assertEquals(new Pos(3, 2, 3), voyage.shore());
	}

	/** Derived: a boat is worth 120 ticks, and a block along the bank and back takes 7.1, so that is 16 blocks. */
	@Test
	void ratherLandsWhereThePlayerKeepsTheBoatWhenThatIsAboutAsNear() {
		Pos start = new Pos(2, 0, 2);
		Goal target = new Goal(2, null, 3);
		assertEquals(new Pos(18, 1, 3), find(withALowShoreAt(18), start, target, ANY).shore());
		assertEquals(new Pos(2, 2, 3), find(withALowShoreAt(19), start, target, ANY).shore());
	}

	/** A river with high banks but for one block of the southern one. */
	private static Sea withALowShoreAt(int x) {
		String row = "H" + "~".repeat(38) + "H";
		return Sea.of("H".repeat(40), row, row, "H".repeat(x) + "#" + "H".repeat(39 - x));
	}

	@Test
	void saysWhenNobodyGetsOutNearerToTheTarget() {
		Goal target = new Goal(4, null, 30);
		assertTrue(search(banks('W', 'W'), target, Gain.onFoot(30, Map.of())).noShore(), "both are too high");
		assertTrue(search(banks('#', 'W'), target, Gain.onFoot(30, Map.of())).noShore(), "the one that they come from is not nearer");
		assertFalse(search(banks('W', '#'), target, Gain.onFoot(30, Map.of())).noShore(), "a way was found");
		assertFalse(search(banks('W', '#'), target, Gain.onFoot(30, everywhere())).noShore(), "to walk there is quicker");
		assertFalse(search(banks('#', '#'), target, Gain.onFoot(1, Map.of())).noShore(), "all of it is farther away");
		assertTrue(search(banks('W', 'W'), target, Gain.afloat(1)).noShore(), "from the boat");
	}

	/** The far bank within one tick. */
	private static Map<Pos, Double> everywhere() {
		return IntStream.range(0, 9).boxed().collect(Collectors.toMap(x -> new Pos(x, 1, 5), _ -> 1.0));
	}

	/** A river from the west to the east, whose ends are too high to get out. */
	private static Sea banks(char near, char far) {
		String row = "W~~~~~~~W";
		return Sea.of(String.valueOf(near).repeat(9), row, row, row, row, String.valueOf(far).repeat(9));
	}

	private static WaterSearch.Found search(Sea sea, Goal target, Gain gain) {
		return WaterSearch.find(sea, sea.land(), List.of(new Voyage.Start(new Pos(4, 0, 2), null, 0)), target, gain);
	}

	@Test
	void beginsWhereItIsQuickest() {
		Sea river = Sea.open(20, 9);
		Voyage.Start near = new Voyage.Start(new Pos(3, 0, 2), new Pos(3, 1, 0), 10);
		Voyage.Start late = new Voyage.Start(new Pos(3, 0, 2), new Pos(2, 1, 0), 20);
		Voyage.Start far = new Voyage.Start(new Pos(17, 0, 2), new Pos(17, 1, 0), 30);
		Goal target = new Goal(3, null, 30);
		assertEquals(near, WaterSearch.find(river, river.land(), List.of(far, near, late), target, ANY).voyage().start());
		assertEquals(near, WaterSearch.find(river, river.land(), List.of(late, near), target, ANY).voyage().start());
		assertEquals(far, WaterSearch.find(river, river.land(), List.of(near, far), new Goal(17, null, 8), ANY).voyage().start(), "it takes 35 ticks to row there from the other");
	}

	/** Otherwise the game would stand still for a search over a whole ocean. */
	@Test
	void aSearchHasALimit() {
		assertEquals(new Pos(3, 1, 0), find(behindBanks(100), new Pos(50, 0, 50), new Goal(200, null, 200), ANY).shore());
		Pos start = new Pos(150, 0, 150);
		Goal target = new Goal(500, null, 500);
		Voyage voyage = find(behindBanks(300), start, target, ANY);
		assertEquals(End.ONWARD, voyage.end(), "it does not get as far as to the only shore");
		assertTrue(target.distance(voyage.last()) < target.distance(start));
	}

	/** Derived: 16 chunks around the player are loaded, which has far more corners than one search looks at, whichever way the target is. */
	@Test
	void onOpenSeaItGoesTowardTheTargetAsFarAsItHasLooked() {
		Sea sea = Sea.of(Collections.nCopies(512, "~".repeat(512)).toArray(String[]::new));
		Pos start = new Pos(256, 0, 256);
		for (Goal target : List.of(new Goal(1256, null, 256), new Goal(1183, null, 631), new Goal(963, null, 963))) {
			Voyage voyage = find(sea, start, target, Gain.afloat(target.distance(start)));
			assertEquals(End.ONWARD, voyage.end());
			assertTrue(target.distance(voyage.last()) < target.distance(start) - Voyage.FARTHEST, "farther than one call goes toward " + target);
		}
	}

	/** Water with one place to get out, in the corner that is the farthest from the target. */
	private static Sea behindBanks(int size) {
		String[] rows = new String[size];
		for (int z = 1; z < size - 1; z++) rows[z] = "W" + "~".repeat(size - 2) + "W";
		rows[0] = "W###" + "W".repeat(size - 4);
		rows[size - 1] = "W".repeat(size);
		return Sea.of(rows);
	}
}
