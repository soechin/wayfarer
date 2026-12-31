package wayfarer.client.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Asks vanilla whether something still has a seat for somebody. */
@Mixin(Entity.class)
public interface SeatInvoker {
	@Invoker("canAddPassenger")
	boolean wayfarer$canAddPassenger(Entity passenger);
}
