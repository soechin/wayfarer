package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Hurdles;
import wayfarer.client.world.Health;
import wayfarer.client.world.MobSight;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.Refuge;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.going.Hurdle;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Guide;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Where the player goes in a fight: to an archer or else to the nearest mob, behind something when they do not get to an archer, or away from all
 * of them when the fight would kill them. When there is no way to any, it says at which one to shoot. Client thread only.
 */
final class Course {
	/** Design choice: to look for ways takes a part of a tick, and a mob walks about 2 blocks meanwhile. Cost: detours. */
	private static final int BETWEEN_LOOKS = WaitLimits.SECOND;
	/** Design choice: enough for the places within 20 blocks on open ground. Cost: a mob behind a longer way around counts as out of reach. */
	static final int MOST_PLACES = 2000;
	/** Design choice: how much nearer than their reach the player goes to a mob, which may take a step back meanwhile. Cost: it reaches them sooner, too. */
	private static final double CLOSER = 0.2;
	/** Derived: how much of the width of a mob counts for how far the player reaches; its box begins there, but at the corners farther away. */
	private static final double WIDTH = 0.4;
	/** Half the width of the player. */
	private static final double HALF_WIDTH = Body.HALF_WIDTH;
	/** Derived: so near to the middle of a block all of the body is over it, so that no edge of a higher one still holds the player up. */
	private static final double IN_PLACE = 0.5 - HALF_WIDTH;

	private final LocalPlayer player;
	private final Goal toward;
	private final boolean mayLeave;
	private final Hurdles hurdles;
	private int sinceLook = BETWEEN_LOOKS;
	/** The way there, or null when there is nowhere to go. */
	private Guide guide;
	/** What is at the end of it to open or to climb, or null. */
	private Hurdle next;
	/** All places on the way, also behind that. */
	private List<Pos> places = List.of();
	/** The mob to go to, or null. */
	private Mob mob;
	/** The mob to shoot at, or null. */
	private Mob target;
	/** How much health it could cost to shoot at one from here, when that is too much, otherwise 0. */
	private double tooMuch;
	private boolean leaving;
	/** Whether the way leads behind something where no archer sees them. */
	private boolean hiding;
	private boolean nowhere;

	/**
	 * @param toward   where the player was going before the fight, or null
	 * @param mayLeave whether to get away from a fight that would kill them
	 */
	Course(LocalPlayer player, Goal toward, boolean mayLeave) {
		this.player = player;
		hurdles = new Hurdles(player);
		this.toward = toward;
		this.mayLeave = mayLeave;
	}

	/**
	 * Whether the player could fight it from here without dying of it: there is a way to it that they would go in a fight, or they can shoot it. This takes a part of
	 * a tick.
	 *
	 * @param mobs all that are after them, among them this one, as they would reckon with in that fight
	 */
	static boolean canFight(LocalPlayer player, Mob mob, List<Mob> mobs) {
		Course course = new Course(player, null, true);
		if (course.isTooDangerous(mobs)) return false;
		Archery archery = new Archery(player);
		return course.leadsTo(mob, MOST_PLACES) || archery.canShoot(mob) && archery.cost(inSight(player, mobs)) < Health.left(player);
	}

	/** The archers of these that see the player. */
	private static List<Mob> inSight(LocalPlayer player, List<Mob> mobs) {
		return mobs.stream().filter(MobFacts::shoots).filter(player::hasLineOfSight).toList();
	}

	/** How the player gets through doors and up walls on the way. */
	Hurdles hurdles() {
		return hurdles;
	}

	/** What the player has to open or to climb to get on, when they are right in front of it, or null. */
	Hurdle hurdleHere() {
		if (next == null || !Walking.place(player, hurdles.grid()).equals(next.from())) return null;
		// A block comes only to where no part of the player is beside it.
		boolean inside = !(next instanceof Hurdle.Wall) || Math.max(Math.abs(player.getX() - next.from().x() - 0.5), Math.abs(player.getZ() - next.from().z() - 0.5)) <= IN_PLACE;
		return inside ? next : null;
	}

