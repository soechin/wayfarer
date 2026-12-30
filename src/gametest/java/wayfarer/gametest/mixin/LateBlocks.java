package wayfarer.gametest.mixin;

import net.minecraft.server.level.ServerChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.gametest.SlowServer;

/** Lets a test decide when the server tells of the blocks that have changed, which otherwise is always the next tick. Vanilla keeps in mind which it has to tell of. */
@SuppressWarnings("unused") // Mixin calls the handler
@Mixin(ServerChunkCache.class)
public abstract class LateBlocks {
	@Inject(method = "broadcastChangedChunks", at = @At("HEAD"), cancellable = true)
	private void wayfarer$keep(CallbackInfo ci) {
		if (SlowServer.keepsBlocks()) ci.cancel();
	}
}
