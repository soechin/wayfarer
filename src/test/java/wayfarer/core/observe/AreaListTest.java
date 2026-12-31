package wayfarer.core.observe;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaListTest {
	@Test
	void ofAirOnlyTheNumberIsTold() {
		assertEquals("OK from=1,64,-3 to=2,65,-3 air=4", AreaList.describe(new Box(1, 64, -3, 2, 65, -3), (_, _, _) -> AreaList.AIR));
	}

	@Test
	void aSingleBlockHasNoNumber() {
		assertEquals("OK from=1,64,-3 to=1,64,-3 air=0\n- stone at=1,64,-3", AreaList.describe(new Box(1, 64, -3, 1, 64, -3), (_, _, _) -> "stone"));
	}

	@Test
	void equalNeighborsAreJoinedInAllDirections() {
		assertEquals("OK from=-1,64,-3 to=1,65,0 air=0\n- stone n=24 at=-1..1,64..65,-3..0",
			AreaList.describe(new Box(-1, 64, -3, 1, 65, 0), (_, _, _) -> "stone"));
	}

	@Test
	void whatDoesNotFitIntoOneBoxTakesMore() {
		// Seen from above, with north at the top:
		assertArea("- stone n=7 at=0..3,0,0;0..1,0,1;3,0,1\n- dirt at=2,0,1", "####", "##d#");
	}

	@Test
	void noPlaceIsToldTwice() {
		assertArea("- stone n=5 at=1,0,0..2;0,0,1;2,0,1", ".#.", "###", ".#.");
	}

	@Test
	void aBoxGrowsUpOnlyAsAWhole() {
		assertEquals("OK from=0,0,0 to=1,2,0 air=1\n- stone n=5 at=0..1,0..1,0;0,2,0",
			AreaList.describe(new Box(0, 0, 0, 1, 2, 0), (x, y, _) -> x == 1 && y == 2 ? AreaList.AIR : "stone"));
	}

	@Test
	void kindsComeInTheOrderFromTheBottomUp() {
		Map<Integer, String> layers = Map.of(0, "stone", 1, "dirt", 2, "grass_block", 3, "dirt");
		assertEquals("OK from=0,0,0 to=0,3,0 air=0\n- stone at=0,0,0\n- dirt n=2 at=0,1,0;0,3,0\n- grass_block at=0,2,0",
			AreaList.describe(new Box(0, 0, 0, 0, 3, 0), (_, y, _) -> layers.get(y)));
	}

	@Test
	void whatIsUnknownIsNoAirAndComesLast() {
		Map<Integer, String> layers = Map.of(0, AreaList.OUTSIDE_WORLD, 1, AreaList.NOT_LOADED, 2, "stone", 3, AreaList.AIR);
		assertEquals("OK from=0,0,0 to=1,3,0 air=2\n- stone n=2 at=0..1,2,0\nnot_loaded n=2 at=0..1,1,0\noutside_world n=2 at=0..1,0,0",
			AreaList.describe(new Box(0, 0, 0, 1, 3, 0), (_, y, _) -> layers.get(y)));
	}

	@Test
	void theLongestReplyWithTwoKindsIsWhatTheLimitSays() {
		Box farAway = Box.between(-12345, -20, -12345, -12336, -11, -12336);
		String reply = AreaList.describe(farAway, (x, y, z) -> (x + y + z) % 2 == 0 ? "stone" : "dirt");
		assertTrue(reply.length() > 17_000 && reply.length() < 18_500, "was " + reply.length());
	}

	@Test
	void placesInAnyOrderAreJoined() {
		List<Pos> places = List.of(new Pos(2, 65, 0), new Pos(1, 64, 0), new Pos(7, 64, 0), new Pos(2, 64, 0), new Pos(1, 65, 0));
		assertEquals("1..2,64..65,0;7,64,0", Box.text(AreaList.joined(places)));
		assertEquals(List.of(), AreaList.joined(List.of()));
	}

	@Test
	void theLongestRowOfADesignIsOneBox() {
		List<Pos> row = IntStream.rangeClosed(1, AreaReader.MAX_PLACES).mapToObj(x -> new Pos(x, 64, 0)).toList();
		assertEquals("1..32768,64,0", Box.text(AreaList.joined(row)));
	}

	/** Checks what comes after the first line for one layer at y=0: {@code #} is stone, {@code d} dirt and {@code .} air. */
	private static void assertArea(String expected, String... rows) {
		Map<Character, String> kinds = Map.of('#', "stone", 'd', "dirt", '.', AreaList.AIR);
		String reply = AreaList.describe(new Box(0, 0, 0, rows[0].length() - 1, 0, rows.length - 1), (x, _, z) -> kinds.get(rows[z].charAt(x)));
		assertEquals(expected, reply.substring(reply.indexOf('\n') + 1));
	}
}