	/** All places on the way, or none when there is nowhere to go. */
	List<Pos> places() {
		return guide == null ? List.of() : places;
	}

	/** Whether the player is getting away from the mobs. */
	boolean isLeaving() {
		return leaving;
	}

	/** Whether the player is on their way to where archers do not see them. */
	boolean isHiding() {
		return hiding;
	}

	/** The mob to which the player goes, or null. */
	Mob mob() {
		return mob;
	}

	/** The mob to shoot at from here, or null. */
	Mob target() {
		return target != null && target.isAlive() ? target : null;
	}

	/** How much health it could cost to shoot at one from here, when that is too much, otherwise 0. */
	double tooMuch() {
		return tooMuch;
	}

	/** Whether an archer sees the player, who cannot shoot it either and has found no way to it and nothing to hide behind. */
	boolean leadsNowhere() {
		return nowhere;
	}

	/** Lets go of where to go and what to shoot at, because the player goes somewhere else first. The next {@link #tick} looks anew. */
	void forget() {
		sinceLook = BETWEEN_LOOKS;
		guide = null;
		next = null;
		mob = null;
		target = null;
		leaving = false;
		hiding = false;
	}

	/**
	 * Goes on, and looks for a new way once a second.
	 *
	 * @param mobs    those that are after the player
	 * @param archery how the player shoots from here
	 * @param heldUp  whether what is shot at them leaves them no time for that
	 */
	void tick(List<Mob> mobs, Grid grid, Pos place, Archery archery, boolean heldUp) {
		sinceLook++;
		// Whoever changes their mind in the middle of a shot never gets to shoot.
		if (target() != null && archery.isBusy()) return;
		boolean gone = mob != null && !mob.isAlive() || target != null && !target.isAlive();
		if (sinceLook <= BETWEEN_LOOKS && !gone && !(heldUp && target != null)) return;
		boolean stands = grid.standable(place) || hurdles.hangs();
		// Whoever is in the air finds no way to anywhere, so they keep to the one that they have, and look again as soon as they stand.
		if (!stands && guide != null && !gone && !Steps.hangs(player)) return;
		sinceLook = stands ? 0 : BETWEEN_LOOKS;
		nowhere = false;
		hiding = false;
		mob = null;
		target = null;
		tooMuch = 0;
		guide = null;
		next = null;
		List<Mob> byDistance = mobs.stream().sorted(Comparator.comparing(player::distanceToSqr)).toList();
		leaving = mayLeave && !mobs.isEmpty() && isTooDangerous(byDistance) && find(place, Refuge.awayFrom(mobs.stream().map(Course::pos).toList(), place, toward));
		if (leaving) return;
		List<Mob> archers = byDistance.stream().filter(MobFacts::shoots).toList();
		if (goToOneOf(archers, grid, place)) return;
		List<Mob> others = byDistance.stream().filter(one -> !MobFacts.shoots(one)).toList();
		// The bow is only for those to which there is no way, so the player first fights the others by hand. In water that is not known.
		Mob far = !stands ? null : byDistance.stream().filter(archery::canShoot).findFirst()
			.filter(_ -> others.stream().noneMatch(one -> leadsTo(one, MOST_PLACES))).orElse(null);
		List<Mob> seen = inSight(player, archers);
		if (far != null) {
			double cost = archery.cost(seen);
			if (!mayLeave || cost < Health.left(player)) {
				// Whoever cannot hide shoots all the same.
				if (!mayLeave || !heldUp || !hides(archers, seen, grid, place)) target = far;
				return;
			}
			tooMuch = cost;
		}
		if (hides(archers, seen, grid, place)) return;
		nowhere = !goToOneOf(others, grid, place) && !seen.isEmpty();
	}

