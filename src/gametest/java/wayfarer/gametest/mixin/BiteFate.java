package wayfarer.gametest.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Decides when something bites, which vanilla leaves to chance: first it counts the ticks until something comes, then those until it bites. */
@Mixin(FishingHook.class)
public interface BiteFate {
	@Accessor("timeUntilLured")
	void wayfarer$setUntilLured(int ticks);

	@Accessor("timeUntilHooked")
	void wayfarer$setUntilHooked(int ticks);
}
