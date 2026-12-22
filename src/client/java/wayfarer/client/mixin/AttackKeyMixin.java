package wayfarer.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.control.AttackKey;

/**
 * Lets the AI press and hold the attack key. Vanilla breaks a block only while the key is down and the game has the mouse
 * ({@code Minecraft.handleKeybinds}), but the player may use the mouse elsewhere while the AI plays. Everything after that
 * decision is vanilla's, so the server gets the same packets as from a player.
 */
@Mixin(Minecraft.class)
public abstract class AttackKeyMixin implements AttackKey {
	@Shadow
	public HitResult hitResult;
	@Shadow
	public int missTime;
	@Shadow
	public MultiPlayerGameMode gameMode;
	@Shadow
	public LocalPlayer player;
	/** The block to attack in this tick, or null to leave the key to the player. */
	@Unique
	private BlockPos wayfarer$block;
	@Unique
	private boolean wayfarer$attacked;

	/** Whether the attack broke the block at once. */
	@Shadow
	protected abstract boolean startAttack();

	@Override
	public void wayfarer$attack(BlockPos block) {
		wayfarer$block = block;
		wayfarer$attacked = false;
	}

	@Override
	public boolean wayfarer$attacked() {
		return wayfarer$attacked;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
	private boolean wayfarer$holdKey(boolean heldByPlayer) {
		if (wayfarer$block == null) return heldByPlayer;
		// Vanilla ignores the attack key while the player uses an item, such as a shield.
		wayfarer$attacked = !player.isUsingItem() && hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
			&& hit.getBlockPos().equals(wayfarer$block);
		if (!wayfarer$attacked) return false;
		// Vanilla sets this wait to 10000 ticks when a screen opens or the game takes the mouse.
		missTime = 0;
		// Vanilla tells the server to start on a block when the key goes down. Holding it does so only for another block than
		// the last one, so a block that was left half broken would not start again.
		return gameMode.isDestroying() || !startAttack();
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "tick", at = @At("RETURN"))
	private void wayfarer$letGo(CallbackInfo ci) {
		wayfarer$block = null;
	}
}
