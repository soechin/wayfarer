package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import java.util.List;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;

/** {@code attack} in a real world. Where the scene does not need the mobs to move, they have no AI and stand still. */
public class AttackGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final BlockPos BESIDE = FLOOR.east();
	/** As far away as there is floor, so that a zombie has to come. */
	private static final BlockPos FAR = FLOOR.south(3);
	private static final String AWAY = " | hint=look for others farther away";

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
			// On peaceful there are no monsters; those of the world stay away.
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("difficulty normal");
			// A zombie burns by day.
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set midnight");
			takesTheBestWeapon(ctx, server, mcp);
			keepsAZombieOffWithABareHand(ctx, server, mcp);
			sparesWhatStandsBesideTheMob(ctx, server, mcp);
			doesNotHitWhatIsSpared(ctx, server, mcp);
			doesNotHitThroughGlass(ctx, server, mcp);
			asksBeforeAFightThatWouldKill(ctx, server, mcp);
			reachesNoMob(ctx, server, mcp);
		}
	}

	private static void takesTheBestWeapon(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("cobblestone", "stone_pickaxe", "stone_sword"));
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		check("OK killed=husk pos=" + FLOOR_TEXT + " with=stone_sword health=20", attack(ctx, mcp, "husk", false), "on a husk");
		removeMobs(ctx, server);
		summon(ctx, server, "cow", FLOOR, "NoAI:1b");
		check("OK killed=cow pos=" + FLOOR_TEXT + " with=stone_sword health=20", attack(ctx, mcp, "cow", false), "on a cow");
		removeMobs(ctx, server);
	}

	/** The way the fight works: each hit pushes the zombie away before it is near enough to hit. */
	private static void keepsAZombieOffWithABareHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		summon(ctx, server, "zombie", FAR, "IsBaby:0b");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(mc.player.blockPosition()).inflate(8)).stream().anyMatch(Mob::isAggressive));
		String reply = attack(ctx, mcp, "zombie", false);
		if (!reply.matches("OK killed=zombie pos=\\S+ with=none health=20")) throw new AssertionError("attack on a zombie that comes: " + reply);
		removeMobs(ctx, server);
	}

	/** A sword also hits what is beside the mob. */
	private static void sparesWhatStandsBesideTheMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("cobblestone", "stone_sword"));
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		summonVillager(ctx, server, BESIDE);
		check("OK killed=husk pos=" + FLOOR_TEXT + " with=cobblestone health=20", attack(ctx, mcp, "husk", false), "beside a villager");
		boolean unhurt = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(LivingEntity.class, new AABB(BESIDE)).stream()
			.anyMatch(villager -> villager.getHealth() == villager.getMaxHealth()));
		if (!unhurt) throw new AssertionError("the villager should be unhurt");
		removeMobs(ctx, server);
	}

	private static void doesNotHitWhatIsSpared(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		summonVillager(ctx, server, FLOOR);
		check("ERR NOT_ALLOWED | attack does not hit the villager near you (belongs to a village: 1)" + AWAY, attack(ctx, mcp, "villager", true), "on a villager");
		removeMobs(ctx, server);
		summon(ctx, server, "cow", FLOOR, "NoAI:1b,CustomName:'Bella'");
		check("ERR NOT_ALLOWED | attack does not hit the cow near you (has a name: 1)" + AWAY, attack(ctx, mcp, "cow", true), "on a cow with a name");
		removeMobs(ctx, server);
		summon(ctx, server, "horse", FLOOR, "NoAI:1b,Tame:1b");
		check("ERR NOT_ALLOWED | attack does not hit the horse near you (tame: 1)" + AWAY, attack(ctx, mcp, "horse", true), "on a tame horse");
		removeMobs(ctx, server);
	}

	private static void doesNotHitThroughGlass(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, FRONT.north(), "glass");
		place(ctx, server, FLOOR.north(), "glass");
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		check("ERR CANNOT_REACH | glass at " + text(FRONT.north()) + " is in front of the husk at " + FLOOR_TEXT
			+ " | hint=go where nothing is between you and it", attack(ctx, mcp, "husk", false), "on a husk behind glass");
		removeMobs(ctx, server);
		clear(ctx, server);
	}

	private static void asksBeforeAFightThatWouldKill(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		summon(ctx, server, "hoglin", FLOOR, "NoAI:1b,IsImmuneToZombification:1b");
		check("ERR NOT_ALLOWED | fighting the hoglin with stone_sword would cost you about 33 health, and you have 20 | hint=get away, or call again "
			+ "with anyway=true", attack(ctx, mcp, "hoglin", false), "on a hoglin");
		check("OK killed=hoglin pos=" + FLOOR_TEXT + " with=stone_sword health=20", attack(ctx, mcp, "hoglin", true), "on a hoglin anyway");
		removeMobs(ctx, server);
	}

	private static void reachesNoMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		check("ERR CANNOT_REACH | there is no zombie near you | hint=get_surroundings lists the mobs around you", attack(ctx, mcp, "zombie", false), "on nothing");
		check("ERR INVALID_ARGUMENT | there is no mob dragonfly | hint=write its id, such as zombie; get_surroundings lists the ids of what is around you",
			attack(ctx, mcp, "dragonfly", false), "on what does not exist");
		summon(ctx, server, "cow", FAR, "NoAI:1b");
		String reply = attack(ctx, mcp, "cow", false);
		if (!reply.startsWith("ERR CANNOT_REACH | the next cow to attack is at " + text(FAR) + ", ")) throw new AssertionError("attack on a cow far away: " + reply);
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot attack in spectator mode | hint=ask the player, then try again", attack(ctx, mcp, "cow", false), "as a spectator");
		gameMode(ctx, server, GameType.SURVIVAL);
		removeMobs(ctx, server);
	}

	private static void summon(ClientGameTestContext ctx, TestServerContext server, String kind, BlockPos pos, String details) {
		server.runCommand("summon " + kind + " " + (pos.getX() + 0.5) + " " + pos.getY() + " " + (pos.getZ() + 0.5) + " {" + details + "}");
		ctx.waitFor(mc -> !mc.level.getEntitiesOfClass(Mob.class, new AABB(pos)).isEmpty());
	}

	/** Also what they have dropped, which the player would pick up. */
	private static void removeMobs(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("tp @e[type=!player] 0.5 -200 0.5");
		server.runCommand("kill @e[type=!player]");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(0, FEET, 0)).inflate(8)).isEmpty());
	}

	private static String attack(ClientGameTestContext ctx, McpTestClient mcp, String entity, boolean anyway) {
		JsonObject args = new JsonObject();
		args.addProperty("entity", entity);
		if (anyway) args.addProperty("anyway", true);
		return mcp.call(ctx, "attack", args);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("attack " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
