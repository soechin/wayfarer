package wayfarer.client.world;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import wayfarer.core.respawning.DeathCause;

import java.util.UUID;

/** Reads the message that tells of a death, on the death screen and in the chat, which is a translation key and what to put into the text. */
public final class DeathMessage {
	/**
	 * Vanilla: the player who died comes first, then the one who killed them ({@code DamageSource.getLocalizedDeathMessage},
	 * {@code CombatTracker.getMessageForAssistedFall}).
	 */
	private static final int KILLER = 1;

	private DeathMessage() {
	}

	/**
	 * Says nothing when the game rule {@code show_death_messages} is off: the message is empty then ({@code ServerPlayer.die}).
	 *
	 * @param died the player who died
	 */
	public static DeathCause cause(Component message, UUID died) {
		return message.getContents() instanceof TranslatableContents text ? DeathCause.told(text.getKey(), killer(text.getArgs(), died))
			: DeathCause.told(null, null);
	}

	/**
	 * Vanilla: a name in a message tells the kind of its owner when the mouse is over it ({@code Entity.getDisplayName}). When nobody was
	 * involved, that can be the thing that hit the player, such as a falling anvil or an arrow from a dispenser
	 * ({@code DamageSource.getLocalizedDeathMessage}). Only what lives has attributes ({@code DefaultAttributes}).
	 */
	private static String killer(Object[] args, UUID died) {
		if (args.length <= KILLER || !(args[KILLER] instanceof Component name)
			|| !(name.getStyle().getHoverEvent() instanceof HoverEvent.ShowEntity(HoverEvent.EntityTooltipInfo owner))
			|| !DefaultAttributes.hasSupplier(owner.type)) return null;
		return owner.uuid.equals(died) ? "self" : MobSight.id(owner.type);
	}
}
