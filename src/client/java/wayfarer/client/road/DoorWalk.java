package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Action;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.switching.Switches;
import wayfarer.client.switching.Switching;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Tools;
import wayfarer.core.going.Door;
import wayfarer.core.going.Journey;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;
import wayfarer.core.switching.SwitchRules.Block;

import java.util.List;
import java.util.function.Supplier;

/**
 * A walk that opens the doors on the way and closes them again, puts out the fires, and gets up walls that are too high for a jump: walks, clicks, hits and climbs,
 * one after the other, as the {@link Journey} says.
 */
public final class DoorWalk implements Action {
	/** How the player gets from one door to the next. */
	@FunctionalInterface
	public interface Pace {
		/** A walk from {@code start} along these places. */
		Action along(Grid grid, Pos start, List<Pos> steps);
	}

	private final LocalPlayer player;
	private final Goal goal;
	private final Journey journey;
	private final Supplier<Grid> around;
	private final Pace pace;
	/** Looks for another way, see {@link Journey.Next.LookAgain}. */
	private final Supplier<WayAhead> again;
	/** For when the player does not walk. */
	private final ClientInput rest = new RestInput();
	/** The blocks around the player when they last set out. */
	private Grid grid;
	private Journey.Next next;
	/** The walk, the click, the hit or the climb, or null when that is over. */
	private Action running;
	/** Whether the last thing was a step closer to what they do next. */
	private boolean stepped;
	/** Whether the call is there for the way, and not for something at its end that is soon done. */
	private final boolean isLong;
	/** Whether the player stays on the way as soon as they can, because something has happened that the AI decides about first. */
	private boolean windsUp;

	/**
	 * @param journey has begun with the route to {@code goal}
	 * @param around  the world around the player as that route was found in it, as it is now
	 * @param again   looks for another way there, see {@link Journey.Next.LookAgain}
	 * @param isLong  whether the call is there for the way, so that it can end on it
	 */
	public DoorWalk(LocalPlayer player, Goal goal, Journey journey, Supplier<Grid> around, Pace pace, Supplier<WayAhead> again, boolean isLong) {
		this.player = player;
		this.goal = goal;
		this.journey = journey;
		this.around = around;
		this.pace = pace;
		this.again = again;
		this.isLong = isLong;
		grid = around.get();
	}

	@Override
	public String doing() {
		return "walking to " + Walking.text(goal);
	}

	@Override
	public Phrase title() {
		return HudText.WALKING.of(Walking.text(goal));
	}

	@Override
	public Way way() {
		Way part = running == null ? null : running.way();
		return journey.way(grid, left(running), part == null ? 0 : part.sprinted());
	}

	/** How many steps of that walk are left, which is 0 when it is something else or null. */
	private static int left(Action walk) {
		Way way = walk == null ? null : walk.way();
		return way == null ? 0 : way.all() - way.done();
	}

	@Override
	public Work work() {
		return running == null ? null : running.work();
	}

	@Override
	public Goal toward() {
		return goal;
	}

	@Override
	public ClientInput input() {
		return running == null ? rest : running.input();
	}

	@Override
	public boolean spares(ItemStack stack) {
		return !Tools.isTool(stack);
	}

	@Override
	public int maxTicks() {
		return journey.maxTicks();
	}

	@Override
	public void afterAnAside() {
		if (running != null) running.afterAnAside();
		if (running != null && next instanceof Journey.Next.Walk) journey.steppedAside(left(running));
		else journey.steppedAside();
	}

	@Override
	public boolean windsUp() {
		windsUp |= isLong;
		return isLong;
	}

	/** Whether they end the walk here: on the ground, with nothing half done, and not there yet. */
	private boolean staysHere() {
		return windsUp && journey.canEnd() && (running == null || next instanceof Journey.Next.Walk) && player.onGround() && !player.isInWater() && left() > 0;
	}

	/** About how many steps it still is. */
	private int left() {
		return goal.steps(BlockSurroundings.pos(player.blockPosition()));
	}

	@Override
	public ToolResult tick() {
		boolean last = journey.tick();
		if (staysHere()) {
			if (running != null) stop(Interruption.CANCELLED);
			return journey.stopped(here(), left(), this::isClosed);
		}
		ToolResult reply = running == null ? null : goOn();
		if (reply == null && running == null) {
			reply = next();
			// In the same tick, so that the player does not stand still before each walk and each click.
			if (running != null) reply = goOn();
		}
		if (reply == null && last) reply = tooLate();
		return reply == null ? null : journey.ended(reply, this::isClosed);
	}

	/** Goes on with it; answers the reply when the call ends with it. */
	private ToolResult goOn() {
		ToolResult result = running.tick();
		return result == null ? null : over(result);
	}

