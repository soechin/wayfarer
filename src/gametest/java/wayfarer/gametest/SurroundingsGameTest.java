package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import wayfarer.client.tools.SurroundingsTool;

/**
 * {@code surroundings} refuses outside a world, and in one describes a fixed scene: the player on a stone platform high in
 * the air at noon in clear weather, a pig to the east and a husk (safe in daylight) to the west, both
 * without AI so they stay put.
 */
public class SurroundingsGameTest implements FabricClientGameTest {
	/** Design choice: any column away from spawn works. */
	private static final int X = 12;
	private static final int Z = -5;
	/** Design choice: high above any terrain, so no other block or mob is within {@link SurroundingsTool#RADIUS}. */
	private static final int Y = 250;
	/** Design choice: wider than the player and both mobs need. */
	private static final int PLATFORM_HALF_WIDTH = 6;
	/** Design choice: unequal distances, so the line order does not depend on ties. */
	private static final int PIG_EAST = 3;
	private static final int HUSK_WEST = 4;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}

		check("ERR NOT_IN_WORLD | not in a world | hint=wait for the player to open a world", mcp.call(ctx, "surroundings"),
			"on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("fill " + (X - PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z - PLATFORM_HALF_WIDTH) + " "
				+ (X + PLATFORM_HALF_WIDTH) + " " + Y + " " + (Z + PLATFORM_HALF_WIDTH) + " stone");
			int feet = Y + 1;
			server.runCommand("tp @a " + (X + 0.5) + " " + feet + " " + (Z + 0.5));
			server.runCommand("summon pig " + (X + PIG_EAST + 0.5) + " " + feet + " " + (Z + 0.5) + " {NoAI:1b}");
			server.runCommand("summon husk " + (X - HUSK_WEST + 0.5) + " " + feet + " " + (Z + 0.5)
				+ " {NoAI:1b,PersistenceRequired:1b}");
			ctx.waitFor(mc -> mc.player != null && mc.player.onGround() && mc.player.blockPosition().getY() == feet
				&& mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(SurroundingsTool.RADIUS),
					e -> !(e instanceof Player)).size() == 2);

			check("OK pos=" + X + "," + feet + "," + Z + " under=stone weather=clear\n"
				+ "mobs r=" + SurroundingsTool.RADIUS + "\n"
				+ "- pig pos=" + (X + PIG_EAST) + "," + feet + "," + Z + " dir=e dist=" + PIG_EAST + "\n"
				+ "- husk pos=" + (X - HUSK_WEST) + "," + feet + "," + Z + " dir=w dist=" + HUSK_WEST,
				mcp.call(ctx, "surroundings"), "on the platform");
		}
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("surroundings " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
