package wayfarer.client.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.eating.FinishedItem;

/** Remembers the server's word that the item in use is finished. Vanilla acts on it and forgets it. */
@Mixin(LocalPlayer.class)
public abstract class FinishedItemMixin implements FinishedItem {
	@Unique
	private boolean wayfarer$finished;

	@Override
	public boolean wayfarer$finished() {
		return wayfarer$finished;
	}

	@Override
	public void wayfarer$forgetFinished() {
		wayfarer$finished = false;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "handleEntityEvent", at = @At("HEAD"))
	private void wayfarer$remember(byte event, CallbackInfo ci) {
		if (event == EntityEvent.USE_ITEM_COMPLETE) wayfarer$finished = true;
	}
}
