package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.function.Predicate;

import static wayfarer.gametest.BlockScene.*;
import static wayfarer.gametest.MobScene.*;

/** What the lines in the top-left corner say of what happens in the game. */
public class HudGameTest implements FabricClientGameTest {
	private static final BlockPos STONE = new BlockPos(2, FEET + 1, 0);
	/** Longer than what the player has picked up is shown. */
	private static final int LONG = 100;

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
			allowMonsters(server);
			dropLoot(server, false);
			widen(ctx, server);
			tellsWhatComesOfABlock(ctx, server, mcp);
			tellsAfterAFightWhatCameInIt(ctx, server, mcp);
		}
	}

	private static void tellsWhatComesOfABlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, STONE, "stone");
		carry(ctx, server, 0, List.of("stone_pickaxe"));
		String reply = mcp.call(ctx, "break_block", target(STONE));
		if (!reply.startsWith("OK broke=stone ")) throw new AssertionError("break_block: " + reply);
		await(ctx, lines -> lines.equals(List.of("AI: break the block", "Picked up: Cobblestone ×1")), "what came of the stone");
		await(ctx, lines -> lines.size() == 1, "the end of that");
	}

	/** The husk does nothing, and the player needs many minutes to kill it. Experience is no item. */
	private static void tellsAfterAFightWhatCameInIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		mcp.call(ctx, "get_status");
		summon(ctx, server, "husk", FLOOR, "NoAI:1b,Health:1000f,attributes:[{id:max_health,base:1000}]");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		server.runCommand("summon experience_orb 0.5 " + FEET + " 0.5 {Value:3}");
		server.runCommand("summon item 0.5 " + FEET + " 0.5 {Item:{id:bone,count:2}}");
		List<String> fighting = List.of("AI: fighting off Husk (B to stop)", "Picked up: Bone ×2");
		await(ctx, fighting::equals, "what came in the fight");
		ctx.waitTicks(LONG);
		await(ctx, fighting::equals, "the same, as long as the fight goes on");
		removeMobs(ctx, server);
		await(ctx, lines -> lines.equals(List.of("AI: check its status", "Picked up: Bone ×2")), "the same after the fight");
		await(ctx, lines -> lines.size() == 1, "the end of that");
		// Otherwise the next call would be refused, because the AI has not been told of the fight.
		mcp.call(ctx, "get_status");
	}

	private static void await(ClientGameTestContext ctx, Predicate<List<String>> lines, String what) {
		ctx.runOnClient(_ -> HudFrames.begin());
		for (int i = 0; i < LONG; i++) {
			ctx.waitTick();
			if (ctx.computeOnClient(_ -> HudFrames.all().stream().anyMatch(lines))) return;
		}
		throw new AssertionError("the screen should show " + what + ", but showed " + ctx.computeOnClient(_ -> HudFrames.all().stream().distinct().toList()));
	}
}
