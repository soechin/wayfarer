package wayfarer.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wayfarer.core.control.Handoff;
import wayfarer.gametest.McpTestClient;

import java.util.concurrent.Future;

/** Tells what a tool call waits for: that the game looks at it, and then that the action ends. And lets it give up sooner. */
@Mixin(Handoff.class)
public abstract class CallWaits {
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "await", at = @At("HEAD"))
	private static void wayfarer$waits(Future<?> result, long timeoutMs, CallbackInfoReturnable<Object> cir) {
		McpTestClient.waitsFor(result);
	}

	@SuppressWarnings("unused") // Mixin calls it
	@ModifyVariable(method = "await", at = @At("HEAD"), argsOnly = true)
	private static long wayfarer$shortens(long timeoutMs) {
		return McpTestClient.shortened(timeoutMs);
	}
}