	/** Takes note of how it ended; answers the reply when the call ends with it. */
	private ToolResult over(ToolResult result) {
		Action over = running;
		running = null;
		stepped = over instanceof StepUpTo;
		if (stepped) return null;
		switch (next) {
			case Journey.Next.Open(Door door) -> journey.opened(result, isOpen(door));
			case Journey.Next.Close(Door door) -> journey.closed(result, isOpen(door));
			case Journey.Next.Climb _ -> journey.climbed(result, ((Climbing) over).left());
			case Journey.Next.PutOut(Pos fire) -> journey.putOut(result, burns(player, fire));
			default -> {
				if (result.ok()) journey.walked();
				else if (!journey.stopped(grid, left(over))) return result;
			}
		}
		return null;
	}

	/** Begins with what comes next; answers the reply when that is nothing. */
	private ToolResult next() {
		next = journey.next();
		return switch (next) {
			case Journey.Next.Walk(Pos from, List<Pos> steps) -> {
				grid = around.get();
				yield begin(Ready.to(pace.along(grid, from, steps)));
			}
			case Journey.Next.Open(Door door) -> begin(open(door));
			case Journey.Next.Await(Door door) -> journey.awaited(isOpen(door)) ? next() : null;
			case Journey.Next.Close(Door door) -> begin(click(door, SwitchRules.CLOSED));
			case Journey.Next.Climb(Pos foot, Pos top, int blocks) -> begin(Ready.to(Lifting.climb(player, foot, top, blocks)));
			case Journey.Next.PutOut(Pos fire) -> begin(Breaking.ready(player, BlockSurroundings.at(fire)));
			case Journey.Next.LookAgain() -> lookAgain();
			case Journey.Next.Arrived() -> journey.arrived(here(), this::isClosed);
		};
	}

	private ToolResult begin(Ready ready) {
		running = ready.action();
		return running == null ? over(ready.answer()) : null;
	}

	/** Looks once more at what the door holds, because the route can be older. */
	private Ready open(Door door) {
		ToolResult refusal = door.refusal(WayAhead.holds(player.level(), lower(door)));
		return refusal == null ? click(door, SwitchRules.OPEN) : Ready.answered(refusal);
	}

	/**
	 * Brings the door into that state, or takes the player one step closer first, when they do not get at it otherwise. Then the same comes next again, from where
	 * they are then, also when something has held them back.
	 */
	private Ready click(Door door, String state) {
		Ready here = Switching.ready(player, half(player, door), state);
		if (stepped || here.action() != null || here.answer().ok()) return here;
		StepUpTo step = StepUpTo.ifItHelps(player, grid, Vec3.atCenterOf(lower(door)), () -> Switching.ready(player, half(player, door), state).action() != null);
		return step == null ? here : Ready.to(step);
	}

	private ToolResult lookAgain() {
		WayAhead way = again.get();
		if (way.route() == null) return way.none().adding("; stopped at " + here());
		journey.goOn(way.route());
		return null;
	}

	/** The half of the door to click on: the lower one, unless the player only sees or reaches the other one. A trapdoor is only one block. */
	static BlockPos half(LocalPlayer player, Door door) {
		BlockPos lower = lower(door);
		return door.isHatch() || BlockClick.spot(player, lower) != null ? lower : lower.above();
	}

	/** The doors that they have left open behind them, or have not come to close yet, as far as they see it. */
	public List<Door> leftOpen() {
		return journey.open(this::isClosed).toList();
	}

	private boolean isOpen(Door door) {
		return isOpen(player, door);
	}

	/** Whether that door is open now. */
	public static boolean isOpen(LocalPlayer player, Door door) {
		Block now = Switches.read(player.level().getBlockState(lower(door)), lower(door));
		return now != null && now.state().equals(SwitchRules.OPEN);
	}

	static boolean burns(LocalPlayer player, Pos fire) {
		return player.level().getBlockState(BlockSurroundings.at(fire)).getBlock() instanceof BaseFireBlock;
	}

	/** Whether the player sees that it is not open. They do not when it is too far away by now to be loaded. */
	private boolean isClosed(Door door) {
		return player.level().isLoaded(lower(door)) && !isOpen(door);
	}

	private ToolResult tooLate() {
		if (running != null) stop(Interruption.CANCELLED);
		return journey.tooLate(Walking.text(goal), here());
	}

	/** Ends the walk, the click, the hit or the climb where it is. A walk has nothing to say to that. */
	private void stop(Interruption why) {
		ToolResult result = running.interrupted(why);
		if (!(next instanceof Journey.Next.Walk)) over(result);
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		if (running != null) stop(why);
		return journey.ended(Walking.interrupted(player, why), this::isClosed);
	}

	private String here() {
		return BlockSurroundings.text(player.blockPosition());
	}

	private static BlockPos lower(Door door) {
		return BlockSurroundings.at(door.pos());
	}
}
