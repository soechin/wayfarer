package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.WalkInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Health;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.attacking.Approach;
import wayfarer.core.attacking.Fireball;
import wayfarer.core.attacking.Blast;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Me;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.attacking.Hurt;
import wayfarer.core.attacking.Melee;
import wayfarer.core.attacking.Patience;
import wayfarer.core.attacking.Shot;
import wayfarer.core.attacking.Weapon.Charge;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Body;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Moves the player in a fight as {@link Footwork} says. Client thread only. */
final class Steps {
	/**
	 * How soon after a mob has aimed the client is told of it. Measured: 77 arrows passed 0.12 blocks beside where the player was one tick before they were
	 * first seen, but 0.27 and 0.23 beside where they were a tick later or sooner; the bow was then shown as drawn for 19 ticks.
	 */
	private static final int TOLD_LATE = 1;
	/** Vanilla: a skeleton shoots when it has drawn its bow for so long ({@code RangedBowAttackGoal.tick}). */
	private static final int DRAWN = 20 - TOLD_LATE;
	/** Vanilla: a mob waits at least this long with a loaded crossbow, and up to as long again ({@code RangedCrossbowAttackGoal.tick}). */
	private static final int LOADED = 20 - TOLD_LATE;
	/**
	 * Vanilla: a skeleton shoots from up to 15 blocks away ({@code AbstractSkeleton.bowGoal}). Design choice: a little more. Cost: what flies in
	 * from farther away is seen late.
	 */
	private static final double SHOTS_WITHIN = 20;
	/**
	 * Design choice: a mob that has not come nearer for this long does not come, such as one in a pit or one that has lost interest, so the player goes to it.
	 * Cost: when it does come then, they are too near for the first blow.
	 */
	private static final int STANDS = WaitLimits.SECOND / 2;
	/** Vanilla: how near a creeper begins to swell ({@code SwellGoal.canUse}). */
	private static final double SWELLS_WITHIN = 3;
	/** Design choice: what is slower lies in the ground, or falls down before it gets anywhere. Cost: what flies very slowly is not stepped aside from. */
	private static final double FLIES = 0.3;

	/** For when there is nothing to hit. */
	private static final Charge NO_WEAPON = new Charge(1, 0);

	/**
	 * How far the player is with their hits.
	 *
	 * @param sent    the mob that they have hit without an answer yet, or null
	 * @param since   how many ticks ago that was
	 * @param open    those that they could hit right now
	 * @param calm    those that do nothing to them as long as they do not hit them
	 * @param hurt    the last hit that they have taken
	 * @param within  in how many ticks they have to get on, see {@link Patience#within}
	 */
	record Fighter(Mob sent, int since, Set<Mob> open, Set<Mob> calm, Hurt hurt, int within) {
	}

	/** For a player who {@link #hangs}: there the rules for steps do not hold, and as if there was no ground around them, they stay where they are. */
	static final Ground NO_GROUND = new Ground((_, _, _) -> Cell.AVOID);

	private final LocalPlayer player;
	private final Shield shield;
	private final WalkInput input = new WalkInput();
	private boolean stands = true;
	/** See {@link #isUnderFire}. */
	private boolean underFire;
	/** How each mob comes to the player, and for how many ticks it has not. */
	private final Map<Mob, Approach> approaches = new HashMap<>();
	private final Map<Mob, Integer> still = new HashMap<>();
	/** For how many ticks each crossbow has been loaded, as far as the player has seen it. */
	private final Map<Mob, Integer> loaded = new HashMap<>();

	Steps(LocalPlayer player, Shield shield) {
		this.player = player;
		this.shield = shield;
	}

	/** Whether the player swims, climbs above the ground or rides something. Whoever stands on the ground walks out of a vine or off a ladder as from anywhere. */
	static boolean hangs(LocalPlayer player) {
		return player.isPassenger() || player.isInWater() || player.onClimbable() && !player.onGround();
	}

	/** Presses the keys for it. */
	ClientInput input() {
		return input;
	}

	boolean stands() {
		return stands;
	}

	/** Whether what {@link #choose} has found best is also against what is shot at the player or about to explode, and not only against blows. */
	boolean isUnderFire() {
		return underFire;
	}

	void rest() {
		underFire = false;
		press(Step.NONE);
	}

	/** Takes note of what these mobs do; to be called in every tick. */
	void watch(List<Mob> mobs) {
		for (Mob mob : mobs) still.put(mob, comes(mob) ? 0 : still.get(mob) + 1);
		for (Mob mob : mobs) loaded.put(mob, Shot.loadedFor(loaded.get(mob), CrossbowItem.isCharged(mob.getMainHandItem()), LOADED));
	}

