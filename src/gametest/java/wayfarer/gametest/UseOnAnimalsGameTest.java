package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.core.result.NextStep;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.FRONT;
import static wayfarer.gametest.BlockScene.NOWHERE;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.expectWalked;
import static wayfarer.gametest.BlockScene.gameMode;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.removeVillager;
import static wayfarer.gametest.BlockScene.summonVillager;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;

/** {@code use} on animals in a real world: shears, milk and food. Where the scene does not need them to move, they have no AI and stand still. */
public class UseOnAnimalsGameTest implements FabricClientGameTest {
	/** The nearest place for an animal. */
	private static final BlockPos NEAR = FLOOR;
	private static final String NEAR_TEXT = text(NEAR);
	/** In reach, too, but farther away. */
	private static final BlockPos BESIDE = FLOOR.east(2);
	private static final String BESIDE_TEXT = text(BESIDE);
	private static final BlockPos FAR = FLOOR.south(3);
	private static final String AWAY = " | hint=go on with goto, and call get_surroundings to look for others";
	private static final String EATS_LATER = AWAY + "; an animal eats again within 5 minutes after it was fed or had young";
	/** A fed animal looks for another one for 600 ticks (vanilla, {@code Animal.setInLove}). */
	private static final int IN_LOVE_TICKS = 600;
	/** Whether the server allows no click on an animal, as some do in parts of their world. */
	private static volatile boolean protects;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseEntityCallback.EVENT.register((_, level, _, _, _) -> protects && !level.isClientSide() ? InteractionResult.FAIL : InteractionResult.PASS);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			shearsSheep(ctx, server, mcp);
			leavesTheLeadOn(ctx, server, mcp);
			milks(ctx, server, mcp);
			milksWithAStackOfBuckets(ctx, server, mcp);
			feedsTwoCowsThatHaveACalf(ctx, server, mcp);
			feedsTheGrownOneFirst(ctx, server, mcp);
			feedsACamel(ctx, server, mcp);
			feedsACowThatWalks(ctx, server, mcp);
			countsNoFoodThatComesIn(ctx, server, mcp);
			saysWhenItMayBeUsed(ctx, server, mcp);
			leavesAnArmadilloThatIsRolledUp(ctx, server, mcp);
			triesOnlySome(ctx, server, mcp);
			tellsWhenTheServerDoesNotAllowIt(ctx, server, mcp);
			reachesNoAnimal(ctx, server, mcp);
			needsOneTarget(ctx, server, mcp);
			doesNothingAsASpectator(ctx, server, mcp);
		}
	}

	/** The nearest one is a lamb, and the next one is taken; then that has no wool any more. */
	private static void shearsSheep(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// The second sheep stands near the edge, and its wool flies about, once in a while beyond that.
		String beyond = "fill 4 " + Y + " -3 9 " + Y + " 6 ";
		server.runCommand(beyond + "stone");
		carry(ctx, server, 0, List.of("stick", "shears"));
		summon(ctx, server, "sheep", NEAR, "Age:-24000");
		summon(ctx, server, "sheep", BESIDE, "Color:14b");
		String reply = use(ctx, mcp, "shears", "sheep");
		check("OK used=shears on=sheep pos=" + BESIDE_TEXT + "\ngot\n- red_wool", reply.replaceFirst(" n=[123]$", ""), "on a sheep behind a lamb");
		// Going back, they do not stop right in the middle of the block.
		GotoDriver.teleport(ctx, server, 0, FEET, 0);
		check("ERR NOT_ALLOWED | shears does nothing now to the sheep near you (too young: 1, sheared already: 1); the nearest is at " + NEAR_TEXT
			+ AWAY + "; the wool comes back when a sheep eats grass", use(ctx, mcp, "shears", "sheep"), "on the same sheep");
		removeAnimals(ctx, server);
		server.runCommand(beyond + "air");
	}

	/** Shears would cut the lead and leave the wool on. When the player holds the lead, any click would only make them let go of it. */
	private static void leavesTheLeadOn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, BESIDE, "oak_fence");
		summon(ctx, server, "sheep", NEAR, "leash:[I;" + BESIDE.getX() + "," + BESIDE.getY() + "," + BESIDE.getZ() + "]");
		ctx.waitFor(mc -> animals(mc.player.level(), Animal::isLeashed).size() == 1);
		check("ERR NOT_ALLOWED | shears does nothing now to the sheep near you (on a lead: 1); the nearest is at " + NEAR_TEXT
			+ AWAY + "; a click would only take the lead off", use(ctx, mcp, "shears", "sheep"), "on a sheep on a lead");
		removeAnimals(ctx, server);
		carry(ctx, server, 0, List.of("wheat"));
		summon(ctx, server, "cow", NEAR, "Age:0");
		server.runOnServer(s -> animals(s.overworld(), _ -> true).getFirst().setLeashedTo(player(s), true));
		ctx.waitFor(mc -> animals(mc.player.level(), cow -> cow.getLeashHolder() == mc.player).size() == 1);
		check("ERR NOT_ALLOWED | wheat does nothing now to the cow near you (on a lead: 1); the nearest is at " + NEAR_TEXT
			+ AWAY + "; a click would only take the lead off", use(ctx, mcp, "wheat", "cow"), "on a cow whose lead the player holds");
		expectCarried(ctx, server, "wheat 1", "after a cow on a lead");
		if (!server.computeOnServer(s -> animals(s.overworld(), _ -> true).getFirst().isLeashed())) throw new AssertionError("the cow should stay on the lead");
		removeAnimals(ctx, server);
		clear(ctx, server);
	}

	private static void milks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String kind : List.of("cow", "mooshroom", "goat")) {
			carry(ctx, server, 0, List.of("stick", "bucket"));
			summon(ctx, server, kind, NEAR, "Age:0");
			check("OK used=bucket on=" + kind + " pos=" + NEAR_TEXT + " carry=milk_bucket", use(ctx, mcp, "bucket", kind), "on a " + kind);
			expectCarried(ctx, server, "milk_bucket 1, stick 1", "after milking a " + kind);
			removeAnimals(ctx, server);
		}
		carry(ctx, server, 0, List.of("stick", "bucket"));
		summon(ctx, server, "cow", NEAR, "Age:-24000");
		check("ERR NOT_ALLOWED | bucket does nothing now to the cow near you (too young: 1); the nearest is at " + NEAR_TEXT + AWAY,
			use(ctx, mcp, "bucket", "cow"), "on a calf");
		removeAnimals(ctx, server);
	}

	private static void milksWithAStackOfBuckets(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		summon(ctx, server, "cow", NEAR, "Age:0");
		carry(ctx, server, 0, List.of("stick", "bucket 2"));
		check("OK used=bucket on=cow pos=" + NEAR_TEXT + " carry=milk_bucket", use(ctx, mcp, "bucket", "cow"), "with two buckets");
		expectCarried(ctx, server, "bucket 1, milk_bucket 1, stick 1", "after milking with two buckets");
		List<String> items = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, "stone_pickaxe"));
		items.set(1, "bucket 2");
		carry(ctx, server, 0, items);
		check("ERR NOT_USED | there is no room for milk_bucket in the inventory | hint=make room with drop, then call it again",
			use(ctx, mcp, "bucket", "cow"), "with two buckets and no room");
		removeAnimals(ctx, server);
	}

	/** The second call finds out that the nearest cow does not eat any more, and goes on to the other one. */
	private static void feedsTwoCowsThatHaveACalf(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "wheat 3"));
		summon(ctx, server, "cow", NEAR, "Age:0");
		summon(ctx, server, "cow", BESIDE, "Age:0");
		check("OK used=wheat on=cow pos=" + NEAR_TEXT + " left=2", use(ctx, mcp, "wheat", "cow"), "on two cows");
		check("OK used=wheat on=cow pos=" + BESIDE_TEXT + " left=1", use(ctx, mcp, "wheat", "cow"), "on two cows, one of them fed");
		check("ERR NOT_ALLOWED | wheat does nothing now to the cow near you (not hungry: 2); the nearest is at " + NEAR_TEXT
			+ EATS_LATER, use(ctx, mcp, "wheat", "cow"), "on two fed cows");
		expectCarried(ctx, server, "stick 1, wheat 1", "after two cows were fed");
		// They have to walk to each other.
		server.runCommand("execute as @e[type=cow] run data merge entity @s {NoAI:0b}");
		ctx.waitFor(mc -> animals(mc.player.level(), Animal::isBaby).size() == 1, IN_LOVE_TICKS);
		removeAnimals(ctx, server);
	}

	private static void feedsTheGrownOneFirst(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "wheat 3"));
		summon(ctx, server, "cow", NEAR, "Age:-24000");
		summon(ctx, server, "cow", BESIDE, "Age:0");
		check("OK used=wheat on=cow pos=" + BESIDE_TEXT + " left=2", use(ctx, mcp, "wheat", "cow"), "on a cow behind a calf");
		check("OK used=wheat on=cow pos=" + NEAR_TEXT + " baby=true left=1", use(ctx, mcp, "wheat", "cow"), "on a calf");
		expectCarried(ctx, server, "stick 1, wheat 1", "after a calf was fed");
		removeAnimals(ctx, server);
	}

	/** It is one that can be ridden, but needs no taming. The player must not get on. */
	private static void feedsACamel(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "cactus 2"));
		summon(ctx, server, "camel", NEAR, "Age:0");
		check("OK used=cactus on=camel pos=" + NEAR_TEXT + " left=1", use(ctx, mcp, "cactus", "camel"), "on a camel");
		check("ERR NOT_ALLOWED | cactus does nothing now to the camel near you (not hungry: 1); the nearest is at " + NEAR_TEXT
			+ EATS_LATER, use(ctx, mcp, "cactus", "camel"), "on a fed camel");
		expectCarried(ctx, server, "cactus 1, stick 1", "after a camel was fed");
		if (ctx.computeOnClient(mc -> mc.player.isPassenger())) throw new AssertionError("the player should not get on the camel");
		removeAnimals(ctx, server);
	}

	/** A cow walks to whoever holds wheat, up to 2.5 blocks from them (vanilla, {@code TemptGoal}). It is fed on the way. */
	private static void feedsACowThatWalks(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("wheat 2"));
		summon(ctx, server, "cow", FAR, "NoAI:0b");
		ctx.waitFor(mc -> animals(mc.player.level(), cow -> cow.getZ() < 3.6).size() == 1);
		String reply = use(ctx, mcp, "wheat", "cow");
		if (!reply.matches("OK used=wheat on=cow pos=\\S+ left=1")) throw new AssertionError("use on a cow that walks: was <" + reply + ">");
		removeAnimals(ctx, server);
	}

	/** The cow had young and does not eat, while the player picks up more wheat. */
	private static void countsNoFoodThatComesIn(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "wheat"));
		summon(ctx, server, "cow", NEAR, "Age:6000");
		var feeding = mcp.send("use", target("wheat", "cow"));
		ctx.waitFor(mc -> mc.player.getMainHandItem().is(Items.WHEAT));
		// Until the click is made.
		ctx.waitTicks(2);
		server.runCommand("give @a wheat");
		check("ERR NOT_ALLOWED | wheat does nothing now to the cow near you (not hungry: 1); the nearest is at " + NEAR_TEXT
			+ EATS_LATER, mcp.await(ctx, "use", feeding), "while wheat comes in");
		expectCarried(ctx, server, "stick 1, wheat 2", "after wheat came in");
		removeAnimals(ctx, server);
	}

	/** The cow does not eat, so the player waits for whether it does. */
	private static void saysWhenItMayBeUsed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "wheat"));
		summon(ctx, server, "cow", NEAR, "Age:6000");
		var feeding = mcp.send("use", target("wheat", "cow"));
		ctx.waitFor(mc -> mc.player.getMainHandItem().is(Items.WHEAT));
		// Until the click is made.
		ctx.waitTicks(2);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while using wheat on cow, after one use that the server had not confirmed yet"
			+ " | hint=call get_status until it no longer says paused=true, then go on", mcp.await(ctx, "use", feeding), "when paused after the click");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		removeAnimals(ctx, server);
	}

	/** It would take nothing, and the player would begin to eat the spider eye. */
	private static void leavesAnArmadilloThatIsRolledUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "spider_eye"));
		summon(ctx, server, "armadillo", NEAR, "state:\"scared\"");
		check("ERR NOT_ALLOWED | spider_eye does nothing now to the armadillo near you (rolled up: 1); the nearest is at " + NEAR_TEXT + AWAY
			+ "; it unrolls some seconds after no undead mob and no sprinting or riding player is near", use(ctx, mcp, "spider_eye", "armadillo"),
			"on an armadillo that is rolled up");
		removeAnimals(ctx, server);
	}

	/** Five had young and do not eat, and one farther away would. */
	private static void triesOnlySome(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "wheat_seeds"));
		for (BlockPos pos : List.of(NEAR.north(), NEAR.north().west(), NEAR.north().east(), NEAR, NEAR.east())) {
			summon(ctx, server, "chicken", pos, "Age:6000");
		}
		summon(ctx, server, "chicken", BESIDE, "Age:0");
		check("ERR NOT_USED | nothing came of using wheat_seeds on 5 chicken near you | hint=go next to the one at " + BESIDE_TEXT
			+ " with goto, then call use again",
			use(ctx, mcp, "wheat_seeds", "chicken"), "on five chickens that do not eat");
		expectCarried(ctx, server, "stick 1, wheat_seeds 1", "after five chickens did not eat");
		removeAnimals(ctx, server);
	}

	/** Only the server knows. The client shows a full bucket meanwhile, and wool that is still there. */
	private static void tellsWhenTheServerDoesNotAllowIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("shears", "bucket"));
		summon(ctx, server, "sheep", NEAR, "Age:0");
		summon(ctx, server, "cow", BESIDE, "Age:0");
		protects = true;
		check("ERR NOT_ALLOWED | shears does nothing now to the sheep near you (no reaction: 1); the nearest is at " + NEAR_TEXT + AWAY
			+ "; the server may not allow it here", use(ctx, mcp, "shears", "sheep"), "with shears where the server does not allow it");
		check("ERR NOT_USED | the server did not confirm using bucket on cow; it may not allow it here | hint=go to another place with goto, then call use again",
			use(ctx, mcp, "bucket", "cow"), "with the only bucket where the server does not allow it");
		protects = false;
		removeAnimals(ctx, server);
	}

	private static void reachesNoAnimal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "wheat"));
		check("ERR CANNOT_REACH | there is no cow near you"
				+ " | hint=call find_mobs with cow to look for one farther away, then go beside it with goto; when it finds none, go somewhere else and call it again", use(ctx, mcp, "wheat", "cow"),
			"without a cow");
		summon(ctx, server, "cow", FAR, "Age:0");
		expectWalked(ctx, server, "OK used=wheat on=cow pos=" + text(FAR) + " left=0 ", use(ctx, mcp, "wheat", "cow"), "use on a cow out of reach");
		carry(ctx, server, 0, List.of("stick", "wheat"));
		removeAnimals(ctx, server);

		summon(ctx, server, "cow", NEAR, "Age:0");
		BlockPos between = NEAR.north();
		summonVillager(ctx, server, between);
		expectWalked(ctx, server, "OK used=wheat on=cow pos=" + NEAR_TEXT + " left=0 ", use(ctx, mcp, "wheat", "cow"), "use on a cow behind a villager");
		removeVillager(ctx, server, between);
		removeAnimals(ctx, server);

		carry(ctx, server, 0, List.of("stick", "wheat"));
		summon(ctx, server, "cow", NEAR, "Age:0");
		server.runCommand("fill -3 " + FEET + " 1 3 " + (FEET + 2) + " 1 stone");
		BlockPos wall = FRONT.north();
		ctx.waitFor(mc -> !mc.level.getBlockState(wall.above().east()).isAir());
		check("ERR CANNOT_REACH | stone at " + text(wall) + " is in front of the cow at " + NEAR_TEXT
			+ NOWHERE + " | hint=" + NextStep.from("a place from which nothing is between you and it"), use(ctx, mcp, "wheat", "cow"), "behind a wall");
		expectCarried(ctx, server, "stick 1, wheat 1", "after no cow was in reach");
		removeAnimals(ctx, server);
		clear(ctx, server);
	}

	/** What an item takes comes from vanilla, so the lists of kinds are checked here. */
	private static void needsOneTarget(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("bucket", "carrot", "shears", "wheat"));
		String either = " | hint=give x, y and z of the place that is to change, or entity: cow, goat, mooshroom";
		JsonObject args = new JsonObject();
		args.addProperty("item", "bucket");
		check("ERR INVALID_ARGUMENT | nothing is named to use bucket on" + either, mcp.call(ctx, "use", args), "without a target");
		args.addProperty("x", 0);
		check("ERR INVALID_ARGUMENT | the position is incomplete, without y and z" + either, mcp.call(ctx, "use", args), "with a part of a position");
		args.addProperty("entity", "cow");
		check("ERR INVALID_ARGUMENT | both a position and an entity are named, but bucket is used on one thing" + either, mcp.call(ctx, "use", args),
			"with two targets");
		check("ERR INVALID_ARGUMENT | shears is not used on cow | hint=give x, y and z of the place that is to change, or entity: sheep", use(ctx, mcp, "shears", "cow"), "with shears on a cow");
		check("ERR INVALID_ARGUMENT | wheat is not used on pig | hint=give entity: cow, goat, mooshroom, sheep", use(ctx, mcp, "wheat", "pig"),
			"with wheat on a pig");
		check("ERR INVALID_ARGUMENT | carrot is used on an animal, and not on a position | hint=give entity: pig, rabbit; or call place_block for it",
			UseDriver.use(ctx, mcp, "carrot", FLOOR), "with a carrot on the floor");
		for (String harmful : List.of("wither_rose", "open_eyeblossom")) {
			check("ERR INVALID_ARGUMENT | use does not work with " + harmful + "; of what you carry it works with: bucket, carrot, shears, wheat"
				+ " | hint=call place_block for it", use(ctx, mcp, harmful, "bee"), "with a flower that harms bees");
		}
	}

	private static void doesNothingAsASpectator(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		gameMode(ctx, server, GameType.SPECTATOR);
		check("ERR NOT_ALLOWED | you cannot use items in spectator mode | hint=ask the user to change that, then call it again", use(ctx, mcp, "wheat", "cow"),
			"in spectator mode");
	}

	private static String use(ClientGameTestContext ctx, McpTestClient mcp, String item, String kind) {
		return mcp.call(ctx, "use", target(item, kind));
	}

	private static JsonObject target(String item, String kind) {
		JsonObject args = new JsonObject();
		args.addProperty("item", item);
		args.addProperty("entity", kind);
		return args;
	}

	/**
	 * Puts an animal into the middle of a block and waits until the client knows it.
	 *
	 * @param data what is special about it, as in a command; it has no AI unless this says so
	 */
	private static void summon(ClientGameTestContext ctx, TestServerContext server, String kind, BlockPos pos, String data) {
		String still = data.startsWith("NoAI") ? "" : "NoAI:1b,";
		server.runCommand("summon " + kind + " " + (pos.getX() + 0.5) + " " + pos.getY() + " " + (pos.getZ() + 0.5) + " {" + still + data + "}");
		ctx.waitFor(mc -> animals(mc.player.level(), animal -> animal.blockPosition().equals(pos)).size() == 1);
	}

	/** Takes them away together with what lies around. */
	private static void removeAnimals(ClientGameTestContext ctx, TestServerContext server) {
		// Without dying animals, which would still be there for a second.
		server.runCommand("tp @e[type=!player] 0.5 -200 0.5");
		ctx.waitFor(mc -> animals(mc.player.level(), _ -> true).isEmpty());
	}

	private static List<Animal> animals(Level level, Predicate<Animal> which) {
		return level.getEntitiesOfClass(Animal.class, new AABB(FLOOR).inflate(20), which);
	}
}
