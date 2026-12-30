package wayfarer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.control.SentLook;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;

/**
 * Lets the AI press and hold the use key, also while the player uses the mouse elsewhere or looks at a screen. It is pressed where vanilla handles the
 * keys, after the crosshair has been brought up to date in this tick. Everything after that is vanilla's, so the server gets the
 * same packets as from a player.
 */
@Mixin(Minecraft.class)
public abstract class UseKeyMixin implements UseKey {
	@Shadow
	@Final
	public Gui gui;
	@Shadow
	public HitResult hitResult;
	@Shadow
	public LocalPlayer player;
	@Shadow
	public ClientLevel level;
	@Shadow
	public MultiPlayerGameMode gameMode;
	/** The block to click on in this tick, or null to leave the key to the player. */
	@Unique
	private BlockPos wayfarer$clicked;
	@Unique
	private Direction wayfarer$side;
	/** The entity to click on in this tick, or null. */
	@Unique
	private Entity wayfarer$clickedEntity;
	/** The hand whose item to use in this tick, whatever is in the crosshair, or null. */
	@Unique
	private InteractionHand wayfarer$hand;
	@Unique
	private boolean wayfarer$used;
	@Unique
	private int wayfarer$entityClicks;
	/** Whether the AI holds the key in this tick. */
	@Unique
	private boolean wayfarer$held;
	/** Whether the item in use is one that the AI has begun to use, such as a shield. */
	@Unique
	private boolean wayfarer$begun;
	/** Whether the key that is being handled is the AI's. */
	@Unique
	private boolean wayfarer$pressing;

	@Shadow
	protected abstract void startUseItem();

	@Shadow
	public abstract boolean isPaused();

	@Override
	public void wayfarer$use(BlockPos block, Direction side) {
		wayfarer$clicked = block;
		wayfarer$side = side;
		wayfarer$used = false;
	}

	@Override
	public void wayfarer$use(Entity entity) {
		wayfarer$clickedEntity = entity;
		wayfarer$used = false;
	}

	@Override
	public void wayfarer$useInHand() {
		wayfarer$hand = InteractionHand.MAIN_HAND;
		wayfarer$used = false;
	}

	@Override
	public void wayfarer$useOffHand() {
		wayfarer$hand = InteractionHand.OFF_HAND;
		wayfarer$used = false;
	}

	@Override
	public boolean wayfarer$used() {
		return wayfarer$used;
	}

	@Override
	public int wayfarer$entityClicks() {
		return wayfarer$entityClicks;
	}

	@Override
	public void wayfarer$hold() {
		wayfarer$held = true;
	}

	@Override
	public void wayfarer$letGo() {
		wayfarer$held = false;
		if (player != null && player.isUsingItem() && !wayfarer$cancel()) gameMode.releaseUsingItem(player);
	}

	@Override
	public void wayfarer$loose() {
		wayfarer$held = false;
		wayfarer$begun = false;
		gameMode.releaseUsingItem(player);
	}

	/**
	 * Stops using what the AI has begun to use, and answers whether there is such a thing. Vanilla: that shoots no arrow, unlike to let go of the key, and
	 * the server is told so ({@code LocalPlayer.cancelUsingItem}).
	 */
	@Unique
	private boolean wayfarer$cancel() {
		if (!wayfarer$begun || !player.isUsingItem()) return false;
		wayfarer$begun = false;
		player.cancelUsingItem();
		return true;
	}

	/**
	 * Tells the server to stop using what the client no longer uses although the AI has not let go of it. Vanilla: the news that the use before this one has
	 * ended ends this one, too, for the client ({@code LocalPlayer.onSyncedDataUpdated}). The server goes on, and begins nothing else meanwhile: measured, a
	 * shield that was raised right after a shot with the bow blocked nothing. When it has ended there as well, that changes nothing.
	 */
	@Unique
	private void wayfarer$endUse() {
		if (!wayfarer$begun || player.isUsingItem()) return;
		wayfarer$begun = false;
		player.cancelUsingItem();
	}

