package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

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
	/** The north end of a {@link #tunnel}, so deep in the rock that no daylight gets there. */
	static final BlockPos TUNNEL = new BlockPos(0, Y - 6, -SIDE + 1);
	/** So far south from there is still in the rock, and farther than the light of one torch gets (13 blocks) and so for two. */
	static final int TUNNEL_LENGTH = 18;

	private RockScene() {
	}

	/** The rock with nothing on it. */
	static void rock(TestServerContext server) {
		fill(server, CORNER, new BlockPos(SIDE, Y, SOUTH), "stone");
		fill(server, new BlockPos(-SIDE, FEET, -SIDE), OPPOSITE, "air");
	}

	/** The rock with a tunnel in it from the north to the south, so many blocks long and closed on all sides, and the player at its north end in the dark. */
	static void tunnel(ClientGameTestContext ctx, TestServerContext server, int length) {
		rock(server);
		fill(server, TUNNEL, TUNNEL.offset(0, 1, length - 1), "air");
		GotoDriver.teleport(ctx, server, TUNNEL.getX(), TUNNEL.getY(), TUNNEL.getZ());
		ctx.waitFor(mc -> mc.level.getBrightness(LightLayer.SKY, TUNNEL) == 0 && mc.level.getBrightness(LightLayer.BLOCK, TUNNEL) == 0);
	}

	/** That there are two torches, and no place in the whole length of the tunnel without light from them. */
	static void checkTunnelIsLit(TestServerContext server) {
		checkCount(server, Blocks.TORCH, 2, "torches in the tunnel");
		for (int i = 0; i < TUNNEL_LENGTH; i++) {
			BlockPos place = TUNNEL.south(i);
			if (server.computeOnServer(s -> s.overworld().getBrightness(LightLayer.BLOCK, place)) == 0) throw new AssertionError("it is dark at " + text(place));
		}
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
