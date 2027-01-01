package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.text;

/**
 * A pen north of the player, 5 blocks wide and 5 deep, with a gate in the middle of its south side. The animals want nothing by themselves, so that nothing
 * but the lead, the player and the scenario moves them.
 */
final class PenScene {
	static final BlockPos GATE = new BlockPos(0, FEET, -6);
	static final String GATE_TEXT = text(GATE);
	/** In the middle of the pen. */
	static final BlockPos INSIDE = GATE.north(3);
	/** Two corners of it, where an animal is in nobody's way. */
	static final BlockPos CORNER = GATE.offset(-2, 0, -5);
	static final BlockPos OTHER_CORNER = GATE.offset(2, 0, -5);
	/** For the animal to bring in. */
	static final BlockPos MEADOW = new BlockPos(3, FEET, -2);

	private PenScene() {
	}

	/** Builds the pen anew with a closed gate, without any mob and without what lay around. */
	static void build(ClientGameTestContext ctx, TestServerContext server) {
		MobScene.removeMobs(ctx, server);
		server.runCommand("fill -12 " + FEET + " -30 12 " + (FEET + 1) + " 6 air");
		server.runCommand("fill -3 " + FEET + " -12 3 " + FEET + " -6 oak_fence");
		server.runCommand("fill -2 " + FEET + " -11 2 " + FEET + " -7 air");
		server.runCommand("setblock " + GATE.getX() + " " + GATE.getY() + " " + GATE.getZ() + " oak_fence_gate");
		waitForBlocks(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/** Until the client knows all blocks on the floor. */
	static void waitForBlocks(ClientGameTestContext ctx, TestServerContext server) {
		while (!server.computeOnServer(s -> blocks(s.overworld())).equals(ctx.computeOnClient(mc -> blocks(mc.level)))) ctx.waitTick();
	}

	private static List<BlockState> blocks(Level level) {
		return BlockPos.betweenClosedStream(-12, FEET, -30, 12, FEET, 6).map(level::getBlockState).toList();
	}

	/** @param details its data as in the command, such as {@code Age:0} for one that is grown */
	static void summon(ClientGameTestContext ctx, TestServerContext server, String kind, BlockPos pos, String details) {
		// Without a will of its own it still walks after whoever holds its lead, and one with NoAI does not.
		MobScene.summon(ctx, server, kind, pos, details + ",NoAI:1b");
		server.runOnServer(s -> all(s, mob -> new AABB(pos).intersects(mob.getBoundingBox())).forEach(mob -> {
			mob.removeAllGoals(_ -> true);
			mob.setNoAi(false);
		}));
	}

	static List<Mob> all(MinecraftServer server, Predicate<Mob> which) {
		return server.overworld().getEntitiesOfClass(Mob.class, new AABB(GATE).inflate(32), which);
	}

	/** The only one of its kind. */
	static Mob one(MinecraftServer server, String kind) {
		return all(server, mob -> mob.getType().toShortString().equals(kind)).getFirst();
	}

	static boolean isOpen(MinecraftServer server) {
		return server.overworld().getBlockState(GATE).getValue(FenceGateBlock.OPEN);
	}

	/** Whether the whole body is on this side of the middle of the fence. */
	static boolean isIn(AABB body) {
		return body.minX >= -2.5 && body.maxX <= 3.5 && body.minZ >= -11.5 && body.maxZ <= -5.5;
	}

	static boolean isPlayerIn(MinecraftServer server) {
		return isIn(BlockScene.player(server).getBoundingBox());
	}

	static JsonObject target(String kind, BlockPos pos) {
		JsonObject args = BlockScene.target(pos);
		args.addProperty("kind", kind);
		return args;
	}

	static CompletableFuture<HttpResponse<String>> send(McpTestClient mcp, String kind) {
		return mcp.send("pen_animal", target(kind, INSIDE));
	}

	static String call(ClientGameTestContext ctx, McpTestClient mcp, String kind) {
		return mcp.call(ctx, "pen_animal", target(kind, INSIDE));
	}

	/**
	 * Lets the call go on until this is so on the server.
	 *
	 * @return how many ticks that has taken
	 */
	static int until(ClientGameTestContext ctx, TestServerContext server, CompletableFuture<HttpResponse<String>> call, Predicate<MinecraftServer> there,
		String what) {
		int ticks = 0;
		while (!server.computeOnServer(there::test)) {
			if (call.isDone()) throw new AssertionError("pen_animal ended before " + what + ": was <" + McpTestClient.text("pen_animal", call.join()) + ">");
			ctx.waitTick();
			ticks++;
		}
		return ticks;
	}
}