	@Override
	public boolean wayfarer$hasBegun() {
		return wayfarer$begun && player.isUsingItem();
	}

	/** Vanilla lets go of the item in use as soon as the player's own key is up. */
	@SuppressWarnings("unused") // Mixin calls it
	@WrapWithCondition(method = "handleKeybinds", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;releaseUsingItem(Lnet/minecraft/world/entity/player/Player;)V"))
	private boolean wayfarer$keyIsUp(MultiPlayerGameMode mode, Player user) {
		return !wayfarer$held && !wayfarer$cancel();
	}

	/**
	 * Vanilla does not handle the keys while a screen is open, neither to press them nor to let go. What the player has begun to use themselves
	 * goes on, as in vanilla. It comes after the attack key ({@code AttackKeyMixin}), as there.
	 */
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;screen()Lnet/minecraft/client/gui/screens/Screen;",
		ordinal = 1, shift = At.Shift.AFTER))
	private void wayfarer$pressBehindScreen(CallbackInfo ci) {
		if (gui.screen() == null || player == null || isPaused()) return;
		if (!wayfarer$held) wayfarer$cancel();
		wayfarer$pressUse(ci);
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "handleKeybinds", at = @At("TAIL"))
	private void wayfarer$pressUse(CallbackInfo ci) {
		wayfarer$endUse();
		if (wayfarer$hand == null && !wayfarer$looksAtClicked() && !wayfarer$looksAtClickedEntity() || player.isUsingItem()) return;
		HitResult crosshair = hitResult;
		// Vanilla goes on to the item in hand when the crosshair meets nothing.
		if (wayfarer$hand != null) hitResult = BlockHitResult.miss(player.getEyePosition(), Direction.UP, player.blockPosition());
		BlockChanges changes = (BlockChanges) level;
		int before = changes.wayfarer$lastSent();
		SentLook.sendAsItIs(player);
		// Vanilla does nothing while the player is breaking a block.
		wayfarer$pressing = true;
		startUseItem();
		wayfarer$pressing = false;
		wayfarer$begun = player.isUsingItem();
		if (changes.wayfarer$lastSent() != before) wayfarer$used = true;
		hitResult = crosshair;
	}

	/**
	 * Vanilla goes on to the off hand when the client sees nothing come of what is in the other: bone meal on a sapling would also place the
	 * torch that the player has there. And it begins with the main hand, so to raise a shield would eat the bread there instead.
	 */
	@SuppressWarnings("unused") // Mixin calls it
	@ModifyExpressionValue(method = "startUseItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/InteractionHand;values()[Lnet/minecraft/world/InteractionHand;"))
	private InteractionHand[] wayfarer$onlyOneHand(InteractionHand[] hands) {
		if (!wayfarer$pressing) return hands;
		return new InteractionHand[] {wayfarer$hand == null ? InteractionHand.MAIN_HAND : wayfarer$hand};
	}

	/** A click on an entity has no number, unlike the others. */
	@SuppressWarnings("unused") // Mixin calls it
	@ModifyExpressionValue(method = "startUseItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;interact(Lnet/minecraft/world/entity/player/Player;"
			+ "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)"
			+ "Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult wayfarer$sent(InteractionResult result) {
		wayfarer$entityClicks++;
		if (wayfarer$pressing) wayfarer$used = true;
		return result;
	}

	@Unique
	private boolean wayfarer$looksAtClickedEntity() {
		return wayfarer$clickedEntity != null && hitResult instanceof EntityHitResult hit && hit.getEntity() == wayfarer$clickedEntity;
	}

	@Unique
	private boolean wayfarer$looksAtClicked() {
		return wayfarer$clicked != null && hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
			&& hit.getBlockPos().equals(wayfarer$clicked) && hit.getDirection() == wayfarer$side;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "tick", at = @At("RETURN"))
	private void wayfarer$forgetUse(CallbackInfo ci) {
		wayfarer$clicked = null;
		wayfarer$clickedEntity = null;
		wayfarer$hand = null;
		wayfarer$held = false;
		if (player == null || !player.isUsingItem()) wayfarer$begun = false;
	}
}
