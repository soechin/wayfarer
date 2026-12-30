package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** What would be if the player stood somewhere else. Client thread only. */
public final class Elsewhere {
	private Elsewhere() {
	}

	/**
	 * Asks something as if the player had their feet there, so that whatever tells what they reach or may do where they are tells it for that place, too.
	 * The player is back before anybody else looks. Cost: what the game works out only once a tick stays as it is where they are, such as whether they stand on
	 * the ground.
	 *
	 * @param asked only looks at the world
	 */
	public static <T> T ask(LocalPlayer player, Vec3 feet, Supplier<T> asked) {
		Vec3 here = player.position();
		AABB body = player.getBoundingBox();
		player.setPos(feet.x, feet.y, feet.z);
		try {
			return asked.get();
		} finally {
			player.setPos(here.x, here.y, here.z);
			player.setBoundingBox(body);
		}
	}
}
