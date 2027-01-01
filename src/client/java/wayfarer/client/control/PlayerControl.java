package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import wayfarer.client.mixin.JumpTimeAccessor;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.control.Control;
import wayfarer.core.hud.Phrase;
import wayfarer.core.others.OthersNews;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The one owner of the player's controls: runs one {@link Action} of the AI at a time. While it runs, the player's input
 * comes from the action; when it ends for any reason, the keyboard input is put back. Client thread only.
 */
public final class PlayerControl {
	/** The next step when only the user can change what the reason of an error names, for its hint. */
	public static final String ASK_USER = "ask the user to change that, then call it again";

	/**
	 * How a call to start an action went.
	 *
	 * @param answer    the reply when there is nothing to do (an error, or done already); otherwise null
	 * @param done      completes with the reply when the action ends, or exceptionally if the action has a bug
	 * @param maxTicks  the most game ticks the action can last, which are more once an {@link Aside} has taken the player for some; on any thread
	 * @param elsewhere what the answer would be from another place, when it can be different there; otherwise null
	 */
	public record Started(ToolResult answer, CompletableFuture<ToolResult> done, IntSupplier maxTicks, Elsewhere elsewhere) {
		public static Started answered(ToolResult answer) {
			return new Started(answer, null, () -> 0, null);
		}

		/** For what can be asked of any place, see {@link #refused(Hindrance, Supplier)}. */
		public static Started refused(Supplier<Hindrance> look) {
			return refused(look.get(), look);
		}

		/**
		 * The answer to a player who does not do it where they stand, or null when nothing keeps them from it.
		 *
		 * @param hindrance why not, or null
		 * @param look      the same for wherever they stand when it is asked. It only looks at the world
		 */
		public static Started refused(Hindrance hindrance, Supplier<Hindrance> look) {
			if (hindrance == null) return null;
			return new Started(hindrance.reply(), null, () -> 0, hindrance.at().isEmpty() ? null : new Elsewhere(hindrance, look));
		}
	}

	/**
	 * For what the player can perhaps do from another place.
	 *
	 * @param here why they do not where they stand
	 * @param look the same for where they stand when it is asked, or null when they would do it there
	 */
	public record Elsewhere(Hindrance here, Supplier<Hindrance> look) {
	}

	/**
	 * @param reacts whether the player does it by themselves, and not for a call of the AI
	 * @param waited for how many ticks it has waited for an {@link Aside}
	 */
	private record Active(Action action, LocalPlayer player, ClientInput keyboard, CompletableFuture<ToolResult> done,
		Future<?> cancelled, boolean reacts, AtomicInteger waited) {
	}

	/**
	 * What stands in for the player's keys for a tick.
	 *
	 * @param before what did so before, or the keyboard
	 */
	private record Rest(LocalPlayer player, ClientInput before, ClientInput input) {
	}

	private final Control control;
	private final List<Aside> asides;
	private final List<Reflex> reflexes;
	private final List<Aside> lastAsides;
	private final OffHand offHand;
	private final OthersNews others;
	private Active active;
	/** Whether the action winds up, because something has happened that the AI decides about first. */
	private boolean windsUp;
	/** What stands in for the keyboard now. */
	private ClientInput given;
	/** Set while an {@link Aside} has taken their keys, or null. */
	private Rest rest;
	/** Whether the keys were not only those of the keyboard in the last tick. */
	private boolean pressed;
	private final StayingPut staying = new StayingPut();

	/**
	 * Does nothing by itself until somebody calls {@link #tick}.
	 *
	 * @param control  checked every tick, so pausing stops the action at once
	 * @param asides   asked every tick before the reflexes, in this order
	 * @param reflexes asked every tick, so that the player does at once what cannot wait for the AI. The first one that has something to do goes
	 *                 first
	 * @param lastAsides like the others, but asked after the reflexes, for what the player does only when they do not react in another way
	 * @param offHand    goes on beside all of them
	 * @param others     asked every tick, so that long work winds up when something has happened to another player that the AI decides about
	 */
	public PlayerControl(Control control, List<Aside> asides, List<Reflex> reflexes, List<Aside> lastAsides, OffHand offHand, OthersNews others) {
		this.control = control;
		this.asides = asides;
		this.reflexes = reflexes;
		this.lastAsides = lastAsides;
		this.offHand = offHand;
		this.others = others;
	}

	/** What the player is doing for the AI or by themselves, to show it, or null while no action runs. */
	public Watchable watched() {
		return active == null ? null : active.action();
	}

	/** Whether the player does something for the AI or by themselves, or waits until it has thought, and nobody plays by hand. */
	boolean hasPlayer(Minecraft mc) {
		return active != null || isLeftToTheAi(mc);
	}

	/** Why no action can start now, or null if the player is alive in a world and free. Then they carry and wear what the action is to find. */
	public ToolResult unavailable() {
		endIfCancelled();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		// The next tick would end it.
		if (active != null && active.reacts() && mc.player.isDeadOrDying()) interrupt(Action.Interruption.DIED);
		if (active != null && !active.reacts()) return ToolResult.error(ErrorCode.BUSY, "already " + active.action().doing());
		if (mc.player.isDeadOrDying()) return ToolResult.error(ErrorCode.DEAD, "you are dead");
		ToolResult untold = reflexes.stream().map(Reflex::untold).filter(Objects::nonNull).findFirst().orElseGet(others::refusal);
		if (untold == null) offHand.release(mc.player);
		return untold;
	}

