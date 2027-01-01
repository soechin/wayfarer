package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.teleport;
import static wayfarer.gametest.RockScene.SIDE;
import static wayfarer.gametest.RockScene.SOUTH;
import static wayfarer.gametest.RockScene.fill;
import static wayfarer.gametest.RockScene.rock;

/**
 * Magma blocks, which burn whoever does not sneak on them: {@code goto} leads over them, around a corner, up and down; {@code mine} and {@code make_path} get
 * through a layer of them, and to what is in the middle of them. All three lead down from them only with health to spare. The player neither gets hurt there nor
 * while nobody tells them what to do, apart from the step down from a magma block.
 */
public class MagmaGameTest implements FabricClientGameTest {
	private static final String MAGMA = "magma_block";
	private static final String ORE = "nether_quartz_ore";
	/** Longer than it takes for a magma block to hurt twice: vanilla lets 10 ticks pass in between ({@code LivingEntity.hurtServer}). */
	private static final int THINKING_TICKS = 40;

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
			// Otherwise what burns the player has healed again when a scenario looks.
			server.runCommand("gamerule natural_health_regeneration false");
			walksAcrossAndUp(ctx, server, mcp);
			fallsOntoIt(ctx, server, mcp);
			stepsDownFromItWithHealthToSpare(ctx, server, mcp);
			for (String tool : List.of("mine", "make_path")) {
				getsToWhatIsInTheMiddle(ctx, server, mcp, tool);
				getsThroughALayer(ctx, server, mcp, tool);
				getsBelowItOnlyWithHealthToSpare(ctx, server, mcp, tool);
			}
		}
	}

	/** Only one block wide, so that the player cannot cut the corners, and with nothing around it, so that there is no other way. */
	private static void walksAcrossAndUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos start = new BlockPos(0, Y, -6);
		nothing(server);
		fill(server, start, start.south(2), "stone");
		fill(server, start.south(3), start.south(6), MAGMA);
		fill(server, start.offset(1, 0, 6), start.offset(3, 0, 6), MAGMA);
		fill(server, start.offset(3, 1, 7), start.offset(3, 1, 8), MAGMA);
		fill(server, start.offset(3, 2, 9), start.offset(3, 2, 10), "stone");
		walks(ctx, server, mcp, start, start.offset(3, 2, 10), "across magma blocks and up");
		checkHealth(ctx, 20, 20, "across magma blocks and up");
	}

	private static void fallsOntoIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos start = new BlockPos(0, Y, -6);
		nothing(server);
		fill(server, start, start.south(2), "stone");
		fill(server, start.offset(0, -3, 3), start.offset(0, -3, 5), MAGMA);
		fill(server, start.offset(0, -3, 6), start.offset(0, -3, 8), "stone");
		walks(ctx, server, mcp, start, start.offset(0, -3, 8), "down onto magma blocks");
		checkHealth(ctx, 20, 20, "down onto magma blocks");
	}

	/** Whether it burns the player there depends on when the server learns of it. */
	private static void stepsDownFromItWithHealthToSpare(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos start = new BlockPos(0, Y, -6);
		BlockPos end = start.offset(0, -2, 8);
		nothing(server);
		fill(server, start, start.south(2), "stone");
		fill(server, start.south(3), start.south(4), MAGMA);
		fill(server, start.offset(0, -1, 5), start.offset(0, -1, 6), MAGMA);
		fill(server, start.offset(0, -2, 7), end, "stone");
		walks(ctx, server, mcp, start, end, "down from magma blocks");
		checkHealth(ctx, 18, 20, "down from magma blocks");
		stand(ctx, server, start);
		server.runCommand("damage @p 14");
		ctx.waitFor(mc -> mc.player.getHealth() == 6);
		checkStart("ERR NO_PATH | ", mcp.call(ctx, "goto", target(end.above())), "down from magma blocks with 3 hearts");
		checkHealth(ctx, 6, 6, "with 3 hearts");
	}

	/** They go on sneaking there, until somebody at the keyboard moves. */
	private static void getsToWhatIsInTheMiddle(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool) {
		BlockPos ore = new BlockPos(0, FEET, 11);
		rock(server);
		fill(server, new BlockPos(-SIDE, Y - 4, 3), new BlockPos(SIDE, FEET + 6, SOUTH), MAGMA);
		digs(ctx, server, mcp, tool, ore, "in the middle of magma blocks");
		if (!ctx.computeOnClient(mc -> mc.level.getBlockState(mc.player.getOnPos()).is(Blocks.MAGMA_BLOCK))) throw new AssertionError(tool + ": the player should stand on a magma block");
		ctx.waitTicks(THINKING_TICKS);
		checkHealth(ctx, 20, 20, tool + " in the middle of magma blocks");
	}

	/** They dig stairs down through it, of which one step is of magma. */
	private static void getsThroughALayer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool) {
		BlockPos ore = new BlockPos(0, Y - 9, 6);
		rock(server);
		fill(server, new BlockPos(-SIDE, Y - 3, -SIDE), new BlockPos(SIDE, Y - 3, SOUTH), MAGMA);
		digs(ctx, server, mcp, tool, ore, "below a layer of magma blocks");
		checkKeyboard(ctx, tool + " below a layer of magma blocks");
		checkHealth(ctx, 19, 20, tool + " below a layer of magma blocks");
	}

	/**
	 * The only way to the ore is a step down from a magma block, from where it is out of reach. They carry no blocks, with which {@code make_path} could make another
	 * way.
	 */
	private static void getsBelowItOnlyWithHealthToSpare(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool) {
		BlockPos start = new BlockPos(0, Y, -6);
		BlockPos ore = start.south(13);
		nothing(server);
		fill(server, start, start.south(2), "stone");
		fill(server, start.south(3), start.south(4), MAGMA);
		fill(server, start.offset(0, -1, 5), ore.below(), "stone");
		fill(server, ore, ore, ORE);
		stand(ctx, server, start);
		carry(ctx, server, 0, List.of("iron_pickaxe"));
		server.runCommand("damage @p 14");
		ctx.waitFor(mc -> mc.player.getHealth() == 6 && mc.level.getBlockState(ore).is(Blocks.NETHER_QUARTZ_ORE));
		String refusal = tool.equals("mine") ? "ERR NOT_MINED | could not mine any " + ORE + ": no way to " : "ERR NO_PATH | no way to ";
		checkStart(refusal + text(ore) + " by walking", call(ctx, mcp, tool, ore), tool + " below magma blocks with 3 hearts");
		checkHealth(ctx, 6, 6, tool + " below magma blocks with 3 hearts");
		stand(ctx, server, start);
		checkStart(done(tool, ore), call(ctx, mcp, tool, ore), tool + " below magma blocks");
		checkHealth(ctx, 19, 20, tool + " below magma blocks");
	}

	private static void digs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool, BlockPos ore, String where) {
		fill(server, ore, ore, ORE);
		stand(ctx, server, new BlockPos(0, Y, -2));
		carry(ctx, server, 0, List.of("iron_pickaxe", "cobblestone 32"));
		ctx.waitFor(mc -> mc.level.getBlockState(ore).is(Blocks.NETHER_QUARTZ_ORE));
		checkStart(done(tool, ore), call(ctx, mcp, tool, ore), tool + " " + where);
	}

	private static String call(ClientGameTestContext ctx, McpTestClient mcp, String tool, BlockPos ore) {
		JsonObject args = target(ore);
		if (tool.equals("mine")) args.addProperty("count", 1);
		return mcp.call(ctx, tool, args);
	}

	/** How the reply begins when they have got to the ore. */
	private static String done(String tool, BlockPos ore) {
		return tool.equals("mine") ? "OK mined=" + ORE + " n=1 " : "OK pos=" + text(ore) + " ";
	}

	/** Air where the rock is, so that there is only the way that a scenario builds. */
	private static void nothing(TestServerContext server) {
		fill(server, RockScene.CORNER, RockScene.OPPOSITE, "air");
	}

	/** From one floor to the other. */
	private static void walks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos from, BlockPos to, String when) {
		stand(ctx, server, from);
		GotoDriver.check("OK pos=" + text(to.above()), mcp.call(ctx, "goto", target(to.above())), when);
		checkKeyboard(ctx, when);
	}

	/** On that floor, with all of their health. */
	private static void stand(ClientGameTestContext ctx, TestServerContext server, BlockPos floor) {
		teleport(ctx, server, floor.getX(), floor.getY() + 1, floor.getZ());
		server.runCommand("effect give @a instant_health 1 10 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
		// The client gets what a command fills a little later than the server.
		ctx.waitTicks(5);
	}

	private static void checkHealth(ClientGameTestContext ctx, int least, int most, String when) {
		// The client learns of it a little later.
		ctx.waitTicks(5);
		float health = ctx.computeOnClient(mc -> mc.player.getHealth());
		if (health < least || health > most) throw new AssertionError(when + ": the player should have from " + least + " to " + most + " health left, but has " + health);
	}
}
