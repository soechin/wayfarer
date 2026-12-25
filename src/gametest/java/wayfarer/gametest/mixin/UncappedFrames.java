package wayfarer.gametest.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wayfarer.gametest.TickRate;

/**
 * Lifts the frame rate limit, which would also limit the ticks (see {@link OneTickPerFrame}). Vanilla lowers it further
 * when there is no input for a while, and a test never has real input.
 */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(FramerateLimitTracker.class)
public abstract class UncappedFrames {
	@Inject(method = "getFramerateLimit", at = @At("HEAD"), cancellable = true)
	private void wayfarer$unlimited(CallbackInfoReturnable<Integer> cir) {
		if (TickRate.fast()) cir.setReturnValue(Options.UNLIMITED_FRAMERATE_CUTOFF);
	}
}
