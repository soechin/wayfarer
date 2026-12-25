package wayfarer.client.going;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.Action;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.switching.Switches;
import wayfarer.client.switching.Switching;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.going.Door;
import wayfarer.core.going.Journey;
import wayfarer.core.going.RouteSearch;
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

/** A walk that opens the doors on the way and closes them again: walks and clicks, one after the other, as the {@link Journey} says. */
final class DoorWalk implements Action {
	private final LocalPlayer player;
	private final Goal goal;
	private final RouteSearch search;
	private final Journey journey;
	/** For when the player does not walk. */
	private final ClientInput rest = new RestInput();
	/** The blocks around the player when they last set out. */
	private Grid grid;
	private Journey.Next next;
	/** The walk or the click, or null when that is over. */
	private Action running;

	DoorWalk(LocalPlayer player, Goal goal, RouteSearch search, Journey journey) {
		this.player = player;
		this.goal = goal;
		this.search = search;
		this.journey = journey;
		grid = Walking.around(player);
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
		Way walk = running == null ? null : running.way();
		return journey.way(grid, walk == null ? 0 : walk.all() - walk.done());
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
	public int maxTicks() {
		return journey.maxTicks();
	}

	@Override
	public ToolResult tick() {
		boolean last = journey.tick();
		ToolResult reply = running == null ? null : goOn();
		if (reply == null && running == null) {
			reply = next();
			// In the same tick, so that the player does not stand still before each walk and each click.
			if (running != null) reply = goOn();
		}
		if (reply == null && last) reply = tooLate();
		return reply == null ? null : journey.ended(reply, this::isClosed);
	}

	/** Goes on with the walk or the click; answers the reply when the call ends with it. */
	private ToolResult goOn() {
		ToolResult result = running.tick();
		return result == null ? null : over(result);
	}

	/** Takes note of how the walk or the click ended; answers the reply when the call ends with it. */
	private ToolResult over(ToolResult result) {
		running = null;
		switch (next) {
			case Journey.Next.Open(Door door) -> journey.opened(result, isOpen(door));
			case Journey.Next.Close(Door door) -> journey.closed(result, isOpen(door));
			default -> {
				if (!result.ok()) return result;
				journey.walked();
			}
		}
		return null;
	}

	/** Begins with what comes next; answers the reply when that is nothing. */
	private ToolResult next() {
		next = journey.next();
		return switch (next) {
			case Journey.Next.Walk(Pos from, List<Pos> steps) -> {
				grid = Walking.around(player);
				yield begin(Ready.to(Walking.along(player, grid, goal, from, steps, false)));
			}
			case Journey.Next.Open(Door door) -> begin(open(door));
			case Journey.Next.Await(Door door) -> journey.awaited(isOpen(door)) ? next() : null;
			case Journey.Next.Close(Door door) -> begin(Switching.ready(player, half(door), SwitchRules.CLOSED));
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
		return refusal == null ? Switching.ready(player, half(door), SwitchRules.OPEN) : Ready.answered(refusal);
	}

	private ToolResult lookAgain() {
		WayAhead way = WayAhead.find(player, goal, search);
		if (way.route() == null) return way.none().adding("; stopped at " + here());
		journey.goOn(way.route());
		return null;
	}

	/** The half of the door to click on: the lower one, unless the player only sees or reaches the other one. */
	private BlockPos half(Door door) {
		BlockPos lower = lower(door);
		return BlockClick.spot(player, lower) == null ? lower.above() : lower;
	}

	private boolean isOpen(Door door) {
		Block now = Switches.read(player.level().getBlockState(lower(door)), lower(door));
		return now != null && now.state().equals(SwitchRules.OPEN);
	}

	/** Whether the player sees that it is not open. They do not when it is too far away by now to be loaded. */
	private boolean isClosed(Door door) {
		return player.level().isLoaded(lower(door)) && !isOpen(door);
	}

	private ToolResult tooLate() {
		if (running != null) stop(Interruption.CANCELLED);
		return Journey.tooLate(Walking.text(goal), here());
	}

	/** Ends the walk or the click where it is. A walk has nothing to say to that. */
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
		return new BlockPos(door.pos().x(), door.pos().y(), door.pos().z());
	}
}
