package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.device.GpuSurface;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.gametest.TickRate;

/**
 * Shows only a few of the drawn frames in the window. Asking the window for its next image can wait for the screen, even
 * with vertical sync off. Vanilla skips showing a frame that has no image.
 */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(Minecraft.class)
public abstract class FewShownFrames {
	/** Design choice: ten frames per second, enough to follow the test. Cost: each may wait for the screen. */
	@Unique
	private static final long SHOW_EVERY_MS = 100;

	@Unique
	private long wayfarer$lastShown;

	@WrapOperation(method = "renderFrame", at = @At(value = "INVOKE",
		target = "Lcom/mojang/renderpearl/api/device/GpuSurface;acquireNextTexture()V"))
	private void wayfarer$showFrame(GpuSurface surface, Operation<Void> original) {
		long now = Util.getMillis();
		if (TickRate.fast() && now - wayfarer$lastShown < SHOW_EVERY_MS) return;
		wayfarer$lastShown = now;
		original.call(surface);
	}
}
