package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.BarterRules;

import java.util.concurrent.Future;

/** Barters with the piglins around the player. Client thread only. */
public final class Bartering {
	private final PlayerControl control;

	public Bartering(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can barter where they stand, and starts it until {@code cancelled} is done.
	 *
	 * @param count how many ingots to give, or null for one
	 */
	public Started start(Integer count, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("barter");
		if (unavailable != null) return Started.answered(unavailable);
		ToolResult wrong = BarterRules.count(count);
		if (wrong != null) return Started.answered(wrong);
		GivingGold action = new GivingGold(Minecraft.getInstance().player, count == null ? 1 : count);
		ToolResult end = action.end();
		Started refused = end != null ? Started.answered(end) : action.find().refusal(action::find);
		return refused != null ? refused : control.start(Minecraft.getInstance().player, action, cancelled);
	}
}
