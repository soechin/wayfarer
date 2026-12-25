package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.text;

/** What the scenarios for making paths and mining share: a rock high in the air with a flat top, large enough to dig in. */
final class RockScene {
	/** The rock reaches this far to the west, north and east of the middle, and its top is the floor at {@link BlockScene#Y}. */
	static final int SIDE = 8;
	static final int SOUTH = 12;
	static final int DEPTH = 12;
	/** As high as anything that a scenario builds on the rock. */
	static final int ABOVE = 8;
	static final BlockPos CORNER = new BlockPos(-SIDE, Y - DEPTH, -SIDE);
	static final BlockPos OPPOSITE = new BlockPos(SIDE, Y + ABOVE, SOUTH);

	private RockScene() {
	}

	/** The rock with nothing on it. */
	static void rock(TestServerContext server) {
		fill(server, CORNER, new BlockPos(SIDE, Y, SOUTH), "stone");
		fill(server, new BlockPos(-SIDE, FEET, -SIDE), OPPOSITE, "air");
	}

	static void fill(TestServerContext server, BlockPos from, BlockPos to, String block) {
		server.runCommand("fill " + text(from).replace(',', ' ') + " " + text(to).replace(',', ' ') + " " + block);
	}

	/** How many of these blocks there are in the rock and above it, on the server. */
	static int count(TestServerContext server, Block block) {
		return server.computeOnServer(s -> (int) BlockPos.betweenClosedStream(CORNER, OPPOSITE).filter(pos -> s.overworld().getBlockState(pos).is(block))
			.count());
	}

	static void checkCount(TestServerContext server, Block block, int expected, String what) {
		int count = count(server, block);
		if (count != expected) throw new AssertionError(what + ": expected " + expected + " but there are " + count);
	}
}
