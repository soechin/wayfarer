package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodConstants;
import wayfarer.client.PauseControls;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * What the player sees in the world of what the AI does, in a place high in the air with nothing but stone and the sky: the way of a
 * {@code goto} and its goal, also behind a wall, and where they sprint, the blocks that {@code make_path} and {@code break_block} are going to dig, the one that
 * {@code place_block} has just placed, all by their colors on screenshots, and the outline of the mob that {@code attack} hits. All of it is
 * gone after the action. The see-through blocks are not checked.
 */
public class MarksGameTest implements FabricClientGameTest {
	/** Away from the floor of {@link BlockScene}. */
	private static final int ROW = 20;
	private static final int WIDE_ROW = -20;
	/** The middle of a floor with a wall across it. */
	private static final int WALL_ROW = 40;
	/** More than the 15 ticks for which the frame of a short action stays. */
	private static final int LINGERING = 20;
	/** So far that the frame around the goal is higher on the screen than anything of the line on the floor. */
	private static final int FAR = 45;
	/** Vanilla: {@code Direction.EAST.toYRot()}. */
	private static final float EAST = -90;

	/** Measured on screenshots, from 0 for gray to 1: up to 0.03 in the stone, and 0.31 in the sky. */
	private static final float GRAY_SATURATION = 0.1F;

	/**
	 * Colors as hues from 0 to 1, which stay the same where the gray floor shows through. Measured on screenshots: those of the way and the
	 * goal are from 0.449 to 0.459, and those around the blocks to dig from 0.074 to 0.079. Derived: that of the
	 * line where the player sprints is 0.239.
	 */
	private enum Hue {
		MINT(0.43F, 0.48F),
		LIME(0.22F, 0.26F),
		ORANGE(0.06F, 0.09F),
		VIOLET(0.71F, 0.76F);

		/** Design choice: gray has none. Measured: 0.3 to 0.7 in the marks, except where the line fades. */
		private static final float LEAST_SATURATION = 0.2F;
		/** Measured: up to 0.96 in the marks, but 0.33 in the crosshair, which is orange before the sky. */
		private static final float LEAST_BRIGHTNESS = 0.5F;

		private final float from;
		private final float to;

		Hue(float from, float to) {
			this.from = from;
			this.to = to;
		}

		boolean has(int rgb) {
			float[] color = Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
			return color[0] > from && color[0] < to && color[1] > LEAST_SATURATION && color[2] > LEAST_BRIGHTNESS;
		}
	}

