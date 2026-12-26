package wayfarer.client.building;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.BuildReport;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Hold;
import wayfarer.core.building.Need;
import wayfarer.core.building.Stop;
import wayfarer.core.building.Unfinished;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Building what the AI has designed. Like a road, it is made of small things: again and again the player places one block, walks to where they get at
 * more, or places or takes away a helper block, and then looks at the world as it is by then.
 */
final class BuildWork implements Action {
	/** Design choice: so many of the next blocks are marked on the screen. Cost: with more, one would not see what the player is about to do. */
	private static final int MARKED = 4;
	/**
	 * Design choice: how long to look for what to do next in one tick, in nanoseconds: half a tick. It goes on in the next one with the next stage or helper
	 * block. Cost: the player stands there for a moment.
	 */
	private static final long LOOK_NANOS = 25_000_000;

	/**
	 * Derived: water flows on after 5 ticks ({@code WaterFluid.getTickDelay}), and it takes a moment for the player to hear of that. Cost: what lava washes away
	 * at the very end of a call is not noticed, because lava takes up to 30.
	 */
	private static final int TICKS_TO_FLOW = 10;

	/**
	 * What was placed somewhere.
	 *
	 * @param blocks how many, which is 2 for a double slab
	 * @param from   where the player stood
	 */
	private record Built(int blocks, Pos from) {
	}

	/** A helper block that was looked at in a stage. */
	private record Looked(Stage stage, Task help) {
	}

	/**
	 * What was found out while the player stands still, because it is the same in the next tick.
	 *
	 * @param bare   the stages in which there is nothing to do
	 * @param lonely those of them in which no helper block is of use either
	 */
	private record Idle(Pos place, List<Task> tasks, Set<Stage> bare, Set<Stage> lonely) {
		Idle(Pos place, List<Task> tasks) {
			this(place, tasks, EnumSet.noneOf(Stage.class), EnumSet.noneOf(Stage.class));
		}
	}

	private final LocalPlayer player;
	private final Site site;
	private final Consumer<Unfinished> remember;
	private final WorkProgress progress = new WorkProgress();
	private final Attempts attempts = new Attempts();
	private final Helpers helpers;
	private final Stands stands;
	/** Where the player still gets to when the building is finished, or null when that is to be looked at anew. */
	private List<Pos> lasting;
	private final Views.Found views = new Views.Found();
	private final ClientInput rest = new RestInput();
	/** The small thing that the player is doing, or null while they look at the world. */
	private Action running;
	/** What to do with how it ended. */
	private Consumer<ToolResult> ended;
	/** The places that get the same block next. */
	private List<Pos> next = List.of();
	/** Why no further block is begun, or null. */
	private Stop stop;
	/** Whether nothing more can be done, so that only helper blocks are still to be taken away. */
	private boolean over;
	private Stage stage = Stage.LOWEST;
	/** The helper block that a place needs beside it, or null. */
	private Task help;
	/** Those that were looked at for that, until something is done. */
	private final Set<Looked> helpless = new HashSet<>();
	private Idle idle = new Idle(null, List.of());
	/** From which tick of the player on water has shown whether it washes away what was placed last. */
	private int settled;
	/** The places that have got a block in this call, as far as it is still there. */
	private final Map<Pos, Built> built = new HashMap<>();
	/** How many blocks the building has, and how many were still to be placed at the last look. */
	private int all;
	private int left;
	private int unsettled;
	/** To how many places the player could get before some ways were closed, as far as that was counted. */
	private int widest;
	/** The blocks that part the player from others for which they lack the blocks, as of the last look. */
	private final Set<Pos> closing = new HashSet<>();
	/** Whether the player has done something at the building already. */
	private boolean arrived;
	/** Whether that is so since they have stepped up on their last helper block. */
	private boolean useful;

	/** @param remember is told what is left whenever that is looked at, and for the last time right before the reply */
	BuildWork(LocalPlayer player, Site site, Consumer<Unfinished> remember) {
		this.player = player;
		this.site = site;
		this.remember = remember;
		helpers = new Helpers(player, site);
		stands = new Stands(player, helpers);
		count(site.needs());
	}

