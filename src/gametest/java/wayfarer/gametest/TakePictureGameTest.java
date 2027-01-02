package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import wayfarer.gametest.TakenPicture.Paint;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.place;

/**
 * {@code take_picture} shows what is behind the player and what is below a camera high above them, each time as it is now and with nothing in it that is not in the
 * world, while the player goes on looking where they did, for the server as well. It refuses outside a world and where the camera would be inside a block.
 */
public class TakePictureGameTest implements FabricClientGameTest {
	/** In a red wall behind the player, which fills the picture: it is so high that the camera looks up, over the end of the floor. */
	private static final BlockPos BEHIND = new BlockPos(0, FEET + 3, -4);
	/** In a yellow one before them, right above the block at which they aim. */
	private static final BlockPos BEFORE = new BlockPos(0, FEET + 2, 3);
	private static final String FROM_THE_EYES = "OK pos=0," + FEET + ",0 dir=";
	private static final String NOON = " time=day weather=clear";

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", mcp.call(ctx, "take_picture", at(BEHIND)), "on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			BlockScene.build(ctx, server);
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("fill -12 " + (Y - 1) + " -4 12 " + (Y + 13) + " -4 red_concrete");
			server.runCommand("fill -6 " + FEET + " 3 6 " + (Y + 8) + " 3 yellow_concrete");
			ctx.waitFor(mc -> mc.level.getBlockState(BEHIND).is(Blocks.CONCRETE.red()) && mc.level.getBlockState(BEFORE).is(Blocks.CONCRETE.yellow()));
			// A hand with something in it would be in the corner of the picture.
			BlockScene.carry(ctx, server, 0, List.of("diamond_block"));
			ctx.waitFor(mc -> mc.hitResult != null && mc.hitResult.getLocation().z == BEFORE.getZ());

			fromTheEyes(ctx, server, mcp);
			fromBehindTheirBack(ctx, mcp);
			fromAbove(ctx, server, mcp);
			whileTheyDig(ctx, server, mcp);
		}
	}

	private static void fromTheEyes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		TakenPicture behind = take(ctx, server, mcp, at(BEHIND), "behind the player");
		check(FROM_THE_EYES + "n dist=4" + NOON, behind.text(), "behind the player");
		behind.expectPlain(Paint.RED, "behind the player");
		TakenPicture before = take(ctx, server, mcp, at(BEFORE), "before the player");
		check(FROM_THE_EYES + "s dist=3" + NOON, before.text(), "before the player");
		before.expectPlain(Paint.YELLOW, "a block at which the player aims");

		place(ctx, server, BEHIND, "lime_concrete");
		take(ctx, server, mcp, at(BEHIND), "after a change").expect(Paint.LIME, 0, 0, "a block that has just been placed");
		place(ctx, server, BEHIND, "red_concrete");

		var first = mcp.send("take_picture", at(BEFORE));
		var second = mcp.send("take_picture", at(BEHIND));
		TakenPicture.await(ctx, first).expectPlain(Paint.YELLOW, "the first of two at the same time");
		TakenPicture.await(ctx, second).expectPlain(Paint.RED, "the second of two at the same time");

		TakenPicture far = take(ctx, server, mcp, at(new BlockPos(100_000, Y, 0)), "a place far away");
		check(FROM_THE_EYES + "e dist=100000" + NOON + " not_loaded=true hint=\"the game has not loaded the block in the middle of the picture: go closer to it with goto, then call "
			+ "take_picture again\"", far.text(), "a place far away");
	}

	/** A player who watches themselves from behind is not in the picture from their eyes. */
	private static void fromBehindTheirBack(ClientGameTestContext ctx, McpTestClient mcp) {
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		TakenPicture.await(ctx, mcp.send("take_picture", at(BEHIND))).expectPlain(Paint.RED, "with the view from behind");
		ctx.waitTick();
		if (!ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().isDetached())) throw new AssertionError("the view should be from behind the player again");
		ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
	}

	private static void fromAbove(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -3 " + Y + " -3 3 " + Y + " -2 lime_concrete");
		server.runCommand("fill -3 " + Y + " 2 3 " + Y + " 2 blue_concrete");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, -2)).is(Blocks.CONCRETE.lime()) && mc.level.getBlockState(new BlockPos(0, Y, 2)).is(Blocks.CONCRETE.blue()));
		TakenPicture floor = take(ctx, server, mcp, above(20), "from above");
		check("OK pos=0," + FEET + ",0 camera=0," + (FEET + 21) + ",0 dir=n dist=22" + NOON, floor.text(), "from above");
		// At 22 blocks one block is 3 % of the height.
		floor.expect(Paint.LIME, 0, -7, "to the north of the player");
		floor.expect(Paint.BLUE, 0, 6, "to the south of the player");
		floor.expect(Paint.GRAY, 6, 0, "beside the player");
		if (IntStream.rangeClosed(-2, 2).allMatch(right -> floor.has(Paint.GRAY, right, 0))) throw new AssertionError("the player should be in the picture from above");

		place(ctx, server, new BlockPos(0, FEET + 6, 0), "stone");
		check("ERR NOT_ALLOWED | the camera would be inside stone | hint=call take_picture again with another up; without up, the picture is from your eyes",
			mcp.call(ctx, "take_picture", above(5)), "inside a roof");
		take(ctx, server, mcp, above(10), "over a roof").expect(Paint.GRAY, 0, 0, "a roof from above");
	}

	/** Neither the frame around what they dig nor the orange on it is in the picture, and they go on digging. */
	private static void whileTheyDig(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -6 " + FEET + " 3 6 " + (Y + 8) + " 3 stone");
		place(ctx, server, BEFORE, "iron_block");
		BlockScene.carry(ctx, server, 0, List.of("stick"));
		take(ctx, server, mcp, at(BEFORE), "before they dig").expectOnly(Paint.GRAY, "before they dig");
		var digging = mcp.send("break_block", at(BEFORE));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		ctx.waitTicks(2);
		TakenPicture picture = TakenPicture.await(ctx, mcp.send("take_picture", at(BEFORE)));
		if (digging.isDone()) throw new AssertionError("the picture should be taken while the player digs");
		picture.expectOnly(Paint.GRAY, "while they dig");
		String reply = mcp.await(ctx, "break_block", digging);
		if (!reply.startsWith("OK ")) throw new AssertionError("a picture should not disturb the digging: " + reply);
	}

	/** Takes a picture, during which the player keeps looking to the south, and after which the camera does so, too. */
	private static TakenPicture take(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, JsonObject args, String when) {
		CompletableFuture<HttpResponse<String>> call = mcp.send("take_picture", args);
		while (!call.isDone()) {
			ctx.waitTick();
			float here = ctx.computeOnClient(mc -> look(mc.player));
			float there = server.computeOnServer(s -> look(BlockScene.player(s)));
			if (here != 0 || there != 0) throw new AssertionError(when + ": the player should not turn, but has turned by " + here + ", on the server by " + there);
		}
		ctx.waitTick();
		if (ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().isDetached() || mc.gameRenderer.mainCamera().yRot() != 0))
			throw new AssertionError(when + ": the camera should look where the player does again");
		return TakenPicture.await(ctx, call);
	}

	/** How far they have turned from straight to the south. */
	private static float look(Player player) {
		return Math.abs(player.getYRot()) + Math.abs(player.getXRot());
	}

	private static JsonObject at(BlockPos middle) {
		return BlockScene.target(middle);
	}

	/** The floor right below the player. */
	private static JsonObject above(int up) {
		JsonObject args = at(new BlockPos(0, Y, 0));
		args.addProperty("up", up);
		return args;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("take_picture " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
