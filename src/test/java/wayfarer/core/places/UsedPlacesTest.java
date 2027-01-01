package wayfarer.core.places;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.observe.ItemList;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsedPlacesTest {
	private static final String OVERWORLD = "minecraft:overworld";
	private static final String NETHER = "minecraft:the_nether";
	private static final Here HERE = new Here(OVERWORLD, new Pos(0, 64, 0), 2000);

	@Test
	void withoutAnyThereIsOnlyTheFirstLine() {
		assertEquals("OK n=0", UsedPlaces.NONE.all(HERE).text());
	}

	@Test
	void eachPlaceSaysWhatThereIsToSayOfIt() {
		UsedPlaces places = places(chest(3, 200, "cobblestone", 80, "torch", 3), UsedPlace.station("crafting_table", at(0, 64, -5), 300),
			UsedPlace.bed("red_bed", at(0, 70, 8), 400), UsedPlace.portal("nether_portal", at(-20, 64, 0), new BlockPlace(NETHER, -2, 99, -12), 500),
			UsedPlace.chest("chest", at(0, 64, 30), new Pos(1, 64, 30), new Contents(54, Contents.of(0, List.of()).items()), 1990));
		assertEquals("""
			OK n=5
			- chest pos=3,64,0 dir=e dist=3 chest_free=7 items=cobblestone:80,torch:3 ago=90s
			- crafting_table pos=0,64,-5 dir=n dist=5 ago=85s
			- red_bed pos=0,70,8 dir=s dist=10 spawn=true ago=80s
			- nether_portal pos=-20,64,0 dir=w dist=20 leads_to=minecraft:the_nether came_out=-2,99,-12 ago=75s
			- chest pos=0,64,30 other_half=1,64,30 dir=s dist=30 chest_free=54 ago=0s""", places.all(HERE).text());
	}

	@Test
	void afterThoseNearbyComesAnEnderChestThatIsGoneAndThenWhatWasUsedLastElsewhere() {
		UsedPlaces places = places(UsedPlace.station("furnace", new BlockPlace(NETHER, 1, 64, 0), 100), UsedPlace.station("anvil", new BlockPlace(NETHER, 90, 64, 0), 200),
			enderChest(at(1, 64, 0), 300, "diamond", 5), UsedPlace.station("loom", at(50, 64, 0), 400));
		String others = """
			- anvil pos=90,64,0 dim=minecraft:the_nether ago=90s
			- furnace pos=1,64,0 dim=minecraft:the_nether ago=95s""";
		assertEquals("""
			OK n=4
			- ender_chest pos=1,64,0 dir=e dist=1 chest_free=7 items=diamond:5 ago=85s
			- loom pos=50,64,0 dir=e dist=50 ago=80s
			""" + others, places.all(HERE).text());
		assertEquals("""
			OK n=4
			- loom pos=50,64,0 dir=e dist=50 ago=80s
			- ender_chest chest_free=7 items=diamond:5 ago=85s
			""" + others, places.without(OVERWORLD, new Pos(1, 64, 0)).all(HERE).text());
	}

	@Test
	void theSameItemInSeveralSlotsIsCountedTogether() {
		assertEquals(contents("dirt", 74, "bow", 2), Contents.of(7, List.of(new ItemList.Item("dirt", 64, null), new ItemList.Item("bow", 1, 9),
			new ItemList.Item("dirt", 10, null), new ItemList.Item("bow", 1, 300))));
	}

	@Test
	void forItemsOnlyTheChestsWithThemAreToldAndOnlyThese() {
		UsedPlaces places = places(chest(3, 2000, "cobblestone", 80, "torch", 3), chest(2, 2000, "dirt", 1), chest(1, 2000, "torch", 1),
			UsedPlace.station("furnace", at(4, 64, 0), 2000));
		assertEquals("""
			OK n=2
			- chest pos=1,64,0 dir=e dist=1 chest_free=7 items=torch:1 ago=0s
			- chest pos=3,64,0 dir=e dist=3 chest_free=7 items=cobblestone:80,torch:3 ago=0s
			not_found items=diamond,coal""", places.withItems(HERE, List.of("torch", "diamond", "cobblestone", "coal")).text());
	}

	@Test
	void forKindsOnlyThesePlacesAreTold() {
		UsedPlaces places = places(UsedPlace.bed("red_bed", at(1, 64, 0), 2000), UsedPlace.station("blast_furnace", at(2, 64, 0), 2000),
			UsedPlace.station("furnace", at(3, 64, 0), 2000), chest(4, 2000, "dirt", 1));
		assertEquals("""
			OK n=3
			- red_bed pos=1,64,0 dir=e dist=1 spawn=true ago=0s
			- blast_furnace pos=2,64,0 dir=e dist=2 ago=0s
			- furnace pos=3,64,0 dir=e dist=3 ago=0s
			not_found kinds=anvil""", places.ofKinds(HERE, List.of("bed", "furnace", "anvil")).text());
	}

	@Test
	void chestStandsForEverythingThatKeepsThings() {
		UsedPlaces places = places(UsedPlace.chest("barrel", at(1, 64, 0), null, contents("dirt", 1), 2000), chest(2, 2000, "dirt", 1),
			UsedPlace.station("furnace", at(3, 64, 0), 2000));
		assertEquals("""
			OK n=2
			- barrel pos=1,64,0 dir=e dist=1 chest_free=7 items=dirt:1 ago=0s
			- chest pos=2,64,0 dir=e dist=2 chest_free=7 items=dirt:1 ago=0s""", places.ofKinds(HERE, List.of("chest")).text());
		assertEquals("OK n=0\nnot_found kinds=trapped_chest", places.ofKinds(HERE, List.of("trapped_chest")).text());
	}

	@Test
	void aKindIsAnIdOrHowItEnds() {
		assertTrue(UsedPlace.isKind("chest", "chest"));
		assertTrue(UsedPlace.isKind("trapped_chest", "chest"));
		assertFalse(UsedPlace.isKind("chest", "trapped_chest"));
		assertFalse(UsedPlace.isKind("smithing_table", "thing_table"));
	}

	@Test
	void whatIsSeenLaterTakesThePlaceOfWhatWasThereBefore() {
		UsedPlaces places = places(chest(3, 100, "dirt", 1), chest(5, 100, "sand", 1)).with(chest(3, 200, "torch", 2));
		assertEquals(places(chest(5, 100, "sand", 1), chest(3, 200, "torch", 2)), places);
	}

	@Test
	void bothHalvesOfALargeChestAreOnePlace() {
		UsedPlace single = chest(3, 100, "dirt", 1);
		UsedPlace large = UsedPlace.chest("chest", at(4, 64, 0), new Pos(3, 64, 0), contents("torch", 2), 200);
		UsedPlace fromTheOther = UsedPlace.chest("chest", at(3, 64, 0), new Pos(4, 64, 0), contents("torch", 1), 300);
		assertEquals(places(large), places(single).with(large));
		assertEquals(places(fromTheOther), places(large).with(fromTheOther));
		assertEquals(UsedPlaces.NONE, places(large).without(OVERWORLD, new Pos(3, 64, 0)));
	}

	@Test
	void theSamePositionInAnotherDimensionIsAnotherPlace() {
		UsedPlaces places = places(chest(3, 100, "dirt", 1)).with(UsedPlace.station("furnace", new BlockPlace(NETHER, 3, 64, 0), 200));
		assertEquals(2, places.places().size());
		assertEquals(places, places.without("minecraft:the_end", new Pos(3, 64, 0)));
	}

	@Test
	void ofAllEnderChestsOnlyTheLastOneIsTold() {
		UsedPlace there = enderChest(new BlockPlace(NETHER, 9, 9, 9), 200, "coal", 1);
		UsedPlace chest = chest(1, 150, "dirt", 1);
		UsedPlaces places = places(chest, there);
		assertEquals(places, places(enderChest(at(2, 64, 0), 100, "diamond", 5), chest).with(there));
		UsedPlace again = enderChest(at(2, 64, 0), 300, "coal", 1);
		assertEquals(places(chest, again), places.without(NETHER, new Pos(9, 9, 9)).with(again));
	}

	@Test
	void whatIsInTheEnderChestIsStillKnownWhenAnotherChestStandsThere() {
		UsedPlace ender = enderChest(at(3, 64, 0), 100, "coal", 1);
		UsedPlace chest = chest(3, 200, "dirt", 1);
		assertEquals(places(ender, chest), places(ender).with(chest));
	}

	@Test
	void onlyTheLastBedIsTheSpawn() {
		UsedPlace first = UsedPlace.bed("red_bed", at(1, 64, 0), 100);
		UsedPlace table = UsedPlace.station("crafting_table", at(2, 64, 0), 200);
		UsedPlace second = UsedPlace.bed("blue_bed", at(3, 64, 0), 300);
		assertEquals(places(first, table), places(first).with(table));
		assertEquals(places(first.withoutSpawn(), table, second), places(first, table).with(second));
		assertFalse(first.withoutSpawn().spawn());
	}

	@Test
	void whenTheSpawnIsLostTheBedIsStillKnown() {
		UsedPlace bed = UsedPlace.bed("red_bed", at(1, 64, 0), 2000);
		assertEquals("OK n=1\n- red_bed pos=1,64,0 dir=e dist=1 ago=0s", places(bed).withoutSpawn().all(HERE).text());
	}

	@Test
	void comingOutOfAPortalKeepsWhereItLeads() {
		BlockPlace nether = new BlockPlace(NETHER, 1, 2, 3);
		UsedPlaces walked = places(UsedPlace.portal("nether_portal", at(1, 64, 0), nether, 100));
		assertEquals(places(UsedPlace.portal("nether_portal", at(1, 64, 0), nether, 200)), walked.with(UsedPlace.portal("nether_portal", at(1, 64, 0), null, 200)));
		BlockPlace other = new BlockPlace(NETHER, 7, 8, 9);
		UsedPlaces again = places(UsedPlace.portal("nether_portal", at(1, 64, 0), other, 300));
		assertEquals(again, walked.with(UsedPlace.portal("nether_portal", at(1, 64, 0), other, 300)));
		UsedPlaces furnace = places(UsedPlace.station("furnace", at(1, 64, 0), 300));
		assertEquals(furnace, walked.with(UsedPlace.station("furnace", at(1, 64, 0), 300)));
	}

	@Test
	void ofTooManyTheOneUsedTheLongestAgoIsForgotten() {
		UsedPlaces full = new UsedPlaces(IntStream.range(0, UsedPlaces.MAX).mapToObj(i -> UsedPlace.station("furnace", at(i, 64, 0), 100 + i)).toList());
		UsedPlaces places = full.with(UsedPlace.station("furnace", at(-1, 64, 0), 5000));
		assertEquals(UsedPlaces.MAX, places.places().size());
		assertEquals(at(1, 64, 0).x(), places.places().getFirst().pos().x());
		assertEquals(-1, places.places().getLast().pos().x());
	}

	@Test
	void aReplyThatWouldBeTooLongTellsTheNearestAndHowManyAreLeftOut() {
		UsedPlaces many = new UsedPlaces(IntStream.range(0, 300).mapToObj(i -> UsedPlace.station("furnace", at(300 - i, 64, 0), 2000)).toList());
		String reply = many.all(HERE).text();
		assertTrue(reply.startsWith("OK n=300 left_out="), reply.substring(0, 40));
		assertTrue(reply.contains(" hint=\"the nearest are told; to be told only of some, name items or kinds\"\n- furnace pos=1,64,0 dir=e dist=1 ago=0s\n"));
		long told = reply.lines().count() - 1;
		assertTrue(reply.contains("left_out=" + (300 - told) + " "));
		assertTrue(reply.length() > UsedPlaces.MAX_REPLY - 100 && reply.length() < UsedPlaces.MAX_REPLY + 1000, "" + reply.length());
	}

	@Test
	void aClockThatWasSetBackGivesNoTimeToCome() {
		assertEquals("OK n=1\n- loom pos=1,64,0 dir=e dist=1 ago=0s", places(UsedPlace.station("loom", at(1, 64, 0), 9999)).all(HERE).text());
	}

	private static UsedPlaces places(UsedPlace... places) {
		return new UsedPlaces(List.of(places));
	}

	private static BlockPlace at(int x, int y, int z) {
		return new BlockPlace(OVERWORLD, x, y, z);
	}

	private static UsedPlace chest(int x, long used, Object... items) {
		return UsedPlace.chest("chest", at(x, 64, 0), null, contents(items), used);
	}

	private static UsedPlace enderChest(BlockPlace at, long used, Object... items) {
		return UsedPlace.chest("ender_chest", at, null, contents(items), used);
	}

	/** @param items ids, each with how many there are of it */
	private static Contents contents(Object... items) {
		return Contents.of(7, IntStream.range(0, items.length / 2).mapToObj(i -> new ItemList.Item((String) items[2 * i], (Integer) items[2 * i + 1], null)).toList());
	}
}