	@Override
	public String doing() {
		return "building at " + site.box().text();
	}

	@Override
	public Phrase title() {
		return HudText.BUILDING.of();
	}

	@Override
	public Way way() {
		return running == null ? null : running.way();
	}

	@Override
	public String howFar() {
		return all - left + "/" + all;
	}

	@Override
	public Work work() {
		Work now = running == null ? null : running.work();
		if (now == null || now.place().isEmpty()) return now;
		return new Work(now.dig(), Stream.concat(now.place().stream(), next.stream()).toList(), now.block(), now.use());
	}

	@Override
	public ClientInput input() {
		return running == null ? rest : running.input();
	}

	@Override
	public int maxTicks() {
		return WorkProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		boolean last = progress.tick();
		if (running != null) goOn();
		ToolResult reply = running == null ? next() : null;
		if (reply != null || !last) return reply;
		interrupt(Interruption.CANCELLED);
		if (stop == null) stop = Stop.TIME_UP;
		return report();
	}

	private void goOn() {
		ToolResult result = running.tick();
		if (result == null) return;
		running = null;
		ended.accept(result);
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		interrupt(why);
		return left().addTo(why.reply(doing(), ErrorCode.NOT_BUILT));
	}

	/** Ends the small thing. It can have come so far that it counts as done. */
	private void interrupt(Interruption why) {
		ToolResult result = running == null ? null : running.interrupted(why);
		if (result != null && result.ok()) ended.accept(result);
	}

	/** Begins with a small thing, so that it goes on in this tick already. */
	private void begin(Ready ready, Consumer<ToolResult> ended) {
		this.ended = ended;
		running = ready.action();
		if (running == null) ended.accept(ready.answer());
		else goOn();
	}

	/** Looks at the world and begins the next small thing, or waits; answers the reply when the work is over. */
	private ToolResult next() {
		next = List.of();
		List<Pos> places = missing();
		List<Need> needs = site.needs();
		count(needs);
		if (places.isEmpty() && helpers.isGone()) return player.tickCount < settled ? null : report();
		helpers.leave(needs);
		remember.accept(site.unfinished(needs));
		progress.hasTimeFor(helpers.ticks());
		Look look = new Look(player, site, helpers);
		if (look.grid.swims(look.place)) return ashore(look);
		unsettled = player.onGround() ? 0 : unsettled + 1;
		if (unsettled > 0 && unsettled <= WaitLimits.LANDING) return null;
		widest = Math.max(widest, look.region().ticks().size());
		if (help != null && (!places.contains(help.target()) || helpers.has(help.pos()) || !attempts.isOpen(help.pos()) || !helpers.haveSpare())) help = null;
		int higher = helpers.growth() + helpers.pillar().size();
		if (lasting == null) lasting = look.lasting();
		Views from = new Views(player, site, helpers, look.ground, look.region().ticks().keySet(), lasting, higher, views);
		Tasks tasks = new Tasks(player, site, look, from, player.blockInteractionRange() + Body.HEIGHT + higher, places, needs,
			place -> progress.isDue(place) && !helpers.has(place), attempts::isOpen, helpers.toGo(), help);
		closing.clear();
		if (stop == null) stop = progress.stop(tasks.lacksBlocks() ? Stop.NO_BLOCKS : null);
		over |= stop != null;
		if (!over && act(look, tasks, stage)) return null;
		if (helpers.hold(look.place)) {
			climb(look, tasks);
			return null;
		}
		return clearHere(look, tasks) || !over && goOn(look, tasks) || clear(look, tasks) ? null : report();
	}

	/** The places that need a block. Where one was placed that is gone again, this counts as a try that has failed. */
	private List<Pos> missing() {
		List<Pos> places = site.left();
		for (Pos place : places) {
			Built was = built.get(place);
			if (was == null || !site.isLoaded(place) || site.isBegun(place)) continue;
			built.remove(place);
			attempts.failed(place, was.from(), BuildRules.gone(site.wanted(place), site.isWet(place)));
		}
		return places;
	}

