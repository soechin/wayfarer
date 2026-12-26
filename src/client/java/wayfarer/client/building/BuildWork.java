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
import wayfarer.client.placing.Placing;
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
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.placing.WantedBlock;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Building what the AI has designed. Like a road, it is made of small things: again and again the player places one block, walks to where they get at
 * more, or places or takes away a helper block, and then looks at the world as it is by then.
 */
final class BuildWork implements Action {
	/** Design choice: so many of the next blocks are marked on the screen. Cost: with more, one would not see what the player is about to do. */
	private static final int MARKED = 4;

	private final LocalPlayer player;
	private final Site site;
	private final Consumer<Unfinished> remember;
	private final WorkProgress progress = new WorkProgress();
	private final Attempts attempts = new Attempts();
	private final Helpers helpers;
	private final Stands stands;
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
	private final Set<Task> helpless = new HashSet<>();
	private int built;
	/** How many blocks were still to be placed at the last look. */
	private int left;
	private int unsettled;
	/** To how many places the player could get before some ways were closed, as far as that was counted. */
	private int widest;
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
		left = site.left().size();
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
		return site.all() - left + "/" + site.all();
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
		List<Pos> now = site.left();
		return report(now, remember(now)).addTo(why.reply(doing(), ErrorCode.NOT_BUILT));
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
		List<Pos> places = site.left();
		left = places.size();
		if (left == 0 && helpers.isGone()) return report();
		List<Need> needs = site.needs(places);
		helpers.leave(needs);
		remember.accept(site.unfinished(needs));
		progress.hasTimeFor(helpers.ticks());
		Look look = new Look(player, site, helpers);
		if (look.grid.swims(look.place)) return ashore(look);
		unsettled = player.onGround() ? 0 : unsettled + 1;
		if (unsettled > 0 && unsettled <= WaitLimits.LANDING) return null;
		widest = Math.max(widest, look.region().ticks().size());
		if (help != null && (!places.contains(help.target()) || helpers.has(help.pos()) || !attempts.isOpen(help.pos()) || !helpers.haveSpare())) help = null;
		Tasks tasks = new Tasks(player, site, places, needs, place -> progress.isDue(place) && !helpers.has(place), attempts::isOpen, help);
		if (stop == null) stop = progress.stop(tasks.lacksBlocks() ? Stop.NO_BLOCKS : null);
		over |= stop != null;
		if (!over && act(look, tasks, stage)) return null;
		if (helpers.hold(look.place)) {
			climb(look, tasks);
			return null;
		}
		return clearHere(look, tasks) || !over && goOn(look, tasks) || clear(look, tasks) ? null : report();
	}

	/** Begins to swim to the shore from which the building seems soonest reached; answers the reply when the player gets to none. */
	private ToolResult ashore(Look look) {
		if (stop == null) stop = progress.stop(null);
		if (stop != null) return report();
		PathFinder.Result way = PathFinder.ashore(look.grid, look.place, place -> place.distance(new Pos(site.box().x1(), 0, site.box().z1())) * Moves.ticks(0));
		List<Pos> now = site.left();
		if (!way.found()) return report(now, remember(now)).addTo(Walking.noShore(""));
		walk(look.grid, look.place, way.steps());
		return null;
	}

	/** Begins with the first block that the player can place from where they are; answers whether there is one, or they have to wait for a moment. */
	private boolean act(Look look, Tasks tasks, Stage stage) {
		Reachable reachable = tasks.of(stage);
		Pos foot = helpers.foot(look.place);
		int higher = look.place.y() - foot.y();
		Iterator<Task> now = reachable.now().filter(task -> may(look, stage, task, foot, higher)).iterator();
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
			if (!stands.mayOverEdge(task.pos(), look.place) || !may(look, stage, task, look.place, 0)) continue;
			if (begin(look, task)) return true;
			stands.failedOverEdge(task.pos(), look.place);
		}
		return false;
	}

	/** Whether the player may do that from there: it has not failed from there, their body is not in the way, and no way is closed too early. */
	private boolean may(Look look, Stage stage, Task task, Pos place, int higher) {
		if (!attempts.mayTry(task.pos(), place.up(higher))) return false;
		if (task.digs() || task.target() != null || stage.closesAll()) return true;
		return !look.closes(task.pos()) || stage == Stage.LEAVING_A_WAY_OUT && look.leavesWayOut(helpers.foot(place), task.pos());
	}

	/** Begins with one block; answers whether that is possible from here. */
	private boolean begin(Look look, Task task) {
		Pos pos = task.pos();
		BlockPos at = BlockSurroundings.at(pos);
		if (player.getBoundingBox().intersects(new AABB(at))) return false;
		if (site.isOccupied(pos)) {
			if (!progress.postpone(pos)) attempts.giveUp(pos, BuildRules.inTheWay(name(task)));
			return false;
		}
		Ready ready = task.digs() ? NaturalDigging.ready(player, at, NaturalDigging::isNatural)
			: task.target() != null ? helpers.place(pos, task.target()) : Placing.ready(player, at, new WantedBlock(task.item(), Map.of()));
		if (ready.action() == null) {
			// What cannot be seen from exactly here can be from the next place, and what is not allowed only from some.
			if (ready.answer().code() != ErrorCode.CANNOT_REACH) attempts.failed(pos, look.place, ready.answer().reason());
			return false;
		}
		begin(ready, result -> {
			if (!result.ok()) {
				attempts.failed(pos, look.place, result.reason());
				progress.failed(pos);
				return;
			}
			if (!task.digs() && task.target() == null) built++;
			worked();
		});
		return true;
	}

	private String name(Task task) {
		return task.target() != null ? "the helper block at " + BlockSurroundings.text(BlockSurroundings.at(task.pos())) : site.wanted(task.pos());
	}

	private void worked() {
		progress.worked();
		stands.worked();
		helpless.clear();
		stage = Stage.LOWEST;
		arrived = true;
		useful = true;
	}

	/** Goes one block up on the pillar when that helps, otherwise down. */
	private void climb(Look look, Tasks tasks) {
		if (!over && stands.higherHere(look, tasks.of(stage), stage, (task, place, higher) -> may(look, stage, task, place, higher)) > 0) {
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
		for (Stage then : Stage.values()) {
			if (then == Stage.LEAVING_A_WAY_OUT && (clear(look, tasks) || findHelp(look, tasks) || waits(tasks))) return true;
			if (then != before && act(look, tasks, then) || go(look, tasks, then)) {
				stage = then;
				return true;
			}
		}
		over = true;
		return false;
	}

	/** Goes to the best place for that stage, or steps up on a helper block there; answers whether there is one. */
	private boolean go(Look look, Tasks tasks, Stage stage) {
		boolean here = PlayerMotion.of(player).isInside(look.place);
		if (here) stands.isBare(look.place, stage);
		Stands.Stand stand = stands.next(look, tasks.of(stage), stage, (task, place, higher) -> may(look, stage, task, place, higher), arrived);
		if (stand == null) return false;
		if (!stand.way().isEmpty() || !here) walk(stand.grid(), look.place, stand.way());
		else if (stand.higher() > 0) raise(look.place);
		return true;
	}

	/**
	 * Looks for a helper block that connects a place with what is there; answers whether there is one, or more to look at in the next tick. Measured on a
	 * floor of 25 x 25 blocks with a house on it: to find out that the player cannot place one from anywhere takes up to 50 ms, which is a tick, so that is
	 * done for one at a time.
	 */
	private boolean findHelp(Look look, Tasks tasks) {
		if (helpers.growth() == 0) return false;
		for (Task task : tasks.of(Stage.ANY).touchingNothing().toList()) {
			for (Direction way : Direction.values()) {
				Pos beside = task.pos().offset(way.getStepX(), way.getStepY(), way.getStepZ());
				Task found = Task.helping(beside, task.pos());
				if (!helpless.add(found) || !canHelp(look, found)) continue;
				Reachable reachable = new Reachable(player, List.of(found), site::isSolid);
				if (stands.next(look, reachable, Stage.ANY, (it, place, higher) -> helpers.haveMoreThan(higher) && may(look, Stage.ANY, it, place, higher), true) != null) help = found;
				return true;
			}
		}
		return false;
	}

	/** Whether that block could be placed, and the one that it is for after it, as far as that can be told quickly. */
	private boolean canHelp(Look look, Task help) {
		Pos pos = help.pos();
		return !site.has(pos) && site.isFree(pos) && !site.isWet(pos) && attempts.isOpen(pos) && Hold.touches(pos, site::isSolid) && stands.wouldHelp(look, help.target(), pos);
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
		List<Pos> now = site.left();
		BuildReport report = report(now, remember(now));
		return report.told(stop, BlockSurroundings.text(player.blockPosition()), Look.isClosedIn(player, site, widest));
	}

	/** Tells what is left; answers what it takes. */
	private List<Need> remember(List<Pos> left) {
		List<Need> needs = site.needs(left);
		remember.accept(site.unfinished(needs));
		return needs;
	}

	private BuildReport report(List<Pos> left, List<Need> needs) {
		Function<Pos, String> carried = site.carried();
		Set<Pos> floating = Hold.floating(left, site::isSolid);
		return new BuildReport(site.all(), built, left.stream().map(place -> new BlockLines.Block(place, site.wanted(place), why(place, carried, floating))).toList(),
			needs, helpers.told());
	}

	/** What keeps the block out, or null when it was not its turn yet, or there is none of it. */
	private String why(Pos place, Function<Pos, String> carried, Set<Pos> floating) {
		if (!site.isLoaded(place) || helpers.has(place)) return null;
		if (site.space(place) == Site.Space.TAKEN) return BuildRules.taken(site.there(place));
		// What went wrong with it is why the call has stopped, too.
		if (!attempts.isOpen(place) || stop == Stop.STUCK) return attempts.why(place);
		if (stop != null || carried.apply(place) == null) return null;
		if (site.falls(place)) return BuildRules.falls(site.wanted(place));
		if (attempts.why(place) != null) return attempts.why(place);
		return floating.contains(place) ? BuildRules.touchesNothing(helpers.most() > 0) : BuildRules.outOfReach(helpers.most());
	}
}
