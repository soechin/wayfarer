package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.PauseControls;

import java.util.ArrayList;
import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.dropLoot;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.MobScene.widen;

/** In a fight the player takes the ways that {@code goto} would take: through closed doors, up walls that are too high for a jump, and up ladders. No mob moves. */
public class FightWaysGameTest implements FabricClientGameTest {
	/** In a wall across the whole field. */
	private static final BlockPos DOOR = new BlockPos(0, FEET, -2);
	/** So far behind it that the player has to go through, and near enough to be after them. */
	private static final BlockPos BEHIND = DOOR.north(5);
	/** So near behind it that they hit it from the doorway. */
	private static final BlockPos NEAR = DOOR.north(2);
	/** Where they stand to climb the wall. */
	private static final BlockPos FOOT = DOOR.south();
	/** Longer than any of this takes. */
	private static final int LONG = 900;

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
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("attribute @p knockback_resistance base set 1");
			widen(ctx, server);
			goesThroughAClosedDoor(ctx, server, mcp);
			closesTheDoorAfterAFightInIt(ctx, server, mcp);
			tellsOfAnOpenDoorWhenPaused(ctx, server, mcp);
			leavesAnAnimalBehindAClosedDoor(ctx, server, mcp);
			climbsAWall(ctx, server, mcp);
			staysBelowWithoutBlocks(ctx, server, mcp);
			leavesAnAnimalOnAWall(ctx, server, mcp);
			climbsALadder(ctx, server, mcp);
		}
	}

	/** To one that has hurt them, and to a calm one that the AI wants. The shield is in the way of no click. */
	private static void goesThroughAClosedDoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		door(ctx, server);
		for (boolean shield : new boolean[] {false, true}) {
			begin(ctx, server, mcp, List.of("stone_sword"));
			if (shield) server.runCommand("item replace entity @a weapon.offhand with shield");
			isHurtByAHusk(ctx, server, BEHIND);
			checkFight(ctx, mcp, "- attacked by=husk killed=husk with=stone_sword health=19");
			checkClosed(ctx, "after a fight behind the door");
			removeMobs(ctx, server);
		}
		server.runCommand("item replace entity @a weapon.offhand with air");
		begin(ctx, server, mcp, List.of("stone_sword"));
		summon(ctx, server, "enderman", BEHIND, "NoAI:1b");
		checkWon("OK killed=enderman pos=" + text(BEHIND) + " with=stone_sword health=20", attack(ctx, mcp, "enderman"));
		checkClosed(ctx, "after an enderman behind the door");
		end(ctx, server);
	}

	/** They have to get out of it for that. */
	private static void closesTheDoorAfterAFightInIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		door(ctx, server);
		begin(ctx, server, mcp, List.of("stone_sword"));
		isHurtByAHusk(ctx, server, NEAR);
		checkFight(ctx, mcp, "- attacked by=husk killed=husk with=stone_sword health=19");
		checkClosed(ctx, "after a fight in the doorway");
		end(ctx, server);
	}

	private static void tellsOfAnOpenDoorWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		door(ctx, server);
		begin(ctx, server, mcp, List.of("stone_sword"));
		summon(ctx, server, "enderman", BEHIND, "NoAI:1b");
		var fight = mcp.send("attack", entity("enderman"));
		ctx.waitFor(mc -> isOpen(mc.level.getBlockState(DOOR)));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		GotoDriver.checkStart("ERR PAUSED | the user paused you while attacking enderman; left open: oak_door at " + text(DOOR) + " | ", mcp.await(ctx, "attack", fight), "when paused behind a door");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		end(ctx, server);
	}

	/** It may belong to somebody. */
	private static void leavesAnAnimalBehindAClosedDoor(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		door(ctx, server);
		begin(ctx, server, mcp, List.of("stone_sword"));
		summon(ctx, server, "cow", BEHIND, "NoAI:1b");
		GotoDriver.checkStart("ERR NO_PATH | no walking route to " + text(BEHIND), attack(ctx, mcp, "cow"), "on a cow behind a closed door");
		checkClosed(ctx, "with a cow behind it");
		end(ctx, server);
	}

	private static void climbsAWall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int height = 2; height <= 3; height++) {
			BlockPos up = BEHIND.above(height);
			List<String> blocks = new ArrayList<>();
			for (int i = 0; i < height - 1; i++) blocks.add(text(FOOT.above(i)));
			plateau(ctx, server, height);
			begin(ctx, server, mcp, List.of("stone_sword", "dirt 5"));
			isHurtByAHusk(ctx, server, up);
			checkFight(ctx, mcp, "- attacked by=husk killed=husk with=stone_sword health=19 left_blocks=" + String.join(";", blocks));
			removeMobs(ctx, server);
			plateau(ctx, server, height);
			begin(ctx, server, mcp, List.of("stone_sword", "dirt 5"));
			summon(ctx, server, "enderman", up, "NoAI:1b");
			checkWon("OK killed=enderman pos=" + text(up) + " with=stone_sword health=20 left_blocks=" + String.join(";", blocks), attack(ctx, mcp, "enderman"));
			end(ctx, server);
		}
	}

	private static void staysBelowWithoutBlocks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		plateau(ctx, server, 2);
		begin(ctx, server, mcp, List.of("stone_sword"));
		isHurtByAHusk(ctx, server, BEHIND.above(2));
		checkFight(ctx, mcp, "- attacked by=husk stopped=out_of_reach with=stone_sword health=19");
		end(ctx, server);
	}

	private static void leavesAnAnimalOnAWall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		plateau(ctx, server, 2);
		begin(ctx, server, mcp, List.of("stone_sword", "dirt 5"));
		summon(ctx, server, "cow", BEHIND.above(2), "NoAI:1b");
		GotoDriver.checkStart("ERR NO_PATH | no walking route to " + text(BEHIND.above(2)), attack(ctx, mcp, "cow"), "on a cow on a wall");
		if (ctx.computeOnClient(mc -> !mc.level.isEmptyBlock(FOOT))) throw new AssertionError("attack should place no block for a cow");
		end(ctx, server);
	}

	private static void climbsALadder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos up = BEHIND.above(5);
		plateau(ctx, server, 5);
		server.runCommand("fill 0 " + FEET + " " + FOOT.getZ() + " 0 " + (FEET + 4) + " " + FOOT.getZ() + " ladder[facing=south]");
		ctx.waitFor(mc -> mc.level.getBlockState(FOOT.above(4)).is(Blocks.LADDER));
		begin(ctx, server, mcp, List.of("stone_sword"));
		isHurtByAHusk(ctx, server, up);
		checkFight(ctx, mcp, "- attacked by=husk killed=husk with=stone_sword health=19");
		removeMobs(ctx, server);
		begin(ctx, server, mcp, List.of("stone_sword"));
		summon(ctx, server, "enderman", up, "NoAI:1b");
		checkWon("OK killed=enderman pos=" + text(up) + " with=stone_sword health=20", attack(ctx, mcp, "enderman"));
		end(ctx, server);
	}

	/** A wall across the whole field with a closed door in it. */
	private static void door(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -12 " + FEET + " -2 12 " + (FEET + 3) + " -2 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(12, FEET + 3, -2)));
		placeDoor(ctx, server, DOOR, "oak_door", "facing=south");
	}

	/** A wall across the whole field, behind which the ground is as high. */
	private static void plateau(ClientGameTestContext ctx, TestServerContext server, int height) {
		server.runCommand("fill -12 " + FEET + " -14 12 " + (FEET + 7) + " -1 air");
		server.runCommand("fill -12 " + FEET + " -14 12 " + (FEET + height - 1) + " -2 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(12, FEET + height - 1, -14)) && mc.level.isEmptyBlock(new BlockPos(12, FEET + height, -14))
			&& mc.level.isEmptyBlock(FOOT));
	}

	private static void end(ClientGameTestContext ctx, TestServerContext server) {
		removeMobs(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("fill -12 " + FEET + " -14 12 " + (FEET + 7) + " -1 air");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-12, FEET, -14, 12, FEET + 7, -1).allMatch(mc.level::isEmptyBlock));
	}

	/** Puts the player in the middle with full health, and has the AI look, so that they defend themselves. */
	private static void begin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items) {
		carry(ctx, server, 0, items);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
		mcp.call(ctx, "get_status");
	}

	private static void isHurtByAHusk(ClientGameTestContext ctx, TestServerContext server, BlockPos at) {
		summon(ctx, server, "husk", at, "NoAI:1b,IsBaby:0b");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
	}

	/** @param event a pattern of what the AI is told of the fight that the player has begun by themselves, once it is over */
	private static void checkFight(ClientGameTestContext ctx, McpTestClient mcp, String event) {
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\n" + event)) throw new AssertionError("a look after the fight should tell " + event + ", but told " + told);
	}

	private static JsonObject entity(String kind) {
		JsonObject args = new JsonObject();
		args.addProperty("entity", kind);
		return args;
	}

	private static String attack(ClientGameTestContext ctx, McpTestClient mcp, String kind) {
		return mcp.call(ctx, "attack", entity(kind));
	}

	/** That it is dead and has dropped nothing. Where the player is by then depends on the fight. */
	private static void checkWon(String expected, String actual) {
		GotoDriver.check(expected + "\ngot none=true", actual.replaceFirst(" you=\\S+", ""), "attack");
	}

	private static boolean isOpen(BlockState door) {
		return door.getBlock() instanceof DoorBlock && door.getValue(DoorBlock.OPEN);
	}

	private static void checkClosed(ClientGameTestContext ctx, String when) {
		if (ctx.computeOnClient(mc -> isOpen(mc.level.getBlockState(DOOR)))) throw new AssertionError("the door should be closed " + when);
	}
}
