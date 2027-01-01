package wayfarer.client.nav;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.WalkInput;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.StepDown;

/** Takes a player down from something that is no floor to walk on, or whose edge holds them above one, see {@link StepDown}. Client thread only. */
public final class SteppingDown {
	/** Design choice: whoever is not down by then does not get there. Derived: a block at a walk and a fall of 3 take less than a second. Cost: they stay up there. */
	private static final int MAX_TICKS = 2 * WaitLimits.SECOND;

	private final WalkInput input = new WalkInput();
	/** Where to, or null while they need not. */
	private Pos to;
	private int ticks;

	/**
	 * Whether the player stands on such a thing and gets down from it.
	 *
	 * @param grid the world as they want to go on in it from there
	 */
	static boolean isNeeded(LocalPlayer player, Grid grid) {
		if (!player.onGround() || player.isInWater()) return false;
		return !grid.holds(Walking.place(player, grid), player.getY()) && from(player, grid) != null;
	}

	/** Vanilla: a few creatures hold up whoever is above them, and nobody gets into them, such as a shulker ({@code Entity.canBeCollidedWith}). The grid knows only blocks. */
	private static Pos from(LocalPlayer player, Grid grid) {
		return StepDown.from(grid, PlayerMotion.of(player), pos -> !player.level().noEntityCollision(player,
			player.getDimensions(player.getPose()).makeBoundingBox(pos.x() + 0.5, grid.floor(pos), pos.z() + 0.5)));
	}

	/** Presses the keys to get down. */
	public WalkInput input() {
		return input;
	}

	/** Whether the player has to do that now, and turns that way. To be asked in every tick. */
	public boolean goesOn(LocalPlayer player) {
		return goesOn(player, Walking.around(player));
	}

	/** The same in that world. */
	boolean goesOn(LocalPlayer player, Grid grid) {
		if (ticks >= MAX_TICKS || to == null && !isNeeded(player, grid)) return false;
		Motion motion = PlayerMotion.of(player);
		if (to == null) to = from(player, grid);
		if (StepDown.isDown(grid, motion, to)) {
			to = null;
			ticks = 0;
			return false;
		}
		ticks++;
		player.setYRot(StepDown.yaw(motion, to));
		input.set(Keys.FORWARD, false, false);
		return true;
	}
}
