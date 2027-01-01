package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BooleanSupplier;

import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;

/**
 * The player fights the ender dragon, and keeps out of its breath whatever they do. The dragon sits in one place, or is held there while it flies. Vanilla: left alone
 * in the air, it does what chance wants ({@code DragonHoldingPatternPhase}).
 */
public class DragonGameTest implements FabricClientGameTest {
	/** How far the floor reaches from the middle, so that there is room at the distance where the player waits. */
	private static final int HALF = 24;
	/** Where the player begins, at the distance where they wait. */
	private static final BlockPos START = new BlockPos(0, FEET, 18);
	/** Measured: the dragon sits so high above the ground where a player stands who hits its head. */
	private static final double HIGH = FEET + 2.6;
	/** Vanilla: the ids of {@code EnderDragonPhase#HOLDING_PATTERN}, in which it flies in circles, and {@code SITTING_SCANNING}, in which it sits and looks around. */
	private static final int CIRCLES = 0;
	private static final int LOOKS_AROUND = 6;
	static final String BREATH = "custom_particle:{type:\"dragon_breath\"},Duration:2000,WaitTime:20,potion_contents:{custom_effects:[{id:\"instant_damage\",amplifier:1}]}";
	private static final String WON = " hint=\"the end_portal in the middle opens a few seconds after its death: look for it with get_surroundings\"";
	private static final String GET_STATUS = " | hint=call get_status until it no longer says fighting=true or escaping=true, then call get_surroundings and go on";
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
			keepsAwayFromItsHeadWhenItBreathes(ctx, server, mcp);
			makesAPathAroundItsHead(ctx, server, mcp);
			fightsWhatElseAttacks(ctx, server, mcp);
			shootsAtTheOneThatFlies(ctx, server, mcp);
			getsOutOfTheWayOfOneThatCharges(ctx, server, mcp);
			getsOutOfTheWayDuringAnAction(ctx, server, mcp);
			getsAsideAsFarAsThereIsRoom(ctx, server, mcp);
			stopsBehindTheShieldWithoutRoom(ctx, server, mcp);
			keepsTheShieldForWhatKills(ctx, server, mcp);
			goesAwayWithTooLittleHealth(ctx, server, mcp);
			doesNotStopBesideOneThatFlies(ctx, server, mcp);
			refusesWhatIsOfNoUse(ctx, server, mcp);
			saysWhereItLandsWithoutAWay(ctx, server, mcp);
			walksOutOfBreathWhileTheAiThinks(ctx, server, mcp);
			walksOutOfBreathDuringAnAction(ctx, server, mcp);
			getsAwayBeforeAFireballLands(ctx, server, mcp);
			takesTheShortWayOutFarFromTheDragon(ctx, server, mcp);
			saysWhenThereIsNoWayOutOfBreath(ctx, server, mcp);
			leavesThePlayerWhereBreathDoesNothing(ctx, server, mcp);
		}
	}

	/** Its head and its neck would hurt whoever touches them. */
	private static void hitsTheOneThatSits(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		check("OK killed=ender_dragon with=iron_sword health=20" + WON, attackQuiet(ctx, server, mcp, false), "that sits");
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
		check("OK killed=ender_dragon with=iron_sword health=20" + WON, attackQuiet(ctx, server, mcp, false), "with its breath in front of it");
		removeMobs(ctx, server);
	}

	/** Its cloud comes where they stand and hit it, after 4 hits, and it dies from the 8th. The armor is for the breath, which can hurt them more than once on the way out. */
	private static void keepsAwayFromItsHeadWhenItBreathes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		server.runCommand("item replace entity @a armor.chest with iron_chestplate");
		server.runCommand("item replace entity @a armor.legs with iron_leggings");
		sits(ctx, server, 48);
		var fight = mcp.send("attack", dragon(false));
		boolean[] breathed = {false};
		while (!fight.isDone()) {
			breathed[0] |= ctx.computeOnClient(mc -> !clouds(mc.level.getEntitiesOfClass(AreaEffectCloud.class, ALL)).isEmpty());
			// Vanilla: the breath is magic, and only its head and its neck hit like a mob (EnderDragon.hurt).
			if (server.computeOnServer(s -> player(s).getLastDamageSource() != null && player(s).getLastDamageSource().is(DamageTypes.MOB_ATTACK))) {
				throw new AssertionError("the player has run into the head of the dragon");
			}
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "attack", fight);
		if (!breathed[0] || !reply.startsWith("OK killed=ender_dragon with=iron_sword health=")) throw new AssertionError("a dragon that breathes, " + breathed[0] + ": " + reply);
		removeMobs(ctx, server);
	}

	/**
	 * Straight on they would run into its head, which takes 10 health each time. It looks the same way all the time, because otherwise it turns to the player, and its
	 * head comes to them.
	 */
	private static void makesAPathAroundItsHead(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		sits(ctx, server, 200);
		BlockPos behind = new BlockPos(START.getX(), FEET, -START.getZ());
		var path = mcp.send("make_path", target(behind));
		while (!path.isDone()) {
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, ALL).forEach(dragon -> {
				dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
				dragon.setYRot(180);
				dragon.yRotA = 0;
			}));
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "make_path", path);
		float health = server.computeOnServer(s -> player(s).getHealth());
		if (!reply.startsWith("OK pos=" + text(behind) + " ") || health != 20) throw new AssertionError("make_path past a dragon that sits, with health=" + health + ": " + reply);
		removeMobs(ctx, server);
	}

	private static void fightsWhatElseAttacks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		summon(ctx, server, "husk", START.north(4), "IsBaby:0b,Health:5f");
		String reply = attackQuiet(ctx, server, mcp, false);
		if (!reply.startsWith("OK killed=ender_dragon also=husk with=iron_sword health=")) throw new AssertionError("a dragon beside a husk: " + reply);
		removeMobs(ctx, server);
	}

	private static void shootsAtTheOneThatFlies(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword", "bow", "arrow"));
		// Vanilla: a fully drawn bow takes at least 6 where a hit counts in full, and at most 3.5 elsewhere. So the only arrow has to hit its neck or its head.
		summonDragon(ctx, server, 5, 0, HIGH + 12, -8, CIRCLES);
		var fight = mcp.send("attack", dragon(false));
		hold(ctx, server, new Vec3(0, HIGH + 12, -8), fight::isDone);
		check("OK killed=ender_dragon with=bow health=20" + WON, mcp.await(ctx, "attack", fight), "that flies");
		removeMobs(ctx, server);
	}

	/** While the AI thinks, they go away from where it flies and come back, and the shield that they carry stays as it was. */
	private static void getsOutOfTheWayOfOneThatCharges(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		server.runCommand("item replace entity @a weapon.offhand with shield");
		HudFrames.begin(ctx);
		charges(ctx, server, START, 80);
		HudFrames.expect(ctx, "AI: getting out of the dragon's way");
		ctx.waitFor(mc -> mc.player.position().distanceTo(Vec3.atBottomCenterOf(START)) < 1);
		checkUntouched(server, "that has charged");
	}

	/** The same on their way toward it, which they finish afterwards. */
	private static void getsOutOfTheWayDuringAnAction(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		var walk = mcp.send("goto", GotoDriver.target(START.getX() - 20, FEET, START.getZ()));
		charges(ctx, server, START, 80);
		check("OK pos=" + (START.getX() - 20) + "," + FEET + "," + START.getZ(), mcp.await(ctx, "goto", walk), "that has charged during a walk");
		checkUntouched(server, "that has charged during a walk");
		server.runCommand("item replace entity @a weapon.offhand with air");
	}

	/**
	 * On a beam that ends where one of its wings still touches them. Its head, its neck and the other wing do not get there. They have so little health left that they
	 * need their shield: without armor its head and a wing take 15.
	 */
	private static void getsAsideAsFarAsThereIsRoom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		server.runCommand("item replace entity @a weapon.offhand with shield");
		BlockPos top = START.above(10);
		String beam = "fill -1 " + (top.getY() - 1) + " " + (top.getZ() - 7) + " 1 " + (top.getY() - 1) + " " + top.getZ() + " ";
		server.runCommand(beam + "stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(top.below()));
		GotoDriver.teleport(ctx, server, top.getX(), top.getY(), top.getZ());
		server.runCommand("damage @p 8 generic");
		ctx.waitFor(mc -> mc.player.getHealth() == 12);
		charges(ctx, server, top, 80);
		float health = server.computeOnServer(s -> player(s).getHealth());
		int wear = server.computeOnServer(s -> player(s).getOffhandItem().getDamageValue());
		// Measured: one wing takes 54 from the shield there, and where they were all of its parts together take 212.
		if (health != 12 || wear > 100) throw new AssertionError("they should go to where only a wing touches them: health=" + health + ", wear of the shield " + wear);
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		server.runCommand("item replace entity @a weapon.offhand with air");
		server.runCommand(beam + "air");
	}

	/** On a single block there is nowhere to go. It is so high above the floor that they would die where its wings throw them down, with all of their health. */
	private static void stopsBehindTheShieldWithoutRoom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		server.runCommand("item replace entity @a weapon.offhand with shield");
		BlockPos top = START.above(30);
		place(ctx, server, top.below(), "stone");
		GotoDriver.teleport(ctx, server, top.getX(), top.getY(), top.getZ());
		HudFrames.begin(ctx);
		charges(ctx, server, top, 80);
		HudFrames.expect(ctx, "AI: raising the shield");
		Vec3 stands = ctx.computeOnClient(mc -> mc.player.position());
		float health = server.computeOnServer(s -> player(s).getHealth());
		if (health != 20 || stands.distanceTo(Vec3.atBottomCenterOf(top)) > 0.1) {
			throw new AssertionError("behind a shield a dragon that flies past should do nothing to the player, but they are at " + stands + " with health=" + health);
		}
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		server.runCommand("item replace entity @a weapon.offhand with air");
		place(ctx, server, top.below(), "air");
	}

	/** One that comes from so near that they do not get out of its way, on the floor, where its wings throw them nowhere. */
	private static void keepsTheShieldForWhatKills(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		server.runCommand("item replace entity @a weapon.offhand with shield");
		BlockPos middle = new BlockPos(0, FEET, 0);
		GotoDriver.teleport(ctx, server, middle.getX(), middle.getY(), middle.getZ());
		charges(ctx, server, middle, 20);
		float health = server.computeOnServer(s -> player(s).getHealth());
		int wear = server.computeOnServer(s -> player(s).getOffhandItem().getDamageValue());
		if (health == 20 || wear != 0) throw new AssertionError("they should take what does not kill them without their shield: health=" + health + ", wear of the shield " + wear);
		server.runCommand("item replace entity @a weapon.offhand with air");
	}

	/**
	 * One comes from the side and flies straight on, above somebody who stands there and one block beside them, so low that its wings and its head would touch them.
	 * To get out of its way, they need 40 ticks, and it is foretold a little faster than it is, so it has to begin twice as {@code far} away for that.
	 */
	private static void charges(ClientGameTestContext ctx, TestServerContext server, BlockPos at, int far) {
		Vec3 above = Vec3.atBottomCenterOf(at.above(2).south());
		summonDragon(ctx, server, 200, above.x - far, above.y, above.z, CIRCLES);
		for (int x = -far; x <= 30; x++) {
			Vec3 place = above.add(x, 0, 0);
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, ALL.inflate(64)).forEach(dragon -> put(dragon, place)));
			ctx.waitTick();
		}
		removeMobs(ctx, server);
	}

	private static void checkUntouched(TestServerContext server, String what) {
		float health = server.computeOnServer(s -> player(s).getHealth());
		int wear = server.computeOnServer(s -> player(s).getOffhandItem().getDamageValue());
		if (health != 20 || wear != 0) throw new AssertionError("a dragon " + what + " touched the player: health=" + health + ", wear of the shield " + wear);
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
		summonDragon(ctx, server, 200, near.x, near.y, near.z, CIRCLES);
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
			+ " shoot with entity=end_crystal; without a bow, or where no arrow gets to it, call attack with entity=end_crystal; when none is left, call attack again. To fight it all"
			+ " the same, although it may kill you, call attack again with anyway=true",
			attack(ctx, mcp), "that is healed");
		server.runCommand("kill @e[type=end_crystal]");
		ctx.waitFor(mc -> mc.level.getEntities(mc.player, ALL, one -> one.getType().toString().contains("end_crystal")).isEmpty());
		server.runCommand("damage @p 8 generic");
		ctx.waitFor(mc -> mc.player.getHealth() == 12);
		String reply = attack(ctx, mcp);
		if (!reply.startsWith("ERR NOT_ALLOWED | the ender_dragon can take 16 health at once from you with what you wear, and you have 12 | hint=")) {
			throw new AssertionError("with 12 health: " + reply);
		}
		check("OK killed=ender_dragon with=iron_sword health=12" + WON, attackQuiet(ctx, server, mcp, true), "anyway");
		removeMobs(ctx, server);
	}

	/** On a block of their own. */
	private static void saysWhereItLandsWithoutAWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("iron_sword"));
		sits(ctx, server, 30);
		server.runCommand("setblock 0 " + Y + " 40 stone");
		GotoDriver.teleport(ctx, server, 0, FEET, 40);
		check("ERR CANNOT_REACH | the ender_dragon lands at 0," + FEET + ",0, and there is no way from here to near that | hint=go within 19 blocks of it with goto, then"
			+ " call attack again", attack(ctx, mcp), "without a way");
		GotoDriver.teleport(ctx, server, 0, FEET, 18);
		removeMobs(ctx, server);
	}

	/** Vanilla: a cloud does nothing in its first second. */
	private static void walksOutOfBreathWhileTheAiThinks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		breathe(ctx, server, 0.5, 18.5, 3);
		ctx.waitTicks(100);
		check("ERR ATTACKED | you have been in the breath of the ender_dragon | hint=call get_status to see how it went, then go on", mcp.call(ctx, "goto", target(START)),
			"after getting out of breath");
		expectOut(mcp.call(ctx, "get_status"), "while the AI thinks");
		// Vanilla: it grows to 7 blocks when it comes from a fireball.
		double away = ctx.computeOnClient(mc -> Math.hypot(mc.player.getX() - 0.5, mc.player.getZ() - 18.5));
		if (away < 7) throw new AssertionError("the player is only " + away + " blocks away from the middle of the cloud, which grows");
		removeMobs(ctx, server);
	}

	private static void walksOutOfBreathDuringAnAction(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("golden_apple"));
		JsonObject apple = new JsonObject();
		apple.addProperty("item", "golden_apple");
		var eating = mcp.send("eat", apple);
		ctx.waitTicks(3);
		breathe(ctx, server, 0.5, 18.5, 3);
		check("ERR ATTACKED | the ender_dragon breathed at you while eating golden_apple; you are getting out of its breath" + GET_STATUS, mcp.await(ctx, "eat", eating), "while eating");
		check("ERR ATTACKED | you are getting out of the breath of the ender_dragon" + GET_STATUS, mcp.call(ctx, "goto", target(START)), "on the way out");
		expectOut(mcp.call(ctx, "get_status"), "during an action");
		removeMobs(ctx, server);
	}

	/** Vanilla: it would leave its cloud right at whoever is within 4 blocks of where it hits. */
	private static void getsAwayBeforeAFireballLands(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		server.runCommand("summon dragon_fireball 0.5 " + (FEET + 20) + " -11.5 {Motion:[0d,-0.55d,0.83d]}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(DragonFireball.class, ALL).isEmpty());
		ctx.waitFor(mc -> !clouds(mc.level.getEntitiesOfClass(AreaEffectCloud.class, ALL)).isEmpty(), 200);
		double away = ctx.computeOnClient(mc -> clouds(mc.level.getEntitiesOfClass(AreaEffectCloud.class, ALL)).getFirst().position().subtract(mc.player.position()).horizontalDistance());
		if (away < 4) throw new AssertionError("the fireball has left its cloud " + away + " blocks away from the player");
		expectOut(mcp.call(ctx, "get_status"), "before a fireball lands");
		removeMobs(ctx, server);
	}

	/** Somebody who shoots at the end crystals is not to be led to the middle. */
	private static void takesTheShortWayOutFarFromTheDragon(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -9 " + Y + " " + (HALF + 1) + " 9 " + Y + " 60 stone");
		begin(ctx, server, mcp, List.of());
		GotoDriver.teleport(ctx, server, 0, FEET, 45);
		sits(ctx, server, 200);
		breathe(ctx, server, 0.5, 45.5, 3);
		ctx.waitTicks(100);
		expectOut(mcp.call(ctx, "get_status"), "far from the dragon");
		double walked = ctx.computeOnClient(mc -> Math.hypot(mc.player.getX() - 0.5, mc.player.getZ() - 45.5));
		if (walked < 7 || walked > 10) throw new AssertionError("far from the dragon the player has walked " + walked + " blocks out of its breath");
		removeMobs(ctx, server);
	}

	/** On a block of their own. */
	private static void saysWhenThereIsNoWayOutOfBreath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		server.runCommand("setblock 0 " + Y + " -45 stone");
		GotoDriver.teleport(ctx, server, 0, FEET, -45);
		// What hurts them would push them off the block.
		server.runCommand("attribute @p knockback_resistance base set 1");
		server.runCommand("effect give @a resistance 60 10 true");
		breathe(ctx, server, 0.5, -44.5, 3);
		// Long enough to look more than once.
		ctx.waitTicks(50);
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\n- attacked by=ender_dragon with=dragon_breath way_out=false hint=\"get out of the breath with make_path\"")
			|| told.indexOf("dragon_breath") != told.lastIndexOf("dragon_breath")) throw new AssertionError("without a way out of breath: " + told);
		if (!ctx.computeOnClient(mc -> mc.player.onGround())) throw new AssertionError("without a way out of breath the player should stay on the block");
		server.runCommand("attribute @p knockback_resistance base reset");
		removeMobs(ctx, server);
		server.runCommand("effect clear @a");
	}

	private static void leavesThePlayerWhereBreathDoesNothing(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		gameMode(ctx, server, GameType.CREATIVE);
		breathe(ctx, server, 0.5, 18.5, 3);
		ctx.waitTicks(40);
		String told = mcp.call(ctx, "get_status");
		if (told.contains("attacked") || ctx.computeOnClient(mc -> mc.player.getZ()) != 18.5) throw new AssertionError("in creative mode the player gets out of breath: " + told);
		gameMode(ctx, server, GameType.SURVIVAL);
		removeMobs(ctx, server);
	}

	private static List<AreaEffectCloud> clouds(List<AreaEffectCloud> clouds) {
		return clouds.stream().filter(cloud -> cloud.getRadius() > 0).toList();
	}

	private static void expectOut(String told, String when) {
		if (!told.matches("(?s).*\n- attacked by=ender_dragon with=dragon_breath out=true pos=\\S+ health=20")) throw new AssertionError("out of breath " + when + ": " + told);
	}

	/** Puts the player at the distance where they wait. */
	private static void begin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items) {
		carry(ctx, server, 0, items);
		GotoDriver.teleport(ctx, server, START.getX(), FEET, START.getZ());
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
		mcp.call(ctx, "get_status");
	}

	/** One that sits in the middle, with its head towards the player. */
	private static void sits(ClientGameTestContext ctx, TestServerContext server, int health) {
		summonDragon(ctx, server, health, 0.5, HIGH, 0.5, LOOKS_AROUND);
	}

	private static void summonDragon(ClientGameTestContext ctx, TestServerContext server, int health, double x, double y, double z, int phase) {
		server.runCommand("summon ender_dragon " + x + " " + y + " " + z + " {Rotation:[180f,0f],Health:" + health + "f,DragonPhase:" + phase + "}");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(EnderDragon.class, ALL).stream().anyMatch(dragon -> dragon.getHealth() == health
			&& dragon.getPhaseManager().getCurrentPhase().getPhase().getId() == phase));
	}

	/**
	 * Holds it in one place as it flies, until an arrow has killed it or the fight is over. The player sees it from the side, where its body, its neck and its head
	 * lie beside each other, and none of them is in the way to another. It is after something straight ahead, because its neck bends when it wants to turn. The player is
	 * told that it flies in circles, or they would get out of the way of its charge.
	 */
	private static void hold(ClientGameTestContext ctx, TestServerContext server, Vec3 place, BooleanSupplier over) {
		while (!over.getAsBoolean() && server.computeOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, ALL).stream().anyMatch(dragon -> dragon.getHealth() > 1))) {
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, ALL).forEach(dragon -> {
				put(dragon, place);
				dragon.getEntityData().set(EnderDragon.DATA_PHASE, CIRCLES);
			}));
			ctx.waitTick();
		}
	}

	private static void put(EnderDragon dragon, Vec3 place) {
		dragon.getPhaseManager().setPhase(EnderDragonPhase.CHARGING_PLAYER);
		dragon.getPhaseManager().getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(place.add(50, 0, 0));
		dragon.setDeltaMovement(Vec3.ZERO);
		dragon.setYRot(90);
		dragon.setPos(place);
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

	/** The whole fight with a dragon that looks around all the time, so that it neither breathes nor takes off. */
	private static String attackQuiet(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean anyway) {
		var fight = mcp.send("attack", dragon(anyway));
		while (!fight.isDone()) {
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(EnderDragon.class, ALL).stream().filter(dragon -> dragon.getHealth() > 1)
				.forEach(dragon -> dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING)));
			ctx.waitTick();
		}
		return mcp.await(ctx, "attack", fight);
	}

	private static String attack(ClientGameTestContext ctx, McpTestClient mcp) {
		return mcp.call(ctx, "attack", dragon(false));
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("attack on a dragon " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
