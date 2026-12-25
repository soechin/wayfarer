package wayfarer.gametest.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.gametest.SlowServer;

/** Lets a test have the server refuse a meal, as one with a plugin does: at its end, when it has told the client already that it is eaten. */
@Mixin(ServerPlayer.class)
public abstract class RefusedMeal {
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "completeUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;completeUsingItem()V"),
		cancellable = true)
	private void wayfarer$refuse(CallbackInfo ci) {
		if (!SlowServer.refusesMeals()) return;
		ServerPlayer player = (ServerPlayer) (Object) this;
		player.stopUsingItem();
		// The client has eaten it already at that word, so it gets back what it carries, and in this tick its health and food points.
		player.containerMenu.sendAllDataToRemote();
		player.resetSentInfo();
		ci.cancel();
	}
}
