package wayfarer.client.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Which part of its speed something keeps on the block under it, which is less than all of it on soul sand and honey. */
@Mixin(Entity.class)
public interface SpeedFactorInvoker {
	@Invoker("getBlockSpeedFactor")
	float wayfarer$getBlockSpeedFactor();
}
