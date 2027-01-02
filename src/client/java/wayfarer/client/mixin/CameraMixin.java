package wayfarer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.control.MouseLook;
import wayfarer.client.control.PictureCamera;
import wayfarer.core.picturing.View;

/**
 * Turns the camera to where {@link MouseLook} has it, and while a picture is taken, to where {@link PictureCamera} has it. Everything else is vanilla's, such as
 * the view from behind the player.
 */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private Entity entity;
	@Shadow
	private boolean detached;

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	protected abstract void setPosition(double x, double y, double z);

	@ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
	private float wayfarer$yaw(float yaw) {
		return MouseLook.yaw(entity, yaw);
	}

	@ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
	private float wayfarer$pitch(float pitch) {
		return MouseLook.pitch(entity, pitch);
	}

	/** Last of all, so that the picture is also from the eyes of a player who sees themselves from behind. */
	@Inject(method = "alignWithEntity", at = @At("RETURN"))
	private void wayfarer$takesPicture(float partialTicks, CallbackInfo ci) {
		if (!PictureCamera.isAimed()) return;
		View view = PictureCamera.view(entity.getEyePosition(partialTicks));
		setPosition(view.x(), view.y(), view.z());
		setRotation((float) view.yaw(), (float) view.pitch());
		// Vanilla draws the player themselves only then.
		detached = PictureCamera.isFromAbove();
	}
}
