package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.PauseControls;
import wayfarer.client.world.Carried;
import wayfarer.gametest.mixin.EntityManager;
import wayfarer.gametest.mixin.EntitySections;
import wayfarer.gametest.mixin.EyeFate;

import java.net.http.HttpResponse;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.FLOOR;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.BlockScene.build;
import static wayfarer.gametest.BlockScene.carry;
import static wayfarer.gametest.BlockScene.clear;
import static wayfarer.gametest.BlockScene.expectCarried;
import static wayfarer.gametest.BlockScene.inTheInventory;
import static wayfarer.gametest.BlockScene.place;
import static wayfarer.gametest.BlockScene.player;
import static wayfarer.gametest.BlockScene.text;
import static wayfarer.gametest.GotoDriver.checkKeyboard;
import static wayfarer.gametest.UseDriver.check;

/**
 * {@code use} throws an ender eye and tells where the nearest stronghold is, in a flat world with structures. Its seed is always the same,
 * but the test asks the server where the stronghold is.
 */
public class ThrowEyeGameTest implements FabricClientGameTest {
	/** How far the point is that the reply names, and how far the eye flies. */
	private static final int AHEAD = 1000;
	private static final int FLIGHT = 12;
	/** How far to the side the second place is, which the reply names as {@code side}. */
	private static final int ASIDE = 200;
	private static final String ASIDE_NEXT = " hint=\"go to side= (x,z) with goto, or when there is no way as far to the other side, and throw the next ender_eye there, 200"
		+ " blocks or more from where you threw the others: the stronghold is where two of the ways cross\"";
	private static final String SEARCH = "call find_blocks with blocks=end_portal_frame,stone_bricks; when it finds only stone_bricks, go in there and "
		+ "call it again every 50 blocks on your way through the rooms; when it finds neither and gives no hint, "
		+ "go 50 blocks down with make_path and call it again";
	private static final String SEARCH_NEXT = " hint=\"" + SEARCH + "\"";
	/** The ground of a flat world. Below y=0 an eye rises to a stronghold that is near. */
	private static final int GROUND = -61;
	/** Generating a stronghold can take longer than {@code waitFor} waits by itself (200 ticks). */
	private static final int LOAD_TICKS = 2000;
	/** Longer than the tool takes to see that the server has answered. */
	private static final int HIDDEN_TICKS = 10;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		McpTestClient mcp;
		try {
			mcp = McpTestClient.connect();
		} catch (Exception e) {
			throw new AssertionError("cannot connect to the MCP server", e);
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(settings -> settings.setGenerateStructures(true)).create()) {
			var server = world.getServer();
			build(ctx, server);
			BlockPos stronghold = stronghold(server);
			String way = way(stronghold);
			tellsTheWay(ctx, server, mcp, stronghold, way);
			seesThatTheEyeIsDestroyed(ctx, server, mcp, stronghold, way);
			tellsWhereAnEyeLiesThatJoinsAnother(ctx, server, mcp, stronghold, way);
			waitsForAnEyeThatIsHidden(ctx, server, mcp, way);
			seesThatThePlayerHasItAgain(ctx, server, mcp, way);
			tellsTheWayWhenPaused(ctx, server, mcp, way);
			throwsOnlyOneWhenPausedAtOnce(ctx, server, mcp);
			saysWhenTheEyeIsGoneAtOnce(ctx, server, mcp);
			waitsForTheInventory(ctx, server, mcp);
			tellsWhereTwoWaysCross(ctx, server, mcp, stronghold);
			tellsThatTheStrongholdIsNear(ctx, server, mcp, stronghold);
			tellsThatItIsNearWhenPaused(ctx, server, mcp, stronghold);
			throwsNoneInTheNether(ctx, server, mcp);
		}
	}

	/** Where the stronghold begins that is nearest to the player. */
	private static BlockPos stronghold(TestServerContext server) {
		return server.computeOnServer(s -> {
			ServerPlayer player = player(s);
			return player.level().findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, player.blockPosition(), 100, false);
		});
	}

	/** What the reply says to a player in the middle of the platform about a stronghold that is north of them. */
	private static String way(BlockPos stronghold) {
		Vec3 point = toward(stronghold, AHEAD);
		Vec3 along = toward(stronghold, ASIDE);
		// To the right of the way: what is north of the middle there is east of it here.
		return "OK used=ender_eye dir=n toward=" + Math.round(point.x) + "," + FEET + "," + Math.round(point.z)
			+ " side=" + Math.round(0.5 - (along.z - 0.5)) + "," + Math.round(0.5 + (along.x - 0.5));
	}

	private static Vec3 toward(BlockPos stronghold, int distance) {
		Vec3 middle = new Vec3(0.5, 0, 0.5);
		return middle.add(Vec3.atLowerCornerOf(stronghold).subtract(middle).normalize().scale(distance));
	}

	/** The crosshair is on the frame of an end portal, where vanilla throws none. The second one breaks, although the first lies there. */
	private static void tellsTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos stronghold, String way) {
		carry(ctx, server, 0, List.of("stick", "ender_eye 3"));
		fillLanding(server, stronghold, Y, "stone");
		place(ctx, server, FLOOR, "end_portal_frame");
		ctx.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(FLOOR)));
		ctx.waitFor(mc -> mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(FLOOR));
		String reply = throwEye(ctx, server, mcp, true);
		String lies = server.computeOnServer(s -> text(around(player(s), ItemEntity.class).getFirst().blockPosition()));
		check(way + " eye=" + lies + " left=2" + ASIDE_NEXT, reply, "with a stronghold far away");
		if (!lies.contains("," + FEET + ",")) throw new AssertionError("the eye should lie on the stone, but is at " + lies);
		expectCarried(ctx, server, "ender_eye 2, stick 1", "after one eye");
		checkKeyboard(ctx, "after one eye");
		clear(ctx, server);

		check(way + " eye=broken left=1" + ASIDE_NEXT, throwEye(ctx, server, mcp, false), "with an eye that breaks");
	}

	/** What is where the eye comes down. An item flies some way from there by chance. */
	private static void fillLanding(TestServerContext server, BlockPos stronghold, int y, String block) {
		BlockPos landing = landing(stronghold).atY(y);
		server.runCommand("fill " + text(landing.offset(-5, 0, -5)).replace(',', ' ') + " " + text(landing.offset(5, 0, 5)).replace(',', ' ') + " " + block);
	}

	private static BlockPos landing(BlockPos stronghold) {
		return BlockPos.containing(toward(stronghold, FLIGHT)).atY(FEET);
	}

	/** The item falls straight down, so it lies still for some ticks before a cactus has destroyed it. */
	private static void seesThatTheEyeIsDestroyed(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos stronghold, String way) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		// Side by side they stay only as long as no block changes.
		fillLanding(server, stronghold, FEET, "cactus strict");
		var using = beginToThrow(ctx, server, mcp, true);
		ctx.waitFor(mc -> !around(mc.player, ItemEntity.class).isEmpty());
		server.runOnServer(s -> stop(around(player(s), ItemEntity.class).getFirst()));
		check(way + " eye=broken left=1" + ASIDE_NEXT, mcp.await(ctx, "use", using), "when the eye falls on a cactus");
		fillLanding(server, stronghold, FEET, "air strict");
	}

	/** The item is held right above the other one, so the server joins them before it lies on the ground. */
	private static void tellsWhereAnEyeLiesThatJoinsAnother(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos stronghold,
			String way) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		BlockPos landing = landing(stronghold);
		Vec3 there = Vec3.atBottomCenterOf(landing);
		server.runCommand("summon item " + there.x + " " + there.y + " " + there.z + " {Item:{id:ender_eye,count:2}}");
		ctx.waitFor(mc -> around(mc.player, ItemEntity.class).size() == 1);
		var using = beginToThrow(ctx, server, mcp, true);
		ctx.waitFor(mc -> around(mc.player, ItemEntity.class).size() == 2);
		server.runOnServer(s -> {
			ItemEntity eye = around(player(s), ItemEntity.class).stream().max(Comparator.comparingInt(Entity::getId)).orElseThrow();
			eye.setNoGravity(true);
			eye.setPos(there.add(0, 0.2, 0));
			stop(eye);
		});
		check(way + " eye=" + text(landing) + " left=1" + ASIDE_NEXT, mcp.await(ctx, "use", using), "when the eye joins another one");
		int items = server.computeOnServer(s -> around(player(s), ItemEntity.class).size());
		if (items != 1) throw new AssertionError("the eye should have joined the other one, but there are " + items + " items");
	}

	private static void stop(ItemEntity item) {
		item.setDeltaMovement(Vec3.ZERO);
		item.needsSync = true;
	}

	/** As in a place that has just been loaded: the server has thrown the eye, but does not show it yet. */
	private static void waitsForAnEyeThatIsHidden(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String way) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		server.runOnServer(s -> ((EntitySections) ((EntityManager) player(s).level()).wayfarer$entityManager()).wayfarer$sections()
			.getOrCreateSection(SectionPos.asLong(player(s).blockPosition())).updateChunkStatus(Visibility.HIDDEN));
		var using = mcp.send("use", eye());
		ctx.waitFor(mc -> Carried.count(mc.player, Items.ENDER_EYE) == 1);
		ctx.waitTicks(HIDDEN_TICKS);
		if (using.isDone()) throw new AssertionError("the tool should wait for the eye: " + mcp.await(ctx, "use", using));
		server.runOnServer(s -> ((EntityManager) player(s).level()).wayfarer$entityManager()
			.updateChunkStatus(ChunkPos.containing(player(s).blockPosition()), Visibility.TICKING));
		decide(ctx, server, mcp, using, false);
		check(way + " eye=broken left=1" + ASIDE_NEXT, mcp.await(ctx, "use", using), "with an eye that is hidden at first");
	}

	private static void seesThatThePlayerHasItAgain(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String way) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		var using = beginToThrow(ctx, server, mcp, true);
		ctx.waitFor(mc -> !around(mc.player, ItemEntity.class).isEmpty());
		server.runCommand("tp @e[type=item] @a[limit=1]");
		check(way + " eye=picked_up left=2" + ASIDE_NEXT, mcp.await(ctx, "use", using), "when the eye falls on the player");
	}

	private static void tellsTheWayWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String way) {
		pauseOnTheWay(ctx, server, mcp, way, ASIDE_NEXT, "when paused after the direction is clear");
	}

	/** Throws an eye and presses the key once it has flown some way. */
	private static void pauseOnTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, String expected, String next, String when) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		var using = beginToThrow(ctx, server, mcp, false);
		ctx.waitFor(mc -> around(mc.player, EyeOfEnder.class).stream().anyMatch(eye -> eye.distanceTo(mc.player) > 2));
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check(expected + " left=1" + next, mcp.await(ctx, "use", using), when);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		expectOneThrown(ctx, server, when);
	}

	private static void throwsOnlyOneWhenPausedAtOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		var using = beginToThrow(ctx, server, mcp, false);
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		check("ERR PAUSED | the user paused you while following the ender_eye that you threw | hint=call get_status until it no longer says paused=true, then go on",
			mcp.await(ctx, "use", using), "when paused before the direction is clear");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
		expectOneThrown(ctx, server, "when paused before the direction is clear");
	}

	private static void saysWhenTheEyeIsGoneAtOnce(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		var using = beginToThrow(ctx, server, mcp, false);
		server.runCommand("kill @e[type=eye_of_ender]");
		check("ERR NOT_USED | the ender_eye was thrown, but not in sight for long enough to tell the way | hint=go to another place with goto, then call use again",
			mcp.await(ctx, "use", using), "when the eye is gone at once");
	}

	private static void waitsForTheInventory(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		carry(ctx, server, 0, inTheInventory("ender_eye"));
		ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		check("ERR NOT_USED | the user has a screen open | hint=call use again; when that fails too, pick another place", mcp.call(ctx, "use", eye()),
			"with the eye in the inventory, which stays open");
		ctx.setScreen(() -> null);
		expectCarried(ctx, server, "ender_eye 1, stick 9", "with the eye in the inventory, which stays open");
	}

	/** The eyes before were thrown in the middle of the platform. */
	private static void tellsWhereTwoWaysCross(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos stronghold) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		standOn(ctx, server, ASIDE, Y, 0);
		check("OK used=ender_eye dir=n stronghold=" + stronghold.getX() + "," + stronghold.getZ() + " eye=broken left=1 hint=\"go to stronghold= (x,z) with goto, then "
			+ SEARCH + "\"", throwEye(ctx, server, mcp, false), "to the side of the first way");
	}

	/** From high above, the eye dives. From the ground, which is below y=0, it rises. */
	private static void tellsThatTheStrongholdIsNear(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos stronghold) {
		carry(ctx, server, 0, List.of("ender_eye 2"));
		int x = stronghold.getX() + 5;
		int z = stronghold.getZ() - 4;
		String near = "OK used=ender_eye near=true stronghold=" + stronghold.getX() + "," + stronghold.getZ() + " eye=broken left=";
		standOn(ctx, server, x, Y, z);
		check(near + 1 + SEARCH_NEXT, throwEye(ctx, server, mcp, false), "high above a stronghold");
		standOn(ctx, server, x, GROUND, z);
		check(near + 0 + SEARCH_NEXT, throwEye(ctx, server, mcp, false), "beside a stronghold, below y=0");
	}

	/** The place is the same as after the whole flight. From the ground, an eye that flies this far to the side rises like one to a stronghold far away. */
	private static void tellsThatItIsNearWhenPaused(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, BlockPos stronghold) {
		int x = stronghold.getX() + 11;
		String near = "OK used=ender_eye near=true stronghold=" + stronghold.getX() + "," + stronghold.getZ();
		standOn(ctx, server, x, Y, stronghold.getZ());
		pauseOnTheWay(ctx, server, mcp, near, SEARCH_NEXT, "when paused high above a stronghold");
		standOn(ctx, server, x, GROUND, stronghold.getZ());
		pauseOnTheWay(ctx, server, mcp, near, SEARCH_NEXT, "when paused beside a stronghold, below y=0");
	}

	/** Puts the player on a floor of their own, with nothing around their body. */
	private static void standOn(ClientGameTestContext ctx, TestServerContext server, int x, int y, int z) {
		server.runCommand("forceload add " + (x - 1) + " " + (z - 1) + " " + (x + 1) + " " + (z + 1));
		server.runCommand("fill " + (x - 1) + " " + y + " " + (z - 1) + " " + (x + 1) + " " + y + " " + (z + 1) + " stone");
		server.runCommand("fill " + (x - 1) + " " + (y + 1) + " " + (z - 1) + " " + (x + 1) + " " + (y + 3) + " " + (z + 1) + " air");
		server.runCommand("tp @a " + x + " " + (y + 1) + " " + z);
		BlockPos floor = new BlockPos(x, y, z);
		ctx.waitFor(mc -> mc.level.getBlockState(floor).is(Blocks.STONE), LOAD_TICKS);
		while (!server.computeOnServer(s -> player(s).level().isPositionEntityTicking(floor))) ctx.waitTick();
		GotoDriver.teleport(ctx, server, x, y + 1, z);
	}

	private static void throwsNoneInTheNether(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		GotoDriver.teleportAboveTheNether(ctx, server, 0, 0);
		carry(ctx, server, 0, List.of("ender_eye"));
		check("ERR NOT_ALLOWED | an ender_eye does not fly in the_nether, because strongholds are only in the overworld | hint=throw it in the overworld",
			mcp.call(ctx, "use", eye()), "in the nether");
		expectCarried(ctx, server, "ender_eye 1", "in the nether");
	}

	/** That of two eyes one has been thrown, and that no other one follows. */
	private static void expectOneThrown(ClientGameTestContext ctx, TestServerContext server, String when) {
		int eyes = ctx.computeOnClient(mc -> around(mc.player, EyeOfEnder.class).size());
		if (eyes != 1) throw new AssertionError(when + ": there should be one eye in the air, but there are " + eyes);
		ctx.waitFor(mc -> around(mc.player, EyeOfEnder.class).isEmpty());
		expectCarried(ctx, server, "ender_eye 1", when);
	}

	/** Throws an eye that breaks in the end, or not, and answers the reply. */
	private static String throwEye(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, boolean survives) {
		return mcp.await(ctx, "use", beginToThrow(ctx, server, mcp, survives));
	}

	/** The same, but only until the eye is there. */
	private static CompletableFuture<HttpResponse<String>> beginToThrow(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp,
			boolean survives) {
		var using = mcp.send("use", eye());
		decide(ctx, server, mcp, using, survives);
		return using;
	}

	/** Waits for the eye, and decides whether it breaks in the end. */
	private static void decide(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp, CompletableFuture<HttpResponse<String>> using,
			boolean survives) {
		ctx.waitFor(mc -> using.isDone() || !around(mc.player, EyeOfEnder.class).isEmpty());
		if (using.isDone()) throw new AssertionError("no eye was seen: " + mcp.await(ctx, "use", using));
		server.runOnServer(s -> ((EyeFate) around(player(s), EyeOfEnder.class).getFirst()).wayfarer$setSurvives(survives));
	}

	private static JsonObject eye() {
		JsonObject o = new JsonObject();
		o.addProperty("item", "ender_eye");
		return o;
	}

	private static <E extends Entity> List<E> around(Player player, Class<E> type) {
		return player.level().getEntitiesOfClass(type, player.getBoundingBox().inflate(2 * FLIGHT));
	}
}
