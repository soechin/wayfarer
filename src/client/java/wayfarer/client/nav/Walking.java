package wayfarer.client.nav;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.food.FoodConstants;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.Ready;
import wayfarer.client.control.Riding;
import wayfarer.client.control.WalkInput;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.PlayerMotion;
import wayfarer.client.world.Tools;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Follower;
import wayfarer.core.nav.Fumes;
import wayfarer.core.nav.Gaze;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Walker;
import wayfarer.core.nav.Way;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Finds routes for the player and walks them, one {@link Walk} at a time. Client thread only. */
public final class Walking {
	/** One walk: a {@link Follower} says every tick which keys the {@link WalkInput} presses. */
	private record Walk(LocalPlayer player, Goal goal, Follower route, Predicate<LocalPlayer> sprints, WalkInput input) implements Action {
		@Override
		public String doing() {
			return "walking to " + text(goal);
		}

		@Override
		public Phrase title() {
			return HudText.WALKING.of(text(goal));
		}

		@Override
		public Way way() {
			return sprints.test(player) ? route.way() : route.way().walked();
		}

		@Override
		public Goal toward() {
			return goal;
		}

		@Override
		public int maxTicks() {
			return route.maxTicks();
		}

		@Override
		public ToolResult tick() {
			Walker.Move move = route.tick(PlayerMotion.of(player));
			return switch (move.state()) {
				case ARRIVED -> arrived(player);
				case STUCK -> ToolResult.error(ErrorCode.STUCK, "stuck at " + here(player) + " on the way to " + text(goal));
				case OFF_ROUTE -> ToolResult.error(ErrorCode.STUCK, "something moved you off the route; stopped at " + here(player));
				case IN_BREATH -> ToolResult.error(ErrorCode.STUCK, "dragon's breath has come onto the way; stopped at " + here(player));
				case WAY_CHANGED -> ToolResult.error(ErrorCode.STUCK, "the blocks on the way changed; stopped at " + here(player));
				case WALKING -> {
					if (!Float.isNaN(move.yaw())) player.setYRot(move.yaw());
					player.setXRot(Gaze.pitch(route.way(), player.getXRot()));
					if (move.sneak()) input.sneak(move.keys(), move.jump());
					else input.set(move.keys(), move.jump(), move.sprint() && sprints.test(player));
					yield null;
				}
			};
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return Walking.interrupted(player, why);
		}
	}

	/** The hint in water without a shore, where the edge is too high as a rule. Under ice it is no help: break_block breaks nothing above water. */
	private static final String MAKE_A_SHORE = "break_block the edge down to the height of the water, or place_block a block into the water at the edge,"
		+ " then call it again";
	/** The hint for who stands on something like a fence, or under a ceiling that is too low. */
	private static final String MAKE_A_FLOOR = "break the block under you with break_block, or the one above you when there are less than 2 blocks of room,"
		+ " then call it again; when that block has to stay, such as a chest or a bed, call place_block for a block such as dirt right above it instead,"
		+ " then call it again; when that fails too, ask the user to move you";
	/**
	 * The hint for who does not come down. Levitation ends, a bubble column can too, and in a cobweb one sinks slowly, but who flies above lava or the void
	 * stays there.
	 */
	private static final String COME_DOWN = "call it again; when that fails too, ask the user to bring you down to the ground";
	/** The hint for who climbs to where nothing leads off. */
	private static final String GET_OFF = "call get_surroundings to see what closes the way: open a closed trapdoor above you with switch_block, or break the block"
		+ " above you with break_block, or go on downward with place_block for another ladder right below the lowest one; then call it again";
	/** The hint in lava without a shore. With one, the player gets out by themselves. */
	public static final String LOWER_THE_EDGE = "lower the edge to the height of the lava with break_block, then call get_status until it says that you are out";
	/** The hint of a tool that does not walk that far by itself, or does not know the blocks there. */
	private static final String COME_NEARER = NextStep.from("a place beside it");

	private Walking() {
	}

	/**
	 * A walk to {@code goal} along the route that is found in this world, or why there is none.
	 *
	 * @param otherwise as for {@link #noPath}
	 */
	public static Ready to(LocalPlayer player, Grid grid, Goal goal, String otherwise) {
		return to(player, grid, goal, otherwise, false);
	}

