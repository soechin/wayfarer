package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BooleanSupplier;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;

/**
 * The player fights the ender dragon. The dragon hovers in one place, which counts as sitting, or is held there while it
 * flies. Vanilla: left alone, it does what chance wants ({@code DragonHoldingPatternPhase}).
 */
public class DragonGameTest implements FabricClientGameTest {
	/** How far the floor reaches from the middle, so that there is room at the distance where the player waits. */
	private static final int HALF = 24;
	/** Where the player begins, at the distance where they wait. */
	private static final BlockPos START = new BlockPos(0, FEET, 18);
	/** Measured: the dragon sits so high above the ground where a player stands who hits its head. */
	private static final double HIGH = FEET + 2.6;
	private static final String BREATH = "custom_particle:{type:\"dragon_breath\"},Duration:2000,WaitTime:20,potion_contents:{custom_effects:[{id:\"instant_damage\",amplifier:1}]}";
	private static final String WON = " hint=\"the end_portal in the middle opens a few seconds after its death: look for it with get_surroundings\"";
	private static final AABB ALL = new AABB(START).inflate(64);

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
			// The replies tell the health.
			server.runCommand("gamerule natural_health_regeneration false");
			// The dragon breaks blocks that it touches.
			server.runCommand("gamerule mob_griefing false");
			server.runCommand("fill -" + HALF + " " + Y + " -" + HALF + " " + HALF + " " + Y + " " + HALF + " stone");
			ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(HALF, Y, HALF)) && !mc.level.isEmptyBlock(new BlockPos(-HALF, Y, -HALF)));
			hitsTheOneThatSits(ctx, server, mcp);
			keepsOutOfItsBreathMeanwhile(ctx, server, mcp);
			fightsWhatElseAttacks(ctx, server, mcp);
			shootsAtTheOneThatFlies(ctx, server, mcp);
			goesAwayWithTooLittleHealth(ctx, server, mcp);
			doesNotStopBesideOneThatFlies(ctx, server, mcp);
			refusesWhatIsOfNoUse(ctx, server, mcp);
			saysWhereItLandsWithoutAWay(ctx, server, mcp);
		}
	}

	/** Its head and its neck would hurt whoever touches them. */
	private static void hitsTheOneThatSits(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		check("OK killed=ender_dragon with=iron_sword health=20" + WON, attack(ctx, mcp), "that sits");
		removeMobs(ctx, server);
	}

	/** The cloud lies in front of its head, where they would stand otherwise. */
	private static void keepsOutOfItsBreathMeanwhile(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		// Its parts take their places in its first ticks.
		ctx.waitTicks(5);
		Vec3 ahead = ctx.computeOnClient(mc -> {
			EnderDragon dragon = mc.level.getEntitiesOfClass(EnderDragon.class, ALL).getFirst();
			return dragon.head.position().subtract(dragon.position()).horizontal();
		});
		// Vanilla: its middle is 2.5 blocks beyond the head, and it reaches 5 blocks (DragonSittingFlamingPhase).
		Vec3 cloud = ahead.scale(1 + 2.5 / ahead.length()).add(0.5, 0, 0.5);
		breathe(ctx, server, cloud.x, cloud.z, 5);
		check("OK killed=ender_dragon with=iron_sword health=20" + WON, attack(ctx, mcp), "with its breath in front of it");
		removeMobs(ctx, server);
	}

	private static void fightsWhatElseAttacks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		summon(ctx, server, "husk", START.north(4), "IsBaby:0b,Health:5f");
		String reply = attack(ctx, mcp);
		if (!reply.startsWith("OK killed=ender_dragon also=husk with=iron_sword health=")) throw new AssertionError("a dragon beside a husk: " + reply);
		removeMobs(ctx, server);
	}

	private static void shootsAtTheOneThatFlies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword", "bow", "arrow 20"));
		summonDragon(ctx, server, 2, 0, HIGH + 12, -8, 0);
		var fight = mcp.send("attack", dragon(false));
		hold(ctx, server, new Vec3(0, HIGH + 12, -8), fight::isDone);
		check("OK killed=ender_dragon with=bow health=20" + WON, mcp.await(ctx, "attack", fight), "that flies");
		removeMobs(ctx, server);
	}

	/** They lose the health on the way to the dragon, and are thrown up as by its wings, so that there is no way from where they are at that moment. */
	private static void goesAwayWithTooLittleHealth(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 200);
		var fight = mcp.send("attack", dragon(false));
		while (!fight.isDone() && ctx.computeOnClient(mc -> mc.player.getZ() > START.getZ() - 4)) ctx.waitTick();
		server.runCommand("damage @p 10 generic");
		server.runOnServer(s -> {
			// Less than 3 blocks up, from where a fall does not hurt.
			player(s).push(0, 0.7, 0);
			player(s).syncVelocity = true;
		});
		String reply = mcp.await(ctx, "attack", fight);
		if (!reply.matches("ERR NOT_KILLED \\| the ender_dragon still has 200 of its health; you have stopped with health=10, because it can take 16 at once \\| hint=stay 17 to "
			+ "19 blocks away from the middle of the end, .*")) throw new AssertionError("with too little health: " + reply);
		double away = ctx.computeOnClient(mc -> Math.hypot(mc.player.getX() - 0.5, mc.player.getZ() - 0.5));
		if (away < 16.5 || away > 19.5) throw new AssertionError("with too little health they rest " + away + " blocks away from the middle");
		removeMobs(ctx, server);
	}

	/** They would be hit again before the AI can answer. */
	private static void doesNotStopBesideOneThatFlies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		Vec3 near = new Vec3(0, HIGH + 12, 8);
		summonDragon(ctx, server, 200, near.x, near.y, near.z, 0);
		var fight = mcp.send("attack", dragon(false));
		int[] ticks = {0};
		hold(ctx, server, near, () -> {
			if (ticks[0] == 20) server.runCommand("damage @p 10 generic");
			return ticks[0]++ == 80;
		});
		if (fight.isDone()) throw new AssertionError("the call ended with the dragon beside the player: " + mcp.await(ctx, "attack", fight));
		hold(ctx, server, new Vec3(0, HIGH + 12, -20), fight::isDone);
		String reply = mcp.await(ctx, "attack", fight);
		if (!reply.startsWith("ERR NOT_KILLED | the ender_dragon still has 200 of its health; you have stopped with health=10, ")) {
			throw new AssertionError("after it has flown away: " + reply);
		}
		removeMobs(ctx, server);
	}

	private static void refusesWhatIsOfNoUse(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		server.runCommand("summon end_crystal 20 " + FEET + " 20 {ShowBottom:1b}");
		ctx.waitFor(mc -> !mc.level.getEntities(mc.player, ALL, one -> one.getType().toString().contains("end_crystal")).isEmpty());
		check("ERR NOT_ALLOWED | 1 end_crystal on the pillars heal the ender_dragon, so that it gets back what you take from it | hint=with a bow, go to where you see one and call"
			+ " shoot with entity=end_crystal, until none is left; then call attack again. To fight it all the same, although it may kill you, call attack again with anyway=true",
			attack(ctx, mcp), "that is healed");
		server.runCommand("kill @e[type=end_crystal]");
		ctx.waitFor(mc -> mc.level.getEntities(mc.player, ALL, one -> one.getType().toString().contains("end_crystal")).isEmpty());
		server.runCommand("damage @p 8 generic");
		ctx.waitFor(mc -> mc.player.getHealth() == 12);
		String reply = attack(ctx, mcp);
		if (!reply.startsWith("ERR NOT_ALLOWED | the ender_dragon can take 16 health at once from you with what you wear, and you have 12 | hint=")) {
			throw new AssertionError("with 12 health: " + reply);
		}
		check("OK killed=ender_dragon with=iron_sword health=12" + WON, mcp.call(ctx, "attack", dragon(true)), "anyway");
		removeMobs(ctx, server);
	}

	/** On a block of their own. */
	private static void saysWhereItLandsWithoutAWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		server.runCommand("setblock 0 " + Y + " 40 stone");
		GotoDriver.teleport(ctx, server, 0, FEET, 40);
		check("ERR CANNOT_REACH | the ender_dragon lands at 0," + FEET + ",0, and there is no way from here to near that | hint=go within 19 blocks of it with goto or make_path, then"
			+ " call attack again", attack(ctx, mcp), "without a way");
		GotoDriver.teleport(ctx, server, 0, FEET, 18);
		removeMobs(ctx, server);
	}

	private static List<AreaEffectCloud> clouds(List<AreaEffectCloud> clouds) {
		return clouds.stream().filter(cloud -> cloud.getRadius() > 0).toList();
	}

	/** Puts the player at the distance where they wait. */
	private static void begin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items) {
		carry(ctx, server, 0, items);
		GotoDriver.teleport(ctx, server, START.getX(), FEET, START.getZ());
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
		mcp.call(ctx, "get_status");
	}

	/** One that hovers in the middle, with its head towards the player. */
	private static void sits(ClientGameTestContext ctx, TestServerContext server, int health) {
		summonDragon(ctx, server, health, 0.5, HIGH, 0.5, 10);
	}

	/** @param phase vanilla: 0 flies in circles, and 10 hovers ({@code EnderDragonPhase}) */
	private static void summonDragon(ClientGameTestContext ctx, TestServerContext server, int health, double x, double y, double z, int phase) {
		server.runCommand("summon ender_dragon " + x + " " + y + " " + z + " {Rotation:[180f,0f],Health:" + health + "f,DragonPhase:" + phase + "}");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(EnderDragon.class, ALL).stream().anyMatch(dragon -> dragon.getHealth() == health
			&& dragon.getPhaseManager().getCurrentPhase().getPhase().getId() == phase));
	}

	/** Holds it in one place and has it go on flying in circles, until an arrow has killed it or the fight is over. */
	private static void hold(ClientGameTestContext ctx, TestServerContext server, Vec3 place, BooleanSupplier over) {
		while (!over.getAsBoolean() && server.computeOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, ALL).stream().anyMatch(dragon -> dragon.getHealth() > 1))) {
			server.runCommand("data merge entity @e[type=ender_dragon,limit=1] {DragonPhase:0,Motion:[0d,0d,0d]}");
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, ALL).forEach(dragon -> dragon.setPos(place)));
			ctx.waitTick();
		}
	}

	private static void breathe(ClientGameTestContext ctx, TestServerContext server, double x, double z, int radius) {
		server.runCommand("summon area_effect_cloud " + x + " " + FEET + " " + z + " {Radius:" + radius + "f," + BREATH + "}");
		ctx.waitFor(mc -> !clouds(mc.level.getEntitiesOfClass(AreaEffectCloud.class, ALL)).isEmpty());
	}

	private static JsonObject dragon(boolean anyway) {
		JsonObject args = new JsonObject();
		args.addProperty("entity", "ender_dragon");
		args.addProperty("anyway", anyway);
		return args;
	}

	private static String attack(ClientGameTestContext ctx, McpTestClient mcp) {
		return mcp.call(ctx, "attack", dragon(false));
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("attack on a dragon " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
