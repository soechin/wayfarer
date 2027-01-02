package wayfarer.client.nav;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Astray;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.function.Supplier;

/**
 * A walk that begins anew from where the player is when they have stepped aside on it and do not get back to the route, see {@link Astray}. For the tools that open no
 * doors; the others take a {@code DoorWalk}.
 */
public final class WalkingOn implements Action {
	private final LocalPlayer player;
	private final Supplier<Ready> look;
	private final Astray astray = new Astray();
	/** Those of the first walk. There is time for another one, because each step may take 10 times as long as it does. */
	private final int maxTicks;
	private Action walk;
	private int ticks;

	private WalkingOn(LocalPlayer player, Supplier<Ready> look, Action walk) {
		this.player = player;
		this.look = look;
		this.walk = walk;
		maxTicks = walk.maxTicks();
	}

	/** @param look finds the walk from where the player is then, or why there is none */
	public static Ready ready(LocalPlayer player, Supplier<Ready> look) {
		Ready first = look.get();
		return first.action() == null ? first : Ready.to(new WalkingOn(player, look, first.action()));
	}

	@Override
	public String doing() {
		return walk.doing();
	}

	@Override
	public Phrase title() {
		return walk.title();
	}

	@Override
	public Way way() {
		return walk.way();
	}

	@Override
	public ClientInput input() {
		return walk.input();
	}

	@Override
	public int maxTicks() {
		return maxTicks;
	}

	@Override
	public void afterAnAside() {
		astray.steppedAside(walk.way().done());
	}

	@Override
	public ToolResult tick() {
		ToolResult result = walk.tick();
		if (++ticks >= maxTicks && result == null) {
			return ToolResult.error(ErrorCode.STUCK, "still on the way to " + Walking.text(walk.toward()) + " after " + maxTicks / WaitLimits.SECOND
				+ " seconds, because you had to step aside; stopped at " + Walking.here(player));
		}
		if (result == null || result.ok() || !astray.looksAgain(walk.way().done())) return result;
		Ready again = look.get();
		if (again.action() == null) return again.answer().adding("; stopped at " + Walking.here(player));
		walk = again.action();
		astray.isBack();
		return null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return walk.interrupted(why);
	}
}
