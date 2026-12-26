package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;

/** Whatever the player is doing when they fall, they come down in water that they pour, and take it back. */
public class FallingGameTest implements FabricClientGameTest {
	/** Enough to kill them: they have 20 health, and 3 blocks do not hurt. */
	private static final int DEADLY = 30;
	/** Three hearts and a half. */
	private static final int HURTS = 10;
	private static final int HARMLESS = 3;
	private static final BlockPos UNDER = new BlockPos(0, Y, 0);
	private static final List<String> WITH_WATER = List.of("iron_pickaxe", "water_bucket");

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
			BlockScene.build(ctx, server);
			server.runCommand("gamerule natural_health_regeneration false");
			// Water would go into leaves, and the post of a fence is not everywhere that the player lands on it.
			for (String ground : List.of("stone", "oak_leaves", "oak_fence")) {
				carry(ctx, server, 0, WITH_WATER);
				place(ctx, server, UNDER, ground);
				fall(ctx, server, mcp, 0.9, DEADLY);
				checkSaved(ctx, server, "onto " + ground);
			}
			place(ctx, server, UNDER, "stone");
			whileEating(ctx, server, mcp);
			notWhenItWouldNotHurt(ctx, server, mcp);
			notWithoutWater(ctx, server, mcp);
			notInTheNether(ctx, server, mcp);
		}
	}

	private static void whileEating(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bread", "water_bucket"));
		server.runOnServer(s -> player(s).getFoodData().setFoodLevel(10));
		ctx.waitFor(mc -> mc.player.getFoodData().getFoodLevel() == 10);
		JsonObject bread = new JsonObject();
		bread.addProperty("item", "bread");
		var meal = mcp.send("eat", bread);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		drop(ctx, server, 0.5, DEADLY);
		GotoDriver.checkStart("OK ate=bread", mcp.await(ctx, "eat", meal), "eat");
		checkSaved(ctx, server, "while eating");
	}

	private static void notWhenItWouldNotHurt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, WITH_WATER);
		fall(ctx, server, mcp, 0.5, HARMLESS);
		checkLeftAlone(ctx, server, 20, "from " + HARMLESS + " blocks");
		place(ctx, server, UNDER.below(), "stone");
		place(ctx, server, UNDER, "water");
		fall(ctx, server, mcp, 0.5, DEADLY);
		checkLeftAlone(ctx, server, 20, "into water");
		place(ctx, server, UNDER, "stone");
	}

	private static void notWithoutWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("iron_pickaxe", "bucket"));
		fall(ctx, server, mcp, 0.5, HURTS);
		checkLeftAlone(ctx, server, 20 - (HURTS - HARMLESS), "without water");
		server.runCommand("effect give @a instant_health 1 10");
	}

	private static void notInTheNether(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, WITH_WATER);
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		mcp.call(ctx, "get_status");
		server.runCommand("execute at @a run tp @a ~ ~" + HURTS + " ~");
		ctx.waitFor(mc -> !mc.player.onGround());
		land(ctx);
		checkLeftAlone(ctx, server, 20 - (HURTS - HARMLESS), "in the nether");
		check(server, Items.WATER_BUCKET, 1, "in the nether");
	}

	/** The AI has just called something, and thinks while they fall. */
	private static void fall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, double x, int blocks) {
		mcp.call(ctx, "get_status");
		drop(ctx, server, x, blocks);
		land(ctx);
	}

	/** Puts them up there, and waits until they fall: in the first tick they are still in the water in which they were before. */
	private static void drop(ClientGameTestContext ctx, TestServerContext server, double x, int blocks) {
		server.runCommand("tp @a " + x + " " + (FEET + blocks) + " 0.5");
		ctx.waitFor(mc -> !mc.player.onGround() && !mc.player.isInWater() && mc.player.getY() > FEET + 1);
	}

	/** Waits until they are down, and what they poured is back. */
	private static void land(ClientGameTestContext ctx) {
		ctx.waitFor(mc -> mc.player.onGround() || mc.player.isInWater());
		ctx.waitTicks(20);
	}

	private static void checkSaved(ClientGameTestContext ctx, TestServerContext server, String when) {
		checkHealth(server, 20, when);
		check(server, Items.WATER_BUCKET, 1, when);
		boolean wet = server.computeOnServer(s -> BlockPos.betweenClosedStream(UNDER.offset(-3, 0, -3), UNDER.offset(3, 3, 3))
			.anyMatch(pos -> s.overworld().getFluidState(pos).isSource()));
		if (wet) throw new AssertionError(when + ": the water should not be there any more");
		if (!ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) throw new AssertionError(when + ": the keyboard should move the player again");
	}

	/** They have not even taken the bucket in hand. */
	private static void checkLeftAlone(ClientGameTestContext ctx, TestServerContext server, float health, String when) {
		checkHealth(server, health, when);
		String inHand = ctx.computeOnClient(mc -> mc.player.getMainHandItem().getItem().toString());
		if (!inHand.equals("minecraft:iron_pickaxe")) throw new AssertionError(when + ": the player should still have the pickaxe in hand, and not " + inHand);
	}

	private static void checkHealth(TestServerContext server, float expected, String when) {
		float health = server.computeOnServer(s -> player(s).getHealth());
		if (health != expected) throw new AssertionError(when + ": the player should have " + expected + " health, but has " + health);
	}

	private static void check(TestServerContext server, Item item, int count, String when) {
		int carried = server.computeOnServer(s -> player(s).getInventory().countItem(item));
		if (carried != count) throw new AssertionError(when + ": the player should carry " + count + " " + item + ", but has " + carried);
	}
}
