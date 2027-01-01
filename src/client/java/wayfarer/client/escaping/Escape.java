package wayfarer.client.escaping;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import wayfarer.client.control.Action;
import wayfarer.client.control.RestInput;
import wayfarer.client.eating.Eating;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Health;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.escaping.EscapeProgress;
import wayfarer.core.escaping.EscapeProgress.Next;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;

/** The player gets out of lava, away from its edge, and out of the fire if they can. Nobody waits for the reply, so that is the line of news about it. */
final class Escape implements Action {
	private static final String NO_SHORE = "no_shore";
	private static final String TAKE_BACK = "your water still lies at poured=: take it back by calling use with bucket there";
	private final LocalPlayer player;
	private final EscapeProgress progress = new EscapeProgress();
	private final Dousing dousing;
	/** For when they do nothing of it. */
	private final ClientInput rest = new RestInput();
	/** What they are doing of it now. */
	private Next now;
	/** How they do it, or null while they are in the air. */
	private Action part;
	/** What they can have now against the lava or against what the fire takes, or null. */
	private Eating.Healing healing;
	private final List<String> ate = new ArrayList<>();
	private int dug;
	/** How many ticks they have been in the air without doing anything. */
	private int airborne;

	/** For a player who is in lava. */
	Escape(LocalPlayer player) {
		this.player = player;
		dousing = new Dousing(player);
	}

	/** Begins with the first part; answers whether there is anything that they can do. */
	boolean begins() {
		return next() == null;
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
		return part == null ? rest : part.input();
	}

	/** Nobody waits for it. */
	@Override
	public int maxTicks() {
		return Integer.MAX_VALUE;
	}

	/** Lava hurts more than a mob or the breath of the ender dragon. */
	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.IN_LAVA || why == Interruption.IN_BREATH || why == Interruption.ATTACKED;
	}

	@Override
	public ToolResult tick() {
		progress.tick(player.isInLava());
		if (part != null) {
			boolean over = now == Next.BATHE && !Dousing.burns(player) || now == Next.EAT && player.isInLava();
			ToolResult result = over ? part.interrupted(Interruption.IN_LAVA) : part.tick();
			if (result == null) return null;
			if ((now == Next.EAT || now == Next.DRINK) && result.ok()) ate.add(healing.name());
			countDug();
			part = null;
		}
		// Who has only bobbed up out of the lava is not out of it, and falls back to where a way can begin.
		boolean inTheAir = player.isInLava() ? !Shore.isKnown(player) : PlayerMotion.inTheAir(player);
		airborne = inTheAir ? airborne + 1 : 0;
		return airborne > 0 && airborne <= WaitLimits.LANDING ? null : next();
	}

	/** Begins what comes next, or answers the reply when that is nothing. */
	private ToolResult next() {
		Shore.Way ashore = player.isInLava() ? Shore.ashore(player) : null;
		healing = ashore == null ? Eating.healing(player, progress.loses()) : Eating.againstLava(player);
		now = ashore == null ? progress.ashore(Dousing.burns(player), healing != null)
			: progress.inLava(ashore.walk() == null ? EscapeProgress.NO_SHORE : ashore.steps());
		part = switch (now) {
			case DRINK -> healing == null ? null : healing.meal();
			case DIG -> Breach.of(player);
			case ASHORE -> ashore.walk();
			case AWAY -> Shore.away(player).walk();
			case POUR -> dousing.pour();
			case TAKE_BACK -> dousing.takeBack();
			case BATHE -> Shore.toWater(player, this::isWorthIt).walk();
			case EAT -> healing.meal();
			case OUT, STUCK -> null;
		};
		if (part != null) return null;
		return switch (now) {
			case ASHORE, DIG -> over(NO_SHORE);
			case STUCK -> over("stuck");
			case OUT -> over(null);
			// What is not possible, such as to pour without a bucket, is left out.
			case DRINK, AWAY, POUR, TAKE_BACK, BATHE, EAT -> next();
		};
	}

	private void countDug() {
		if (part instanceof Breach breach) dug += breach.dug();
	}

	/** Whether they go into water so many steps away now. If they would not get there, they eat first, and without food they try. */
	private boolean isWorthIt(int steps) {
		return healing == null || EscapeProgress.reaches(steps, Health.left(player));
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		// It lets go of the keys.
		if (part != null) part.interrupted(why);
		countDug();
		return over(why.word(player));
	}

	/** @param stopped why it is over although the player is not out, or null */
	private ToolResult over(String stopped) {
		boolean here = !Interruption.OTHER_DIMENSION.equals(stopped);
		BlockPos poured = here ? dousing.left() : null;
		return ToolResult.ok(Kv.of("in_lava").put("out", stopped == null ? true : null).put("stopped", stopped)
			.put("pos", here ? Coords.block(player.getX(), player.getY(), player.getZ()) : null).put("health", player.getHealth())
			.put("burning", Dousing.burns(player) ? true : null)
			.put("dug", dug > 0 ? dug : null).put("ate", ate.isEmpty() ? null : String.join(",", ate)).put("poured", poured == null ? null : BlockSurroundings.text(poured))
			.quote("hint", NO_SHORE.equals(stopped) ? ErrorCode.IN_LAVA.hint() : poured != null && player.isAlive() && !player.isInLava() ? TAKE_BACK : null));
	}
}
