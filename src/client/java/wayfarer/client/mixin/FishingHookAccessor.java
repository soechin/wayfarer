package wayfarer.client.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads whether something bites. Vanilla only pulls the bobber down then. */
@Mixin(FishingHook.class)
public interface FishingHookAccessor {
	/** As the server has told it ({@code FishingHook.DATA_BITING}). While it is so, reeling in brings a catch. */
	@Accessor("biting")
	boolean wayfarer$biting();
}
