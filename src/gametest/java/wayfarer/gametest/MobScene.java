package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** What the scenarios with mobs that fight share, on the floor of {@link BlockScene}. */
final class MobScene {
	/** Where there is floor all around with {@link #widen}, five blocks away from the player. */
	static final BlockPos BEHIND = new BlockPos(0, BlockScene.FEET, -5);

	private MobScene() {
	}

	/** Lets there be hostile mobs, but only those that the scenario brings, and no daylight, in which some burn. */
	static void allowMonsters(TestServerContext server) {
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("difficulty normal");
		server.runCommand("gamerule advance_time false");
		server.runCommand("time set midnight");
	}

	/** Whether mobs drop what they do in vanilla, which depends on chance. */
	static void dropLoot(TestServerContext server, boolean drop) {
		server.runCommand("gamerule mob_drops " + drop);
	}

	/** Lays more floor to the north, so that a mob that the player pushes away there does not fall down, and that they can get away from it. */
	static void widen(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -12 " + BlockScene.Y + " -30 12 " + BlockScene.Y + " -1 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(-12, BlockScene.Y, -30)) && !mc.level.isEmptyBlock(new BlockPos(12, BlockScene.Y, -1)));
	}

	/** @param details its data as in the command, such as {@code NoAI:1b} for one that stands still */
	static void summon(ClientGameTestContext ctx, TestServerContext server, String kind, BlockPos pos, String details) {
		server.runCommand("summon " + kind + " " + (pos.getX() + 0.5) + " " + pos.getY() + " " + (pos.getZ() + 0.5) + " {" + details + "}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(Mob.class, new AABB(pos)).isEmpty());
	}

	/**
	 * Summons a mob, calls {@code attack} on it once it is after the player, and answers the reply. The mob cannot walk before the player has begun with
	 * that: how near it comes before it looks angry depends on chance, and they could already be defending themselves.
	 */
	static String attackAsItComes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String kind, BlockPos pos, String details) {
		summon(ctx, server, kind, pos, details + ",attributes:[{id:movement_speed,base:0}]");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(pos)).stream().anyMatch(Mob::isAggressive));
		JsonObject args = new JsonObject();
		args.addProperty("entity", kind);
		var fight = mcp.send("attack", args);
		while (!fight.isDone() && ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) ctx.waitTick();
		server.runCommand("attribute @e[type=" + kind + ",limit=1] movement_speed base reset");
		return mcp.await(ctx, "attack", fight);
	}

	/** Has the mobs in that block look angry, which those without their own will do not by themselves. */
	static void anger(ClientGameTestContext ctx, TestServerContext server, BlockPos pos) {
		server.runOnServer(s -> s.overworld().getEntitiesOfClass(Mob.class, new AABB(pos)).forEach(mob -> mob.setAggressive(true)));
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(pos)).stream().allMatch(Mob::isAggressive));
	}

	/** Also what they have dropped, which the player would pick up. */
	static void removeMobs(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("tp @e[type=!player] 0.5 -200 0.5");
		server.runCommand("kill @e[type=!player]");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(0, BlockScene.FEET, 0)).inflate(8)).isEmpty());
	}

	/** The skeletons at that place. */
	static List<Skeleton> archers(MinecraftServer server, BlockPos at) {
		return server.overworld().getEntitiesOfClass(Skeleton.class, new AABB(at).inflate(3), Mob::isAlive);
	}

	/** Shoots at where the player stands. Vanilla: {@code AbstractSkeleton.performRangedAttack}, but without straying. */
	static void loose(Skeleton archer, Player player) {
		archer.stopUsingItem();
		Arrow arrow = new Arrow(archer.level(), archer, new ItemStack(Items.ARROW), null);
		double x = player.getX() - archer.getX();
		double z = player.getZ() - archer.getZ();
		arrow.shoot(x, player.getY(1 / 3.0) - arrow.getY() + 0.2 * Math.hypot(x, z), z, 1.6F, 0);
		archer.level().addFreshEntity(arrow);
	}
}
