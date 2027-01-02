package wayfarer.client.building;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.NaturalDigging;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ChangedBlocks;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.OtherPlayers;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.BuildReport;
import wayfarer.core.building.BuildRules;
import wayfarer.core.building.Hold;
import wayfarer.core.building.Need;
import wayfarer.core.building.Nearby;
import wayfarer.core.building.Part;
import wayfarer.core.building.Places;
import wayfarer.core.building.Stop;
import wayfarer.core.building.Stretch;
import wayfarer.core.building.Turns;
import wayfarer.core.building.Unfinished;
import wayfarer.core.building.WaysIn;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
import java.util.stream.Collectors;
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
	 * Design choice: a player who only thinks looks at the world again after so many ticks, half a second, or as soon as a place of the design has changed. Cost:
	 * for as long they do not see what somebody else does beside it.
	 */
	private static final int LOOKS_AGAIN = 10;

	/**
	 * Derived: water flows on after 5 ticks ({@code WaterFluid.getTickDelay}), and it takes a moment for the player to hear of that. Cost: what lava washes away
	 * at the very end of a call is not noticed, because lava takes up to 30.
	 */
	private static final int TICKS_TO_FLOW = 10;

	/**
	 * What may be done on one stretch of the building before the player goes on to the next one: whatever is in the way of nothing, on this stretch or
	 * elsewhere.
	 */
	private static final Set<Stage> ON_A_STRETCH = EnumSet.of(Stage.LOWEST, Stage.LEAVING_A_WAY_OUT);

	/**
	 * What was placed somewhere.
	 *
	 * @param blocks how many, which is 2 for a double slab
	 * @param from   where the player stood
	 */
	private record Built(int blocks, Pos from) {
	}

	/**
	 * Helper blocks that lead to a place that has nothing beside it to place its block against.
	 *
	 * @param task for that block
	 * @param row  where they go, one after the other
	 */
	private record Help(Task task, List<Pos> row) {
	}

	/**
	 * What the player has seen of the world, for as long as they do nothing but think in one place.
	 *
	 * @param at     exactly where they stand
	 * @param tick   when they have looked
	 * @param places those that needed a block by then
	 * @param acted  the stages in which there was nothing to do right from there
	 */
	private record Seen(Vec3 at, int tick, List<Pos> places, Look look, Tasks tasks, Set<Stage> acted) {
	}

	/**
	 * How helper blocks are looked for.
	 *
	 * @param stage in which the block for which they are is placed
	 * @param here  whether only for blocks that hold on to nothing else of the building, and only from where the player gets to without a pillar
	 */
	private record Search(Stage stage, boolean here) {
	}

	/** Those that were looked at in a search. */
	private record Looked(Search search, Help help) {
	}

	/**
	 * What was found out while the player stands still, because it is the same in the next tick.
	 *
	 * @param bare   the stages in which there is nothing to do
	 * @param lonely those of them in which no helper block is of use either
	 * @param helps  the helper blocks that could be of use in each search
	 * @param rows   those for each place, which are the same in every search
	 * @param never  the places whose blocks wait for each other, as the only entry as soon as somebody has asked
	 */
	private record Idle(Pos place, List<Task> tasks, Set<Stage> bare, Set<Stage> lonely, Set<Stage> here, Map<Search, List<Help>> helps, Map<Task, List<Help>> rows, List<Set<Pos>> never) {
		Idle(Pos place, List<Task> tasks) {
			this(place, tasks, EnumSet.noneOf(Stage.class), EnumSet.noneOf(Stage.class), EnumSet.noneOf(Stage.class), new HashMap<>(), new HashMap<>(), new ArrayList<>());
		}

		Set<Pos> neverHeld(Site site, List<Pos> places) {
			if (never.isEmpty()) never.add(site.neverHeld(places));
			return never.getFirst();
		}
	}

	private final LocalPlayer player;
	private final Site site;
	/** Whether the next call will know of the helper blocks, so that the player can stay up on them until then. */
	private final boolean goesOn;
	private final Consumer<Unfinished> remember;
	private final WorkProgress progress = new WorkProgress();
	private final Attempts attempts = new Attempts();
	/** The same for helper blocks, because these can be where a block of the design goes later. */
	private final Attempts helping = new Attempts();
	/** The places for them in which something was that may go away. */
	private final Set<Pos> crowded = new HashSet<>();
	private final Helpers helpers;
	private final Stands stands;
	private final SmallThings doing = new SmallThings();
	private final Moving moving;
	/** Where the player still gets to when the building is finished, or null when that is to be looked at anew. */
	private Places lasting;
	private Turns turns;
	/** What the building means for walking when it is finished. */
	private final Map<Pos, Cell> finished;
	/** The same as it was last, from which that goes on. */
	private WaysIn whenFinished = new WaysIn();
	/** Where something has come or gone since the last look, also what is not the player's work. */
	private final ChangedBlocks changes;
	private final KnownBlocks known;
	/** The {@link Look#pillars} at the last look. */
	private Set<Pos> pillars = Set.of();
	private final Views.Found views = new Views.Found();
	private final Rooms rooms;
	/** The places that get the same block next. */
	private List<Pos> next = List.of();
	/** Why no further block is begun, or null. */
	private Stop stop;
	/** Whether nothing more can be done, so that only helper blocks are still to be taken away. */
	private boolean over;
	private Part part = Part.SHELL;
	/** Whether something was done since the first part had its turn for the last time. */
	private boolean changed;
	/** To which part each place belongs that needs a block, or null when that is to be looked at anew. */
	private Map<Pos, Part> parts;
	private Stage stage = Stage.LOWEST;
	/** The helper blocks that lead to a place, as long as they are not all there. */
	private List<Task> row = List.of();
	/** Those that were looked at for that, until something is done. */
	private final Set<Looked> helpless = new HashSet<>();
	private Idle idle = new Idle(null, List.of());
	private Seen seen;
	/** Whether the player has done something since, or knows more by now. */
	private boolean looksAgain = true;
	/** From which tick of the player on water has shown whether it washes away what was placed last. */
	private int settled;
	/** The places that have got a block in this call, as far as it is still there. */
	private final Map<Pos, Built> built = new HashMap<>();
	/** How many blocks the building has, and how many were still to be placed at the last look. */
	private int all;
	private int left;
	/** To how many places the player could get before some ways were closed, as far as that was counted. */
	private int widest;
	/** The blocks that part the player from others for which they lack the blocks, as far as that was looked at since something was done. */
	private final Set<Pos> closing = new HashSet<>();
	/** Whether the player has done something at the building already. */
	private boolean arrived;
	/** The places of the stretch on which the player works, at first the one right beside them, or null when it does not matter any more where something is done. */
	private Set<Pos> stretch;
	/** The places of all stretches on which they have worked. What is still missing there waits for something else. */
	private final Set<Pos> passed = new HashSet<>();

	/**
	 * @param before   the helper blocks that an earlier call has left at this building, each with its id
	 * @param goesOn   whether the next call will know of those that this one leaves
	 * @param remember is told what is left whenever that is looked at, and for the last time right before the reply
	 */
	BuildWork(LocalPlayer player, Site site, Map<Pos, String> before, boolean goesOn, Consumer<Unfinished> remember) {
		this.player = player;
		this.site = site;
		this.goesOn = goesOn;
		this.remember = remember;
		finished = site.finished();
		rooms = new Rooms(site);
		helpers = new Helpers(player, site);
		helpers.takeOver(before);
		stands = new Stands(player, helpers, true, true, false);
		changes = new ChangedBlocks((ClientLevel) player.level(), Look.around(player, site));
		known = new KnownBlocks((ClientLevel) player.level(), site.box(), Look.around(player, site));
		moving = new Moving(player, doing, helpers, stands, progress);
		Pos here = BlockSurroundings.pos(player.blockPosition());
		site.left().stream().min(Comparator.comparingDouble(here::distance)).ifPresent(this::begin);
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
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public String howFar() {
		return all - left + "/" + all;
	}

	@Override
	public Work work() {
		Work now = doing.running() == null ? null : doing.running().work();
		if (now == null || now.place().isEmpty()) return now;
		return new Work(now.dig(), Stream.concat(now.place().stream(), next.stream()).toList(), now.block(), now.use());
	}

	@Override
	public ClientInput input() {
		return doing.input();
	}

	@Override
	public int maxTicks() {
		return WorkProgress.MAX_TICKS;
	}

	@Override
	public boolean windsUp() {
		progress.windUp();
		return true;
	}

	@Override
	public ToolResult tick() {
		boolean last = progress.tick();
		if (doing.running() != null) looksAgain = true;
		doing.goOn();
		ToolResult reply = doing.running() == null ? next() : null;
		if (reply != null || !last) return reply;
		doing.interrupt(Interruption.CANCELLED);
		if (stop == null) stop = Stop.TIME_UP;
		return report();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		return left(unfinished()).addTo(why.reply(doing(), ErrorCode.NOT_BUILT));
	}

	/** Looks at the world and begins the next small thing, or waits; answers the reply when the work is over. */
	private ToolResult next() {
		next = List.of();
		List<Pos> places = missing();
		List<Need> needs = site.needs();
		count(needs);
		if (places.isEmpty() && helpers.isGone()) return player.tickCount < settled ? null : report();
		helpers.leave(needs);
		remember.accept(site.unfinished(needs, helpers.there()));
		if (!goesOn) progress.hasTimeFor(helpers.ticks());
		if (!looksAgain && seen.at().equals(player.position()) && player.tickCount - seen.tick() < LOOKS_AGAIN && seen.places().equals(places)) {
			return go(seen);
		}
		LevelGrid blocks = new LevelGrid(player);
		Look look = new Look(player, site, helpers, known.look(blocks, moving.throughDoors(blocks)), known::footing);
		takeIn(look);
		if (look.grid.swims(look.place)) return ashore(look);
		if (moving.comesDown()) return null;
		widest = Math.max(widest, look.wide());
		int higher = helpers.growth() + helpers.pillar().size();
		if (lasting == null) {
			Grid then = look.finished(finished);
			lasting = whenFinished.look(look.scene(), then, site.box().y2() + 1, finished.keySet(), look.outside(then));
			rooms.look(whenFinished.closed(finished.keySet()));
		}
		if (turns == null) turns = new Turns(finished, site::isSolid);
		Set<Pos> heldUp = places.stream().filter(place -> !progress.isDue(place) || !attempts.isOpen(place)).flatMap(place -> site.places(place).stream()).collect(Collectors.toSet());
		Views from = new Views(player, site, helpers, look.ground, look.finished(finished), new Nearby(look.region().ticks().keySet()), lasting,
			turns.look(look.scene(), look.region().ticks().keySet(), heldUp), higher, views);
		stands.comeLater(from::comesLater);
		if (parts == null || !parts.keySet().containsAll(places)) {
			parts = Part.of(places, place -> site.isDoor(place) && from.comesLater(place), place -> site.kind(place).furnishes && from.comesLater(place), site::isSolid);
		}
		Tasks tasks = new Tasks(player, site, look, from, rooms, player.blockInteractionRange() + Body.HEIGHT + higher, places, parts, part, needs,
			place -> progress.isDue(place) && !helpers.has(place), attempts::isOpen, helpers.toGo(), nextHelp(places));
		seen = new Seen(player.position(), player.tickCount, places, look, tasks, EnumSet.noneOf(Stage.class));
		looksAgain = false;
		return go(seen);
	}

	/** Forgets what was found out about the world by the time the building is finished, or a layer has its turn, as far as something has changed there. */
	private void takeIn(Look look) {
		Set<Pos> changed = changes.sinceLastTime();
		if (changed == null) {
			lasting = null;
			whenFinished = new WaysIn();
			turns = null;
			rooms.changed(null);
			forgetViews();
			return;
		}
		if (changed.stream().anyMatch(place -> site.state(place).isAir())) {
			forgetViews();
		} else {
			changed.forEach(views::comesBeside);
			changed.forEach(rooms::comesBeside);
		}
		// By then the pillars are gone, so that nothing changes when the player goes up or down on one.
		List<Pos> others = changed.stream().filter(place -> !pillars.contains(place) && !look.pillars().contains(place) || look.cleared().cell(place).kind() != Cell.Kind.OPEN).toList();
		pillars = look.pillars();
		if (others.isEmpty()) return;
		lasting = null;
		// What comes of the building is there anyway when it is finished.
		others.stream().filter(place -> !finished.containsKey(place)).forEach(whenFinished::changed);
		rooms.changed(others);
		if (turns != null) others.forEach(turns::changed);
	}

	/** Begins the next small thing, or thinks on; answers the reply when the work is over. */
	private ToolResult go(Seen now) {
		Look look = now.look();
		Tasks tasks = now.tasks();
		if (stop == null && !over) stop = progress.stop(tasks.lacksBlocks() ? Stop.NO_BLOCKS : null);
		// Whoever has more to do up there does not come down only because the time is up: they would need the same pillar again.
		if (stop == Stop.TIME_UP && !over && goesOn && !tasks.all().isEmpty()) return report();
		over |= stop != null;
		if (!over && act(look, tasks, stage)) return null;
		if (!over && moving.ascend(look)) return null;
		if (helpers.hold(look.place)) {
			climb(look, tasks);
			return null;
		}
		return moving.clearHere(look, isNeeded(tasks)) || !over && goOn(look, tasks) || moving.clear(look, isNeeded(tasks)) || moving.back(look) ? null : report();
	}

	/** The next one of the helper blocks that lead to a place, or null when none is to come. */
	private Task nextHelp(List<Pos> places) {
		Task next = row.stream().filter(help -> !site.isSolid(help.pos())).findFirst().orElse(null);
		// Whoever still placed it once the place has something else to hold on to would take it away again right after that.
		if (next != null && places.contains(next.target()) && !site.isHeldWithout(next.target(), helpers::has) && isOpen(next.pos()) && helpers.haveSpare()) return next;
		row = List.of();
		return null;
	}

	/** Whether a helper block may be placed there now, as far as it has been tried. */
	private boolean isOpen(Pos help) {
		return helping.isOpen(help) && progress.isDue(help);
	}

	/** Whether one goes there now to connect the place {@code target}, if the design leaves room for it there. */
	private boolean takesHelper(Pos help, Pos target) {
		if (!isOpen(help) || helpers.isLost(help)) return false;
		if (!site.isOccupied(help)) return true;
		leaveForLater(Task.helping(help, target));
		return false;
	}

	/** The places that need a block. Where one was placed that is gone again, this counts as a try that has failed. */
	private List<Pos> missing() {
		List<Pos> places = site.left();
		for (Pos place : places) {
			Built was = built.get(place);
			if (was == null || !site.isLoaded(place) || site.isBegun(place) || site.isUnset(place)) continue;
			built.remove(place);
			forgetViews();
			attempts.failed(place, was.from(), BuildRules.gone(site.wanted(place), site.isWet(place)));
		}
		return places;
	}

	/** Something has gone that may have been in the way. */
	private void forgetViews() {
		views.forget();
		rooms.forget();
	}

	/** Begins to swim to the shore from which the building seems soonest reached; answers the reply when the player gets to none. */
	private ToolResult ashore(Look look) {
		if (stop == null) stop = progress.stop(null);
		if (stop != null) return report();
		return moving.ashore(look, new Pos(site.box().x1(), 0, site.box().z1())) ? null : left(unfinished()).addTo(Walking.noShore(""));
	}

	/** Begins with the first block that the player can place from where they are; answers whether there is one, or they have to wait for a moment. */
	private boolean act(Look look, Tasks tasks, Stage stage) {
		if (!seen.acted().add(stage)) return false;
		Reachable reachable = tasks.of(stage);
		Pos foot = helpers.foot(look.place);
		int higher = look.place.y() - foot.y();
		Iterator<Task> now = reachable.now().filter(task -> isTurn(tasks, task) && may(look, tasks, stage, task, foot, higher)).iterator();
		while (now.hasNext()) {
			Task task = now.next();
			if (!begin(look, task)) continue;
			for (next = new ArrayList<>(); next.size() < MARKED && now.hasNext();) {
				Task then = now.next();
				if (Objects.equals(then.item(), task.item())) next.add(then.pos());
			}
			return true;
		}
		if (PlayerMotion.of(player).isInside(look.place)) {
			stands.inVain(look, reachable, (task, place, up) -> !site.isOccupied(task.pos()) && isTurn(tasks, task) && may(look, tasks, stage, task, place, up), foot, higher);
		}
		if (higher > 0) return false;
		for (Task task : reachable.overEdge(look.grid, look.place, it -> stands.mayOverEdge(it.pos(), look.place) && isTurn(tasks, it) && may(look, tasks, stage, it, look.place, 0)).toList()) {
			if (!PlayerMotion.of(player).isInside(look.place)) {
				// From aside, a block that turns with the player can come out another way, and they lean into what is beside the edge.
				moving.walk(look.grid, look.place, List.of());
				return true;
			}
			if (begin(look, task)) return true;
			if (!site.isOccupied(task.pos())) stands.failedOverEdge(task.pos(), look.place);
		}
		return false;
	}

	/** Begins to work on the stretch of the building that is around that place. */
	private void begin(Pos place) {
		stretch = Stretch.around(place, site::isWanted);
	}

	/** Whether a block can come as long as the player works on a stretch. What else is in reach from there comes along, but for what is missing further down elsewhere. */
	private boolean isTurn(Tasks tasks, Task task) {
		return stretch == null || tasks.isLowest(task);
	}

	/** What is to be done in that stage: of the stretch on which the player works, or of all of the building. */
	private Reachable turn(Tasks tasks, Stage stage) {
		return stretch == null ? tasks.of(stage) : tasks.on(stretch);
	}

	/** Whether the player may do that from there: it has not failed from there, their body is not in the way, and no way is closed too early. */
	private boolean may(Look look, Tasks tasks, Stage stage, Task task, Pos place, int higher) {
		Pos pos = task.pos();
		if (!attempts(task).mayTry(pos, place.up(higher))) return false;
		if (task.isOnBlock()) return true;
		if (site.places(pos).stream().anyMatch(taken -> taken.equals(place.up(higher)) || taken.equals(place.up(higher + 1)))) return false;
		if (look.cutsPillar(place, pos)) return false;
		boolean closes = look.closes(pos);
		// It has to be taken away again, and what it is for may be on the other side.
		if (task.target() != null) return !closes;
		if (closes && stage.compareTo(Stage.LEAVING_A_WAY_OUT) < 0 && look.closesForGood(pos)) return false;
		Pos foot = helpers.foot(place);
		boolean closedIn = closes && !look.leavesWayOut(foot, pos);
		if (closedIn && !stage.closesIn()) return false;
		Others.Cut cut = tasks.others().hiddenBy(pos);
		// Whatever way it closes, everything that is still to come has to be in reach by then.
		if (closes && stage.allows(cut)) cut = Collections.max(List.of(cut, tasks.others().partedBy(pos, look.after(foot, pos), closedIn)));
		if (cut == Others.Cut.LACKING) closing.add(pos);
		return stage.allows(cut);
	}

	/** Begins with one block; answers whether that is possible from here. */
	private boolean begin(Look look, Task task) {
		looksAgain = true;
		Pos pos = task.pos();
		BlockPos at = BlockSurroundings.at(pos);
		if (task.isOnBlock() && !moving.isUpright()) return true;
		if (!task.sets() && Stream.concat(Stream.of(pos), task.builds() ? site.places(pos).stream() : Stream.of()).anyMatch(this::isIn)) return false;
		if (!task.sets() && site.isOccupied(pos)) {
			moving.isHeldUp();
			leaveForLater(task);
			return false;
		}
		Ready ready = task.digs() ? NaturalDigging.ready(player, at, NaturalDigging::isNatural)
			: task.sets() ? site.setting(pos) : task.target() != null ? helpers.place(pos, task.target()) : site.placing(pos, task.item());
		if (ready.action() == null) {
			// What cannot be seen from exactly here can be from the next place, and what is not allowed only from some.
			if (ready.answer().code() != ErrorCode.CANNOT_REACH) attempts(task).failed(pos, look.place, ready.answer().reason());
			return false;
		}
		Pos from = look.place;
		doing.begin(ready, result -> {
			if (!result.ok()) {
				attempts(task).failed(pos, from, result.reason());
				progress.failed(pos);
				return;
			}
			if (site.isWet(pos)) settled = player.tickCount + TICKS_TO_FLOW;
			// A helper block that is just what goes there stays.
			boolean stays = task.builds() || task.target() != null && site.isDone(pos);
			if (stays) built.merge(pos, new Built(1, from), (before, one) -> new Built(before.blocks() + one.blocks(), from));
			if (task.sets()) built.putIfAbsent(pos, new Built(1, from));
			if (task.isOnBlock()) forgetViews();
			worked(pos, stays || task.isOnBlock());
		});
		return true;
	}

	/** Comes back to it when what is in its place may have gone, but not for ever. */
	private void leaveForLater(Task task) {
		if (!progress.postpone(task.pos())) attempts(task).giveUp(task.pos(), BuildRules.inTheWay(OtherPlayers.at(player, BlockSurroundings.at(task.pos())), name(task)));
		if (task.target() != null) crowded.add(task.pos());
	}

	private Attempts attempts(Task task) {
		return task.target() == null ? attempts : helping;
	}

	/** Whether the player's body is in that place, or would be when they stand up: with a block there they could not walk on. */
	private boolean isIn(Pos place) {
		return BlockSurroundings.standing(player).intersects(new AABB(BlockSurroundings.at(place)));
	}

	private String name(Task task) {
		return task.target() != null ? "the helper block at " + BlockSurroundings.text(BlockSurroundings.at(task.pos())) : site.wanted(task.pos());
	}

	/** @param isOfTheWork whether that is a block of the work, rather than a helper block */
	private void worked(Pos block, boolean isOfTheWork) {
		moving.worked(isOfTheWork ? block : null);
		if (stretch == null && isOfTheWork) begin(block);
		parts = null;
		changed = true;
		helpless.clear();
		closing.clear();
		idle = new Idle(null, List.of());
		stage = Stage.LOWEST;
		arrived = true;
	}

	/** Goes on from the pillar, otherwise one block down on it. */
	private void climb(Look look, Tasks tasks) {
		if (!over && !moving.goesDown(look) && staysUp(look, tasks)) return;
		// From the ground they may get at none of those up there any more.
		if (!moving.clearHere(look, isNeeded(tasks)) && !moving.clear(look, isNeeded(tasks))) moving.lower(look, stage);
	}

	/**
	 * Goes one block up on the pillar when that helps, or over to the building; answers whether it does, or the player still looks for that. Before they come
	 * down, they do all that there is to do on the stretch from up there, unless something else on it comes first.
	 */
	private boolean staysUp(Look look, Tasks tasks) {
		long start = System.nanoTime();
		List<List<Stage>> all = stretch != null ? Stream.concat(Stream.of(stage), ON_A_STRETCH.stream().filter(then -> then.compareTo(stage) > 0)).map(List::of).toList()
			: List.of(stage == Stage.LOWEST && !tasks.isSame(Stage.ANY) ? List.of(stage, Stage.ANY) : List.of(stage));
		for (List<Stage> together : all) {
			for (Stage then : together) {
				if (then != stage && act(look, tasks, then)) return true;
				if (moving.over(look, turn(tasks, then), then, (task, place, blocks) -> may(look, tasks, then, task, place, blocks))) {
					stage = then;
					return true;
				}
			}
			for (Stage then : together) {
				Stands.May may = (task, place, blocks) -> may(look, tasks, then, task, place, blocks);
				if (moving.higher(look, turn(tasks, then), then, may)) {
					stage = then;
					return true;
				}
				Boolean elsewhere = moving.elsewhere(look, turn(tasks, then), then, may);
				if (elsewhere == null) return true;
				if (elsewhere) return false;
			}
			if (stretch != null && findHelp(look, tasks, new Search(together.getLast(), false), start)) return true;
		}
		return false;
	}

	/**
	 * Goes to where the player can do something, stage by stage; answers whether there is anything left to do or to wait for. Whoever has begun a stretch of
	 * the building finishes it first, but for what is in the way of others, and then goes on with the nearest one on which they have not worked yet.
	 */
	private boolean goOn(Look look, Tasks tasks) {
		helpers.tried();
		if (!look.place.equals(idle.place()) || !tasks.all().equals(idle.tasks())) idle = new Idle(look.place, tasks.all());
		if (goOn(look, tasks, stretch == null ? EnumSet.allOf(Stage.class) : ON_A_STRETCH)) return true;
		if (stretch != null) {
			passed.addAll(stretch);
			stretch = null;
			tasks.all().stream().filter(tasks::isLowest).map(Task::pos).filter(pos -> !passed.contains(pos)).min(Comparator.comparingDouble(look.place::distance)).ifPresent(this::begin);
			idle = new Idle(look.place, tasks.all());
			seen.acted().clear();
			return true;
		}
		return goOnAgain(look, tasks);
	}

	/** Does so in these stages. */
	private boolean goOn(Look look, Tasks tasks, Set<Stage> stages) {
		long start = System.nanoTime();
		// Whoever is somewhere does all that there is to do right there before they go on.
		List<Stage> here = Stream.of(Stage.LOWEST, Stage.ANY, Stage.LEAVING_A_WAY_OUT).filter(then -> arrived && stages.contains(then) && !tasks.isSame(then)
			&& (then != Stage.LEAVING_A_WAY_OUT || helpers.toGo().isEmpty())).toList();
		// With too few blocks they go for the lowest layer first.
		for (List<Stage> together : tasks.isSame(Stage.ANY) ? List.of(here) : here.stream().map(List::of).toList()) {
			for (Stage then : together) {
				if (!act(look, tasks, then)) continue;
				stage = then;
				return true;
			}
			for (Stage then : together) {
				if (idle.here().contains(then)) continue;
				if (moving.goHere(look, turn(tasks, then), then, (task, place, higher) -> may(look, tasks, then, task, place, higher))) {
					stage = then;
					return true;
				}
				idle.here().add(then);
			}
		}
		// That is so of what needs helper blocks whatever else comes, too, such as the upper rows of a roof, which touch one another only at their edges. A row
		// that has begun goes on first, wherever that is.
		if (arrived && row.isEmpty() && findHelp(look, tasks, new Search(Stage.ANY, true), start)) return true;
		for (Stage then : stages) {
			if (tasks.isSame(then)) continue;
			if (then == Stage.LEAVING_A_WAY_OUT && moving.clear(look, isNeeded(tasks))) return true;
			if (then == Stage.CUTTING_OFF && waits(tasks)) return true;
			Stands.May may = (task, place, higher) -> may(look, tasks, then, task, place, higher);
			if (!idle.bare().contains(then) && (act(look, tasks, then)
					|| moving.go(look, turn(tasks, then), then, may, arrived, helpers.growth(), isNeeded(tasks), _ -> false))) {
				stage = then;
				return true;
			}
			idle.bare().add(then);
			if (!idle.lonely().contains(then) && (then != Stage.LOWEST || tasks.isSame(Stage.ANY)) && findHelp(look, tasks, new Search(then, false), start)) return true;
			if (idle.lonely().add(then) && System.nanoTime() - start > LOOK_NANOS) return true;
		}
		return false;
	}

	/** Goes on with the next part of the building, or with what has become possible meanwhile; answers whether there is something like that. */
	private boolean goOnAgain(Look look, Tasks tasks) {
		idle = new Idle(null, List.of());
		stage = Stage.LOWEST;
		looksAgain = true;
		if (part.next() != null) {
			part = part.next();
			return true;
		}
		if (helpers.areComing()) return true;
		if (changed || !crowded.isEmpty() || helpers.haveMore()) {
			// What could not be done before can be possible with all that has come since, or when a mob has gone.
			changed = false;
			crowded.clear();
			moving.forget();
			return again();
		}
		// From the foot of the pillar they get farther down than they get up again, such as out of a gap in a wall, and to what is there.
		if (!tasks.all().isEmpty() && !helpers.left().isEmpty() && (moving.clear(look, isNeeded(tasks)) || moving.back(look))) return again();
		// Around a large building, or on the roof beside a tower, there can be another way up. To look for it takes too long to do so each time.
		if (!tasks.all().isEmpty() && helpers.left().isEmpty() && moving.lookFarther(look, tasks.of(Stage.ANY))) return again();
		// The last resort, because it takes a high pillar for a few blocks: what one gets at neither from the building nor from a small pillar.
		if (!tasks.all().isEmpty() && helpers.goHigher(look.region().ticks().keySet())) return again();
		over = true;
		return false;
	}

	/** Goes through all of it once more, because more is possible than the last time, also with helper blocks. */
	private boolean again() {
		helpless.clear();
		forgetViews();
		part = Part.SHELL;
		return true;
	}

	/**
	 * Looks for helper blocks that connect a place with what is there, so that it can get its block right after them; answers whether there are some, or more
	 * to look at in the next tick.
	 *
	 * @param start when the looking began in this tick
	 */
	private boolean findHelp(Look look, Tasks tasks, Search search, long start) {
		if (!helpers.haveSpare()) return false;
		for (Help help : idle.helps().computeIfAbsent(search, _ -> helps(tasks, search))) {
			if (!helpless.add(new Looked(search, help))) continue;
			if (canHelp(look, tasks, search, help)) {
				row = help.row().stream().map(block -> Task.helping(block, help.task().pos())).toList();
				looksAgain = true;
				return true;
			}
			if (System.nanoTime() - start > LOOK_NANOS) return true;
		}
		return false;
	}

	/** The shortest row of helper blocks to each side of each place that has nothing beside it to place its block against, the shortest of all first. */
	private List<Help> helps(Tasks tasks, Search search) {
		Set<Pos> held = search.here() ? Hold.begins(seen.places(), site::isSolid).keySet() : Set.of();
		int most = Math.min(BuildRules.MAX_ROW, helpers.spare());
		Map<Pos, Boolean> free = new HashMap<>();
		Map<Pos, Boolean> holds = new HashMap<>();
		Predicate<Pos> isHeld = place -> holds.computeIfAbsent(place, at -> Hold.touches(at, site::isSolid));
		// What something else holds would come down with the helper block.
		return turn(tasks, search.stage()).touchingNothing().filter(task -> task.target() == null && !site.kind(task.pos()).held && !held.contains(task.pos()))
			.flatMap(task -> idle.rows().computeIfAbsent(task, _ -> Hold.around(task.pos()).stream().filter(beside -> site.canCome(task.pos(), beside))
				.map(beside -> new Help(task, Hold.row(task.pos(), beside, at -> free.computeIfAbsent(at, _ -> site.takesHelper(at) && takesHelper(at, task.pos())) || isInRing(at, task.pos()), isHeld, most)))
				.filter(help -> !help.row().isEmpty()).toList()).stream())
			.sorted(Comparator.comparingInt(help -> help.row().size())).toList();
	}

	/** Whether one goes there because {@code target} never gets anything to be placed against otherwise. */
	private boolean isInRing(Pos help, Pos target) {
		return site.takesHelperInRing(help) && idle.neverHeld(site, seen.places()).contains(target) && takesHelper(help, target);
	}

	/** Whether the player can place these from somewhere, one after the other, right after them the block that they are for, and then take them away. */
	private boolean canHelp(Look look, Tasks tasks, Search search, Help help) {
		Stage stage = search.stage();
		Pos place = help.task().pos();
		List<Pos> row = help.row();
		// All of these are still there when the player is up for the last one.
		int left = helpers.own() - row.size();
		Views views = tasks.alsoUp(Math.min(helpers.wayUp(), left));
		if (row.stream().anyMatch(look::closes) || !stage.allows(tasks.others().hiddenBy(place))
				|| !views.isHelped(place, row, (feet, higher) -> may(look, tasks, stage, help.task(), feet, higher))) return false;
		for (int i = 0; i < row.size(); i++) {
			List<Pos> before = row.subList(0, i);
			// They go in the other order.
			if (i > 0 && !views.takesHelper(row.get(i), before) || !views.isRid(row.get(i), place, before)) return false;
		}
		Reachable first = new Reachable(player, site, List.of(Task.helping(row.getFirst(), place)));
		Stands.May may = (it, feet, higher) -> helpers.haveMoreThan(higher + row.size() - 1) && may(look, tasks, stage, it, feet, higher);
		if (!search.here()) return stands.next(look, first, Stage.ANY, may, true) != null;
		StandSearch here = stands.here(look, first, Stage.ANY, may);
		here.goOn(() -> true);
		return here.stand() != null;
	}

	/** Whether something is in the way that may go away. */
	private boolean waits(Tasks tasks) {
		return tasks.anyLeft(place -> attempts.isOpen(place) && !progress.isDue(place)) || crowded.stream().anyMatch(place -> helping.isOpen(place) && !progress.isDue(place));
	}

	/**
	 * Whether the helper block beside a place is still needed there: only as long as the place has nothing else to hold on to. Later, what comes around it
	 * would shut it in.
	 */
	private Predicate<Pos> isNeeded(Tasks tasks) {
		return place -> !over && tasks.isLeft(place) && attempts.isOpen(place) && !site.isHeldWithout(place, helpers::has);
	}

	private ToolResult report() {
		return left(unfinished().ended(stop)).told(stop, BlockSurroundings.text(player.blockPosition()), isClosedIn());
	}

	/** Whether no way leads out. Over a pillar that is still there the player gets down. */
	private boolean isClosedIn() {
		return helpers.left().isEmpty() && helpers.pillar().isEmpty() && Look.isClosedIn(player, site, widest);
	}

	private void count(List<Need> needs) {
		all = BuildReport.all(needs);
		left = BuildReport.left(needs);
	}

	private Unfinished unfinished() {
		return site.unfinished(site.needs(), helpers.there());
	}

	/** What is left now, which is remembered. */
	private BuildReport left(Unfinished now) {
		List<Need> needs = site.needs();
		remember.accept(now);
		List<Pos> places = missing();
		Reasons reasons = new Reasons(player, site, moving.throughDoors(new LevelGrid(player)), attempts, helpers, stop, over, closing, places);
		return new BuildReport(built.values().stream().mapToInt(Built::blocks).sum(),
			places.stream().map(place -> new BlockLines.Block(place, site.wanted(place), reasons.of(place))).toList(), needs, helpers.told(), moving.leftOpen());
	}
}
