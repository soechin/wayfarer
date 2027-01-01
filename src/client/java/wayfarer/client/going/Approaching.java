package wayfarer.client.going;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Elsewhere;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.road.DoorWalk;
import wayfarer.client.road.StepUpTo;
import wayfarer.client.road.WayAhead;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Imagined;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.Sight;
import wayfarer.core.going.Approach;
import wayfarer.core.going.Journey;
import wayfarer.core.going.PartWay;
import wayfarer.core.going.RouteSearch;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Starts what a tool does, and when the player cannot do it from where they stand, because it is too far away or something is in front of it, for example, a step
 * closer or a walk to where they can. They go the ways that goto goes, but climb no walls with blocks, so nothing is dug or placed for it. One for each call; client
 * thread only, unless it says otherwise.
 */
public final class Approaching {
	/** Derived: from the middle of a block its corners are 0.87 blocks away, so it is out of reach for sure when the middle is so much farther away than the hand gets. */
	private static final double HALF = 1;
	/** Derived: how far off the middle of a place the player is at most when the walk ends there. What works from all of these works wherever that is. */
	private static final List<Vec3> ENDS = Stream.of(-Access.OFF_MIDDLE, Access.OFF_MIDDLE)
		.flatMap(x -> Stream.of(new Vec3(x, 0, -Access.OFF_MIDDLE), new Vec3(x, 0, Access.OFF_MIDDLE))).toList();

	private final PlayerControl control;
	private final Function<Future<?>, Started> tool;
	private final Approach approach = new Approach();
	/** Whether they have taken a step closer since they arrived last. Something can have held them back in it, so that another one is of no more use. */
	private boolean stepped;

	/** @param tool starts what it does, or answers why not, for the player where they are then */
	public Approaching(PlayerControl control, Function<Future<?>, Started> tool) {
		this.control = control;
		this.tool = tool;
	}

	/** Whether that is the reply after which to {@link #start} again. On any thread. */
	public static boolean goesOn(ToolResult reply) {
		return reply.equals(Action.AGAIN);
	}

	/** Starts what the tool does until {@code cancelled} is done, or a walk to where the player can do it. */
	public Started start(Future<?> cancelled) {
		Started started = tool.apply(cancelled);
		if (started.answer() == null) {
			approach.arrived();
			stepped = false;
		}
		if (started.elsewhere() != null && !approach.isOver()) started = go(started.elsewhere(), cancelled);
		return started.answer() != null ? Started.answered(told(started.answer()))
			: new Started(null, started.done().thenApply(reply -> goesOn(reply) ? reply : told(reply)), started.maxTicks(), null);
	}

	/** Adds where the player is now. Whoever is dead or in no world any more is nowhere. */
	private ToolResult told(ToolResult reply) {
		LocalPlayer player = Minecraft.getInstance().player;
		return approach.ended(reply, player == null || player.isDeadOrDying() ? null : BlockSurroundings.text(player.blockPosition()));
	}

	private Started go(Elsewhere elsewhere, Future<?> cancelled) {
		LocalPlayer player = Minecraft.getInstance().player;
		ToolResult unable = Walking.unable(player);
		ToolResult refused = elsewhere.here().reply();
		String before = elsewhere.here().before();
		if (unable != null) return Started.answered(Approach.unable(refused, unable));
		Look look = new Look(player, elsewhere);
		int away = look.away();
		if (!approach.allows(away)) return Started.answered(Approach.tooFar(refused, away));
		if (Landing.isNeededToClimb(player)) return walk(player, Going.landing(player, Goal.at(look.at.getFirst())), cancelled, before, reply -> approach.walked(0, reply));
		StepUpTo step = stepped ? null : look.step();
		stepped = step != null;
		if (step != null) return walk(player, step, cancelled, before, reply -> approach.walked(0, reply));
		RouteSearch search = new RouteSearch();
		WayAhead way = look.find(search);
		if (way.route() == null) return Started.answered(way.none());
		Goal end = Goal.at(way.route().places().getLast());
		// Not at a sprint: that would save less than 2 seconds, and scares some animals, such as armadillos (vanilla Armadillo.isScaredBy).
		DoorWalk walk = new DoorWalk(player, end, new Journey(search, way.route()), () -> Walking.climbing(player),
			(grid, from, steps) -> Walking.along(player, grid, end, from, steps, false), () -> look.find(search), false);
		return walk(player, walk, cancelled, before, reply -> approach.walked(look.blocks, reply));
	}

	/**
	 * @param before what the call has done already, or null
	 * @param then   hears of the reply when they have got there
	 */
	private Started walk(LocalPlayer player, Action walk, Future<?> cancelled, String before, Consumer<ToolResult> then) {
		Started started = control.start(player, walk, cancelled);
		if (started.answer() != null) return Started.answered(Approach.stopped(started.answer(), before));
		return new Started(null, started.done().thenApply(reply -> {
			if (!reply.ok()) return Approach.stopped(reply, before);
			then.accept(reply);
			return Action.AGAIN;
		}), started.maxTicks(), null);
	}

