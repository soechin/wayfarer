package wayfarer.client.nav;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.WalkInput;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

/**
 * Lets a player in the air come down, because nobody can tell yet where their way begins. The reply then says no more than that, so what they are
 * to do needs another start from there, see {@link #isDown}.
 */
public final class Landing implements Action {
	/** The reply when they are down. It is not for the AI. */
	private static final ToolResult DOWN = ToolResult.ok("landed");
	/**
	 * Design choice: in this time a player falls about 100 blocks (derived as in {@code Body.fallTicks}), and few falls are longer. Cost: one who does not
	 * come down by then, such as one who flies or falls slowly, hears only then that there is no way.
	 */
	private static final int MAX_TICKS = 3 * WaitLimits.SECOND;

	private final LocalPlayer player;
	private final Goal goal;
	private final String doing;
	private final Phrase title;
	private final WalkInput input = new WalkInput();
	private int ticks;

	/**
	 * @param goal  see {@link #toward}, for what they are to do from there; or null
	 * @param doing what they are doing for that, see {@link #doing}
	 * @param title the same for the screen, see {@link #title}
	 */
	public Landing(LocalPlayer player, Goal goal, String doing, Phrase title) {
		this.player = player;
		this.goal = goal;
		this.doing = doing;
		this.title = title;
	}

	/** Whether the player is in the air, too high above the floor to walk and beside or above the water rather than in it. */
	public static boolean isNeeded(LocalPlayer player) {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		return !player.onGround() && !grid.swims(place) && !grid.standable(place);
	}

	/** Whether that is the reply after which the player has only come down. On any thread. */
	public static boolean isDown(ToolResult reply) {
		return reply.equals(DOWN);
	}

	@Override
	public String doing() {
		return doing;
	}

	@Override
	public Phrase title() {
		return title;
	}

	@Override
	public Goal toward() {
		return goal;
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		if (!isNeeded(player)) return DOWN;
		if (++ticks >= MAX_TICKS) return Walking.notStanding(player, "");
		// A part of the body can still be in a waterfall. Jump, which keeps a player at the surface elsewhere, would take them up along it.
		if (player.isInWater()) input.dive();
		else input.set(Keys.NONE, false, false);
		return null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return Walking.interrupted(player, why);
	}
}
