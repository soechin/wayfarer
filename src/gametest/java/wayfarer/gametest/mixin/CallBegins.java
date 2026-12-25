package wayfarer.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wayfarer.core.result.ToolResult;
import wayfarer.gametest.McpTestClient;
import wayfarer.mcp.ToolRegistry;

/** Tells which thread runs a tool call, because another one can be running already. */
@Mixin(ToolRegistry.class)
public abstract class CallBegins {
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "call", at = @At("HEAD"))
	private void wayfarer$begins(CallbackInfoReturnable<ToolResult> cir) {
		McpTestClient.begins();
	}
}
