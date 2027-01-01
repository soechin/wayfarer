package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.Nearby;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.nav.Motion;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.anger;
import static wayfarer.gametest.MobScene.attackAsItComes;
import static wayfarer.gametest.MobScene.dropLoot;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.MobScene.widen;

/** How the player moves in a fight, on a field that is large enough for it. */
public class FightMovesGameTest implements FabricClientGameTest {
	private static final BlockPos NEAR = new BlockPos(0, FEET, 3);
	private static final BlockPos FAR = new BlockPos(0, FEET, -9);
	/** Where an archer stands to which there is no way. */
	private static final BlockPos ON_PILLAR = FAR.above(5);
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
			// A creeper that explodes leaves the floor as it is.
			server.runCommand("gamerule mob_griefing false");
			widen(ctx, server);
			foreseesHowSoulSandSlows(ctx, server);
			backsOffFromACreeper(ctx, server, mcp);
			holdsOutUntilACreeperHasExploded(ctx, server, mcp);
			keepsOffWhatIsHardlyPushed(ctx, server, mcp);
			goesToAnArcher(ctx, server, mcp);
			getsDownFromAStalagmite(ctx, server, mcp);
			hidesFromAnArcherItCannotGetTo(ctx, server, mcp);
			hidesFromAnArcherThatDoesNotSeeItYet(ctx, server, mcp);
			leavesWhatLiesBeforeAnArcher(ctx, server, mcp);
			waitsOnlyOnceForWhatDoesNotCome(ctx, server, mcp);
			getsDownToWhatIsBelow(ctx, server, mcp, "husk", 20, 2, 7, 12);
			// The husk is below the floor on which the player stands, and there is only one row of blocks to land on.
			getsDownToWhatIsBelow(ctx, server, mcp, "husk", 20, 2, 2, 7);
			getsDownToAHoglinOnALedge(ctx, server, mcp);
			walksOutOfVines(ctx, server, mcp);
			walksOffALadder(ctx, server, mcp);
			getsAwayFromAnAngryPiglin(ctx, server, mcp);
			fightsBehindTheShieldOnAStairway(ctx, server, mcp);
			fightsInADoorway(ctx, server, mcp);
			goesThroughADoorway(ctx, server, mcp);
			knowsThatALeafIsInTheWay(ctx, server, mcp);
		}
	}

	/** How the player will slide on, on stone and on soul sand, has to be how they do. */
	private static void foreseesHowSoulSandSlows(ClientGameTestContext ctx, TestServerContext server) {
		slidesAsForeseen(ctx, server);
		server.runCommand("fill -1 " + (FEET - 1) + " -8 1 " + (FEET - 1) + " 0 soul_sand");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET - 1, 0)).is(Blocks.SOUL_SAND));
		slidesAsForeseen(ctx, server);
		server.runCommand("fill -1 " + (FEET - 1) + " -8 1 " + (FEET - 1) + " 0 stone");
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(1, FEET - 1, 0)).is(Blocks.STONE));
	}

	/** They look north. */
	private static void slidesAsForeseen(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("tp @a 0.5 " + FEET + " 0.5 180 0");
		ctx.waitTicks(5);
		ctx.getInput().holdKey(options -> options.keyUp);
		ctx.waitTicks(5);
		ctx.getInput().releaseKey(options -> options.keyUp);
		ctx.waitTick();
		Motion before = ctx.computeOnClient(mc -> PlayerMotion.of(mc.player));
		ctx.waitTick();
		Motion after = ctx.computeOnClient(mc -> PlayerMotion.of(mc.player));
		if (before.vz() > -0.005) throw new AssertionError("the player should slide on, but was " + before);
		if (Math.abs(after.vz() - before.vz() * before.keep()) > 1e-4) throw new AssertionError("the player should keep " + before.keep() + " of " + before + ", but was " + after);
	}

	/**
	 * The player hits it, gets away from it while it swells, and comes back when it does not any more. If it explodes nevertheless, they are too
	 * far away for it to hurt them.
	 */
	private static void backsOffFromACreeper(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("stone_sword"));
		String reply = attackAsItComes(ctx, server, mcp, "creeper", FAR, "PersistenceRequired:1b");
		if (!reply.startsWith("OK killed=creeper ") && !reply.startsWith("ERR NOT_KILLED | the creeper has blown up")) {
			throw new AssertionError("attack on a creeper: " + reply);
		}
		if (ctx.computeOnClient(mc -> mc.player.getHealth() < mc.player.getMaxHealth())) throw new AssertionError("the creeper should not have hurt the player");
		removeMobs(ctx, server);
	}

	/**
	 * In a gully without a way out, before a creeper that no hit kills. Alone, it begins to swell so long after a hit that they have waited for a whole round
	 * before it explodes, but they are in no hurry. With a husk that is worth a hit, they see that there is no time for one more.
	 */
	private static void holdsOutUntilACreeperHasExploded(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -2 " + FEET + " -5 2 " + (FEET + 3) + " 2 stone");
		server.runCommand("fill 0 " + FEET + " -3 0 " + (FEET + 1) + " 0 air");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(2, FEET + 3, 2)) && mc.level.isEmptyBlock(new BlockPos(0, FEET, 0)));
		for (boolean husk : new boolean[] {false, true}) {
			// Measured: with the old rules, the player was hurt when it began to swell 8 to 11 ticks after a hit, and beside the husk after 9.
			for (int after = 8; after <= 10; after++) holdsOut(ctx, server, mcp, husk, after);
		}
		server.runCommand("fill -2 " + FEET + " -5 2 " + (FEET + 3) + " 2 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(2, FEET + 3, 2)));
	}

	/** @param after how many ticks after a hit of the player the creeper begins to swell */
	private static void holdsOut(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean husk, int after) {
		begin(ctx, server, mcp, List.of("stone_sword"));
		server.runCommand("item replace entity @a weapon.offhand with shield");
		BlockPos far = new BlockPos(0, FEET, -3);
		BlockPos hit = husk ? far.south() : far;
		String still = "NoAI:1b,Health:200f,attributes:[{id:max_health,base:200}]";
		summon(ctx, server, "creeper", far, still);
		if (husk) summon(ctx, server, "husk", hit, still + ",IsBaby:0b");
		anger(ctx, server, hit);
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(hit)).stream().anyMatch(mob -> mob.hurtTime == mob.hurtDuration - 1));
		ctx.waitTicks(after);
		server.runCommand("data merge entity @e[type=creeper,limit=1] {ignited:1b}");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Creeper.class, new AABB(far)).isEmpty());
		// Vanilla: the health comes after the explosion.
		ctx.waitTicks(3);
		float health = ctx.computeOnClient(mc -> mc.player.getHealth());
		if (health < 20) throw new AssertionError("the shield should have stopped the explosion, " + after + " ticks after a hit, with a husk: " + husk + ", but the health was " + health);
		removeMobs(ctx, server);
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput);
	}

	/** Vanilla: a hoglin feels only 0.4 of a push, and comes nearly as fast as the player walks. So they have to go back after each hit. */
	private static void keepsOffWhatIsHardlyPushed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("stone_sword"));
		summon(ctx, server, "hoglin", FAR, "PersistenceRequired:1b,IsImmuneToZombification:1b,Health:20f");
		checkFight(ctx, mcp, "- attacked by=hoglin killed=hoglin with=stone_sword health=20");
		removeMobs(ctx, server);
	}

	/** It aims at the player from 9 blocks away, which begins the fight, and does not come. How often it hits depends on chance. */
	private static void goesToAnArcher(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("stone_sword"));
		server.runCommand("attribute @p max_health base set 100");
		server.runCommand("effect give @a instant_health 1 5 true");
		summon(ctx, server, "skeleton", FAR, "PersistenceRequired:1b,equipment:{mainhand:{id:bow}}");
		checkFight(ctx, mcp, "- attacked by=skeleton killed=skeleton with=stone_sword health=\\S+");
		server.runCommand("attribute @p max_health base reset");
		removeMobs(ctx, server);
	}

	/** Its tip is no floor from which a way begins. The husk waits, and nothing pushes the player off. */
	private static void getsDownFromAStalagmite(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("stone_sword"));
		BlockPos tip = new BlockPos(0, FEET, 0);
		place(ctx, server, tip, "pointed_dripstone");
		server.runCommand("tp @a 0.5 " + (FEET + 1) + " 0.5");
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() > FEET + 0.5);
		server.runCommand("attribute @p knockback_resistance base set 1");
		summon(ctx, server, "husk", FAR, "NoAI:1b,IsBaby:0b");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		checkFight(ctx, mcp, "- attacked by=husk killed=husk with=stone_sword health=19");
		server.runCommand("attribute @p knockback_resistance base reset");
		removeMobs(ctx, server);
		place(ctx, server, tip, "air");
	}

	/** The archer is on a pillar, and a wall is beside the player. */
	private static void hidesFromAnArcherItCannotGetTo(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		putAnArcher(ctx, server);
		HudFrames.begin(ctx);
		isShotAndHides(ctx, server);
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		HudFrames.expect(ctx, "AI: getting behind cover (B to stop)");
		String told = mcp.call(ctx, "get_status");
		if (!told.endsWith("\n- attacked by=skeleton stopped=out_of_reach with=none health=19")) throw new AssertionError("a look while hiding: " + told);
		takeTheArcherAway(ctx, server);
	}

	/**
	 * Another archer sees whoever hides behind the nearest wall, though not where the player stands now, because of a wall between them. At its own feet neither sees
	 * them. It is so near that it could shoot at them all the way, because the player does not reckon with one that is too far away for that.
	 */
	private static void hidesFromAnArcherThatDoesNotSeeItYet(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos other = new BlockPos(3, FEET + 5, 6);
		begin(ctx, server, mcp, List.of());
		server.runCommand("fill -1 " + FEET + " 1 1 " + (FEET + 3) + " 1 stone");
		place(ctx, server, other.below(), "stone");
		summon(ctx, server, "skeleton", other, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		anger(ctx, server, other);
		putAnArcher(ctx, server);
		anger(ctx, server, ON_PILLAR);
		isShotAndHides(ctx, server);
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		checkTold(ctx, mcp, "- attacked by=skeleton stopped=out_of_reach with=none health=19");
		if (ctx.computeOnClient(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(ON_PILLAR).minmax(new AABB(other))).stream().anyMatch(mc.player::hasLineOfSight))) {
			throw new AssertionError("neither of the archers should see the player");
		}
		takeTheArcherAway(ctx, server);
		server.runCommand("fill -1 " + FEET + " 1 3 " + other.getY() + " " + other.getZ() + " air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(other.below()) && mc.level.isEmptyBlock(new BlockPos(-1, FEET, 1)));
	}

	/** While they hide, a husk dies that was after them, too. What it drops lies where the archer sees it. */
	private static void leavesWhatLiesBeforeAnArcher(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		putAnArcher(ctx, server);
		dropLoot(server, true);
		summon(ctx, server, "husk", new BlockPos(-8, FEET, -3), "NoAI:1b,DeathLootTable:\"minecraft:empty\",equipment:{mainhand:{id:iron_ingot}},drop_chances:{mainhand:2f}");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.waitFor(mc -> mc.player.hurtTime == 0);
		// Vanilla: for half a second after a blow, another one that is no harder does nothing (LivingEntity.hurtServer).
		ctx.waitTicks(10);
		isShotAndHides(ctx, server);
		server.runCommand("kill @e[type=husk]");
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		dropLoot(server, false);
		checkTold(ctx, mcp, "- attacked by=husk (killed|died)=husk stopped=out_of_reach with=none health=18 drops=iron_ingot pos=\\S+");
		takeTheArcherAway(ctx, server);
	}

	private static void putAnArcher(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill 0 " + FEET + " -9 0 " + (FEET + 4) + " -9 stone");
		server.runCommand("fill 2 " + FEET + " -1 5 " + (FEET + 3) + " -1 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(5, FEET + 3, -1)) && !mc.level.isEmptyBlock(ON_PILLAR.below()));
		summon(ctx, server, "skeleton", ON_PILLAR, "NoAI:1b,equipment:{mainhand:{id:bow}}");
	}

	private static void isShotAndHides(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("summon arrow 0.5 " + (FEET + 9) + " -5.5 {pickup:0b}");
		server.runCommand("damage @p 1 arrow by @e[type=arrow,limit=1] from @e[type=skeleton,limit=1]");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(ON_PILLAR)).stream().noneMatch(mc.player::hasLineOfSight), LONG);
	}

	private static void takeTheArcherAway(ClientGameTestContext ctx, TestServerContext server) {
		removeMobs(ctx, server);
		server.runCommand("fill 0 " + FEET + " -9 5 " + (FEET + 4) + " -1 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(ON_PILLAR.below()));
	}

	/**
	 * The floor ends at z=7, and the husk stands on a block beyond the drop, nearly in reach. Without its own will it would not look angry, so the server
	 * says so.
	 */
	private static void waitsOnlyOnceForWhatDoesNotCome(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos beyond = new BlockPos(0, FEET, 10);
		place(ctx, server, beyond.below(), "stone");
		begin(ctx, server, mcp, List.of("stone_sword"));
		standAt(ctx, server, 0.5, FEET, 6.5);
		server.runCommand("summon husk 0.5 " + FEET + " 10.65 {NoAI:1b,IsBaby:0b}");
		anger(ctx, server, beyond);
		checkFight(ctx, mcp, "- attacked by=husk stopped=out_of_reach with=stone_sword health=20");
		// Longer than until the player looks for a way to it again.
		for (int i = 0; i < 300; i++) {
			ctx.waitTick();
			GotoDriver.checkKeyboard(ctx, "after waiting for a husk that does not come");
		}
		server.runCommand("execute as @e[type=husk] at @p run tp @s ~ ~ ~-2");
		checkFight(ctx, mcp, "- attacked by=husk killed=husk with=stone_sword health=20");
		removeMobs(ctx, server);
		place(ctx, server, beyond.below(), "air");
	}

	/**
	 * It is 3 blocks below the floor, which ends at z=7, too deep to hit it from there. A fall of 3 blocks does not hurt.
	 *
	 * @param kind   what waits there and does not move
	 * @param health how much it has
	 * @param wide how far the lower floor goes to both sides of the middle
	 * @param from it goes from this z
	 * @param to   to this one, and it is in the middle
	 */
	private static void getsDownToWhatIsBelow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind, int health, int wide, int from, int to) {
		String floor = "fill " + -wide + " " + (FEET - 4) + " " + from + " " + wide + " " + (FEET - 4) + " " + to + " ";
		BlockPos below = new BlockPos(0, FEET - 3, (from + to) / 2);
		server.runCommand(floor + "stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(below.below()) && !mc.level.isEmptyBlock(new BlockPos(wide, FEET - 4, to)));
		begin(ctx, server, mcp, List.of("stone_sword"));
		standAt(ctx, server, 0.5, FEET, 6.5);
		server.runCommand("attribute @p knockback_resistance base set 1");
		// In the overworld a hoglin would turn into a zoglin (vanilla, Hoglin.customServerAiStep).
		summon(ctx, server, kind, below, "NoAI:1b,IsBaby:0b,Health:" + health + "f,IsImmuneToZombification:1b");
		server.runCommand("damage @p 1 mob_attack by @e[type=" + kind + ",limit=1]");
		checkFight(ctx, mcp, "- attacked by=" + kind + " killed=" + kind + " with=stone_sword health=19");
		server.runCommand("attribute @p knockback_resistance base reset");
		removeMobs(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand(floor + "air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(below.below()));
	}

	/**
	 * It could throw them off the ledge in any direction, onto ground 5 blocks below that. This costs some health, but does not kill them. The first hit ends it: whether
	 * they stay there for another one or rather jump off before it strikes depends on a tenth of a block.
	 */
	private static void getsDownToAHoglinOnALedge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		String ground = "fill -6 " + (FEET - 9) + " 2 6 " + (FEET - 9) + " 14 ";
		server.runCommand(ground + "stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(-6, FEET - 9, 2)) && !mc.level.isEmptyBlock(new BlockPos(6, FEET - 9, 14)));
		getsDownToWhatIsBelow(ctx, server, mcp, "hoglin", 5, 0, 7, 9);
		server.runCommand(ground + "air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(6, FEET - 9, 14)));
	}

	/** They hang down to the ground on which the player stands, who does not climb. */
	private static void walksOutOfVines(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("setblock 0 " + (FEET + 2) + " 0 stone");
		server.runCommand("setblock 0 " + (FEET + 1) + " 0 weeping_vines_plant");
		server.runCommand("setblock 0 " + FEET + " 0 weeping_vines");
		ctx.waitFor(mc -> mc.player.onClimbable());
		fightAHusk(ctx, server, mcp, -4, "- attacked by=husk killed=husk with=stone_sword health=19");
	}

	/** They stand at the foot of it, and the husk is behind the block at which it hangs. */
	private static void walksOffALadder(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("setblock 0 " + FEET + " -1 stone");
		server.runCommand("setblock 0 " + FEET + " 0 ladder[facing=south]");
		ctx.waitFor(mc -> mc.player.onClimbable());
		fightAHusk(ctx, server, mcp, -4, "- attacked by=husk killed=husk with=stone_sword health=19");
	}

	/**
	 * Vanilla: once angry, a zombified piglin has something added to its movement speed, and it does not look angry for half a second after each blow. The
	 * player is faster, as long as the anger counts only once. A blow of this one with its sword would kill them.
	 */
	private static void getsAwayFromAnAngryPiglin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		server.runCommand("attribute @p max_health base set 8");
		ctx.waitFor(mc -> mc.player.getHealth() == 8);
		summon(ctx, server, "zombified_piglin", NEAR, "NoAI:1b,IsBaby:0b,equipment:{mainhand:{id:golden_sword}}");
		server.runCommand("attribute @e[type=zombified_piglin,limit=1] movement_speed modifier add attacking 0.05 add_value");
		HudFrames.begin(ctx);
		server.runCommand("damage @p 1 mob_attack by @e[type=zombified_piglin,limit=1]");
		checkFight(ctx, mcp, "- attacked by=zombified_piglin stopped=got_away with=none health=7");
		HudFrames.expect(ctx, "AI: getting away (B to stop)");
		double far = ctx.computeOnClient(mc -> mc.player.position().distanceTo(Vec3.atBottomCenterOf(NEAR)));
		if (far < Nearby.RADIUS) throw new AssertionError("the player should be away from the piglin, but is only " + far + " blocks");
		server.runCommand("attribute @p max_health base reset");
		removeMobs(ctx, server);
	}

	/**
	 * They cannot step back, and a push does not carry the husks up the stairs. So they have to hit from behind the shield, also when no moment is safe,
	 * or the fight would never end.
	 */
	private static void fightsBehindTheShieldOnAStairway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		server.runCommand("fill -2 " + FEET + " -2 2 " + (FEET + 7) + " 6 stone");
		server.runCommand("fill 0 " + FEET + " -1 0 " + (FEET + 2) + " 0 air");
		for (int i = 1; i <= 4; i++) server.runCommand("fill 0 " + (FEET + i) + " " + i + " 0 " + (FEET + i + 2) + " " + i + " air");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(2, FEET + 7, 6)) && mc.level.isEmptyBlock(new BlockPos(0, FEET + 6, 4)));
		begin(ctx, server, mcp, List.of("stone_sword"));
		server.runCommand("item replace entity @a weapon.offhand with shield");
		for (int i = 3; i <= 4; i++) summon(ctx, server, "husk", new BlockPos(0, FEET + i, i), "PersistenceRequired:1b,IsBaby:0b");
		checkFight(ctx, mcp, "- attacked by=husk killed=husk n=2 with=stone_sword health=\\S+");
		if (ctx.computeOnClient(mc -> mc.player.getOffhandItem().getDamageValue()) == 0) throw new AssertionError("the shield should have stopped a blow");
		removeMobs(ctx, server);
		server.runCommand("fill -2 " + FEET + " -2 2 " + (FEET + 7) + " 6 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(new BlockPos(2, FEET + 7, 6)));
	}

	/** The husk does not come, so they have to leave the doorway to hit it. */
	private static void fightsInADoorway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int z : new int[] {-4, 4}) {
			doorway(ctx, server, 0, "oak_door", "facing=south,open=true");
			fightAHusk(ctx, server, mcp, z, "- attacked by=husk killed=husk with=stone_sword health=19");
		}
	}

	private static void goesThroughADoorway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String hinge : List.of("left", "right")) {
			doorway(ctx, server, -2, "oak_door", "facing=south,open=true,hinge=" + hinge);
			fightAHusk(ctx, server, mcp, -6, "- attacked by=husk killed=husk with=stone_sword health=19");
		}
	}

	/** The door is closed, with its leaf to the north of the player, who stands beside it in the same block. One of iron does not open by hand. */
	private static void knowsThatALeafIsInTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		doorway(ctx, server, 0, "iron_door", "facing=south");
		fightAHusk(ctx, server, mcp, -4, "- attacked by=husk stopped=out_of_reach with=stone_sword health=19");
		doorway(ctx, server, 0, "oak_door", "facing=south");
		fightAHusk(ctx, server, mcp, -4, "- attacked by=husk killed=husk with=stone_sword health=19");
	}

	/** One that does not move and has just hurt the player, who is not pushed. */
	private static void fightAHusk(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, int z, String event) {
		server.runCommand("attribute @p knockback_resistance base set 1");
		begin(ctx, server, mcp, List.of("stone_sword"));
		summon(ctx, server, "husk", new BlockPos(0, FEET, z), "NoAI:1b");
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		checkFight(ctx, mcp, event);
		server.runCommand("attribute @p knockback_resistance base reset");
		removeMobs(ctx, server);
		server.runCommand("fill -12 " + FEET + " -2 12 " + (FEET + 2) + " 0 air");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-12, FEET, -2, 12, FEET + 2, 0).allMatch(mc.level::isEmptyBlock));
	}

	/** A wall from west to east with a door in it. */
	private static void doorway(ClientGameTestContext ctx, TestServerContext server, int z, String door, String properties) {
		server.runCommand("fill -12 " + FEET + " " + z + " 12 " + (FEET + 2) + " " + z + " stone");
		ctx.waitFor(mc -> BlockPos.betweenClosedStream(-12, FEET, z, 12, FEET + 2, z).noneMatch(mc.level::isEmptyBlock));
		placeDoor(ctx, server, new BlockPos(0, FEET, z), door, properties);
	}

	/** Puts the player in the middle with full health, and has the AI look, so that they defend themselves. */
	private static void begin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items) {
		carry(ctx, server, 0, items);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
		mcp.call(ctx, "get_status");
	}

	/**
	 * Waits until the player has begun to fight by themselves and has ended it.
	 *
	 * @param event a pattern of what the AI is told then
	 */
	private static void checkFight(ClientGameTestContext ctx, McpTestClient mcp, String event) {
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		checkTold(ctx, mcp, event);
	}

	/** @param event a pattern of what the AI is told of the fight that is over */
	private static void checkTold(ClientGameTestContext ctx, McpTestClient mcp, String event) {
		String told = mcp.call(ctx, "get_status");
		if (!told.matches("(?s).*\n" + event)) throw new AssertionError("a look after the fight should tell " + event + ", but told " + told);
	}
}
