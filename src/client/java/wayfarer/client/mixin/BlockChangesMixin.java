package wayfarer.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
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
	@Unique
	private BlockPos wayfarer$watched;
	@Unique
	private BlockState wayfarer$answered;

	@Override
	public int wayfarer$lastSent() {
		return blockStatePredictionHandler.currentSequence();
	}

	@Override
	public int wayfarer$acknowledged() {
		return wayfarer$acknowledged;
	}

	@Override
	public void wayfarer$watch(BlockPos pos) {
		wayfarer$watched = pos;
		wayfarer$answered = null;
	}

	@Override
	public BlockState wayfarer$answered() {
		return wayfarer$answered;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "handleBlockChangedAck", at = @At("TAIL"))
	private void wayfarer$remember(int sequence, CallbackInfo ci) {
		wayfarer$acknowledged = sequence;
		if (wayfarer$watched != null) wayfarer$answered = ((ClientLevel) (Object) this).getBlockState(wayfarer$watched);
	}
}
