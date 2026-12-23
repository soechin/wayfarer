package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;
import static wayfarer.gametest.UseDriver.use;

/** {@code use} with what is clicked on a block in a real world: flint and steel. */
public class UseOnBlockGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final String LIT = "OK used=flint_and_steel pos=" + FLOOR_TEXT + " now=";
	/** Generating the nether takes longer than {@code waitFor} waits by itself (200 ticks). */
	private static final int NETHER_TICKS = 2000;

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
			lightsFire(ctx, server, mcp);
			lightsNoFireWhereItMayNot(ctx, server, mcp);
			lightsNoCampfire(ctx, server, mcp);
			lightsAPortal(ctx, server, mcp);
		}
	}

	/** The planks are just out of its range. */
	private static void lightsFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FLOOR.east(3), "oak_planks");
		place(ctx, server, FLOOR.above(6), "oak_planks");
		check(LIT + "fire", use(ctx, mcp, "flint_and_steel", FLOOR), "on stone");
		expectOnServer(server, FLOOR, "fire", "on stone");
		place(ctx, server, FLOOR.above(6), "air");
		clear(ctx, server);
	}

	private static void lightsNoFireWhereItMayNot(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String away = " | hint=light it at least 3 blocks beside or above what burns, or 6 below it";
		for (BlockPos near : List.of(FLOOR.south(), FLOOR.east(2), FLOOR.above(5))) {
			for (String burns : List.of("oak_planks", "tnt")) {
				place(ctx, server, near, burns);
				check("ERR NOT_ALLOWED | the fire would spread to " + burns + " at " + text(near) + away, use(ctx, mcp, "flint_and_steel", FLOOR),
					"with " + burns + " near");
			}
			place(ctx, server, near, "air");
		}
		BlockPos feet = new BlockPos(0, FEET, 0);
		check("ERR NOT_ALLOWED | you are in that place, and fire would hurt you | hint=pick another place",
			use(ctx, mcp, "flint_and_steel", feet), "on the player");
		place(ctx, server, FRONT.south(), "stone");
		check("ERR NOT_ALLOWED | fire does not hold there; it may need a certain block below or beside it | hint=pick another place",
			use(ctx, mcp, "flint_and_steel", FRONT), "with nothing below");
		place(ctx, server, FLOOR, "torch");
		check("ERR NOT_ALLOWED | torch is already there | hint=pick another place", use(ctx, mcp, "flint_and_steel", FLOOR), "on a torch");
		clear(ctx, server);
	}

	/** The player sees only the bottom of the campfire, and a click on that would light the campfire. */
	private static void lightsNoCampfire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos below = FRONT.above();
		BlockPos campfire = below.above();
		place(ctx, server, FRONT, "stone");
		place(ctx, server, campfire, "campfire[lit=false]");
		check("ERR CANNOT_REACH | you see no side of a block beside " + text(below) + " to place it against"
			+ " | hint=go beside it, where there is room above it, or place a block beside it first",
			use(ctx, mcp, "flint_and_steel", below), "below a campfire");
		if (server.computeOnServer(s -> s.overworld().getBlockState(campfire).getValue(BlockStateProperties.LIT))) {
			throw new AssertionError("the campfire should not be lit");
		}
		clear(ctx, server);
	}

	/** The planks touch the portal, but there is no fire that could burn them. */
	private static void lightsAPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		buildFrame(ctx, server);
		place(ctx, server, FLOOR.south(), "oak_planks");
		check(LIT + "nether_portal", use(ctx, mcp, "flint_and_steel", FLOOR), "in a portal frame");
		expectOnServer(server, FLOOR.east().above(2), "nether_portal", "in a portal frame");
		clear(ctx, server);
		// The only way through, because goto keeps out of a portal.
		buildFrame(ctx, server);
		GotoDriver.teleport(ctx, server, FLOOR.getX(), FLOOR.getY(), FLOOR.getZ());
		check(LIT + "nether_portal", use(ctx, mcp, "flint_and_steel", FLOOR), "in the frame the player stands in");
		ctx.waitFor(mc -> mc.player != null && mc.player.level().dimension().equals(Level.NETHER), NETHER_TICKS);
	}

	/** A frame of obsidian around the empty place on the floor in front of the player, two wide and three high. */
	private static void buildFrame(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -1 " + Y + " 2 2 " + (FEET + 3) + " 2 obsidian");
		server.runCommand("fill 0 " + FEET + " 2 1 " + (FEET + 2) + " 2 air");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(2, FEET + 3, 2)).is(Blocks.OBSIDIAN)
			&& BlockPos.betweenClosedStream(0, FEET, 2, 1, FEET + 2, 2).allMatch(mc.level::isEmptyBlock));
	}
}
