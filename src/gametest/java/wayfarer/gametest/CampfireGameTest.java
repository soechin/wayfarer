package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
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
			cooksFood(ctx, server, mcp);
			cooksNothingWithoutACampfireThatBurns(ctx, server, mcp);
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

	/** Until it is done. The first call asks for more than there is, and the second for more than fits. */
	private static void cooksFood(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "beef 3", "potato 3"));
		place(ctx, server, FLOOR, "campfire");
		check("OK used=beef n=3 pos=" + FLOOR_TEXT + " now=campfire cooking=3 done_in=30s left=0", use(ctx, mcp, "beef", FLOOR, 5), "with all beef on a campfire");
		check("OK used=potato pos=" + FLOOR_TEXT + " now=campfire cooking=4 done_in=30s left=2", use(ctx, mcp, "potato", FLOOR, 3), "with potatoes for the last place");
		check("ERR NOT_ALLOWED | 4 pieces lie on campfire at " + FLOOR_TEXT
			+ " already, and no more fit | hint=use another campfire, or call it again when one of them is done, which takes at most 30 seconds",
			use(ctx, mcp, "potato", FLOOR), "on a full campfire");
		expectCarried(ctx, server, "potato 2, stick 1", "with a full campfire");

		// What drops flies some blocks away, and must get neither to the player nor off the platform.
		server.runCommand("fill -12 " + BlockScene.Y + " -12 12 " + BlockScene.Y + " 14 stone keep");
		GotoDriver.teleport(ctx, server, 0, FEET, -10);
		// Vanilla: it takes 600 ticks, and then the client has to hear of what has dropped.
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(FLOOR).inflate(8)).stream().mapToInt(e -> e.getItem().getCount()).sum() == 4, 620);
		String around = mcp.call(ctx, "get_surroundings", new JsonObject());
		if (!around.contains("- cooked_beef n=3 pos=") || !around.contains("- baked_potato pos=")) {
			throw new AssertionError("what is done should lie around the campfire, but get_surroundings says <" + around + ">");
		}
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("kill @e[type=item]");
		clear(ctx, server);
	}

	private static void cooksNothingWithoutACampfireThatBurns(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "beef 3"));
		place(ctx, server, FLOOR, UNLIT);
		check("ERR NOT_ALLOWED | campfire at " + FLOOR_TEXT + " does not burn, so nothing cooks on it | hint=light it with flint_and_steel first",
			use(ctx, mcp, "beef", FLOOR), "on a campfire that does not burn");
		place(ctx, server, FLOOR, "stone");
		check("ERR NOT_ALLOWED | beef does nothing to stone at " + FLOOR_TEXT + " | hint=name the position of a campfire that burns, to cook it",
			use(ctx, mcp, "beef", FLOOR), "on stone");
		expectCarried(ctx, server, "beef 3, stick 1", "where nothing can be cooked");
		clear(ctx, server);
	}

	private static void expectLit(TestServerContext server, boolean lit, String when) {
		boolean burns = server.computeOnServer(s -> s.overworld().getBlockState(FLOOR).getValue(BlockStateProperties.LIT));
		if (burns != lit) throw new AssertionError(when + ", what is at " + FLOOR_TEXT + " should " + (lit ? "" : "not ") + "burn on the server");
	}
}
