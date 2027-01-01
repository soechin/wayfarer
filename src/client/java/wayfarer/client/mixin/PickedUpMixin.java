package wayfarer.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.world.PickedUp;

import java.util.ArrayList;
import java.util.List;

/** Remembers what the player picks up. Vanilla only shows it flying to them, and plays a sound. */
@Mixin(ClientPacketListener.class)
public abstract class PickedUpMixin implements PickedUp {
	@Unique
	private final List<ItemStack> wayfarer$pickedUp = new ArrayList<>();

	@Shadow
	private ClientLevel level;

	@Override
	public List<ItemStack> wayfarer$takePickedUp() {
		List<ItemStack> items = List.copyOf(wayfarer$pickedUp);
		wayfarer$pickedUp.clear();
		return items;
	}

	/**
	 * Where vanilla looks for the item: on the client thread by now, and before it takes away from the item what was picked up. Cost: with room for only a part of
	 * it, vanilla says that it was all of it ({@code ItemEntity.playerTouch}), so that is what counts.
	 */
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "handleTakeItemEntity",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;", ordinal = 0))
	private void wayfarer$remember(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && packet.playerId() == player.getId() && level.getEntity(packet.itemId()) instanceof ItemEntity item) {
			wayfarer$pickedUp.add(item.getItem().copyWithCount(packet.amount()));
		}
	}
}
