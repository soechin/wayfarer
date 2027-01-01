package wayfarer.gametest.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.gametest.HudFrames;

/** Tells the scenarios which texts are drawn on the screen. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class DrawnTexts {
	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V", at = @At("HEAD"))
	private void wayfarer$draws(Font font, Component text, int x, int y, int color, CallbackInfo ci) {
		HudFrames.draws(text, x, y);
	}
}
