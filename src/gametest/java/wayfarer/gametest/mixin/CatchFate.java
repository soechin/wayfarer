package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.gametest.NextCatch;

/** Decides what is caught, which vanilla leaves to chance. */
@Mixin(FishingHook.class)
public abstract class CatchFate {
	@SuppressWarnings("unused") // Mixin calls it
	@ModifyExpressionValue(method = "retrieve", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)"
			+ "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
	private ObjectArrayList<ItemStack> wayfarer$catch(ObjectArrayList<ItemStack> random) {
		return NextCatch.instead(random);
	}
}
