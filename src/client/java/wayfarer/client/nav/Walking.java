package wayfarer.client.nav;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.control.WalkInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.marks.Trail;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Walker;
import wayfarer.core.nav.Way;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Finds routes for the player and walks them, one {@link Walk} at a time. Client thread only. */
public final class Walking {
	/** One walk: a {@link Walker} says every tick which keys the {@link WalkInput} presses. */
	private record Walk(LocalPlayer player, Goal goal, Walker walker, WalkInput input) implements Action {
		@Override
		public String doing() {
			return "walking to " + text(goal);
		}

		@Override
		public Way way() {
			return walker.way(Trail.STEPS);
		}

		@Override
		public Goal toward() {
			return goal;
		}

		@Override
		public int maxTicks() {
			return walker.maxTicks();
		}

		@Override
		public ToolResult tick() {
			Walker.Move move = walker.tick(PlayerMotion.of(player));
			return switch (move.state()) {
				case ARRIVED -> arrived(player);
				case STUCK -> ToolResult.error(ErrorCode.STUCK, "stuck at " + here(player) + " on the way to " + text(goal));
				case OFF_ROUTE -> ToolResult.error(ErrorCode.STUCK, "something moved you off the route; stopped at " + here(player));
				case WAY_CHANGED -> ToolResult.error(ErrorCode.STUCK, "the blocks on the way changed; stopped at " + here(player));
				case WALKING -> {
					if (!Float.isNaN(move.yaw())) player.setYRot(move.yaw());
					input.set(move.keys(), move.jump(), false);
					yield null;
				}
			};
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return switch (why) {
				case LEFT_WORLD -> ToolResult.error(ErrorCode.NOT_IN_WORLD, "left the world while walking");
				case RESPAWNED -> ToolResult.error(ErrorCode.STUCK, "the walk ended because you respawned or changed dimension");
				case PAUSED -> ToolResult.error(ErrorCode.PAUSED, "the player paused the AI; stopped at " + here(player));
				case DIED -> ToolResult.error(ErrorCode.DEAD, "you died while walking at " + here(player));
				case CANCELLED -> ToolResult.error(ErrorCode.STUCK, "the call was cancelled; stopped at " + here(player));
				case ATTACKED -> why.reply("walking at " + here(player), ErrorCode.STUCK);
			};
		}
	}

	/** The hint when only the player can make walking possible. */
	private static final String ASK_PLAYER = "ask the player, then try again";
	/** The hint when the target is right but too far for one walk. */
	private static final String GO_PART_WAY = "go part of the way first";

	private final PlayerControl control;

	public Walking(PlayerControl control) {
		this.control = control;
	}