	/** Begins to swim to the shore from which the building seems soonest reached; answers the reply when the player gets to none. */
	private ToolResult ashore(Look look) {
		if (stop == null) stop = progress.stop(null);
		if (stop != null) return report();
		PathFinder.Result way = PathFinder.ashore(look.grid, look.place, place -> place.distance(new Pos(site.box().x1(), 0, site.box().z1())) * Moves.ticks(0));
		if (!way.found()) return left().addTo(Walking.noShore(""));
		walk(look.grid, look.place, way.steps());
		return null;
	}

	/** Begins with the first block that the player can place from where they are; answers whether there is one, or they have to wait for a moment. */
	private boolean act(Look look, Tasks tasks, Stage stage) {
		Reachable reachable = tasks.of(stage);
		Pos foot = helpers.foot(look.place);
		int higher = look.place.y() - foot.y();
		Iterator<Task> now = reachable.now().filter(task -> may(look, tasks, stage, task, foot, higher)).iterator();
		while (now.hasNext()) {
			Task task = now.next();
			if (!begin(look, task)) continue;
			for (next = new ArrayList<>(); next.size() < MARKED && now.hasNext();) {
				Task then = now.next();
				if (Objects.equals(then.item(), task.item())) next.add(then.pos());
			}
			return true;
		}
		if (higher > 0) return false;
		for (Task task : reachable.overEdge(look.grid, look.place).toList()) {
			if (!stands.mayOverEdge(task.pos(), look.place) || !may(look, tasks, stage, task, look.place, 0)) continue;
			if (begin(look, task)) return true;
			stands.failedOverEdge(task.pos(), look.place);
		}
		return false;
	}

	/** Whether the player may do that from there: it has not failed from there, their body is not in the way, and no way is closed too early. */
	private boolean may(Look look, Tasks tasks, Stage stage, Task task, Pos place, int higher) {
		Pos pos = task.pos();
		if (!attempts.mayTry(pos, place.up(higher))) return false;
		if (task.digs()) return true;
		if (site.places(pos).stream().anyMatch(taken -> taken.equals(place.up(higher)) || taken.equals(place.up(higher + 1)))) return false;
		boolean closes = look.closes(pos);
		// It has to be taken away again, and what it is for may be on the other side.
		if (task.target() != null) return !closes;
		if (closes && stage.compareTo(Stage.LEAVING_A_WAY_OUT) < 0) return false;
		Pos foot = helpers.foot(place);
		boolean closedIn = closes && !look.leavesWayOut(foot, pos);
		if (closedIn && !stage.closesAll()) return false;
		Others.Cut cut = tasks.others().hiddenBy(pos);
		if (closes && stage.allows(cut)) cut = Collections.max(List.of(cut, tasks.others().partedBy(pos, look.after(foot, pos), closedIn)));
		if (cut == Others.Cut.LACKING) closing.add(pos);
		return stage.allows(cut);
	}

	/** Begins with one block; answers whether that is possible from here. */
	private boolean begin(Look look, Task task) {
		Pos pos = task.pos();
		BlockPos at = BlockSurroundings.at(pos);
		if (Stream.concat(Stream.of(pos), task.builds() ? site.places(pos).stream() : Stream.of()).anyMatch(this::isIn)) return false;
		if (site.isOccupied(pos)) {
			if (!progress.postpone(pos)) attempts.giveUp(pos, BuildRules.inTheWay(name(task)));
			return false;
		}
		Ready ready = task.digs() ? NaturalDigging.ready(player, at, NaturalDigging::isNatural)
			: task.target() != null ? helpers.place(pos, task.target()) : site.placing(pos, task.item());
		if (ready.action() == null) {
			// What cannot be seen from exactly here can be from the next place, and what is not allowed only from some.
			if (ready.answer().code() != ErrorCode.CANNOT_REACH) attempts.failed(pos, look.place, ready.answer().reason());
			return false;
		}
		Pos from = look.place;
		begin(ready, result -> {
			if (!result.ok()) {
				attempts.failed(pos, from, result.reason());
				progress.failed(pos);
				return;
			}
			if (site.isWet(pos)) settled = player.tickCount + TICKS_TO_FLOW;
			if (task.builds()) built.merge(pos, new Built(1, from), (before, one) -> new Built(before.blocks() + one.blocks(), from));
			worked();
		});
		return true;
	}

