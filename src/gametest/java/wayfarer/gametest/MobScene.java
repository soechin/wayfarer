package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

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

	/** Also what they have dropped, which the player would pick up. */
	static void removeMobs(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("tp @e[type=!player] 0.5 -200 0.5");
		server.runCommand("kill @e[type=!player]");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(0, BlockScene.FEET, 0)).inflate(8)).isEmpty());
	}
}
