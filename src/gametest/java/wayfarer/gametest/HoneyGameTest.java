package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BeehiveBlock;

import java.util.List;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.use;

/** {@code use} on beehives and bee nests, which stand on a campfire in the floor. No bees live in them. */
public class HoneyGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final BlockPos FIRE = FLOOR.below();

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			// The honeycomb is pushed out of the beehive, and must not fly off the platform.
			server.runCommand("fill -12 " + BlockScene.Y + " -12 12 " + BlockScene.Y + " 14 stone keep");
			carry(ctx, server, 0, List.of("stick", "glass_bottle 2", "shears"));
			takesHoney(ctx, server, mcp);
			takesHoneycomb(ctx, server, mcp);
			takesNothingOutOfOneThatIsNotFull(ctx, server, mcp);
			takesNothingWithoutSmoke(ctx, server, mcp);
		}
	}

	private static void takesHoney(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FIRE, "soul_campfire");
		place(ctx, server, FLOOR, "bee_nest[honey_level=5]");
		check("OK used=glass_bottle pos=" + FLOOR_TEXT + " now=bee_nest[facing=north,honey_level=0] carry=honey_bottle left=1",
			use(ctx, mcp, "glass_bottle", FLOOR), "on a full bee nest");
		expectCarried(ctx, server, "glass_bottle 1, honey_bottle 1, shears 1, stick 1", "after honey");
		clear(ctx, server);
	}

	private static void takesHoneycomb(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FIRE, "campfire");
		place(ctx, server, FLOOR, "beehive[honey_level=5]");
		check("OK used=shears pos=" + FLOOR_TEXT + " now=beehive[facing=north,honey_level=0]\ngot\n- honeycomb n=3", use(ctx, mcp, "shears", FLOOR),
			"on a full beehive");
		expectCarried(ctx, server, "glass_bottle 1, honey_bottle 1, honeycomb 3, shears 1, stick 1", "after honeycomb");
		clear(ctx, server);
	}

	private static void takesNothingOutOfOneThatIsNotFull(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "beehive[honey_level=4]");
		check("ERR NOT_ALLOWED | beehive at " + FLOOR_TEXT + " has honey_level=4, and gives something only at 5"
			+ " | hint=use another one, or call it again when its bees have filled it", use(ctx, mcp, "glass_bottle", FLOOR), "on a beehive that is not full");
		clear(ctx, server);
	}

	private static void takesNothingWithoutSmoke(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FIRE, "campfire[lit=false]");
		place(ctx, server, FLOOR, "beehive[honey_level=5]");
		for (String item : List.of("glass_bottle", "shears")) {
			check("ERR NOT_ALLOWED | no campfire burns below beehive at " + FLOOR_TEXT + ", so its bees would attack you"
				+ " | hint=place a campfire below it, at most 5 blocks down with only air between them, or light the one that is there with flint_and_steel; then call it"
				+ " again",
				use(ctx, mcp, item, FLOOR), "with " + item + " on a beehive above a campfire that does not burn");
		}
		int honey = server.computeOnServer(s -> s.overworld().getBlockState(FLOOR).getValue(BeehiveBlock.HONEY_LEVEL));
		if (honey != 5) throw new AssertionError("without smoke, the beehive should stay full, but has honey_level=" + honey);
	}
}
