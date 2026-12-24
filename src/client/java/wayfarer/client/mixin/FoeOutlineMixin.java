package wayfarer.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.marks.FoeMark;

/** Draws the mob that the player is fighting with the outline that vanilla has for glowing entities. The server knows nothing of it. */
@Mixin(EntityRenderer.class)
public abstract class FoeOutlineMixin {
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
	private void wayfarer$outline(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		state.outlineColor = FoeMark.outline(entity, state.outlineColor);
	}
}
