package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.attacking.Bow.Mark;
import wayfarer.core.shooting.Duel;
import wayfarer.core.shooting.Duel.Archer;
import wayfarer.core.shooting.Misses;
import wayfarer.core.shooting.Motion;
import wayfarer.core.shooting.Motion.Point;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** How the player shoots mobs in a fight. {@link Course} says at which: only at those to which there is no way. Client thread only. */
final class Archery {
	private final LocalPlayer player;
	private final Bow bow;
	private final Misses<Mob> misses = new Misses<>();
	/** How those that are watched move. */
	private final Map<Mob, Motion> motions = new HashMap<>();

	Archery(LocalPlayer player) {
		this.player = player;
		bow = new Bow(player);
	}

	/** Takes note of how they move and which of them are hurt; to be called in every tick. */
	void watch(Collection<Mob> mobs) {
		motions.keySet().retainAll(mobs);
		for (Mob mob : mobs) motions.computeIfAbsent(mob, _ -> new Motion()).add(mob.getX(), mob.getY(), mob.getZ());
		mobs.stream().filter(mob -> mob.hurtTime > 0).forEach(misses::hurt);
	}

	/**
	 * Whether the player has what it takes and sees that mob, and an arrow gets to it from here and hurts it, but nothing that is not to be hurt. Design choice:
	 * its eyes have to be in sight, which is found out much faster than the way of an arrow. Cost: one that only shows its feet is not shot.
	 */
	boolean canShoot(Mob mob) {
		return Bow.isReady(player) && player.hasLineOfSight(mob) && !misses.isInVain(mob) && MobFacts.feelsArrows(mob) && Bow.aim(player, mark(mob)) != null;
	}

	/** Goes on with a shot at it in this tick, and answers whether an arrow flies now. */
	boolean shoot(Mob mob) {
		if (!bow.draw(mark(mob))) return false;
		misses.shot(mob);
		return true;
	}

	/** Whether the player is about to shoot. */
	boolean isBusy() {
		return bow.isBusy();
	}

	/** In how many ticks the bow is fully drawn. */
	int ticksLeft() {
		return bow.ticksLeft();
	}

	/**
	 * Whether one of these mobs will be at close quarters before the next arrow flies if it goes on as it moves now, or is a creeper that is about to explode.
	 * Cost: one that flies about and suddenly swoops down is noticed only then.
	 */
	boolean isTooLate(List<Mob> mobs) {
		return mobs.stream().anyMatch(mob -> {
			double comes = player.position().distanceTo(mob.position().subtract(drift(mob))) - player.distanceTo(mob);
			return MobFacts.swells(mob) || !MobFacts.shoots(mob) && comes > 0 && player.distanceTo(mob) < player.entityInteractionRange() + bow.ticksLeft() * comes;
		});
	}

	/** How much health it could cost the player to stand and shoot until all these archers are dead. */
	double cost(List<Mob> archers) {
		return Duel.cost(archers.stream().map(mob -> new Archer(arrows(mob), MobFacts.shot(player, mob, mob), MobFacts.shotEvery(player, mob))).toList(), Bow.DRAWN + 1);
	}

	/** How many arrows kill it at most. */
	private int arrows(Mob mob) {
		return (int) Math.ceil(mob.getHealth() / Weapons.afterArmor(mob, Bow.DAMAGE, player.damageSources().playerAttack(player)));
	}

	/** Puts the bow down at once. */
	void lower() {
		bow.lower();
	}

	private Mark mark(Mob mob) {
		Motion motion = motions.get(mob);
		AABB box = motion == null ? mob.getBoundingBox() : mob.getDimensions(mob.getPose()).makeBoundingBox(vec(motion.place()));
		return new Mark(mob, box, drift(mob), path -> path.met().contains(mob) && MobFacts.feelsArrows(mob) && !path.harmsItsEnd(player.level())
			&& path.met().stream().allMatch(one -> one == mob || MobFacts.mayBeShot(player, one, mob.getType())));
	}

	/** How far it moves in a tick, as far as the player has seen it. */
	private Vec3 drift(Mob mob) {
		Motion motion = motions.get(mob);
		return motion == null ? Vec3.ZERO : vec(motion.drift());
	}

	private static Vec3 vec(Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}
}
