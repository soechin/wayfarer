package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;
import wayfarer.core.control.WaitLimits;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.expectOnServer;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** {@code shoot} hits blocks and end crystals with real arrows, and shoots none where it must not. */
public class ShootGameTest implements FabricClientGameTest {
	/** Beyond the end of the floor. */
	private static final BlockPos NEAR = new BlockPos(0, FEET + 1, 8);
	private static final String PRESSED = "oak_button[face=wall,facing=north,powered=true]";
	private static final BlockPos FAR = new BlockPos(6, FEET + 12, 40);
	/** On a pillar, far enough for its explosion. */
	private static final BlockPos CRYSTAL = new BlockPos(0, FEET + 8, 25);
	private static final List<String> ARMED = List.of("stick", "bow", "arrow 9");
	private static final String AGAIN = ", then call shoot again";
	/** Longer than an arrow needs to get to any of these. */
	private static final int FLIGHT = 40;
	/**
	 * Arrows that stray as far as they can, so that they stick beside what is right behind the edge of the target. Derived: 0.15 blocks up on the 8.5 to the
	 * stone behind {@link #NEAR}, where the middle of a button is 0.125 below its upper edge, and 0.7 to the east on the 42 to {@link #FAR}, 0.5 beside the middle.
	 */
	private static final Vec3 UP = new Vec3(0, NextArrows.FARTHEST, 0);
	private static final Vec3 EAST = new Vec3(NextArrows.FARTHEST, 0, 0);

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
			NextArrows.flyStraight();
			hitsATarget(ctx, server, mcp);
			hitsFarAway(ctx, server, mcp);
			pressesAButton(ctx, server, mcp);
			waitsForTheServer(ctx, server, mcp);
			tellsOfAMiss(ctx, server, mcp);
			shootsUntilOneHits(ctx, server, mcp);
			breaksAChorusFlower(ctx, server, mcp);
			saysWhatIsInTheWay(ctx, server, mcp);
			shootsNoneWhenPaused(ctx, server, mcp);
			letsACrystalExplode(ctx, server, mcp);
			saysThatACrystalIsInACage(ctx, server, mcp);
			leavesCrystalsAlone(ctx, server, mcp);
		} finally {
			NextArrows.leaveToChance();
		}
	}

	/** The bow is not in hand at first. */
	private static void hitsATarget(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, NEAR, "target");
		carry(ctx, server, 0, ARMED);
		String reply = mcp.call(ctx, "shoot", target(NEAR));
		if (!reply.matches("OK hit=target pos=" + text(NEAR) + " now=target\\[power=[1-9]\\d*] shots=1 arrows=8")) {
			throw new AssertionError("shoot at a target: " + reply);
		}
		checkKeyboard(ctx, "after a shot");
		clear(ctx, server, NEAR);
	}

	private static void hitsFarAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FAR, "stone");
		carry(ctx, server, 0, ARMED);
		check("OK hit=stone pos=" + text(FAR) + " now=stone shots=1 arrows=8", mcp.call(ctx, "shoot", target(FAR)), "far away");
		clear(ctx, server, FAR);
	}

	/** An arrow flies through it and sticks in the block behind, but in the place of the button. */
	private static void pressesAButton(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeButton(ctx, server);
		check("OK hit=oak_button pos=" + text(NEAR) + " now=" + PRESSED + " shots=1 arrows=8", mcp.call(ctx, "shoot", target(NEAR)), "at a button");
		clearButton(ctx, server);
	}

	/** The client moves arrows by itself, and sees one stick before it hears what that did. */
	private static void waitsForTheServer(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeButton(ctx, server);
		server.runOnServer(_ -> SlowServer.keepBlocks(true));
		var shooting = mcp.send("shoot", target(NEAR));
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(AbstractArrow.class, new AABB(NEAR)).stream().anyMatch(one -> one.position().equals(one.oldPosition())));
		ctx.waitTicks(WaitLimits.REACTION / 2);
		if (!server.computeOnServer(s -> s.overworld().getBlockState(NEAR).getValue(ButtonBlock.POWERED))) throw new AssertionError("the server should know by now");
		server.runOnServer(_ -> SlowServer.keepBlocks(false));
		check("OK hit=oak_button pos=" + text(NEAR) + " now=" + PRESSED + " shots=1 arrows=8", mcp.await(ctx, "shoot", shooting), "over a slow connection");
		clearButton(ctx, server);
	}

	/** An arrow that sticks right above a button does not press it. When nothing is said of how many, the player shoots one. */
	private static void tellsOfAMiss(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String again = " left | hint=call shoot again, with count= how many arrows to shoot at most; from nearer, fewer miss";
		placeButton(ctx, server);
		NextArrows.stray(UP);
		check("ERR NOT_HIT | the arrow has missed the oak_button at " + text(NEAR) + "; you have 8" + again, mcp.call(ctx, "shoot", target(NEAR)), "beside a button");
		clearButton(ctx, server);
		placeButton(ctx, server);
		NextArrows.stray(UP, UP);
		check("ERR NOT_HIT | none of 2 arrows has hit the oak_button at " + text(NEAR) + "; you have 7" + again, mcp.call(ctx, "shoot", atMost(2, NEAR)),
			"twice beside a button");
		clearButton(ctx, server);
	}

	/** Also when the first arrow sticks right beside a target, in a block that touches it. */
	private static void shootsUntilOneHits(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		placeButton(ctx, server);
		NextArrows.stray(UP);
		check("OK hit=oak_button pos=" + text(NEAR) + " now=" + PRESSED + " shots=2 arrows=7", mcp.call(ctx, "shoot", atMost(3, NEAR)), "again at a button");
		clearButton(ctx, server);
		place(ctx, server, FAR, "target");
		place(ctx, server, FAR.east(), "stone");
		carry(ctx, server, 0, ARMED);
		NextArrows.stray(EAST);
		String reply = mcp.call(ctx, "shoot", atMost(3, FAR));
		if (!reply.matches("OK hit=target pos=" + text(FAR) + " now=target\\[power=[1-9]\\d*] shots=2 arrows=7")) {
			throw new AssertionError("shoot into the stone beside a target: " + reply);
		}
		clear(ctx, server, FAR.east());
		clear(ctx, server, FAR);
	}

	private static JsonObject atMost(int count, BlockPos pos) {
		JsonObject args = target(pos);
		args.addProperty("count", count);
		return args;
	}

	private static void placeButton(ClientGameTestContext ctx, TestServerContext server) {
		place(ctx, server, NEAR.south(), "stone");
		place(ctx, server, NEAR, "oak_button[face=wall,facing=north]");
		carry(ctx, server, 0, ARMED);
	}

	private static void clearButton(ClientGameTestContext ctx, TestServerContext server) {
		clear(ctx, server, NEAR);
		clear(ctx, server, NEAR.south());
	}

	private static void breaksAChorusFlower(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, NEAR.below(), "end_stone");
		place(ctx, server, NEAR, "chorus_flower");
		carry(ctx, server, 0, ARMED);
		check("OK hit=chorus_flower pos=" + text(NEAR) + " now=air shots=1 arrows=8", mcp.call(ctx, "shoot", target(NEAR)), "at a chorus_flower");
		clear(ctx, server, NEAR.below());
	}

	private static void saysWhatIsInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, NEAR, "target");
		carry(ctx, server, 0, ARMED);
		BlockPos between = new BlockPos(0, FEET + 1, 4);
		String way = " is in the way of an arrow to the target at " + text(NEAR) + " | hint=go with goto to where nothing is between you and it" + AGAIN;
		server.runCommand("fill -1 " + FEET + " 4 1 " + (FEET + 3) + " 4 glass");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(between) && !mc.level.isEmptyBlock(new BlockPos(1, FEET + 3, 4)));
		check("ERR CANNOT_REACH | glass at " + text(between) + way, mcp.call(ctx, "shoot", target(NEAR)), "behind glass");
		server.runCommand("fill -1 " + FEET + " 4 1 " + (FEET + 3) + " 4 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(between) && mc.level.isEmptyBlock(new BlockPos(1, FEET + 3, 4)));
		summonVillager(ctx, server, between.below());
		check("ERR CANNOT_REACH | villager at " + text(between.below()) + way, mcp.call(ctx, "shoot", target(NEAR)), "behind a villager");
		removeVillager(ctx, server, between.below());
		expectArrows(ctx, server, 9, "with something in the way");
		clear(ctx, server, NEAR);
	}

	/** Vanilla: to let go of a bow that is drawn shoots an arrow, wherever the player looks. */
	private static void shootsNoneWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, NEAR, "target");
		carry(ctx, server, 0, ARMED);
		var shooting = mcp.send("shoot", target(NEAR));
		ctx.waitFor(mc -> mc.player.getTicksUsingItem() > 10);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while shooting at target at " + text(NEAR) + " | hint=call get_status until it no longer says paused=true, then go on",
			mcp.await(ctx, "shoot", shooting), "when paused");
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		ctx.waitTicks(FLIGHT);
		if (server.computeOnServer(s -> player(s).isUsingItem())) throw new AssertionError("the server should have put down the bow, too");
		expectArrows(ctx, server, 9, "when paused");
		expectOnServer(server, NEAR, "target", "when paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		clear(ctx, server, NEAR);
	}

	private static void letsACrystalExplode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summonCrystal(ctx, server, CRYSTAL, "");
		summonCrystal(ctx, server, CRYSTAL.offset(20, 0, 5), "");
		carry(ctx, server, 0, ARMED);
		check("OK hit=end_crystal pos=" + text(CRYSTAL) + " left=1 shots=1 arrows=8", mcp.call(ctx, "shoot", crystal()), "at the nearest end_crystal");
		if (ctx.computeOnClient(mc -> mc.player.getHealth() < mc.player.getMaxHealth())) throw new AssertionError("the explosion should not have hurt the player");
		removeCrystals(ctx, server);
	}

	private static void saysThatACrystalIsInACage(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summonCrystal(ctx, server, CRYSTAL, "");
		int z = CRYSTAL.getZ();
		String cage = "fill -2 " + (CRYSTAL.getY() - 1) + " " + (z - 2) + " 2 " + (CRYSTAL.getY() + 3) + " " + (z + 2);
		server.runCommand(cage + " iron_bars outline");
		BlockPos corner = new BlockPos(2, CRYSTAL.getY() + 3, z + 2);
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(corner));
		carry(ctx, server, 0, ARMED);
		String reply = mcp.call(ctx, "shoot", crystal());
		if (!reply.matches("ERR CANNOT_REACH \\| iron_bars at \\S+ is in the way of an arrow to the end_crystal at " + text(CRYSTAL) + " \\| .* call attack with entity=end_crystal, .*")) {
			throw new AssertionError("shoot at an end_crystal in a cage: " + reply);
		}
		expectArrows(ctx, server, 9, "at an end_crystal in a cage");
		removeCrystals(ctx, server);
		server.runCommand(cage + " air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(corner));
	}

	/** Those that are too near, that a player has placed, or that are beside a villager. */
	private static void leavesCrystalsAlone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, ARMED);
		check("ERR CANNOT_REACH | there is no end_crystal within 64 blocks of you | hint=they are on top of the obsidian pillars around the middle of the end; when "
			+ "you are there, all of them may be gone", mcp.call(ctx, "shoot", crystal()), "without an end_crystal");
		summonCrystal(ctx, server, NEAR, "");
		check("ERR NOT_ALLOWED | the end_crystal at " + text(NEAR) + " is 8 blocks away, and its explosion hurts you up to 12 blocks away | hint=go with goto to a "
			+ "place 13 blocks or more away from it" + AGAIN, mcp.call(ctx, "shoot", crystal()), "at an end_crystal nearby");
		removeCrystals(ctx, server);
		summonCrystal(ctx, server, CRYSTAL, "ShowBottom:0b");
		check("ERR NOT_ALLOWED | the end_crystal at " + text(CRYSTAL) + " was put there by a player | hint=leave it, and go on with something else",
			mcp.call(ctx, "shoot", crystal()), "at the end_crystal of a player");
		removeCrystals(ctx, server);
		summonCrystal(ctx, server, CRYSTAL, "");
		BlockPos beside = CRYSTAL.offset(5, 0, 0);
		summonVillager(ctx, server, beside);
		check("ERR NOT_ALLOWED | the explosion of the end_crystal at " + text(CRYSTAL) + " would hurt villager at " + text(beside)
			+ " | hint=call shoot again when that is more than 12 blocks away from it", mcp.call(ctx, "shoot", crystal()), "at an end_crystal beside a villager");
		removeVillager(ctx, server, beside);
		removeCrystals(ctx, server);
		expectArrows(ctx, server, 9, "at crystals that are not to explode");
	}

	private static JsonObject crystal() {
		JsonObject args = new JsonObject();
		args.addProperty("entity", "end_crystal");
		return args;
	}

	private static void summonCrystal(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, String details) {
		server.runCommand("summon end_crystal " + (pos.getX() + 0.5) + " " + pos.getY() + " " + (pos.getZ() + 0.5) + " {" + details + "}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(pos)).isEmpty());
	}

	private static void removeCrystals(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("kill @e[type=end_crystal]");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(80)).isEmpty());
	}

	/** Also takes away the arrows, which would press a button or lie around. */
	private static void clear(ClientGameTestContext ctx, TestServerContext server, BlockPos pos) {
		server.runCommand("kill @e[type=arrow]");
		place(ctx, server, pos, "air");
	}

	private static void expectArrows(ClientGameTestContext ctx, TestServerContext server, int expected, String when) {
		int carried = server.computeOnServer(s -> count(player(s), "arrow"));
		boolean flies = ctx.computeOnClient(mc -> !mc.level.getEntitiesOfClass(AbstractArrow.class, mc.player.getBoundingBox().inflate(80)).isEmpty());
		if (carried != expected || flies) throw new AssertionError("shoot " + when + ": the player should still have " + expected + " arrows, but has " + carried);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("shoot " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
