package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.text;

/**
 * {@code find_dark_places} refuses outside a world, and in one tells where it is so dark that monsters appear: always in a closed room, and at night
 * on the floor around it, which is as many places as those where the server lets a zombie appear. It leaves out what holds or fits no monster and what a
 * torch lights, and says when the light of a part is not known.
 */
public class FindDarkPlacesGameTest implements FabricClientGameTest {
	/** The walls of a room, its floor and its roof. */
	private static final BlockPos ROOM = new BlockPos(6, Y, 0);
	private static final BlockPos ROOM_OPPOSITE = new BlockPos(12, Y + 4, 6);
	private static final BlockPos IN_THE_ROOM = new BlockPos(9, FEET, 3);
	private static final BlockPos LOW = new BlockPos(-3, Y, -3);
	private static final BlockPos HIGH = new BlockPos(12, Y + 6, 6);
	private static final int FLOOR = 7 * 10;
	private static final int IN_ROOM = 5 * 5;
	private static final int ROOF = 7 * 7;
	/**
	 * Derived: where a zombie can appear at all, vanilla lets it at the brightest in 1 of 8 tries, times 25 of 32 because of the light from the sky, so all of
	 * these fail in less than 1 of 10^20 cases.
	 */
	private static final int TRIES = 500;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", find(ctx, mcp, LOW, HIGH), "on the title screen");

		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			// Without them on their own, but otherwise the server says of each place that none appears there.
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("difficulty easy");
			server.runCommand("gamerule advance_time false");
			server.runCommand("fill " + corner(ROOM) + " " + corner(ROOM_OPPOSITE) + " stone hollow");
			waitForLight(ctx, IN_THE_ROOM, 0, 0);

			String first = "OK from=" + text(LOW) + " to=" + text(HIGH);
			String room = "\n- dark_always n=" + IN_ROOM + " pos=7," + FEET + ",1 dir=e dist=7";
			// The roof has the only places as far away as the light of a torch: 6 to the east, 4 up and 4 to the south.
			check(first + room + "\n- dark_at_night n=" + (FLOOR + ROOF) + " pos=0," + FEET + ",0 dir=here dist=0 others=6," + (FEET + 4) + ",4",
				find(ctx, mcp, HIGH, LOW), "of a room and the floor around it");
			checkOnServer(ctx, server, "noon", IN_ROOM);
			checkOnServer(ctx, server, "midnight", IN_ROOM + FLOOR + ROOF);

			for (String block : new String[] {"stone_slab", "glass", "rail", "oak_leaves"}) {
				place(ctx, server, IN_THE_ROOM, block);
				checkCount(find(ctx, mcp, ROOM, ROOM_OPPOSITE), IN_ROOM - 1, "with " + block + " on the floor");
			}
			place(ctx, server, IN_THE_ROOM, "air");
			place(ctx, server, IN_THE_ROOM.above(), "stone");
			checkCount(find(ctx, mcp, ROOM, ROOM_OPPOSITE), IN_ROOM - 1, "with a block above the floor");
			place(ctx, server, IN_THE_ROOM.above(), "air");

			place(ctx, server, IN_THE_ROOM, "torch");
			waitForLight(ctx, IN_THE_ROOM, 14, 0);
			check("OK from=" + text(ROOM) + " to=" + text(ROOM_OPPOSITE) + " none=true", find(ctx, mcp, ROOM, ROOM_OPPOSITE), "with a torch in the room");

			check("ERR INVALID_ARGUMENT | a box of 33 by 32 by 32 has more than 32768 blocks | hint=call it once for each part of the box",
				find(ctx, mcp, BlockPos.ZERO, new BlockPos(32, 31, 31)), "of too many blocks");

			BlockPos west = new BlockPos(-3, FEET, 0);
			// As before the client has worked out the light that came with a chunk.
			ctx.runOnClient(mc -> mc.level.getLightEngine().setLightEnabled(ChunkPos.containing(west), false));
			String unknown = "OK from=" + text(west) + " to=0," + FEET + ",0 partly_loaded=true hint=\"the light in a part of the box is still unknown: go closer with goto, then call find_dark_places again\""
				+ "\n- dark_at_night pos=0," + FEET + ",0 dir=here dist=0";
			check(unknown, find(ctx, mcp, west, BlockScene.START), "with a chunk without its light");
			// As when the server does not send it, because the view distance is too short.
			ctx.runOnClient(mc -> mc.level.getChunkSource().drop(ChunkPos.containing(west)));
			ctx.waitFor(mc -> mc.level.getBlockState(west.below()).isAir());
			check(unknown, find(ctx, mcp, west, BlockScene.START), "with a chunk that is not loaded");
		}
	}

	/** The light follows the blocks a moment later. */
	private static void waitForLight(ClientGameTestContext ctx, BlockPos pos, int blocks, int sky) {
		ctx.waitFor(mc -> mc.level.getBrightness(LightLayer.BLOCK, pos) == blocks && mc.level.getBrightness(LightLayer.SKY, pos) == sky);
	}

	private static void checkOnServer(ClientGameTestContext ctx, TestServerContext server, String time, int expected) {
		server.runCommand("time set " + time);
		// The sky follows with the next tick.
		ctx.waitTicks(2);
		int there = server.computeOnServer(s -> (int) BlockPos.betweenClosedStream(LOW, HIGH).filter(pos -> appears(s.overworld(), pos)).count());
		if (there != expected) throw new AssertionError("the server lets a zombie appear at " + there + " places instead of " + expected + " at " + time);
	}

	/** Whether vanilla lets a zombie appear there in at least one of many tries. */
	private static boolean appears(ServerLevel level, BlockPos pos) {
		RandomSource random = RandomSource.create(pos.asLong());
		if (!SpawnPlacements.isSpawnPositionOk(EntityTypes.ZOMBIE, level, pos)) return false;
		if (!level.noCollision(EntityTypes.ZOMBIE.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) return false;
		for (int i = 0; i < TRIES; i++) {
			if (SpawnPlacements.checkSpawnRules(EntityTypes.ZOMBIE, level, EntitySpawnReason.NATURAL, pos, random)) return true;
		}
		return false;
	}

	private static void checkCount(String reply, int expected, String when) {
		if (!reply.contains("\n- dark_always n=" + expected + " ")) throw new AssertionError("find_dark_places " + when + ": expected n=" + expected + " but was <" + reply + ">");
	}

	private static String find(ClientGameTestContext ctx, McpTestClient mcp, BlockPos from, BlockPos to) {
		JsonObject args = new JsonObject();
		args.addProperty("x1", from.getX());
		args.addProperty("y1", from.getY());
		args.addProperty("z1", from.getZ());
		args.addProperty("x2", to.getX());
		args.addProperty("y2", to.getY());
		args.addProperty("z2", to.getZ());
		return mcp.call(ctx, "find_dark_places", args);
	}

	private static String corner(BlockPos pos) {
		return text(pos).replace(',', ' ');
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("find_dark_places " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
