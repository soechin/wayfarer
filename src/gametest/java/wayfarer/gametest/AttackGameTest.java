package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import wayfarer.core.attacking.HuntProgress;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.isItem;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.placeDoor;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.MobScene.BEHIND;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.anger;
import static wayfarer.gametest.MobScene.attackAsItComes;
import static wayfarer.gametest.MobScene.dropLoot;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.MobScene.widen;

/** {@code attack} in a real world. Where the scene does not need the mobs to move, they have no AI and stand still. */
public class AttackGameTest implements FabricClientGameTest {
	private static final String FLOOR_TEXT = text(FLOOR);
	private static final BlockPos BESIDE = FLOOR.east();
	/** 5 blocks away, which is out of reach. */
	private static final BlockPos FAR = FLOOR.south(3);
	private static final String AWAY = " | hint=go on with goto, and call get_surroundings to look for others";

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
			dropLoot(server, false);
			widen(ctx, server);
			takesTheBestWeapon(ctx, server, mcp);
			keepsAZombieOffWithABareHand(ctx, server, mcp);
			raisesTheShield(ctx, server, mcp);
			goesAfterAnAnimal(ctx, server, mcp);
			staysAfterAnAnimalThatGoesFartherAway(ctx, server, mcp);
			goesOnWhileItIsInTheAir(ctx, server, mcp);
			sprintsAfterAnAnimal(ctx, server, mcp);
			hitsAnAnimalOnALedge(ctx, server, mcp);
			goesAfterAnAnimalThatHurtsOnlyItsPrey(ctx, server, mcp);
			goesOnWithAnAnimalBesideAMobThatCannotCome(ctx, server, mcp);
			sparesWhatStandsBesideTheMob(ctx, server, mcp);
			doesNotHitWhatIsSpared(ctx, server, mcp);
			goesAfterACalmMob(ctx, server, mcp);
			goesAfterACalmMobThatWalks(ctx, server, mcp);
			goesAfterOneThatTeleports(ctx, server, mcp);
			asksAgainWhereTheFightWouldBegin(ctx, server, mcp);
			reckonsWithThoseAroundTheMob(ctx, server, mcp);
			goesAroundGlass(ctx, server, mcp);
			asksBeforeAFightThatWouldKill(ctx, server, mcp);
			asksBeforeAFightWithARider(ctx, server, mcp);
			hitsARiderWithASword(ctx, server, mcp);
			reachesNoMob(ctx, server, mcp);
		}
	}

	private static void takesTheBestWeapon(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("cobblestone", "stone_pickaxe", "stone_sword"));
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		checkWon("OK killed=husk pos=" + FLOOR_TEXT + " with=stone_sword health=20", attack(ctx, mcp, "husk", false), "on a husk");
		reset(ctx, server);
		summon(ctx, server, "cow", FLOOR, "NoAI:1b");
		checkWon("OK killed=cow pos=" + FLOOR_TEXT + " with=stone_sword health=20", attack(ctx, mcp, "cow", false), "on a cow");
		reset(ctx, server);
	}

	/** The way the fight works: each hit pushes the zombie away before it is near enough to hit. */
	private static void keepsAZombieOffWithABareHand(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		// It would take 22 hits to kill a healthy one, which pushes it farther than there is floor.
		String reply = attackAsItComes(ctx, server, mcp, "zombie", BEHIND, "IsBaby:0b,Health:6f");
		if (!reply.matches("OK killed=zombie pos=\\S+ with=none health=20( you=\\S+)?\ngot none=true")) throw new AssertionError("attack on a zombie that comes: " + reply);
		reset(ctx, server);
	}

	private static void raisesTheShield(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		server.runCommand("item replace entity @a weapon.offhand with shield");
		ctx.waitFor(mc -> isItem(mc.player.getOffhandItem(), "shield"));
		summon(ctx, server, "hoglin", FLOOR, "NoAI:1b,IsImmuneToZombification:1b");
		// A blow on the shield moves the player, too, and this hoglin does not follow them.
		server.runCommand("attribute @p knockback_resistance base set 1");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "hoglin");
		var fight = mcp.send("attack", args);
		// They wait behind the shield for the first blow of a mob that is so near. The server can count it as raised a tick after the client.
		while (!server.computeOnServer(s -> player(s).isBlocking())) {
			if (fight.isDone()) throw new AssertionError("the player should raise the shield before the hoglin is dead");
			ctx.waitTick();
		}
		server.runCommand("damage @p 6 mob_attack by @e[type=hoglin,limit=1]");
		checkWon("OK killed=hoglin pos=" + text(FLOOR) + " with=stone_sword health=20", mcp.await(ctx, "attack", fight), "on a hoglin that hits the shield");
		ctx.waitFor(mc -> !mc.player.isUsingItem());
		if (ctx.computeOnClient(mc -> mc.player.getOffhandItem().getDamageValue()) == 0) throw new AssertionError("the shield should have stopped the blow");
		server.runCommand("attribute @p knockback_resistance base reset");
		reset(ctx, server);
	}

	private static void goesAfterAnAnimal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		// The young one is nearer.
		summon(ctx, server, "cow", FLOOR.south(1), "NoAI:1b,Age:-24000");
		summon(ctx, server, "cow", FAR, "NoAI:1b");
		dropLoot(server, true);
		String killed = attack(ctx, mcp, "cow", false);
		dropLoot(server, false);
		// How much it drops depends on chance, and there can be leather, too.
		Matcher told = Pattern.compile("OK killed=cow pos=" + text(FAR) + " with=stone_sword health=20 you=(\\S+)\ngot(\n- (beef|leather) n=\\d)+").matcher(killed);
		// The player stays where they have picked it up, but can still slide over the edge of a block after the reply.
		BlockPos here = ctx.computeOnClient(mc -> mc.player.blockPosition());
		if (!told.matches() || !killed.contains("- beef ") || BlockPos.betweenClosedStream(here.offset(-1, 0, -1), here.offset(1, 0, 1)).noneMatch(one -> text(one).equals(told.group(1)))) {
			throw new AssertionError("attack on a cow that is 5 blocks away: " + killed);
		}
		reset(ctx, server);
		// Around the cow, so that there is no way to it.
		for (BlockPos fence : List.of(FAR.north(), FAR.south(), FAR.east(), FAR.west())) place(ctx, server, fence, "oak_fence");
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		summon(ctx, server, "cow", FAR, "NoAI:1b");
		String reply = attack(ctx, mcp, "cow", false);
		if (!reply.startsWith("ERR NO_PATH | no walking route to " + text(FAR)) || !reply.contains(" | hint=go to others, ") || !reply.contains("ask the user first")) throw new AssertionError("attack on a cow in a fence: " + reply);
		// Farther away than that one.
		BlockPos free = new BlockPos(-3, FEET, 6);
		summon(ctx, server, "cow", free, "NoAI:1b");
		checkWon("OK killed=cow pos=" + text(free) + " with=stone_sword health=20", attack(ctx, mcp, "cow", false), "on a cow in a fence and a free one");
		reset(ctx, server);
		clear(ctx, server);
		// Across the whole floor.
		server.runCommand("fill -3 " + FEET + " 2 3 " + (FEET + 2) + " 2 stone");
		placeDoor(ctx, server, new BlockPos(2, FEET, 2), "oak_door", "facing=south,open=true");
		summon(ctx, server, "cow", FAR, "NoAI:1b");
		checkWon("OK killed=cow pos=" + text(FAR) + " with=stone_sword health=20", attack(ctx, mcp, "cow", false), "on a cow behind an open door");
		reset(ctx, server);
		clear(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	/** From just near enough to farther away than where the player would set out for it. */
	private static void staysAfterAnAnimalThatGoesFartherAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		GotoDriver.teleport(ctx, server, 0, FEET, 6);
		BlockPos first = new BlockPos(0, FEET, 6 - HuntProgress.FARTHEST);
		BlockPos then = first.north(3);
		summon(ctx, server, "cow", first, "NoAI:1b");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "cow");
		var hunt = mcp.send("attack", args);
		ctx.waitFor(mc -> mc.player.getZ() < 6.4);
		server.runCommand("tp @e[type=cow,limit=1] 0.5 " + FEET + " " + (then.getZ() + 0.5));
		checkWon("OK killed=cow pos=" + text(then) + " with=stone_sword health=20", mcp.await(ctx, "attack", hunt), "on a cow that goes farther away");
		reset(ctx, server);
	}

	/** As in the middle of a high jump, where there is no way to it. The player looks for a new way once a second. */
	private static void goesOnWhileItIsInTheAir(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		BlockPos cow = new BlockPos(0, FEET, -24);
		summon(ctx, server, "cow", cow, "NoAI:1b");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "cow");
		var hunt = mcp.send("attack", args);
		ctx.waitFor(mc -> mc.player.getZ() < -3);
		server.runCommand("tp @e[type=cow,limit=1] 0.5 " + (FEET + 3) + " " + (cow.getZ() + 0.5));
		double before = ctx.computeOnClient(mc -> mc.player.getZ());
		ctx.waitTicks(30);
		double gone = before - ctx.computeOnClient(mc -> mc.player.getZ());
		// Vanilla: whoever walks gets on by 0.216 blocks in a tick, so by 6.5 in this time. Who stops for a second gets on by less than half of that.
		if (gone < 5) throw new AssertionError("the player should go on while the cow is in the air, but went " + gone + " blocks");
		server.runCommand("tp @e[type=cow,limit=1] 0.5 " + FEET + " " + (cow.getZ() + 0.5));
		checkWon("OK killed=cow pos=" + text(cow) + " with=stone_sword health=20", mcp.await(ctx, "attack", hunt), "on a cow that was in the air");
		reset(ctx, server);
	}

	/** With as much food as for a {@code goto}. With one point less, they walk. */
	private static void sprintsAfterAnAnimal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos cow = new BlockPos(0, FEET, -24);
		for (int food : new int[] {FoodConstants.HEAL_LEVEL, FoodConstants.HEAL_LEVEL + 1}) {
			carry(ctx, server, 0, List.of("stone_sword"));
			GotoDriver.feed(ctx, server, food);
			summon(ctx, server, "cow", cow, "NoAI:1b");
			JsonObject args = new JsonObject();
			args.addProperty("entity", "cow");
			var hunt = mcp.send("attack", args);
			boolean sprinted = false;
			while (!hunt.isDone()) {
				ctx.waitTick();
				// Only on the way: in a fight, other rules say when to sprint.
				sprinted |= ctx.computeOnClient(mc -> mc.player.isSprinting() && mc.player.getZ() > -16);
			}
			checkWon("OK killed=cow pos=" + text(cow) + " with=stone_sword health=20", mcp.await(ctx, "attack", hunt), "on a cow with " + food + " food points");
			if (sprinted != food > FoodConstants.HEAL_LEVEL) throw new AssertionError("with " + food + " food points, the player went to the cow " + (sprinted ? "at a sprint" : "at a walk"));
			reset(ctx, server);
		}
		GotoDriver.feed(ctx, server, FoodConstants.MAX_FOOD);
	}

	/**
	 * The cow is on a ledge 2 blocks below the edge of the floor. A block at the height of the head keeps the player from the only place from which they could
	 * drop to it. The cow could jump down on the other side and walk up to them over the steps.
	 */
	private static void hitsAnAnimalOnALedge(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		BlockPos cow = new BlockPos(1, FEET - 2, 7);
		List<BlockPos> steps = List.of(cow.below(), new BlockPos(1, FEET - 5, 8), new BlockPos(1, FEET - 4, 9), new BlockPos(2, FEET - 3, 9),
			new BlockPos(3, FEET - 2, 9), new BlockPos(3, FEET - 1, 8), new BlockPos(3, FEET - 1, 7));
		for (BlockPos step : steps) place(ctx, server, step, "stone");
		place(ctx, server, new BlockPos(1, FEET + 1, 6), "stone");
		summon(ctx, server, "cow", cow, "NoAI:1b");
		checkWon("OK killed=cow pos=" + text(cow) + " with=stone_sword health=20", attack(ctx, mcp, "cow", false), "on a cow on a ledge");
		reset(ctx, server);
		for (BlockPos step : steps) place(ctx, server, step, "air");
		clear(ctx, server);
	}

	/** Vanilla: a frog has an attack damage of 10, but eats only slimes and magma cubes. */
	private static void goesAfterAnAnimalThatHurtsOnlyItsPrey(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		summon(ctx, server, "frog", FAR, "NoAI:1b");
		checkWon("OK killed=frog pos=" + text(FAR) + " with=stone_sword health=20", attack(ctx, mcp, "frog", false), "on a frog that is 5 blocks away");
		reset(ctx, server);
	}

	private static void goesOnWithAnAnimalBesideAMobThatCannotCome(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// With less than that the player would get away from the husk.
		carry(ctx, server, 0, List.of("iron_sword"));
		BlockPos cage = new BlockPos(0, FEET, -3);
		server.runCommand("fill -1 " + FEET + " -4 1 " + (FEET + 2) + " -2 glass hollow");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(cage.south()) && !mc.level.isEmptyBlock(cage.north()));
		summon(ctx, server, "husk", cage, "NoAI:1b");
		// So healthy that the husk joins in before it is dead.
		summon(ctx, server, "cow", FLOOR, "NoAI:1b,Health:40f,attributes:[{id:max_health,base:40}]");
		server.runCommand("attribute @p knockback_resistance base set 1");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "cow");
		var hunt = mcp.send("attack", args);
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Mob.class, new AABB(FLOOR)).stream().anyMatch(cow -> cow.hurtTime > 0));
		server.runCommand("damage @p 1 mob_attack by @e[type=husk,limit=1]");
		String reply = mcp.await(ctx, "attack", hunt);
		if (!reply.startsWith("OK killed=cow pos=" + FLOOR_TEXT + " with=iron_sword")) throw new AssertionError("attack on a cow with a husk in a cage nearby: " + reply);
		server.runCommand("attribute @p knockback_resistance base reset");
		reset(ctx, server);
		// The other way around: the husk is after the player before they have hit the cow.
		summon(ctx, server, "husk", cage, "NoAI:1b");
		anger(ctx, server, cage);
		summon(ctx, server, "cow", FLOOR, "NoAI:1b");
		String second = attack(ctx, mcp, "cow", false);
		if (!second.startsWith("OK killed=cow pos=" + FLOOR_TEXT + " with=iron_sword")) throw new AssertionError("attack on a cow with an angry husk in a cage nearby: " + second);
		reset(ctx, server);
		clear(ctx, server);
	}

	/** A sword also hits what is beside the mob. */
	private static void sparesWhatStandsBesideTheMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("cobblestone", "stone_sword"));
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		summonVillager(ctx, server, BESIDE);
		checkWon("OK killed=husk pos=" + FLOOR_TEXT + " with=cobblestone health=20", attack(ctx, mcp, "husk", false), "beside a villager");
		expectUnhurt(server, BESIDE, "villager");
		reset(ctx, server);
	}

	/** That what is left alive there has lost no health. */
	private static void expectUnhurt(TestServerContext server, BlockPos pos, String what) {
		boolean unhurt = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(LivingEntity.class, new AABB(pos)).stream()
			.anyMatch(one -> one.getHealth() == one.getMaxHealth()));
		if (!unhurt) throw new AssertionError("the " + what + " should be unhurt");
	}

	private static void doesNotHitWhatIsSpared(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		summonVillager(ctx, server, FLOOR);
		check("ERR NOT_ALLOWED | attack does not hit the villager near you (belongs to a village: 1)" + AWAY, attack(ctx, mcp, "villager", true), "on a villager");
		reset(ctx, server);
		summon(ctx, server, "cow", FLOOR, "NoAI:1b,CustomName:'Bella'");
		check("ERR NOT_ALLOWED | attack does not hit the cow near you (has a name: 1)" + AWAY, attack(ctx, mcp, "cow", true), "on a cow with a name");
		reset(ctx, server);
		summon(ctx, server, "horse", FLOOR, "NoAI:1b,Tame:1b");
		check("ERR NOT_ALLOWED | attack does not hit the horse near you (tame: 1)" + AWAY, attack(ctx, mcp, "horse", true), "on a tame horse");
		reset(ctx, server);
	}

	private static void goesAfterACalmMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		summon(ctx, server, "enderman", FAR, "NoAI:1b");
		checkWon("OK killed=enderman pos=" + text(FAR) + " with=stone_sword health=20", attack(ctx, mcp, "enderman", false), "on a calm enderman that is 5 blocks away");
		reset(ctx, server);
		// On a pillar, to which there is no way.
		server.runCommand("fill 0 " + FEET + " -9 0 " + (FEET + 4) + " -9 stone");
		BlockPos top = new BlockPos(0, FEET + 5, -9);
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(top.below()));
		summon(ctx, server, "enderman", top, "NoAI:1b");
		String reply = attack(ctx, mcp, "enderman", false);
		if (!reply.startsWith("ERR NO_PATH | no walking route to " + text(top)) || !reply.contains("go to others, which find_mobs lists")) throw new AssertionError("attack on an enderman on a pillar: " + reply);
		reset(ctx, server);
		server.runCommand("fill 0 " + FEET + " -9 0 " + (FEET + 4) + " -9 air");
		ctx.waitFor(mc -> mc.level.isEmptyBlock(top.below()));
	}

	/** A clay pigeon: the server moves it to and fro, as slowly as a calm enderman strolls. It begins farther away than what the AI is told of around the player. */
	private static void goesAfterACalmMobThatWalks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		BlockPos start = new BlockPos(0, FEET, -24);
		summon(ctx, server, "enderman", start, "NoAI:1b");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "enderman");
		var hunt = mcp.send("attack", args);
		for (int t = 0; !hunt.isDone(); t++) {
			double x = start.getX() + 0.5 + 8 * Math.sin(t / 80.0);
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(Enderman.class, new AABB(start).inflate(16)).forEach(one -> one.setPos(x, one.getY(), one.getZ())));
			ctx.waitTick();
		}
		String reply = mcp.await(ctx, "attack", hunt);
		if (!reply.matches("OK killed=enderman pos=\\S+ with=stone_sword health=20 you=\\S+\ngot none=true")) throw new AssertionError("attack on a calm enderman that walks: " + reply);
		reset(ctx, server);
	}

	/** Once the player has hit it, and farther away than they would set out for one. */
	private static void goesAfterOneThatTeleports(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		server.runCommand("fill -3 " + Y + " -43 3 " + Y + " -31 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(3, Y, -31)));
		summon(ctx, server, "enderman", new BlockPos(0, FEET, -2), "NoAI:1b");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "enderman");
		var fight = mcp.send("attack", args);
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Enderman.class, mc.player.getBoundingBox().inflate(8)).stream().anyMatch(one -> one.hurtTime > 0));
		server.runCommand("tp @e[type=enderman,limit=1] 0.5 " + FEET + " -39.5");
		String reply = mcp.await(ctx, "attack", fight);
		if (!reply.matches("OK killed=enderman pos=\\S+ with=stone_sword health=20 you=\\S+,-3\\d\ngot none=true")) {
			throw new AssertionError("attack on an enderman that teleports: " + reply);
		}
		server.runCommand("fill -3 " + Y + " -43 3 " + Y + " -31 air");
		reset(ctx, server);
	}

	/** The player loses health on the way. */
	private static void asksAgainWhereTheFightWouldBegin(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		summon(ctx, server, "wither_skeleton", new BlockPos(0, FEET, -14), "NoAI:1b,equipment:{mainhand:{id:stone_sword}}");
		JsonObject args = new JsonObject();
		args.addProperty("entity", "wither_skeleton");
		var hunt = mcp.send("attack", args);
		ctx.waitFor(mc -> mc.player.getZ() < -2);
		server.runCommand("attribute @p max_health base set 8");
		String reply = mcp.await(ctx, "attack", hunt);
		if (!reply.startsWith("ERR NOT_ALLOWED | fighting the wither_skeleton with your bare hand could cost you 8 health, and you have 8 | ")) {
			throw new AssertionError("attack on a wither skeleton with less health on the way: " + reply);
		}
		boolean unhurt = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(WitherSkeleton.class, new AABB(BEHIND).inflate(16)).stream()
			.allMatch(one -> one.getHealth() == one.getMaxHealth()));
		if (!unhurt) throw new AssertionError("the wither skeleton should be unhurt");
		heal(ctx, server);
		reset(ctx, server);
	}

	/** Those that would join in are near the mob, and not near the player. */
	private static void reckonsWithThoseAroundTheMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		for (int x = -4; x <= 4; x++) summon(ctx, server, "zombified_piglin", new BlockPos(x, FEET, -24), "NoAI:1b,IsBaby:0b");
		String reply = attack(ctx, mcp, "zombified_piglin", false);
		if (!reply.startsWith("ERR NOT_ALLOWED | fighting the zombified_piglin and the 8 other mobs that are after you with your bare hand could cost you ")) {
			throw new AssertionError("attack on one of 9 zombified piglins: " + reply);
		}
		if (ctx.computeOnClient(mc -> mc.player.getZ()) < 0) throw new AssertionError("the player should not set out for a fight that would kill them");
		reset(ctx, server);
	}

	private static void goesAroundGlass(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		place(ctx, server, FRONT.north(), "glass");
		place(ctx, server, FLOOR.north(), "glass");
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		checkWon("OK killed=husk pos=" + FLOOR_TEXT + " with=stone_sword health=20", attack(ctx, mcp, "husk", false), "on a husk behind glass");
		reset(ctx, server);
		clear(ctx, server);
	}

	private static void asksBeforeAFightThatWouldKill(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of());
		summon(ctx, server, "warden", FLOOR, "NoAI:1b,Health:1f");
		// Vanilla: a single hit of a warden costs 30 health on normal difficulty, and it strikes every 18 ticks. Derived: nothing keeps it off, so the one hit
		// that kills it, which takes 10 ticks, costs 30 * 10 / 18, and one blow more is added.
		check("ERR NOT_ALLOWED | fighting the warden with your bare hand could cost you 47 health, and you have 20 | hint=go away from it with goto; to fight"
			+ " although it may kill you, call attack again with anyway=true", attack(ctx, mcp, "warden", false), "on a warden");
		// Vanilla: 4 health for each level, which a hit takes first. That makes 48.
		server.runCommand("effect give @a absorption infinite 6");
		ctx.waitFor(mc -> mc.player.getAbsorptionAmount() == 28);
		checkWon("OK killed=warden pos=" + FLOOR_TEXT + " with=none health=20", attack(ctx, mcp, "warden", false), "on a warden with golden hearts");
		server.runCommand("effect clear @a");
		ctx.waitFor(mc -> mc.player.getAbsorptionAmount() == 0);
		reset(ctx, server);
		summon(ctx, server, "warden", FLOOR, "NoAI:1b,Health:1f");
		checkWon("OK killed=warden pos=" + FLOOR_TEXT + " with=none health=20", attack(ctx, mcp, "warden", true), "on a warden anyway");
		reset(ctx, server);
		server.runCommand("attribute @p max_health base set 8");
		ctx.waitFor(mc -> mc.player.getHealth() == 8);
		summon(ctx, server, "wither_skeleton", FLOOR, "NoAI:1b,equipment:{mainhand:{id:stone_sword}}");
		// Vanilla: 4 of its own, which is more than its kind begins with, and 4 of the sword.
		check("ERR NOT_ALLOWED | fighting the wither_skeleton with your bare hand could cost you 8 health, and you have 8 | hint=go away from it with goto; to fight"
			+ " although it may kill you, call attack again with anyway=true", attack(ctx, mcp, "wither_skeleton", false), "on a wither skeleton");
		heal(ctx, server);
		reset(ctx, server);
	}

	/**
	 * Nothing keeps off a rider whose horse is faster than the player walks back. Derived: the 6 hits that kill the zombie take 10 ticks each, so it strikes 3 times
	 * meanwhile, and one blow more is added. Vanilla: a blow costs 3 health, and 5 more with the sword. With the spear a horse is 1.4
	 * times as fast, which makes 4.9 blocks a second here. For each of them the spear adds 0.95, which is 4 more.
	 */
	private static void asksBeforeAFightWithARider(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		asksBeforeAFightWithARider(ctx, server, mcp, "iron_sword", 0.35, 4 * 8);
		asksBeforeAFightWithARider(ctx, server, mcp, "iron_spear", 0.24, 4 * 7);
	}

	private static void asksBeforeAFightWithARider(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String weapon, double speed, int cost) {
		summon(ctx, server, "zombie_horse", BEHIND, "NoAI:1b,attributes:[{id:movement_speed,base:" + speed + "}],"
			+ "Passengers:[{id:zombie,NoAI:1b,IsBaby:0b,equipment:{mainhand:{id:" + weapon + "}}}]");
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Zombie.class, new AABB(BEHIND).inflate(2)).stream().anyMatch(one -> one.isPassenger() && !one.getMainHandItem().isEmpty()));
		check("ERR NOT_ALLOWED | fighting the zombie with stone_sword could cost you " + cost + " health, and you have 20 | hint=go away from it with goto; to fight"
			+ " although it may kill you, call attack again with anyway=true", attack(ctx, mcp, "zombie", false), "on a zombie with an " + weapon + " on a horse");
		reset(ctx, server);
	}

	/** Although the sword hits the horse as well, which is no monster, also when that carries another one. A horse with a name is spared. */
	private static void hitsARiderWithASword(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		String rider = "NoAI:1b,Passengers:[{id:zombie,NoAI:1b,IsBaby:0b}]";
		summon(ctx, server, "zombie_horse", FLOOR, rider);
		String won = attack(ctx, mcp, "zombie", false);
		if (!won.startsWith("OK killed=zombie ") || !won.contains(" with=stone_sword health=20")) throw new AssertionError("attack on a zombie on a horse: " + won);
		reset(ctx, server);
		summon(ctx, server, "husk", FLOOR, "NoAI:1b");
		summon(ctx, server, "zombie_horse", BESIDE, rider);
		String beside = attack(ctx, mcp, "husk", false);
		if (!beside.startsWith("OK killed=husk ") || !beside.contains(" with=stone_sword ")) throw new AssertionError("attack on a husk beside a zombie on a horse: " + beside);
		reset(ctx, server);
		summon(ctx, server, "zombie_horse", FLOOR, rider + ",CustomName:Star");
		String spared = attack(ctx, mcp, "zombie", false);
		if (!spared.startsWith("OK killed=zombie ")) throw new AssertionError("attack on a zombie on a horse with a name: " + spared);
		expectUnhurt(server, FLOOR, "horse with a name");
		reset(ctx, server);
	}

	/** Gives the player all of their health back, and as much as in vanilla. */
	private static void heal(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("attribute @p max_health base reset");
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == 20);
	}

	private static void reachesNoMob(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		check("ERR CANNOT_REACH | there is no zombie near you"
				+ " | hint=call find_mobs with zombie to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again", attack(ctx, mcp, "zombie", false), "on nothing");
		check("ERR INVALID_ARGUMENT | there is no mob dragonfly | hint=write its id, such as zombie; get_surroundings lists the ids of what is around you",
			attack(ctx, mcp, "dragonfly", false), "on what does not exist");
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot attack in spectator mode"
				+ " | hint=ask the user to change that, then call it again", attack(ctx, mcp, "husk", false), "as a spectator");
		gameMode(ctx, server, GameType.SURVIVAL);
		reset(ctx, server);
	}

	/** Also puts the player back, who moves in a fight. */
	private static void reset(ClientGameTestContext ctx, TestServerContext server) {
		removeMobs(ctx, server);
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
	}

	private static String attack(ClientGameTestContext ctx, McpTestClient mcp, String entity, boolean anyway) {
		JsonObject args = new JsonObject();
		args.addProperty("entity", entity);
		if (anyway) args.addProperty("anyway", true);
		return mcp.call(ctx, "attack", args);
	}

	/** That it is dead and has dropped nothing. Where the player is by then depends on the fight. */
	private static void checkWon(String expected, String actual, String when) {
		check(expected + "\ngot none=true", actual.replaceFirst(" you=\\S+", ""), when);
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("attack " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