	/** @param sprints whether they sprint as in {@link #sprinting} */
	public static Ready to(LocalPlayer player, Grid grid, Goal goal, String otherwise, boolean sprints) {
		Pos start = place(player, grid);
		ToolResult unable = unable(player, start, goal);
		if (unable != null) return Ready.answered(unable);
		PathFinder.Result route = PathFinder.find(grid, start, grid.nearestPlace(goal));
		if (!route.found() && grid.isBarredByBreath(through -> PathFinder.find(through, start, through.nearestPlace(goal)).found())) {
			return Ready.answered(ToolResult.error(ErrorCode.NO_PATH, "no walking route to " + text(goal) + "; " + Fumes.IN_THE_WAY,
				Fumes.GOES_AWAY + "call it again, or pick another target"));
		}
		if (!route.found()) return Ready.answered(noPath(player, start, goal, route, other -> PathFinder.find(grid, start, other), otherwise));
		return Ready.to(sprints ? sprinting(player, grid, goal, start, route.steps()) : along(player, grid, goal, start, route.steps(), false));
	}

	/**
	 * For a goal to which there is no way: a walk to the nearest place to it, in a straight line, or null for a player who gets no nearer or cannot walk.
	 *
	 * @param sprints whether they sprint as in {@link #sprinting}
	 */
	public static Action closer(LocalPlayer player, Grid grid, Goal goal, boolean sprints) {
		Pos start = place(player, grid);
		Pos nearest = PathFinder.search(grid, start, goal, PathFinder.MAX_VISITED).nearest();
		return nearest == null || nearest.equals(start) ? null : to(player, grid, Goal.at(nearest), null, sprints).action();
	}

	/** Why the player cannot walk at all now, or not that far from {@code start}, their {@link #place}, or null. */
	public static ToolResult unable(LocalPlayer player, Pos start, Goal goal) {
		ToolResult unable = unable(player);
		if (unable != null) return unable;
		return !PathFinder.tooFar(start, goal) ? beyondBorder(player, goal) : ToolResult.error(ErrorCode.INVALID_ARGUMENT, text(goal) + " is "
			+ (int) Math.ceil(Math.hypot(goal.x() - start.x(), goal.z() - start.z())) + PathFinder.TOO_FAR, COME_NEARER);
	}

	/** Why the player cannot walk at all now, wherever to, or null. */
	public static ToolResult unable(LocalPlayer player) {
		if (player.isSpectator()) return ToolResult.error(ErrorCode.NO_PATH, "you are in spectator mode", PlayerControl.ASK_USER);
		return player.isPassenger() ? ToolResult.error(ErrorCode.NO_PATH, Riding.doing(player), Riding.hint(player)) : null;
	}

	/** The answer to a goal that the border of the world keeps the player from, or null. */
	public static ToolResult beyondBorder(LocalPlayer player, Goal goal) {
		return LevelGrid.beyondBorder(player, goal.x(), goal.z()) ? ToolResult.error(ErrorCode.NO_PATH, text(goal) + " is beyond the border of the world") : null;
	}

	/**
	 * The answer to a player whose {@link #place} is none to stand in, so that there is nowhere to start from.
	 *
	 * @param more what else to say, after the reason
	 */
	public static ToolResult notStanding(LocalPlayer player, String more) {
		BlockPos web = BlockSurroundings.cobweb(player);
		if (web != null) return ToolResult.error(ErrorCode.NO_PATH, "you hang in a cobweb at " + BlockSurroundings.text(web) + more,
			Tools.mayBreak(player, web) ? "call break_block there, then call it again" : COME_DOWN);
		if (player.onClimbable() && !player.onGround()) {
			return ToolResult.error(ErrorCode.NO_PATH, "you hang on " + BlockSurroundings.name(player.level(), player.blockPosition())
				+ ", and no way was found from there to a place to stand" + more, GET_OFF);
		}
		return ToolResult.error(ErrorCode.NO_PATH, "you are not standing on a floor goto can walk on, with room above it;"
			+ " under you is " + BlockSurroundings.under(player) + more, player.isInLava() ? LOWER_THE_EDGE : player.onGround() ? MAKE_A_FLOOR : COME_DOWN);
	}

