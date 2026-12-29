package wayfarer.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.client.control.MouseLook;

/** Lets {@link MouseLook} decide what the mouse turns: the player or only the camera. */
@Mixin(MouseHandler.class)
public abstract class MouseLookMixin {
	/** Vanilla calls this in every frame, also when the mouse has not moved. */
	@SuppressWarnings("unused") // Mixin calls it
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void wayfarer$turn(LocalPlayer player, double right, double down, Operation<Void> vanilla) {
		if (right == 0 && down == 0) vanilla.call(player, right, down);
		else MouseLook.turn(player, () -> vanilla.call(player, right, down));
	}
}
