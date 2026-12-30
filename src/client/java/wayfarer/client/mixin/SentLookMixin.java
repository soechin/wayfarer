package wayfarer.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import wayfarer.client.control.SentLook;

/** Lets {@link SentLook} decide of what look the server is told at the end of each tick. */
@Mixin(LocalPlayer.class)
public abstract class SentLookMixin {
	/** Vanilla tells the server of a look only when it is not this one, the last that it was told of in this way. */
	@Shadow
	private float xRotLast;

	/** A click tells the server of the look as it is ({@code ServerboundUseItemPacket}), so another one has to be told again each time. */
	@SuppressWarnings("unused") // Mixin calls it
	@WrapMethod(method = "sendPosition")
	private void wayfarer$sendPosition(Operation<Void> vanilla) {
		if (SentLook.send((LocalPlayer) (Object) this, vanilla::call)) xRotLast = Float.NaN;
	}
}
