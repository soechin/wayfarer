package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;

/**
 * A calm enderman stays calm although the player looks it in the eyes, because the server is told of another look, but not where that matters, nor from whoever
 * plays by hand. The endermen stand still, and see the player as in vanilla.
 */
public class EndermanGameTest implements FabricClientGameTest {
	private static final int FAR = 44;
	private static final BlockPos NEAR = new BlockPos(0, FEET, 10);
	private static final String STANDS_STILL = "attributes:[{id:movement_speed,base:0}]";
	/** Vanilla: they get angry after 5 ticks. */
	private static final int LONG_ENOUGH = 40;
	private static final AABB ALL = new AABB(new BlockPos(0, FEET, 20)).inflate(48);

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
			server.runCommand("fill -3 " + Y + " 7 3 " + Y + " " + (FAR + 2) + " stone");
			ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(3, Y, FAR + 2)));
			walksTowardOne(ctx, server, mcp);
			looksAtOneWhileTheAiThinks(ctx, server, mcp);
			looksAtOneWhileEating(ctx, server, mcp);
			shootsWhereEndermenAre(ctx, server, mcp);
			placesABlockTurnedAsWanted(ctx, server, mcp);
			leavesTheLookToWhoeverPlaysByHand(ctx, server, mcp);
		}
	}

	/** On level ground they look right at its eyes from about 17 blocks away on. */
	private static void walksTowardOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		summon(ctx, server, "enderman", new BlockPos(0, FEET, FAR), STANDS_STILL);
		String reply = mcp.call(ctx, "goto", target(new BlockPos(0, FEET, 22)));
		if (!reply.equals("OK pos=0," + FEET + ",22")) throw new AssertionError("toward an enderman: " + reply);
		expectAngry(server, false, "whom the player has walked toward");
		end(ctx, server);
	}

	private static void looksAtOneWhileTheAiThinks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		summon(ctx, server, "enderman", NEAR, STANDS_STILL);
		lookAtIt(ctx);
		float yaw = ctx.computeOnClient(mc -> mc.player.getYRot());
		float pitch = ctx.computeOnClient(mc -> mc.player.getXRot());
		ctx.waitTicks(LONG_ENOUGH);
		expectAngry(server, false, "whom the player looks at while the AI thinks");
		if (ctx.computeOnClient(mc -> mc.player.getYRot() != yaw || mc.player.getXRot() != pitch)) throw new AssertionError("the player should go on looking there");
		float aside = Math.abs(server.computeOnServer(s -> player(s).getXRot()) - pitch);
		if (aside == 0 || aside > 10 || server.computeOnServer(s -> player(s).getYRot()) != yaw) {
			throw new AssertionError("the server should know of a look a little higher or lower, and not " + aside + " degrees");
		}
		end(ctx, server);
	}

	/** Vanilla tells the server exactly where the player looks when they begin to eat. */
	private static void looksAtOneWhileEating(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("golden_apple"));
		summon(ctx, server, "enderman", NEAR, STANDS_STILL);
		lookAtIt(ctx);
		JsonObject apple = new JsonObject();
		apple.addProperty("item", "golden_apple");
		String reply = mcp.call(ctx, "eat", apple);
		if (!reply.startsWith("OK ")) throw new AssertionError("eating in front of an enderman: " + reply);
		expectAngry(server, false, "whom the player looks at while eating");
		end(ctx, server);
	}

	/** Vanilla: the server shoots the arrow where it knows the player to look. */
	private static void shootsWhereEndermenAre(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("bow", "arrow"));
		BlockPos flower = new BlockPos(0, FEET + 2, 30);
		server.runCommand("setblock 0 " + (FEET + 1) + " 30 end_stone");
		server.runCommand("setblock 0 " + (FEET + 2) + " 30 chorus_flower");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(flower));
		crowd(ctx, server, 34, -20, 8);
		NextArrows.flyStraight();
		String reply = mcp.call(ctx, "shoot", target(flower));
		NextArrows.leaveToChance();
		if (!reply.startsWith("OK hit=chorus_flower ")) throw new AssertionError("in front of endermen: " + reply);
		server.runCommand("fill 0 " + (FEET + 1) + " 30 0 " + (FEET + 2) + " 30 air");
		end(ctx, server);
	}

	/** Vanilla: the server turns a dispenser to the north when it knows the player to look rather to the south than down, so less than 45 degrees down. */
	private static void placesABlockTurnedAsWanted(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of("dispenser"));
		crowd(ctx, server, 6, 0, 50);
		JsonObject args = target(BlockScene.FLOOR);
		args.addProperty("block", "dispenser[facing=north]");
		String reply = mcp.call(ctx, "place_block", args);
		String expected = "OK placed=dispenser[facing=north";
		if (!reply.startsWith(expected)) throw new AssertionError("in front of endermen: expected " + expected + " but was " + reply);
		server.runCommand("setblock 0 " + FEET + " 2 air");
		end(ctx, server);
	}

	private static void leavesTheLookToWhoeverPlaysByHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		begin(ctx, server, mcp, List.of());
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		summon(ctx, server, "enderman", NEAR, STANDS_STILL);
		lookAtIt(ctx);
		ctx.waitTicks(LONG_ENOUGH);
		expectAngry(server, true, "whom the user looks at who has paused the AI");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		end(ctx, server);
	}

	private static void begin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, List<String> items) {
		carry(ctx, server, 0, items);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		mcp.call(ctx, "get_status");
	}

	/**
	 * Puts endermen without a will of their own above each other, some of them in the ground, so that whatever look between these angles meets the eyes of one.
	 *
	 * @param z    how far away they are
	 * @param from how many degrees down the player looks at the highest one, less than 0 for up
	 * @param to   the same for the lowest one
	 */
	private static void crowd(ClientGameTestContext ctx, TestServerContext server, int z, int from, int to) {
		int step = 4;
		for (int down = from; down <= to; down += step) {
			double eyes = FEET + Player.DEFAULT_EYE_HEIGHT - z * Math.tan(Math.toRadians(down));
			server.runCommand("summon enderman 0.5 " + (eyes - EntityTypes.ENDERMAN.getDimensions().eyeHeight()) + " " + (z + 0.5) + " {NoAI:1b,NoGravity:1b,Invulnerable:1b}");
		}
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Enderman.class, ALL).size() == (to - from) / step + 1);
	}

	private static void end(ClientGameTestContext ctx, TestServerContext server) {
		removeMobs(ctx, server);
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Enderman.class, ALL).isEmpty());
	}

	private static void lookAtIt(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> {
			Vec3 eyes = enderman(mc).getEyePosition();
			mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, eyes);
		});
	}

	private static Enderman enderman(Minecraft mc) {
		return mc.level.getEntitiesOfClass(Enderman.class, ALL).getFirst();
	}

	private static void expectAngry(TestServerContext server, boolean angry, String which) {
		if (server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Enderman.class, ALL).getFirst().getTarget() != null) != angry) {
			throw new AssertionError("an enderman " + which + " should " + (angry ? "get angry" : "stay calm"));
		}
	}
}