	/** Looks for the nearest place where the player reaches it, and remembers what else keeps them from it there. */
	private final class Look {
		private final LocalPlayer player;
		private final ToolResult refused;
		private final boolean tooFar;
		private final Supplier<Hindrance> hindrance;
		private final List<Pos> at;
		/** How far away from the eyes something is at most that they may reach. */
		private final double near;
		/** What is in the way at the first place that is near enough, or null. */
		private ToolResult inTheWay;
		/** The first answer from such a place that has nothing to do with where they stand, as a rule, such as that they may not do it; or null. */
		private ToolResult answer;
		/** How long the ways are that were found. */
		private int blocks;

		Look(LocalPlayer player, Elsewhere elsewhere) {
			this.player = player;
			refused = elsewhere.here().reply();
			tooFar = elsewhere.here().tooFar();
			hindrance = elsewhere.look();
			at = elsewhere.here().at().stream().map(BlockSurroundings::pos).toList();
			near = Math.max(player.blockInteractionRange(), elsewhere.here().from()) + HALF;
		}

		/** How many blocks the way is long at least. */
		int away() {
			double aside = at.stream().mapToDouble(pos -> Vec3.atCenterOf(BlockSurroundings.at(pos)).subtract(player.position()).horizontalDistance()).min().orElseThrow();
			return (int) Math.ceil(Math.max(0, aside - near));
		}

		/**
		 * What gets the player past what is in front of something within reach, without leaving the block that they stand on, or null. To what is too far away they
		 * walk, because there a mob would soon be out of reach again after a step.
		 */
		StepUpTo step() {
			Vec3 eyes = player.getEyePosition();
			if (tooFar || at.stream().noneMatch(pos -> Sight.inReach(player, eyes, BlockSurroundings.at(pos)))) return null;
			return StepUpTo.ifItHelps(player, Walking.around(player, LevelGrid.climbing(player)), nearest(eyes), () -> hindrance.get() == null);
		}

		private Vec3 nearest(Vec3 eyes) {
			return at.stream().map(pos -> Vec3.atCenterOf(BlockSurroundings.at(pos))).min(Comparator.comparing(eyes::distanceToSqr)).orElseThrow();
		}

		/**
		 * The way there, or why there is none that the player goes in this call. Measured in 59 searches on small floors: it takes at most 30 ms, with 66 places from
		 * which it does not work.
		 */
		WayAhead find(RouteSearch search) {
			inTheWay = null;
			answer = null;
			LevelGrid world = LevelGrid.climbing(player);
			Grid grid = Walking.around(player, world);
			RouteSearch.Found found = search.find(grid, WayAhead.closedDoors(player.level(), world), Walking.place(player, grid),
				new Around(at, near, place -> fits(grid, place)));
			if (found.route() == null) return new WayAhead(null, none(found.result().failure(), search));
			blocks += found.route().last();
			return approach.allows(blocks) ? new WayAhead(found.route(), null)
				: new WayAhead(null, Approach.tooFar(refused, found.route().last(), Walking.text(Goal.at(found.route().places().getLast()))));
		}

		private ToolResult none(PathFinder.Failure failure, RouteSearch search) {
			if (answer != null) return answer;
			if (tooFar && inTheWay != null) return search.withReasons(Approach.noUse(refused, inTheWay));
			return switch (failure) {
				case START_NOT_STANDABLE -> Approach.unable(refused, Walking.notStanding(player, ""));
				case NO_SHORE -> Approach.unable(refused, Walking.noShore(""));
				default -> search.withReasons(tooFar ? Approach.noWay(refused) : Approach.nowhere(refused));
			};
		}

		/**
		 * Whether to walk to that place, because the tool does what it is for there, and the player {@link PartWay#mayStop}.
		 */
		private boolean fits(Grid grid, Pos place) {
			Vec3 feet = Access.feet(grid, place);
			Vec3 eyes = feet.add(0, player.getEyeHeight(), 0);
			if (!nearest(eyes).closerThan(eyes, near) || !PartWay.mayStop(grid, place)) return false;
			Hindrance there = ENDS.stream().map(end -> Imagined.ask(player, feet.add(end), hindrance)).filter(Objects::nonNull).findFirst().orElse(null);
			if (there != null && !there.tooFar()) note(there.reply());
			return there == null;
		}

		private void note(ToolResult reply) {
			if (reply.code() != ErrorCode.CANNOT_REACH) answer = answer == null ? reply : answer;
			else if (inTheWay == null) inTheWay = reply;
		}
	}
}
