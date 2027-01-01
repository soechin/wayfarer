package wayfarer.client.world;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/** What the player has picked up, as the server tells it. Mixed into {@code ClientPacketListener}. */
public interface PickedUp {
	/** All of it since the last call. */
	List<ItemStack> wayfarer$takePickedUp();
}
