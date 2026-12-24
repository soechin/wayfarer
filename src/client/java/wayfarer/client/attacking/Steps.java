package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.WalkInput;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.attacking.Blast;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.Footwork.Around;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.attacking.Melee;
import wayfarer.core.attacking.ShieldTiming;
import wayfarer.core.attacking.Shot;
import wayfarer.core.attacking.Weapon;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Stride.At;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Moves the player in a fight as {@link Footwork} says. Client thread only. */
final class Steps {
	/** Derived: half the width of the player, {@code Avatar.STANDING_DIMENSIONS}. */
	private static final double HALF_WIDTH = 0.3;
	/**
	 * Vanilla: a skeleton shoots when it has drawn its bow for 20 ticks ({@code RangedBowAttackGoal.tick}). Design choice: 2 less, because the
	 * client sees it later.
	 */
	private static final int DRAWN = 20 - 2;
	/** Vanilla: a mob waits at least this long with a loaded crossbow, and up to as long again ({@code RangedCrossbowAttackGoal.tick}). */
	private static final int LOADED = 20;
	/** Vanilla: a skeleton shoots from up to 15 blocks away ({@code AbstractSkeleton.bowGoal}). Design choice: a little more. */
	private static final double SHOTS_WITHIN = 20;
	/**
	 * Design choice: a mob that has not moved for this long does not come, such as one in a pit, so the player goes to it. Cost: when it does come
	 * then, they are too near for the first blow.
	 */
	private static final int STANDS = WaitLimits.SECOND / 2;
	/** Vanilla: how near a creeper begins to swell ({@code SwellGoal.canUse}). */
	private static final double SWELLS_WITHIN = 3;
	/** Design choice: what is slower lies in the ground, or falls down before it gets anywhere. */
	private static final double FLIES = 0.3;

	private final LocalPlayer player;
	private final Shield shield;
	private final WalkInput input = new WalkInput();
	private boolean stands = true;
	/** Where each mob was shown in the last tick, and for how many it has been there. */
	private final Map<Mob, Vec3> places = new HashMap<>();
	private final Map<Mob, Integer> still = new HashMap<>();
	/** For how many ticks each crossbow has been loaded, as far as the player has seen it. */
	private final Map<Mob, Integer> loaded = new HashMap<>();

	Steps(LocalPlayer player, Shield shield) {
		this.player = player;
		this.shield = shield;
	}

	/** Presses the keys for it. */
	ClientInput input() {
		return input;
	}

	boolean stands() {
		return stands;
	}

	void rest() {
		press(Step.NONE);
	}

	/** Takes note of what these mobs do; to be called in every tick. */
	void watch(List<Mob> mobs) {
		for (Mob mob : mobs) still.merge(mob, 0, (before, _) -> mob.position().equals(places.get(mob)) ? before + 1 : 0);
		for (Mob mob : mobs) places.put(mob, mob.position());
		boolean begins = loaded.isEmpty();
		for (Mob mob : mobs) loaded.merge(mob, CrossbowItem.isCharged(mob.getMainHandItem()) ? begins ? LOADED : 1 : 0, (before, now) -> now == 0 ? 0 : before + 1);
	}

	/** Whether something could hurt the player before their shield is up again when they hit this mob now. */
	boolean isOpenAfterHitting(Mob hit, List<Mob> mobs) {
		At here = new At(player.getX(), player.getZ());
		return mobs.stream().filter(MobFacts::swells).anyMatch(mob -> Shield.untilBlast((Creeper) mob) <= ShieldTiming.OPEN)
			|| mobs.stream().filter(mob -> !MobFacts.shoots(mob)).anyMatch(mob -> melee(mob, mob == hit).arrives(here, ShieldTiming.OPEN))
			|| shots(mobs).stream().anyMatch(shot -> shot.until(here) <= ShieldTiming.OPEN);
	}

	/**
	 * Takes the step that is best now. In water and on a ladder the player stays where they are, because the rules are those for the ground.
	 *
	 * @param mobs   those that are after the player
	 * @param goal   where to go, or null
	 * @param leaves whether they only want to get there
	 * @param hit    the mob that the player hits right now, so that they have to look at it, or null
	 */
	void take(List<Mob> mobs, Ground ground, Pos place, Goal goal, boolean leaves, Mob hit) {
		if (player.isInWater() || player.onClimbable()) {
			rest();
			return;
		}
		List<Melee> near = mobs.stream().filter(mob -> !MobFacts.swells(mob) && !MobFacts.shoots(mob)).map(mob -> melee(mob, mob == hit)).toList();
		List<Blast> blasts = mobs.stream().filter(MobFacts::swells).map(mob -> new Blast(mob.getX(), mob.getZ(), Shield.untilBlast((Creeper) mob), MobFacts.foe(player, mob).damage())).toList();
		Step step = Footwork.best(ground, place, PlayerMotion.of(player), player.getYRot(), hit == null && player.getFoodData().hasEnoughFood(),
			new Around(near, blasts, shots(mobs), goal, leaves, shield.untilUp()));
		if (step.sprints()) player.setYRot((float) step.yaw());
		press(step);
	}

	/** Whether a hit now does not draw the mob toward the player, who may have run away from it in the last tick. */
	boolean pushesAway(Mob mob) {
		double toward = Math.toDegrees(Math.atan2(player.getX() - mob.getX(), mob.getZ() - player.getZ()));
		return Footwork.pushesAway(player.isSprinting(), player.getYRot() - toward);
	}

	private void press(Step step) {
		stands = step.stands();
		input.set(step.keys(), step.jumps() && player.onGround(), step.sprints());
	}

	private Melee melee(Mob mob, boolean hit) {
		double half = mob.getBbWidth() / 2;
		AABB inside = MobSight.inside(mob);
		double higher = player.getEyeY() - Math.clamp(player.getEyeY(), inside.minY, inside.maxY);
		double range = player.entityInteractionRange();
		return new Melee(new At(mob.getX(), mob.getZ()), half, mob instanceof Creeper ? SWELLS_WITHIN : half + Shield.MOB_REACH + HALF_WIDTH,
			Math.sqrt(Math.max(0, range * range - higher * higher)) - half + inside.getXsize() / 2, hit ? Weapon.RECOVERY : mob.hurtTime, shield.quiet(mob),
			still.get(mob) > STANDS ? MobFacts.foe(player, mob).standing() : MobFacts.foe(player, mob));
	}

	private List<Shot> shots(List<Mob> mobs) {
		Stream<Shot> coming = mobs.stream().filter(mob -> untilShot(mob) < DRAWN && player.hasLineOfSight(mob))
			.map(mob -> Shot.coming(mob.getX(), mob.getZ(), untilShot(mob), loaded.get(mob) == 0 ? 0 : LOADED, MobFacts.arrow(player, mob)));
		List<Shot> shots = new ArrayList<>(coming.toList());
		for (Projectile one : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(SHOTS_WITHIN), one -> one.getOwner() != player)) {
			Vec3 v = one.getDeltaMovement();
			if (v.length() > FLIES) shots.add(Shot.flying(one.getX(), one.getZ(), v.x, v.z, one.tickCount, MobFacts.arrow(player, one)));
		}
		return shots;
	}

	/** In how many ticks it can shoot, or {@link #DRAWN} when it does not draw. */
	private int untilShot(Mob mob) {
		if (mob.isUsingItem() && mob.getUseItem().getItem() instanceof BowItem) return Math.max(0, DRAWN - mob.getTicksUsingItem());
		return loaded.get(mob) == 0 ? DRAWN : Math.max(0, LOADED - loaded.get(mob));
	}
}
