package wayfarer.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wayfarer.gametest.McpTestClient;

/** Lets the test say whether the AI has thought before a call, which otherwise the time would tell. */
@Mixin(targets = "wayfarer.core.control.Thinking")
public abstract class AiThinks {
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "begins", at = @At("RETURN"), cancellable = true)
	private void wayfarer$hasThought(CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(McpTestClient.hasThought());
	}
}
