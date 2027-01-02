package wayfarer.client.building;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.road.Gathering;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Obstacle;
import wayfarer.client.world.Sight;
import wayfarer.client.world.Tools;
import wayfarer.core.building.BlockLines;
import wayfarer.core.building.Columns;
import wayfarer.core.building.DigOrder;
import wayfarer.core.building.DugItems;
import wayfarer.core.building.LevelRules;
import wayfarer.core.building.PillarHeights;
import wayfarer.core.building.Stop;
import wayfarer.core.building.Stretch;
import wayfarer.core.building.WorkProgress;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.LastSeen;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.observe.Box;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Work that takes many blocks away from the top down and picks up what they drop. Like building, it is made of small things: again and again the player digs
 * or places one block, walks to where they get at more, steps up on a helper block or picks something up, and then looks at the world as it is by then. What
 * is to be done, and what keeps a block there, is up to each kind of it. Client thread only.
 */
abstract class DigWork implements Action {
	/** Design choice: so many of the next blocks are marked on the screen. Cost: with more, one would not see what the player is about to do. */
	private static final int MARKED = 4;
	/**
	 * How many ticks to wait at most until something comes off that hung on a block that is gone, such as an item frame. Vanilla: the server looks every 100
	 * ticks ({@code BlockAttachedEntity.CHECK_INTERVAL}). Design choice: one second more for a server that is far away.
	 */
	private static final int COMES_OFF = 100 + WaitLimits.SECOND;

	final LocalPlayer player;
	private final Plot plot;
	private final ErrorCode error;
	final WorkProgress progress = new WorkProgress();
	final Attempts attempts = new Attempts();
	final Helpers helpers;
	private final Stands stands;
	final SmallThings doing = new SmallThings();
	final Moving moving;
	final Gathering gathering;
	private final Set<Integer> lying;
	private final LeftHelpers standing;
	/** The helper blocks of an earlier call that this one has taken over, each with its id. */
	final Map<Pos, String> before;
	private final Access access;
	/** The blocks that are dug next. */
	private List<Pos> next = List.of();
	/** Why no further block is begun, or null. */
	Stop stop;
	/** Whether nothing more can be done, so that only what is there for the work is still to be taken away, and what lies around to be picked up. */
	private boolean over;
	/** What the player got at from nowhere, until something else is done. */
	private final Map<Pos, Task> outOfReach = new LinkedHashMap<>();
	/** How high a pillar has to be for these, or null as long as that does not matter. */
	private PillarHeights heights;
	/** What the player gets away over, so that it stays. */
	final Set<Pos> steps = new HashSet<>();
	/** What is still to be dug, as it was at the last look. */
	Columns columns = new Columns(List.of());
	/** Where the player has dug blocks out from below others that are to go, too. */
	private final Set<Pos> gaps = new HashSet<>();
	/** What is in the air above these, as it was at the last look. */
	private Set<Pos> inTheAir = Set.of();
	/** What is no block, stands or hangs around the work and does not go away by itself, such as a painting. */
	private List<Entity> things = List.of();
	/** Which of these is in front of a block, as far as the player has looked since something else was done. */
	private final Map<Pos, Entity> behind = new HashMap<>();
	/** From where the player has seen that only once they were there. */
	private Attempts hidden = new Attempts();
	/** For how many ticks something has hung there that comes off, since the last block was dug or placed. */
	private int hanging;
	/** Whether the player picks up all that lies there now, because some of it would vanish soon. */
	private boolean saving;
	/** From which height on they do so before they go on with something else, also with what is still falling; null when they go on at once. */
	private Integer gathersFrom;
	/** From which height on they have done so since {@link #partIsDone}, or until then need not. */
	private int gathered = Integer.MIN_VALUE;
	/** From which height on they do so at least before they go on from there. */
	private int leaves;
	/** What they have seen of the world since the work began. */
	private final LastSeen seen = new LastSeen();
	/** The numbers of the items to which there was no way when they were to be saved. They are tried once more at the end. */
	private final Set<Integer> farOff = new HashSet<>();
	/** Whether something was done since that was looked at. */
	private boolean changed;
	private boolean arrived;
	/** How many blocks were still to be done at the last look. */
	int left;

