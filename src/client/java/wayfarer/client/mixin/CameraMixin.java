package wayfarer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.client.control.MouseLook;

/** Turns the camera to where {@link MouseLook} has it. Everything else is vanilla's, such as the view from behind the player. */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private Entity entity;

	@ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
	private float wayfarer$yaw(float yaw) {
		return MouseLook.yaw(entity, yaw);
	}

	@ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
	private float wayfarer$pitch(float pitch) {
		return MouseLook.pitch(entity, pitch);
	}
}