	/** Whether the player's body is in that place. */
	private boolean isIn(Pos place) {
		return player.getBoundingBox().intersects(new AABB(BlockSurroundings.at(place)));
	}

	private String name(Task task) {
		return task.target() != null ? "the helper block at " + BlockSurroundings.text(BlockSurroundings.at(task.pos())) : site.wanted(task.pos());
	}

	private void worked() {
		progress.worked();
		stands.worked();
		lasting = null;
		helpless.clear();
		idle = new Idle(null, List.of());
		stage = Stage.LOWEST;
		arrived = true;
		useful = true;
	}

	/** Goes one block up on the pillar when that helps, otherwise down. */
	private void climb(Look look, Tasks tasks) {
		if (!over && stands.higherHere(look, tasks.of(stage), stage, (task, place, higher) -> may(look, tasks, stage, task, place, higher)) > 0) {
			raise(look.place);
			return;
		}
		if (!isUpright()) return;
		if (!useful) stands.wasted(look.place);
		stands.isBare(look.place, stage);
		useful = true;
		begin(helpers.lower(), result -> {
			if (result.ok()) {
				helpers.lowered();
			} else {
				progress.failed(look.place);
				helpers.fallen();
			}
		});
	}

	private void raise(Pos place) {
		useful = false;
		begin(helpers.place(place, null), result -> {
			if (result.ok()) {
				helpers.raised(place);
				return;
			}
			stands.noPillar(place);
			progress.failed(place);
		});
	}

	/** Whether the player stands, and not still bent down from placing a block, when they do not reach as far. */
	private boolean isUpright() {
		return player.getPose() == Pose.STANDING;
	}

	/** Goes to where the player can do something, stage by stage; answers whether there is anything left to do or to wait for. */
	private boolean goOn(Look look, Tasks tasks) {
		Stage before = stage;
		long start = System.nanoTime();
		if (!look.place.equals(idle.place()) || !tasks.all().equals(idle.tasks())) idle = new Idle(look.place, tasks.all());
		for (Stage then : Stage.values()) {
			if (then == Stage.LEAVING_A_WAY_OUT && clear(look, tasks)) return true;
			if (then == Stage.CUTTING_OFF && waits(tasks)) return true;
			if (!idle.bare().contains(then) && (then != before && act(look, tasks, then) || go(look, tasks, then))) {
				stage = then;
				return true;
			}
			idle.bare().add(then);
			if (!idle.lonely().contains(then) && then != Stage.LOWEST && findHelp(look, tasks, then, start)) return true;
			if (idle.lonely().add(then) && System.nanoTime() - start > LOOK_NANOS) return true;
		}
		over = true;
		return false;
	}

	/** Goes to the best place for that stage, or steps up on a helper block there; answers whether there is one. */
	private boolean go(Look look, Tasks tasks, Stage stage) {
		boolean here = PlayerMotion.of(player).isInside(look.place);
		if (here) stands.isBare(look.place, stage);
		Stands.Stand stand = stands.next(look, tasks.of(stage), stage, (task, place, higher) -> may(look, tasks, stage, task, place, higher), arrived);
		if (stand == null) return false;
		if (!stand.way().isEmpty() || !here) walk(stand.grid(), look.place, stand.way());
		else if (stand.higher() > 0) raise(look.place);
		return true;
	}

