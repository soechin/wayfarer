package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.attacking.Bow.Mark;
import wayfarer.client.world.DragonSight;
import wayfarer.core.attacking.DragonRules;
import wayfarer.core.shooting.Motion;
import wayfarer.core.shooting.Motion.Point;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/** How the player shoots at the ender dragon while it flies, which is only a help: vanilla: arrows do nothing to it while it sits. Client thread only. */
final class DragonShots {
	/**
	 * What the player shoots at first: its neck, then its head, where arrows count in full, and then the largest of the rest. Measured at one that did as it liked,
	 * within {@link DragonRules#FARTHEST_SHOT} and without end crystals, still with an aim that was a tick late: 858 arrows at the neck first took 3.1 health each,
	 * and 639 at the largest part first, which is the body, took 1.9. Of 100 arrows, 74 and 69 hit it, because one that misses the neck often hits the body behind it.
	 */
	private static final Comparator<EnderDragonPart> FIRST = Comparator.<EnderDragonPart, Boolean>comparing(part -> !DragonSight.isVital(part))
		.thenComparing(part -> -part.getBoundingBox().getSize());

	private final LocalPlayer player;
	private final Bow bow;
	/** How its parts move, each in its own way when it turns. */
	private final Map<EnderDragonPart, Motion> motions = new HashMap<>();

	DragonShots(LocalPlayer player) {
		this.player = player;
		bow = new Bow(player);
	}

	/** Takes note of how it moves; to be called in every tick. */
	void watch(Dragon dragon) {
		motions.keySet().retainAll(dragon.parts());
		for (EnderDragonPart part : dragon.parts()) motions.computeIfAbsent(part, _ -> new Motion()).add(part.getX(), part.getY(), part.getZ());
	}

	/** Goes on with a shot at it in this tick, when an arrow gets to it; answers whether the player holds the bow for it. */
	boolean shoot(Dragon dragon) {
		// Vanilla: an end crystal gives it back as much as arrows take.
		Mark mark = !Bow.isReady(player) || dragon.entity().nearestCrystal != null ? null : dragon.parts().stream()
			.filter(part -> part.distanceTo(player) <= DragonRules.FARTHEST_SHOT).sorted(FIRST).map(part -> mark(dragon, part))
			.filter(one -> Bow.aim(player, one) != null).findFirst().orElse(null);
		if (mark == null) {
			bow.lower();
			return false;
		}
		bow.draw(mark);
		return true;
	}

	/** Puts the bow down at once. */
	void lower() {
		bow.lower();
	}

	private Mark mark(Dragon dragon, EnderDragonPart part) {
		Motion motion = motions.get(part);
		return new Mark(part, part.getBoundingBox().move(vec(motion.place()).subtract(part.position())), vec(motion.drift()), path -> path.met().contains(part)
			&& path.met().stream().allMatch(one -> dragon.parts().contains(one) || one instanceof Mob mob && !MobFacts.feelsArrows(mob)));
	}

	private static Vec3 vec(Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}
}
