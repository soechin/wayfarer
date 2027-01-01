package wayfarer.core.going;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeftoversTest {
	private static final Leftovers NONE = new Leftovers(List.of(), List.of());
	private static final Leftovers SOME = new Leftovers(List.of(DoorScene.door(0, 0), DoorScene.door(0, 2)), List.of(new Pos(4, 1, 5), new Pos(4, 2, 5)));

	@Test
	void aReplyNamesThemInItsFirstLine() {
		assertEquals(ToolResult.ok("OK killed=zombie left_open=0,1,0;0,1,2 left_blocks=4,1,5;4,2,5"), SOME.addedTo(ToolResult.ok("OK killed=zombie")));
		assertEquals(ToolResult.ok("OK killed=zombie left_open=0,1,0;0,1,2 left_blocks=4,1,5;4,2,5\ngot none=true"), SOME.addedTo(ToolResult.ok("OK killed=zombie\ngot none=true")));
	}

	@Test
	void anErrorNamesThemInItsReason() {
		assertEquals(ToolResult.error(ErrorCode.NOT_KILLED, "it got away; left open: oak_door at 0,1,0, oak_door at 0,1,2;"
			+ " blocks that you placed to climb and that are still there: 4,1,5, 4,2,5"), SOME.addedTo(ToolResult.error(ErrorCode.NOT_KILLED, "it got away")));
	}

	@Test
	void withoutAnyAReplyStaysAsItIs() {
		for (ToolResult reply : List.of(ToolResult.ok("OK killed=zombie"), ToolResult.error(ErrorCode.NOT_KILLED, "it got away"))) assertEquals(reply, NONE.addedTo(reply));
	}
}