	/**
	 * Looks for a helper block that connects a place with what is there, so that it can get its block in that stage right after it; answers whether there is
	 * one, or more to look at in the next tick.
	 *
	 * @param start when the looking began in this tick
	 */
	private boolean findHelp(Look look, Tasks tasks, Stage stage, long start) {
		if (helpers.growth() == 0) return false;
		for (Task task : tasks.of(stage).touchingNothing().toList()) {
			// It would come down with the helper block.
			if (task.target() != null || site.kind(task.pos()).held) continue;
			for (Direction way : Direction.values()) {
				Pos beside = task.pos().offset(way.getStepX(), way.getStepY(), way.getStepZ());
				if (site.has(beside) || !Hold.touches(beside, site::isSolid) || !site.isFree(beside) || site.isWet(beside) || !attempts.isOpen(beside)) continue;
				Task found = Task.helping(beside, task.pos());
				if (!helpless.add(new Looked(stage, found))) continue;
				if (canHelp(look, tasks, stage, task, found)) {
					help = found;
					return true;
				}
				if (System.nanoTime() - start > LOOK_NANOS) return true;
			}
		}
		return false;
	}

	/** Whether the player can place that block from somewhere, right after it the one that it is for, and then take it away. */
	private boolean canHelp(Look look, Tasks tasks, Stage stage, Task task, Task help) {
		return !look.closes(help.pos()) && stage.allows(tasks.others().hiddenBy(task.pos()))
			&& tasks.views().isHelped(task.pos(), help.pos(), (place, higher) -> may(look, tasks, stage, task, place, higher)) && tasks.views().isRid(help.pos(), task.pos())
			&& stands.next(look, new Reachable(player, site, List.of(help)), Stage.ANY,
				(it, place, higher) -> helpers.haveMoreThan(higher) && may(look, tasks, stage, it, place, higher), true) != null;
	}

	/** Whether something is in the way that may go away. */
	private boolean waits(Tasks tasks) {
		return tasks.anyLeft(place -> attempts.isOpen(place) && !progress.isDue(place));
	}

	/** Begins to take away a helper block that is no longer needed and in reach; answers whether there is one. */
	private boolean clearHere(Look look, Tasks tasks) {
		Pos block = helpers.toClear(look.place, isNeeded(tasks));
		if (block == null) return false;
		if (!isUpright()) return true;
		begin(Breaking.ready(player, BlockSurroundings.at(block), false), result -> {
			if (result.ok()) helpers.cleared(block);
			else helpers.giveUp(block);
		});
		return true;
	}

	/** The same for one that is farther away. */
	private boolean clear(Look look, Tasks tasks) {
		List<Pos> way = helpers.wayToClear(look.grid, look.place, PlayerMotion.of(player).isInside(look.place), isNeeded(tasks));
		if (way == null) return false;
		walk(look.grid, look.place, way);
		return true;
	}

	private Predicate<Pos> isNeeded(Tasks tasks) {
		return place -> !over && tasks.isLeft(place) && attempts.isOpen(place);
	}

	private void walk(Grid grid, Pos place, List<Pos> steps) {
		Pos end = steps.isEmpty() ? place : steps.getLast();
		begin(Ready.to(Walking.along(player, grid, Goal.at(end), place, steps, true)), result -> {
			if (!result.ok()) progress.failed(place);
		});
	}

	private ToolResult report() {
		return left().told(stop, BlockSurroundings.text(player.blockPosition()), Look.isClosedIn(player, site, widest));
	}

	private void count(List<Need> needs) {
		all = BuildReport.all(needs);
		left = BuildReport.left(needs);
	}

	/** What is left now, which is remembered. */
	private BuildReport left() {
		List<Need> needs = site.needs();
		remember.accept(site.unfinished(needs));
		List<Pos> places = missing();
		Reasons reasons = new Reasons(player, site, attempts, helpers, stop, over, closing, places);
		return new BuildReport(built.values().stream().mapToInt(Built::blocks).sum(),
			places.stream().map(place -> new BlockLines.Block(place, site.wanted(place), reasons.of(place))).toList(), needs, helpers.told());
	}
}
