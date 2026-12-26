package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.gametest.TickRate;

/** Draws only a few of the frames, to spare the graphics chip. The others still tick the game, and the window goes on showing the last one drawn. */
@SuppressWarnings("unused") // Mixin calls the handlers
@Mixin(Minecraft.class)
public abstract class FewDrawnFrames {
	/**
	 * Design choice: one of ten, counted in frames and so in ticks (see {@link OneTickPerFrame}), because tests wait for a number of ticks for what
	 * needs a drawn frame. Measured with MakePathGameTest at 1000 ticks per second: 1.75 s of the graphics chip in place of 2.6 s. Ten frames for each
	 * second of real time were some 70 ticks apart, and tests gave up waiting. Cost: what a test waits for on the screen can come nine ticks later.
	 */
	@Unique
	private static final int DRAW_EVERY = 10;

	@Unique
	private int wayfarer$frames;
	@Unique
	private boolean wayfarer$draws;

	@WrapOperation(method = "renderFrame", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/GameRenderer;extract(Lnet/minecraft/client/DeltaTracker;Z)V"))
	private void wayfarer$prepare(GameRenderer renderer, DeltaTracker time, boolean ticks, Operation<Void> original) {
		wayfarer$draws = !TickRate.fast() || wayfarer$frames++ % DRAW_EVERY == 0;
		if (wayfarer$draws) original.call(renderer, time, ticks);
	}

	@WrapOperation(method = "renderFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render()V"))
	private void wayfarer$draw(GameRenderer renderer, Operation<Void> original) {
		if (wayfarer$draws) original.call(renderer);
	}
}