	/**
	 * @param error      what it is when something ends the work at once
	 * @param lying      the numbers of the items that an earlier call has left there, see {@link Gathering#leaveOthers}; at the end it is those that this one leaves
	 * @param standing   the same for helper blocks
	 * @param clearsDown as for {@link Stands}
	 */
	DigWork(LocalPlayer player, Plot plot, ErrorCode error, Set<Integer> lying, LeftHelpers standing, boolean clearsDown) {
		this.player = player;
		this.plot = plot;
		this.error = error;
		helpers = new Helpers(player, plot);
		stands = new Stands(player, helpers, false, false, clearsDown);
		moving = new Moving(player, doing, helpers, stands, progress);
		Box box = plot.box();
		// The player also breaks the helper blocks on which they stand beside the work. Measured with 96 walls 11 high: that is far enough for what drops from
		// high up as well, of which one block in 2400 comes to lie farther from the wall than the items of a block do otherwise, up to 4.2 blocks.
		int reach = (int) Math.ceil(player.blockInteractionRange());
		gathering = new Gathering(player, _ -> true, List.of(new Pos(box.x1() - reach, box.y1(), box.z1() - reach), new Pos(box.x2() + reach, box.y2(), box.z2() + reach)));
		gathering.leaveOthers(lying);
		this.lying = lying;
		this.standing = standing;
		before = standing.at(player, box);
		access = new Access(player, _ -> false);
	}

	/** Takes in all that has changed in the place, also for the {@link #columns}; answers how many blocks are still to be done. */
	abstract int lookAgain();

	/** What can be done now, as it was at the last look. */
	abstract List<Task> tasks();

	/** Begins with one block; answers whether that is possible from here, or there is no more time or room for it. */
	abstract boolean begin(Look look, Task task);

	/**
	 * Goes to where the player can do something; answers whether there is anything left to do or to wait for.
	 *
	 * @param tasks what can be done now, from wherever
	 */
	abstract boolean goOn(Look look, List<Task> tasks, Reachable reachable);

	/** How many blocks are done. */
	abstract int done();

	/** The reply when the work has ended by itself. */
	abstract ToolResult report();

	/** The error with what was done before it. */
	abstract ToolResult addTo(ToolResult error);

