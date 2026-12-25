package wayfarer.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.core.control.ReflexNews;
import wayfarer.gametest.McpTestClient;

import java.util.concurrent.CompletableFuture;

/** Tells the same of {@code get_status}, which first waits until the player does nothing by themselves any more. */
@Mixin(ReflexNews.class)
public abstract class LookWaits {
	@Shadow
	private CompletableFuture<Void> end;

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "awaitEnd", at = @At("HEAD"))
	private void wayfarer$waits(CallbackInfo ci) {
		McpTestClient.waitsFor(end);
	}
}
