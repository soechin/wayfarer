package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.world.CauseOfDeath;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.Locale;

/** Something the player does for the AI over several ticks, such as a walk. {@link PlayerControl} runs it on the client thread. */
public interface Action extends Watchable {
	/**
	 * The reply of an action after which the tool is to be started again from where the player is then, such as when an animal has walked away from them meanwhile,
	 * see {@code Approaching}. It is not for the AI. As an error it is no reason to pick anything up.
	 */
	ToolResult AGAIN = ToolResult.error(ErrorCode.CANNOT_REACH, "not all of it can be done from here");

	/** Why an action ended before it was over by itself. */
	enum Interruption {
		LEFT_WORLD,
		/** The player respawned or changed dimension, which makes a new player object. */
		RESPAWNED,
		PAUSED,
		DIED,
		CANCELLED,
		/** A mob attacks the player, who defends themselves now, see {@link Reflex}. */
		ATTACKED,
		/** The player is in lava, and gets out of it now. */
		IN_LAVA,
		/** The player is in the breath of the ender dragon, or is about to be, and gets out of it now. */
		IN_BREATH;

		/** The next step for a player who is not where they were, so that it is no use to go on there, and a place can mean another one in this dimension. */
		public static final String FROM_HERE = "call get_status to see where you are now, then call again what you still need there";

		/** The {@link #word} for a player who is in another dimension now, where no place of the one that they have left is of any use. */
		public static final String OTHER_DIMENSION = "other_dimension";

		/**
		 * The reply for an action that ends where it is.
		 *
		 * @param doing      what the player was doing, see {@link Watchable#doing}
		 * @param unfinished the error of this action when it stops too early
		 */
		public ToolResult reply(String doing, ErrorCode unfinished) {
			return switch (this) {
				case LEFT_WORLD -> ToolResult.error(ErrorCode.NOT_IN_WORLD, "left the world while " + doing);
				case RESPAWNED -> ToolResult.error(unfinished, "you respawned or changed dimension while " + doing, FROM_HERE);
				case PAUSED -> ToolResult.error(ErrorCode.PAUSED, "the user paused you while " + doing);
				case DIED -> ToolResult.error(ErrorCode.DEAD, "you died while " + doing);
				case CANCELLED -> ToolResult.error(unfinished, "the call was cancelled while " + doing);
				case ATTACKED -> ToolResult.error(ErrorCode.ATTACKED, "a mob attacked you while " + doing + "; you are fighting it off");
				case IN_LAVA -> ToolResult.error(ErrorCode.IN_LAVA, "you got into lava while " + doing + "; you are getting out of it");
				case IN_BREATH -> ToolResult.error(ErrorCode.ATTACKED, "the ender_dragon breathed at you while " + doing + "; you are getting out of its breath");
			};
		}

		/**
		 * The same in one word, for the news about what a {@link Reflex} has begun.
		 *
		 * @param player with whom the action began
		 */
		public String word(LocalPlayer player) {
			if (this != RESPAWNED) return name().toLowerCase(Locale.ROOT);
			boolean moved = Minecraft.getInstance().player.level().dimension() != player.level().dimension();
			// Where somebody comes back to life can be another dimension, too.
			return moved && !CauseOfDeath.hasDied(player) ? OTHER_DIMENSION : DIED.word(player);
		}
	}

	/** Where the player is going, or null when that is not what the action is about. */
	default Goal toward() {
		return null;
	}

	/** Called when it goes on after an {@link Aside}, for which the player may have let go of the item in use. */
	default void afterAnAside() {
	}

	/**
	 * Whether it weighs by itself now what flies at the player against the blows of the mobs beside them. Then they do not stop to block that in place of the action,
	 * see {@code Blocking}.
	 */
	default boolean weighsShots() {
		return false;
	}

	/**
	 * Whether it has no use for this thing in the inventory, so that the player may hold it in the off hand for a moment, see {@link OffHand}. By default nothing
	 * moves, as most actions count or choose what is there.
	 */
	default boolean spares(ItemStack stack) {
		return false;
	}

	/** Whether it gives the player experience right where they are, which is picked up before anybody sees it. */
	default boolean bringsExperience() {
		return false;
	}

	/** Stands in for the keyboard while the action runs. Asked for again after every tick, so an action can change it on the way. */
	ClientInput input();

	/** The most game ticks the action can last. */
	int maxTicks();

	/**
	 * Whether it goes on although the player has {@link Interruption#DIED} or {@link Interruption#RESPAWNED}, after which there is a new
	 * player object, or is {@link Interruption#ATTACKED}, {@link Interruption#IN_LAVA} or {@link Interruption#IN_BREATH}. Only for an action that is there to bring
	 * this about or to end it. The other reasons end every action.
	 */
	default boolean outlasts(Interruption why) {
		return false;
	}

	/**
	 * Asks long work to end soon, because something has happened that the AI decides about before it goes on: from now on it begins nothing new, and only puts in order
	 * what it would otherwise leave half done, such as the blocks under the player's feet. Can be asked in each tick, and before the first one.
	 *
	 * @return whether it does. What is over soon anyway goes on, and so does what must not end like that, such as a fight
	 */
	default boolean windsUp() {
		return false;
	}

	/** Does what one game tick needs; answers the reply when the action is over, otherwise null. */
	ToolResult tick();

	/** The reply when the action ends early. */
	ToolResult interrupted(Interruption why);
}
