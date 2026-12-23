package wayfarer.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;

/**
 * Lets the AI press the use key, also while the player uses the mouse elsewhere. It is pressed where vanilla handles the keys,
 * after the crosshair has been brought up to date in this tick. Everything after that is vanilla's, so the server gets the
 * same packets as from a player.
 */
@Mixin(Minecraft.class)
public abstract class UseKeyMixin implements UseKey {
	@Shadow
	public HitResult hitResult;
	@Shadow
	public LocalPlayer player;
	@Shadow
	public ClientLevel level;
	/** The block to click on in this tick, or null to leave the key to the player. */
	@Unique
	private BlockPos wayfarer$clicked;
	@Unique
	private Direction wayfarer$side;
	@Unique
	private boolean wayfarer$used;

	@Shadow
	protected abstract void startUseItem();

	@Override
	public void wayfarer$use(BlockPos block, Direction side) {
		wayfarer$clicked = block;
		wayfarer$side = side;
		wayfarer$used = false;
	}

	@Override
	public boolean wayfarer$used() {
		return wayfarer$used;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "handleKeybinds", at = @At("TAIL"))
	private void wayfarer$pressUse(CallbackInfo ci) {
		if (wayfarer$clicked != null && !player.isUsingItem() && hitResult instanceof BlockHitResult hit
			&& hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(wayfarer$clicked) && hit.getDirection() == wayfarer$side) {
			BlockChanges changes = (BlockChanges) level;
			int before = changes.wayfarer$lastSent();
			// Vanilla does nothing while the player is breaking a block.
			startUseItem();
			wayfarer$used = changes.wayfarer$lastSent() != before;
		}
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "tick", at = @At("RETURN"))
	private void wayfarer$forgetUse(CallbackInfo ci) {
		wayfarer$clicked = null;
	}
}
