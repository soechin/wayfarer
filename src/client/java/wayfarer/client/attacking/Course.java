package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.Health;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.Refuge;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Guide;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Where the player goes in a fight: to an archer or else to the nearest mob, behind something when they do not get to an archer, or away from all
 * of them when the fight would kill them. Client thread only.
 */
final class Course {
	/** Design choice: to look for ways takes a part of a tick, and a mob walks about 2 blocks meanwhile. Cost: detours. */
	private static final int BETWEEN_LOOKS = WaitLimits.SECOND;
	/** Design choice: enough for the places within 20 blocks on open ground. Cost: a mob behind a longer way around counts as out of reach. */
	private static final int MOST_PLACES = 2000;
	/** Design choice: how much nearer than their reach the player goes to a mob, which may take a step back meanwhile. Cost: it reaches them sooner, too. */
	private static final double CLOSER = 0.2;
	/** Derived: how much of the width of a mob counts for how far the player reaches; its box begins there, but at the corners farther away. */
	private static final double WIDTH = 0.4;
	/** Half the width of the player. Design choice: so near to the middle of a block they are in place. Cost: more would be seen. */
	private static final double HALF_WIDTH = Body.HALF_WIDTH;

	private final LocalPlayer player;
	private final Goal toward;
	private final boolean mayLeave;
	private int sinceLook = BETWEEN_LOOKS;
	/** The way there, or null when there is nowhere to go. */
	private Guide guide;
	/** The mob to go to, or null. */
	private Mob mob;
	private boolean leaving;
	private boolean nowhere;

	/**
	 * @param toward   where the player was going before the fight, or null
	 * @param mayLeave whether to get away from a fight that would kill them
	 */
	Course(LocalPlayer player, Goal toward, boolean mayLeave) {
		this.player = player;
		this.toward = toward;
		this.mayLeave = mayLeave;
	}

	/** Whether the player is getting away from the mobs. */
	boolean isLeaving() {
		return leaving;
	}

	/** The mob to which the player goes, or null. */
	Mob mob() {
		return mob;
	}

	/** Whether an archer sees the player, who has found no way to it and nothing to hide behind. */
	boolean leadsNowhere() {
		return nowhere;
	}

	/**
	 * Goes on, and looks for a new way once a second.
	 *
	 * @param mobs those that are after the player
	 */
	void tick(List<Mob> mobs, Grid grid, Pos place) {
		if (++sinceLook <= BETWEEN_LOOKS && (mob == null || mob.isAlive())) return;
		sinceLook = 0;
		nowhere = false;
		mob = null;
		guide = null;
		List<Mob> byDistance = mobs.stream().sorted(Comparator.comparing(player::distanceToSqr)).toList();
		leaving = mayLeave && !mobs.isEmpty() && isTooDangerous(byDistance) && find(grid, place, Refuge.awayFrom(mobs.stream().map(Course::pos).toList(), toward));
		if (leaving) return;
		List<Mob> archers = byDistance.stream().filter(MobFacts::shoots).toList();
		if (goToOneOf(archers, grid, place)) return;
		List<Mob> seen = archers.stream().filter(player::hasLineOfSight).toList();
		if (!seen.isEmpty() && find(grid, place, Refuge.hidden(p -> seen.stream().anyMatch(archer -> sees(archer, p))))) return;
		nowhere = !goToOneOf(byDistance.stream().filter(one -> !MobFacts.shoots(one)).toList(), grid, place) && !seen.isEmpty();
	}

	private boolean isTooDangerous(List<Mob> mobs) {
		List<Foe> foes = mobs.stream().map(one -> MobFacts.foe(player, one)).toList();
		return !FightOdds.survives(foes, Health.left(player)) && FightOdds.canGetAway(foes, player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED), player.getFoodData().hasEnoughFood());
	}

	private boolean goToOneOf(List<Mob> mobs, Grid grid, Pos place) {
		mob = mobs.stream().filter(one -> find(grid, place, Refuge.beside(pos(one)))).findFirst().orElse(null);
		return mob != null;
	}

	private boolean find(Grid grid, Pos place, PathFinder.Target target) {
		PathFinder.Result way = PathFinder.search(grid, place, target, MOST_PLACES);
		if (!way.found()) return false;
		guide = new Guide(way.steps().isEmpty() ? List.of(place) : way.steps(), Footwork.AHEAD);
		return true;
	}

	/** Where to go in this tick, or null. */
	Footwork.Goal goal(Ground ground, Pos place) {
		if (guide == null) return null;
		Pos next = guide.next(ground, place, player.getX(), player.getZ());
		if (mob == null || !next.equals(guide.end())) return new Footwork.Goal(next.x() + 0.5, next.z() + 0.5, HALF_WIDTH);
		return new Footwork.Goal(mob.getX(), mob.getZ(), player.entityInteractionRange() + WIDTH * mob.getBbWidth() - CLOSER);
	}

	/** Whether the archer could shoot at a player who stands there, also when they do not stand right in the middle. */
	private boolean sees(Mob archer, Pos place) {
		return Stream.of(-HALF_WIDTH, HALF_WIDTH).anyMatch(x -> Stream.of(-HALF_WIDTH, HALF_WIDTH).anyMatch(z -> {
			Vec3 eyes = new Vec3(place.x() + 0.5 + x, place.y() + player.getEyeHeight(Pose.STANDING), place.z() + 0.5 + z);
			return player.level().clip(new ClipContext(archer.getEyePosition(), eyes, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, archer))
				.getType() == HitResult.Type.MISS;
		}));
	}

	private static Pos pos(Mob mob) {
		return new Pos(mob.getBlockX(), mob.getBlockY(), mob.getBlockZ());
	}
}
