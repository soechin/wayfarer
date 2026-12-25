package wayfarer.client.escaping;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.core.escaping.EscapeProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Locale;

/** The player gets out of lava and away from its edge. Nobody waits for the reply, so that is the line of news about it. */
final class Escape implements Action {
	private final LocalPlayer player;
	private final EscapeProgress progress;
	/** The part of the way that they are on. */
	private Action walk;

	/**
	 * @param progress has said that they swim ashore first
	 * @param ashore   the way there
	 */
	Escape(LocalPlayer player, EscapeProgress progress, Action ashore) {
		this.player = player;
		this.progress = progress;
		walk = ashore;
	}

	@Override
	public String doing() {
		return "getting out of lava";
	}

	@Override
	public Phrase title() {
		return HudText.LEAVING_LAVA.of();
	}

	@Override
	public ClientInput input() {
		return walk.input();
	}

	/** Nobody waits for it. */
	@Override
	public int maxTicks() {
		return Integer.MAX_VALUE;
	}

	/** Lava hurts more than a mob. */
	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.IN_LAVA || why == Interruption.ATTACKED;
	}

	@Override
	public ToolResult tick() {
		if (walk.tick() == null) return null;
		return switch (progress.next(player.isInLava())) {
			case ASHORE -> goOn(Shore.ashore(player), "no_shore");
			case AWAY -> goOn(Shore.away(player), null);
			case OUT -> over(null);
			case STUCK -> over("stuck");
		};
	}

	/** Goes on along the way, or answers the reply when there is none. */
	private ToolResult goOn(Shore.Way way, String otherwise) {
		if (way.walk() == null) return over(otherwise);
		walk = way.walk();
		return null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return over(why.name().toLowerCase(Locale.ROOT));
	}

	/** @param stopped why it is over although the player is not out, or null */
	private ToolResult over(String stopped) {
		return ToolResult.ok(Kv.of("in_lava").put("out", stopped == null ? true : null).put("stopped", stopped)
			.put("pos", Coords.block(player.getX(), player.getY(), player.getZ())).put("health", player.getHealth())
			.put("burning", player.isOnFire() ? true : null));
	}
}
