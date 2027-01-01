package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.core.attacking.HuntProgress;
import wayfarer.core.attacking.Pen;
import wayfarer.core.going.Hurdle;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Goes after an animal or a calm mob until it is in reach, on ways that {@code goto} would take, too. Client thread only. */
public final class Chase {
	private final LocalPlayer player;
	/** How they get through doors and up walls, or null for one who keeps to open ways, because whoever is behind a door belongs there. */
	private final Hurdles hurdles;
	private final boolean sprints;
	private final String otherwise;
	private final ErrorCode unfinished;
	private final String tool;
	private final HuntProgress progress = new HuntProgress();
	private final Set<Mob> cutOff = new HashSet<>();
	/** Why there is no way to the first of these, which was the nearest, or null. */
	private ToolResult noWay;
	/** The walk to where it was when the player last found a way, or null. */
	private Action walk;
	private BlockPos end;
	/** The places on the whole way. */
	private List<Pos> places = List.of();
	/** What is at the end of it to open or to climb, or null. */
	private Hurdle next;

	/**
	 * @param hurdles    how the player gets through doors and up walls, or null for one who keeps to open ways
	 * @param sprints    whether they sprint on the same conditions as with {@code goto}
	 * @param otherwise  the hint when there is no way to any of them
	 * @param unfinished the error when one gets away
	 * @param tool       the name of the tool that the AI calls again then
	 */
	public Chase(LocalPlayer player, Hurdles hurdles, boolean sprints, String otherwise, ErrorCode unfinished, String tool) {
		this.player = player;
		this.hurdles = hurdles;
		this.sprints = sprints;
		this.otherwise = otherwise;
		this.unfinished = unfinished;
		this.tool = tool;
	}

	/** Those that the player has found no way to. */
	public Set<Mob> cutOff() {
		return cutOff;
	}

	/** Why there is no way to one of them, or null when there are none. */
	public ToolResult noWay() {
		return noWay;
	}

	/** Presses the keys to walk, or null while the player stands. */
	public ClientInput input() {
		if (isBusy()) return hurdles.input();
		return walk == null ? null : walk.input();
	}

	/** Stands still, because one is in reach. */
	public void rest() {
		walk = null;
	}

	/** Goes on toward it; answers why the player gives it up, or null. */
	public ToolResult tick(Mob prey) {
		boolean goes = walk != null || isBusy();
		HuntProgress.State state = progress.tick(goes, goes ? Math.sqrt(prey.blockPosition().distSqr(end)) : 0);
		if (state == HuntProgress.State.GOT_AWAY) return noWay != null ? noWay : gotAway(prey);
		if (isBusy()) {
			hurdles.goOn();
			if (!isBusy()) progress.lookAtOnce();
			return null;
		}
		if (state == HuntProgress.State.LOOK_AGAIN) look(prey);
		if (walk != null && hurdles != null && hurdles.closes(places)) walk = null;
		else if (walk != null) walk(walk.tick());
		return null;
	}

	private boolean isBusy() {
		return hurdles != null && hurdles.isBusy();
	}

	/** @param result how the walk has ended, or null */
	private void walk(ToolResult result) {
		if (result == null) return;
		walk = null;
		if (result.ok() && next != null) hurdles.begin(next);
	}

	private void look(Mob prey) {
		Grid grid = Walking.around(player);
		Pos at = BlockSurroundings.pos(prey.blockPosition());
		Ready ready = hurdles == null ? Walking.to(player, grid, Goal.at(at), otherwise, sprints) : toHurdle(grid, Goal.at(at));
		Action way = ready.action();
		// From there they may reach it, as from the edge above a ledge, and it may come out of where it is.
		if (way == null && !Pen.shutsIn(grid, at, Walking.place(player, grid))) way = Walking.closer(player, grid, Goal.at(at), sprints);
		// Without a new way they go on to where it was, because it may only be in the middle of a jump.
		if (way != null) {
			walk = way;
			end = prey.blockPosition();
			if (ready.action() == null) next = null;
		}
		if (!progress.isCutOff(way != null)) return;
		walk = null;
		cutOff.add(prey);
		if (noWay == null) noWay = ready.answer();
	}

	/** The walk to it, or to the first thing on the way that the player has to open or to climb. */
	private Ready toHurdle(Grid grid, Goal goal) {
		Pos place = Walking.place(player, grid);
		ToolResult unable = Walking.unable(player, place, goal);
		if (unable != null) return Ready.answered(unable);
		Hurdles.Way way = hurdles.to(goal);
		if (!way.found()) return Ready.answered(hurdles.none(goal, way, otherwise));
		places = way.places();
		next = way.leg().next();
		List<Pos> steps = way.leg().steps();
		return Ready.to(sprints ? Walking.sprinting(player, grid, goal, place, steps) : Walking.along(player, grid, goal, place, steps, false));
	}

	private ToolResult gotAway(Mob prey) {
		return ToolResult.error(unfinished, "the " + MobSight.id(prey.getType()) + " got away; it is at " + BlockSurroundings.text(prey.blockPosition())
			+ ", and you are at " + BlockSurroundings.text(player.blockPosition()), "call " + tool + " again to go on after it");
	}
}
