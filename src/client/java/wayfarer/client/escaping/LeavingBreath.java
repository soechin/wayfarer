package wayfarer.client.escaping;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.Wayfarer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Reflex;
import wayfarer.client.world.Breath;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.Reaction;
import wayfarer.core.control.ReflexNews;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.escaping.EscapeProgress;
import wayfarer.core.escaping.EscapeTries;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.ToolResult;

/**
 * Lets the player walk out of the breath of the ender dragon by themselves. Vanilla: it takes up to 6 health a second whatever they wear, so 4 seconds kill them. An
 * AI needs longer than that to answer. Client thread only.
 */
public final class LeavingBreath implements Reflex {
	/** Design choice: how long after they have found no way out they do not look again, because to look takes a part of a tick. Cost: a second in the breath. */
	private static final int LEFT_ALONE = WaitLimits.SECOND;
	private final ReflexNews news;
	private final EscapeTries tries = new EscapeTries(LEFT_ALONE);
	/** Whether the AI knows that there is no way out of where they are. */
	private boolean told;

	public LeavingBreath(ReflexNews news) {
		this.news = news;
	}

	@Override
	public Action.Interruption why() {
		return Action.Interruption.IN_BREATH;
	}

	@Override
	public Action react(LocalPlayer player, Goal toward) {
		if (player.getAbilities().invulnerable || !EscapeProgress.leaves(Breath.hurts(player), player.isPassenger(), player.getAbilities().flying)) {
			tries.out(false);
			told = false;
			return null;
		}
		long now = player.level().getGameTime();
		if (PlayerMotion.inTheAir(player) || !tries.looks(now)) return null;
		OutOfBreath out = new OutOfBreath(player);
		if (!out.begins()) {
			tries.inVain(now);
			if (!told) news.tell(OutOfBreath.told().put("way_out", false).quote("hint", "get out of the breath with make_path").toString());
			told = true;
			return null;
		}
		tries.begin();
		news.begin(Reaction.leaveBreath());
		return out;
	}

	@Override
	public void ended(ToolResult reply, Throwable bug) {
		if (bug != null) Wayfarer.LOGGER.error("The player stopped getting out of dragon's breath", bug);
		news.over(bug == null ? reply.text() : OutOfBreath.told().put("stopped", "error").toString());
	}

	@Override
	public ToolResult untold() {
		return news.refusal();
	}
}
