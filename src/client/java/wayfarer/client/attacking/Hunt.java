package wayfarer.client.attacking;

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
final class Hunt {
	/**
	 * The hint when there is no way to any of them. Design choice: what is cut off is likely an animal in a fence, which may belong to the user, and the
	 * usual hint would lead the AI in to it. Cost: it also asks for one that only stands on a ledge.
	 */
	private static final String TO_OTHERS = "go to others, which get_surroundings lists also farther away, and call attack there; when there are none, ask"
		+ " the user first, because this one may be the user's in a fence; when the user agrees, open the fence gate with switch_block, go in with goto,"
		+ " then call attack again";

	private final LocalPlayer player;
	private final HuntProgress progress = new HuntProgress();
	private final Set<Mob> cutOff = new HashSet<>();
	/** Why there is no way to the first of these, which was the nearest, or null. */
	private ToolResult noWay;
	/** The walk to where the animal was when the player looked last, or null. */
	private Action walk;
	private BlockPos end;

	Hunt(LocalPlayer player) {
		this.player = player;
	}

	/** Those that the player has found no way to. */
	Set<Mob> cutOff() {
		return cutOff;
	}

	/** Why there is no way to one of them, or null when there are none. */
	ToolResult noWay() {
		return noWay;
	}

	/** Presses the keys to walk, or null while the player stands. */
	ClientInput input() {
		return walk == null ? null : walk.input();
	}

	/** Stands still, because something is in reach. */
	void rest() {
		walk = null;
	}

	/** Goes on toward the animal; answers why the hunt is over, or null. */
	ToolResult tick(Mob prey) {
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
		Ready ready = Walking.to(player, grid, Goal.at(at), TO_OTHERS);
		walk = ready.action();
		// From there they may reach it, as from the edge above a ledge, and it may come out of where it is.
		if (walk == null && !Pen.shutsIn(grid, at, Walking.place(player, grid))) walk = Walking.closer(player, grid, Goal.at(at));
		if (!progress.isCutOff(walk != null)) return;
		cutOff.add(prey);
		if (noWay == null) noWay = ready.answer();
	}

	private ToolResult gotAway(Mob prey) {
		return ToolResult.error(ErrorCode.NOT_KILLED, "the " + MobSight.id(prey.getType()) + " got away; it is at " + BlockSurroundings.text(prey.blockPosition())
			+ ", and you are at " + BlockSurroundings.text(player.blockPosition()), "call attack again to go on after it");
	}
}
