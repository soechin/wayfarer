package wayfarer.client.escaping;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.Action;
import wayfarer.client.eating.Eating;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Health;
import wayfarer.core.escaping.EscapeProgress;
import wayfarer.core.escaping.EscapeProgress.Next;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;

/** The player gets out of lava, away from its edge, and out of the fire if they can. Nobody waits for the reply, so that is the line of news about it. */
final class Escape implements Action {
	private static final String NO_SHORE = "no_shore";
	private final LocalPlayer player;
	private final EscapeProgress progress;
	private final Dousing dousing;
	/** What they are doing of it now, and how. */
	private Next now = Next.ASHORE;
	private Action part;
	/** What they can have now against what the fire takes, or null. */
	private Eating.Healing healing;
	private final List<String> ate = new ArrayList<>();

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
		progress.tick(player.isInLava());
		boolean over = now == Next.BATHE && !Dousing.burns(player) || now == Next.EAT && player.isInLava();
		ToolResult result = over ? part.interrupted(Interruption.IN_LAVA) : part.tick();
		if (result == null) return null;
		if (now == Next.EAT && result.ok()) ate.add(healing.name());
		return next();
	}

	/** Begins what comes next, or answers the reply when that is nothing. */
	private ToolResult next() {
		healing = Eating.healing(player, progress.loses());
		now = progress.next(player.isInLava(), Dousing.burns(player), healing != null);
		part = switch (now) {
			case ASHORE -> Shore.ashore(player).walk();
			case AWAY -> Shore.away(player).walk();
			case POUR -> dousing.pour();
			case TAKE_BACK -> dousing.takeBack();
			case BATHE -> Shore.toWater(player, this::isWorthIt).walk();
			case EAT -> healing.meal();
			case OUT, STUCK -> null;
		};
		if (part != null) return null;
		return switch (now) {
			case ASHORE -> over(NO_SHORE);
			case STUCK -> over("stuck");
			case OUT -> over(null);
			// What is not possible, such as to pour without a bucket, is left out.
			case AWAY, POUR, TAKE_BACK, BATHE, EAT -> next();
		};
	}

	/** Whether they go into water so many steps away now. If they would not get there, they eat first, and without food they try. */
	private boolean isWorthIt(int steps) {
		return healing == null || EscapeProgress.reaches(steps, Health.left(player));
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		// It lets go of the keys.
		part.interrupted(why);
		return over(why.word(player));
	}

	/** @param stopped why it is over although the player is not out, or null */
	private ToolResult over(String stopped) {
		boolean here = !Interruption.OTHER_DIMENSION.equals(stopped);
		BlockPos poured = here ? dousing.left() : null;
		return ToolResult.ok(Kv.of("in_lava").put("out", stopped == null ? true : null).put("stopped", stopped)
			.put("pos", here ? Coords.block(player.getX(), player.getY(), player.getZ()) : null).put("health", player.getHealth())
			.put("burning", Dousing.burns(player) ? true : null)
			.put("ate", ate.isEmpty() ? null : String.join(",", ate)).put("poured", poured == null ? null : BlockSurroundings.text(poured))
			.quote("hint", NO_SHORE.equals(stopped) ? Escaping.WITHOUT_A_SHORE : null));
	}
}
