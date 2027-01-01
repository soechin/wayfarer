package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BuildScene.blocks;
import static wayfarer.gametest.BuildScene.build;
import static wayfarer.gametest.BuildScene.checkFinished;
import static wayfarer.gametest.BuildScene.checkThere;
import static wayfarer.gametest.GotoDriver.check;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.GotoDriver.checkStart;

/** {@code build} for a player in creative mode who may use commands: it builds with these, and only then. */
public class BuildCommandsGameTest implements FabricClientGameTest {
	/** Nobody could place that one by hand: nothing is beside it, nor near it. */
	private static final String FLOATING = "stone at=-1..1,262,3..5";
	private static final String COLUMN = "oak_planks at=0,251..256,0";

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
			server.runCommand("difficulty peaceful");
			onlyInCreativeModeWithPermission(ctx, server, mcp);
			furnishes(ctx, server, mcp);
			leavesWhatIsThere(ctx, server, mcp);
			setsWhatIsThere(ctx, server, mcp);
			waitsForAMob(ctx, server, mcp);
			wakesNoGolem(ctx, server, mcp);
			bringsThePlayerOut(ctx, server, mcp);
			takesHelperBlocksAway(ctx, server, mcp);
			goesFarAway(ctx, server, mcp);
		}
	}

	/** Whether the player may use commands, as the server says it to them. */
	static void allowCommands(ClientGameTestContext ctx, TestServerContext server, boolean allowed) {
		server.runOnServer(s -> {
			s.getWorldData().setAllowCommands(allowed);
			s.getPlayerList().sendPlayerPermissionLevel(BlockScene.player(s));
		});
		ctx.waitFor(mc -> mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) == allowed);
	}

	private static void begin(ClientGameTestContext ctx, TestServerContext server, int z) {
		build(ctx, server, 0, z);
		carry(ctx, server, 0, List.of());
		gameMode(ctx, server, GameType.CREATIVE);
		allowCommands(ctx, server, true);
	}

	private static void onlyInCreativeModeWithPermission(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, -6);
		allowCommands(ctx, server, false);
		String byHand = "ERR NOT_BUILT | no block was placed, and 9 are left: nothing is next to it to place it against";
		checkStart(byHand, mcp.call(ctx, "build", blocks(FLOATING)), "in creative mode without permission");
		allowCommands(ctx, server, true);
		gameMode(ctx, server, GameType.SURVIVAL);
		carry(ctx, server, 0, List.of("stone 9", "dirt 30"));
		checkStart(byHand, mcp.call(ctx, "build", blocks(FLOATING)), "in survival mode with permission");
		checkThere(server, "without commands");
		gameMode(ctx, server, GameType.CREATIVE);
		List<String> said = new CopyOnWriteArrayList<>();
		ClientReceiveMessageEvents.GAME.register((message, _) -> said.add(message.getString()));
		checkFinished(9, mcp.call(ctx, "build", blocks(FLOATING)), "in creative mode with permission");
		checkThere(server, "with commands", FLOATING);
		if (!said.isEmpty()) throw new AssertionError("the chat should stay empty, but has " + said);
		check("0,251,-6", ctx.computeOnClient(mc -> BlockScene.text(mc.player.blockPosition())), "the player has not moved");
		checkKeyboard(ctx, "after building with commands");
		check("OK built=0 already_there=9 pos=0,251,-6", mcp.call(ctx, "build", blocks(FLOATING)), "once more");
	}

	/** What holds others is written after them, and what a player who places it by hand would get without asking for it is there as well. */
	private static void furnishes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, -6);
		String held = "torch at=-1,252,2;0,251,1 lantern at=0,253,2 ladder at=1,251..253,2 white_carpet at=-1,251,1 sand at=5,252..254,0";
		String house = "cobblestone at=-2..2,251..254,4;-2,251..254,0..3;2,251..254,0..3;-1,251..254,0;1,251..254,0;0,253..254,0;-1..1,254,1..3 oak_door[facing=south] at=0,251,0 red_bed[facing=east] at=0,251,3"
			+ " cherry_leaves at=5,251,0;6..7,251,0 smooth_stone_slab[type=double] at=5,251,2 oak_fence at=5..7,251,4 chest[facing=north,type=left] at=5,251,6"
			+ " chest[facing=north,type=right] at=4,251,6 sunflower at=8,252,2 grass_block at=8,251,2 birch_door[facing=north] at=-8..-7,251,0 oak_stairs[facing=east,half=top] at=-5..-4,251,2"
			+ " chest[facing=north] at=-6..-4,251,6";
		checkStart("OK built=", mcp.call(ctx, "build", blocks(held + " " + house)), "a house with furniture");
		checkThere(server, "a house with furniture", held.replace("torch at=-1,252,2;0,251,1", "wall_torch[facing=east] at=-1,252,2 torch at=0,251,1")
			.replace("lantern", "lantern[hanging=true]").replace("ladder", "ladder[facing=west]"), house.replace("cherry_leaves", "cherry_leaves[persistent=true]")
			.replace("oak_fence at=5..7,251,4", "oak_fence[east=true] at=5..6,251,4 oak_fence[west=true,east=false] at=7,251,4").replace("sunflower at=8,252,2",
				"sunflower at=8,252..253,2").replace("birch_door[facing=north] at=-8..-7,251,0", "birch_door[facing=north,hinge=left] at=-8,251,0 birch_door[facing=north,hinge=right] at=-7,251,0"),
			"chest[facing=north,type=left] at=-6,251,6 chest[facing=north,type=right] at=-5,251,6 chest[facing=north,type=single] at=-4,251,6");
	}

	private static void leavesWhatIsThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, -6);
		place(ctx, server, new BlockPos(0, FEET, 0), "oak_planks");
		place(ctx, server, new BlockPos(1, FEET, 1), "poppy");
		place(ctx, server, new BlockPos(3, FEET + 1, 3), "oak_planks");
		String reply = mcp.call(ctx, "build", blocks("stone at=-2..2,251..252,0..2 oak_door[facing=north] at=3,251,3 torch at=5,254,0 sand at=7,254,0"));
		checkStart("OK built=29 left=4 pos=0,251,-6 hint=\"take it away first", reply, "where somebody has built");
		for (String line : List.of("- stone at=0,251,0 why=\"oak_planks is there, and build does not dig that\"",
				"- oak_door[facing=north] at=3,251,3 why=\"oak_planks at 3,252,3 is there, and build does not dig that\"",
				"- torch at=5,254,0 why=\"nothing holds torch there: it needs a certain block below, above or beside it\"",
				"- sand at=7,254,0 why=\"sand would fall from there, because nothing is below it\"")) {
			if (!reply.contains("\n" + line)) throw new AssertionError("where somebody has built: expected <" + line + "> in <" + reply + ">");
		}
		checkThere(server, "where somebody has built", "stone at=-2..2,251..252,0..2 oak_planks at=0,251,0;3,252,3");
	}

	/** The two are the blocks of the design, but in another setting, which a player by hand would change with clicks. */
	private static void setsWhatIsThere(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, -6);
		BlockScene.place(ctx, server, new BlockPos(0, 251, 0), "repeater[facing=east]");
		BlockScene.placeDoor(ctx, server, new BlockPos(2, 251, 0), "oak_door", "facing=north");
		String design = "repeater[facing=east,delay=4] at=0,251,0 oak_door[facing=north,open=true] at=2,251,0";
		checkFinished(2, mcp.call(ctx, "build", blocks(design)), "blocks in another setting");
		checkThere(server, "blocks in another setting", design);
	}

	private static void waitsForAMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, -6);
		server.runCommand("summon armor_stand 0.5 " + FEET + " 0.5");
		ctx.waitFor(mc -> !mc.level.getEntities(mc.player, new AABB(new BlockPos(0, FEET, 0))).isEmpty());
		String wall = "stone at=-2..2,251..253,0";
		String reply = mcp.call(ctx, "build", blocks(wall));
		checkStart("OK built=13 left=2 pos=0,251,-6", reply, "an armor stand in the way");
		if (!reply.contains("\n- stone n=2 at=0,251..252,0 why=\"something is in the way of stone, such as a mob\"")) throw new AssertionError("an armor stand in the way: <" + reply + ">");
		server.runCommand("kill @e[type=armor_stand]");
		ctx.waitFor(mc -> mc.level.getEntities(mc.player, new AABB(new BlockPos(0, FEET, 0))).isEmpty());
		checkFinished(2, mcp.call(ctx, "build", new JsonObject()), "after the armor stand");
		checkThere(server, "after the armor stand", wall);
	}

	private static void wakesNoGolem(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, -6);
		String body = "iron_block at=0,251..252,0;-1,252,0;1,252,0";
		String reply = mcp.call(ctx, "build", blocks("carved_pumpkin[facing=north] at=0,253,0 " + body));
		checkStart("OK built=4 left=1 pos=0,251,-6", reply, "a golem");
		if (!reply.contains("these blocks would become a golem")) throw new AssertionError("a golem: <" + reply + ">");
		checkThere(server, "a golem", body);
	}

	/** The building fills the place where the player stands. */
	private static void bringsThePlayerOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, 0);
		String block = "stone at=-3..3,251..255,-3..3";
		checkFinished(245, mcp.call(ctx, "build", blocks(block)), "a block around the player");
		checkThere(server, "a block around the player", block);
		ctx.waitFor(mc -> mc.player.onGround());
		check("0,256,0", ctx.computeOnClient(mc -> BlockScene.text(mc.player.blockPosition())), "the player stands on the block that is around them");
	}

	/** Those of a call that has built by hand and was paused, also one in a place where the design has a block that the player did not carry. */
	private static void takesHelperBlocksAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pauseOnAHelperBlock(ctx, server, mcp, COLUMN);
		checkStart("OK built=4 pos=", mcp.call(ctx, "build", new JsonObject()), "with commands after a pause");
		checkThere(server, "with commands after a pause", COLUMN);
		String glass = "glass at=0,251,-3";
		pauseOnAHelperBlock(ctx, server, mcp, COLUMN + " " + glass);
		checkStart("OK built=5 pos=", mcp.call(ctx, "build", new JsonObject()), "in the place of a helper block");
		checkThere(server, "in the place of a helper block", COLUMN, glass);
	}

	/** Builds that by hand up to the first helper block, which comes to where the player begins. */
	private static void pauseOnAHelperBlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String design) {
		build(ctx, server, 0, -3);
		carry(ctx, server, 0, List.of("oak_planks 6", "dirt 8"));
		var building = mcp.send("build", blocks(design));
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, FEET, -3)).is(Blocks.DIRT));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | ", mcp.await(ctx, "build", building), "pausing on a helper block");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		gameMode(ctx, server, GameType.CREATIVE);
	}

	/** From neither of the two places the game knows the other one. */
	private static void goesFarAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, -6);
		// The ticks of a test are so short that the server would not make this land in time.
		server.runCommand("forceload add 584 -16 616 16");
		while (!server.computeOnServer(s -> s.overworld().getChunkSource().hasChunk(600 >> 4, 0))) ctx.waitTick();
		String near = "stone at=-1..1,251,0..2", far = "stone at=600..602,251,0..2";
		checkFinished(18, mcp.call(ctx, "build", blocks(near + " " + far)), "two places far apart");
		checkThere(server, "two places far apart", near);
		check("true", server.computeOnServer(s -> String.valueOf(BlockPos.betweenClosedStream(600, FEET, 0, 602, FEET, 2).allMatch(pos -> s.overworld().getBlockState(pos).is(Blocks.STONE)))),
			"the far place");
		check("0,251,-6", ctx.computeOnClient(mc -> BlockScene.text(mc.player.blockPosition())), "back from the far place");
		comesDownWhenPaused(ctx, mcp);
		server.runCommand("forceload remove all");
	}

	/** The player flies above the far place only for the building. */
	private static void comesDownWhenPaused(ClientGameTestContext ctx, McpTestClient mcp) {
		var building = mcp.send("build", blocks("oak_planks at=-1..1,252,0..2;600..602,252,0..2"));
		ctx.waitFor(mc -> mc.player.getAbilities().flying && mc.level.getBlockState(new BlockPos(601, FEET, 1)).is(Blocks.STONE));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED | ", mcp.await(ctx, "build", building), "pausing above the far place");
		ctx.waitFor(mc -> !mc.player.getAbilities().flying && mc.player.onGround());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
	}
}
