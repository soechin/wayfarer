package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;

/** {@code attack} lets the end crystals on obsidian pillars like those in the end explode by hand, and brings the player down again. */
public class CrystalGameTest implements FabricClientGameTest {
	/** In the middle of a pillar, so far from the player that they have to walk to it. */
	private static final BlockPos MIDDLE = new BlockPos(0, FEET, 12);
	/** Room for the largest pillar and the way around it. */
	private static final int AROUND = 9;
	/** Higher than a player falls without harm. */
	private static final int HIGH = 8;
	private static final String AGAIN = "call attack with entity=end_crystal again";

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
			// In a peaceful world no explosion hurts.
			MobScene.allowMonsters(server);
			server.runCommand("fill -" + AROUND + " " + Y + " 0 " + AROUND + " " + Y + " " + (MIDDLE.getZ() + AROUND) + " stone");
			letsOneExplode(ctx, server, mcp, 2, false, List.of("dirt 20"));
			letsOneExplode(ctx, server, mcp, 5, false, List.of("cobblestone 20", "iron_pickaxe"));
			letsOneExplode(ctx, server, mcp, 2, true, List.of("netherrack 20", "iron_pickaxe"));
			goesOnAfterAPause(ctx, server, mcp);
			goesOnFromTheTopOfThePillar(ctx, server, mcp);
			goesAroundBreath(ctx, server, mcp);
			saysThatBreathIsOnTheWayUp(ctx, server, mcp);
			saysThatBreathIsOnTheWayDown(ctx, server, mcp);
			saysWhenThePlayerIsMovedOff(ctx, server, mcp);
			saysWhatIsMissing(ctx, server, mcp);
			leavesSomeAlone(ctx, server, mcp);
			doesNotRiskADeadlyFall(ctx, server, mcp);
		}
	}

	/** Without the cover the explosion would be deadly. The 1 health that it costs can come back on the way down. */
	private static void letsOneExplode(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int radius, boolean caged, List<String> carried) {
		String when = "at an end_crystal on a pillar with a radius of " + radius + (caged ? " in a cage" : "");
		BlockPos crystal = pillar(ctx, server, radius, HIGH, caged);
		carry(ctx, server, 0, carried);
		expectExploded(server, mcp.call(ctx, "attack", crystal()), crystal, when);
		checkKeyboard(ctx, when);
		remove(ctx, server);
	}

	private static void expectExploded(TestServerContext server, String reply, BlockPos crystal, String when) {
		if (!reply.matches("OK killed=end_crystal pos=" + text(crystal) + " left=0 health=(19|20) you=\\S+")) throw new AssertionError("attack " + when + ": " + reply);
		expectDown(server, when);
	}

	/** The player is down again, and none of their blocks is left there. */
	private static void expectDown(TestServerContext server, String when) {
		if (server.computeOnServer(s -> player(s).getBlockY()) != FEET) throw new AssertionError("attack " + when + ": the player should be down again");
		BlockPos low = MIDDLE.offset(-AROUND, 0, -AROUND);
		BlockPos high = MIDDLE.offset(AROUND, HIGH + 4, AROUND);
		String left = server.computeOnServer(s -> BlockPos.betweenClosedStream(low, high).filter(pos -> List.of(Blocks.DIRT, Blocks.COBBLESTONE, Blocks.NETHERRACK)
			.contains(s.overworld().getBlockState(pos).getBlock())).map(BlockScene::text).toList().toString());
		if (!left.equals("[]")) throw new AssertionError("attack " + when + ": the player should have taken away the blocks at " + left);
	}

	private static void goesOnAfterAPause(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos crystal = pillar(ctx, server, 2, HIGH, false);
		carry(ctx, server, 0, List.of("dirt 20"));
		String reply = pausedAt(ctx, mcp, FEET + 3);
		if (!reply.matches("ERR PAUSED \\| the user paused you while attacking end_crystal at " + text(crystal)
			+ "; helper_blocks that are still there: dirt n=\\d at=\\S+ \\| hint=call get_status until it no longer says paused=true, then go on")) {
			throw new AssertionError("attack when paused on the way up: " + reply);
		}
		expectExploded(server, mcp.call(ctx, "attack", crystal()), crystal, "after a pause on the way up");
		remove(ctx, server);
	}

	/** Such as after they have got away from the breath of the dragon. They come down over the blocks from before. */
	private static void goesOnFromTheTopOfThePillar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int radius = 5;
		BlockPos crystal = pillar(ctx, server, radius, HIGH, false);
		carry(ctx, server, 0, List.of("dirt 20"));
		pausedAt(ctx, mcp, FEET + HIGH);
		// On the other side of the crystal.
		GotoDriver.teleport(ctx, server, MIDDLE.getX(), FEET + HIGH, MIDDLE.getZ() + radius - 1);
		expectExploded(server, mcp.call(ctx, "attack", crystal()), crystal, "from the top of the pillar");
		remove(ctx, server);
	}

	/** Between the player and the pillar. */
	private static void goesAroundBreath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos crystal = pillar(ctx, server, 2, HIGH, false);
		carry(ctx, server, 0, List.of("dirt 20"));
		breathe(ctx, server, FEET, 6, 2);
		expectExploded(server, mcp.call(ctx, "attack", crystal()), crystal, "behind dragon's breath");
		if (!isThere(ctx)) throw new AssertionError("attack behind dragon's breath: the player should not wait until it is gone");
		disperse(ctx, server);
		remove(ctx, server);
	}

	/** First all around the pillar, then above the player on the way up. */
	private static void saysThatBreathIsOnTheWayUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos crystal = pillar(ctx, server, 2, HIGH, false);
		carry(ctx, server, 0, List.of("dirt 20"));
		String reason = "ERR NO_PATH \\| dragon's breath is in the way up to the end_crystal at " + text(crystal);
		String hint = " \\| hint=dragon's breath is gone after a while: " + AGAIN + ", or go on with something else";
		breathe(ctx, server, FEET, MIDDLE.getZ(), 8);
		expect(reason + hint, mcp.call(ctx, "attack", crystal()), "with dragon's breath around the pillar");
		disperse(ctx, server);
		breathe(ctx, server, FEET + 5, MIDDLE.getZ(), 8);
		expect(reason + "; helper_blocks that are still there: dirt n=\\d at=\\S+" + hint, mcp.call(ctx, "attack", crystal()), "with dragon's breath above the player");
		double y = ctx.computeOnClient(mc -> mc.player.getY());
		if (y != FEET + 3) throw new AssertionError("attack with dragon's breath above the player: they should stand right below it, but are at y=" + y);
		disperse(ctx, server);
		expectExploded(server, mcp.call(ctx, "attack", crystal()), crystal, "after dragon's breath above the player is gone");
		remove(ctx, server);
	}

	/** It comes once they are above it. */
	private static void saysThatBreathIsOnTheWayDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos crystal = pillar(ctx, server, 2, HIGH, false);
		carry(ctx, server, 0, List.of("dirt 20"));
		var climb = mcp.send("attack", crystal());
		ctx.waitFor(mc -> mc.player.getY() >= FEET + 5 && mc.player.onGround(), 600);
		breathe(ctx, server, FEET + 1, MIDDLE.getZ(), 8);
		String helpers = "helper_blocks[^|]*dirt n=\\d at=\\S+";
		expect("(?s)OK killed=end_crystal pos=" + text(crystal) + " left=0 health=(19|20) you=\\S+ hint=\"to come down from the helper_blocks, " + AGAIN + "\".*" + helpers,
			mcp.await(ctx, "attack", climb), "with dragon's breath below the player");
		expect("ERR NO_PATH \\| dragon's breath is in the way down over the helper_blocks; " + helpers + " \\| hint=dragon's breath is gone after a while: to come down and take "
			+ "them away, " + AGAIN, mcp.call(ctx, "attack", crystal()), "again with dragon's breath below the player");
		disperse(ctx, server);
		expect("ERR CANNOT_REACH \\| there is no end_crystal around you .*", mcp.call(ctx, "attack", crystal()), "after dragon's breath below the player is gone");
		expectDown(server, "after dragon's breath below the player is gone");
		remove(ctx, server);
	}

	private static void breathe(ClientGameTestContext ctx, TestServerContext server, int y, int z, int radius) {
		server.runCommand("summon area_effect_cloud 0.5 " + y + " " + (z + 0.5) + " {Radius:" + radius + "f," + DragonGameTest.BREATH + "}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(AreaEffectCloud.class, new AABB(MIDDLE).inflate(80)).isEmpty());
	}

	private static boolean isThere(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> !mc.level.getEntitiesOfClass(AreaEffectCloud.class, new AABB(MIDDLE).inflate(80)).isEmpty());
	}

	private static void disperse(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("kill @e[type=area_effect_cloud]");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(AreaEffectCloud.class, new AABB(MIDDLE).inflate(80)).isEmpty());
	}

	private static void expect(String pattern, String actual, String when) {
		if (!actual.matches(pattern)) throw new AssertionError("attack " + when + ": expected <" + pattern + "> but was <" + actual + ">");
	}

	/** The dragon hovers above, where it touches nothing. */
	private static void doesNotRiskADeadlyFall(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// The lowest from which the blow and the fall beside it cost all of the 20 health.
		int high = 11;
		String crystal = text(pillar(ctx, server, 2, high, false));
		carry(ctx, server, 0, List.of("dirt 30"));
		server.runCommand("summon ender_dragon 0.5 " + (FEET + 4 * high) + " 0.5 {DragonPhase:10}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(EnderDragon.class, mc.player.getBoundingBox().inflate(80)).isEmpty());
		check("ERR NOT_ALLOWED | the ender_dragon can throw you off the way up to the end_crystal at " + crystal + ", and its blow and the fall of 12 blocks cost you 20 health together, "
			+ "and you have 20 and no water_bucket to break the fall | hint=get a water_bucket, which is then poured out by itself when you fall, and " + AGAIN + ". To climb up all the same, "
			+ "although it may kill you, call it with anyway=true", mcp.call(ctx, "attack", crystal()), "with a dragon around and without a water_bucket");
		// Killed, it would take 10 seconds to die.
		server.runOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, player(s).getBoundingBox().inflate(80)).forEach(EnderDragon::discard));
		remove(ctx, server);
	}

	/** Pauses the player once their feet are that high, and lets them go on after the answer. */
	private static String pausedAt(ClientGameTestContext ctx, McpTestClient mcp, int y) {
		var climb = mcp.send("attack", crystal());
		ctx.waitFor(mc -> mc.player.getY() >= y && mc.player.onGround(), 600);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "attack", climb);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		return reply;
	}

	/** As the dragon does. They cannot get back up to the blocks. */
	private static void saysWhenThePlayerIsMovedOff(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		pillar(ctx, server, 2, HIGH, false);
		carry(ctx, server, 0, List.of("dirt 20"));
		var climb = mcp.send("attack", crystal());
		ctx.waitFor(mc -> mc.player.getY() >= FEET + 4 && mc.player.onGround(), 600);
		server.runCommand("tp @a 0.5 " + FEET + " 0.5");
		String reply = mcp.await(ctx, "attack", climb);
		if (!reply.matches("ERR NOT_KILLED \\| something moved you off the way up to the end_crystal; helper_blocks that are still there: dirt n=\\d at=\\S+ \\| hint=" + AGAIN)) {
			throw new AssertionError("attack when moved off the way up: " + reply);
		}
		remove(ctx, server);
	}

	private static void saysWhatIsMissing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("dirt 20"));
		check("ERR CANNOT_REACH | there is no end_crystal around you | hint=they are on top of the obsidian pillars around the middle of the end; when you are there, all of "
			+ "them may be gone", mcp.call(ctx, "attack", crystal()), "without an end_crystal");
		String high = text(pillar(ctx, server, 2, HIGH, false));
		// One for each block of the pillar, one to get beside the crystal, and two for the cover.
		int needed = HIGH + 1 + 2;
		carry(ctx, server, 0, List.of("dirt " + (needed - 1)));
		check("ERR NO_ITEM | to get up to the end_crystal at " + high + " takes " + needed + " blocks to stand on, and you carry " + (needed - 1)
			+ " | hint=get 1 more, such as end_stone, dirt, netherrack or cobblestone, then " + AGAIN, mcp.call(ctx, "attack", crystal()), "with too few blocks");
		remove(ctx, server);
		// By hand it takes 10 seconds to dig one of them.
		int higher = 16;
		high = text(pillar(ctx, server, 2, higher, false));
		carry(ctx, server, 0, List.of("cobblestone 30"));
		check("ERR NOT_ALLOWED | to get up to the end_crystal at " + high + " and down again would take longer than the 140 seconds of a call with the tools and blocks that "
			+ "you carry | hint=get a pickaxe, which digs end_stone and cobblestone sooner, or dirt or netherrack to stand on, then " + AGAIN,
			mcp.call(ctx, "attack", crystal()), "without a pickaxe");
		remove(ctx, server);
	}

	private static void leavesSomeAlone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String crystal = text(pillar(ctx, server, 2, HIGH, false));
		carry(ctx, server, 0, List.of("dirt 20"));
		server.runCommand("data merge entity @e[type=end_crystal,limit=1] {ShowBottom:0b}");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(80)).stream().noneMatch(EndCrystal::showsBottom));
		check("ERR NOT_ALLOWED | the end_crystal at " + crystal + " was put there by a player | hint=leave it, and go on with something else",
			mcp.call(ctx, "attack", crystal()), "at the end_crystal of a player");
		remove(ctx, server);
		pillar(ctx, server, 2, HIGH, false);
		BlockPos beside = MIDDLE.offset(5, 0, 0);
		summonVillager(ctx, server, beside);
		check("ERR NOT_ALLOWED | the explosion of the end_crystal at " + crystal + " would hurt villager at " + text(beside)
			+ " | hint=call attack again when that is more than 12 blocks away from it", mcp.call(ctx, "attack", crystal()), "at an end_crystal beside a villager");
		removeVillager(ctx, server, beside);
		int carried = server.computeOnServer(s -> count(player(s), "dirt"));
		if (carried != 20) throw new AssertionError("attack at crystals that are not to explode: the player should still have 20 dirt, but has " + carried);
		remove(ctx, server);
	}

	private static JsonObject crystal() {
		JsonObject args = new JsonObject();
		args.addProperty("entity", "end_crystal");
		return args;
	}

	/**
	 * Puts up a pillar with a crystal, as vanilla does in the end ({@code EndSpikeFeature.placeSpike}), and the player in front of it; answers where the crystal begins.
	 *
	 * @param high how many blocks of obsidian are above each other
	 */
	private static BlockPos pillar(ClientGameTestContext ctx, TestServerContext server, int radius, int high, boolean caged) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("effect give @a instant_health 1 10 true");
		BlockPos top = MIDDLE.above(high);
		server.runOnServer(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-radius, 0, -radius), top.offset(radius, -1, radius))) {
				int x = pos.getX() - MIDDLE.getX();
				int z = pos.getZ() - MIDDLE.getZ();
				if (x * x + z * z <= radius * radius + 1) s.overworld().setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
			}
			s.overworld().setBlockAndUpdate(top, Blocks.BEDROCK.defaultBlockState());
		});
		if (caged) server.runCommand("fill -2 " + top.getY() + " " + (top.getZ() - 2) + " 2 " + (top.getY() + 3) + " " + (top.getZ() + 2) + " iron_bars outline");
		if (caged) server.runCommand("fill -1 " + top.getY() + " " + (top.getZ() - 1) + " 1 " + top.getY() + " " + (top.getZ() + 1) + " air");
		server.runCommand("setblock 0 " + top.getY() + " " + top.getZ() + " bedrock");
		BlockPos crystal = top.above();
		server.runCommand("summon end_crystal 0.5 " + crystal.getY() + " " + (crystal.getZ() + 0.5));
		BlockPos corner = top.offset(2, 3, 2);
		ctx.waitFor(mc -> mc.level.getBlockState(top).is(Blocks.BEDROCK) && mc.level.isEmptyBlock(corner) != caged
			&& !mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(crystal)).isEmpty() && mc.player.getHealth() == mc.player.getMaxHealth());
		return crystal;
	}

	private static void remove(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("kill @e[type=end_crystal]");
		server.runCommand("kill @e[type=item]");
		server.runCommand("fill -" + AROUND + " " + FEET + " 1 " + AROUND + " " + (FEET + 26) + " " + (MIDDLE.getZ() + AROUND) + " air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(MIDDLE) && mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(80)).isEmpty());
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("attack " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
