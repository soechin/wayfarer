package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;

/** Pets of the player: how the lists tell them from other animals. None of them walks by itself. */
public class PetGameTest implements FabricClientGameTest {
	private static final String FOREIGN = "NoAI:1b,Owner:[I;1,2,3,4]";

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
			tellsWhoseTheyAre(ctx, server, mcp);
		}
	}

	private static void tellsWhoseTheyAre(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos hurt = FLOOR.south();
		BlockPos foreign = FLOOR.south(2);
		BlockPos wild = FLOOR.south(3);
		BlockPos horse = FLOOR.south(4);
		MobScene.summon(ctx, server, "wolf", FLOOR, "NoAI:1b");
		MobScene.summon(ctx, server, "wolf", hurt, "NoAI:1b");
		MobScene.summon(ctx, server, "wolf", foreign, FOREIGN);
		MobScene.summon(ctx, server, "wolf", wild, "NoAI:1b");
		MobScene.summon(ctx, server, "horse", horse, "NoAI:1b,Tame:1b");
		server.runOnServer(s -> {
			pet(s.overworld(), FLOOR).tame(player(s));
			TamableAnimal own = pet(s.overworld(), hurt);
			own.tame(player(s));
			own.setInSittingPose(true);
			own.setHealth(12);
		});
		ctx.waitFor(mc -> pet(mc.level, FLOOR).isTame() && pet(mc.level, hurt).getHealth() == 12 && pet(mc.level, hurt).isInSittingPose());
		String wolves = "\n- wolf[yours] pos=" + text(FLOOR) + " dir=s dist=2\n- wolf[yours,sitting,health=12/40] pos=" + text(hurt) + " dir=s dist=3\n- wolf[tame] pos="
			+ text(foreign) + " dir=s dist=4\n- wolf pos=" + text(wild) + " dir=s dist=5";
		String horses = "\n- horse[tame] pos=" + text(horse) + " dir=s dist=6";
		String around = mcp.call(ctx, "get_surroundings");
		if (!around.contains("\nanimals r=64" + wolves + horses + "\ndrops ")) {
			throw new AssertionError("get_surroundings with pets: expected <" + wolves + horses + "> among the animals, but was <" + around + ">");
		}
		JsonObject args = new JsonObject();
		args.addProperty("mobs", "wolf");
		String found = mcp.call(ctx, "find_mobs", args);
		if (!found.startsWith("OK ") || !found.endsWith(wolves)) throw new AssertionError("find_mobs with pets: expected <" + wolves + "> but was <" + found + ">");
		MobScene.removeMobs(ctx, server);
	}

	private static TamableAnimal pet(Level level, BlockPos pos) {
		return level.getEntitiesOfClass(TamableAnimal.class, new AABB(pos)).getFirst();
	}
}
