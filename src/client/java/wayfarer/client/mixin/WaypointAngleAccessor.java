package wayfarer.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads in which direction a player is whom the locator bar shows and who is so far away that the server tells no more. */
@Mixin(targets = "net.minecraft.world.waypoints.TrackedWaypoint$AzimuthWaypoint")
public interface WaypointAngleAccessor {
	/** In radians, as an entity turns its head: 0 is south, and a quarter turn more is west. */
	@Accessor("angle")
	float wayfarer$angle();
}