	/** Whether it has not come nearer for a while. */
	boolean isStill(Mob mob) {
		return still.getOrDefault(mob, 0) > STANDS;
	}

	private boolean comes(Mob mob) {
		return approaches.computeIfAbsent(mob, _ -> new Approach(STANDS)).comes(new At(mob.getX(), mob.getZ()), new At(player.getX(), player.getZ()), MobFacts.isThrown(mob));
	}

	/**
	 * What is best now.
	 *
	 * @param mobs   those that are after the player, the nearest first, and then what else they may hit
	 * @param ground where they can go, or null for a player who {@link #hangs}
	 * @param goal   where to go, or null
	 * @param leaves whether they only want to get there
	 */
	Choice choose(List<Mob> mobs, Ground ground, Pos place, Goal goal, boolean leaves, Fighter me) {
		List<Foe> foes = mobs.stream().map(mob -> MobFacts.foe(player, mob)).toList();
		double[] worth = FightOdds.worth(foes);
		List<Melee> near = IntStream.range(0, foes.size()).mapToObj(i -> melee(mobs.get(i), foes.get(i), worth[i], me)).toList();
		List<Blast> blasts = IntStream.range(0, foes.size()).filter(i -> MobFacts.swells(mobs.get(i)))
			.mapToObj(i -> new Blast(i, Shield.untilBlast((Creeper) mobs.get(i)), far -> MobFacts.blast(player, (Creeper) mobs.get(i), far))).toList();
		Charge charge = mobs.isEmpty() ? NO_WEAPON : Weapons.charge(player, mobs.getFirst());
		Me now = new Me(shield.untilUp(), me.sent() == null ? 0 : 1, charge, Health.left(player), me.hurt());
		Around around = new Around(near, blasts, shots(mobs, _ -> true), goal, leaves, now, me.within());
		underFire = around.isUnderFire();
		return Footwork.best(ground == null ? NO_GROUND : ground, place, PlayerMotion.of(player), player.getYRot(),
			me.sent() == null && player.getFoodData().hasEnoughFood(), around);
	}

	/**
	 * What is best now against what is shot at a player who shoots themselves. It leaves out what they do not step aside from: what can be hit, such as the
	 * fireball of a ghast, because {@link HittingBack} sends that back, and with a shield any other fireball, because one that misses sets fire to the ground
	 * and {@link Blocking} stops it.
	 *
	 * @param shield whether with their shield
	 * @param after  in how many ticks they begin with it, and stand there until then
	 * @return null when something hits them before that
	 */
	Choice aside(List<Mob> archers, Ground ground, Pos place, Hurt hurt, boolean shield, int after) {
		At here = new At(player.getX(), player.getZ());
		List<Optional<Shot>> shots = shots(archers, this::isToDodge).stream().map(shot -> shot.after(here, after)).toList();
		if (after > 0 && shots.stream().anyMatch(Optional::isEmpty)) return null;
		Me now = new Me(shield ? this.shield.untilUp() : Footwork.UNGUARDED, 0, NO_WEAPON, Health.left(player), hurt);
		return Footwork.best(ground, place, PlayerMotion.of(player), player.getYRot(), player.getFoodData().hasEnoughFood(),
			new Around(List.of(), List.of(), shots.stream().flatMap(Optional::stream).toList(), null, false, now, Patience.ANY_TIME));
	}

	/**
	 * What threatens a player who does something else than fight: what is shot at them, except for what {@link #aside} leaves out as well, and blows.
	 *
	 * @param mobs   those that are after them and that they do not hit
	 * @param goal   where to be, or null
	 * @param shield whether with their shield
	 */
	Around threats(List<Mob> mobs, Goal goal, Hurt hurt, boolean shield) {
		Fighter me = new Fighter(null, 0, Set.of(), Set.of(), hurt, Patience.ANY_TIME);
		List<Melee> near = mobs.stream().filter(mob -> !MobFacts.shoots(mob)).map(mob -> melee(mob, MobFacts.foe(player, mob), 0, me).notToHit()).toList();
		return new Around(near, List.of(), shots(mobs, this::isToDodge), goal, false,
			new Me(shield ? this.shield.untilUp() : Footwork.UNGUARDED, 0, NO_WEAPON, Health.left(player), hurt), Patience.ANY_TIME);
	}

	private boolean isToDodge(Projectile one) {
		return !one.isPickable() && !(Shield.isReady(player) && one instanceof AbstractHurtingProjectile);
	}

