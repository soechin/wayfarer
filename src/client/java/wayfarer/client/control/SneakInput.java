package wayfarer.client.control;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import wayfarer.core.nav.Walker;

/**
 * Stands in for the keyboard while the AI places a block or pours water: the player sneaks, and otherwise stands still, jumps on
 * the spot or walks to the edge of a block.
 * Vanilla: a click of a sneaking player places the block, and does not open the chest or door it is placed against
 * ({@code MultiPlayerGameMode.performUseItemOn}). Water comes beside a slab or a chest then, and not into it
 * ({@code BucketItem.emptyContents}).
 */
public final class SneakInput extends ClientInput {
	/**
	 * Derived: a click comes before the player's own changes in a tick, and these reach the server at its end
	 * ({@code LocalPlayer.sendChanges}). So in the first tick the player starts to sneak, which lowers the eyes, in the second
	 * they look at the block from there, and from the third on the server hears of a click after both.
	 */
	private static final int TICKS_TO_AIM = 2;

	private int ticks;
	private Walker.Keys keys = Walker.Keys.NONE;
	private boolean jump;

	/** The eyes of the player when sneaking, before and while they do. */
	public static Vec3 eyes(LocalPlayer player) {
		return player.isShiftKeyDown() ? player.getEyePosition() : eyes(player, player.position());
	}

	/** The same for one whose feet are there. */
	public static Vec3 eyes(LocalPlayer player, Vec3 feet) {
		return feet.add(0, player.getEyeHeight(Pose.CROUCHING), 0);
	}

	/** To press nothing else from the next tick on. */
	public void rest() {
		keys = Walker.Keys.NONE;
		jump = false;
	}

	/** To press these keys as well from the next tick on. */
	public void walk(Walker.Keys keys) {
		this.keys = keys;
	}

	/** To press jump as well from the next tick on. Vanilla jumps again after each landing while it is pressed. */
	public void jump() {
		jump = true;
	}

	/** Whether the server hears that the player sneaks and where they look before it hears of a click in this tick. */
	public boolean aimed() {
		return ticks >= TICKS_TO_AIM;
	}

	/**
	 * Whether the server has lowered the eyes of the player, too. It hears of several ticks at once when the client or the server lags, and
	 * lowers them only after that ({@code Player.updatePlayerPose}). For an item with which the server looks for the target by itself, from
	 * the eyes of the player, such as a bucket ({@code Item.getPlayerPOVHitResult}). Cost: the click waits for one more answer of the server.
	 */
	public static boolean lowered(LocalPlayer player) {
		return ((ServerPose) player).wayfarer$inPose();
	}

	@Override
	public void tick() {
		boolean forward = keys == Walker.Keys.FORWARD;
		boolean back = keys == Walker.Keys.BACK;
		keyPresses = new Input(forward, back, false, false, jump, true, false);
		moveVector = new Vec2(0, forward ? 1 : back ? -1 : 0);
		ticks++;
	}
}
