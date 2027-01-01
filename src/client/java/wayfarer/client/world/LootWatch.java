package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import wayfarer.core.control.Loot;

/** Sees what the player picks up, whoever has them walk there. Client thread only. */
public final class LootWatch {
	private LootWatch() {
	}

	/** Tells {@code loot} of it every tick. */
	public static void register(Loot loot) {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.getConnection() == null) return;
			((PickedUp) mc.getConnection()).wayfarer$takePickedUp().forEach(stack -> loot.add(Names.of(stack.getItem()), stack.getCount()));
		});
	}
}
