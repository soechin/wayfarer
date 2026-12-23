package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;

/** The mobs and items around the player that the AI is told of. */
public final class Nearby {
	/**
	 * Design choice: close enough to matter for the next few moves, far enough to see a mob before it reaches you.
	 * Cost: mobs, items and blocks farther away are not listed.
	 */
	public static final int RADIUS = 16;

	private Nearby() {
	}

	public static <E extends Entity> List<E> of(Class<E> type, LocalPlayer player) {
		return player.level().getEntitiesOfClass(type, player.getBoundingBox().inflate(RADIUS),
			e -> e.isAlive() && e.position().distanceTo(player.position()) <= RADIUS);
	}
}
