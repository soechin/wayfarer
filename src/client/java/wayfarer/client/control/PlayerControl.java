package wayfarer.client.control;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.control.Control;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.CompletableFuture;

/**
 * The one owner of the player's controls: runs one {@link Action} of the AI at a time. While it runs, the player's input
 * comes from the action; when it ends for any reason, the keyboard input is put back. Client thread only.
 */
public final class PlayerControl {
	/**
	 * How a call to start an action went.
	 *
	 * @param answer   the reply when there is nothing to do (an error, or done already); otherwise null
	 * @param done     completes with the reply when the action ends
	 * @param maxTicks the most game ticks the action can last
	 */
	public record Started(ToolResult answer, CompletableFuture<ToolResult> done, int maxTicks) {
		public static Started answered(ToolResult answer) {
			return new Started(answer, null, 0);
		}
	}

	private record Active(Action action, LocalPlayer player, ClientInput keyboard, CompletableFuture<ToolResult> done) {
	}

	private final Control control;
	private Active active;

	/** @param control checked every tick, so pausing stops the action at once */
	public PlayerControl(Control control) {
		this.control = control;
		// At the start of a tick, so that this tick plays what the action decided: a mouse movement since the last one does not
		// turn the player away from what the action looks at.
		ClientTickEvents.START_CLIENT_TICK.register(this::tick);
	}

	/** Why no action can start now, or null if the player is alive in a world and free. */
	public ToolResult unavailable() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return ToolResult.error(ErrorCode.NOT_IN_WORLD, "not in a world");
		if (mc.player.isDeadOrDying()) return ToolResult.error(ErrorCode.DEAD, "you are dead");
		return active == null ? null : ToolResult.error(ErrorCode.BUSY, "already " + active.action().doing());
	}

	/** Hands the player over to {@code action} until it ends; only when nothing is {@link #unavailable}. */
	public Started start(LocalPlayer player, Action action) {
		if (active != null) throw new IllegalStateException("already " + active.action().doing());
		active = new Active(action, player, player.input, new CompletableFuture<>());
		player.input = action.input();
		return new Started(null, active.done(), action.maxTicks());
	}

	/** Ends the action that {@code done} belongs to at once, if it is still running; for a caller that stopped waiting. */
	public void cancel(CompletableFuture<ToolResult> done) {
		if (active != null && active.done() == done) interrupt(Action.Interruption.CANCELLED);
	}

	private void tick(Minecraft mc) {
		if (active == null) return;
		if (mc.player == null) {
			interrupt(Action.Interruption.LEFT_WORLD);
		} else if (mc.player != active.player()) {
			interrupt(Action.Interruption.RESPAWNED);
		} else if (control.paused()) {
			interrupt(Action.Interruption.PAUSED);
		} else if (mc.player.isDeadOrDying()) {
			interrupt(Action.Interruption.DIED);
		} else if (!mc.isPaused()) { // in a paused singleplayer game the client still ticks, but the player cannot move
			ToolResult result = active.action().tick();
			if (result != null) finish(result);
		}
	}

	private void interrupt(Action.Interruption why) {
		finish(active.action().interrupted(why));
	}

	/** Gives the player's movement back to the keyboard and answers the caller. */
	private void finish(ToolResult result) {
		Active ended = active;
		active = null;
		if (ended.player().input == ended.action().input()) ended.player().input = ended.keyboard();
		ended.done().complete(result);
	}
}
