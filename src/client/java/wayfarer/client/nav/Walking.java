package wayfarer.client.nav;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.control.Control;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Walker;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.CompletableFuture;

/**
 * The player's one walk at a time. While it runs, the player's input is replaced by a {@link WalkInput} that a
 * {@link Walker} drives every tick; when it ends for any reason, the keyboard input is put back. Client thread only.
 */
public final class Walking {
	/**
	 * How a call to {@link #start} went.
	 *
	 * @param answer   the reply when there is nothing to walk (an error, or already there); otherwise null
	 * @param done     completes with the reply when the walk ends
	 * @param maxTicks the most game ticks the walk can last
	 */
	public record Started(ToolResult answer, CompletableFuture<ToolResult> done, int maxTicks) {
		static Started answered(ToolResult answer) {
			return new Started(answer, null, 0);
		}
	}

	private record Active(LocalPlayer player, ClientInput keyboard, WalkInput input, Walker walker, Goal goal,
		CompletableFuture<ToolResult> done) {
	}

	/** The hint when only the player can make walking possible. */
	private static final String ASK_PLAYER = "ask the player, then try again";
	/** The hint when the target is right but too far for one walk. */
	private static final String GO_PART_WAY = "go part of the way first";

	private final Control control;
	private Active active;

	/** @param control checked every tick, so pausing stops the walk at once */
	public Walking(Control control) {
		this.control = control;
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	/** Finds a route to {@code goal} and starts walking it. */
	public Started start(Goal goal) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) return Started.answered(ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world"));
		if (active != null) return Started.answered(ToolResult.error(ErrorCode.BUSY, "already walking to " + text(active.goal())));
		if (player.isSpectator()) return Started.answered(ToolResult.error(ErrorCode.NO_PATH, "you are in spectator mode", ASK_PLAYER));
		if (player.isPassenger()) return Started.answered(ToolResult.error(ErrorCode.NO_PATH, "you are riding something", ASK_PLAYER));
		LevelGrid grid = new LevelGrid(mc.level);
		BlockPos feet = player.blockPosition();
		Pos start = grid.nearestPlace(new Pos(feet.getX(), feet.getY(), feet.getZ()));
		if (PathFinder.tooFar(start, goal)) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, text(goal) + " is "
				+ Math.round(Math.hypot(goal.x() - start.x(), goal.z() - start.z())) + " blocks away; goto goes at most "
				+ PathFinder.MAX_DISTANCE, GO_PART_WAY));
		}
		PathFinder.Result route = PathFinder.find(grid, start, nearestPlace(grid, goal));
		if (!route.found()) return Started.answered(noPath(grid, start, goal, route));
		if (route.steps().isEmpty()) return Started.answered(arrived(player));
		WalkInput input = new WalkInput();
		Walker walker = new Walker(grid, start, route.steps());
		active = new Active(player, player.input, input, walker, goal, new CompletableFuture<>());
		player.input = input;
		return new Started(null, active.done(), walker.maxTicks());
	}

	/** The place that belongs to a goal which may be half a block off, as {@link LevelGrid#nearestPlace} says. */
	private static Goal nearestPlace(LevelGrid grid, Goal goal) {
		return goal.y() == null ? goal : Goal.at(grid.nearestPlace(new Pos(goal.x(), goal.y(), goal.z())));
	}

	/** Ends the walk that {@code done} belongs to at once, if it is still running; for a caller that stopped waiting. */
	public void cancel(CompletableFuture<ToolResult> done) {
		if (active == null || active.done() != done) return;
		finish(ToolResult.error(ErrorCode.STUCK, "the call was cancelled; stopped at " + here(active.player())));
	}

	private void tick(Minecraft mc) {
		if (active == null) return;
		LocalPlayer player = mc.player;
		if (player == null) {
			finish(ToolResult.error(ErrorCode.NOT_IN_WORLD, "left the world while walking"));
		} else if (player != active.player()) {
			finish(ToolResult.error(ErrorCode.STUCK, "the walk ended because you respawned or changed dimension"));
		} else if (control.paused()) {
			finish(ToolResult.error(ErrorCode.PAUSED, "the player paused the AI; stopped at " + here(player)));
		} else if (player.isDeadOrDying()) {
			finish(ToolResult.error(ErrorCode.STUCK, "you died while walking at " + here(player)));
		} else if (!mc.isPaused()) { // in a paused singleplayer game the client still ticks, but the player cannot move
			Walker.Move move = active.walker().tick(motion(player));
			switch (move.state()) {
				case ARRIVED -> finish(arrived(player));
				case STUCK -> finish(ToolResult.error(ErrorCode.STUCK, "stuck at " + here(player) + " on the way to "
					+ text(active.goal())));
				case OFF_ROUTE -> finish(ToolResult.error(ErrorCode.STUCK, "something moved you off the route; stopped at " + here(player)));
				case WAY_CHANGED -> finish(ToolResult.error(ErrorCode.STUCK, "the blocks on the way changed; stopped at " + here(player)));
				case WALKING -> {
					if (!Float.isNaN(move.yaw())) player.setYRot(move.yaw());
					active.input().set(move.keys(), move.jump());
				}
			}
		}
	}

	/** Gives the player's movement back to the keyboard and answers the caller. */
	private void finish(ToolResult result) {
		Active ended = active;
		active = null;
		if (ended.player().input == ended.input()) ended.player().input = ended.keyboard();
		ended.done().complete(result);
	}

	private static Motion motion(LocalPlayer player) {
		Vec3 v = player.getDeltaMovement();
		double friction = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
		return new Motion(player.getX(), player.getY(), player.getZ(), v.x, v.z, player.onGround(), player.horizontalCollision,
			Body.push(player.onGround(), player.getSpeed(), friction), Body.keep(player.onGround(), friction));
	}

	private static ToolResult arrived(LocalPlayer player) {
		return ToolResult.ok(Kv.of("OK").put("pos", here(player)));
	}

	private static ToolResult noPath(LevelGrid grid, Pos start, Goal goal, PathFinder.Result result) {
		String noRoute = "no walking route to " + text(goal) + (goal.y() == null ? " at any height" : "");
		return switch (result.failure()) {
			case START_NOT_STANDABLE -> ToolResult.error(ErrorCode.NO_PATH, "you are not standing on a floor goto can walk on, with room above it",
				"call status to see what is under you");
			case GOAL_NOT_LOADED -> ToolResult.error(ErrorCode.NO_PATH, text(goal) + " is not loaded yet, so its blocks are unknown", GO_PART_WAY);
			case GOAL_NOT_STANDABLE -> wrongHeight(grid, start, goal);
			case NO_ROUTE -> ToolResult.error(ErrorCode.NO_PATH, noRoute + " in the loaded area; the nearest place you can reach is "
				+ text(result.nearest()));
			case NO_WAY_OUT -> ToolResult.error(ErrorCode.NO_PATH, noRoute + ": you cannot walk out of the area you are in; the nearest place"
				+ " you can reach is " + text(result.nearest()), "pick a target inside it");
			case TOO_FAR_TO_SEARCH -> ToolResult.error(ErrorCode.NO_PATH, noRoute + " found within the search limit; the nearest place found is "
				+ text(result.nearest()));
		};
	}

	/** The answer to a goal at a height where nobody can stand: the height there that can be walked to, or why there is none. */
	private static ToolResult wrongHeight(LevelGrid grid, Pos start, Goal goal) {
		Goal anyHeight = new Goal(goal.x(), null, goal.z());
		PathFinder.Result route = PathFinder.find(grid, start, anyHeight);
		if (!route.found()) return noPath(grid, start, anyHeight, route);
		Pos end = route.steps().isEmpty() ? start : route.steps().getLast();
		return ToolResult.error(ErrorCode.NO_PATH, text(goal) + " is not a place to stand", "at this x and z you can walk to y=" + end.y());
	}

	private static String here(LocalPlayer player) {
		return Coords.block(player.getX(), player.getY(), player.getZ());
	}

	private static String text(Goal goal) {
		return goal.y() == null ? "x=" + goal.x() + " z=" + goal.z() : Coords.block(goal.x(), goal.y(), goal.z());
	}

	private static String text(Pos p) {
		return Coords.block(p.x(), p.y(), p.z());
	}
}
