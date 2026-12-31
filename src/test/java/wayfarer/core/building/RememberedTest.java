package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RememberedTest {
	@Test
	void aBuildingCanBeGoneOnWith() {
		Remembered remembered = Remembered.of(new Unfinished("minecraft:overworld", Blueprint.read("stone at=0..8,64,0").design(), Map.of("stone", 3), Map.of()));
		assertNull(remembered.refusal());
		assertEquals("unfinished_build at=0..8,64,0 dim=minecraft:overworld missing=stone:1", remembered.line(_ -> 2));
	}

	@Test
	void withoutOneThereIsNoLine() {
		Remembered remembered = Remembered.of(null);
		assertEquals("ERR INVALID_ARGUMENT | no unfinished building is remembered in this world | hint=to begin one, call build with blocks", remembered.refusal().text());
		assertNull(remembered.line(_ -> 0));
	}

	@Test
	void oneThatCannotBeReadHasALineThatSaysSo() {
		Remembered remembered = Remembered.unreadable("the file is damaged", "tell the user");
		assertEquals("ERR NOT_READ | the file is damaged | hint=tell the user", remembered.refusal().text());
		assertEquals("unfinished_build unreadable=true hint=\"call build without blocks: the error says what to do\"", remembered.line(_ -> 0));
	}

	@Test
	void itsHelperBlocksAreKnownInItsDimension() {
		Map<Pos, String> helpers = Map.of(new Pos(9, 64, 0), "dirt");
		Remembered remembered = Remembered.of(new Unfinished("minecraft:overworld", Blueprint.read("stone at=0..8,64,0").design(), Map.of("stone", 3), helpers));
		assertEquals(helpers, remembered.helpers("minecraft:overworld"));
		assertEquals(Map.of(), remembered.helpers("minecraft:the_nether"));
		assertEquals(Map.of(), Remembered.NOTHING.helpers("minecraft:overworld"));
		ToolResult reply = ToolResult.ok("OK broke=1 pos=0,64,2");
		assertTrue(remembered.addTo(reply, "minecraft:overworld", Set.of(new Pos(9, 64, 0))).text().contains(" still_remembered=true "), "whoever comes down over them is told");
	}

	@Test
	void aBuildingIsStillRememberedWhenBlocksOfItWereTakenDown() {
		Remembered remembered = Remembered.of(new Unfinished("minecraft:overworld", Blueprint.read("stone at=0..8,64,0").design(), Map.of("stone", 3), Map.of()));
		ToolResult reply = ToolResult.ok("OK broke=1 pos=0,64,2");
		Set<Pos> gone = Set.of(new Pos(9, 64, 0), new Pos(8, 64, 0));
		assertEquals("OK broke=1 pos=0,64,2\nunfinished_build at=0..8,64,0 dim=minecraft:overworld still_remembered=true hint=\"to no longer remember it, call build with only"
			+ " forget=true; to go on with it, call build without blocks\"", remembered.addTo(reply, "minecraft:overworld", gone).text());
		assertSame(reply, remembered.addTo(reply, "minecraft:the_nether", gone));
		assertSame(reply, remembered.addTo(reply, "minecraft:overworld", Set.of(new Pos(9, 64, 0))), "beside it");
		assertSame(reply, Remembered.NOTHING.addTo(reply, "minecraft:overworld", gone));
		ToolResult paused = ToolResult.error(ErrorCode.PAUSED, "the player has paused you");
		assertSame(paused, remembered.addTo(paused, "minecraft:overworld", gone));
	}
}