	/**
	 * The answer to a player from whose {@link #place} nothing begins that leads around doors: they are in a doorway, or nowhere that {@code goto}
	 * could begin either.
	 *
	 * @param tool the name of the tool that leads around doors
	 * @param more what else to say, after the reason
	 */
	public static ToolResult noStart(LocalPlayer player, String tool, String more) {
		Grid blocks = around(player);
		if (!blocks.standable(place(player, blocks))) return notStanding(player, more);
		return ToolResult.error(ErrorCode.NO_PATH, "you are in a doorway, and " + tool + " leads around doors" + more,
			"call goto to a place in front of the door or behind it first, then call it again");
	}

	/**
	 * The answer to a player in water who gets to no shore.
	 *
	 * @param more what else to say, after the reason
	 */
	public static ToolResult noShore(String more) {
		return ToolResult.error(ErrorCode.NO_PATH, "you are in water, and no shore was found that you can swim to" + more, MAKE_A_SHORE);
	}

	/** The blocks the client knows, for a walk that starts where the player is now, whatever they are in or on there. */
	public static Grid around(LocalPlayer player) {
		return around(player, new LevelGrid(player));
	}

	/** The same for a player who also sneaks over floors that burn, such as magma blocks. */
	public static Grid sneaking(LocalPlayer player) {
		return around(player, LevelGrid.sneaking(player));
	}

	/** The same for one who digs, and so puts out the fires that are in the way. */
	public static Grid digging(LocalPlayer player) {
		return around(player, LevelGrid.digging(player));
	}

	/** The same for one who climbs what there is to climb as well, such as ladders. */
	public static Grid climbing(LocalPlayer player) {
		return around(player, LevelGrid.climbing(player));
	}

	/** The same with these blocks. */
	public static Grid around(LocalPlayer player, Grid blocks) {
		return blocks.leaving(BlockSurroundings.pos(player.blockPosition())).standingOn(ground(player), player.getY());
	}

	/** Where the player belongs in the grid. At the edge of a block the feet are beside it or above a lower floor. */
	public static Pos place(LocalPlayer player, Grid grid) {
		return grid.startBeside(grid.start(BlockSurroundings.pos(player.blockPosition()), player.getY(), ground(player)), player.getX(), player.getZ());
	}

	/** The block that holds the player up, or null in the air. */
	private static Pos ground(LocalPlayer player) {
		return player.mainSupportingBlockPos.map(BlockSurroundings::pos).orElse(null);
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
		return along(player, grid, goal, start, route, keepsToSteps, _ -> false);
	}

	/** The same for a player who does not keep to the steps, and sprints where there is room and as long as they have the food for it. */
	public static Action sprinting(LocalPlayer player, Grid grid, Goal goal, Pos start, List<Pos> route) {
		return along(player, grid, goal, start, route, false, Walking::hasFoodToSprint);
	}

	/** The same for one who has to get away, and sprints as long as vanilla lets them. */
	public static Action running(LocalPlayer player, Grid grid, Goal goal, Pos start, List<Pos> route) {
		return along(player, grid, goal, start, route, false, runner -> runner.getFoodData().hasEnoughFood());
	}

	private static Action along(LocalPlayer player, Grid grid, Goal goal, Pos start, List<Pos> route, boolean keepsToSteps,
			Predicate<LocalPlayer> sprints) {
		return new Walk(player, goal, Follower.of(grid, BlockSurroundings.pos(player.blockPosition()), start, route, keepsToSteps), sprints, new WalkInput());
	}

	/**
	 * Design choice: a sprint takes only food points that the player does not need to heal. Vanilla: they heal with {@code HEAL_LEVEL} or more, and could
	 * sprint with more than {@code SPRINT_LEVEL}. A block at a sprint adds 0.1 exhaustion and one at a walk none ({@code EXHAUSTION_SPRINT},
	 * {@code EXHAUSTION_WALK}), and 4 of that take one point of saturation, or then of food. Cost: with 18 points or fewer they walk.
	 */
	private static boolean hasFoodToSprint(LocalPlayer player) {
		return player.getFoodData().getFoodLevel() > FoodConstants.HEAL_LEVEL;
	}

