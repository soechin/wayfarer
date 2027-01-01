package wayfarer.client.mixin;

import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads where a player is whom the locator bar shows and who is near enough for the server to tell their block. */
@Mixin(targets = "net.minecraft.world.waypoints.TrackedWaypoint$Vec3iWaypoint")
public interface WaypointBlockAccessor {
	@Accessor("vector")
	Vec3i wayfarer$block();
}
