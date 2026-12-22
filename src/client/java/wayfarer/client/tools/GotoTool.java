package wayfarer.client.tools;

import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import wayfarer.client.ClientThread;
import wayfarer.client.nav.Walking;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.result.ToolResult;
import wayfarer.mcp.Args;
import wayfarer.mcp.ToolRegistry;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** {@code goto}: walk to a block position and answer when the walk ends. */
public final class GotoTool {
	private GotoTool() {
	}

	public static void register(ToolRegistry registry, Walking walking) {
		JsonObject props = new JsonObject();
		props.add("x", Args.integerSchema("block x; east is +x"));
		props.add("y", Args.integerSchema("block y of your feet when standing there; leave it out unless the height matters, and you "
			+ "go to the place at x,z that is reached soonest, whatever its height"));
		props.add("z", Args.integerSchema("block z; south is +z, north is -z"));
		registry.register("goto",
			"Walk to a block position (where your feet will be, as pos in status). Walks around obstacles, "
				+ "climbs " + Body.CLIMB + " block and drops up to " + Body.MAX_DROP + "; does not dig, place, swim or jump over gaps, "
				+ "and stands only on stairs and blocks with a flat top. The target must be at most " + PathFinder.MAX_DISTANCE
				+ " blocks away horizontally. Answers when you arrive, get stuck, or the player pauses you.",
			ToolRegistry.Hints.MOVE, Args.schema(props, "y"), (args, cancelled) -> call(walking, args, cancelled));
	}

	private static ToolResult call(Walking walking, JsonObject args, CompletionStage<Void> cancelled) throws Exception {
		Goal goal = new Goal(Args.integer(args, "x"), Args.optionalInteger(args, "y"), Args.integer(args, "z"));
		Walking.Started started = ClientThread.call(() -> walking.start(goal));
		if (started.answer() != null) return started.answer();
		cancelled.thenRun(() -> cancel(walking, started));
		// Derived: the walk ends within maxTicks game ticks, plus the same allowance for a busy client thread as any
		// other call.
		long waitMs = (long) started.maxTicks() * SharedConstants.MILLIS_PER_TICK + ClientThread.TIMEOUT_MS;
		try {
			return started.done().get(waitMs, TimeUnit.MILLISECONDS);
		} catch (TimeoutException _) {
			cancel(walking, started);
			throw new TimeoutException("the game stopped running while walking");
		}
	}

	private static void cancel(Walking walking, Walking.Started started) {
		Minecraft.getInstance().execute(() -> walking.cancel(started.done()));
	}
}
