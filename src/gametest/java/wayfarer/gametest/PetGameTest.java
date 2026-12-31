package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import wayfarer.client.PauseControls;
import wayfarer.client.control.UseKey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;

/** Pets of the player: how the lists tell them from other animals, that they sit down and get up, and that food heals them. None of them walks by itself. */
public class PetGameTest implements FabricClientGameTest {
	private static final String FOREIGN = "NoAI:1b,Owner:[I;1,2,3,4]";
	private static final String OTHERS = "go on with goto, and call get_surroundings to look for others";
	/** Whether the server lets nobody click on an animal, as where a place is protected. */
	private static volatile boolean forbidden;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseEntityCallback.EVENT.register((_, level, _, _, _) -> forbidden && !level.isClientSide() ? InteractionResult.FAIL : InteractionResult.PASS);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			tellsWhoseTheyAre(ctx, server, mcp);
			sitsAndStands(ctx, server, mcp);
			tellsOneAfterTheOther(ctx, server, mcp);
			walksToIt(ctx, server, mcp);
			clicksWithNothingThatIsUsedUp(ctx, server, mcp);
			getsOneUpThatSatDownByItself(ctx, server, mcp);
			waitsWhenTheOwnerWasHurt(ctx, server, mcp);
			leavesOthersAlone(ctx, server, mcp);
			tellsNoneInWaterToSit(ctx, server, mcp);
			saysWhenItDidNotObey(ctx, server, mcp);
			saysWhenItEndsEarly(ctx, server, mcp);
			healsUntilItIsWhole(ctx, server, mcp);
			healsWithAllThatThereIs(ctx, server, mcp);
			feedsNoneThatIsNotHurt(ctx, server, mcp);
			healsACatBeforeItTamesOne(ctx, server, mcp);
		} finally {
			// The game goes on with the next test, and an event keeps what is registered.
			forbidden = false;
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

	private static void sitsAndStands(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (String kind : List.of("wolf", "cat", "parrot")) {
			own(ctx, server, kind, FLOOR);
			String at = "OK pet=" + kind + " pos=" + text(FLOOR) + " state=";
			check(at + "sit", order(ctx, mcp, kind, "sit"), kind + " sit");
			expectSitting(server, FLOOR, true, kind + " sit");
			check(at + "stand", order(ctx, mcp, kind, "stand"), kind + " stand");
			expectSitting(server, FLOOR, false, kind + " stand");
			check(at + "stand changed=false", order(ctx, mcp, kind, "stand"), kind + " stand again");
			expectSitting(server, FLOOR, false, kind + " stand again");
			MobScene.removeMobs(ctx, server);
		}
	}

	private static void tellsOneAfterTheOther(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos other = FLOOR.east();
		own(ctx, server, "wolf", FLOOR);
		own(ctx, server, "wolf", other);
		check("OK pet=wolf pos=" + text(FLOOR) + " state=sit more=1", order(ctx, mcp, "wolf", "sit"), "sit with two");
		check("OK pet=wolf pos=" + text(other) + " state=sit", order(ctx, mcp, "minecraft:wolf", "sit"), "sit with one more");
		check("OK pet=wolf pos=" + text(FLOOR) + " state=sit changed=false", order(ctx, mcp, "wolf", "sit"), "sit when both do");
		expectSitting(server, FLOOR, true, "both");
		expectSitting(server, other, true, "both");
		MobScene.removeMobs(ctx, server);
	}

	private static void walksToIt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos far = FLOOR.south(4);
		own(ctx, server, "wolf", far);
		BlockScene.expectWalked(ctx, server, "OK pet=wolf pos=" + text(far) + " state=sit ", order(ctx, mcp, "wolf", "sit"), "sit for a wolf 6 blocks away");
		MobScene.removeMobs(ctx, server);
	}

	/** The wolf is hurt, so that it would eat the beef. */
	private static void clicksWithNothingThatIsUsedUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		own(ctx, server, "wolf", FLOOR);
		server.runOnServer(s -> pet(s.overworld(), FLOOR).setHealth(12));
		List<String> all = new ArrayList<>(Collections.nCopies(Inventory.INVENTORY_SIZE, "beef 64"));
		carry(ctx, server, 0, all);
		check("ERR NOT_ALLOWED | it takes an empty hand or a tool, such as a pickaxe: a click on a pet with anything else that you carry could use that up"
			+ " | hint=make room with drop, then call it again", order(ctx, mcp, "wolf", "sit"), "sit with nothing but beef");
		expectSitting(server, FLOOR, false, "with nothing but beef");
		all.set(20, "iron_pickaxe");
		carry(ctx, server, 0, all);
		check("OK pet=wolf pos=" + text(FLOOR) + " state=sit" + InventoryFullGameTest.FULL, order(ctx, mcp, "wolf", "sit"), "sit with beef in hand and a pickaxe");
		expectCarried(ctx, server, "beef " + 64 * (all.size() - 1) + ", iron_pickaxe 1", "after telling a wolf to sit");
		carry(ctx, server, 0, List.of("beef 2"));
		check("OK pet=wolf pos=" + text(FLOOR) + " state=stand", order(ctx, mcp, "wolf", "stand"), "stand with beef in hand and room");
		expectCarried(ctx, server, "beef 2", "after telling a wolf to stand");
		MobScene.removeMobs(ctx, server);
	}

	/** As a cat does on a chest: it sits without having been told to, so that the first click tells it to sit. */
	private static void getsOneUpThatSatDownByItself(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		own(ctx, server, "cat", FLOOR);
		server.runOnServer(s -> pet(s.overworld(), FLOOR).setInSittingPose(true));
		ctx.waitFor(mc -> pet(mc.level, FLOOR).isInSittingPose());
		check("OK pet=cat pos=" + text(FLOOR) + " state=stand", order(ctx, mcp, "cat", "stand"), "stand for a cat that sat down by itself");
		expectSitting(server, FLOOR, false, "a cat that sat down by itself");
		MobScene.removeMobs(ctx, server);
	}

	/** Vanilla: a pet beside its owner does not sit down for 5 seconds after a mob has hurt them. */
	private static void waitsWhenTheOwnerWasHurt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		own(ctx, server, "wolf", FLOOR);
		server.runOnServer(s -> player(s).setLastHurtByMob(pet(s.overworld(), FLOOR)));
		check("OK pet=wolf pos=" + text(FLOOR) + " state=sit", order(ctx, mcp, "wolf", "sit"), "sit after the player was hurt");
		expectSitting(server, FLOOR, true, "after the player was hurt");
		MobScene.removeMobs(ctx, server);
	}

	private static void leavesOthersAlone(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		MobScene.summon(ctx, server, "wolf", FLOOR, FOREIGN);
		check("ERR NOT_ALLOWED | no wolf near you can be told to sit down now (somebody else's: 1); the nearest is at " + text(FLOOR) + " | hint=" + OTHERS,
			order(ctx, mcp, "wolf", "sit"), "sit for somebody else's");
		MobScene.removeMobs(ctx, server);
		MobScene.summon(ctx, server, "wolf", FLOOR, "NoAI:1b");
		check("ERR NOT_ALLOWED | no wolf near you can be told to sit down now (not tame: 1); the nearest is at " + text(FLOOR) + " | hint=" + OTHERS
			+ "; use tames a wolf with bone, a cat with cod or salmon, and a parrot with seeds", order(ctx, mcp, "wolf", "sit"), "sit for a wild one");
		MobScene.removeMobs(ctx, server);
		check("ERR INVALID_ARGUMENT | no horse sits down or gets up for a player | hint=give entity: wolf, cat, parrot", order(ctx, mcp, "horse", "sit"), "sit for a horse");
		own(ctx, server, "wolf", FLOOR);
		server.runOnServer(s -> pet(s.overworld(), FLOOR).setLeashedTo(player(s), true));
		ctx.waitFor(mc -> pet(mc.level, FLOOR).getLeashHolder() == mc.player);
		check("ERR NOT_ALLOWED | no wolf near you can be told to sit down now (on a lead: 1); the nearest is at " + text(FLOOR) + " | hint=" + OTHERS
			+ "; a click would only take the lead off", order(ctx, mcp, "wolf", "sit"), "sit for one on the player's lead");
		MobScene.removeMobs(ctx, server);
	}

	/** It stands on a slab, around which there is water then. One that sits already gets up there all the same. */
	private static void tellsNoneInWaterToSit(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockScene.placeAsGenerated(ctx, server, FLOOR, "smooth_stone_slab");
		own(ctx, server, "wolf", FLOOR);
		check("OK pet=wolf pos=" + text(FLOOR) + " state=sit", order(ctx, mcp, "wolf", "sit"), "sit on a slab");
		BlockScene.placeAsGenerated(ctx, server, FLOOR, "smooth_stone_slab[waterlogged=true]");
		ctx.waitFor(mc -> pet(mc.level, FLOOR).isInWater());
		check("OK pet=wolf pos=" + text(FLOOR) + " state=stand", order(ctx, mcp, "wolf", "stand"), "stand in water");
		check("ERR NOT_ALLOWED | no wolf near you can be told to sit down now (not on dry ground: 1); the nearest is at " + text(FLOOR)
			+ " | hint=a pet does so only on dry ground: call order_pet again when it is there; when that fails too, " + OTHERS, order(ctx, mcp, "wolf", "sit"), "sit in water");
		MobScene.removeMobs(ctx, server);
		BlockScene.placeAsGenerated(ctx, server, FLOOR, "air");
	}

	private static void saysWhenItDidNotObey(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		own(ctx, server, "wolf", FLOOR);
		forbidden = true;
		check("ERR NOT_ORDERED | the wolf at " + text(FLOOR) + " did not sit down; something keeps it from that, or the server does not allow it here"
			+ " | hint=call order_pet again; when that fails too, leave the pet as it is", order(ctx, mcp, "wolf", "sit"), "sit where that is not allowed");
		forbidden = false;
		MobScene.removeMobs(ctx, server);
	}

	private static void saysWhenItEndsEarly(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		own(ctx, server, "wolf", FLOOR);
		forbidden = true;
		var telling = mcp.send("order_pet", target("wolf", "sit"));
		ctx.waitFor(mc -> ((UseKey) mc).wayfarer$used());
		ctx.waitTicks(3);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "order_pet", telling);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(2);
		forbidden = false;
		String begin = "ERR PAUSED | the user paused you while telling the wolf to sit down, after a click that the server had not confirmed yet | ";
		if (!reply.startsWith(begin)) throw new AssertionError("order_pet when paused: expected <" + begin + "...> but was <" + reply + ">");
		MobScene.removeMobs(ctx, server);
	}

	/** Vanilla: beef gives a wolf 6 of its health, twice of what it is worth to a player. */
	private static void healsUntilItIsWhole(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		own(ctx, server, "wolf", FLOOR);
		hurt(ctx, server, FLOOR, 12);
		carry(ctx, server, 0, List.of("stick", "beef 7"));
		UseDriver.check("OK used=beef n=5 on=wolf pos=" + text(FLOOR) + " health=40/40 left=2", use(ctx, mcp, "beef", "wolf"), "beef on a hurt wolf");
		expectCarried(ctx, server, "beef 2, stick 1", "after healing a wolf");
		expectHealth(server, FLOOR, 40, "after beef");
		expectSitting(server, FLOOR, false, "after beef");
		MobScene.removeMobs(ctx, server);
		BlockPos far = FLOOR.south(4);
		own(ctx, server, "wolf", far);
		hurt(ctx, server, far, 30);
		BlockScene.expectWalked(ctx, server, "OK used=beef n=2 on=wolf pos=" + text(far) + " health=40/40 left=0 ", use(ctx, mcp, "beef", "wolf"), "beef on a hurt wolf 6 blocks away");
		MobScene.removeMobs(ctx, server);
	}

	private static void healsWithAllThatThereIs(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		own(ctx, server, "wolf", FLOOR);
		hurt(ctx, server, FLOOR, 12);
		carry(ctx, server, 0, List.of("stick", "beef 2"));
		UseDriver.check("OK used=beef n=2 on=wolf pos=" + text(FLOOR) + " health=24/40 left=0", use(ctx, mcp, "beef", "wolf"), "two beef on a hurt wolf");
		expectHealth(server, FLOOR, 24, "after two beef");
		MobScene.removeMobs(ctx, server);
	}

	private static void feedsNoneThatIsNotHurt(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stick", "beef 3"));
		String nothing = "ERR NOT_ALLOWED | beef does nothing now to the wolf near you (%s: 1); the nearest is at " + text(FLOOR) + " | hint=" + OTHERS + "%s";
		own(ctx, server, "wolf", FLOOR);
		UseDriver.check(nothing.formatted("not hurt", "; a pet is healed only when it is hurt, and get_surroundings tells its health then"), use(ctx, mcp, "beef", "wolf"), "beef on a whole wolf");
		MobScene.removeMobs(ctx, server);
		MobScene.summon(ctx, server, "wolf", FLOOR, FOREIGN + ",Health:3f");
		UseDriver.check(nothing.formatted("somebody else's", ""), use(ctx, mcp, "beef", "wolf"), "beef on somebody else's hurt wolf");
		expectHealth(server, FLOOR, 3, "somebody else's");
		MobScene.removeMobs(ctx, server);
		MobScene.summon(ctx, server, "wolf", FLOOR, "NoAI:1b,Health:3f");
		UseDriver.check(nothing.formatted("not tame", "; use tames a wolf with bone, a cat with cod or salmon, and a parrot with seeds"), use(ctx, mcp, "beef", "wolf"), "beef on a wild hurt wolf");
		expectCarried(ctx, server, "beef 3, stick 1", "after no wolf was fed");
		MobScene.removeMobs(ctx, server);
	}

	/** The wild one is nearer. It gets nothing as long as the player's own is hurt. Vanilla: cod gives a cat 2 of its health. */
	private static void healsACatBeforeItTamesOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		BlockPos own = FLOOR.east();
		MobScene.summon(ctx, server, "cat", FLOOR, "NoAI:1b");
		own(ctx, server, "cat", own);
		hurt(ctx, server, own, 7);
		carry(ctx, server, 0, List.of("stick", "cod 2"));
		UseDriver.check("OK used=cod n=2 on=cat pos=" + text(own) + " health=10/10 left=0", use(ctx, mcp, "cod", "cat"), "cod with a wild cat and a hurt one");
		carry(ctx, server, 0, List.of("stick", "cod 64"));
		String reply = use(ctx, mcp, "cod", "cat");
		if (!reply.startsWith("OK used=cod ") || !reply.contains(" on=cat pos=" + text(FLOOR) + " tamed=")) {
			throw new AssertionError("use cod when only the wild cat is left: it should be for that one, but was <" + reply + ">");
		}
		MobScene.removeMobs(ctx, server);
	}

	private static void hurt(ClientGameTestContext ctx, TestServerContext server, BlockPos pos, float health) {
		server.runOnServer(s -> pet(s.overworld(), pos).setHealth(health));
		ctx.waitFor(mc -> pet(mc.level, pos).getHealth() == health);
	}

	private static void expectHealth(TestServerContext server, BlockPos pos, float expected, String when) {
		float health = server.computeOnServer(s -> pet(s.overworld(), pos).getHealth());
		if (health != expected) throw new AssertionError("a pet " + when + ": its health should be " + expected + " but is " + health);
	}

	private static String use(ClientGameTestContext ctx, McpTestClient mcp, String item, String kind) {
		JsonObject args = new JsonObject();
		args.addProperty("item", item);
		args.addProperty("entity", kind);
		return mcp.call(ctx, "use", args);
	}

	/** Summons a pet of the player that does nothing by itself but to sit down and to get up as it is told. */
	private static void own(ClientGameTestContext ctx, TestServerContext server, String kind, BlockPos pos) {
		MobScene.summon(ctx, server, kind, pos, "NoAI:1b");
		server.runOnServer(s -> {
			TamableAnimal pet = pet(s.overworld(), pos);
			pet.removeAllGoals(goal -> !(goal instanceof SitWhenOrderedToGoal));
			pet.tame(player(s));
			pet.setNoAi(false);
		});
		ctx.waitFor(mc -> pet(mc.level, pos).isOwnedBy(mc.player) && pet(mc.level, pos).onGround());
	}

	private static void expectSitting(TestServerContext server, BlockPos pos, boolean sits, String when) {
		if (server.computeOnServer(s -> pet(s.overworld(), pos).isInSittingPose()) != sits) throw new AssertionError("order_pet, " + when + ": it should " + (sits ? "" : "not ") + "sit");
	}

	private static String order(ClientGameTestContext ctx, McpTestClient mcp, String kind, String state) {
		return mcp.call(ctx, "order_pet", target(kind, state));
	}

	private static JsonObject target(String kind, String state) {
		JsonObject args = new JsonObject();
		args.addProperty("entity", kind);
		args.addProperty("state", state);
		return args;
	}

	private static void check(String expected, String actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError("order_pet, " + when + ": expected <" + expected + "> but was <" + actual + ">");
	}

	private static TamableAnimal pet(Level level, BlockPos pos) {
		return level.getEntitiesOfClass(TamableAnimal.class, new AABB(pos)).getFirst();
	}
}
