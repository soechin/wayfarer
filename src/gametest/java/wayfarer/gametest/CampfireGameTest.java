package wayfarer.gametest;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.use;

/** {@code use} on campfires and candles. */
public class CampfireGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final String UNLIT = "campfire[lit=false]";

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
			carry(ctx, server, 0, List.of("stick", "flint_and_steel"));
			lightsWhatBurnsByItself(ctx, server, mcp);
			lightsNothingThatCannotBurnNow(ctx, server, mcp);
			lightsNoCampfireUnderThePlayer(ctx, server, mcp);
			lightsNoCampfireUnderAMob(ctx, server, mcp);
		}
	}

	private static void lightsWhatBurnsByItself(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (List<String> one : List.of(
			List.of("campfire[lit=false]", "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"),
			List.of("soul_campfire[lit=false]", "soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"),
			List.of("red_candle[candles=3]", "red_candle[candles=3,lit=true,waterlogged=false]"),
			List.of("candle_cake", "candle_cake[lit=true]"))) {
			place(ctx, server, FLOOR, one.getFirst());
			check("OK used=flint_and_steel pos=" + FLOOR_TEXT + " now=" + one.getLast(), use(ctx, mcp, "flint_and_steel", FLOOR), "on " + one.getFirst());
			expectLit(server, true, "after flint_and_steel on " + one.getFirst());
			clear(ctx, server);
		}
	}

	private static void lightsNothingThatCannotBurnNow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, "candle[lit=true]");
		check("ERR NOT_ALLOWED | candle at " + FLOOR_TEXT + " burns already | hint=leave it as it is, or pick another one", use(ctx, mcp, "flint_and_steel", FLOOR),
			"on a candle that burns");
		place(ctx, server, FLOOR, "campfire[lit=false,waterlogged=true]");
		check("ERR NOT_ALLOWED | campfire at " + FLOOR_TEXT + " is full of water, in which it cannot burn | hint=place one where there is no water",
			use(ctx, mcp, "flint_and_steel", FLOOR), "on a campfire in water");
		clear(ctx, server);
		place(ctx, server, FLOOR, "tnt");
		check("ERR NOT_ALLOWED | tnt is already there | hint=name the empty place beside it instead, or break it first", use(ctx, mcp, "flint_and_steel", FLOOR), "on tnt");
		expectOnServer(server, FLOOR, "tnt", "after flint_and_steel on tnt");
		clear(ctx, server);
	}

	private static void lightsNoCampfireUnderThePlayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos below = new BlockPos(0, FEET, 0);
		place(ctx, server, below, UNLIT);
		// Vanilla: a campfire is so high (CampfireBlock.SHAPE).
		standAt(ctx, server, 0.5, FEET + 7 / 16.0, 0.5);
		check("ERR NOT_ALLOWED | you are in that place, and campfire would hurt you | hint=call goto to a place beside it, then call it again",
			use(ctx, mcp, "flint_and_steel", below), "on the campfire that the player stands on");
		place(ctx, server, below, "air");
		standAt(ctx, server, 0.5, FEET, 0.5);
	}

	private static void lightsNoCampfireUnderAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR, UNLIT);
		summonVillager(ctx, server, FLOOR);
		check("ERR NOT_USED | something is in the way of using flint_and_steel at " + FLOOR_TEXT + ", such as a mob"
			+ " | hint=call use again; when that fails too, pick another place", use(ctx, mcp, "flint_and_steel", FLOOR), "on a campfire in which a villager stands");
		expectLit(server, false, "while a villager stands in it");
		removeVillager(ctx, server, FLOOR);
		clear(ctx, server);
	}

	private static void expectLit(TestServerContext server, boolean lit, String when) {
		boolean burns = server.computeOnServer(s -> s.overworld().getBlockState(FLOOR).getValue(BlockStateProperties.LIT));
		if (burns != lit) throw new AssertionError(when + ", what is at " + FLOOR_TEXT + " should " + (lit ? "" : "not ") + "burn on the server");
	}
}
