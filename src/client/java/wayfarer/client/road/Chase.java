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
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.HashSet;
import java.util.Set;

/** Goes after an animal until it is in reach, on ways that {@code goto} would take, too. Client thread only. */
public final class Chase {
	private final LocalPlayer player;
	private final String otherwise;
	private final ErrorCode unfinished;
	private final String tool;
	private final HuntProgress progress = new HuntProgress();
	private final Set<Mob> cutOff = new HashSet<>();
	/** Why there is no way to the first of these, which was the nearest, or null. */
	private ToolResult noWay;
	/** The walk to where the animal was when the player looked last, or null. */
	private Action walk;
	private BlockPos end;

	/**
	 * @param otherwise  the hint when there is no way to any of them
	 * @param unfinished the error when one gets away
	 * @param tool       the name of the tool that the AI calls again then
	 */
	public Chase(LocalPlayer player, String otherwise, ErrorCode unfinished, String tool) {
		this.player = player;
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
		return walk == null ? null : walk.input();
	}

	/** Stands still, because one is in reach. */
	public void rest() {
		walk = null;
	}

	/** Goes on toward the animal; answers why the player gives it up, or null. */
	public ToolResult tick(Mob prey) {
		HuntProgress.State state = progress.tick(walk != null, walk == null ? 0 : Math.sqrt(prey.blockPosition().distSqr(end)));
		if (state == HuntProgress.State.GOT_AWAY) return noWay != null ? noWay : gotAway(prey);
		if (state == HuntProgress.State.LOOK_AGAIN) look(prey);
		if (walk != null && walk.tick() != null) walk = null;
		return null;
	}

	private void look(Mob prey) {
		end = prey.blockPosition();
		Grid grid = Walking.around(player);
		Pos at = BlockSurroundings.pos(end);
		Ready ready = Walking.to(player, grid, Goal.at(at), otherwise);
		walk = ready.action();
		// From there they may reach it, as from the edge above a ledge, and it may come out of where it is.
		if (walk == null && !Pen.shutsIn(grid, at, Walking.place(player, grid))) walk = Walking.closer(player, grid, Goal.at(at));
		if (!progress.isCutOff(walk != null)) return;
		cutOff.add(prey);
		if (noWay == null) noWay = ready.answer();
	}

	private ToolResult gotAway(Mob prey) {
		return ToolResult.error(unfinished, "the " + MobSight.id(prey.getType()) + " got away; it is at " + BlockSurroundings.text(prey.blockPosition())
			+ ", and you are at " + BlockSurroundings.text(player.blockPosition()), "call " + tool + " again to go on after it");
	}
}
