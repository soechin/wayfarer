package wayfarer.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.client.control.LostFocus;

/** Lets {@link LostFocus} decide whether the game pauses when another window is in front. */
@Mixin(Minecraft.class)
public abstract class LostFocusMixin {
	@SuppressWarnings("unused") // Mixin calls it
	@WrapOperation(method = "pauseIfInactive", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;pauseGame(Z)V"))
	private void wayfarer$pause(Minecraft mc, boolean withoutMenu, Operation<Void> vanilla) {
		LostFocus.pause(mc, () -> vanilla.call(mc, withoutMenu));
	}
}