	@Override
	public Way way() {
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public String howFar() {
		return done() + "/" + (done() + left);
	}

	@Override
	public Work work() {
		Work now = doing.running() == null ? null : doing.running().work();
		if (now == null || now.dig().isEmpty()) return now;
		return new Work(Stream.concat(now.dig().stream(), next.stream()).toList(), now.place(), now.block(), now.use());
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
		doing.goOn();
		ToolResult reply = doing.running() == null ? next() : null;
		if (reply != null || !last) return reply;
		interrupt(Interruption.CANCELLED);
		if (stop == null) stop = Stop.TIME_UP;
		return report();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		interrupt(why);
		return addTo(why.reply(doing(), error));
	}

	void interrupt(Interruption why) {
		doing.interrupt(why);
	}

	/** Looks at the world and begins the next small thing, or waits; answers the reply when the work is over. */
	private ToolResult next() {
		next = List.of();
		left = lookAgain();
		things = Obstacle.lasting(player, around(plot.box()));
		helpers.leave(List.of());
		gaps.removeIf(gap -> plot.isSolid(gap) || !columns.has(gap.up(1)));
		inTheAir = gaps.stream().flatMap(gap -> columns.above(gap).stream()).collect(Collectors.toSet());
		int toFinish = helpers.ticks() + inTheAir.stream().mapToInt(this::ticks).sum();
		progress.hasTimeFor(toFinish);
		Look look = look();
		if (look.grid.swims(look.place)) return ashore(look);
		if (moving.comesDown()) return null;
		List<Task> tasks = tasks();
		if (stop == null) stop = progress.stop(null);
		over |= stop != null;
		List<Task> halfDone = stop != null && stop.isBreak() && progress.hasTimeToFinish(toFinish) ? open(inTheAir.stream().map(Task::digging)).toList() : List.of();
		// They get at most of what is in the air from where they have dug the gap below it.
		if (!halfDone.isEmpty() && act(look, reachable(halfDone))) return null;
		// For the rest they go elsewhere, also up on another pillar, unless the call has gone on for too long for that.
		boolean finishes = !halfDone.isEmpty() && progress.hasTimeToFinish(toFinish + helpers.ticksUpTo(halfDone.stream().mapToInt(task -> task.pos().y()).max().orElse(0)));
		if (!over && !helpers.hold(look.place) && save(look)) return null;
		Reachable reachable = reachable(finishes ? halfDone : tasks);
		if (!over && (act(look, reachable) || doBesides(look))) return null;
		if (helpers.hold(look.place)) {
			if (over && !finishes || !moving.higher(look, reachable, Stage.ANY, (task, place, blocks) -> may(look, task, place, blocks))) moving.lower(look, Stage.ANY);
			return null;
		}
		Predicate<Pos> none = _ -> false;
		return moving.clearHere(look, none) || (finishes ? finish(look, halfDone, reachable) : !over && goOn(look, tasks, reachable)) || moving.clear(look, none) || moving.back(look) || gather(look) ? null : report();
	}

	/** Goes to where the player gets at what would be left up in the air; answers whether there is anything to try for it. */
	private boolean finish(Look look, List<Task> halfDone, Reachable reachable) {
		return go(look, reachable, 0) || go(look, reachable, helpers.growth()) || leave(halfDone);
	}

	/** Begins with something that this place needs besides its blocks; answers whether there is anything like that. */
	boolean doBesides(Look look) {
		return false;
	}

	Look look() {
		return new Look(player, plot, helpers, blocks(seen.in(Walking.around(player)).withoutDoorways()), null);
	}

	/** The blocks as they are for one who does this work. */
	Grid blocks(Grid around) {
		return around;
	}

	/** How many ticks it takes about to dig that block. */
	private int ticks(Pos pos) {
		BlockPos at = BlockSurroundings.at(pos);
		return Tools.ticks(player, player.level().getBlockState(at), at).orElse(0);
	}

	/** Whether there is time to dig that block and for what has to be done after it. What is in the air above a gap is dug also when the time is up. */
	final boolean hasTimeFor(Pos pos) {
		int ticks = ticks(pos) + helpers.ticks();
		return inTheAir.contains(pos) ? progress.hasTimeToFinish(ticks) : progress.hasTimeFor(ticks);
	}

	/** Begins to swim to the shore from which the place seems soonest reached; answers the reply when the player gets to none. */
	private ToolResult ashore(Look look) {
		if (stop == null) stop = progress.stop(null);
		if (stop != null) return report();
		return moving.ashore(look, new Pos(plot.box().x1(), 0, plot.box().z1())) ? null : addTo(Walking.noShore(""));
	}

	/** Those of these that can be tried now. */
	final Stream<Task> open(Stream<Task> all) {
		return all.filter(task -> isOpen(task.pos()) && !outOfReach.containsKey(task.pos()) && progress.isDue(task.pos()));
	}

	final boolean isOpen(Pos pos) {
		return attempts.isOpen(pos) && !helpers.has(pos);
	}

	/** Of these, what is in the highest layers. */
	static List<Task> highest(List<Task> open) {
		int highest = open.stream().mapToInt(task -> task.pos().y()).max().orElse(0);
		return open.stream().filter(task -> task.pos().y() >= DigOrder.lowestWith(highest)).toList();
	}

	/** Whether a player may do that who stands so high up, wherever that is. The arguments are those of {@link Reachable.Heights}. */
	private boolean mayFrom(int feet, int higher, Task task) {
		return !task.digs() || task.pos().y() >= DigOrder.lowestFrom(feet) && columns.mayBegin(feet + higher, task.pos());
	}

	/** Without what nobody can see yet, because there are thousands of these in a hill, and to look for each of them takes long. */
	Reachable reachable(List<Task> tasks) {
		return new Reachable(player, plot, tasks.stream().filter(task -> !task.digs() || !plot.isBuried(task.pos())).toList(), this::mayFrom);
	}

	/** Begins with the first block that the player can dig or place from where they are; answers whether there is one, or they have to wait for a moment. */
	private boolean act(Look look, Reachable reachable) {
		Pos foot = helpers.foot(look.place);
		int higher = look.place.y() - foot.y();
		Iterator<Task> now = inOrder(look, reachable, foot, higher).iterator();
		while (now.hasNext()) {
			Task task = now.next();
			if (task.digs() && isBehindSomething(look, task.pos()) || !begin(look, task)) continue;
			for (next = new ArrayList<>(); next.size() < MARKED && now.hasNext();) {
				Task then = now.next();
				if (then.digs()) next.add(then.pos());
			}
			return true;
		}
		if (higher > 0) return false;
		for (Task task : reachable.overEdge(look.grid, look.place, it -> stands.mayOverEdge(it.pos(), look.place) && may(look, it, look.place, 0)).toList()) {
			if (begin(look, task)) return true;
			stands.failedOverEdge(task.pos(), look.place);
		}
		return false;
	}

	/** What the player may do from there now, the best first: a hole is filled before anything can fall into it. */
	final Stream<Task> inOrder(Look look, Reachable reachable, Pos foot, int higher) {
		return reachable.now(Comparator.comparing(Task::digs).thenComparing(Task::pos, DigOrder.order(look.place))).filter(task -> may(look, task, foot, higher));
	}

	/** Whether something that is no block hides that one from the player where they are now. What can walk away is given time for that. */
	private boolean isBehindSomething(Look look, Pos pos) {
		Vec3 aim = Sight.of(player, BlockSurroundings.at(pos)).aim();
		Entity front = aim == null ? null : Obstacle.between(player, player.getEyePosition(), aim);
		if (front == null) return false;
		if (!Obstacle.goesAway(front)) {
			behind.put(pos, front);
			hidden.failed(pos, look.place, "");
		} else if (!progress.postpone(pos)) {
			attempts.giveUp(pos, LevelRules.inFront(Obstacle.name(front), true));
		}
		return true;
	}

	/** Whether one of these was left for later, because something in the way may go away. */
	final boolean waitsFor(Stream<Pos> places) {
		return places.anyMatch(place -> isOpen(place) && !progress.isDue(place));
	}

	/**
	 * Whether the player may do that from there: it has not failed from there, nothing hides it that stays there, it leaves no hole in front of them, and they
	 * still get away from the place.
	 */
	private boolean may(Look look, Task task, Pos place, int higher) {
		Pos pos = task.pos();
		if (!attempts.mayTry(pos, place.up(higher)) || !mayFrom(place.y(), higher, task) || task.digs() && !DigOrder.mayDigFrom(place, pos)) return false;
		// The place can be on top of the pillar on which the player stands, or where that one has its foot.
		Pos foot = helpers.foot(place);
		Vec3 eyes = access.eyes(look.ground, foot, place.y() + higher - foot.y());
		// Whoever is too far to a side for the top of a column goes there first. Otherwise its upper part would be in the air until they do.
		if (task.digs() && columns.carries(pos) && !access.reaches(eyes, columns.top(pos))) return false;
		if (task.digs() && (!hidden.mayTry(pos, place.up(higher)) || !things.isEmpty() && isHidden(pos, eyes))) return false;
		if (!look.closes(pos) || keepsWay(look, foot, pos)) return true;
		steps.add(pos);
		return false;
	}

	/** Whether one of the {@link #things} is in front of the block for somebody with the eyes there. */
	private boolean isHidden(Pos pos, Vec3 eye) {
		Vec3 aim = Sight.from(player, eye, BlockSurroundings.at(pos)).aim();
		Optional<Entity> front = aim == null ? Optional.empty() : things.stream().filter(thing -> Obstacle.isBetween(thing, eye, aim)).findFirst();
		front.ifPresent(thing -> behind.put(pos, thing));
		return front.isPresent();
	}

	/** Whether the player may do something at {@code pos} from there although it closes a way. */
	boolean keepsWay(Look look, Pos from, Pos pos) {
		return look.leavesWayOut(from, pos);
	}

	/** @param done what to do once it is dug or placed */
	final boolean begin(Look look, Pos pos, Ready ready, Runnable done) {
		if (ready.action() == null) {
			// What cannot be seen from exactly here can be from the next place, and what is not allowed only from some.
			if (ready.answer().code() != ErrorCode.CANNOT_REACH) attempts.failed(pos, look.place, ready.answer().reason());
			return false;
		}
		doing.begin(ready, result -> {
			if (!result.ok()) {
				// A mob can come in between in the meantime.
				if (isBehindSomething(look, pos)) return;
				attempts.failed(pos, look.place, result.reason());
				progress.failed(pos);
				return;
			}
			done.run();
			gathering.expect();
			worked(pos);
		});
		return true;
	}

	/** Takes note that the block there is dug or placed. */
	void worked(Pos block) {
		hanging = 0;
		gaps.add(block);
		moving.worked(block);
		arrived = true;
		hasChanged();
	}

	/** Takes note that something is different now, so that what was out of reach can be in reach. */
	final void hasChanged() {
		changed = true;
		moving.hasChanged();
	}

	/** Goes to where the player can do one of these, or up on helper blocks there, at most so many; answers whether there is such a place. */
	final boolean go(Look look, Reachable reachable, int highest) {
		return moving.go(look, reachable, Stage.ANY, (task, place, higher) -> may(look, task, place, higher), arrived, highest, _ -> false, this::picksUpFirst);
	}

	/** Takes note that the player gets at none of these from anywhere, so that others come next, once all helper blocks are back; answers whether there are any. */
	final boolean leave(List<Task> tasks) {
		// With the last ones back they may get at it. Whoever counted without them would try the same again and again.
		if (!tasks.isEmpty() && helpers.areComing()) return true;
		helpers.tried();
		tasks.forEach(task -> outOfReach.put(task.pos(), task));
		return !tasks.isEmpty();
	}

	/**
	 * The last resort for what was out of reach, because the player gets at more from the work itself: from now on they stand on as high a pillar as it takes.
	 * Among what has dropped there can be blocks for one. Answers whether there is something to try once more, or to pick up before that.
	 *
	 * @param isWorthIt whether a block is worth a high pillar
	 */
	final boolean goHigher(Look look, Predicate<Pos> isWorthIt) {
		if (outOfReach.values().stream().filter(Task::digs).map(Task::pos).noneMatch(pos -> isOpen(pos) && isWorthIt.test(pos))) return false;
		if (helpers.areComing()) return true;
		boolean higher = helpers.goHigher(look.region().ticks().keySet());
		if (!higher && gather(look)) return true;
		if (!higher && !helpers.haveMore()) return false;
		forgetReach();
		return true;
	}

	/** Whether the player got at some from nowhere, and something was done since, so that they can be in reach now. */
	final boolean isWorthAnotherTry() {
		return changed && !outOfReach.isEmpty();
	}

	/** Looks once more at what was out of reach if something was done since; answers whether it was. */
	boolean tryAgain() {
		if (!changed) return false;
		forgetReach();
		changed = false;
		return true;
	}

	/** Looks once more at what was out of reach. */
	final void forgetReach() {
		outOfReach.clear();
		steps.clear();
		behind.clear();
		hidden = new Attempts();
		moving.forget();
	}

	/** Takes note that nothing more can be done. */
	final void end() {
		over = true;
	}

	/** Waits for what has dropped, also of the helper blocks, or still comes off, or goes to where it lies; answers whether there is anything to do for it. */
	final boolean gather(Look look) {
		return gather(look, _ -> true);
	}

	/** The same only for some of it. */
	private boolean gather(Look look, Predicate<ItemEntity> which) {
		if (helpers.areComing() || gathering.waits(which) || comesOff()) return true;
		ItemEntity item = access.next(look.grid, look.place, gathering.lyingThere().filter(which));
		if (item == null) return false;
		if (!goFor(look, item)) gathering.findsNoWay(item);
		return true;
	}

	/** Whether something has lost its hold with a block that is gone, and drops as an item in a moment. */
	private boolean comesOff() {
		if (hanging == COMES_OFF) return false;
		if (Obstacle.comesOff(player, around(plot.box()))) {
			hanging++;
			return true;
		}
		boolean gone = hanging > 0;
		hanging = 0;
		if (gone) gathering.expect();
		return gone;
	}

	private static AABB around(Box box) {
		return AABB.encapsulatingFullBlocks(new BlockPos(box.x1(), box.y1(), box.z1()), new BlockPos(box.x2(), box.y2(), box.z2())).inflate(1);
	}

	/**
	 * Takes note that the player is done with a part of the work, so that they pick up what they may not get back to before they go to the next one.
	 *
	 * @param rest what they can go on with, as far as that is known by now
	 */
	final void partIsDone(List<Task> rest) {
		Pos place = BlockSurroundings.pos(player.blockPosition());
		boolean goesFar = !rest.isEmpty() && rest.stream().allMatch(task -> Stretch.isFar(place, task.pos()));
		gathered = Integer.MAX_VALUE;
		leaves = goesFar ? Integer.MIN_VALUE : helpers.foot(place).y();
	}

	/** Takes note that they have begun with the next one. What lies there is picked up when that is done, too. */
	final void partBegins() {
		gathered = Integer.MIN_VALUE;
	}

	/**
	 * Whether the player picks up something before they go to {@code next}. They get down again to what lies lower than their feet, but not always up to the rest,
	 * such as from the foot of a cliff on which the last part stood. And when all of the rest is far away, they would have to come back a long way.
	 */
	private boolean picksUpFirst(Pos next) {
		int lowest = Math.min(leaves, next.y() + 1);
		if (lowest >= gathered) return false;
		gathersFrom = lowest;
		gathered = lowest;
		return true;
	}

	/** Goes for what lies there when some of it would vanish soon, or when they are to pick it up before they go on; answers whether there is anything like that. */
	private boolean save(Look look) {
		if (gathersFrom != null) {
			if (gather(look, item -> item.getBlockY() >= gathersFrom)) return true;
			gathersFrom = null;
		}
		List<ItemEntity> items = gathering.lyingThere().filter(item -> !farOff.contains(item.getId())).toList();
		saving |= items.stream().anyMatch(item -> DugItems.vanishesSoon(item.getAge()));
		if (!saving) return false;
		ItemEntity soonest = access.soonest(look.grid, look.place, items);
		if (soonest != null && goFor(look, soonest)) return true;
		for (ItemEntity item : items) {
			if (goFor(look, item)) return true;
			farOff.add(item.getId());
		}
		saving = false;
		return false;
	}

	/** Goes to where that item lies; answers whether there is a way. */
	private boolean goFor(Look look, ItemEntity item) {
		PathFinder.Result route = access.way(look.grid, look.place, item);
		if (!route.found()) return false;
		gathering.goesFor(item);
		Action closer = access.closer(look.place, route, item);
		if (closer == null) {
			moving.walk(look.grid, look.place, route.steps());
		} else {
			doing.begin(Ready.to(closer), _ -> {
			});
		}
		return true;
	}

	/**
	 * Takes note of what this call leaves, for the next one.
	 *
	 * @param there the helper blocks that it has not taken away
	 */
	final void leaves(List<BlockLines.Block> there) {
		lying.clear();
		lying.addAll(gathering.numbers());
		standing.keep(before.keySet().stream().filter(block -> !plot.isSolid(block)).toList(), there);
	}

	/**
	 * Looks how high a pillar has to be for what was out of reach, when the player could carry too few blocks for it. To be asked before {@link #why}.
	 *
	 * @param look null when nobody can look around any more
	 */
	final void lookHigher(Look look) {
		if (look == null || stop != null) return;
		List<Task> high = outOfReach.values().stream().filter(task -> task.digs() && isOpen(task.pos()) && plot.isSolid(task.pos())).toList();
		if (!high.isEmpty()) heights = stands.heights(look, reachable(high), columns, (task, place, higher) -> may(look, task, place, higher));
	}

	/** Why a block stays that the player got at from nowhere, and that carries no other. */
	final String outOfReach(Pos pos) {
		return LevelRules.outOfReach(helpers.most(), heights == null ? 0 : heights.lacking(pos, helpers.own()), helpers.own());
	}

	/**
	 * What keeps a block there, or null when it was not its turn yet.
	 *
	 * @param look      null when nobody can look around any more
	 * @param lastWay   why it stays when the player gets away over it
	 * @param otherwise what to say of one that the player got at from nowhere
	 */
	final String why(Pos pos, Look look, String lastWay, Function<Pos, String> otherwise) {
		// What went wrong with it is why the call has stopped, too.
		if (!attempts.isOpen(pos) || stop == Stop.STUCK) return attempts.why(pos);
		if (stop != null || look == null) return null;
		if (attempts.why(pos) != null) return attempts.why(pos);
		if (steps.contains(pos)) return lastWay;
		return behind.containsKey(pos) ? LevelRules.inFront(Obstacle.name(behind.get(pos)), false) : otherwise.apply(pos);
	}
}
