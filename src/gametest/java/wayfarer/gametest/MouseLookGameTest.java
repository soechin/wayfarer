package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * While the AI walks, the mouse turns only the camera, and it comes back 3 seconds after the last movement. When the walk ends meanwhile, the player looks
 * where the camera does, and the mouse turns them again.
 */
public class MouseLookGameTest implements FabricClientGameTest {
	private static final int FLOOR = 250;
	private static final int FEET = FLOOR + 1;
	/** Far enough that the camera comes back on the way: 3 seconds of walking are 13 blocks. */
	private static final int EAST = 40;
	/** Minecraft counts the way to the east as -90 degrees. */
	private static final float TO_THE_EAST = -90;
	/** So many pixels turn by 60 degrees to the right with the sensitivity that is set at first. */
	private static final int RIGHT = 400;
	private static final int DOWN = 100;
	/** Enough to tell that the camera has turned. */
	private static final float CLEARLY = 30;
	/** A little more than the 3 seconds. */
	private static final int UNTIL_IT_IS_BACK = 65;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround());
			server.runCommand("fill -2 " + FLOOR + " -2 " + (EAST + 2) + " " + FLOOR + " 2 stone");
			server.runCommand("tp @a 0.5 " + FEET + " 0.5 " + TO_THE_EAST + " 0");
			// The first tick after a teleport is not on the ground.
			ctx.waitTicks(2);
			ctx.waitFor(mc -> mc.player.getY() == FEET && mc.player.onGround());
			ctx.runOnClient(mc -> mc.mouseHandler.grabMouse());
			// Vanilla leaves out the first movement after the game has taken the mouse.
			ctx.getInput().moveCursor(1, 0);
			ctx.waitTick();

			var walk = mcp.send("goto", target());
			ctx.waitFor(mc -> mc.player.getX() > 2);
			ctx.getInput().moveCursor(RIGHT, DOWN);
			ctx.waitTicks(5);
			expectAhead(ctx, server);
			float turned = ctx.computeOnClient(MouseLookGameTest::aside);
			if (Math.abs(turned) < CLEARLY) throw new AssertionError("the camera should turn with the mouse, but is " + turned + " degrees beside the player");

			ctx.waitTicks(UNTIL_IT_IS_BACK);
			expectAhead(ctx, server);
			float left = ctx.computeOnClient(MouseLookGameTest::aside);
			if (left != 0) throw new AssertionError("the camera should be back, but is " + left + " degrees beside the player");
			if (walk.isDone()) throw new AssertionError("the way should be longer than that");

			while (!walk.isDone()) {
				ctx.getInput().moveCursor(RIGHT / 10.0, 0);
				ctx.waitTick();
			}
			String reply = mcp.await(ctx, "goto", walk);
			if (!reply.equals("OK pos=" + EAST + "," + FEET + ",0")) throw new AssertionError("the mouse should not disturb the walk: " + reply);
			ctx.waitTick();
			float yaw = ctx.computeOnClient(mc -> mc.player.getYRot());
			if (ctx.computeOnClient(MouseLookGameTest::aside) != 0) throw new AssertionError("the player should look where the camera does");
			ctx.getInput().moveCursor(RIGHT, 0);
			ctx.waitTicks(2);
			float after = ctx.computeOnClient(mc -> mc.player.getYRot());
			if (Math.abs(Mth.wrapDegrees(after - yaw)) < CLEARLY) throw new AssertionError("the mouse should turn the player again");
			if (ctx.computeOnClient(MouseLookGameTest::aside) != 0) throw new AssertionError("the camera should turn with the player");
		}
	}

	private static JsonObject target() {
		JsonObject args = new JsonObject();
		args.addProperty("x", EAST);
		args.addProperty("y", FEET);
		args.addProperty("z", 0);
		return args;
	}

	/** By how many degrees the camera looks beside where the player does, to the side. */
	private static float aside(Minecraft mc) {
		return Mth.wrapDegrees(mc.gameRenderer.mainCamera().yRot() - mc.player.getYRot());
	}

	/** The player goes on facing the way, for the server as well. */
	private static void expectAhead(ClientGameTestContext ctx, TestServerContext server) {
		float here = ctx.computeOnClient(mc -> Mth.wrapDegrees(mc.player.getYRot()));
		float there = server.computeOnServer(s -> Mth.wrapDegrees(BlockScene.player(s).getYRot()));
		float down = ctx.computeOnClient(mc -> mc.player.getXRot());
		if (Math.abs(here - TO_THE_EAST) > 5 || Math.abs(there - TO_THE_EAST) > 5 || down != 0)
			throw new AssertionError("the player should face the way, but looks to " + here + ", on the server " + there + ", and " + down + " down");
	}
}
