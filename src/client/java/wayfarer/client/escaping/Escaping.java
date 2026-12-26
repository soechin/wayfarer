package wayfarer.client.escaping;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.Wayfarer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Reflex;
import wayfarer.client.nav.Walking;
import wayfarer.core.control.Reaction;
import wayfarer.core.control.ReflexNews;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.escaping.EscapeProgress;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/**
 * Lets the player get out of lava by themselves. Measured without armor: it kills within about 3 seconds, and when the way out is one block long, half
 * a second of doing nothing costs 6 health more. An AI needs seconds to answer. Client thread only.
 */
public final class Escaping implements Reflex {
	/**
	 * Design choice: how long after trying in vain the player does not try again, so that an AI with a potion against fire can do something about
	 * it. Cost: a way out that opens meanwhile is not taken before that.
	 */
	public static final int LEFT_ALONE = 10 * WaitLimits.SECOND;
	/** The hint in the line of news when there is no shore. The potion comes first, because it is what keeps the player alive meanwhile. */
	static final String WITHOUT_A_SHORE = "when you carry a potion with kind=fire_resistance, call eat with potion[fire_resistance] first; then "
		+ Walking.LOWER_THE_EDGE;

	private final ReflexNews news;
	/** Whether the player has tried since they got into the lava, or looked for a way in vain. */
	private boolean tried;
	/** The game time from which on they try again. */
	private long nextTry;

	public Escaping(ReflexNews news) {
		this.news = news;
	}

	@Override
	public Action.Interruption why() {
		return Action.Interruption.IN_LAVA;
	}

	@Override
	public Action react(LocalPlayer player, Goal toward) {
		if (!EscapeProgress.leaves(player.isInLava(), player.isPassenger(), player.getAbilities().flying)) {
			tried = false;
			nextTry = 0;
			return null;
		}
		long now = player.level().getGameTime();
		if (tried) nextTry = now + LEFT_ALONE;
		tried = false;
		if (now < nextTry) return null;
		Shore.Way way = Shore.ashore(player);
		tried = way.walk() != null || way.none();
		if (way.none()) news.tell(Kv.of("in_lava").put("way_out", false).quote("hint", WITHOUT_A_SHORE).toString());
		if (way.walk() == null) return null;
		EscapeProgress progress = new EscapeProgress();
		progress.next(true, true, false);
		news.begin(Reaction.escape());
		return new Escape(player, progress, way.walk());
	}

	@Override
	public void ended(ToolResult reply, Throwable bug) {
		if (bug != null) Wayfarer.LOGGER.error("The player stopped getting out of lava", bug);
		news.over(bug == null ? reply.text() : Kv.of("in_lava").put("stopped", "error").toString());
	}

	@Override
	public ToolResult untold() {
		return news.refusal();
	}
}
