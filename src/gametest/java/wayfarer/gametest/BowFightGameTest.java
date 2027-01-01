package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.count;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.anger;
import static wayfarer.gametest.MobScene.archers;
import static wayfarer.gametest.MobScene.dropLoot;
import static wayfarer.gametest.MobScene.loose;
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
	/** Vanilla: how long a skeleton draws its bow ({@code RangedBowAttackGoal.tick}). */
	private static final int DRAW = 20;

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
			walksToACalmMobFarAway(ctx, server, mcp);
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
			leavesWhatNothingHurts(ctx, server, mcp);
			fightsWhatComesDownByHand(ctx, server, mcp);
			hitsWhatMoves(ctx, server, mcp);
			stepsAsideFromArrows(ctx, server, mcp);
			raisesTheShieldWhereThereIsNoRoom(ctx, server, mcp);
			hidesWhenItNeverGetsToShoot(ctx, server, mcp);
			leavesTwoAloneThatWouldKillIt(ctx, server, mcp);
			walksTheLongWayRound(ctx, server, mcp);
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
	private static void walksToACalmMobFarAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		BlockPos husk = new BlockPos(0, FEET, -28);
		summon(ctx, server, "husk", husk, "NoAI:1b,IsBaby:0b");
		checkAttack(ctx, mcp, "husk", "OK killed=husk pos=" + BlockScene.text(husk) + " with=stone_sword health=20 .*");
		expectArrows(server, 20, "at one to which the player can walk");
		removeMobs(ctx, server);
	}

	private static void shootsBackAtAnArcherOnAPillar(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		HudFrames.begin(ctx);
		shootAtThePlayer(server);
		checkFight(ctx, mcp, "- attacked by=skeleton killed=skeleton with=bow health=19");
		HudFrames.expect(ctx, "AI: shooting at Skeleton (B to stop)");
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

	/** Nothing hurts the husk, as where a server does not allow it. */
	private static void leavesWhatNothingHurts(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		summon(ctx, server, "husk", TOP, "NoAI:1b,IsBaby:0b,Invulnerable:1b");
		checkAttack(ctx, mcp, "husk", "ERR NOT_KILLED \\| no husk has come into reach \\| .*");
		int left = server.computeOnServer(s -> count(player(s), "arrow"));
		if (left != 17) throw new AssertionError("the player should stop after 3 arrows, but has " + left + " of 20 left");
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
		checkAttack(ctx, mcp, "husk", "ERR NO_PATH \\| .*");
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
	private static void walksTheLongWayRound(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("fill -30 " + BlockScene.Y + " -45 30 " + BlockScene.Y + " 15 stone");
		server.runCommand("fill 0 " + TOP.below().getY() + " -30 0 " + TOP.below().getY() + " -10 stone");
		for (int down = 1; down < TOP.getY() - FEET; down++) server.runCommand("setblock 0 " + (TOP.getY() - 1 - down) + " " + (-30 - down) + " stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(30, BlockScene.Y, -45)) && !mc.level.isEmptyBlock(new BlockPos(0, FEET, -34)));
		summon(ctx, server, "husk", TOP, "NoAI:1b,IsBaby:0b");
		checkAttack(ctx, mcp, "husk", "OK killed=husk pos=" + BlockScene.text(TOP) + " with=stone_sword health=20 .*");
		expectArrows(server, 20, "at one to which there is a way around");
		removeMobs(ctx, server);
	}

	/**
	 * Clay pigeons: blazes without a will of their own, which the server moves the same way each time. They are so near that an arrow does not stray past them,
	 * so that every one that misses was aimed wrongly. Measured with one that flew at the player: a ghast moves up to 0.26 blocks in a tick.
	 */
	private static void hitsWhatMoves(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// Vanilla: a blaze has 20 health, and an arrow takes 6 or more.
		hitsPigeon(ctx, server, mcp, "across", new Vec3(-10, FEET + 6, 11), new Vec3(0.15, 0, 0), 20, 4);
		hitsPigeon(ctx, server, mcp, "fast across", new Vec3(-20, FEET + 6, 9), new Vec3(0.3, 0, 0), 20, 4);
		hitsPigeon(ctx, server, mcp, "toward the player", new Vec3(2, FEET + 8, 14), new Vec3(0, 0, -0.08), 20, 4);
		hitsPigeon(ctx, server, mcp, "up and away", new Vec3(-5, FEET + 5, 7), new Vec3(0.08, 0.04, 0.03), 20, 4);
		// So fast that an arrow misses it which comes a tick too late.
		hitsPigeon(ctx, server, mcp, "across as fast as a dragon", new Vec3(-30, FEET + 6, 9), new Vec3(1, 0, 0), 6, 1);
	}

	private static void hitsPigeon(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String how, Vec3 from, Vec3 perTick,
			int health, int arrows) {
		begin(ctx, server, mcp, ARMED);
		BlockPos start = BlockPos.containing(from);
		summon(ctx, server, "blaze", start, "NoAI:1b,NoGravity:1b,Health:" + health + "f");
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
		if (shot > arrows) throw new AssertionError("a blaze that flies " + how + " took " + shot + " arrows, so " + (shot - arrows) + " or more have missed");
		removeMobs(ctx, server);
	}

	private static void stepsAsideFromArrows(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		winsAgainstAnArcher(ctx, server, mcp, false);
	}

	/** They stand in a hole of one block. */
	private static void raisesTheShieldWhereThereIsNoRoom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("item replace entity @p weapon.offhand with shield");
		server.runCommand("fill -1 " + FEET + " -1 1 " + FEET + " 1 stone");
		server.runCommand("setblock 0 " + FEET + " 0 air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD) && !mc.level.isEmptyBlock(new BlockPos(1, FEET, 1)) && mc.level.isEmptyBlock(new BlockPos(0, FEET, 0)));
		winsAgainstAnArcher(ctx, server, mcp, true);
		server.runCommand("item replace entity @p weapon.offhand with air");
		server.runCommand("fill -1 " + FEET + " -1 1 " + FEET + " 1 air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty() && mc.level.isEmptyBlock(new BlockPos(1, FEET, 1)));
	}

	/**
	 * It outlives so many arrows that it shoots several times meanwhile. It begins to draw its bow a tick later in the draw of the player each time, so that
	 * the player has to stop before they shoot, as they do, and right after it.
	 */
	private static void winsAgainstAnArcher(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean blocks) {
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,Health:100f,attributes:[{id:max_health,base:100}],equipment:{mainhand:{id:bow}}");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "skeleton");
		args.addProperty("anyway", true);
		HudFrames.begin(ctx);
		var fight = mcp.send("attack", args);
		int shot = 0;
		int drawn = 0;
		int blocked = 0;
		boolean raised = false;
		while (!fight.isDone()) {
			int bow = ctx.computeOnClient(mc -> mc.player.getUseItem().is(Items.BOW) ? mc.player.getTicksUsingItem() : 0);
			if (drawn > 0 && ++drawn > DRAW) {
				server.runOnServer(s -> archers(s, TOP).forEach(archer -> loose(archer, player(s))));
				drawn = 0;
				shot++;
			} else if (drawn == 0 && bow == 4 + shot) {
				server.runOnServer(s -> archers(s, TOP).forEach(archer -> archer.startUsingItem(InteractionHand.MAIN_HAND)));
				drawn = 1;
			}
			blocked = ctx.computeOnClient(mc -> mc.player.isBlocking()) ? blocked + 1 : 0;
			raised |= blocked > 0;
			// The server hears of it a tick later.
			if (blocked > 2 && !server.computeOnServer(s -> player(s).isBlocking())) {
				throw new AssertionError("the shield is up for the player, but not for the server, with " + shot + " arrows shot at them");
			}
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "attack", fight);
		if (!reply.matches("(?s)OK killed=skeleton .* with=bow health=20\\b.*")) {
			throw new AssertionError("the player should kill the skeleton without being hit by any of its " + shot + " arrows: " + reply);
		}
		if (shot < 6) throw new AssertionError("the skeleton should shoot several times, but has shot " + shot + " arrows");
		if (raised != blocks) throw new AssertionError(blocks ? "the player should raise the shield" : "the player has no shield to raise");
		HudFrames.expect(ctx, blocks ? "AI: raising the shield" : "AI: stepping aside");
		removeMobs(ctx, server);
	}

	/** Two skeletons shoot so fast that there is never the time to draw the bow. A wall is beside the player. */
	private static void hidesWhenItNeverGetsToShoot(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("attribute @p max_health base set 100");
		server.runCommand("effect give @a instant_health 1 5 true");
		server.runCommand("fill 5 " + FEET + " -1 9 " + (FEET + 3) + " -1 stone");
		server.runCommand("fill 1 " + FEET + " -9 1 " + (FEET + 4) + " -9 stone");
		ctx.waitFor(mc -> mc.player.getHealth() == 100 && !mc.level.isEmptyBlock(new BlockPos(9, FEET + 3, -1)) && !mc.level.isEmptyBlock(TOP.east().below()));
		for (BlockPos top : List.of(TOP, TOP.east())) summon(ctx, server, "skeleton", top, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		int t = 0;
		for (; t < DRAW; t++) {
			shootInTurn(server, t);
			ctx.waitTick();
		}
		server.runCommand("damage @p 1 arrow by @e[type=skeleton,limit=1]");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		for (; !ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput); t++) {
			if (t > LONG) throw new AssertionError("the player should hide");
			shootInTurn(server, t);
			ctx.waitTick();
		}
		String told = mcp.call(ctx, "get_status");
		if (!told.contains("\n- attacked by=skeleton stopped=out_of_reach ")) throw new AssertionError("a look after the fight should tell that they have hidden, but told " + told);
		expectArrows(server, 20, "while an arrow comes every half a second");
		server.runCommand("attribute @p max_health base reset");
		removeMobs(ctx, server);
		server.runCommand("fill 5 " + FEET + " -1 9 " + (FEET + 3) + " -1 air");
		server.runCommand("fill 1 " + FEET + " -9 1 " + (FEET + 4) + " -9 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(9, FEET + 3, -1)) && mc.level.isEmptyBlock(TOP.east().below()));
	}

	/** The player would live to kill one of them, though not both, and there is nothing to hide behind. */
	private static void leavesTwoAloneThatWouldKillIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, ARMED);
		server.runCommand("fill 1 " + FEET + " -9 1 " + (FEET + 4) + " -9 stone");
		// There is no floor beside the pillars, where they would be out of sight.
		BlockPos gone = TOP.below(6);
		server.runCommand("fill -12 " + gone.getY() + " -30 12 " + gone.getY() + " -5 air");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(TOP.east().below()) && mc.level.isEmptyBlock(gone));
		for (BlockPos top : List.of(TOP, TOP.east())) {
			summon(ctx, server, "skeleton", top, "NoAI:1b,equipment:{mainhand:{id:bow}}");
			anger(ctx, server, top);
		}
		shootAtThePlayer(server);
		checkFight(ctx, mcp, "- attacked by=skeleton stopped=out_of_reach with=stone_sword health=19");
		server.runOnServer(s -> archers(s, TOP).forEach(archer -> archer.startUsingItem(InteractionHand.MAIN_HAND)));
		// Longer than until the player looks whether they can fight them now.
		ctx.waitTicks(300);
		String told = mcp.call(ctx, "get_status");
		if (told.contains("attacked by")) throw new AssertionError("the player should not begin another fight with two skeletons that would kill them, but told " + told);
		expectArrows(server, 20, "at two that would kill them");
		removeMobs(ctx, server);
		server.runCommand("fill 1 " + FEET + " -9 1 " + (FEET + 4) + " -9 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(TOP.east().below()));
		widen(ctx, server);
	}

	/** Has the skeletons, which have no will of their own, draw their bows and shoot one after the other, each as soon as it has shot. */
	private static void shootInTurn(TestServerContext server, int tick) {
		server.runOnServer(s -> {
			List<Skeleton> archers = archers(s, TOP);
			for (int i = 0; i < archers.size(); i++) {
				if ((tick + i * DRAW / archers.size()) % DRAW != 0) continue;
				if (archers.get(i).isUsingItem()) loose(archers.get(i), player(s));
				archers.get(i).startUsingItem(InteractionHand.MAIN_HAND);
			}
		});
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
