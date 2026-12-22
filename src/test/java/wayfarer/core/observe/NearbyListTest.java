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
		List<String> lines = NearbyList.lines(0.5, 64, 0.5, List.of(
			new Thing("pig", 8.5, 64, 0.5),
			new Thing("pig", 3.5, 64, 0.5),
			new Thing("cow", 0.5, 64, -5.5)));
		assertEquals(List.of(
			"pig n=2 pos=3,64,0 dir=e dist=3 others=8,64,0",
			"cow pos=0,64,-6 dir=n dist=6"), lines);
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
}