	private static ToolResult arrived(LocalPlayer player) {
		return ToolResult.ok(Kv.of("OK").put("pos", here(player)));
	}

	/** The reply when a walk ends early for that reason. */
	public static ToolResult interrupted(LocalPlayer player, Action.Interruption why) {
		return switch (why) {
			case LEFT_WORLD -> ToolResult.error(ErrorCode.NOT_IN_WORLD, "left the world while walking");
			case RESPAWNED -> ToolResult.error(ErrorCode.STUCK, "the walk ended because you respawned or changed dimension",
				Action.Interruption.FROM_HERE);
			case PAUSED -> ToolResult.error(ErrorCode.PAUSED, "the user paused you; stopped at " + here(player));
			case DIED -> ToolResult.error(ErrorCode.DEAD, "you died while walking at " + here(player));
			case CANCELLED -> ToolResult.error(ErrorCode.STUCK, "the call was cancelled; stopped at " + here(player));
			case ATTACKED, IN_LAVA, IN_BREATH -> why.reply("walking at " + here(player), ErrorCode.STUCK);
		};
	}

	/**
	 * The answer when the search has found no route.
	 *
	 * @param find      looks for one from {@code start} to another goal
	 * @param otherwise the hint that names another way to get there than to walk, or null for the usual one
	 */
	public static ToolResult noPath(LocalPlayer player, Pos start, Goal goal, PathFinder.Result result, Function<Goal, PathFinder.Result> find,
			String otherwise) {
		String noRoute = "no walking route to " + text(goal) + (goal.y() == null ? " at any height" : "");
		return switch (result.failure()) {
			case START_NOT_STANDABLE -> notStanding(player, "");
			case NO_SHORE -> noShore("");
			case GOAL_NOT_LOADED -> ToolResult.error(ErrorCode.NO_PATH, text(goal) + " is not loaded yet, so its blocks are unknown", COME_NEARER);
			case GOAL_NOT_STANDABLE -> wrongHeight(player, start, goal, find, otherwise);
			case NO_ROUTE -> ToolResult.error(ErrorCode.NO_PATH, noRoute + " in the loaded area; the nearest place you can reach is "
				+ text(result.nearest()), otherwise);
			case NO_WAY_OUT -> ToolResult.error(ErrorCode.NO_PATH, noRoute + ": you cannot walk out of the area you are in; the nearest place"
				+ " you can reach is " + text(result.nearest()), otherwise);
			case TOO_FAR_TO_SEARCH -> ToolResult.error(ErrorCode.NO_PATH, noRoute + " found within the search limit; the nearest place found is "
				+ text(result.nearest()), otherwise == null || result.nearest().equals(start) ? otherwise
				: "call goto to that nearest place first, then call it again; when that fails too, " + otherwise);
		};
	}

	/** The answer to a goal at a height where nobody can stand: the height there that can be walked to, or why there is none. */
	private static ToolResult wrongHeight(LocalPlayer player, Pos start, Goal goal, Function<Goal, PathFinder.Result> find, String otherwise) {
		Goal anyHeight = new Goal(goal.x(), null, goal.z());
		PathFinder.Result route = find.apply(anyHeight);
		if (!route.found()) return noPath(player, start, anyHeight, route, find, otherwise);
		Pos end = route.steps().isEmpty() ? start : route.steps().getLast();
		return ToolResult.error(ErrorCode.NO_PATH, text(goal) + " is not a place to stand", otherwise == null ? null
			: "call goto with y=" + end.y() + ", the height there that you can walk to; when it has to be y=" + goal.y() + ", " + otherwise);
	}

	private static String here(LocalPlayer player) {
		return Coords.block(player.getX(), player.getY(), player.getZ());
	}

	/** As a goal is called in replies. */
	public static String text(Goal goal) {
		return goal.y() == null ? "x=" + goal.x() + " z=" + goal.z() : Coords.block(goal.x(), goal.y(), goal.z());
	}

	private static String text(Pos p) {
		return Coords.block(p.x(), p.y(), p.z());
	}
}
