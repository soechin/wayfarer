package wayfarer.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.world.ChangedBlocks;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Tells where blocks change. Vanilla: {@code Level.setBlock} says it of every single one, whether the server has sent it or the client guesses it, so that it is drawn
 * again. A whole chunk comes with {@code ClientChunkCache.replaceWithPacketData}.
 */
@Mixin(ClientLevel.class)
public abstract class ChangedBlocksMixin implements ChangedBlocks.Teller {
	/** Without those that nobody uses any more. */
	@Unique
	private final Set<ChangedBlocks> wayfarer$told = Collections.newSetFromMap(new WeakHashMap<>());

	@Override
	public void wayfarer$tell(ChangedBlocks changes) {
		wayfarer$told.add(changes);
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "setBlocksDirty", at = @At("HEAD"))
	private void wayfarer$changed(BlockPos pos, BlockState before, BlockState now, CallbackInfo ci) {
		wayfarer$told.forEach(changes -> changes.changed(pos));
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "onChunkLoaded", at = @At("HEAD"))
	private void wayfarer$changed(ChunkPos chunk, CallbackInfo ci) {
		wayfarer$told.forEach(changes -> changes.changed(chunk));
	}
}
