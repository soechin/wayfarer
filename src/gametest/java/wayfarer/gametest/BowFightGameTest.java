package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.dropLoot;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.MobScene.widen;

/** In a fight, the player takes the bow for those to which there is no way, and for no other. */
public class BowFightGameTest implements FabricClientGameTest {
	private static final BlockPos FAR = new BlockPos(0, FEET, -9);
	/** On a pillar. */
	private static final BlockPos TOP = FAR.above(5);
	private static final List<String> ARMED = List.of("stone_sword", "bow", "arrow 20");
	/** Longer than any of this takes. */
	private static final int LONG = 600;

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
			// The replies tell the health.
			server.runCommand("gamerule natural_health_regeneration false");
			widen(ctx, server);
			fightsByHandWhereThereIsAWay(ctx, server, mcp);
			sendsTheAiToACalmMobFarAway(ctx, server, mcp);
			server.runCommand("fill 0 " + FEET + " -9 0 " + (FEET + 4) + " -9 stone");
			ctx.waitFor(mc -> !mc.level.isEmptyBlock(TOP.below()));
			shootsBackAtAnArcherOnAPillar(ctx, server, mcp);
			hidesWhenItWouldNotLiveToKillIt(ctx, server, mcp);
			shootsACalmMobThatItIsToAttack(ctx, server, mcp);
			refusesWhatWouldKillIt(ctx, server, mcp);
			sparesWhatIsInTheWay(ctx, server, mcp);
			shootsAGhast(ctx, server, mcp);
			fightsWhatComesBesideByHand(ctx, server, mcp);
			goesOnWithoutTheBowWhenItBreaks(ctx, server, mcp);
			fightsWhatComesDownByHand(ctx, server, mcp);
			hitsWhatMoves(ctx, server, mcp);
			sendsTheAiTheLongWayRound(ctx, server, mcp);
		}
	}

	private static void fightsByHandWhereThereIsAWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "skeleton", FAR, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		shootAtThePlayer(server);
		checkFight(ctx, mcp, "- attacked by=skeleton killed=skeleton with=stone_sword health=19");
		expectArrows(server, 20, "at one to which there is a way");
		removeMobs(ctx, server);
	}

	/** It is on the same floor, farther away than the player goes in a fight. */
	private static void sendsTheAiToACalmMobFarAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "husk", new BlockPos(0, FEET, -28), "NoAI:1b,IsBaby:0b");
		checkAttack(ctx, mcp, "husk", "ERR CANNOT_REACH \\| .*");
		expectArrows(server, 20, "at one to which the player can walk");
		removeMobs(ctx, server);
	}

	private static void shootsBackAtAnArcherOnAPillar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		shootAtThePlayer(server);
		checkFight(ctx, mcp, "- attacked by=skeleton killed=skeleton with=bow health=19");
		removeMobs(ctx, server);
	}

	/** A wall is beside the player. */
	private static void hidesWhenItWouldNotLiveToKillIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("fill 2 " + FEET + " -1 5 " + (FEET + 3) + " -1 stone");
		server.runCommand("damage @p 12 generic");
		ctx.waitFor(mc -> mc.player.getHealth() == 8 && !mc.level.isEmptyBlock(new BlockPos(5, FEET + 3, -1)));
		// Vanilla: whoever has just been hurt is not hurt again for half a second.
		ctx.waitTicks(20);
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		shootAtThePlayer(server);
		checkFight(ctx, mcp, "- attacked by=skeleton stopped=out_of_reach with=stone_sword health=7");
		expectArrows(server, 20, "when it would cost too much health");
		removeMobs(ctx, server);
		server.runCommand("fill 2 " + FEET + " -1 5 " + (FEET + 3) + " -1 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(5, FEET + 3, -1)));
	}

	/** It has not noticed the player. */
	private static void shootsACalmMobThatItIsToAttack(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "husk", TOP, "NoAI:1b,IsBaby:0b");
		checkAttack(ctx, mcp, "husk", "OK killed=husk pos=" + BlockScene.text(TOP) + " with=bow health=20\n.*");
		removeMobs(ctx, server);
	}

	private static void refusesWhatWouldKillIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "blaze", TOP.above(3), "NoAI:1b,NoGravity:1b");
		checkAttack(ctx, mcp, "blaze", "ERR NOT_ALLOWED \\| fighting the blaze with bow could cost you 2\\d health, and you have 20 \\| .*");
		expectArrows(server, 20, "at one that would kill them");
		removeMobs(ctx, server);
	}

	/** A calm zombified piglin is between them, which would be angry with the player when an arrow hits it. */
	private static void sparesWhatIsInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "husk", TOP, "NoAI:1b,IsBaby:0b");
		BlockPos between = new BlockPos(0, FEET + 3, -5);
		summon(ctx, server, "zombified_piglin", between, "NoAI:1b,NoGravity:1b,IsBaby:0b,attributes:[{id:scale,base:2}]");
		checkAttack(ctx, mcp, "husk", "ERR CANNOT_REACH \\| .*");
		expectArrows(server, 20, "with a calm mob in the way");
		removeMobs(ctx, server);
	}

	private static void shootsAGhast(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		BlockPos high = new BlockPos(0, FEET + 12, -20);
		summon(ctx, server, "ghast", high, "NoAI:1b");
		checkAttack(ctx, mcp, "ghast", "OK killed=ghast pos=" + BlockScene.text(high) + " with=bow health=20\n.*");
		removeMobs(ctx, server);
	}

	/** While the player shoots at one, another walks up to them. */
	private static void fightsWhatComesBesideByHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("attribute @p max_health base set 100");
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == 100);
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		shootAtThePlayer(server);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		summon(ctx, server, "husk", new BlockPos(0, FEET, 5), "IsBaby:0b,PersistenceRequired:1b");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(TOP).inflate(30), Mob::isAlive).isEmpty(), LONG);
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\\n- stone_sword uses=(?!131)\\d+.*") || !told.contains("- bow uses=38")) {
			throw new AssertionError("the player should have used both the sword and the bow: " + told);
		}
		server.runCommand("attribute @p max_health base reset");
		removeMobs(ctx, server);
	}

	/** It has one use left. */
	private static void goesOnWithoutTheBowWhenItBreaks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("stone_sword", "bow[damage=383]", "arrow 20"));
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		shootAtThePlayer(server);
		checkFight(ctx, mcp, "- attacked by=skeleton stopped=out_of_reach with=none health=19");
		expectArrows(server, 19, "without a bow");
		removeMobs(ctx, server);
	}

	/** After the first arrow, it stands beside its pillar. */
	private static void fightsWhatComesDownByHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("attribute @p max_health base set 100");
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == 100);
		// So it outlives more arrows than fly until then.
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,Health:60f,attributes:[{id:max_health,base:60}],equipment:{mainhand:{id:bow}}");
		shootAtThePlayer(server);
		while (server.computeOnServer(s -> count(player(s), "arrow")) == 20) ctx.waitTick();
		server.runCommand("tp @e[type=skeleton] 3.5 " + FEET + " -8.5");
		checkFight(ctx, mcp, "- attacked by=skeleton killed=skeleton with=stone_sword health=99");
		int left = server.computeOnServer(s -> count(player(s), "arrow"));
		// The player may have drawn the bow again before they saw it come down.
		if (left < 18) throw new AssertionError("the player should not shoot at one that has come down, but has " + left + " of 20 arrows left");
		server.runCommand("attribute @p max_health base reset");
		removeMobs(ctx, server);
	}

	/** From its pillar a bridge leads away from the player to stairs, on a floor so wide that the player does not look for them in a fight. */
	private static void sendsTheAiTheLongWayRound(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("fill -30 " + BlockScene.Y + " -45 30 " + BlockScene.Y + " 15 stone");
		server.runCommand("fill 0 " + TOP.below().getY() + " -30 0 " + TOP.below().getY() + " -10 stone");
		for (int down = 1; down < TOP.getY() - FEET; down++) server.runCommand("setblock 0 " + (TOP.getY() - 1 - down) + " " + (-30 - down) + " stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(30, BlockScene.Y, -45)) && !mc.level.isEmptyBlock(new BlockPos(0, FEET, -34)));
		summon(ctx, server, "husk", TOP, "NoAI:1b,IsBaby:0b");
		checkAttack(ctx, mcp, "husk", "ERR CANNOT_REACH \\| .*");
		expectArrows(server, 20, "at one to which there is a way around");
		removeMobs(ctx, server);
	}

	/**
	 * Clay pigeons: blazes without a will of their own, which the server moves the same way each time. They are so near that an arrow does not stray past them,
	 * so that every one that misses was aimed wrongly. Measured with one that flew at the player: a ghast moves up to 0.26 blocks in a tick.
	 */
	private static void hitsWhatMoves(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		hitsPigeon(ctx, server, mcp, "across", new Vec3(-10, FEET + 6, 11), new Vec3(0.15, 0, 0));
		hitsPigeon(ctx, server, mcp, "fast across", new Vec3(-20, FEET + 6, 9), new Vec3(0.3, 0, 0));
		hitsPigeon(ctx, server, mcp, "toward the player", new Vec3(2, FEET + 8, 14), new Vec3(0, 0, -0.08));
		hitsPigeon(ctx, server, mcp, "up and away", new Vec3(-5, FEET + 5, 7), new Vec3(0.08, 0.04, 0.03));
	}

	private static void hitsPigeon(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String how, Vec3 from, Vec3 perTick) {
		begin(ctx, server, mcp, ARMED);
		BlockPos start = BlockPos.containing(from);
		summon(ctx, server, "blaze", start, "NoAI:1b,NoGravity:1b");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "blaze");
		// Without armor, a player would not live to kill one that has a will of its own.
		args.addProperty("anyway", true);
		var fight = mcp.send("attack", args);
		for (int t = 0; !fight.isDone(); t++) {
			Vec3 now = from.add(perTick.scale(t));
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(Blaze.class, new AABB(start).inflate(60)).forEach(blaze -> blaze.setPos(now)));
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "attack", fight);
		if (!reply.startsWith("OK killed=blaze ") || !reply.contains(" with=bow health=20\n")) throw new AssertionError("a blaze that flies " + how + ": " + reply);
		int shot = 20 - server.computeOnServer(s -> count(player(s), "arrow"));
		// Vanilla: a blaze has 20 health, and an arrow takes 6 or more.
		if (shot > 4) throw new AssertionError("a blaze that flies " + how + " took " + shot + " arrows, so " + (shot - 4) + " or more have missed");
		removeMobs(ctx, server);
	}

	private static void begin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items) {
		server.runCommand("kill @e[type=arrow]");
		carry(ctx, server, 0, items);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
		mcp.call(ctx, "get_status");
	}

	/** Has the skeleton hurt the player with an arrow, which begins the fight. */
	private static void shootAtThePlayer(TestServerContext server) {
		server.runCommand("summon arrow 0.5 " + (FEET + 9) + " -5.5 {pickup:0b}");
		server.runCommand("damage @p 1 arrow by @e[type=arrow,limit=1] from @e[type=skeleton,limit=1]");
	}

	private static void checkAttack(ClientGameTestContext ctx, McpTestClient mcp, String kind, String expected) {
		JsonObject args = new JsonObject();
		args.addProperty("entity", kind);
		String reply = mcp.call(ctx, "attack", args);
		if (!reply.matches("(?s)" + expected)) throw new AssertionError("attack on a " + kind + ": expected " + expected + ", but was " + reply);
	}

	/**
	 * Waits until the player has begun to fight by themselves and has ended it.
	 *
	 * @param event what the AI is told then
	 */
	private static void checkFight(ClientGameTestContext ctx, McpTestClient mcp, String event) {
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		String told = mcp.call(ctx, "get_status");
		if (!told.endsWith("\n" + event)) throw new AssertionError("a look after the fight should tell " + event + ", but told " + told);
	}

	private static void expectArrows(TestServerContext server, int expected, String when) {
		int carried = server.computeOnServer(s -> count(player(s), "arrow"));
		if (carried != expected) throw new AssertionError("the player should not shoot " + when + ", but has " + carried + " of " + expected + " arrows left");
	}
}
