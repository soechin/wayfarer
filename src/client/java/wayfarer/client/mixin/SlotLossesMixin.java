package wayfarer.client.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.dropping.SlotLosses;

/** Counts what goes out of each slot. Vanilla puts what the server says in place of what was there, and forgets that ({@code Slot.set}). */
@Mixin(Inventory.class)
public abstract class SlotLossesMixin implements SlotLosses {
	/** By the number of the slot; null before anybody asks, as in the inventories of the server. */
	@Unique
	private int[] wayfarer$gone;

	@Shadow
	public abstract ItemStack getItem(int slot);

	@Shadow
	public abstract int getContainerSize();

	@Override
	public void wayfarer$watch() {
		wayfarer$gone = new int[getContainerSize()];
	}

	@Override
	public int wayfarer$gone(int slot) {
		return wayfarer$gone == null ? 0 : wayfarer$gone[slot];
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "setItem", at = @At("HEAD"))
	private void wayfarer$count(int slot, ItemStack now, CallbackInfo ci) {
		if (wayfarer$gone == null) return;
		ItemStack before = getItem(slot);
		int left = ItemStack.isSameItem(before, now) ? now.getCount() : 0;
		wayfarer$gone[slot] += Math.max(0, before.getCount() - left);
	}
}
