package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Action.Interruption;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.switching.Switching;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.going.Door;
import wayfarer.core.going.Hurdle;
import wayfarer.core.going.Leftovers;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * The ways of {@code goto} for a player who goes after a mob: through closed doors and fires, up ladders, and up walls that are too high for a jump. They do that one at
 * a time and then look for a way anew, because the mob has moved meanwhile. The doors they close again once their way does not lead through any more. The blocks
 * that they place to get up stay, because there is no time to take them away. One for each fight; client thread only.
 */
public final class Hurdles {
	/** Design choice: how long the player goes about to close doors after a fight. Cost: one that takes longer stays open, and the reply names it. */
	public static final int CLOSING_TICKS = 10 * WaitLimits.SECOND;
	/** Derived: from the next place on either side of a doorway the player reaches the door, and from one more, too. */
	private static final int BESIDE = 2;

	private final LocalPlayer player;
	private final RouteSearch search = new RouteSearch();
	private SmallThings doing = new SmallThings();
	private final Set<Door> opened = new LinkedHashSet<>();
	private final Set<Pos> placed = new LinkedHashSet<>();
	/** The doors that they could not close. */
	private final Set<Door> givenUp = new HashSet<>();
	/** The world for a player who climbs, as it was looked at in the game tick {@link #lookedAt}. */
	private LevelGrid blocks;
	private int lookedAt;
	private int closing;

	public Hurdles(LocalPlayer player) {
		this.player = player;
	}

	/**
	 * A way to a target.
	 *
	 * @param leg    the part of it up to the first hurdle, or null when there is none
	 * @param places all of it, from where the player is
	 * @param result why there is none
	 */
	public record Way(Hurdle.Leg leg, List<Pos> places, PathFinder.Result result) {
		public boolean found() {
			return leg != null;
		}
	}

	/** @param most how many places to try */
	public Way to(PathFinder.Target target, int most) {
		Grid grid = grid();
		return way(search.find(grid, doors(), Lifting.toStay(player, grid), Walking.place(player, grid), target, most));
	}

	/** The way to a certain place, as {@code goto} finds it. */
	public Way to(Goal goal) {
		Grid grid = grid();
		return way(search.find(grid, doors(), Lifting.toStay(player, grid), Walking.place(player, grid), goal));
	}

	private Way way(RouteSearch.Found found) {
		if (found.route() == null) return new Way(null, List.of(), found.result());
		Grid walked = Walking.around(player);
		Hurdle.Leg leg = found.route().leg(place -> walked.swims(place) || walked.standable(place) && !walked.isDoorway(place));
		return new Way(leg, found.route().places(), found.result());
	}

	/**
	 * Why there is none to that goal.
	 *
	 * @param otherwise as for {@link Walking#noPath}
	 */
	public ToolResult none(Goal goal, Way way, String otherwise) {
		return search.withReasons(Walking.noPath(player, Walking.place(player, grid()), goal, way.result(), other -> to(other).result(), otherwise));
	}

	/** The blocks around a player who also climbs. */
	public Grid grid() {
		if (blocks == null || lookedAt != player.tickCount) {
			blocks = LevelGrid.climbing(player);
			lookedAt = player.tickCount;
		}
		return Walking.around(player, blocks);
	}

	/** Design choice: one that only a pressure plate opens is a wall, because it closes again before the player has looked for the way on. Cost: a longer way, or none. */
	private Function<Pos, Door> doors() {
		Function<Pos, Door> closed = WayAhead.closedDoors(player.level(), blocks);
		return half -> {
			Door door = closed.apply(half);
			return door == null || !door.byHand() ? null : door;
		};
	}

	/** Whether the player is on a ladder or the like, from where there can be a way. */
	public boolean hangs() {
		return !player.onGround() && player.onClimbable() && grid().hangs(Walking.place(player, grid()));
	}

	/** Whether the player is doing something about one. */
	public boolean isBusy() {
		return doing.running() != null;
	}

	/** Presses the keys for it. */
	public ClientInput input() {
		return doing.input();
	}

	/** Goes on with it. */
	public void goOn() {
		doing.goOn();
	}

	/** Lets go of it. */
	public void stop() {
		doing.interrupt(Interruption.CANCELLED);
		doing = new SmallThings();
	}

	/** Begins with one in front of which the player is. */
	public void begin(Hurdle next) {
		switch (next) {
			case Hurdle.Shut(Pos _, Door door) -> open(door);
			case Hurdle.Wall(Pos from, int _) -> raise(from);
			case Hurdle.Burning(Pos _, Pos fire) -> putOut(fire);
			case Hurdle.Narrow(Pos from, List<Pos> steps) -> doing.begin(Ready.to(Walking.along(player, grid(), Goal.at(steps.getLast()), from, steps, true)), _ -> {
			});
		}
	}

