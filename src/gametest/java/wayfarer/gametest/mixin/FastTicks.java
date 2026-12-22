package wayfarer.gametest.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wayfarer.gametest.TickRate;

/**
 * Lets the client tick as fast as the server. Vanilla {@code Minecraft.getTickTargetMillis} never goes below 50 ms, so a
 * higher {@code /tick rate} speeds up the server only.
 */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(Minecraft.class)
public abstract class FastTicks {
	@Shadow
	public ClientLevel level;

	@Inject(method = "getTickTargetMillis", at = @At("HEAD"), cancellable = true)
	private void wayfarer$followServer(CallbackInfoReturnable<Float> cir) {
		if (TickRate.fast() && level != null) cir.setReturnValue(level.tickRateManager().millisecondsPerTick());
	}
}
