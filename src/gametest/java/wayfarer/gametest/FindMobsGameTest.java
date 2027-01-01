package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import wayfarer.client.world.MobSearch;
import wayfarer.client.world.MobSight;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.text;

/**
 * {@code find_mobs} refuses outside a world, and in one tells where the nearest mobs of the kinds that the AI names are: also those behind stone and
 * as far away as there are monsters, but none farther. It says of which kinds there are none, and how far it has looked when the game knows less.
 */
public class FindMobsGameTest implements FabricClientGameTest {
	private static final BlockPos SLIME = new BlockPos(0, FEET, 20);
	/** The farthest that counts. */
	private static final BlockPos FAR_SLIME = new BlockPos(MobSearch.RADIUS, FEET, 0);
	private static final BlockPos FARMER = new BlockPos(-30, FEET, 0);
	private static final BlockPos VILLAGER = new BlockPos(-40, FEET, 0);
	/** 100 blocks to the side, so that the client knows it, but 135 in a straight line. */
	private static final BlockPos TOO_FAR = new BlockPos(100, FEET - 90, 0);
	private static final String IDS = "slime, minecraft:villager,husk,enderman";
	private static final int SHORT_VIEW = 4;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		check("ERR NOT_IN_WORLD | not in a world | hint=ask the user to open a world, then call get_status", find(ctx, mcp, "slime"), "on the title screen");

		int before = ctx.computeOnClient(mc -> mc.options.renderDistance().get());
		// As many chunks as it takes to know of mobs as far away as the tool looks.
		ctx.runOnClient(mc -> mc.options.renderDistance().set(SectionPos.blockToSectionCoord(MobSearch.RADIUS)));
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamerule spawn_mobs false");
			build(ctx, server);
			// In peaceful mode the game makes no monsters.
			server.runCommand("difficulty normal");
			ctx.waitFor(mc -> mc.level.getDifficulty() == Difficulty.NORMAL);
			knowsWhichKindsAreMobs(ctx);
			ctx.waitFor(mc -> !MobSearch.of(mc, mc.player, List.of(MobSight.kind("slime"))).partlyLoaded());
			server.runCommand("kill @e[type=!player]");
			server.runCommand("fill -3 " + Y + " 10 3 " + (FEET + 5) + " 10 stone");
			summon(ctx, server, "slime", SLIME, "Size:0");
			summon(ctx, server, "slime", FAR_SLIME, "Size:0");
			summon(ctx, server, "villager", FARMER, "VillagerData:{profession:farmer,level:1,type:plains}");
			summon(ctx, server, "villager", VILLAGER, "VillagerData:{profession:none,level:1,type:plains}");
			summon(ctx, server, "husk", TOO_FAR, "PersistenceRequired:1b");

			String start = "OK pos=0," + FEET + ",0 r=";
			String villagers = "\n- villager[farmer] pos=" + text(FARMER) + " dir=w dist=30\n- villager pos=" + text(VILLAGER) + " dir=w dist=40\nnot_found mobs=husk,enderman";
			String everything = start + MobSearch.RADIUS + "\n- slime n=2 pos=" + text(SLIME) + " dir=s dist=20 others=" + text(FAR_SLIME) + villagers;
			check(everything, find(ctx, mcp, IDS), "with everything loaded");
			check(start + "64\nnot_found mobs=cod", find(ctx, mcp, "cod"), "for a kind that the game knows less far");
			check("ERR INVALID_ARGUMENT | there is no mob slimes, player, oak_boat | hint=write the id of a mob, such as zombie or villager; for another player, "
				+ "call get_surroundings, which lists them under players", find(ctx, mcp, "slimes,cow,player,oak_boat"), "for what is no mob");

			ctx.runOnClient(mc -> mc.options.renderDistance().set(SHORT_VIEW));
			ctx.waitFor(mc -> mc.options.getEffectiveRenderDistance() == SHORT_VIEW && mobsAt(mc.level, FAR_SLIME).isEmpty());
			String near = "\n- slime pos=" + text(SLIME) + " dir=s dist=20" + villagers;
			check(start + "64" + near, find(ctx, mcp, IDS), "with a short view distance");

			// As right after coming to another place. There are no mobs in it.
			ctx.runOnClient(mc -> mc.level.getChunkSource().drop(new ChunkPos(0, -2)));
			check(start + "64 partly_loaded=true hint=\"a part of the area is still unknown: when nothing here fits, call find_mobs again; when it still says so, go 30 blocks on with goto in the direction in"
				+ " which you want to look, then call it again\"" + near, find(ctx, mcp, IDS), "with a chunk that is not loaded");
		} finally {
			ctx.runOnClient(mc -> mc.options.renderDistance().set(before));
		}
	}

	/** That the way to tell a kind of mob from others fits every kind in the game. */
	private static void knowsWhichKindsAreMobs(ClientGameTestContext ctx) {
		List<String> wrong = ctx.computeOnClient(mc -> BuiltInRegistries.ENTITY_TYPE.stream()
			.filter(kind -> kind.create(mc.level, EntitySpawnReason.COMMAND) instanceof Mob != MobSearch.isMob(kind)).map(MobSight::id).toList());
		if (!wrong.isEmpty()) throw new AssertionError("taken for mobs, or not, by mistake: " + wrong);
	}

	private static void summon(ClientGameTestContext ctx, TestServerContext server, String kind, BlockPos pos, String details) {
		server.runCommand("summon " + kind + " " + (pos.getX() + 0.5) + " " + pos.getY() + " " + (pos.getZ() + 0.5) + " {NoAI:1b,NoGravity:1b," + details + "}");
		ctx.waitFor(mc -> !mobsAt(mc.level, pos).isEmpty());
	}

	private static List<Mob> mobsAt(Level level, BlockPos pos) {
		return level.getEntitiesOfClass(Mob.class, new AABB(pos), Entity::isAlive);
	}

	private static String find(ClientGameTestContext ctx, McpTestClient mcp, String mobs) {
		JsonObject args = new JsonObject();
		args.addProperty("mobs", mobs);
		return mcp.call(ctx, "find_mobs", args);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("find_mobs " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