	/** Finds a route to {@code goal} and starts walking it until {@code cancelled} is done. */
	public Started start(Goal goal, Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, to(player, around(player), goal), cancelled);
	}

	/** A walk to {@code goal} along the route that is found in this world, or why there is none. */
	public static Ready to(LocalPlayer player, Grid grid, Goal goal) {
		ToolResult unable = unable(player);
		if (unable != null) return Ready.answered(unable);
		Pos start = place(player, grid);
		if (PathFinder.tooFar(start, goal)) {
			return Ready.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, text(goal) + " is "
				+ (int) Math.ceil(Math.hypot(goal.x() - start.x(), goal.z() - start.z())) + " blocks away; goto goes at most "
				+ PathFinder.MAX_DISTANCE, GO_PART_WAY));
		}
		PathFinder.Result route = PathFinder.find(grid, start, nearestPlace(grid, goal));
		if (!route.found()) return Ready.answered(noPath(player, grid, start, goal, route));
		return Ready.to(along(player, grid, goal, start, route.steps(), false));
	}

	/** Why the player cannot walk at all now, wherever they are and want to go, or null. */
	private static ToolResult unable(LocalPlayer player) {
		if (player.isSpectator()) return ToolResult.error(ErrorCode.NO_PATH, "you are in spectator mode", ASK_PLAYER);
		return player.isPassenger() ? ToolResult.error(ErrorCode.NO_PATH, "you are riding something", ASK_PLAYER) : null;
	}

	/**
	 * The answer to a player whose {@link #place} is none to stand in, so that there is nowhere to start from.
	 *
	 * @param more what else to say, after the reason
	 */
	public static ToolResult notStanding(LocalPlayer player, String more) {
		return ToolResult.error(ErrorCode.NO_PATH, "you are not standing on a floor goto can walk on, with room above it;"
			+ " under you is " + BlockSurroundings.under(player) + more, ASK_PLAYER);
	}

	/** The blocks the client knows, for a walk that starts where the player is now, whatever they are in or on there. */
	public static Grid around(LocalPlayer player) {
		return around(player, new LevelGrid(Minecraft.getInstance().level));
	}

	/** The same with these blocks. */
	public static Grid around(LocalPlayer player, Grid blocks) {
		return blocks.leaving(pos(player.blockPosition())).standingOn(ground(player), player.getY());
	}

	/** Where the player belongs in the grid. At the edge of a block the feet are beside it or above a lower floor. */
	public static Pos place(LocalPlayer player, Grid grid) {
		return grid.start(pos(player.blockPosition()), player.getY(), ground(player));
	}

	/** The block that holds the player up, or null in the air. */
	private static Pos ground(LocalPlayer player) {
		return player.mainSupportingBlockPos.map(Walking::pos).orElse(null);
	}

	/**
	 * A walk along a route that is known already.
	 *
	 * @param goal         what the replies call the end of the route
	 * @param start        the {@link #place} of the player
	 * @param route        the places to step on after the start; none when the player only has to get inside the start
	 * @param keepsToSteps see {@link Walker}
	 */
	public static Action along(LocalPlayer player, Grid grid, Goal goal, Pos start, List<Pos> route, boolean keepsToSteps) {
		List<Pos> steps = Walker.stepsFrom(pos(player.blockPosition()), start, route);
		return new Walk(player, goal, new Walker(grid, start, steps, keepsToSteps), new WalkInput());
	}

	/** The place that belongs to a goal which may be half a block off, as {@link Grid#nearestPlace} says. */
	private static Goal nearestPlace(Grid grid, Goal goal) {
		return goal.y() == null ? goal : Goal.at(grid.nearestPlace(new Pos(goal.x(), goal.y(), goal.z())));
	}

	private static ToolResult arrived(LocalPlayer player) {
		return ToolResult.ok(Kv.of("OK").put("pos", here(player)));
	}

	private static ToolResult noPath(LocalPlayer player, Grid grid, Pos start, Goal goal, PathFinder.Result result) {
		String noRoute = "no walking route to " + text(goal) + (goal.y() == null ? " at any height" : "");
		return switch (result.failure()) {
			case START_NOT_STANDABLE -> notStanding(player, "");
			case GOAL_NOT_LOADED -> ToolResult.error(ErrorCode.NO_PATH, text(goal) + " is not loaded yet, so its blocks are unknown", GO_PART_WAY);
			case GOAL_NOT_STANDABLE -> wrongHeight(player, grid, start, goal);
			case NO_ROUTE -> ToolResult.error(ErrorCode.NO_PATH, noRoute + " in the loaded area; the nearest place you can reach is "
				+ text(result.nearest()));
			case NO_WAY_OUT -> ToolResult.error(ErrorCode.NO_PATH, noRoute + ": you cannot walk out of the area you are in; the nearest place"
				+ " you can reach is " + text(result.nearest()), "pick a target inside it");
			case TOO_FAR_TO_SEARCH -> ToolResult.error(ErrorCode.NO_PATH, noRoute + " found within the search limit; the nearest place found is "
				+ text(result.nearest()));
		};
	}

	/** The answer to a goal at a height where nobody can stand: the height there that can be walked to, or why there is none. */
	private static ToolResult wrongHeight(LocalPlayer player, Grid grid, Pos start, Goal goal) {
		Goal anyHeight = new Goal(goal.x(), null, goal.z());
		PathFinder.Result route = PathFinder.find(grid, start, anyHeight);
		if (!route.found()) return noPath(player, grid, start, anyHeight, route);
		Pos end = route.steps().isEmpty() ? start : route.steps().getLast();
		return ToolResult.error(ErrorCode.NO_PATH, text(goal) + " is not a place to stand", "at this x and z you can walk to y=" + end.y());
	}

	private static Pos pos(BlockPos p) {
		return new Pos(p.getX(), p.getY(), p.getZ());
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
