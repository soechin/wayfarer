package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;

/**
 * Whatever the player is doing, they hit the fireball of a ghast back at it, and stop that of a blaze with their shield, and what they were doing goes on
 * as if nothing had been. The mobs have no will of their own; the scenario shoots for them.
 */
public class FireballsGameTest implements FabricClientGameTest {
	private static final int FAR = 20;
	/** Behind the end of the floor, so that nobody can get to it. */
	private static final BlockPos SHOOTER = new BlockPos(0, FEET, FAR);
	private static final BlockPos END = new BlockPos(0, FEET, 6);
	/** Vanilla: a blaze shoots three times, with so many ticks in between ({@code BlazeAttackGoal.tick}). */
	private static final int BETWEEN = 6;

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
			BlockScene.build(ctx, server);
			MobScene.allowMonsters(server);
			// A blast leaves the floor as it is, and the health does not come back.
			server.runCommand("gamerule mob_griefing false");
			server.runCommand("gamerule natural_health_regeneration false");
			for (boolean ghast : new boolean[] {true, false}) {
				whileTheAiThinks(ctx, server, mcp, ghast);
				during(ctx, server, mcp, ghast, "goto", BlockScene.target(END), "OK pos=" + text(END));
				whileMakingAPath(ctx, server, mcp, ghast);
				whileBreaking(ctx, server, mcp, ghast);
				whileEating(ctx, server, mcp, ghast);
				inAFight(ctx, server, mcp, ghast);
			}
			notWhilePaused(ctx, server, mcp);
		}
	}

	private static void whileTheAiThinks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean ghast) {
		prepare(ctx, server, ghast, List.of("dirt"));
		mcp.call(ctx, "get_status");
		HudFrames.begin(ctx);
		shoot(ctx, server, ghast);
		checkUnhurt(ctx, server, ghast, "while the AI thinks");
		HudFrames.expect(ctx, ghast ? "AI: hitting back Fireball" : "AI: raising the shield");
	}

	private static void whileMakingAPath(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean ghast) {
		BlockPos to = END.south(4);
		prepare(ctx, server, ghast, List.of("cobblestone 16"));
		var path = mcp.send("make_path", BlockScene.target(to));
		// Until they lean out over the end of the floor.
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(END.below().south()));
		shoot(ctx, server, ghast);
		GotoDriver.checkStart("OK pos=" + text(to), mcp.await(ctx, "make_path", path), "make_path");
		checkUnhurt(ctx, server, ghast, "during make_path");
		server.runCommand("fill 0 " + Y + " 7 0 " + Y + " 10 air");
	}

	private static void whileBreaking(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean ghast) {
		BlockPos beside = new BlockPos(2, FEET, 0);
		place(ctx, server, beside, "oak_log");
		during(ctx, server, mcp, ghast, "break_block", BlockScene.target(beside), "OK broke=oak_log pos=" + text(beside));
	}

	private static void whileEating(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean ghast) {
		prepare(ctx, server, ghast, List.of("bread 2"));
		server.runOnServer(s -> player(s).getFoodData().setFoodLevel(10));
		ctx.waitFor(mc -> mc.player.getFoodData().getFoodLevel() == 10);
		JsonObject bread = new JsonObject();
		bread.addProperty("item", "bread");
		var meal = mcp.send("eat", bread);
		ctx.waitFor(mc -> mc.player.isUsingItem());
		shoot(ctx, server, ghast);
		GotoDriver.checkStart("OK ate=bread", mcp.await(ctx, "eat", meal), "eat");
		checkUnhurt(ctx, server, ghast, "while eating");
		server.runOnServer(s -> player(s).getFoodData().setFoodLevel(20));
	}

	/**
	 * The husk cannot hit back, and has so much health that the fight lasts longer than the fireballs fly. They go on hitting it while the fireballs of a blaze
	 * come.
	 */
	private static void inAFight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean ghast) {
		BlockPos beside = new BlockPos(2, FEET, 0);
		prepare(ctx, server, ghast, List.of("iron_sword"));
		MobScene.summon(ctx, server, "husk", beside, "NoAI:1b,attributes:[{id:max_health,base:60}],Health:60f");
		JsonObject husk = new JsonObject();
		husk.addProperty("entity", "husk");
		var fight = mcp.send("attack", husk);
		int hits = shoot(ctx, server, ghast);
		checkUnhurt(ctx, server, ghast, "in a fight");
		// One can come right after the first shot. The three fly for longer than it takes to hit twice more.
		if (!ghast && hits < 2) throw new AssertionError("in a fight the player should go on hitting the husk while fireballs come, but has hit it " + hits + " times");
		GotoDriver.checkStart("OK killed=husk", mcp.await(ctx, "attack", fight), "attack");
	}

	private static void notWhilePaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		prepare(ctx, server, true, List.of("dirt"));
		mcp.call(ctx, "get_status");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		shoot(ctx, server, true);
		if (server.computeOnServer(s -> player(s).getHealth()) == 20) throw new AssertionError("a paused player should not hit it back");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
	}

	private static void during(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean ghast, String tool, JsonObject args, String reply) {
		prepare(ctx, server, ghast, List.of("dirt"));
		var call = mcp.send(tool, args);
		shoot(ctx, server, ghast);
		GotoDriver.checkStart(reply, mcp.await(ctx, tool, call), tool);
		checkUnhurt(ctx, server, ghast, "during " + tool);
	}

	/** The player has a shield only against a blaze, so that they hit back what they can. */
	private static void prepare(ClientGameTestContext ctx, TestServerContext server, boolean ghast, List<String> items) {
		MobScene.removeMobs(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		server.runCommand("effect give @a instant_health 1 10");
		carry(ctx, server, 0, items);
		server.runCommand("item replace entity @a weapon.offhand with " + (ghast ? "air" : "shield"));
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty() == ghast);
		MobScene.summon(ctx, server, ghast ? "ghast" : "blaze", SHOOTER, "NoAI:1b,NoGravity:1b");
	}

	/** Shoots at where the player is, as the mob does, and waits until nothing flies any more; answers how often the player has hit a mob beside them meanwhile. */
	private static int shoot(ClientGameTestContext ctx, TestServerContext server, boolean ghast) {
		int hits = 0;
		int before = hurtTime(ctx);
		for (int tick = 0, shots = 0; shots < (ghast ? 1 : 3) || flies(server); tick++) {
			if (tick % BETWEEN == 0 && shots < (ghast ? 1 : 3)) {
				shootOnce(server, ghast);
				shots++;
			}
			ctx.waitTick();
			int now = hurtTime(ctx);
			if (now > before) hits++;
			before = now;
		}
		return hits;
	}

	/** Vanilla: a hit sets it to 10, and it counts down ({@code LivingEntity.hurtTime}). */
	private static int hurtTime(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(START).inflate(4)).stream().mapToInt(mob -> mob.hurtTime).max().orElse(0));
	}

	private static boolean flies(TestServerContext server) {
		return server.computeOnServer(s -> !s.overworld().getEntitiesOfClass(AbstractHurtingProjectile.class, new AABB(SHOOTER).inflate(2 * FAR)).isEmpty());
	}

	private static void shootOnce(TestServerContext server, boolean ghast) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			ServerPlayer player = player(s);
			Mob mob = level.getEntitiesOfClass(Mob.class, new AABB(SHOOTER)).getFirst();
			Vec3 from = new Vec3(mob.getX(), mob.getY(0.5), mob.getZ() - mob.getBbWidth());
			Vec3 way = new Vec3(player.getX(), player.getY(0.5), player.getZ()).subtract(from).normalize();
			AbstractHurtingProjectile shot = ghast ? new LargeFireball(level, mob, way, 1) : new SmallFireball(level, mob, way);
			shot.setPos(from);
			level.addFreshEntity(shot);
		});
	}

	private static void checkUnhurt(ClientGameTestContext ctx, TestServerContext server, boolean ghast, String when) {
		String mob = (ghast ? "the ghast" : "the blaze") + " " + when;
		float health = server.computeOnServer(s -> player(s).getHealth());
		if (health != 20) throw new AssertionError(mob + ": the player should not be hurt, but has " + health);
		if (server.computeOnServer(s -> player(s).isOnFire())) throw new AssertionError(mob + ": the player should not burn");
		boolean lives = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Mob.class, new AABB(SHOOTER)).stream().anyMatch(Mob::isAlive));
		if (lives == ghast) throw new AssertionError(mob + ": it should " + (ghast ? "be killed by its own fireball" : "still be there"));
		// Not to go on with a shield that is still up.
		ctx.waitFor(mc -> !mc.player.isUsingItem());
	}
}