	/**
	 * Whether there is a place where no archer sees the player, or else none of those that see them now. If so, they go there. Otherwise a step out of the sight of
	 * one could take them into that of another one, which has its bow drawn already, and so on to and fro.
	 *
	 * @param seen those of them that see the player now
	 */
	private boolean hides(List<Mob> archers, List<Mob> seen, Grid grid, Pos place) {
		hiding = !seen.isEmpty() && (hides(archers, grid, place) || seen.size() < archers.size() && hides(seen, grid, place));
		return hiding;
	}

	private boolean hides(List<Mob> archers, Grid grid, Pos place) {
		return find(place, Refuge.hidden(p -> archers.stream().anyMatch(archer -> sees(archer, grid, p))));
	}

	private boolean isTooDangerous(List<Mob> mobs) {
		List<Foe> foes = mobs.stream().map(one -> MobFacts.foe(player, one)).toList();
		return FightOdds.isToLeave(foes, Health.left(player), player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED), player.getFoodData().hasEnoughFood());
	}

	private boolean goToOneOf(List<Mob> mobs, Grid grid, Pos place) {
		mob = mobs.stream().filter(one -> find(place, beside(player, grid, one))).findFirst().orElse(null);
		return mob != null;
	}

	/** Whether there is a way to it after all, although it takes the player longer than they would go in a fight. This takes about a tick. */
	boolean hasLongWay(Mob mob) {
		return leadsTo(mob, PathFinder.MAX_VISITED);
	}

	private boolean leadsTo(Mob mob, int most) {
		return hurdles.to(beside(player, Walking.around(player), mob), most).found();
	}

	private static PathFinder.Target beside(LocalPlayer player, Grid grid, Mob mob) {
		return Refuge.beside(pos(mob), mob.getBbHeight(), p -> MobSight.isOpen(player, eyes(player, grid, p, 0, 0), mob));
	}

	private boolean find(Pos place, PathFinder.Target to) {
		Hurdles.Way way = hurdles.to(to, MOST_PLACES);
		if (!way.found()) return false;
		next = way.leg().next();
		places = way.places();
		guide = new Guide(way.leg().steps().isEmpty() ? List.of(place) : way.leg().steps(), Footwork.AHEAD);
		return true;
	}

	/** Where to go in this tick, or null. */
	Footwork.Goal goal(Ground ground, Pos place) {
		if (guide == null) return null;
		Pos to = guide.next(ground, place, player.getX(), player.getZ());
		double reach = mob == null || next != null ? 0 : MobSight.reachBeside(player, mob, 0);
		// Whoever is too high above it or too far below, has something like glass in front of it or a door to open, goes on to the end of the way, however near it is.
		if (reach == 0 || !to.equals(guide.end()) || !MobSight.isOpen(player, player.getEyePosition(), mob)) return new Footwork.Goal(to.x() + 0.5, to.z() + 0.5, IN_PLACE);
		return new Footwork.Goal(mob.getX(), mob.getZ(), reach + WIDTH * mob.getBbWidth() - CLOSER);
	}

	/**
	 * Where the player has their eyes when they stand there, so far beside the middle. On a block that is not quite full, such as soul sand, they stand higher than
	 * its bottom.
	 */
	private static Vec3 eyes(LocalPlayer player, Grid grid, Pos place, double x, double z) {
		return new Vec3(place.x() + 0.5 + x, Way.Spot.of(grid, place).y() + player.getEyeHeight(Pose.STANDING), place.z() + 0.5 + z);
	}

	/** Whether the archer could shoot at a player who stands there, also when they do not stand right in the middle. */
	private boolean sees(Mob archer, Grid grid, Pos place) {
		return Stream.of(-HALF_WIDTH, HALF_WIDTH).anyMatch(x -> Stream.of(-HALF_WIDTH, HALF_WIDTH).anyMatch(z -> {
			Vec3 eyes = eyes(player, grid, place, x, z);
			return player.level().clip(new ClipContext(archer.getEyePosition(), eyes, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, archer))
				.getType() == HitResult.Type.MISS;
		}));
	}

	private static Pos pos(Mob mob) {
		return new Pos(mob.getBlockX(), mob.getBlockY(), mob.getBlockZ());
	}
}
