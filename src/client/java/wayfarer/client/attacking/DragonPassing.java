package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.DragonSight;
import wayfarer.core.attacking.DragonFlight;
import wayfarer.core.attacking.Fireball;
import wayfarer.core.attacking.Sweep;
import wayfarer.core.attacking.Sweep.Reach;
import wayfarer.core.nav.Way.Spot;
import wayfarer.core.shooting.Motion;
import wayfarer.core.shooting.Motion.Point;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Sees where the ender dragons around the player fly. Client thread only. */
final class DragonPassing {
	/** Vanilla: a shield stops what comes from where the head faces ({@code LivingEntity.applyItemBlocking}), and that follows a look a tick later ({@code Player.aiStep}). */
	private static final int LATE = Motion.LATE + 1;

	/**
	 * One that flies.
	 *
	 * @param dragon which one it is
	 * @param from  where it is by the time that what the player does now counts, as far as it goes on as it does
	 * @param sweep where it hurts in the ticks after that
	 */
	record Passing(EnderDragon dragon, Vec3 from, Sweep sweep) {
	}

	/** What the player has seen of one of them. */
	private static final class Flight {
		private Motion place = new Motion();
		/** Which way it looks, as the first of the three numbers. It does not jump from 180 to -180 degrees. */
		private Motion turning = new Motion();
		private double yaw;
		/** Vanilla: where the player was at whom it charges when it began, and there it flies ({@code DragonSittingScanningPhase}); null while it does not. */
		private Spot target;

		/** @param goesOn whether they have also seen it a tick ago */
		void see(EnderDragon dragon, boolean goesOn) {
			if (!goesOn) {
				place = new Motion();
				turning = new Motion();
			}
			place.add(dragon.getX(), dragon.getY(), dragon.getZ());
			yaw += Mth.wrapDegrees(dragon.getYRot() - yaw);
			turning.add(yaw, 0, 0);
			boolean charges = dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.CHARGING_PLAYER;
			// Vanilla: at the nearest one.
			Player nearest = charges && target == null ? dragon.level().getNearestPlayer(dragon, -1) : null;
			if (!charges) target = null;
			else if (nearest != null) target = new Spot(nearest.getX(), nearest.getY(), nearest.getZ());
		}

		Passing passing(EnderDragon dragon) {
			Point at = place.place();
			Point drift = place.drift();
			Spot from = new Spot(at.x(), at.y(), at.z());
			List<Reach> parts = DragonSight.reaches(dragon).stream().map(Flight::reach).toList();
			Sweep sweep = target == null ? Sweep.straightOn(parts, from, drift.x(), drift.y(), drift.z(), LATE, Fireball.NOTICE)
				: Sweep.charging(parts, yaw, DragonFlight.seen(from, drift.x(), drift.y(), drift.z(), turning.place().x(), turning.drift().x()), target, LATE);
			return new Passing(dragon, new Vec3(at.x(), at.y(), at.z()).add(new Vec3(drift.x(), drift.y(), drift.z()).scale(LATE)), sweep);
		}

		private static Reach reach(AABB box) {
			return new Reach(box.getCenter().x, box.getCenter().z, box.getXsize() / 2, box.minY, box.maxY);
		}
	}

	private final Map<EnderDragon, Flight> flights = new HashMap<>();
	/** In which tick of the player this was asked last. */
	private int asked;

	/** To be asked in every tick, because how fast one is shows only over some of them, see {@link Motion}; after a break that begins again. */
	List<Passing> next(LocalPlayer player) {
		boolean goesOn = player.tickCount == asked + 1;
		asked = player.tickCount;
		Set<EnderDragon> dragons = player.level().dragonParts().stream().map(part -> part.parentMob).collect(Collectors.toSet());
		flights.keySet().retainAll(dragons);
		dragons.forEach(dragon -> flights.computeIfAbsent(dragon, _ -> new Flight()).see(dragon, goesOn));
		return flights.entrySet().stream().map(one -> one.getValue().passing(one.getKey())).toList();
	}
}