	/** Takes that step. */
	void take(Step step) {
		if (step.sprints() || step.stands()) player.setYRot((float) step.yaw());
		press(step);
	}

	/** Whether a hit now does not draw the mob toward the player, who may have run away from it in the last tick. */
	boolean pushesAway(Mob mob) {
		double toward = Math.toDegrees(Math.atan2(player.getX() - mob.getX(), mob.getZ() - player.getZ()));
		return Footwork.pushesAway(player.isSprinting(), player.getYRot() - toward);
	}

	private void press(Step step) {
		stands = step.stands();
		// Whoever is attacked on a ladder gets down to a floor, where they can defend themselves, but does not let go high above it.
		boolean holdsOn = stands && RestInput.slides(player) && !Walking.climbing(player).slidesToFloor(BlockSurroundings.pos(player.blockPosition()));
		if (holdsOn || stands && RestInput.burns(player)) input.sneak(Keys.NONE, false);
		else input.set(step.keys(), step.jumps() && player.onGround(), step.sprints());
	}

	private Melee melee(Mob mob, Foe foe, double worth, Fighter me) {
		double half = mob.getBbWidth() / 2;
		boolean calm = me.calm().contains(mob);
		// A creeper that swells and an archer stay where they are.
		boolean stays = calm || isStill(mob) || MobFacts.swells(mob) || MobFacts.shoots(mob);
		return new Melee(new At(mob.getX(), mob.getZ()), half, mob instanceof Creeper ? SWELLS_WITHIN : half + foe.reach() + Body.HALF_WIDTH,
			higher -> MobSight.reachBeside(player, mob, higher) - half + MobSight.inside(mob).getXsize() / 2, higher -> !stays || mob instanceof Creeper || isLevel(mob, higher), mob.hurtTime, calm ? Melee.CALM : shield.quiet(mob),
			mob == me.sent() ? Math.max(0, Melee.UNTIL_HIT - me.since()) : Melee.NOT_SENT, me.open().contains(mob), worth, stays ? foe.standing() : foe,
			(at, higher) -> MobSight.isOpen(player, new Vec3(at.x(), player.getEyeY() + higher, at.z()), mob));
	}

	/**
	 * Whether a mob that stays where it is can strike the player when they are so much higher than now. Vanilla: it strikes to the sides, and only what is
	 * partly as high up as its own body ({@code Mob.getAttackBoundingBox}). One that comes is as high up as they are when it gets to them.
	 * A creeper swells at any height ({@code SwellGoal.canUse}).
	 */
	private boolean isLevel(Mob mob, double higher) {
		return player.getBoundingBox().maxY + higher > mob.getBoundingBox().minY && player.getBoundingBox().minY + higher < mob.getBoundingBox().maxY;
	}

	/** @param flying which of those in the air count */
	private List<Shot> shots(List<Mob> mobs, Predicate<Projectile> flying) {
		Stream<Shot> coming = mobs.stream().filter(mob -> untilShot(mob) < DRAWN && player.hasLineOfSight(mob))
			.map(mob -> Shot.coming(mob.getX(), mob.getZ(), untilShot(mob), loaded.get(mob) == 0 ? 0 : LOADED, MobFacts.difficulty(player).spread(),
				MobFacts.shot(player, mob, mob)));
		List<Shot> shots = new ArrayList<>(coming.toList());
		for (Projectile one : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(SHOTS_WITHIN), one -> one.getOwner() != player && flying.test(one))) {
			Vec3 v = steady(one);
			if (v.length() > FLIES) shots.add(Shot.flying(one.getX(), one.getZ(), v.x, v.z, one.tickCount, MobFacts.shot(player, one, one.getOwner())));
		}
		return shots;
	}

	/** How it flies, or for one that gets faster how it would have to fly to be at the player at the same time without that. */
	private Vec3 steady(Projectile one) {
		Vec3 v = one.getDeltaMovement();
		return one instanceof AbstractHurtingProjectile fast
			? v.normalize().scale(new Fireball(v.length(), fast.accelerationPower).steady(one.distanceTo(player))) : v;
	}

	/** In how many ticks it can aim, or {@link #DRAWN} when it does not draw. */
	private int untilShot(Mob mob) {
		if (mob.isUsingItem() && mob.getUseItem().getItem() instanceof BowItem) return Math.max(0, DRAWN - mob.getTicksUsingItem());
		return loaded.get(mob) == 0 ? DRAWN : Math.max(0, LOADED - loaded.get(mob));
	}
}
