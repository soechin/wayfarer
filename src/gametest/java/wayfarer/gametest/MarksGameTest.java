package wayfarer.gametest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Mob;
import wayfarer.client.PauseControls;
import wayfarer.client.marks.Marks;
import wayfarer.core.marks.Beam;
import wayfarer.core.marks.Trail;
import wayfarer.core.nav.Way.Spot;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * What the player sees in the world of what the AI does, in a place high in the air where there are no other particles: the way of a
 * {@code goto}, the blocks that {@code make_path} is going to dig, and the outline of the mob that {@code attack} hits. All of it is gone
 * soon after the action. What is drawn otherwise, such as the blocks to place, is not checked.
 */
public class MarksGameTest implements FabricClientGameTest {
	/** Away from the floor of {@link BlockScene}. */
	private static final int ROW = 20;
	/** Vanilla leaves out particles farther away than 32 blocks ({@code ClientLevel.doAddParticle}). */
	private static final int FAR = 45;
	/** The lights that a walk begins with are all there by then, and the first ones of the beam not yet gone. */
	private static final int SHOWN = Marks.LIFETIME;
	/** A light that was made in the last tick of the walk is gone by then: it is added a tick later. */
	private static final int GONE = Marks.LIFETIME + 2;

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
			server.runCommand("weather clear");
			BlockScene.build(ctx, server);
			server.runCommand("fill 0 " + Y + " " + ROW + " " + FAR + " " + Y + " " + ROW + " stone");
			showsTheWay(ctx, server, mcp);
			showsWhatIsToBeDug(ctx, server, mcp);
			outlinesTheMobInAFight(ctx, server, mcp);
		}
	}

	private static void showsTheWay(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		teleport(ctx, server, 0, FEET, ROW);
		ctx.waitTicks(GONE);
		expect(0, particles(ctx), "before the walk");

		CompletableFuture<HttpResponse<String>> walk = mcp.send("goto", target(FAR, FEET, ROW));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		ctx.waitTicks(SHOWN);
		// More than the trail and the ring can have: so the beam is there, too.
		Beam beam = Beam.at(new Spot(FAR + 0.5, FEET, ROW + 0.5), FAR);
		int others = trailAndRing(beam);
		int shown = particles(ctx);
		if (shown <= others) throw new AssertionError("the trail, the ring and the beam should be there, but there are only " + shown);

		ctx.getInput().pressKey(options -> options.keyToggleGui);
		ctx.waitTicks(GONE);
		expect(0, particles(ctx), "with the HUD hidden");
		ctx.getInput().pressKey(options -> options.keyToggleGui);
		ctx.waitTicks(SHOWN);
		if (particles(ctx) == 0) throw new AssertionError("the lights should be back with the HUD");

		pause(ctx, mcp, "goto", walk);
		ctx.waitTicks(GONE);
		expect(0, particles(ctx), "after the walk");
	}

	/** Through a wall on the row, which is seen from all sides, while the player still walks up to it. */
	private static void showsWhatIsToBeDug(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		int wall = 8;
		server.runCommand("fill " + wall + " " + FEET + " " + ROW + " " + wall + " " + (FEET + 3) + " " + ROW + " stone");
		BlockScene.carry(ctx, server, 0, List.of("wooden_pickaxe"));
		teleport(ctx, server, 0, FEET, ROW);
		ctx.waitTicks(GONE);
		expect(0, particles(ctx), "before the road");

		int end = wall + 4;
		CompletableFuture<HttpResponse<String>> road = mcp.send("make_path", target(end, FEET, ROW));
		ctx.waitFor(mc -> mc.player.getX() > 1);
		ctx.waitTicks(SHOWN / 2);
		Beam beam = Beam.at(new Spot(end + 0.5, FEET, ROW + 0.5), end);
		int others = trailAndRing(beam) + beam.motes();
		int shown = particles(ctx);
		if (shown <= others) throw new AssertionError("the lights around the opening should be there, but there are only " + shown + ", and " + others + " can be others");

		pause(ctx, mcp, "make_path", road);
		ctx.waitTicks(GONE);
		expect(0, particles(ctx), "after the road");
	}

	/** With a bare hand, so that it takes a while. */
	private static void outlinesTheMobInAFight(ClientGameTestContext ctx, TestServerContext server, McpTestClient mcp) {
		MobScene.allowMonsters(server);
		BlockScene.carry(ctx, server, 0, List.of());
		teleport(ctx, server, 0, FEET, 0);
		MobScene.summon(ctx, server, "husk", BlockScene.FLOOR, "NoAI:1b");
		MobScene.summon(ctx, server, "cow", BlockScene.FLOOR.east(2), "NoAI:1b");
		expect("", ctx.computeOnClient(MarksGameTest::outlined), "before the fight");

		JsonObject husk = new JsonObject();
		husk.addProperty("entity", "husk");
		CompletableFuture<HttpResponse<String>> fight = mcp.send("attack", husk);
		ctx.waitFor(mc -> !outlined(mc).isEmpty());
		expect("husk", ctx.computeOnClient(MarksGameTest::outlined), "during the fight");

		pause(ctx, mcp, "attack", fight);
		expect("", ctx.computeOnClient(MarksGameTest::outlined), "after the fight");
		MobScene.removeMobs(ctx, server);
	}

	/** Pauses the AI, which ends the action, and resumes it. */
	private static void pause(ClientGameTestContext ctx, McpTestClient mcp, String tool, CompletableFuture<HttpResponse<String>> call) {
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		checkStart("ERR PAUSED", mcp.await(ctx, tool, call), "paused");
		ctx.getInput().pressKey(PauseControls.DEFAULT_KEY);
		ctx.waitTick();
	}

	/** The most lights that these can have, each of which is there at most twice. */
	private static int trailAndRing(Beam beam) {
		return 2 * (Trail.STEPS * Trail.MOTES_PER_STEP + beam.ring().size());
	}

	private static int particles(ClientGameTestContext ctx) {
		// Vanilla: such as "SINGLE_QUADS: 12 T: 12", the last number of which counts all.
		String count = ctx.computeOnClient(mc -> mc.particleEngine.countParticles());
		return Integer.parseInt(count.substring(count.lastIndexOf(' ') + 1));
	}

	/** Which mobs around are drawn with an outline. */
	private static String outlined(Minecraft mc) {
		return mc.level.getEntitiesOfClass(Mob.class, mc.player.getBoundingBox().inflate(8)).stream()
			.filter(mob -> mc.getEntityRenderDispatcher().extractEntity(mob, 1).outlineColor != EntityRenderState.NO_OUTLINE)
			.map(mob -> mob.getType().toShortString()).collect(Collectors.joining(","));
	}

	private static void expect(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
