package wayfarer.client.fishing;

import net.minecraft.client.Minecraft;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.core.fishing.FishRules;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Fishes with a rod that the player carries, one {@link FishingTrip} at a time. Client thread only. */
public final class Fishing {
	private final PlayerControl control;

	public Fishing(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the player can fish where they stand, and starts it until {@code cancelled} is done.
	 *
	 * @param count how many catches are wanted, or null for one
	 */
	public Started start(Integer count, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("fish");
		if (unavailable != null) return Started.answered(unavailable);
		ToolResult wrong = FishRules.count(count);
		if (wrong != null) return Started.answered(wrong);
		FishingTrip trip = new FishingTrip(Minecraft.getInstance().player, count == null ? 1 : count);
		ToolResult answer = trip.prepare();
		return answer != null ? Started.answered(answer) : control.start(Minecraft.getInstance().player, trip, cancelled);
	}
}
