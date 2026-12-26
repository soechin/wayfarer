package wayfarer.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.control.AttackKey;

import java.util.UUID;

/**
 * Lets the AI press and hold the attack key. Vanilla hits only while the key is down and the game has the mouse
 * ({@code Minecraft.handleKeybinds}), but the player may use the mouse elsewhere or look at a screen while the AI plays. Everything after
 * that decision is vanilla's, so the server gets the same packets as from a player.
 */
@Mixin(Minecraft.class)
public abstract class AttackKeyMixin implements AttackKey {
	@Shadow
	@Final
	public Gui gui;
	@Shadow
	public HitResult hitResult;
	@Shadow
	public int missTime;
	@Shadow
	public MultiPlayerGameMode gameMode;
	@Shadow
	public LocalPlayer player;
	@Shadow
	public ClientLevel level;
	/** The block to attack in this tick, or null to leave the key to the player. */
	@Unique
	private BlockPos wayfarer$block;
	/** The entity to attack in this tick, or null. */
	@Unique
	private Entity wayfarer$entity;
	/** The entity to hit back in this tick, or null. */
	@Unique
	private Entity wayfarer$back;
	/** What was hit back last, or null. */
	@Unique
	private UUID wayfarer$hitBack;
	/** What the block was before the attack. */
	@Unique
	private BlockState wayfarer$before;
	@Unique
	private boolean wayfarer$attacked;
	@Unique
	private boolean wayfarer$broke;

	/** Whether the attack broke the block at once. */
	@Shadow
	protected abstract boolean startAttack();

	@Shadow
	protected abstract void continueAttack(boolean held);

	@Shadow
	public abstract boolean isPaused();

	@Override
	public void wayfarer$attack(BlockPos block) {
		wayfarer$block = block;
		wayfarer$before = level.getBlockState(block);
		wayfarer$forget();
	}

	@Override
	public void wayfarer$attack(Entity entity) {
		wayfarer$entity = entity;
		wayfarer$forget();
	}

	@Override
	public void wayfarer$hitBack(Entity entity) {
		wayfarer$back = entity;
	}

	@Override
	public boolean wayfarer$hasHitBack(Entity entity) {
		return entity.getUUID().equals(wayfarer$hitBack);
	}

	@Override
	public void wayfarer$forget() {
		wayfarer$attacked = false;
		wayfarer$broke = false;
	}

	@Override
	public boolean wayfarer$attacked() {
		return wayfarer$attacked;
	}

	@Override
	public boolean wayfarer$broke() {
		return wayfarer$broke;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
	private boolean wayfarer$holdKey(boolean heldByPlayer) {
		if (wayfarer$back != null) {
			if (wayfarer$click(wayfarer$back)) wayfarer$hitBack = wayfarer$back.getUUID();
			return false;
		}
		if (wayfarer$entity != null) {
			wayfarer$attacked = wayfarer$click(wayfarer$entity);
			// Vanilla: a key that stays down would go on with the block behind it, once the entity is out of the crosshair.
			return false;
		}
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

	/** Whether the player could click on it: it is in the crosshair, and they use no item. */
	@Unique
	private boolean wayfarer$click(Entity entity) {
		if (player.isUsingItem() || !(hitResult instanceof EntityHitResult hit) || hit.getEntity() != entity) return false;
		missTime = 0;
		startAttack();
		return true;
	}

	/**
	 * Vanilla does not handle the keys while a screen is open. The key goes up here, too, when the AI stops in the middle of a block. It is always one of
	 * the AI: a block that the player was breaking is let go when the screen opens ({@code Gui.setScreen}).
	 */
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;screen()Lnet/minecraft/client/gui/screens/Screen;",
		ordinal = 1))
	private void wayfarer$pressBehindScreen(CallbackInfo ci) {
		if (gui.screen() == null || player == null || isPaused()) return;
		if (wayfarer$back != null || wayfarer$entity != null || wayfarer$block != null || gameMode.isDestroying()) continueAttack(false);
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "continueAttack", at = @At("RETURN"))
	private void wayfarer$look(CallbackInfo ci) {
		// Not any other state: redstone ore only lights up when it is hit.
		if (wayfarer$attacked && wayfarer$block != null) wayfarer$broke = !level.getBlockState(wayfarer$block).is(wayfarer$before.getBlock());
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "tick", at = @At("RETURN"))
	private void wayfarer$letGo(CallbackInfo ci) {
		wayfarer$block = null;
		wayfarer$entity = null;
		wayfarer$back = null;
	}
}
