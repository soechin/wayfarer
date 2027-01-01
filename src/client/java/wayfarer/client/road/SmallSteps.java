package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Attempts;
import wayfarer.core.road.CallProgress;

import java.util.List;
import java.util.function.Consumer;

/**
 * Work that is made of small things, like a road: again and again the player does one with a block, walks to a place or waits for what has dropped, and then
 * looks at the world as it is by then. What comes next is up to each kind of work. Client thread only.
 */
public abstract class SmallSteps implements Action {
	protected final LocalPlayer player;
	protected final Attempts attempts = new Attempts();
	private final CallProgress progress;
	private final ErrorCode undone;
	private final SmallThings doing = new SmallThings();
	/** The block for which the player has walked to where they are, or null. */
	protected Pos wanted;
	/** Whether the player is walking. */
	private boolean walks;
	private int unsettled;

	/** @param undone the error when something ends the work before it is done */
	protected SmallSteps(LocalPlayer player, CallProgress progress, ErrorCode undone) {
		this.player = player;
		this.progress = progress;
		this.undone = undone;
	}

	/** The world as the player walks in it for this work. */
	protected abstract Grid around();

	/** Begins with the next small thing, or waits; answers whether there is anything to do. */
	protected abstract boolean goOn(Grid grid, Pos place);

	/** Where the work is. */
	protected abstract Pos middle();

	/** Takes note that the time is up. */
	protected abstract void timeIsUp();

	/** Takes note that one thing after another went wrong. */
	protected abstract void isStuck();

	/** The reply when the work has ended by itself. */
	protected abstract ToolResult report();

	/** The error with what was done before it. */
	protected abstract ToolResult addTo(ToolResult error);

	/** Whether to end a walk where the player is now, because something else was begun. */
	protected boolean turnsAside() {
		return false;
	}

	/** Takes note that the player gets somewhere else than they were going. */
	protected void forgetAim() {
		wanted = null;
	}

	@Override
	public final Way way() {
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public final Work work() {
		return doing.running() == null ? null : doing.running().work();
	}

	@Override
	public final ClientInput input() {
		return doing.input();
	}

	@Override
	public final boolean windsUp() {
		progress.windUp();
		return true;
	}

	@Override
	public ToolResult tick() {
		boolean last = progress.tick();
		if (doing.running() != null && !(walks && player.onGround() && turnsAside())) doing.goOn();
		ToolResult reply = doing.running() == null ? next() : null;
		if (reply != null || !last) return reply;
		doing.interrupt(Interruption.CANCELLED);
		timeIsUp();
		return report();
	}

	@Override
	public final ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		return addTo(why.reply(doing(), undone));
	}

	protected final void begin(Ready ready, Consumer<ToolResult> ended) {
		walks = false;
		doing.begin(ready, ended);
	}

	/** Looks at the world and begins the next small thing, or waits; answers the reply when the work is over. */
	private ToolResult next() {
		Grid grid = around();
		Pos place = Walking.place(player, grid);
		if (grid.swims(place)) return ashore(grid, place);
		// Whoever has just placed a block still stands bent down for a moment, and does not reach as far. Where the floor burns they stay so.
		boolean settled = player.onGround() && (player.getPose() == Pose.STANDING || RestInput.burns(player));
		unsettled = settled ? 0 : unsettled + 1;
		if (unsettled > 0 && unsettled <= WaitLimits.LANDING) return null;
		return goOn(grid, place) ? null : report();
	}

	/**
	 * Begins to swim to the shore from which the work seems soonest reached, for a player whom something has pushed into water; answers the reply when
	 * they do not get there. What there is to do is looked for anew on the shore.
	 */
	private ToolResult ashore(Grid grid, Pos place) {
		if (progress.isStuck()) {
			isStuck();
			return report();
		}
		PathFinder.Result way = PathFinder.ashore(grid, place, p -> p.distance(middle()) * Moves.ticks(0));
		if (!way.found()) return addTo(Walking.noShore(""));
		forgetAim();
		walk(grid, place, way.steps());
		return null;
	}

	protected final void walk(Grid grid, Pos place, List<Pos> steps) {
		begin(Ready.to(Walking.along(player, grid, Goal.at(end(place, steps)), place, steps, true)), result -> {
			if (!result.ok()) progress.failed();
		});
		walks = doing.running() != null;
	}

	protected static Pos end(Pos place, List<Pos> steps) {
		return steps.isEmpty() ? place : steps.getLast();
	}

	/** Waits for what has dropped, or goes to where it lies; answers whether there is anything to do for it. */
	protected final boolean fetch(Grid grid, Pos place, Access access, Gathering gathering) {
		if (gathering.waits()) return true;
		ItemEntity item = access.next(grid, place, gathering.lyingThere());
		if (item == null) return false;
		PathFinder.Result route = access.way(grid, place, item);
		if (route.found()) {
			gathering.goesFor(item);
			goFor(grid, place, route, access, item);
		} else {
			gathering.findsNoWay(item);
		}
		return true;
	}

	/** Goes for an item to which that way leads. */
	protected final void goFor(Grid grid, Pos place, PathFinder.Result way, Access access, ItemEntity item) {
		Action closer = access.closer(place, way, item);
		if (closer == null) {
			walk(grid, place, way.steps());
		} else {
			begin(Ready.to(closer), _ -> {
			});
		}
	}

	/**
	 * Takes note that the player has not got at the block for which they walked to this place, if they did.
	 *
	 * @param forWhat what they walked there for, such as {@code to mine it}
	 */
	protected final void missed(Pos place, String forWhat) {
		if (wanted != null) attempts.failed(wanted, place, "it is out of sight or reach from the place where you stood " + forWhat);
		wanted = null;
	}
}
