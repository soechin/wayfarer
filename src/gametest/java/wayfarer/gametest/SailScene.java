package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;

/**
 * What the {@code sail} scenarios share: water and land as they are drawn, and boats. A row of the drawing goes from west to east, and the first sign of the first row
 * is at x=0 and z=0: {@code ~} for water, {@code #} for land as high as the water, {@code H} for land one block higher,
 * {@code W} for land or a wall two blocks higher, {@code c} for sugar cane, which needs water beside it or it breaks at some time, and {@code o} for lower water that flows away from the water beside it.
 */
final class SailScene {
	/** As much as any scenario needs. */
	private static final int LARGEST = 40;

	private SailScene() {
	}

	/** Puts it there in place of the last one. */
	static void draw(ClientGameTestContext ctx, TestServerContext server, List<String> rows) {
		server.runCommand("ride @p dismount");
		server.runCommand("kill @e[type=!player]");
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int x = -1; x < LARGEST; x++) {
				for (int z = -1; z < LARGEST; z++) {
					char drawn = z < 0 || z >= rows.size() || x < 0 || x >= rows.get(z).length() ? ' ' : rows.get(z).charAt(x);
					set(level, x, Y - 1, z, (drawn == ' ' ? Blocks.AIR : Blocks.STONE).defaultBlockState());
					set(level, x, Y, z, ground(drawn));
					set(level, x, FEET, z, (drawn == 'H' || drawn == 'W' ? Blocks.STONE : drawn == 'c' ? Blocks.SUGAR_CANE : Blocks.AIR).defaultBlockState());
					set(level, x, FEET + 1, z, (drawn == 'W' ? Blocks.STONE : drawn == 'c' ? Blocks.SUGAR_CANE : Blocks.AIR).defaultBlockState());
				}
			}
		});
		BlockState corner = server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(0, Y, rows.size() - 1)));
		ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0, Y, rows.size() - 1)).equals(corner) && boats(mc.level.entitiesForRendering()).isEmpty());
	}

	private static BlockState ground(char drawn) {
		return switch (drawn) {
			case ' ' -> Blocks.AIR.defaultBlockState();
			case '~' -> Blocks.WATER.defaultBlockState();
			case 'o' -> Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1);
			case 'c' -> Blocks.SAND.defaultBlockState();
			default -> Blocks.STONE.defaultBlockState();
		};
	}

	/** As it is generated, so that the water at the edge of the drawing does not flow away. */
	private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
		level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	/** A river from the west to the east with land on all sides, 13 blocks long and so many wide. The southern bank begins at z = 3 + width. */
	static List<String> river(int width) {
		return Stream.of(IntStream.range(0, 3).mapToObj(_ -> "#".repeat(15)), IntStream.range(0, width).mapToObj(_ -> "#" + "~".repeat(13) + "#"),
			IntStream.range(0, 6).mapToObj(_ -> "#".repeat(15))).flatMap(rows -> rows).toList();
	}

	/** Seats the player in a boat that floats there and looks to the south. */
	static void sit(ClientGameTestContext ctx, TestServerContext server, String kind, double x, double z, String details) {
		sit(ctx, server, kind, x, Y + 0.6, z, details);
	}

	/** The same at any height. */
	static void sit(ClientGameTestContext ctx, TestServerContext server, String kind, double x, double y, double z, String details) {
		server.runCommand("summon " + kind + " " + x + " " + y + " " + z + " {" + details + "}");
		server.runCommand("ride @p mount @e[type=" + kind + ",limit=1]");
		ctx.waitFor(mc -> mc.player.isPassenger());
		// It bobs a little until it floats.
		ctx.waitTicks(10);
	}

	static List<AbstractBoat> boats(Iterable<Entity> all) {
		return StreamSupport.stream(all.spliterator(), false).filter(AbstractBoat.class::isInstance).map(AbstractBoat.class::cast).toList();
	}

	/** Calls {@code sail}, which takes the player ashore at once. See {@link #checkAshore}. */
	static void sails(ClientGameTestContext ctx, McpTestClient mcp, JsonObject target, int z, String kind, String when) {
		checkAshore(ctx, kind, z, target, mcp.call(ctx, "sail", target), when);
	}

	/**
	 * That the player is ashore in the row of blocks at z, that the reply says so, and that they have the boat again. At which block of the shore they get out depends on
	 * how the boat has turned.
	 */
	static void checkAshore(ClientGameTestContext ctx, String kind, int z, JsonObject target, String reply, String when) {
		BlockPos at = ctx.computeOnClient(mc -> mc.player.blockPosition());
		if (at.getY() != FEET || at.getZ() != z || !ctx.computeOnClient(mc -> mc.player.onGround())) throw new AssertionError(when + ": the player should be ashore at z=" + z + " but is at " + at);
		int left = Math.abs(target.get("x").getAsInt() - at.getX()) + Math.abs(target.get("z").getAsInt() - z);
		check("OK pos=" + BlockScene.text(at) + " left=" + left + " hint=\"call goto with the same target to go the rest of the way on foot; when water is in the way again, call sail again\"\ngot\n- " + kind + " n=1", reply, when);
		if (ctx.computeOnClient(mc -> BlockScene.count(mc.player, kind)) != 1) throw new AssertionError(when + ": the player should have the boat again");
	}

	static void checkRides(ClientGameTestContext ctx, boolean expected, String when) {
		if (ctx.computeOnClient(mc -> mc.player.isPassenger()) != expected) throw new AssertionError(when + ": the player should " + (expected ? "" : "not ") + "sit in the boat");
	}

	static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
