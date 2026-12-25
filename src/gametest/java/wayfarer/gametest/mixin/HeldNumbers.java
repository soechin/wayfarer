package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.gametest.LateNumbers;

/** Lets a test decide when the client hears of a number of the open menu, which otherwise is nearly always together with the items in it. */
@Mixin(ClientPacketListener.class)
public abstract class HeldNumbers {
	@SuppressWarnings("unused") // Mixin calls it
	@WrapWithCondition(method = "handleContainerSetData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;setData(II)V"))
	private boolean wayfarer$now(AbstractContainerMenu menu, int number, int value) {
		return !LateNumbers.takes(() -> menu.setData(number, value));
	}
}
