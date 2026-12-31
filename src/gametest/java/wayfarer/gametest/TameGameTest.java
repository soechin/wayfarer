package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.START;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.UseDriver.check;

/**
 * {@code use} on wolves, cats and parrots that are not tame. They have no AI: the test moves them. Vanilla tames them only by chance, so mostly the test decides
 * whether an item does it.
 */
public class TameGameTest implements FabricClientGameTest {
	/** The nearest place for an animal. */
	private static final BlockPos NEAR = FLOOR;
	private static final String AWAY = " | hint=go on with goto, and call get_surroundings to look for others";
	/** Vanilla: from how far away an animal notices food in the hand ({@code Attributes.TEMPT_RANGE}). */
	private static final int NOTICES = 10;
	/** Vanilla: how near a player who moves or turns scares it ({@code TemptGoal.canContinueToUse}). */
	private static final int SCARED = 6;
	/** The same: more degrees between two looks scare it, which are 2 ticks apart. */
	private static final double TURNED = 5;
	private static final double MOVED = 0.1;
	/** With which item of a scene the animal is tame, 0 for never, or -1 to leave it to vanilla. */
	private static volatile int tamedBy = -1;
	/** With which one it goes so many blocks to the south first, or 0. */
	private static volatile int leavesWith;
	private static final double LEAVES = 4;
	private static volatile int given;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		UseEntityCallback.EVENT.register((user, level, _, animal, _) -> level.isClientSide() ? InteractionResult.PASS : take(user, animal));
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			var server = world.getServer();
			build(ctx, server);
			tamesAsVanillaDoes(ctx, server, mcp);
			givesOneAfterTheOther(ctx, server, mcp);
			saysWhenAllAreUsedUp(ctx, server, mcp);
			goesAfterOneThatWalksAway(ctx, server, mcp);
			saysHowManyWereUsedUpWhenItEndsEarly(ctx, server, mcp);
			saysHowManyWereUsedUpWhenItEndsOnTheWay(ctx, server, mcp);
			leavesWhatIsTamedOrAngry(ctx, server, mcp);
			MobScene.widen(ctx, server);
			MobScene.allowMonsters(server);
			standsStillFarFromAShyOne(ctx, server, mcp);
			turnsSlowlyToAShyOne(ctx, server, mcp);
		} finally {
			// The game goes on with the next test, and an event keeps what is registered.
			decide(-1, 0);
		}
	}

	/** Stands in for what vanilla leaves to chance: uses up what is given, and tames the animal with the one that is to do it. */
	private static InteractionResult take(Player user, Entity animal) {
		if (tamedBy < 0) return InteractionResult.PASS;
		given++;
		user.getMainHandItem().consume(1, user);
		if (given == leavesWith) animal.setPos(animal.position().add(0, 0, LEAVES));
		if (given == tamedBy) ((TamableAnimal) animal).tame(user);
		return InteractionResult.SUCCESS_SERVER;
	}

	private static void decide(int tamed, int leaves) {
		given = 0;
		leavesWith = leaves;
		tamedBy = tamed;
	}

	/** What each of them takes, and that vanilla does it by the click. Only the number of items is up to chance. */
	private static void tamesAsVanillaDoes(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (List<String> one : List.of(List.of("wolf", "bone"), List.of("cat", "cod"), List.of("cat", "salmon"), List.of("parrot", "wheat_seeds"))) {
			String kind = one.getFirst();
			String item = one.getLast();
			carry(ctx, server, 1, List.of(item + " 64"));
			summon(ctx, server, kind, NEAR, "");
			String reply = use(ctx, mcp, item, kind);
			Matcher told = Pattern.compile("OK used=" + item + "(?: n=(\\d+))? on=" + kind + " pos=" + text(NEAR) + " tamed=(true|false) left=(\\d+)").matcher(reply);
			if (!told.matches()) throw new AssertionError("use " + item + " on a " + kind + ": was <" + reply + ">");
			int left = Integer.parseInt(told.group(3));
			int used = told.group(1) == null ? 1 : Integer.parseInt(told.group(1));
			boolean tame = server.computeOnServer(s -> animal(s).isTame() && animal(s).isOwnedBy(player(s)));
			if (used + left != 64 || tame != told.group(2).equals("true") || !tame && left > 0) throw new AssertionError("use " + item + " on a " + kind + ": it is"
				+ (tame ? "" : " not") + " tame on the server, but the reply was <" + reply + ">");
			expectCarried(ctx, server, left == 0 ? "" : item + " " + left, "after " + item + " on a " + kind);
			MobScene.removeMobs(ctx, server);
		}
	}

	private static void givesOneAfterTheOther(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(4, 0);
		carry(ctx, server, 0, List.of("stick", "bone 6"));
		summon(ctx, server, "wolf", NEAR, "");
		check("OK used=bone n=4 on=wolf pos=" + text(NEAR) + " tamed=true left=2", use(ctx, mcp, "bone", "wolf"), "on a wolf that the fourth bone tames");
		expectCarried(ctx, server, "bone 2, stick 1", "after four bones");
		MobScene.removeMobs(ctx, server);
	}

	private static void saysWhenAllAreUsedUp(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(0, 0);
		carry(ctx, server, 0, List.of("stick", "bone 3"));
		summon(ctx, server, "wolf", NEAR, "");
		check("OK used=bone n=3 on=wolf pos=" + text(NEAR) + " tamed=false left=0", use(ctx, mcp, "bone", "wolf"), "on a wolf that no bone tames");
		MobScene.removeMobs(ctx, server);
	}

	/** The client shows it on the way for some ticks, in which another bone can still get to it. */
	private static void goesAfterOneThatWalksAway(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(8, 2);
		carry(ctx, server, 0, List.of("stick", "bone 11"));
		summon(ctx, server, "wolf", NEAR, "");
		BlockScene.expectWalked(ctx, server, "OK used=bone n=8 on=wolf pos=" + text(NEAR.south((int) LEAVES)) + " tamed=true left=3 ", use(ctx, mcp, "bone", "wolf"),
			"use on a wolf that walks away after the second bone");
		MobScene.removeMobs(ctx, server);
	}

	private static void saysHowManyWereUsedUpWhenItEndsEarly(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(0, 0);
		carry(ctx, server, 0, List.of("stick", "bone 64"));
		summon(ctx, server, "wolf", NEAR, "");
		var feeding = mcp.send("use", target("bone", "wolf"));
		ctx.waitFor(mc -> BlockScene.count(mc.player, "bone") < 60);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "use", feeding);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(2);
		int gone = 64 - server.computeOnServer(s -> BlockScene.count(player(s), "bone"));
		String all = " after " + gone + " uses";
		String open = " after " + (gone - 1) + " uses and one more that the server had not confirmed yet";
		if (List.of(all, open).stream().noneMatch(so -> reply.startsWith("ERR PAUSED | the user paused you while using bone on wolf," + so + " | "))) {
			throw new AssertionError("use on a wolf when paused after " + gone + " bones: was <" + reply + ">");
		}
		MobScene.removeMobs(ctx, server);
	}

	/** The wolf has walked away after the second bone, and the player is on the way to it. */
	private static void saysHowManyWereUsedUpWhenItEndsOnTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(0, 2);
		carry(ctx, server, 0, List.of("stick", "bone 64"));
		summon(ctx, server, "wolf", NEAR, "");
		var feeding = mcp.send("use", target("bone", "wolf"));
		double from = ctx.computeOnClient(mc -> mc.player.getZ());
		ctx.waitFor(mc -> mc.player.getZ() > from + MOVED);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		String reply = mcp.await(ctx, "use", feeding);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTicks(2);
		int gone = 64 - server.computeOnServer(s -> BlockScene.count(player(s), "bone"));
		if (!reply.startsWith("ERR PAUSED | ") || !reply.contains("; you were on the way to it; before that, the server had confirmed " + gone + " uses")) {
			throw new AssertionError("use on a wolf when paused on the way to it after " + gone + " bones: was <" + reply + ">");
		}
		GotoDriver.teleport(ctx, server, START.getX(), START.getY(), START.getZ());
		MobScene.removeMobs(ctx, server);
	}

	private static void leavesWhatIsTamedOrAngry(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(1, 0);
		carry(ctx, server, 0, List.of("stick", "bone", "cod"));
		for (String kind : List.of("wolf", "cat")) {
			String item = kind.equals("wolf") ? "bone" : "cod";
			// What a cat likes also heals one, but only the player's own.
			String why = kind.equals("wolf") ? "tamed already" : "somebody else's";
			summon(ctx, server, kind, NEAR, "Owner:[I;1,2,3,4]");
			check("ERR NOT_ALLOWED | " + item + " does nothing now to the " + kind + " near you (" + why + ": 1); the nearest is at " + text(NEAR) + AWAY,
				use(ctx, mcp, item, kind), "on a tame " + kind);
			MobScene.removeMobs(ctx, server);
		}
		summon(ctx, server, "wolf", NEAR, "");
		server.runOnServer(s -> ((Wolf) animal(s)).startPersistentAngerTimer());
		ctx.waitFor(mc -> ((Wolf) animal(mc)).isAngry());
		check("ERR NOT_ALLOWED | bone does nothing now to the wolf near you (angry: 1); the nearest is at " + text(NEAR) + " | hint=a wolf is calm again at most 39"
			+ " seconds after it has given up whom it attacks: call use again then; when that fails too, go on with goto, and call get_surroundings to look for others",
			use(ctx, mcp, "bone", "wolf"), "on an angry wolf");
		expectCarried(ctx, server, "bone 1, cod 1, stick 1", "after a tame and an angry one");
		MobScene.removeMobs(ctx, server);
	}

	/** The player goes only so near that the cat notices the cod, and stands still until it is there, also after it has gone on. */
	private static void standsStillFarFromAShyOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(1, 0);
		carry(ctx, server, 0, List.of("stick", "cod 2"));
		summon(ctx, server, "cat", START.north(14), "");
		var luring = mcp.send("use", target("cod", "cat"));
		waitUntilTheyStand(ctx, luring, "for a cat 14 blocks away");
		server.runOnServer(s -> animal(s).setPos(animal(s).position().add(0, 0, -5)));
		waitUntilTheyStand(ctx, luring, "for a cat that has gone on");
		server.runOnServer(s -> animal(s).setPos(player(s).position().add(0, 0, -2)));
		String reply = mcp.await(ctx, "use", luring);
		String begin = "OK used=cod on=cat pos=" + server.computeOnServer(s -> text(animal(s).blockPosition())) + " tamed=true left=1 ";
		BlockScene.expectWalked(ctx, server, begin, reply, "use on a cat that comes");
		MobScene.removeMobs(ctx, server);
	}

	private static void waitUntilTheyStand(ClientGameTestContext ctx, CompletableFuture<HttpResponse<String>> luring, String when) {
		// It takes a few ticks until the player sets out.
		ctx.waitTicks(20);
		Vec3 before = null;
		Vec3 now = ctx.computeOnClient(mc -> mc.player.position());
		while (!now.equals(before)) {
			ctx.waitTicks(2);
			before = now;
			now = ctx.computeOnClient(mc -> mc.player.position());
		}
		double away = ctx.computeOnClient(mc -> mc.player.distanceTo(animal(mc)));
		boolean shows = ctx.computeOnClient(mc -> BlockScene.isItem(mc.player.getMainHandItem(), "cod"));
		if (luring.isDone() || away <= SCARED || away >= NOTICES || !shows) {
			throw new AssertionError("use " + when + ": the player should stand between " + SCARED + " and " + NOTICES + " blocks away with cod in hand, but they are "
				+ away + " blocks away" + (shows ? "" : ", without it") + (luring.isDone() ? ", and the call is over" : ""));
		}
	}

	/** The cat is behind the player and does not come, so that they turn all the way and then give up. */
	private static void turnsSlowlyToAShyOne(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		decide(1, 0);
		carry(ctx, server, 0, List.of("stick", "cod 2"));
		// To the south.
		server.runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
		ctx.waitFor(mc -> mc.player.getYRot() == 0);
		summon(ctx, server, "cat", START.north(5), "");
		var luring = mcp.send("use", target("cod", "cat"));
		Look before = look(ctx);
		double turned = 0;
		while (!luring.isDone()) {
			ctx.waitTicks(2);
			Look now = look(ctx);
			double turn = Math.max(Math.abs(now.yaw() - before.yaw()), Math.abs(now.pitch() - before.pitch()));
			if (turn > TURNED || now.at().distanceTo(before.at()) > MOVED) throw new AssertionError("use on a cat 5 blocks away: from " + before + " to " + now + " scares it");
			turned += turn;
			before = now;
		}
		check("ERR NOT_USED | no cat came near enough in 30 seconds, although you stood still with cod in hand | hint=call use again, or go to another one with goto first",
			mcp.await(ctx, "use", luring), "on a cat that does not come");
		if (turned < 90) throw new AssertionError("use on a cat behind the player: they should turn to it, but turned only by " + turned);
		expectCarried(ctx, server, "cod 2, stick 1", "after a cat did not come");
		MobScene.removeMobs(ctx, server);
	}

	private record Look(Vec3 at, float yaw, float pitch) {
	}

	private static Look look(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> new Look(mc.player.position(), mc.player.getYRot(), mc.player.getXRot()));
	}

	/** The only one there. */
	private static TamableAnimal animal(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(TamableAnimal.class, new AABB(START).inflate(40)).getFirst();
	}

	private static TamableAnimal animal(Minecraft mc) {
		return mc.level.getEntitiesOfClass(TamableAnimal.class, new AABB(START).inflate(40)).getFirst();
	}

	/** @param data what is special about it, as in a command, or empty */
	private static void summon(ClientGameTestContext ctx, TestServerContext server, String kind, BlockPos pos, String data) {
		MobScene.summon(ctx, server, kind, pos, "NoAI:1b" + (data.isEmpty() ? "" : "," + data));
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
}