	private void open(Door door) {
		ToolResult refusal = door.refusal(WayAhead.holds(player.level(), lower(door)));
		// From the click on, although the player may be kept from seeing what came of it.
		if (refusal == null) opened.add(door);
		doing.begin(refusal != null ? Ready.answered(refusal) : Switching.ready(player, half(door), SwitchRules.OPEN), reply -> {
			if (!reply.ok()) search.shut(door, reply.reason());
		});
	}

	private void putOut(Pos fire) {
		doing.begin(Breaking.ready(player, BlockSurroundings.at(fire)), reply -> {
			if (!reply.ok() && DoorWalk.burns(player, fire)) search.burns(fire, reply.reason());
		});
	}

	/** Places one block. From up there, the wall is one lower. */
	private void raise(Pos from) {
		Pillar pillar = Pillar.of(player);
		if (pillar.growth() == 0) return;
		placed.add(from);
		doing.begin(pillar.raise(from), reply -> {
			if (!reply.ok()) search.tooHigh(from, reply.reason());
		});
	}

	/**
	 * Closes a door behind the player when they see and reach one that they have opened.
	 *
	 * @param way where they go next, so that they do not close one that they go through
	 * @return whether there is such a door
	 */
	public boolean closes(List<Pos> way) {
		Door door = opened.stream().filter(one -> isToClose(one) && !isIn(one, place()) && way.stream().noneMatch(place -> isIn(one, place)))
			.filter(one -> spot(one) != null).findFirst().orElse(null);
		if (door != null) close(door);
		return door != null;
	}

	/** Goes back to the doors that are still open and closes them, one after the other; answers whether the player is still about it. */
	public boolean goesBackToClose() {
		if (++closing > CLOSING_TICKS) stop();
		else if (isBusy()) goOn();
		if (closing > CLOSING_TICKS) return false;
		while (!isBusy()) {
			Door door = opened.stream().filter(this::isToClose).findFirst().orElse(null);
			if (door == null) return false;
			if (!isIn(door, place()) && spot(door) != null) close(door);
			else if (!goesTo(door)) givenUp.add(door);
		}
		return true;
	}

	private void close(Door door) {
		doing.begin(Switching.ready(player, half(door), SwitchRules.CLOSED), reply -> {
			if (!reply.ok()) givenUp.add(door);
		});
	}

	/** Goes beside it. One that the player does not see from there they give up. */
	private boolean goesTo(Door door) {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		PathFinder.Result way = PathFinder.search(grid, place, new Beside(door), PathFinder.MAX_VISITED);
		if (!way.found() || way.steps().isEmpty()) return false;
		doing.begin(Ready.to(Walking.along(player, grid, Goal.at(way.steps().getLast()), place, way.steps(), true)), reply -> {
			if (!reply.ok()) givenUp.add(door);
		});
		return true;
	}

	private Pos place() {
		return Walking.place(player, Walking.around(player));
	}

	private boolean isToClose(Door door) {
		return !givenUp.contains(door) && DoorWalk.isOpen(player, door);
	}

	private static boolean isIn(Door door, Pos place) {
		return place.equals(door.pos()) || place.up(1).equals(door.pos()) || place.equals(door.pos().up(1));
	}

	private Object spot(Door door) {
		return BlockClick.spot(player, half(door));
	}

	/** The half of it to click on: the lower one, unless the player only sees or reaches the other one. A trapdoor is only one block. */
	private BlockPos half(Door door) {
		return DoorWalk.half(player, door);
	}

	private static BlockPos lower(Door door) {
		return BlockSurroundings.at(door.pos());
	}

	/** What the player has not put right again. */
	public Leftovers left() {
		return new Leftovers(opened.stream().filter(door -> DoorWalk.isOpen(player, door)).toList(),
			placed.stream().filter(block -> !player.level().getBlockState(BlockSurroundings.at(block)).canBeReplaced()).toList());
	}

	/** A place on either side of it, outside of the doorway. */
	private record Beside(Door door) implements PathFinder.Target {
		@Override
		public boolean reachedAt(Pos p) {
			return !isIn(door, p) && distance(p) <= BESIDE && Math.abs(p.y() - door.pos().y()) <= 1;
		}

		@Override
		public double distance(Pos p) {
			return p.stepsToColumn(door.pos());
		}

		@Override
		public double estimate(Pos p) {
			return 0;
		}
	}
}