	/**
	 * The same for an action that breaks or places blocks, which some game modes do not let the player do.
	 *
	 * @param change what it does to blocks, such as {@code break}
	 */
	public ToolResult unavailableTo(String change) {
		ToolResult unavailable = unavailable();
		if (unavailable != null) return unavailable;
		GameType mode = Minecraft.getInstance().gameMode.getPlayerMode();
		return !mode.isBlockPlacingRestricted() ? null : ToolResult.error(ErrorCode.NOT_ALLOWED,
			"you cannot " + change + " blocks in " + mode.getName() + " mode", ASK_USER);
	}

	/** The same for one in which the player sneaks, which gets them off what they ride. */
	public ToolResult unavailableToSneakAnd(String change) {
		ToolResult unavailable = unavailableTo(change);
		LocalPlayer player = Minecraft.getInstance().player;
		if (unavailable != null || !player.isPassenger()) return unavailable;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, Riding.doing(player) + ", and would get off to " + change + " a block", Riding.hint(player));
	}

	/**
	 * Like {@link #unavailable} for an action that spectators cannot do either.
	 *
	 * @param what such as {@code change what you wear}
	 */
	public ToolResult unavailableToSpectators(String what) {
		ToolResult unavailable = unavailable();
		if (unavailable != null || !Minecraft.getInstance().player.isSpectator()) return unavailable;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "you cannot " + what + " in spectator mode", ASK_USER);
	}

	/** Starts the action as below if there is one, or answers the reply why there is none. */
	public Started start(LocalPlayer player, Ready ready, Future<?> cancelled) {
		return ready.action() == null ? Started.answered(ready.answer()) : start(player, ready.action(), cancelled);
	}

	/**
	 * Hands the player over to {@code action} until it ends; only when nothing is {@link #unavailable}, or nothing but a living player
	 * for an action that {@link Action#outlasts} death. Long work does not begin while something has happened that the AI decides about and does not know of yet.
	 *
	 * @param cancelled is done, on whatever thread, as soon as nobody waits for the action any more. Looked at here and before
	 *                  every tick of the action, so that it does nothing after that.
	 */
	public Started start(LocalPlayer player, Action action, Future<?> cancelled) {
		if (active != null) throw new IllegalStateException("already " + active.action().doing());
		if (cancelled.isDone()) return Started.answered(action.interrupted(Action.Interruption.CANCELLED));
		if (others.isUntold() && action.windsUp()) return Started.answered(others.notBegun(action.doing()));
		int most = action.maxTicks();
		CompletableFuture<ToolResult> done = handOver(player, action, cancelled, false);
		AtomicInteger waited = active.waited();
		// The AI does not wait longer than for the longest call.
		return new Started(null, done, () -> Math.max(most, Math.min(most + waited.get(), WaitLimits.LONGEST_CALL)), null);
	}

	private CompletableFuture<ToolResult> handOver(LocalPlayer player, Action action, Future<?> cancelled, boolean reacts) {
		goOnAfterAnAside();
		control.lastMove().forget();
		active = new Active(action, player, StayingInput.keyboard(player.input), new CompletableFuture<>(), cancelled, reacts, new AtomicInteger());
		windsUp = false;
		given = action.input();
		player.input = given;
		return active.done();
	}

	/** Lets the player do by themselves what they have to at once, in place of what the AI does or while it thinks. */
	private void react(LocalPlayer player) {
		if (player.isDeadOrDying()) return;
		for (Reflex reflex : reflexes) {
			if (active != null && active.action().outlasts(reflex.why())) continue;
			Action reaction = reflex.react(player, active == null ? null : active.action().toward());
			if (reaction == null) continue;
			if (active != null) interrupt(reflex.why());
			handOver(player, reaction, new CompletableFuture<>(), true).whenComplete(reflex::ended);
			return;
		}
	}

	/**
	 * Whether the AI has only stopped to think, so that nobody else moves the player. Design choice: whoever sits at the keyboard comes first,
	 * and gets the player with any key that moves them or hits. Cost: mobs hurt the player while such a key is held. A screen does not count: mobs
	 * go on behind it, unless the game is paused. Cost: the player walks while somebody reads or sorts items.
	 */
	private boolean isLeftToTheAi(Minecraft mc) {
		if (!control.plays() || mc.player.isSleeping() || mc.player.isUsingItem() && !((UseKey) mc).wayfarer$hasBegun()) return false;
		Input keys = StayingInput.keyboard(mc.player.input).keyPresses;
		return !(keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump() || mc.options.keyAttack.isDown());
	}

	private void endIfCancelled() {
		if (active != null && active.cancelled().isDone()) interrupt(Action.Interruption.CANCELLED);
	}

	/**
	 * To be called at the start of every client tick, so that this tick plays what the action decided: a mouse movement since the last one does
	 * not turn the player away from what the action looks at.
	 */
	public void tick(Minecraft mc) {
		act(mc);
		if (mc.player == null) return;
		// An aside has put its own keys in place of theirs, and takes those away again, so nothing may come between.
		if (active != null) staying.whileActing();
		else if (rest == null) staying.tick(mc.player, isLeftToTheAi(mc));
		boolean presses = active != null || rest != null || mc.player.input instanceof StayingInput;
		if (presses || pressed) forgetJump(mc.player);
		pressed = presses;
	}

	/**
	 * Only one who presses the key twice themselves means to take off. Measured: without this, 6 of 12 walks out of water in creative mode took off,
	 * because the player had just pressed jump there to stay at the surface.
	 */
	private static void forgetJump(LocalPlayer player) {
		((JumpTimeAccessor) player).wayfarer$setJumpTriggerTime(0);
	}

	private void act(Minecraft mc) {
		goOnAfterAnAside();
		endIfCancelled();
		if (!mc.isPaused()) control.playing().tick(active != null && !active.reacts());
		if (mc.player == null) offHand.forget();
		else if (!mc.isPaused()) shows(offHand.tick(mc.player, active == null ? null : active.action(), !control.paused() && hasPlayer(mc)));
		if (active == null && mc.player != null && !mc.isPaused() && isLeftToTheAi(mc) && !isTaken(mc.player, asides)) {
			react(mc.player);
			if (active == null) isTaken(mc.player, lastAsides);
		}
		if (active == null) return;
		if (mc.player == null) {
			interrupt(Action.Interruption.LEFT_WORLD);
		} else if (mc.player != active.player() && !active.action().outlasts(Action.Interruption.RESPAWNED)) {
			interrupt(Action.Interruption.RESPAWNED);
		} else if (control.paused()) {
			interrupt(Action.Interruption.PAUSED);
		} else if (mc.player.isDeadOrDying() && !active.action().outlasts(Action.Interruption.DIED)) {
			interrupt(Action.Interruption.DIED);
		} else if (!mc.isPaused()) { // in a paused singleplayer game the client still ticks, but the player cannot move
			if (isTaken(mc.player, asides)) {
				active.waited().incrementAndGet();
				return;
			}
			react(mc.player);
			if (isTaken(mc.player, lastAsides)) {
				active.waited().incrementAndGet();
				return;
			}
			ToolResult result;
			try {
				windUp();
				result = active.action().tick();
			} catch (RuntimeException e) {
				// A bug in the action: thrown on from here it would crash the player's game, so only the call fails.
				endBefore().completeExceptionally(e);
				return;
			}
			if (result != null) {
				ToolResult reply = windsUp ? others.explain(result) : result;
				end().complete(reply);
			} else {
				shows(active.action().quickMove());
				if (active.player().input != given) return;
				given = active.action().input();
				active.player().input = given;
			}
		}
	}

	/** Lets long work end as soon as nothing of it is left half done, when something has happened that the AI decides about. */
	private void windUp() {
		if (active.reacts() || !others.isUntold() || !active.action().windsUp()) return;
		others.endsWork();
		windsUp = true;
	}

	/** @param move what the player does in this tick that takes only a moment, or null */
	private void shows(Phrase move) {
		if (move != null) control.moves(move);
	}

	/** Whether one of these takes the player in this tick, in which the action gets none. */
	private boolean isTaken(LocalPlayer player, List<Aside> asides) {
		if (player.isDeadOrDying()) return false;
		for (Aside aside : asides) {
			Aside.Taken taken = aside.takes(player, active == null ? null : active.action());
			if (taken == Aside.Taken.NO) continue;
			shows(aside.quickMove());
			// While the AI thinks nobody presses anything, or it would not come to this.
			if (active == null ? taken != Aside.Taken.STANDING : player.input == given) {
				rest = new Rest(player, player.input, taken == Aside.Taken.MOVING ? aside.input()
					: new RestInput(taken == Aside.Taken.SNEAKING || player.input.keyPresses.shift()));
				player.input = rest.input();
			}
			return true;
		}
		return false;
	}

	private void goOnAfterAnAside() {
		if (rest == null) return;
		if (rest.player().input == rest.input()) rest.player().input = rest.before();
		rest = null;
		if (active != null) active.action().afterAnAside();
	}

	private void interrupt(Action.Interruption why) {
		ToolResult result;
		try {
			result = active.action().interrupted(why);
		} catch (RuntimeException e) {
			// As in a tick of it.
			endBefore().completeExceptionally(e);
			return;
		}
		endBefore().complete(result);
	}

	/** The same for an action that ends before it is through with its work, also with winding up. */
	private CompletableFuture<ToolResult> endBefore() {
		if (windsUp) others.endsOtherwise();
		return end();
	}

	/** Gives the player's movement back to the keyboard and answers where the caller waits for the reply. */
	private CompletableFuture<ToolResult> end() {
		goOnAfterAnAside();
		Active ended = active;
		active = null;
		control.lastMove().forget();
		if (ended.player().input == given) ended.player().input = ended.keyboard();
		return ended.done();
	}
}
