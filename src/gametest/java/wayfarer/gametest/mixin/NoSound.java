package wayfarer.gametest.mixin;

import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the tests silent at any speed: the sound engine never starts, as on a computer without a sound device. */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(SoundEngine.class)
public abstract class NoSound {
	@Inject(method = "loadLibrary", at = @At("HEAD"), cancellable = true)
	private void wayfarer$stayOff(CallbackInfo ci) {
		ci.cancel();
	}
}
