package wayfarer.client.escaping;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.Action;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.escaping.EscapeProgress;
import wayfarer.core.escaping.EscapeProgress.Next;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Locale;

/** The player gets out of lava, away from its edge, and out of the fire if they can. Nobody waits for the reply, so that is the line of news about it. */
final class Escape implements Action {
	private final LocalPlayer player;
	private final EscapeProgress progress;
	private final Dousing dousing;
	/** What they are doing of it now, and how. */
	private Next now = Next.ASHORE;
	private Action part;

	/**
	 * @param progress has said that they swim ashore first
	 * @param ashore   the way there
	 */
	Escape(LocalPlayer player, EscapeProgress progress, Action ashore) {
		this.player = player;
		this.progress = progress;
		dousing = new Dousing(player);
		part = ashore;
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
		return part.input();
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
		boolean over = part.tick() != null || now == Next.BATHE && !Dousing.burns(player);
		return over ? next() : null;
	}

	/** Begins what comes next, or answers the reply when that is nothing. */
	private ToolResult next() {
		now = progress.next(player.isInLava(), Dousing.burns(player));
		part = switch (now) {
			case ASHORE -> Shore.ashore(player).walk();
			case AWAY -> Shore.away(player).walk();
			case POUR -> dousing.pour();
			case TAKE_BACK -> dousing.takeBack();
			case BATHE -> Shore.toWater(player).walk();
			case OUT, STUCK -> null;
		};
		if (part != null) return null;
		return switch (now) {
			case ASHORE -> over("no_shore");
			case STUCK -> over("stuck");
			case OUT -> over(null);
			// What is not possible, such as to pour without a bucket, is left out.
			case AWAY, POUR, TAKE_BACK, BATHE -> next();
		};
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return over(why.name().toLowerCase(Locale.ROOT));
	}

	/** @param stopped why it is over although the player is not out, or null */
	private ToolResult over(String stopped) {
		BlockPos poured = dousing.left();
		return ToolResult.ok(Kv.of("in_lava").put("out", stopped == null ? true : null).put("stopped", stopped)
			.put("pos", Coords.block(player.getX(), player.getY(), player.getZ())).put("health", player.getHealth())
			.put("burning", Dousing.burns(player) ? true : null).put("poured", poured == null ? null : BlockSurroundings.text(poured)));
	}
}