	/**
	 * A part of the screen, in hundredths of its height from the top. From left to right it is always the middle, without the hand and what
	 * it holds. For a player who looks straight ahead, the horizon is at 50.
	 */
	private record Part(int top, int bottom) {
		/**
		 * Derived: a goal 45 blocks away begins 0.6 / 45 / (2 * tan 35°) of the height below the horizon, which is 1 hundredth, and the line on
		 * the floor ends there 1.6 / 45 / (2 * tan 35°) below it, which is 2.5.
		 */
		static final Part HORIZON = new Part(48, 52);
		/** Derived: the floor from 11 to 4 blocks away, as 1.6 / 11 / (2 * tan 35°) is 10 hundredths and 1.6 / 4 / (2 * tan 35°) is 29. */
		static final Part FLOOR = new Part(60, 80);
		/**
		 * Derived: the floor from 11 to 8 blocks away, as 1.6 / 11 / (2 * tan 35°) is 10 hundredths and 1.6 / 8 / (2 * tan 35°) is 14. That is
		 * behind a wall from 4 to 9 blocks away.
		 */
		static final Part BEHIND_THE_WALL = new Part(60, 64);
		/** Derived: the floor from 3.8 to 3.5 blocks away, as 1.6 / 3.8 / (2 * tan 35°) is 30 hundredths and 1.6 / 3.5 / (2 * tan 35°) is 33. */
		static final Part BEFORE_THE_PLAYER = new Part(80, 83);
		/** Above the hearts and the hotbar. */
		static final Part ALL = new Part(10, 80);
	}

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
			server.runCommand("weather clear");
			// The sky is orange in the morning, when a world begins.
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			BlockScene.build(ctx, server);
			server.runCommand("fill 0 " + Y + " " + ROW + " " + FAR + " " + Y + " " + ROW + " stone");
			showsTheWay(ctx, server, mcp);
			showsWhereThePlayerSprints(ctx, server, mcp);
			showsTheWayBehindAWall(ctx, server, mcp, false);
			showsTheWayBehindAWall(ctx, server, mcp, true);
			showsWhatIsToBeDug(ctx, server, mcp);
			showsTheBlockThatIsBrokenAndPlaced(ctx, server, mcp);
			outlinesTheMobInAFight(ctx, server, mcp);
		}
	}

	private static void showsTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, ROW);
		ctx.runOnClient(mc -> mc.player.setYRot(EAST));
		waitForStone(ctx, Part.FLOOR);
		expectNone(ctx, Hue.MINT, "before the walk");

		CompletableFuture<HttpResponse<String>> walk = mcp.send("goto", target(FAR, FEET, ROW));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		expectSome(ctx, Hue.MINT, Part.FLOOR, "the line on the floor during the walk");
		expectSome(ctx, Hue.MINT, Part.HORIZON, "the goal during the walk");

		ctx.getInput().pressKey(options -> options.keyToggleGui);
		ctx.waitTick();
		expectNone(ctx, Hue.MINT, "with the HUD hidden");
		ctx.getInput().pressKey(options -> options.keyToggleGui);
		ctx.waitTick();
		expectSome(ctx, Hue.MINT, Part.FLOOR, "the line with the HUD back");

		pause(ctx, mcp, "goto", walk);
		expectNone(ctx, Hue.MINT, "after the walk");
	}

	/**
	 * Nobody sprints along the edge of a hole, so the floor is wider here. As long as the way goes straight on, the player sprints to a place more than 4 blocks
	 * away, and is never about to sprint 8 blocks.
	 */
	private static void showsWhereThePlayerSprints(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill 0 " + Y + " " + (WIDE_ROW - 3) + " " + FAR + " " + Y + " " + (WIDE_ROW + 3) + " stone");
		teleport(ctx, server, 0, FEET, WIDE_ROW);
		ctx.runOnClient(mc -> mc.player.setYRot(EAST));
		waitForStone(ctx, Part.BEHIND_THE_WALL);
		CompletableFuture<HttpResponse<String>> walk = mcp.send("goto", target(FAR, FEET, WIDE_ROW));
		ctx.waitFor(mc -> mc.player.isSprinting() && mc.player.getX() > 1);
		expectSome(ctx, Hue.LIME, Part.BEFORE_THE_PLAYER, "the other color where the player sprints");
		expectSome(ctx, Hue.MINT, Part.BEHIND_THE_WALL, "the line farther on");
		expectNone(ctx, Hue.LIME, Part.BEHIND_THE_WALL, "where the player is not about to sprint yet");
		pause(ctx, mcp, "goto", walk);

		// In a peaceful world the player gets back to full food by themselves.
		server.runCommand("difficulty normal");
		GotoDriver.feed(ctx, server, FoodConstants.HEAL_LEVEL);
		teleport(ctx, server, 0, FEET, WIDE_ROW);
		CompletableFuture<HttpResponse<String>> hungry = mcp.send("goto", target(FAR, FEET, WIDE_ROW));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		expectSome(ctx, Hue.MINT, Part.BEFORE_THE_PLAYER, "the line before a player who has no food to sprint");
		expectNone(ctx, Hue.LIME, "while the player walks");
		pause(ctx, mcp, "goto", hungry);
		GotoDriver.feed(ctx, server, FoodConstants.MAX_FOOD);
		server.runCommand("difficulty peaceful");
	}

	/**
	 * The way leads around the right end of a wall, over a step there, and back behind the wall. Computed: from where the player looks, the line
	 * shows them its back after that step, which not every kind of shape has.
	 *
	 * @param improved whether the video setting for better transparency is on: vanilla then draws what can be seen through in another way, for
	 *                 which not every kind of shape is made either
	 */
	private static void showsTheWayBehindAWall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean improved) {
		boolean before = ctx.computeOnClient(mc -> mc.options.improvedTransparency().get());
		ctx.runOnClient(mc -> mc.options.improvedTransparency().set(improved));
		int left = WALL_ROW - 8;
		int right = WALL_ROW + 6;
		server.runCommand("fill 0 " + Y + " " + left + " 18 " + Y + " " + right + " stone");
		server.runCommand("fill 5 " + FEET + " " + left + " 9 " + (FEET + 3) + " " + (WALL_ROW + 1) + " stone");
		server.runCommand("fill 5 " + FEET + " " + (WALL_ROW + 2) + " 6 " + FEET + " " + right + " stone");
		teleport(ctx, server, 0, FEET, WALL_ROW);
		ctx.runOnClient(mc -> mc.player.setYRot(EAST));
		// The wall is higher than the eyes, and the floor is not.
		waitForStone(ctx, Part.HORIZON);

		CompletableFuture<HttpResponse<String>> walk = mcp.send("goto", target(15, FEET, WALL_ROW - 4));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		// The way around the wall turns the player to one side.
		ctx.runOnClient(mc -> mc.player.setYRot(EAST));
		expectSome(ctx, Hue.MINT, Part.BEHIND_THE_WALL, "the line behind the wall, with improved transparency " + improved + ",");

		pause(ctx, mcp, "goto", walk);
		ctx.runOnClient(mc -> mc.options.improvedTransparency().set(before));
	}

	/** Through a wall on the row, while the player still walks up to it. */
	private static void showsWhatIsToBeDug(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int wall = 8;
		server.runCommand("fill " + wall + " " + FEET + " " + ROW + " " + wall + " " + (FEET + 3) + " " + ROW + " stone");
		BlockScene.carry(ctx, server, 0, List.of("wooden_pickaxe"));
		teleport(ctx, server, 0, FEET, ROW);
		expectNone(ctx, Hue.ORANGE, "before the road");

		CompletableFuture<HttpResponse<String>> road = mcp.send("make_path", target(wall + 4, FEET, ROW));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		expectSome(ctx, Hue.ORANGE, Part.ALL, "the frame around the blocks to dig");

		pause(ctx, mcp, "make_path", road);
		expectNone(ctx, Hue.ORANGE, "after the road");
	}

	/** The frame stays for a moment, because a block is placed too fast to notice it. */
	private static void showsTheBlockThatIsBrokenAndPlaced(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockScene.place(ctx, server, BlockScene.FRONT, "stone");
		BlockScene.carry(ctx, server, 0, List.of("wooden_pickaxe", "cobblestone"));
		teleport(ctx, server, 0, FEET, 0);
		CompletableFuture<HttpResponse<String>> breaking = mcp.send("break_block", BlockScene.target(BlockScene.FRONT));
		ctx.waitFor(mc -> mc.gameMode.isDestroying());
		expectSome(ctx, Hue.ORANGE, Part.ALL, "the frame around the block to break");
		checkStart("OK", mcp.await(ctx, "break_block", breaking), "breaking");
		ctx.waitTicks(LINGERING);
		expectNone(ctx, Hue.ORANGE, "after the block is broken");
		expectNone(ctx, Hue.VIOLET, "before the block is placed");

		JsonObject block = BlockScene.target(BlockScene.FLOOR);
		block.addProperty("block", "cobblestone");
		CompletableFuture<HttpResponse<String>> placing = mcp.send("place_block", block);
		ctx.waitFor(mc -> !mc.level.getBlockState(BlockScene.FLOOR).isAir());
		expectSome(ctx, Hue.VIOLET, Part.ALL, "the frame around the block that is placed");
		checkStart("OK", mcp.await(ctx, "place_block", placing), "placing");
		ctx.waitTicks(LINGERING);
		expectNone(ctx, Hue.VIOLET, "after the block is placed");
		BlockScene.clear(ctx, server);
	}

	/** With a bare hand, so that it takes a while. */
	private static void outlinesTheMobInAFight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		MobScene.allowMonsters(server);
		BlockScene.carry(ctx, server, 0, List.of());
		teleport(ctx, server, 0, FEET, 0);
		MobScene.summon(ctx, server, "husk", BlockScene.FLOOR, "NoAI:1b");
		MobScene.summon(ctx, server, "cow", BlockScene.FLOOR.east(2), "NoAI:1b");
		expect("", ctx.computeOnClient(MarksGameTest::outlined), "before the fight");

		JsonObject husk = new JsonObject();
		husk.addProperty("entity", "husk");
		CompletableFuture<HttpResponse<String>> fight = mcp.send("attack", husk);
		ctx.waitFor(mc -> !outlined(mc).isEmpty());
		expect("husk", ctx.computeOnClient(MarksGameTest::outlined), "during the fight");

		pause(ctx, mcp, "attack", fight);
		expect("", ctx.computeOnClient(MarksGameTest::outlined), "after the fight");
		MobScene.removeMobs(ctx, server);
	}

	/** Pauses the AI, which ends the action, and resumes it. */
	private static void pause(ClientGameTestContext ctx, McpTestClient mcp, String tool, CompletableFuture<HttpResponse<String>> call) {
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED", mcp.await(ctx, tool, call), "paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/**
	 * Waits until the stone is on this part of the screen, where the sky was. The game gets the blocks ready for drawing over several frames, and
	 * before the sky the line has another hue.
	 */
	private static void waitForStone(ClientGameTestContext ctx, Part part) {
		for (int tick = 0; pixels(ctx, MarksGameTest::isGray, part) == 0; tick++) {
			if (tick == ClientGameTestContext.DEFAULT_TIMEOUT) throw new AssertionError("the stone should be on the screen");
			ctx.waitTick();
		}
	}

	private static boolean isGray(int rgb) {
		return Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null)[1] < GRAY_SATURATION;
	}

	private static void expectSome(ClientGameTestContext ctx, Hue hue, Part part, String what) {
		int pixels = pixels(ctx, hue::has, part);
		if (pixels == 0) throw new AssertionError(what + " should be on the screen");
	}

	private static void expectNone(ClientGameTestContext ctx, Hue hue, String when) {
		expectNone(ctx, hue, Part.ALL, when);
	}

	private static void expectNone(ClientGameTestContext ctx, Hue hue, Part part, String when) {
		expect(0, pixels(ctx, hue::has, part), when);
	}

	/** How many pixels of this part of the screen have the color now. */
	private static int pixels(ClientGameTestContext ctx, IntPredicate color, Part part) {
		BufferedImage screen;
		try {
			screen = ImageIO.read(ctx.takeScreenshot(TestScreenshotOptions.of("marks").disableCounterPrefix()).toFile());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		int pixels = 0;
		for (int y = screen.getHeight() * part.top() / 100; y < screen.getHeight() * part.bottom() / 100; y++) {
			for (int x = screen.getWidth() * 35 / 100; x < screen.getWidth() * 65 / 100; x++) {
				if (color.test(screen.getRGB(x, y))) pixels++;
			}
		}
		return pixels;
	}

	/** Which mobs around are drawn with an outline. */
	private static String outlined(Minecraft mc) {
		return mc.level.getEntitiesOfClass(Mob.class, mc.player.getBoundingBox().inflate(8)).stream()
			.filter(mob -> mc.getEntityRenderDispatcher().extractEntity(mob, 1).outlineColor != EntityRenderState.NO_OUTLINE)
			.map(mob -> mob.getType().toShortString()).collect(Collectors.joining(","));
	}

	private static void expect(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
