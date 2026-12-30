package wayfarer.gametest;

import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** How the arrows of the player stray in a scenario, which vanilla leaves to chance. */
public final class NextArrows {
	/** Vanilla: how far one strays at most along each axis, for each block that it flies ({@code Projectile.getMovementToShoot}). */
	static final double FARTHEST = 0.0172275;
	private static final Queue<Vec3> NEXT = new ConcurrentLinkedQueue<>();
	private static volatile boolean chance = true;

	private NextArrows() {
	}

	/** From now on they stray so far for each block that they fly, one after the other, and those after them fly straight. */
	static void stray(Vec3... each) {
		NEXT.clear();
		NEXT.addAll(List.of(each));
		chance = false;
	}

	/** From now on they fly straight. */
	static void flyStraight() {
		stray();
	}

	static void leaveToChance() {
		chance = true;
	}

	/** How the next one strays, or null when that is left to chance. */
	public static Vec3 next() {
		if (chance) return null;
		Vec3 next = NEXT.poll();
		return next == null ? Vec3.ZERO : next;
	}
}
