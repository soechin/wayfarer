package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.digAsUsual;
import static wayfarer.gametest.BuildScene.digAtOnce;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkEnd;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.BuildScene.flag;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.RockScene.fill;

/** What {@code build} does and says when it cannot place all blocks of a design, and how it goes on. */
public class BuildStopsGameTest implements FabricClientGameTest {
	private static final String WALL = "oak_planks at=-1..1,251..253,0";
	private static final String AT_WALL = "at=-1..1,251..253,0 dim=minecraft:overworld";
	/** High enough that the player has to stand on helper blocks. */
	private static final String COLUMN = "oak_planks at=0,251..256,0";
	private static final String AT_COLUMN = "at=0,251..256,0 dim=minecraft:overworld";

	/** Where the second floor of a wide design begins. Farther away than the chunks that the game keeps with the view distance of the tests, which is 5. */
	private static final int FAR = 160;

	/** A floor on top of a rock. */
	private static final String ON_ROCK = "oak_planks at=-4..4,256,-4..4";
	/** Whether the server lets players place blocks. */
	private static volatile boolean serverAllows = true;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		UseBlockCallback.EVENT.register((_, level, _, _) -> level.isClientSide() || serverAllows ? InteractionResult.PASS : InteractionResult.FAIL);
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			countsOnly(ctx, server, mcp);
			forgetsWhatHasBeenFinishedOtherwise(ctx, server, mcp);
			goesOnWithMoreBlocks(ctx, server, mcp);
			beginsAtTheBottom(ctx, server, mcp);
			leavesWhatIsInTheWay(ctx, server, mcp);
			waitsForAMob(ctx, server, mcp);
			leavesGapForAMob(ctx, server, mcp);
			waitsForAMobWhereAHelperBlockGoes(ctx, server, mcp);
			putsUpThePillarElsewhere(ctx, server, mcp);
			namesHelperBlocksWhenPaused(ctx, server, mcp);
			isNotFinishedWithHelperBlocks(ctx, server, mcp);
			getsDownOverThePillarAfterAPause(ctx, server, mcp);
			getsDownOverThePillarBesideALedge(ctx, server, mcp);
			comesDownWithTearDown(ctx, server, mcp);
			staysUpWhenTheTimeIsUp(ctx, server, mcp);
			getsDownOverAHighPillarInCreativeMode(ctx, server, mcp);
			takesAHighPillarAwayFromItsTop(ctx, server, mcp);
			goesOnUpAHighPillar(ctx, server, mcp);
			takesAwayTheRestOfAHighPillarLater(ctx, server, mcp);
			namesHelperBlocksWhenTheGameIsPaused(ctx, server, mcp);
			isBusyWhileItBuilds(ctx, server, mcp);
			tellsThatItIsClosedIn(ctx, server, mcp);
			leavesWhatWouldFall(ctx, server, mcp);
			leavesWhatWouldWake(ctx, server, mcp);
			tellsWhatWaterWashesAway(ctx, server, mcp);
			tellsWhatTheServerTakesBack(ctx, server, mcp);
			finishesWhatIsWiderThanTheView(ctx, server, mcp);
			refuses(ctx, server, mcp);
		}
		answersWhoLeavesTheWorld(ctx, mcp);
	}

	/** The game has no world any more when the reply says what was built, and goes on all the same. */
	private static void answersWhoLeavesTheWorld(ClientGameTestContext ctx, McpTestClient mcp) {
		CompletableFuture<HttpResponse<String>> building;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("difficulty peaceful");
			build(ctx, server, 0, -3);
			carry(ctx, server, 0, List.of("oak_planks 6", "dirt 8"));
			building = mcp.send("build", blocks(COLUMN));
			ctx.waitFor(mc -> mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.DIRT));
		}
		checkStart("ERR NOT_IN_WORLD | left the world while building at 0,251..256,0; so far built=2 left=4; helper_blocks that are still there: dirt at=",
			mcp.await(ctx, "build", building), "leaving the world in the middle");
	}

	/** Nothing is placed, but the design is remembered. */
	private static void countsOnly(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 5"));
		JsonObject count = blocks(WALL);
		count.addProperty("only_count", true);
		String counted = "OK blocks=9 left=9\nneeded\n- oak_planks n=9 left=9 carried=5\nmissing\n- oak_planks n=4";
		check(counted, mcp.call(ctx, "build", count), "only counting");
		expectRemembered(AT_WALL + " missing=oak_planks:4", mcp.call(ctx, "get_status"), "after counting");
		check(counted + "\ndesign\n- " + WALL, mcp.call(ctx, "build", flag("only_count")), "counting what is remembered");
		check("OK forgotten=true " + AT_WALL + "\ndesign\n- " + WALL, mcp.call(ctx, "build", flag("forget")), "forgetting");
		expectRemembered(null, mcp.call(ctx, "get_status"), "after forgetting");
		checkThere(server, "after counting");
	}

	/** From each end the other one is out of sight. What was never seen is told, and what the player has placed there counts as long as they do not see it gone. */
	private static void finishesWhatIsWiderThanTheView(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String wide = "oak_planks at=-1..1,251,0;" + (FAR - 1) + ".." + (FAR + 1) + ",251,0";
		String unseen = (FAR - 1) + ".." + (FAR + 1) + ",251,0 why=\"it is too far away for the game to know what is there\"";
		String hint = " hint=\"call goto toward it, at most 64 blocks with each call, until you are next to it, then call build again with the same arguments\"";
		build(ctx, server, 0, -3);
		// So that the server can change what is out of sight.
		server.runCommand("forceload add 0 0");
		server.runCommand("forceload add " + (FAR - 3) + " -3 " + (FAR + 3) + " 3");
		fill(server, new BlockPos(FAR - 3, Y, -3), new BlockPos(FAR + 3, Y, 3), "stone");
		carry(ctx, server, 0, List.of("oak_planks 7", "dirt 8"));
		String near = mcp.call(ctx, "build", blocks(wide));
		checkStart("OK built=3 left=3 pos=", near, "with the second floor out of sight");
		checkEnd(hint + "\nleft\n- oak_planks n=3 at=" + unseen, near, "with the second floor out of sight");
		checkStart("ERR INVALID_ARGUMENT | " + (FAR - 1) + ",251,0 is ", mcp.call(ctx, "build", blocks(wide)), "again from the same place");
		GotoDriver.teleport(ctx, server, FAR, FEET, -3);
		ctx.waitFor(mc -> !mc.level.getChunkSource().hasChunk(0, 0));
		checkFinished(3, mcp.call(ctx, "build", blocks(wide)), "with the first floor out of sight");
		expectRemembered(null, mcp.call(ctx, "get_status"), "after both ends");
		fill(server, new BlockPos(1, FEET, 0), new BlockPos(1, FEET, 0), "air");
		check("OK built=0 already_there=6", mcp.call(ctx, "build", blocks(wide)).split(" pos=")[0], "a block that was taken away out of sight");
		GotoDriver.teleport(ctx, server, 0, FEET, -3);
		checkFinished(1, mcp.call(ctx, "build", blocks(wide)), "back where it is missing");
		checkThere(server, "a design wider than the view", "oak_planks at=-1..1,251,0");
		server.runCommand("forceload remove all");
	}

	/** Such as with {@code place_block}. As long as a block is missing, the one before stays. */
	private static void forgetsWhatHasBeenFinishedOtherwise(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of());
		JsonObject wall = blocks(WALL);
		wall.addProperty("only_count", true);
		mcp.call(ctx, "build", wall);
		JsonObject other = blocks("oak_planks at=-5,251..252,0");
		other.addProperty("only_count", true);
		fill(server, new BlockPos(-1, FEET, 0), new BlockPos(1, FEET + 1, 0), "oak_planks");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 1, 0)).is(Blocks.OAK_PLANKS));
		checkEnd("; to remember this one instead, call build with only forget=true, and then with these blocks and only_count=true\"",
			mcp.call(ctx, "build", other), "counting another one while the first lacks a layer");
		fill(server, new BlockPos(-1, FEET + 2, 0), new BlockPos(1, FEET + 2, 0), "oak_planks");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET + 2, 0)).is(Blocks.OAK_PLANKS));
		mcp.call(ctx, "build", other);
		expectRemembered("at=-5,251..252,0 dim=minecraft:overworld missing=oak_planks:2", mcp.call(ctx, "get_status"), "after the first was finished");
		mcp.call(ctx, "build", flag("forget"));
	}

	private static void goesOnWithMoreBlocks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 5"));
		checkStart("OK built=5 left=4 stopped=no_blocks ", mcp.call(ctx, "build", blocks(WALL)), "with too few blocks");
		boolean fromTheBottom = server.computeOnServer(s -> BlockPos.betweenClosedStream(-1, FEET, 0, 1, FEET, 0)
			.allMatch(pos -> s.overworld().getBlockState(pos).is(Blocks.OAK_PLANKS)));
		if (!fromTheBottom) throw new AssertionError("with too few blocks, none should be missing in the lowest layer");
		expectRemembered(AT_WALL + " missing=oak_planks:4", mcp.call(ctx, "get_status"), "after the first part");
		checkStart("ERR NOT_BUILT | no block was placed, and 4 are left: you carry none of the blocks that are still to be placed; missing: oak_planks n=4; ",
			mcp.call(ctx, "build", new JsonObject()), "with no blocks at all");
		carry(ctx, server, 0, List.of("oak_planks 4"));
		expectRemembered(AT_WALL, mcp.call(ctx, "get_status"), "with enough for the rest");
		checkFinished(4, mcp.call(ctx, "build", new JsonObject()), "the rest of a wall");
		checkThere(server, "a wall in two parts", WALL);
		expectRemembered(null, mcp.call(ctx, "get_status"), "after the second part");
		checkStart("OK built=0 already_there=9 ", mcp.call(ctx, "build", blocks(WALL)), "a wall that is there");
	}

	/** Of columns so far apart that the player cannot place all from one place, nor walk over them from one to the next. */
	private static void beginsAtTheBottom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 5"));
		String reply = mcp.call(ctx, "build", blocks("oak_planks at=-10,251..252,0;-5,251..252,0;0,251..252,0;5,251..252,0;10,251..252,0"));
		checkStart("OK built=5 left=5 stopped=no_blocks ", reply, "columns with too few blocks");
		checkThere(server, "columns with too few blocks", "oak_planks at=-10,251,0;-5,251,0;0,251,0;5,251,0;10,251,0");
		mcp.call(ctx, "build", flag("forget"));
	}

	private static void leavesWhatIsInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9"));
		fill(server, new BlockPos(1, FEET, 0), new BlockPos(1, FEET, 0), "stone");
		String reply = mcp.call(ctx, "build", blocks(WALL));
		checkStart("OK built=8 left=1 pos=", reply, "a wall with a stone in the way");
		checkEnd("\nleft\n- oak_planks at=1,251,0 why=\"stone is there, and build does not dig that\"", reply, "a wall with a stone in the way");
		checkThere(server, "a wall with a stone in the way", WALL, "stone at=1,251,0");
		check("OK forgotten=true " + AT_WALL + "\ndesign\n- " + WALL, mcp.call(ctx, "build", flag("forget")), "forgetting");
	}

	/** It goes away while the rest is built. */
	private static void waitsForAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9"));
		BlockPos place = new BlockPos(1, FEET, 0);
		summonVillager(ctx, server, place);
		var building = mcp.send("build", blocks(WALL));
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(-1, FEET + 2, 0)).is(Blocks.OAK_PLANKS));
		removeVillager(ctx, server, place);
		checkFinished(9, mcp.await(ctx, "build", building), "a wall where a mob was in the way");
		checkThere(server, "a wall where a mob was in the way", WALL);
	}

	/** It is as high as two blocks. */
	private static void leavesGapForAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9"));
		BlockPos place = new BlockPos(1, FEET, 0);
		summonVillager(ctx, server, place);
		String reply = mcp.call(ctx, "build", blocks(WALL));
		checkStart("OK built=7 left=2 pos=", reply, "a mob that stays in the way");
		checkEnd("\nleft\n- oak_planks n=2 at=1,251..252,0 why=\"something is in the way of oak_planks, such as a mob\"", reply, "a mob that stays in the way");
		removeVillager(ctx, server, place);
		checkFinished(2, mcp.call(ctx, "build", new JsonObject()), "the gap where a mob was");
		checkThere(server, "the gap where a mob was", WALL);
	}

	/** They stand on one block of dirt, and with the other there is no way to connect the two but right where the chicken is. */
	private static void waitsForAMobWhereAHelperBlockGoes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("cobblestone 2", "dirt 2"));
		BlockPos between = new BlockPos(0, FEET + 1, 0);
		server.runCommand("summon chicken 0.5 " + between.getY() + " 0.5 {NoAI:1b}");
		ctx.waitFor(mc -> !mc.level.getEntities(mc.player, new AABB(between)).isEmpty());
		String two = "cobblestone at=0,251,0;0,253,0";
		var building = mcp.send("build", blocks(two));
		ctx.waitFor(mc -> mc.level.getBlockState(between.below()).is(Blocks.COBBLESTONE));
		// Far longer than it takes to look there three times, and shorter than the player waits.
		ctx.waitTicks(60);
		server.runCommand("tp @e[type=chicken] 0.5 -200 0.5");
		checkFinished(2, mcp.await(ctx, "build", building), "a helper block where a mob was in the way");
		checkThere(server, "a helper block where a mob was in the way", two);
	}

	/** An armor stand never goes away from where the pillar would stand, and the player goes up beside it. */
	private static void putsUpThePillarElsewhere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -5);
		digAtOnce(ctx, server);
		String rock = "stone at=-1..1,251..255,-1..1", floor = "oak_planks at=-1..1,256,-1..1";
		BuildScene.fill(ctx, server, new BlockPos(-1, FEET, -1), new BlockPos(1, 255, 1), "stone");
		carry(ctx, server, 0, List.of("oak_planks 9", "dirt 12"));
		BlockPos foot = new BlockPos(0, FEET, -2);
		server.runCommand("summon armor_stand 0.5 " + FEET + " -1.5");
		ctx.waitFor(mc -> !mc.level.getEntities(mc.player, new AABB(foot)).isEmpty());
		checkFinished(9, mcp.call(ctx, "build", blocks(floor)), "a floor on a rock with an armor stand beside it");
		checkThere(server, "a floor on a rock with an armor stand beside it", rock, floor);
		server.runCommand("kill @e[type=armor_stand]");
		digAsUsual(ctx, server);
	}

	private static void namesHelperBlocksWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 6", "dirt 8"));
		var building = mcp.send("build", blocks(COLUMN));
		ctx.waitFor(mc -> mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.DIRT));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "build", building);
		String helper = "dirt at=" + text(ctx.computeOnClient(mc -> mc.player.blockPosition().below()));
		checkStart("ERR PAUSED | the user paused you while building at 0,251..256,0; so far built=2 left=4; helper_blocks that are still there: " + helper + " | hint=",
			paused, "pausing in the middle");
		checkKeyboard(ctx, "after pausing");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkThere(server, "after pausing", "oak_planks at=0,251..252,0", helper);
		expectRemembered(AT_COLUMN, mcp.call(ctx, "get_status"), "after pausing");
		checkFinished(4, mcp.call(ctx, "build", new JsonObject()), "after a pause");
		checkThere(server, "after a pause", COLUMN);
	}

	/** The last block is there, and the pillar has still to go. The next call takes it away. When somebody else does that, there is nothing left to go on with. */
	private static void isNotFinishedWithHelperBlocks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pauseOnThePillar(ctx, server, mcp);
		check("OK built=0 already_there=6", mcp.call(ctx, "build", new JsonObject()).split(" pos=")[0], "with only helper blocks left");
		checkThere(server, "with only helper blocks left", COLUMN);
		expectRemembered(null, mcp.call(ctx, "get_status"), "without helper blocks");
		pauseOnThePillar(ctx, server, mcp);
		server.runCommand("fill -6 " + FEET + " -6 6 260 6 air replace dirt");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-6, FEET, -6, 6, 260, 6).noneMatch(pos -> mc.level.getBlockState(pos).is(Blocks.DIRT)) && mc.player.onGround());
		JsonObject other = blocks("oak_planks at=-5,251..252,0");
		other.addProperty("only_count", true);
		mcp.call(ctx, "build", other);
		expectRemembered("at=-5,251..252,0 dim=minecraft:overworld missing=oak_planks:2", mcp.call(ctx, "get_status"), "after somebody else took the helper blocks away");
		mcp.call(ctx, "build", flag("forget"));
	}

	private static void pauseOnThePillar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 6", "dirt 8"));
		var building = mcp.send("build", blocks(COLUMN));
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET + 5, 0)).is(Blocks.OAK_PLANKS));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | the user paused you while building at 0,251..256,0; so far built=6 left=0; helper_blocks that are still there: dirt ",
			mcp.await(ctx, "build", building), "pausing on the pillar when the last block is there");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		expectRemembered(AT_COLUMN, mcp.call(ctx, "get_status"), "with only helper blocks left");
	}

	/** They are stopped on a rock, onto which they have got over a pillar as high as it. The next call leaves that until they have come down over it. */
	private static void getsDownOverThePillarAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pauseOnARock(ctx, server, mcp);
		finishOnARock(ctx, server, mcp, "after a pause on a rock");
	}

	/** They want to do something else first. Whoever took the pillar away from beside it would be left up there, or in creative mode get at its lowest blocks only. */
	private static void comesDownWithTearDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
			String pillar = pauseOnARock(ctx, server, mcp);
			gameMode(ctx, server, mode);
			comesDown(ctx, mcp, pillar, "after a pause in " + mode + " mode");
			gameMode(ctx, server, GameType.SURVIVAL);
			digAsUsual(ctx, server);
			mcp.call(ctx, "build", flag("forget"));
		}
	}

	private static void comesDown(ClientGameTestContext ctx, McpTestClient mcp, String pillar, String when) {
		String reply = mcp.call(ctx, "tear_down", blocks(pillar));
		checkStart("OK broke=" + pillar.split("n=| at=")[1] + " pos=", reply, when + " on the way down");
		if (!reply.contains(" still_remembered=true ")) throw new AssertionError(when + ": the building should still be remembered, but the reply was <" + reply + ">");
		float health = ctx.computeOnClient(mc -> mc.player.getHealth());
		int y = ctx.computeOnClient(mc -> mc.player.getBlockY());
		if (health < 20 || y != FEET) throw new AssertionError(when + " the player should have come down unhurt, but is at y " + y + " with " + health);
	}

	/** Two floors on a wide rock take longer than one call. The pillar stays for the next one, and whoever wants to do something else first comes down over it. */
	private static void staysUpWhenTheTimeIsUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -12);
		String rock = "stone at=-9..9,251..255,-9..9", floors = "oak_planks at=-9..9,256..257,-9..9";
		BuildScene.fill(ctx, server, new BlockPos(-9, FEET, -9), new BlockPos(9, 255, 9), "stone");
		carry(ctx, server, 0, Stream.concat(Stream.generate(() -> "oak_planks 64").limit(12), Stream.of("dirt 12")).toList());
		String reply = mcp.call(ctx, "build", blocks(floors));
		Matcher pillar = Pattern.compile("(?s)OK built=\\d+ left=\\d+ stopped=time_up pos=\\S+ hint=\"call build again with the same arguments; to come down before that, call tear_down with"
			+ " the helper_blocks of this reply as blocks\"\nleft\n- oak_planks [^\n]*\nhelper_blocks\n- (dirt n=\\d+ at=\\S+)").matcher(reply);
		if (!pillar.matches()) throw new AssertionError("when the time is up: expected that the pillar stays, but was <" + reply + ">");
		if (ctx.computeOnClient(mc -> mc.player.getBlockY()) <= 255) throw new AssertionError("when the time is up: the player should still be on the rock");
		comesDown(ctx, mcp, pillar.group(1), "when the time is up");
		checkStart("OK built=", mcp.call(ctx, "build", new JsonObject()), "after coming down");
		checkThere(server, "after coming down", rock, floors);
	}

	/** Meanwhile there is a ledge from which one jumps down, but not up again. Whoever takes away the top of the pillar for that would leave it out of reach. */
	private static void getsDownOverThePillarBesideALedge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pauseOnARock(ctx, server, mcp);
		String ledge = "stone at=5,251..253,0";
		BuildScene.fill(ctx, server, new BlockPos(5, FEET, 0), new BlockPos(5, 253, 0), "stone");
		finishOnARock(ctx, server, mcp, "beside a ledge", ledge);
	}

	/** No fall hurts them there, but whoever jumped down would get at the lowest blocks of the pillar only. They may not use commands, so they build by hand. */
	private static void getsDownOverAHighPillarInCreativeMode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -7);
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		BuildScene.fill(ctx, server, new BlockPos(-4, FEET, -4), new BlockPos(4, 259, 4), "stone");
		String layer = "oak_planks at=-4..4,260,-4..4";
		var building = mcp.send("build", blocks(layer));
		ctx.waitFor(mc -> mc.player.onGround() && !mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.COBBLESTONE) && mc.player.getY() > 259, 1200);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "build", building);
		checkStart("ERR PAUSED | ", paused, "pausing on a high rock");
		if (!paused.contains(" n=9 at=")) throw new AssertionError("pausing on a high rock: a pillar of 9 blocks should be there: " + paused);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkStart("OK built=", mcp.call(ctx, "build", new JsonObject()), "down from a high rock");
		checkThere(server, "down from a high rock", "stone at=-4..4,251..259,-4..4", layer);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/**
	 * Meanwhile there are steps up to the rock, so that they get down without the pillar. From the floor the top of it is out of reach, and whoever took away its
	 * lower blocks first would leave the others up in the air.
	 */
	private static void takesAHighPillarAwayFromItsTop(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -7);
		digAtOnce(ctx, server);
		BuildScene.fill(ctx, server, new BlockPos(-4, FEET, -4), new BlockPos(4, 259, 4), "stone");
		String layer = "oak_planks at=-4..4,260,-4..4";
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 17", "dirt 16"));
		var building = mcp.send("build", blocks(layer));
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() > 259 && !mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.DIRT), 1200);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "build", building);
		Matcher pillar = Pattern.compile("dirt n=9 at=(-?\\d+),251\\.\\.259,(-?\\d+)").matcher(paused);
		if (!pillar.find()) throw new AssertionError("pausing on a rock with steps: a pillar of 9 blocks should be there: " + paused);
		BlockPos foot = new BlockPos(Integer.parseInt(pillar.group(1)), FEET, Integer.parseInt(pillar.group(2)));
		String steps = String.join("\n", IntStream.rangeClosed(5, 12).mapToObj(x -> "stone at=" + -x + ",251.." + (263 - x) + ",0").toList());
		for (int x = 5; x <= 12; x++) BuildScene.fill(ctx, server, new BlockPos(-x, FEET, 0), new BlockPos(-x, 263 - x, 0), "stone");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		var goingOn = mcp.send("build", new JsonObject());
		while (!goingOn.isDone()) {
			ctx.waitTick();
			String column = server.computeOnServer(s -> IntStream.range(0, 9).mapToObj(up -> s.overworld().getBlockState(foot.above(up)).is(Blocks.DIRT) ? "x" : "-").collect(Collectors.joining()));
			if (column.contains("-x")) throw new AssertionError("down from a rock with steps: a part of the pillar is up in the air: " + column);
		}
		checkStart("OK built=", mcp.await(ctx, "build", goingOn), "down from a rock with steps");
		checkThere(server, "down from a rock with steps", "stone at=-4..4,251..259,-4..4", steps, layer);
		digAsUsual(ctx, server);
	}

	/** They are stopped on the way up a pillar. Whoever took it away first would put up the same one again. */
	private static void goesOnUpAHighPillar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -7);
		BuildScene.fill(ctx, server, new BlockPos(0, FEET, 0), new BlockPos(0, 269, 0), "stone");
		goesOnUp(ctx, server, mcp, "beside the top of a post", "stone at=0,251..269,0", "oak_stairs[facing=south] at=1..2,269,0", new BlockPos(1, 269, 0));
		// Over the pillar they get onto the edge of the roof, which is no part of the design. It is too far away from the row to place anything from the pillar.
		build(ctx, server, 0, 12);
		BuildScene.fill(ctx, server, new BlockPos(-12, FEET, -1), new BlockPos(12, 263, -1), "stone");
		BuildScene.fill(ctx, server, new BlockPos(-12, 259, 0), new BlockPos(12, 259, 1), "stone");
		BuildScene.fill(ctx, server, new BlockPos(-12, 258, 1), new BlockPos(12, 258, 8), "stone");
		goesOnUp(ctx, server, mcp, "above the edge of a roof", "stone at=-12..12,251..263,-1;-12..12,259,0..1;-12..12,258,1..8", "oak_planks at=-6..6,260,0",
			new BlockPos(0, 260, 0));
	}

	/** @param one a place of the design, for which the player has to get up there */
	private static void goesOnUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String when, String there, String design, BlockPos one) {
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		var building = mcp.send("build", blocks(design));
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() >= 255, 1200);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | ", mcp.await(ctx, "build", building), "pausing on the way up " + when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		var goingOn = mcp.send("build", new JsonObject());
		double[] lowest = {Double.MAX_VALUE};
		ctx.waitFor(mc -> {
			lowest[0] = Math.min(lowest[0], mc.player.getY());
			return !mc.level.isEmptyBlock(one);
		}, 1200);
		if (lowest[0] < 255) throw new AssertionError(when + ": the player should go on up, but went down to " + lowest[0]);
		checkStart("OK built=", mcp.await(ctx, "build", goingOn), when);
		checkThere(server, when, there, design);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** From the ground they get at its lowest blocks only. The door on the post takes another pillar beside it, from which the others are in reach. */
	private static void takesAwayTheRestOfAHighPillarLater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -7);
		gameMode(ctx, server, GameType.CREATIVE);
		BuildCommandsGameTest.allowCommands(ctx, server, false);
		String post = "oak_planks at=0,251..265,0\noak_door[facing=north] at=0,266,0";
		var building = mcp.send("build", blocks(post));
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(0, 265, 0)), 1200);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | ", mcp.await(ctx, "build", building), "pausing beside a high post");
		GotoDriver.teleport(ctx, server, 0, FEET, -7);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		checkStart("OK built=", mcp.call(ctx, "build", new JsonObject()), "a door on a high post");
		checkThere(server, "a door on a high post", post);
		gameMode(ctx, server, GameType.SURVIVAL);
	}

	/** Answers the line that names the pillar over which they have got there. */
	private static String pauseOnARock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -7);
		digAtOnce(ctx, server);
		BuildScene.fill(ctx, server, new BlockPos(-4, FEET, -4), new BlockPos(4, 255, 4), "stone");
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 17", "dirt 12"));
		var building = mcp.send("build", blocks(ON_ROCK));
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() > 255 && !mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.DIRT), 1200);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String paused = mcp.await(ctx, "build", building);
		checkStart("ERR PAUSED | the user paused you while building at -4..4,256,-4..4; so far built=", paused, "pausing on a rock");
		Matcher pillar = Pattern.compile("; helper_blocks that are still there: (dirt n=5 at=\\S+)").matcher(paused);
		if (!pillar.find()) throw new AssertionError("pausing on a rock: a pillar of 5 blocks should be there: " + paused);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		return pillar.group(1);
	}

	/** @param others what else is there */
	private static void finishOnARock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String when, String... others) {
		checkStart("OK built=", mcp.call(ctx, "build", new JsonObject()), when);
		checkThere(server, when, Stream.concat(Stream.of("stone at=-4..4,251..255,-4..4", ON_ROCK), Stream.of(others)).toArray(String[]::new));
		float health = ctx.computeOnClient(mc -> mc.player.getHealth());
		int y = ctx.computeOnClient(mc -> mc.player.getBlockY());
		if (health < 20 || y != FEET) throw new AssertionError(when + " the player should be back on the floor unhurt, but is at y " + y + " with " + health);
		digAsUsual(ctx, server);
	}

	/** The player opens the menu and stays there for longer than a call waits. */
	private static void namesHelperBlocksWhenTheGameIsPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 6", "dirt 8"));
		// Far more than the player needs to get up there, and to the end.
		McpTestClient.giveUpAfter(3_000L);
		var building = mcp.send("build", blocks(COLUMN));
		ctx.waitFor(mc -> mc.level.getBlockState(mc.player.blockPosition().below()).is(Blocks.DIRT));
		ctx.setScreen(() -> new PauseScreen(true));
		String stopped = mcp.await(ctx, "build", building);
		McpTestClient.giveUpAfter(null);
		ctx.setScreen(() -> null);
		String helper = "dirt at=" + text(ctx.computeOnClient(mc -> mc.player.blockPosition().below()));
		checkStart("ERR TIMEOUT | the game stopped running while building; the call was cancelled while building at 0,251..256,0; so far built=2 left=4;"
			+ " helper_blocks that are still there: " + helper + " | hint=", stopped, "in the menu");
		checkKeyboard(ctx, "after the menu");
		expectRemembered(AT_COLUMN, mcp.call(ctx, "get_status"), "after the menu");
		checkFinished(4, mcp.call(ctx, "build", new JsonObject()), "after the menu");
		checkThere(server, "after the menu", COLUMN);
	}

	/** Otherwise the call that builds would remember at its end what another one has forgotten. */
	private static void isBusyWhileItBuilds(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9"));
		var building = mcp.send("build", blocks(WALL));
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(-1, FEET, 0)).is(Blocks.OAK_PLANKS));
		for (JsonObject other : List.of(flag("forget"), flag("only_count"), blocks(COLUMN))) {
			check("ERR BUSY | already building | hint=call it again when the other call has answered", mcp.call(ctx, "build", other), "another call meanwhile");
		}
		checkFinished(9, mcp.await(ctx, "build", building), "a wall with other calls meanwhile");
		checkThere(server, "a wall with other calls meanwhile", WALL);
	}

	/** A room without a door that covers the whole island. */
	private static void tellsThatItIsClosedIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, 0);
		int side = BuildScene.SIDE;
		fill(server, new BlockPos(-side, Y, -side), new BlockPos(side, Y, -3), "water");
		fill(server, new BlockPos(-side, Y, 3), new BlockPos(side, Y, side), "water");
		fill(server, new BlockPos(-side, Y, -2), new BlockPos(-3, Y, 2), "water");
		fill(server, new BlockPos(3, Y, -2), new BlockPos(side, Y, 2), "water");
		digAtOnce(ctx, server);
		carry(ctx, server, 0, List.of("oak_planks 64", "oak_planks 9", "dirt 8"));
		String shelter = "oak_planks at=-2..2,251..254,-2..2\nopen at=-1..1,251..253,-1..1";
		String reply = mcp.call(ctx, "build", blocks(shelter));
		checkStart("OK built=73 pos=", reply, "a shelter on an island");
		checkEnd(" closed_in=true hint=\"to get out, open a fence gate or trapdoor of the building with switch_block, or take a block of it away with break_block\"", reply,
			"a shelter on an island");
		checkThere(server, "a shelter on an island", "water at=-12..12,250,-12..12\nstone at=-2..2,250,-2..2", shelter);
		digAsUsual(ctx, server);
	}

	private static void leavesWhatWouldFall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("sand 2", "oak_planks 1"));
		String reply = mcp.call(ctx, "build", blocks("sand at=0,251,0;1,252,0\noak_planks at=0,252,0"));
		checkStart("OK built=2 left=1 pos=", reply, "sand in the air");
		checkEnd("\nleft\n- sand at=1,252,0 why=\"sand would fall from there, because nothing is below it\"", reply, "sand in the air");
		checkThere(server, "sand in the air", "sand at=0,251,0\noak_planks at=0,252,0");
		mcp.call(ctx, "build", flag("forget"));
	}

	/** Four blocks of iron and a carved pumpkin on top become a golem as soon as the last of them is there. */
	private static void leavesWhatWouldWake(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("iron_block 4", "carved_pumpkin 1", "dirt 8"));
		String iron = "iron_block at=-1..1,252,0;0,251,0";
		String reply = mcp.call(ctx, "build", blocks(iron + "\ncarved_pumpkin[facing=north] at=0,253,0"));
		checkStart("OK built=4 left=1 pos=", reply, "a statue of a golem");
		checkEnd("\nleft\n- carved_pumpkin[facing=north] at=0,253,0 why=\"with carved_pumpkin[facing=north] there, these blocks would become a golem, which is a mob\"", reply,
			"a statue of a golem");
		checkThere(server, "a statue of a golem", iron);
		mcp.call(ctx, "build", flag("forget"));
	}

	/** The server takes each torch, but a moment later it is gone. */
	private static void tellsWhatWaterWashesAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		fill(server, new BlockPos(-1, Y, -1), new BlockPos(1, Y, 1), "water");
		carry(ctx, server, 0, List.of("torch 9", "oak_planks 3"));
		String wall = "oak_planks at=-1..1,251,3";
		String reply = mcp.call(ctx, "build", blocks(wall + "\ntorch at=0,250,0"));
		checkStart("OK built=3 left=1 pos=", reply, "a torch in a pool");
		checkEnd("\nleft\n- torch at=0,250,0 why=\"torch was placed there and was gone again soon after, because what flows there washes it away\"", reply, "a torch in a pool");
		int left = ctx.computeOnClient(mc -> mc.player.getInventory().countItem(Items.TORCH));
		if (left < 6) throw new AssertionError("a torch in a pool: it should be tried three times at most, but " + (9 - left) + " are gone");
		checkThere(server, "a torch in a pool", wall, "water at=-1..1,250,-1..1");
		mcp.call(ctx, "build", flag("forget"));
	}

	/** As in a place that a server protects. */
	private static void tellsWhatTheServerTakesBack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9"));
		serverAllows = false;
		String reply = mcp.call(ctx, "build", blocks(WALL));
		serverAllows = true;
		checkStart("ERR NOT_BUILT | no block was placed, and 9 are left: the server took oak_planks at -1,251,0 back; it may not allow placing blocks here; you are at ", reply, "in a protected place");
		checkThere(server, "in a protected place");
		mcp.call(ctx, "build", flag("forget"));
	}

	private static void refuses(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 9", "oak_stairs", "torch", "oak_door", "red_bed"));
		checkStart("ERR INVALID_ARGUMENT | the design does not say which way these are to stand: oak_door[facing=], red_bed[facing=], oak_stairs[facing=], oak_trapdoor[facing=],"
			+ " chest[facing=], repeater[facing=], oak_sign[rotation=] | hint=write that in brackets behind each id, such as oak_door[facing=east]. facing= of oak_door is the way one looks who walks in from"
			+ " outside: north, south, west, east; a line of inspect_area without it means north. ", mcp.call(ctx, "build",
			blocks("oak_planks at=0,251,0 oak_door at=2,251,0 red_bed at=4,251,0 oak_stairs[half=top] at=0,253,0 oak_stairs[facing=east] at=0,254,0 oak_slab at=0,255,0"
				+ " oak_log at=0,256,0 oak_trapdoor at=0,257,0 chest at=0,258,0 repeater at=0,259,0 oak_sign at=0,260,0 oak_sign[facing=east] at=1,260,0"
				+ " torch at=0,261,0 ladder at=0,262,0 lantern at=0,263,0 stone_button at=0,264,0 white_carpet at=0,265,0 poppy at=0,266,0")), "blocks without a direction");
		check("ERR INVALID_ARGUMENT | oak_stairs has no facing=up; facing can be north, south, west, east", mcp.call(ctx, "build",
			blocks("oak_stairs[facing=up] at=0,251,0")), "a direction that there is not");
		checkStart("ERR INVALID_ARGUMENT | there is no block oak_plank | ", mcp.call(ctx, "build", blocks("oak_plank at=0,251,0")), "an unknown block");
		checkStart("ERR INVALID_ARGUMENT | no item places water | ", mcp.call(ctx, "build", blocks("water at=0,251,0")), "what no item places");
		check("ERR INVALID_ARGUMENT | no item places water_cauldron, only cauldron | hint=write cauldron instead of water_cauldron", mcp.call(ctx, "build",
			blocks("cauldron at=1,251,0\nwater_cauldron at=0,251,0")), "what is made of a placed block");
		checkStart("ERR INVALID_ARGUMENT | water_bucket is an item and no block | ", mcp.call(ctx, "build", blocks("water_bucket at=0,251,0")), "an item that is used");
		refusesWhatIsOutsideTheWorld(ctx, mcp);
		checkStart("ERR INVALID_ARGUMENT | no unfinished building is remembered in this world | ", mcp.call(ctx, "build", new JsonObject()), "nothing to go on with");
		checkThere(server, "after refusals");
		// An island of its own.
		fill(server, new BlockPos(40, Y, 0), new BlockPos(40, Y, 0), "stone");
		checkStart("ERR NOT_BUILT | no block was placed, and 1 is left: no open way leads to a place from which you see and reach it; ",
			mcp.call(ctx, "build", blocks("oak_planks at=40,251,0")), "a place without a way to it");
	}

	/** Also when the AI only counts, because the design would be remembered then. */
	private static void refusesWhatIsOutsideTheWorld(ClientGameTestContext ctx, McpTestClient mcp) {
		int highest = ctx.computeOnClient(mc -> mc.level.getMaxY());
		int lowest = ctx.computeOnClient(mc -> mc.level.getMinY());
		for (String outside : List.of("oak_planks at=0,251.." + (highest + 1) + ",0", "oak_planks at=0," + (lowest - 1) + ",0", "oak_door[facing=north] at=0," + highest + ",0")) {
			for (boolean count : new boolean[] {false, true}) {
				JsonObject design = blocks(outside);
				design.addProperty("only_count", count);
				check("ERR INVALID_ARGUMENT | the design reaches outside the world", mcp.call(ctx, "build", design), outside + ", only_count=" + count);
			}
		}
	}

	/**
	 * What {@code get_status} says of the unfinished building.
	 *
	 * @param building null when there should be none
	 */
	private static void expectRemembered(String building, String status, String when) {
		String second = status.lines().skip(1).findFirst().orElse("");
		check(building == null ? "" : "unfinished_build " + building, second.startsWith("unfinished_build") ? second : "", when);
	}
}
