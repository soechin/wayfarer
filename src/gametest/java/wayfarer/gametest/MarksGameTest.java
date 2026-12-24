package wayfarer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import wayfarer.client.PauseControls;
import wayfarer.client.marks.Marks;
import wayfarer.core.marks.Beam;
import wayfarer.core.marks.Trail;
import wayfarer.core.nav.Way.Spot;

import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

import static wayfarer.gametest.BlockScene.FEET;
import static wayfarer.gametest.BlockScene.Y;
import static wayfarer.gametest.GotoDriver.checkStart;
import static wayfarer.gametest.GotoDriver.target;
import static wayfarer.gametest.GotoDriver.teleport;

/**
 * What the player sees in the world of what the AI does, in a place high in the air where there are no other particles: the way of a
 * {@code goto}. It is gone soon after the walk.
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

	private static void expect(Object expected, Object actual, String when) {
		if (!expected.equals(actual)) throw new AssertionError(when + ": expected <" + expected + "> but was <" + actual + ">");
	}
}
