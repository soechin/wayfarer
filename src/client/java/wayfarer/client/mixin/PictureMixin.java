package wayfarer.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.picturing.Photographer;

/** Shows {@link Photographer} each frame between the world and what vanilla draws over it: the hand, fire and water before the eyes, and after that the HUD. */
@Mixin(GameRenderer.class)
public abstract class PictureMixin {
	@Shadow
	@Final
	private RenderTarget mainRenderTarget;

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render3dHud("
		+ "Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;"
		+ "Lnet/minecraft/client/renderer/state/OptionsRenderState;Z)V"))
	private void wayfarer$drawn(CallbackInfo ci) {
		Photographer.drawn(mainRenderTarget);
	}
}
