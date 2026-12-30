package wayfarer.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import wayfarer.gametest.NextArrows;

/** Decides how an arrow of the player strays, which vanilla leaves to chance. */
@Mixin(Projectile.class)
public abstract class ArrowFate {
	@SuppressWarnings("unused") // Mixin calls it
	@WrapMethod(method = "getMovementToShoot")
	private Vec3 wayfarer$stray(double x, double y, double z, float power, float uncertainty, Operation<Vec3> original) {
		Projectile self = (Projectile) (Object) this;
		Vec3 stray = self instanceof AbstractArrow && self.getOwner() instanceof Player ? NextArrows.next() : null;
		return stray == null ? original.call(x, y, z, power, uncertainty) : original.call(x, y, z, power, 0F).add(stray.scale(power));
	}
}
