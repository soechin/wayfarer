package wayfarer.client.escaping;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.Wayfarer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Reflex;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.Reaction;
import wayfarer.core.control.ReflexNews;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.escaping.EscapeProgress;
import wayfarer.core.escaping.EscapeTries;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.ErrorCode;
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
	private final ReflexNews news;
	private final EscapeTries tries = new EscapeTries(LEFT_ALONE);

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
			tries.out(PlayerMotion.inTheAir(player));
			return null;
		}
		long now = player.level().getGameTime();
		if (!tries.looks(now)) return null;
		if (!Shore.isKnown(player)) return null;
		Escape escape = new Escape(player);
		if (!escape.begins()) {
			tries.inVain(now);
			news.tell(Kv.of("in_lava").put("way_out", false).quote("hint", ErrorCode.IN_LAVA.hint()).toString());
			return null;
		}
		tries.begin();
		news.begin(Reaction.escape());
		return escape;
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
