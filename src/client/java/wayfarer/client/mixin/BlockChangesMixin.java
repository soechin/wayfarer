package wayfarer.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.world.BlockChanges;

/** Remembers which block changes the server has answered. Vanilla puts the server's blocks in place, then forgets the number. */
@Mixin(ClientLevel.class)
public abstract class BlockChangesMixin implements BlockChanges {
	@Shadow
	@Final
	private BlockStatePredictionHandler blockStatePredictionHandler;
	@Unique
	private int wayfarer$acknowledged;

	@Override
	public int wayfarer$lastSent() {
		return blockStatePredictionHandler.currentSequence();
	}

	@Override
	public int wayfarer$acknowledged() {
		return wayfarer$acknowledged;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "handleBlockChangedAck", at = @At("TAIL"))
	private void wayfarer$remember(int sequence, CallbackInfo ci) {
		wayfarer$acknowledged = sequence;
	}
}
