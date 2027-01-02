package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.standAt;
import static wayfarer.gametest.BlockScene.target;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.MobScene.allowMonsters;
import static wayfarer.gametest.MobScene.archers;
import static wayfarer.gametest.MobScene.dropLoot;
import static wayfarer.gametest.MobScene.loose;
import static wayfarer.gametest.MobScene.removeMobs;
import static wayfarer.gametest.MobScene.summon;
import static wayfarer.gametest.MobScene.widen;

/**
 * The player dodges the arrows of an archer that they do not get to, whatever they are doing, and goes on with it. It has no will of its own: the server says
 * when it shoots, always right at the player.
 */
public class DodgeGameTest implements FabricClientGameTest {
	/** On a pillar, too high to get to. */
	private static final BlockPos TOP = new BlockPos(0, FEET + 5, -9);
	private static final BlockPos STONE = new BlockPos(2, FEET + 1, 0);
	/** Across the way of the arrows and along it, so that the player walks into them. */
	private static final List<BlockPos> TARGETS = List.of(new BlockPos(-7, FEET, -2), new BlockPos(0, FEET, -7));
	/** Vanilla: a skeleton shoots every 2 seconds on normal difficulty, and draws its bow in the second half of that ({@code RangedBowAttackGoal}). */
	private static final int EVERY = 40;
	private static final int DRAW = 20;
	private static final BlockPos HOLE = new BlockPos(0, FEET, 0);
	/**
	 * How many ticks after the player has begun to walk the archer draws its bow, so that they stand on the edge of the hole when it shoots. Measured: with 2, one who
	 * takes the way aside for that of their walk is hit every time; the others are for a walk that is a tick faster or slower.
	 */
	private static final List<Integer> ON_THE_EDGE = List.of(1, 2, 3);
	/**
	 * The same for one who steps back from the stones around the hole, from where only a jump leads on. Measured: with 4 and with 5, one who does not look for the way
	 * again stays there; the others are for a walk that is a tick faster or slower.
	 */
	private static final List<Integer> AT_THE_STONES = List.of(3, 4, 5, 6);
	/**
	 * How many ticks after the player has begun to walk to the water the first one of two arrows flies. Measured: one who does not look for the way again stays below the
	 * bank with the first three, and one who does not go back to the water does not get into the boat with the last two.
	 */
	private static final List<Integer> AT_THE_WATER = List.of(11, 12, 13, 19, 20);
	/** Longer than any of this takes. */
	private static final int LONG = 1200;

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
			server.runCommand("gamerule natural_health_regeneration false");
			widen(ctx, server);
			server.runCommand("fill 0 " + FEET + " -9 0 " + (FEET + 4) + " -9 stone");
			ctx.waitFor(mc -> !mc.level.isEmptyBlock(TOP.below()));
			summon(ctx, server, "skeleton", TOP, "NoAI:1b,equipment:{mainhand:{id:bow}}");
			tellTheAi(ctx, server, mcp);
			for (String offHand : List.of("golden_apple", "air")) whileTheAiThinks(ctx, server, offHand);
			downFromAFence(ctx, server);
			whileTheyBreakABlock(ctx, server, mcp);
			tellsWhyABlockDoesNotBreak(ctx, server, mcp);
			for (BlockPos target : TARGETS) whileTheyWalk(ctx, server, mcp, target);
			giveThemAShieldAndAHole(ctx, server);
			behindTheShieldWhereThereIsNoRoom(ctx, server, mcp);
			fromTheShieldAside(ctx, server, mcp);
			backFromTheStones(ctx, server, mcp);
			backFromTheStonesToAPortal(ctx, server, mcp);
			takeThemAway(ctx, server);
			fightsItWhenItComesDown(ctx, server, mcp);
			backToTheWater(ctx, server, mcp);
		}
	}

	/** The first arrow begins a fight, in which the player finds no way to the archer and hides from it until they give up. */
	private static void tellTheAi(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		mcp.call(ctx, "get_status");
		server.runCommand("summon arrow 0.5 " + (FEET + 9) + " -5.5 {pickup:0b}");
		server.runCommand("damage @p 1 arrow by @e[type=arrow,limit=1] from @e[type=skeleton,limit=1]");
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		String told = mcp.call(ctx, "get_status");
		if (!told.endsWith("\n- attacked by=skeleton stopped=out_of_reach with=none health=19")) throw new AssertionError("a look after the fight: " + told);
	}

	/** They step aside from every arrow, and are back in the end. What is in the off hand and no shield, they do not raise: one can eat the apple at any time. */
	private static void whileTheAiThinks(ClientGameTestContext ctx, TestServerContext server, String offHand) {
		server.runCommand("item replace entity @p weapon.offhand with " + offHand);
		ctx.waitFor(mc -> BlockScene.isItem(mc.player.getOffhandItem(), offHand));
		begin(ctx, server);
		HudFrames.begin(ctx);
		double farthest = 0;
		for (int t = 0; t <= 3 * EVERY; t++) {
			shoot(server, t);
			ctx.waitTick();
			farthest = Math.max(farthest, fromTheStart(ctx));
			if (ctx.computeOnClient(mc -> mc.player.isUsingItem())) throw new AssertionError("the player should not use the " + offHand + " in the off hand");
		}
		expectNotHurt(ctx, "while the AI thinks");
		HudFrames.expect(ctx, "AI: stepping aside");
		if (farthest < 0.5) throw new AssertionError("the player should have stepped aside, but went only " + farthest + " blocks");
		ctx.waitTicks(EVERY);
		if (fromTheStart(ctx) > 0.5) throw new AssertionError("the player should be back, but is " + fromTheStart(ctx) + " blocks away");
	}

	/** They cannot step aside up there. */
	private static void downFromAFence(ClientGameTestContext ctx, TestServerContext server) {
		BlockPos fence = new BlockPos(0, FEET, 0);
		begin(ctx, server);
		place(ctx, server, fence, "oak_fence");
		server.runCommand("tp @a 0.5 " + (FEET + 2) + " 0.5");
		ctx.waitFor(mc -> mc.player.onGround() && mc.player.getY() == FEET + 1.5);
		for (int t = EVERY - DRAW; t <= 3 * EVERY; t++) {
			shoot(server, t);
			ctx.waitTick();
		}
		ctx.waitTicks(EVERY);
		expectNotHurt(ctx, "on a fence");
		double height = ctx.computeOnClient(mc -> mc.player.getY());
		if (height != FEET) throw new AssertionError("the player should have got down from the fence, but is at " + height);
		place(ctx, server, fence, "air");
	}

	/** They leave off for the arrow, and break it before the next one comes. */
	private static void whileTheyBreakABlock(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, STONE, "stone");
		carry(ctx, server, 0, List.of("stone_pickaxe"));
		begin(ctx, server);
		String reply = breakUnderFire(ctx, server, mcp);
		if (!reply.startsWith("OK broke=stone ")) throw new AssertionError("break_block under fire: " + reply);
	}

	/** It takes a bare hand more than 7 seconds to break stone, and an arrow comes every 2 seconds. */
	private static void tellsWhyABlockDoesNotBreak(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, STONE, "stone");
		carry(ctx, server, 0, List.of());
		begin(ctx, server);
		String reply = breakUnderFire(ctx, server, mcp);
		if (!reply.equals("ERR NOT_BROKEN | stone at " + text(STONE) + " was not broken after 30 seconds, because you had to dodge what attacks you, and each time the block was whole again"
			+ " | hint=kill what attacks you, or put blocks between it and you, then call break_block again")) throw new AssertionError("break_block with a bare hand under fire: " + reply);
	}

	private static void whileTheyWalk(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos target) {
		begin(ctx, server);
		String reply = underFire(ctx, server, mcp, "goto", mcp.send("goto", target(target)), EVERY - DRAW, () -> false);
		if (!reply.equals("OK pos=" + text(target))) throw new AssertionError("goto under fire: " + reply);
	}

	/** A hole of one block. */
	private static void giveThemAShieldAndAHole(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("fill -1 " + FEET + " -1 1 " + FEET + " 1 stone");
		server.runCommand("setblock 0 " + FEET + " 0 air");
		server.runCommand("item replace entity @p weapon.offhand with shield");
		ctx.waitFor(mc -> mc.player.getOffhandItem().is(Items.SHIELD) && !mc.level.isEmptyBlock(new BlockPos(1, FEET, 1)) && mc.level.isEmptyBlock(HOLE));
	}

	private static void takeThemAway(ClientGameTestContext ctx, TestServerContext server) {
		server.runCommand("item replace entity @p weapon.offhand with air");
		server.runCommand("fill -1 " + FEET + " -1 1 " + FEET + " 1 air");
		ctx.waitFor(mc -> mc.player.getOffhandItem().isEmpty() && mc.level.isEmptyBlock(new BlockPos(1, FEET, 1)));
	}

	/** They stand in the hole. */
	private static void behindTheShieldWhereThereIsNoRoom(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		place(ctx, server, STONE, "stone");
		server.runCommand("item replace entity @p hotbar.0 with stone_pickaxe");
		ctx.waitFor(mc -> mc.player.getInventory().getItem(0).is(Items.STONE_PICKAXE));
		begin(ctx, server);
		HudFrames.begin(ctx);
		String reply = breakUnderFire(ctx, server, mcp);
		if (!reply.startsWith("OK broke=stone ")) throw new AssertionError("break_block in a hole under fire: " + reply);
		HudFrames.expect(ctx, "AI: raising the shield");
		if (ctx.computeOnClient(mc -> mc.player.getOffhandItem().getDamageValue()) == 0) throw new AssertionError("the shield should have stopped an arrow");
	}

	/**
	 * They walk into the hole, and on its edge they stand behind the shield until the arrow flies. Only then there is a way to step aside from it, and where they were
	 * walking leads back into its way.
	 */
	private static void fromTheShieldAside(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		intoTheHole(ctx, server, mcp, 3.5, -1.5, ON_THE_EDGE);
	}

	/** They step aside from the arrow to where no level way leads back to their route. */
	private static void backFromTheStones(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		// The floor for them to begin on.
		server.runCommand("fill 4 " + BlockScene.Y + " 0 5 " + BlockScene.Y + " 6 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(5, BlockScene.Y, 6)));
		intoTheHole(ctx, server, mcp, 4.5, 1.5, AT_THE_STONES);
	}

	/**
	 * @param from   the x from which they walk
	 * @param archer that of the archer
	 * @param waits  how many ticks after they have begun to walk it draws its bow, once for each
	 */
	private static void intoTheHole(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, double from, double archer, List<Integer> waits) {
		// Without a will of its own it stays up there, beside the pillar.
		server.runCommand("tp @e[type=skeleton] " + archer + " " + TOP.getY() + " -8.5");
		for (int wait : waits) {
			String reply = fromOneSide(ctx, server, mcp, "goto", from, wait, () -> false);
			if (!reply.equals("OK pos=" + text(HOLE))) throw new AssertionError("goto into a hole under fire: " + reply);
		}
	}

	/** Calls that tool for the hole. */
	private static String fromOneSide(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool, double from, int wait, BooleanSupplier holds) {
		begin(ctx, server);
		standAt(ctx, server, from, FEET, 0.5);
		var call = mcp.send(tool, target(HOLE));
		ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
		return underFire(ctx, server, mcp, tool, call, EVERY - DRAW - wait, holds);
	}

	/** The same with a portal in the hole. It goes out once they are in it, so that they stay in this world. */
	private static void backFromTheStonesToAPortal(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int wait : AT_THE_STONES) {
			place(ctx, server, HOLE, "nether_portal");
			String reply = fromOneSide(ctx, server, mcp, "enter_portal", 4.5, wait, () -> goesOut(ctx, server));
			if (!reply.startsWith("ERR STUCK | something moved you out of the portal, or it is gone; stopped at " + text(HOLE) + " ")) {
				throw new AssertionError("enter_portal into a hole under fire: " + reply);
			}
		}
	}

	private static boolean goesOut(ClientGameTestContext ctx, TestServerContext server) {
		if (!ctx.computeOnClient(mc -> mc.player.blockPosition().equals(HOLE) && mc.player.onGround())) return false;
		place(ctx, server, HOLE, "air");
		return true;
	}

	/** A river with a bank one block high, from which they step down when an arrow comes, on the way to the water and when they have put their boat onto it. */
	private static void backToTheWater(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		List<String> rows = new ArrayList<>(Collections.nCopies(7, "####HH~~~~~~~~####"));
		rows.addFirst("####HHWWWWWWWWWWWW");
		rows.add("WWWWWWWWWWWWWWWWWW");
		SailScene.draw(ctx, server, rows);
		// So that they do not begin to walk at the edge.
		server.runCommand("fill -1 " + BlockScene.Y + " 0 -1 " + BlockScene.Y + " 8 stone");
		ctx.waitFor(mc -> !mc.level.isEmptyBlock(new BlockPos(-1, BlockScene.Y, 8)));
		carry(ctx, server, 0, List.of());
		begin(ctx, server);
		// The first hit throws them back, nearly a block.
		standAt(ctx, server, 2.5, FEET, 3.5);
		summon(ctx, server, "skeleton", TOP, "NoAI:1b,equipment:{mainhand:{id:bow}}");
		tellTheAi(ctx, server, mcp);
		carry(ctx, server, 0, List.of("oak_boat"));
		server.runCommand("tp @e[type=skeleton] 2.5 " + TOP.getY() + " -8.5");
		for (int shot : AT_THE_WATER) {
			begin(ctx, server);
			standAt(ctx, server, 0.5, FEET, 3.5);
			CompletableFuture<HttpResponse<String>> call = null;
			// Two arrows: the first one holds them up, and with the second one they are on the bank. By the next one they would sit in the boat, where they do not step
			// aside.
			for (int t = EVERY - DRAW; t <= 2 * EVERY; t++) {
				if (t == EVERY - shot) {
					call = mcp.send("sail", GotoDriver.target(16, 3));
					ctx.waitFor(mc -> !(mc.player.input instanceof KeyboardInput));
				}
				shoot(server, t);
				ctx.waitTick();
			}
			String reply = mcp.await(ctx, "sail", call);
			expectNotHurt(ctx, "during sail");
			if (!reply.startsWith("OK pos=") || !reply.endsWith("\ngot\n- oak_boat n=1")) throw new AssertionError("sail under fire: " + reply);
		}
		removeMobs(ctx, server);
	}

	private static void fightsItWhenItComesDown(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("stone_sword"));
		begin(ctx, server);
		mcp.call(ctx, "get_status");
		server.runCommand("tp @e[type=skeleton] 3.5 " + FEET + " -8.5");
		for (int t = 0; !server.computeOnServer(s -> near(s).isEmpty()); t++) {
			if (t > LONG) throw new AssertionError("the player should kill the skeleton when there is a way to it");
			shoot(server, t);
			ctx.waitTick();
		}
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput, LONG);
		String told = mcp.call(ctx, "get_status");
		if (!told.contains("\n- attacked by=skeleton killed=skeleton with=stone_sword ")) throw new AssertionError("a look after it has come down: " + told);
		removeMobs(ctx, server);
	}

	/** The skeleton, on its pillar or beside it. */
	private static List<Skeleton> near(MinecraftServer server) {
		return Stream.of(TOP, TOP.below(5)).flatMap(at -> archers(server, at).stream()).distinct().toList();
	}

	/** The first arrow comes when they have just begun, and none once the stone is broken: then they only fetch what it has dropped. */
	private static String breakUnderFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		for (int t = EVERY - DRAW; t < EVERY - 5; t++) {
			shoot(server, t);
			ctx.waitTick();
		}
		return underFire(ctx, server, mcp, "break_block", mcp.send("break_block", target(STONE)), EVERY - 5, () -> server.computeOnServer(s -> s.overworld().isEmptyBlock(STONE)));
	}

	/**
	 * @param from  how much of the time from one arrow to the next has passed
	 * @param holds whether the archer stops shooting before the call is over
	 */
	private static String underFire(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String tool, CompletableFuture<HttpResponse<String>> call, int from,
		BooleanSupplier holds) {
		int t = from;
		for (; !call.isDone() && !holds.getAsBoolean(); t++) {
			if (t > LONG) throw new AssertionError(tool + " under fire should end");
			shoot(server, t);
			ctx.waitTick();
		}
		server.runOnServer(s -> near(s).forEach(LivingEntity::stopUsingItem));
		String reply = mcp.await(ctx, tool, call);
		if (t < EVERY + 5) throw new AssertionError(tool + " should have taken longer than until the first arrow, but took " + (t - from) + " ticks: " + reply);
		expectNotHurt(ctx, "during " + tool);
		return reply;
	}

	private static void begin(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> near(s).forEach(LivingEntity::stopUsingItem));
		server.runCommand("kill @e[type=arrow]");
		// Whoever still sees something come steps aside after the teleport, too, and gets back only roughly.
		AABB all = new AABB(TOP).inflate(30);
		ctx.waitFor(mc -> mc.level.getEntitiesOfClass(Arrow.class, all).isEmpty() && mc.level.getEntitiesOfClass(Skeleton.class, all).stream().noneMatch(LivingEntity::isUsingItem));
		ctx.waitFor(mc -> mc.player.input instanceof KeyboardInput && mc.player.getDeltaMovement().horizontalDistance() == 0);
		standAt(ctx, server, 0.5, FEET, 0.5);
		server.runCommand("effect give @a instant_health 1 5 true");
		ctx.waitFor(mc -> mc.player.getHealth() == mc.player.getMaxHealth());
	}

	private static double fromTheStart(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> mc.player.position().distanceTo(new Vec3(0.5, FEET, 0.5)));
	}

	private static void expectNotHurt(ClientGameTestContext ctx, String when) {
		float health = ctx.computeOnClient(mc -> mc.player.getHealth());
		if (health < 20) throw new AssertionError("no arrow should hit the player " + when + ", but their health is " + health);
	}

	/** Has the archer draw its bow, or shoot, when it is time for that. */
	private static void shoot(TestServerContext server, int tick) {
		server.runOnServer(s -> near(s).forEach(archer -> {
			if (tick % EVERY == EVERY - DRAW) archer.startUsingItem(InteractionHand.MAIN_HAND);
			if (tick % EVERY == 0 && archer.isUsingItem()) loose(archer, player(s));
		}));
	}
}
