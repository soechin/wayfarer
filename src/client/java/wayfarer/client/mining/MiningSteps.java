package wayfarer.client.mining;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Access;
import wayfarer.client.road.OffLeaves;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.mining.MineProgress;
import wayfarer.core.mining.Stop;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Moves;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.Around;
import wayfarer.core.road.Attempts;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Mining as it is made of small things, like a road: again and again the player digs one block, walks to a place or waits for what has dropped, and then
 * looks at the world as it is by then. What comes next is up to each kind of it. Client thread only.
 */
abstract class MiningSteps implements Action {
	final LocalPlayer player;
	final MineProgress progress = new MineProgress();
	final Attempts attempts = new Attempts();
	private final SmallThings doing = new SmallThings();
	/** The blocks on which the player has stood, and those that they have put back. They stay, so that the way back does. */
	final Set<Pos> trail = new HashSet<>();
	/** Why no further block is begun, or null. */
	Stop stop;
	/** The block for which the player has walked to where they are, or null. */
	Pos wanted;
	/** Whether the player is walking. */
	private boolean walks;
	private int unsettled;

	MiningSteps(LocalPlayer player) {
		this.player = player;
	}

	/**
	 * The blocks that the client knows, for one who walks around while mining. Design choice: they lead only where the player can walk back, so never further
	 * down than a jump gets them up again, around doors, and {@link OffLeaves}. Cost: what can only be reached over those counts as out of reach. Whoever got
	 * into water gets out of it wherever they can.
	 */
	static Grid around(LocalPlayer player) {
		return new OffLeaves(player, Walking.around(player).withoutDoorways().andBack());
	}

	/** Begins with the next small thing, or waits; answers whether there is anything to do. */
	abstract boolean goOn(Grid grid, Pos place);

	/** Where the work is. */
	abstract Pos middle();

	/** The reply when the work has ended by itself. */
	abstract ToolResult report();

	/** The error with what was done before it. */
	abstract ToolResult addTo(ToolResult error);

	/** Whether to end a walk where the player is now, because something else was begun. */
	boolean turnsAside() {
		return false;
	}

	/** Takes note that the player gets somewhere else than they were going. */
	void forgetAim() {
		wanted = null;
	}

	@Override
	public Way way() {
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public Work work() {
		return doing.running() == null ? null : doing.running().work();
	}

	@Override
	public ClientInput input() {
		return doing.input();
	}

	@Override
	public int maxTicks() {
		return MineProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		boolean last = progress.tick();
		if (player.onGround()) trail.add(BlockSurroundings.pos(player.getOnPos()));
		if (doing.running() != null && !(walks && player.onGround() && turnsAside())) doing.goOn();
		ToolResult reply = doing.running() == null ? next() : null;
		if (reply != null || !last) return reply;
		doing.interrupt(Interruption.CANCELLED);
		if (stop == null) stop = Stop.TIME_UP;
		return report();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		return addTo(why.reply(doing(), ErrorCode.NOT_MINED));
	}

	final void begin(Ready ready, Consumer<ToolResult> ended) {
		walks = false;
		doing.begin(ready, ended);
	}

	/** Looks at the world and begins the next small thing, or waits; answers the reply when the work is over. */
	private ToolResult next() {
		Grid grid = around(player);
		Pos place = Walking.place(player, grid);
		if (grid.swims(place)) return ashore(grid, place);
		// Whoever has just placed a block still stands bent down for a moment, and does not reach as far.
		boolean settled = player.onGround() && player.getPose() == Pose.STANDING;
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
			stop = Stop.STUCK;
			return report();
		}
		PathFinder.Result way = PathFinder.ashore(grid, place, p -> p.distance(middle()) * Moves.ticks(0));
		if (!way.found()) return addTo(Walking.noShore(""));
		forgetAim();
		walk(grid, place, way.steps());
		return null;
	}

	final void walk(Grid grid, Pos place, List<Pos> steps) {
		begin(Ready.to(Walking.along(player, grid, Goal.at(end(place, steps)), place, steps, true)), result -> {
			if (!result.ok()) progress.failed();
		});
		walks = doing.running() != null;
	}

	/** Goes for an item to which that way leads. */
	final void goFor(Grid grid, Pos place, PathFinder.Result way, Access access, ItemEntity item) {
		Action closer = access.closer(place, way, item);
		if (closer == null) {
			walk(grid, place, way.steps());
		} else {
			begin(Ready.to(closer), _ -> {
			});
		}
	}

	/** The way to that very place. */
	static PathFinder.Result wayTo(Grid grid, Pos place, Pos to) {
		return PathFinder.search(grid, place, new Around(to, 0, to::equals), PathFinder.MAX_VISITED);
	}

	static Pos end(Pos place, List<Pos> steps) {
		return steps.isEmpty() ? place : steps.getLast();
	}

	/** Takes note that the player has not got at the block for which they walked to this place, if they did. */
	final void missed(Pos place) {
		if (wanted != null) attempts.failed(wanted, place, "it is out of sight or reach from the place where you stood to mine it");
		wanted = null;
	}
}
