package wayfarer.gametest.mixin;

import net.minecraft.world.entity.projectile.EyeOfEnder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Decides what becomes of an ender eye in the end, which vanilla leaves to chance: one in five breaks. */
@Mixin(EyeOfEnder.class)
public interface EyeFate {
	@Accessor("surviveAfterDeath")
	void wayfarer$setSurvives(boolean survives);
}
