package wayfarer.client.control;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;

/** Keeps a player with whom the AI does nothing where they are: at the surface of water or lava, and on a ladder. Where the floor burns they sneak. */
final class StayingPut {
	/** Vanilla: in so many ticks after a press of jump, another one takes a player off who may fly ({@code LocalPlayer.aiStep}). */
	private static final int TAKES_OFF = 7;

	/** For how many ticks the player may still press jump again to take off. */
	private int takesOff;
	/** Whether an action has moved them in the last tick, so that what the keyboard says is older than that. */
	private boolean acted;
	/**
	 * Whether nobody has moved them by hand since then, so that they hold on to what they hang on, also when they slide onto it only later, such as over its
	 * upper edge.
	 */
	private boolean holdsOn;

	/**
	 * To be called in every tick in which an action moves the player. Where it ends on a ladder they hold on, whatever ended it, also while the user pauses the AI:
	 * nobody may be at the keyboard, and below the lowest rung they would fall.
	 */
	void whileActing() {
		acted = true;
	}

	/**
	 * Presses a key for a player who would sink or slide down, to be called in every other tick. Measured: they sink a block in 40 ticks, and do not come up again by
	 * themselves. One who sneaks wants to dive, and one who has just pressed jump may do so again to take off. On a ladder they hold on, and where the floor burns
	 * they sneak, until somebody at the keyboard presses a key that moves them.
	 *
	 * @param leftToTheAi whether the AI has only stopped to think
	 */
	void tick(LocalPlayer player, boolean leftToTheAi) {
		ClientInput input = player.input;
		Input keys = StayingInput.keyboard(input).keyPresses;
		takesOff = keys.jump() ? TAKES_OFF : Math.max(0, takesOff - 1);
		boolean sinks = RestInput.sinks(player) && leftToTheAi && !keys.shift() && takesOff == 0;
		boolean moves = keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump() || keys.shift();
		holdsOn = acted || !moves && (holdsOn || leftToTheAi);
		acted = false;
		player.input = sinks ? StayingInput.afloat(input) : holdsOn && (RestInput.slides(player) || RestInput.burns(player)) ? StayingInput.holdingOn(input) : StayingInput.keyboard(input);
	}
}
