package wayfarer.gametest.mixin;

import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wayfarer.gametest.TickRate;

/**
 * At most one client tick per frame. The test framework lets the server and the client take turns: one server tick, then
 * one frame. When frames are slower than the tick rate, vanilla catches up with several ticks in a frame, and the client
 * would run ahead of the server. Dropping them makes the test slower instead.
 */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(DeltaTracker.Timer.class)
public abstract class OneTickPerFrame {
	@Inject(method = "advanceGameTime", at = @At("RETURN"), cancellable = true)
	private void wayfarer$dropExtraTicks(CallbackInfoReturnable<Integer> cir) {
		if (TickRate.fast() && cir.getReturnValue() > 1) cir.setReturnValue(1);
	}
}
