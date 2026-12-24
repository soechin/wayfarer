package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.observe.NearbyList.Thing;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NearbyListTest {
	@Test
	void nothingGivesNoLines() {
		assertEquals(List.of(), NearbyList.lines(0, 64, 0, List.of()));
	}

	@Test
	void oneLinePerKindWithTheNearestFirst() {
		List<String> lines = NearbyList.lines(12.5, 64, -4.5, List.of(
			new Thing("pig", 20.5, 64, -4.5),
			new Thing("pig", 15.5, 64, -4.5),
			new Thing("cow", 12.5, 64, -10.5)));
		assertEquals(List.of(
			"pig n=2 pos=15,64,-5 dir=e dist=3 others=20,64,-5",
			"cow pos=12,64,-11 dir=n dist=6"), lines);
	}

	@Test
	void aPileCountsAsManyAsItHolds() {
		List<String> lines = NearbyList.lines(0, 64, 0, List.of(
			new Thing("torch", 20, 2, 64, 0),
			new Thing("torch", 3, 4, 64, 0),
			new Thing("coal", 7, 0, 64, 6)));
		assertEquals(List.of(
			"torch n=23 pos=2,64,0 dir=e dist=2 others=4,64,0",
			"coal n=7 pos=0,64,6 dir=s dist=6"), lines);
	}

	@Test
	void nearerKindsComeFirst() {
		List<String> lines = NearbyList.lines(0, 64, 0, List.of(
			new Thing("zombie", -10, 66, 10),
			new Thing("sheep", 1, 64, 0)));
		assertEquals(List.of(
			"sheep pos=1,64,0 dir=e dist=1",
			"zombie pos=-10,66,10 dir=sw dist=14"), lines);
	}

	@Test
	void heightCountsInTheDistance() {
		List<String> lines = NearbyList.lines(0, 64, 0, List.of(
			new Thing("bat", 0, 70, 0),
			new Thing("sheep", 3, 64, 0)));
		assertEquals(List.of(
			"sheep pos=3,64,0 dir=e dist=3",
			"bat pos=0,70,0 dir=here dist=6"), lines);
	}

	@Test
	void sameDistanceGoesByName() {
		List<String> lines = NearbyList.lines(0, 64, 0, List.of(
			new Thing("pig", 2, 64, 0),
			new Thing("cow", -2, 64, 0)));
		assertEquals("cow pos=-2,64,0 dir=w dist=2", lines.getFirst());
	}

	@Test
	void ofAKindOnlyTheNearestFewAreListed() {
		List<Thing> things = new ArrayList<>();
		for (int i = NearbyList.MAX_EACH + 1; i > 0; i--) things.add(new Thing("oak_log", i, 64, 0));
		String line = NearbyList.lines(0, 64, 0, things).getFirst();
		assertTrue(line.startsWith("oak_log n=" + things.size() + " pos=1,64,0 dir=e dist=1 others=2,64,0;3,64,0;"), line);
		assertTrue(line.endsWith(";" + NearbyList.MAX_EACH + ",64,0"), line);
	}

	@Test
	void aKindOfWhichThereIsNoneHasNoLine() {
		KindNearby lava = new KindNearby("lava", 0, 64, 0);
		KindNearby obsidian = new KindNearby("obsidian", 0, 64, 0);
		obsidian.add(1, 0, 60, 0);
		assertTrue(lava.none());
		assertEquals(List.of("obsidian pos=0,60,0 dir=here dist=4"), NearbyList.lines(List.of(lava, obsidian)));
	}

	@Test
	void theFirstOfTwoAtTheSameDistanceComesFirst() {
		String line = NearbyList.lines(0, 64, 0, List.of(new Thing("pig", 3, 64, 0), new Thing("pig", 0, 64, 2), new Thing("pig", -2, 64, 0))).getFirst();
		assertEquals("pig n=3 pos=0,64,2 dir=s dist=2 others=-2,64,0;3,64,0", line);
	}
}
