package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;

/** What the {@code goto} scenarios share: placing the player, the arguments, and checking the reply. */
final class GotoDriver {
	/** The bedrock on top of the nether, which is flat and has nothing above it, is at y=127. */
	static final int ABOVE_THE_NETHER = 128;
	/** Generating the nether takes longer than {@code waitFor} waits by itself (200 ticks). */
	static final int NETHER_TICKS = 2000;

	private GotoDriver() {
	}

	/**
	 * Puts the player in the middle of the block and waits until the client has them standing there and knows the block
	 * below: the player's position can arrive before blocks that were placed just now.
	 */
	static void teleport(ClientGameTestContext ctx, TestServerContext server, int x, int y, int z) {
		server.runCommand("tp @a " + (x + 0.5) + " " + y + " " + (z + 0.5));
		BlockPos feet = new BlockPos(x, y, z);
		ctx.waitFor(mc -> mc.player != null && mc.player.onGround() && mc.player.blockPosition().equals(feet)
			&& !mc.level.getBlockState(feet.below()).isAir());
	}

	/**
	 * Puts the player on top of the nether, in the middle of the block, and waits until they stand there and the client has the chunks around them. Vanilla: while
	 * one beside the player is missing, it does not notice that they are in lava ({@code Entity.touchingUnloadedChunk}).
	 */
	static void teleportAboveTheNether(ClientGameTestContext ctx, TestServerContext server, int x, int z) {
		server.runCommand("execute in minecraft:the_nether run tp @a " + (x + 0.5) + " " + ABOVE_THE_NETHER + " " + (z + 0.5));
		BlockPos feet = new BlockPos(x, ABOVE_THE_NETHER, z);
		ctx.waitFor(mc -> mc.player != null && mc.player.level().dimension().equals(Level.NETHER) && mc.player.onGround()
			&& mc.player.blockPosition().equals(feet) && ChunkPos.rangeClosed(ChunkPos.containing(feet), 1).allMatch(one -> mc.level.getChunkSource().hasChunk(one.x(), one.z())), NETHER_TICKS);
	}

	/** Lets the player rise from the floor on which their feet are at that height, until the effect is cleared, and waits until they are well above it. */
	static void lift(ClientGameTestContext ctx, TestServerContext server, int feet) {
		server.runCommand("effect give @a levitation infinite");
		ctx.waitFor(mc -> mc.player.getY() > feet + 2);
	}

	/** Puts the border of the world around its middle, {@code size} blocks from one side to the other, and waits until the client knows it. */
	static void border(ClientGameTestContext ctx, TestServerContext server, int size) {
		server.runCommand("worldborder set " + size);
		ctx.waitFor(mc -> mc.level.getWorldBorder().getSize() == size);
	}

	/** As far away as in a new world. */
	static void noBorder(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("worldborder set " + (int) WorldBorder.MAX_SIZE);
		ctx.waitFor(mc -> mc.level.getWorldBorder().getSize() >= (int) WorldBorder.MAX_SIZE);
	}

	static JsonObject target(int x, int y, int z) {
		JsonObject o = target(x, z);
		o.addProperty("y", y);
		return o;
	}

	/** A target at any height. */
	static JsonObject target(int x, int z) {
		JsonObject o = new JsonObject();
		o.addProperty("x", x);
		o.addProperty("z", z);
		return o;
	}

	static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("goto " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}

	static void checkStart(String prefix, String actual, String when) {
		if (!actual.startsWith(prefix)) throw new AssertionError("goto " + when + ": expected <" + prefix + "...> but was <" + actual + ">");
	}

	/** Whether the player stands with the whole body in the block, so on nothing but the block below. */
	static boolean standsInside(ClientGameTestContext ctx, int x, int y, int z) {
		return ctx.computeOnClient(mc -> {
			AABB body = mc.player.getBoundingBox();
			return mc.player.onGround() && mc.player.getBlockY() == y && body.minX >= x && body.maxX <= x + 1 && body.minZ >= z && body.maxZ <= z + 1;
		});
	}

	static void checkInside(ClientGameTestContext ctx, int x, int y, int z, String when) {
		if (standsInside(ctx, x, y, z)) return;
		throw new AssertionError("goto " + when + ": the whole body should be in " + x + "," + y + "," + z + " but is "
			+ ctx.computeOnClient(mc -> mc.player.getBoundingBox()));
	}

	static void checkKeyboard(ClientGameTestContext ctx, String when) {
		if (!ctx.computeOnClient(mc -> mc.player.input instanceof KeyboardInput)) throw new AssertionError(when + ": the keyboard should be back");
	}

	/** Gives the player that many food points. */
	static void feed(ClientGameTestContext ctx, TestServerContext server, int food) {
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getFoodData().setFoodLevel(food));
		ctx.waitFor(mc -> mc.player.getFoodData().getFoodLevel() == food);
	}
}
