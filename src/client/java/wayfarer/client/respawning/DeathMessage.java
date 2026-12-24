package wayfarer.client.respawning;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import wayfarer.client.world.MobSight;
import wayfarer.core.respawning.DeathCause;

/** Reads the message of the death screen, which is a translation key and what to put into the text. */
public final class DeathMessage {
	/**
	 * Vanilla: the player who died comes first, then the one who killed them ({@code DamageSource.getLocalizedDeathMessage},
	 * {@code CombatTracker.getMessageForAssistedFall}).
	 */
	private static final int KILLER = 1;

	private DeathMessage() {
	}

	/** Says nothing when the game rule {@code show_death_messages} is off: the message is empty then ({@code ServerPlayer.die}). */
	public static DeathCause cause(Component message, LocalPlayer player) {
		return message.getContents() instanceof TranslatableContents text ? DeathCause.told(text.getKey(), killer(text.getArgs(), player))
			: DeathCause.told(null, null);
	}

	/** Vanilla: a name in a message tells the kind of its owner when the mouse is over it ({@code Entity.getDisplayName}). */
	private static String killer(Object[] args, LocalPlayer player) {
		if (args.length <= KILLER || !(args[KILLER] instanceof Component name)
			|| !(name.getStyle().getHoverEvent() instanceof HoverEvent.ShowEntity(HoverEvent.EntityTooltipInfo owner))) return null;
		return owner.uuid.equals(player.getUUID()) ? "self" : MobSight.id(owner.type);
	}
}
