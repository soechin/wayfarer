package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.device.GpuSurface;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

/** Turns vertical sync off. A window with it waits for the next image of the screen, which never comes while the screen is off, and the test stands still. */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(Minecraft.class)
public abstract class NoWaitForScreen {
	@WrapOperation(method = "renderFrame", at = @At(value = "INVOKE",
		target = "Lcom/mojang/renderpearl/api/device/GpuSurface$PresentMode;getSupportedVsyncMode(Ljava/util/Collection;Z)Lcom/mojang/renderpearl/api/device/GpuSurface$PresentMode;"))
	private GpuSurface.PresentMode wayfarer$atOnce(Collection<GpuSurface.PresentMode> supported, boolean sync, Operation<GpuSurface.PresentMode> original) {
		return original.call(supported, false);
	}
}
