package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wayfarer.gametest.NextLoot;

/** Decides what a piglin throws for gold, which vanilla leaves to chance. */
@Mixin(PiglinAi.class)
public abstract class BarterFate {
	@SuppressWarnings("unused") // Mixin calls it
	@ModifyExpressionValue(method = "getBarterResponseItems", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)"
			+ "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
	private static ObjectArrayList<ItemStack> wayfarer$throw(ObjectArrayList<ItemStack> random) {
		return NextLoot.instead(random);
	}
}
