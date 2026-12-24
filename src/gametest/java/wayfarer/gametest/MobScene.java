package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** What the scenarios with mobs that fight share, on the floor of {@link BlockScene}. */
final class MobScene {
	private MobScene() {
	}

	/** Lets there be hostile mobs, but only those that the scenario brings, and no daylight, in which some burn. */
	static void allowMonsters(TestServerContext server) {
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("difficulty normal");
		server.runCommand("gamerule advance_time false");
		server.runCommand("time set midnight");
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
