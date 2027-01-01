package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.monster.warden.AngerLevel;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.zombie.RangedZombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.AttackRules.Spared;
import wayfarer.core.attacking.Difficulty;
import wayfarer.core.attacking.DragonRules;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.FightOdds.Attack;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.attacking.FightOdds.Hurl;
import wayfarer.core.attacking.FightOdds.Strikes;
import wayfarer.core.attacking.Melee;
import wayfarer.core.attacking.MobKind;
import wayfarer.core.attacking.Patience;
import wayfarer.core.nav.Body;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** What the client knows about a mob that matters in a fight. Client thread only. */
final class MobFacts {
	/** Vanilla: what a charged creeper adds to {@code Creeper.explosionRadius}, which is 3 as a rule ({@code Creeper.explodeCreeper}). */
	private static final int BLAST_RADIUS = 3;
	private static final int TIMES_WHEN_CHARGED = 2;
	/** Measured: zombies were kept off as well with a wall 3.5 blocks away from the player as without one. */
	private static final int ROOM = 3;
	/** Measured: with that wall, a creeper explodes closer to the player. Derived: without one it is pushed to 4.5 blocks. */
	private static final int ROOM_FOR_A_CREEPER = 5;
	/** Vanilla: how far beside a mob a sword also hits, and how far from the player ({@code Player.doSweepAttack}). */
	private static final AABB SWEEP = new AABB(-1, -0.25, -1, 1, 0.25, 1);
	private static final double SWEEP_REACH = 3;

	/**
	 * How many game ticks after a blow the next one can come, for those that do not strike once in a {@link Patience#ROUND} like most. Vanilla: {@code MeleeAttack.create} in {@code
	 * HoglinAi}, {@code Zoglin}, {@code CreakingAi} and {@code WardenAi}, the goal in {@code Frostbite}, and {@code AbstractCubeMob.playerTouch}, by which
	 * a {@code Slime} and a {@code MagmaCube} hurt whenever the player touches them.
	 */
	private static final Map<EntityType<?>, Integer> EVERY = Map.of(EntityTypes.HOGLIN, 40, EntityTypes.ZOGLIN, 40, EntityTypes.CREAKING, 40,
		EntityTypes.WARDEN, 18, EntityTypes.FROSTBITE, 30, EntityTypes.SLIME, 1, EntityTypes.MAGMA_CUBE, 1);
	/** Vanilla: the same for the young of hoglins and zoglins ({@code HoglinAi}, {@code Zoglin}). */
	private static final int EVERY_WHEN_YOUNG = 15;

	/** Vanilla: the name of what an angry {@code Enderman} or {@code ZombifiedPiglin} has added to its movement speed ({@code SPEED_MODIFIER_ATTACKING_ID}). */
	private static final Identifier ANGER = Identifier.withDefaultNamespace("attacking");
	/** Derived: halfway between how wide a shulker opens to peep, 0.3, and to shoot, 1 (vanilla: {@code ShulkerPeekGoal} and {@code ShulkerAttackGoal}). */
	private static final float OPEN = 0.65F;

	/** Vanilla: a mob needs only so much of the speed at which the spear of a player does anything ({@code KineticWeapon.damageEntities}). */
	private static final float LEAST_OF_A_MOB = 0.2F;

	private MobFacts() {
	}

	/** Why the player does not attack the mob, or null. */
	static Spared spared(Mob mob) {
		if (mob instanceof AbstractVillager || mob instanceof AbstractGolem && !(mob instanceof Enemy) || mob instanceof Allay) return Spared.OF_A_VILLAGE;
		if (Nearby.isTame(mob)) return Spared.TAME;
		if (mob.hasCustomName()) return Spared.NAMED;
		if (mob.isLeashed()) return Spared.ON_A_LEAD;
		return mob instanceof EnderDragon ? Spared.IN_PARTS : null;
	}

	/**
	 * Whether it can hurt the player. Vanilla: after {@code /tick freeze} nothing but players does anything ({@code TickRateManager.isEntityFrozen}), and a
	 * mob cannot be hurt a second time either, so a fight would not end before the game goes on.
	 */
	static boolean hitsBack(Mob mob) {
		return kind(mob).hurtsPlayers(mob instanceof Enemy || mob instanceof NeutralMob) && !mob.level().tickRateManager().isEntityFrozen(mob);
	}

	/** Whether the player hits back when it hurts them. A goat or a llama does so only once, and may belong to somebody. */
	static boolean mayFight(Mob mob) {
		return (mob instanceof Enemy || mob instanceof NeutralMob) && hitsBack(mob) && spared(mob) == null;
	}

	/** Whether it attacks from afar, and so stays away. Vanilla: a drowned comes close without a trident, and a skeleton without a bow. */
	static boolean shoots(Mob mob) {
		ItemStack held = mob.getMainHandItem();
		return kind(mob).alwaysShoots() || mob instanceof RangedAttackMob && (held.getItem() instanceof ProjectileWeaponItem || held.is(Items.TRIDENT)
			|| mob instanceof RangedZombie zombie && held.is(zombie.getRangedWeaponType()));
	}

	/**
	 * Whether an arrow hurts it now. Vanilla: not a closed shulker ({@code Shulker.hurtServer}), nor a wither with half of its health or less ({@code
	 * WitherBoss.hurtServer}).
	 */
	static boolean feelsArrows(Mob mob) {
		if (mob instanceof Shulker shulker && shulker.getClientPeekAmount(1) == 0 || mob instanceof WitherBoss wither && wither.isPowered()) return false;
		return kind(mob).feelsArrows();
	}

	/** Whether it is a creeper that is about to explode. Vanilla: it does not look angry meanwhile, because it stops going after the player. */
	static boolean swells(Mob mob) {
		return mob instanceof Creeper creeper && creeper.getSwellDir() > 0;
	}

	/**
	 * Whether it is a hostile mob near the player that is after somebody now, which is as a rule the player. Vanilla: never one in creative or spectator
	 * mode ({@code Player.canBeSeenAsEnemy}). Design choice: one that does not show it is after them when they see it. Vanilla: a slime looks for players
	 * that it sees within 16 blocks every half second on average ({@code NearestAttackableTargetGoal}). Cost: now and then an action ends for one that has
	 * not noticed the player yet.
	 */
	static boolean attacks(LocalPlayer player, Mob mob) {
		return !isAppeased(player, mob) && isAfterSomebody(player, mob);
	}

	/**
	 * Whether it does nothing to the player until something makes it angry at them, so that it looks angry because of somebody else as a rule. Cost: when that
	 * was the player without a hit, as for one who opens a chest near piglins, it gets in the first blow.
	 */
	static boolean livesInPeace(LocalPlayer player, Mob mob) {
		return mob instanceof NeutralMob || isAppeased(player, mob);
	}

	/** Vanilla: a piglin is no neutral mob, but one who wears gold is left alone by it ({@code PiglinAi.findNearestValidAttackTarget}), though not by a brute. */
	private static boolean isAppeased(LocalPlayer player, Mob mob) {
		return mob instanceof Piglin && PiglinAi.isWearingSafeArmor(player);
	}

	/** The same as {@link #attacks} for one that is known to be after the player if it is after anybody. */
	static boolean isAfterSomebody(LocalPlayer player, Mob mob) {
		return !player.getAbilities().invulnerable && mob instanceof Enemy
			&& (looksAngry(mob) || swells(mob) || aims(mob) || kind(mob).showsNothing() && player.hasLineOfSight(mob))
			&& hitsBack(mob) && spared(mob) == null;
	}

	/** Vanilla: some have a sign of their own instead of the one that most have, which their goals and behaviors never set ({@code Mob.isAggressive}). */
	private static boolean looksAngry(Mob mob) {
		return switch (mob) {
			case Creaking creaking -> creaking.isActive();
			case Vex vex -> vex.isCharging();
			case Warden warden -> AngerLevel.byAnger(warden.getClientAngerLevel()).isAngry();
			default -> mob.isAggressive();
		};
	}

	/** Whether it is about to shoot, as far as that is seen. Some do not show it, such as a witch. */
	private static boolean aims(Mob mob) {
		return switch (mob) {
			case Blaze blaze -> blaze.isOnFire();
			case Breeze breeze -> breeze.hasPose(Pose.SHOOTING);
			case Ghast ghast -> ghast.isCharging();
			case Guardian guardian -> guardian.hasActiveAttackTarget();
			case Shulker shulker -> shulker.getClientPeekAmount(1) > OPEN;
			case SpellcasterIllager illager when illager.isCastingSpell() -> true;
			case WitherBoss wither -> wither.getAlternativeTarget(0) > 0;
			default -> mob.isUsingItem() && mob.getUseItem().getItem() instanceof ProjectileWeaponItem || CrossbowItem.isCharged(mob.getMainHandItem());
		};
	}

	/** Whether it can hurt the player before they could step out of its way: it aims at them, or is nearly there. */
	static boolean isAboutToHurt(LocalPlayer player, Mob mob) {
		if (aims(mob) && player.hasLineOfSight(mob)) return true;
		MobSight sight = MobSight.of(player, mob);
		double soon = player.entityInteractionRange() + Footwork.HEAD_START * foe(player, mob).step();
		return sight.aim() != null || sight.blocker() == null && sight.distance() < soon && player.hasLineOfSight(mob);
	}

	/**
	 * What matters about the mobs to reckon with when the player fights this one: it, those that attack them already, and those that it calls.
	 *
	 * @param here whether the fight is where the player is now. Design choice: before they go to it, there counts as room to push the mobs away, because how much
	 *             there really is shows only where the fight begins. Cost: they can go there for nothing.
	 */
	static List<Foe> foes(LocalPlayer player, Mob mob, boolean here) {
		// Vanilla: when a neutral mob is hurt, the others of its kind get angry, too (HurtByTargetGoal.setAlertOthers); only endermen fight alone.
		boolean calls = mob instanceof NeutralMob && !(mob instanceof Enderman);
		Stream<Mob> kin = !calls ? Stream.empty() : Nearby.of(Mob.class, mob).stream().filter(other -> other.getType() == mob.getType() && spared(other) == null);
		Stream<Mob> others = Stream.concat(Nearby.of(Mob.class, player).stream().filter(other -> attacks(player, other)), kin).filter(other -> other != mob).distinct();
		return Stream.concat(Stream.of(mob), others.sorted(Comparator.comparing(player::distanceToSqr))).map(one -> foe(player, one, here)).toList();
	}

	/** What matters about a mob for how the fight ends, also when it does not hit back. */
	static Foe foe(LocalPlayer player, Mob mob) {
		return foe(player, mob, true);
	}

	private static Foe foe(LocalPlayer player, Mob mob, boolean here) {
		boolean hitsBack = hitsBack(mob);
		boolean room = !here || hasRoom(player, mob, mob instanceof Creeper ? ROOM_FOR_A_CREEPER : ROOM);
		boolean blocked = hitsBack && Shield.isReady(player) && Shield.isFor(mob);
		Attack attack = mob instanceof Creeper ? Attack.EXPLODES : shoots(mob) ? Attack.SHOOTS : Attack.HITS;
		return new Foe(Weapons.hits(player, mob), speed(mob), resistance(mob), room, above(mob),
			new Strikes(attack, reach(mob), hitsBack ? damage(player, mob, room) : _ -> 0, every(mob), blocked, hurl(mob)));
	}

	/**
	 * How fast it comes at the player, as the movement speed. Vanilla: a rider moves what it rides ({@code Mob.getNavigation}), and that gets faster while the rider
	 * charges with a spear ({@code SpearUseGoal.tick}).
	 */
	private static double speed(Mob mob) {
		// Vanilla: it cannot move a boat or a minecart.
		if (!(mob.getRootVehicle() instanceof Mob mover)) return 0;
		// Vanilla: anger makes only its own legs faster, and an angry piglin does not look angry for half a second after each blow (ZombieAttackGoal.tick).
		boolean angry = mover != mob || mob.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(ANGER);
		return mover.getAttributeValue(Attributes.MOVEMENT_SPEED) * kind(mob).pace(shoots(mob), angry) * (spear(mob) == null ? 1 : mover.chargeSpeedModifier());
	}

	/** Which part of a push it does not feel. Vanilla: what one does to a rider is gone in the next tick ({@code Entity.rideTick}). */
	private static double resistance(Mob mob) {
		return mob.isPassenger() ? 1 : usual(mob).getValue(Attributes.KNOCKBACK_RESISTANCE);
	}

	/** Whether a hit still throws it, so that where it goes does not say what it is up to. */
	static boolean isThrown(Mob mob) {
		return mob.hurtTime > 0 && resistance(mob) < 1;
	}

	/**
	 * How far from its body it hits. Vanilla: what it holds can have a reach of its own, as a spear has, and a rider hits from where the body ends that carries it
	 * ({@code Mob.isWithinMeleeAttackRange} and {@code getAttackBoundingBox}).
	 */
	private static double reach(Mob mob) {
		AttackRange range = mob.getActiveItem().get(DataComponents.ATTACK_RANGE);
		double beside = mob.getVehicle() == null ? 0 : Math.max(0, mob.getVehicle().getBbWidth() - mob.getBbWidth()) / 2;
		return beside + (range == null ? Melee.MOB_REACH : range.effectiveMaxRange(mob));
	}

	/** What it charges with, or null when it holds no spear. */
	private static KineticWeapon spear(Mob mob) {
		return mob.getMainHandItem().get(DataComponents.KINETIC_WEAPON);
	}

	/** Vanilla: only {@code Hoglin}, {@code Zoglin} and {@code Ravager} do something of their own in {@code blockedByItem}. */
	private static Hurl hurl(Mob mob) {
		if (mob instanceof Ravager) return Hurl.FAR;
		return mob instanceof HoglinBase && !mob.isBaby() ? Hurl.ANYWHERE : Hurl.AS_USUAL;
	}

	/** How many game ticks after a blow of it the next one can come. */
	static int every(Mob mob) {
		return mob instanceof HoglinBase && mob.isBaby() ? EVERY_WHEN_YOUNG : EVERY.getOrDefault(mob.getType(), Patience.ROUND);
	}

	/** How many game ticks go by from one of its shots to the next. */
	static int shotEvery(LocalPlayer player, Mob mob) {
		return kind(mob).shotEvery(difficulty(player) == Difficulty.HARD);
	}

	/** What one hit, arrow or explosion of it costs the player with what they wear, by how many blocks they get closer to each other in that tick. */
	private static DoubleUnaryOperator damage(LocalPlayer player, Mob mob, boolean room) {
		// One that another mod adds need not have it.
		double blow = kind(mob).damage(usual(mob).hasAttribute(Attributes.ATTACK_DAMAGE) ? usual(mob).getValue(Attributes.ATTACK_DAMAGE) : 0);
		KineticWeapon spear = spear(mob);
		if (spear != null) {
			double least = spear.damageConditions().map(KineticWeapon.Condition::minRelativeSpeed).orElse(Float.MAX_VALUE) * LEAST_OF_A_MOB;
			return closer -> hurts(player, mob, FightOdds.charge(blow, closer, spear.damageMultiplier(), least));
		}
		double damage = shoots(mob) ? shot(player, mob, mob) : hurts(player, mob, mob instanceof Creeper creeper ? FightOdds.blast(radius(creeper), room)
			: Weapons.modifiers(mob.getMainHandItem()).compute(Attributes.ATTACK_DAMAGE, blow, EquipmentSlot.MAINHAND));
		return _ -> damage;
	}

	private static MobKind kind(Mob mob) {
		int size = mob instanceof Phantom phantom ? phantom.getPhantomSize() : mob instanceof AbstractCubeMob cube ? cube.getSize() : 0;
		return new MobKind(MobSight.id(mob.getType()), mob.isBaby(), size);
	}

	/** What the explosion of a creeper costs the player with what they wear when it is so many blocks away. */
	static double blast(LocalPlayer player, Creeper creeper, double far) {
		return hurts(player, creeper, FightOdds.blast(radius(creeper), far));
	}

	private static double radius(Creeper creeper) {
		return creeper.isPowered() ? BLAST_RADIUS * TIMES_WHEN_CHARGED : BLAST_RADIUS;
	}

	/** What is left of a damage by that mob after difficulty and armor. */
	private static double hurts(LocalPlayer player, Mob mob, double damage) {
		return Weapons.afterArmor(player, difficulty(player).scale(damage), player.damageSources().mobAttack(mob));
	}

	/**
	 * What an arrow or the like costs the player with what they wear.
	 *
	 * @param shooter whose it is, or null when nobody knows
	 */
	static double shot(LocalPlayer player, Entity shot, Entity shooter) {
		double damage = shooter instanceof Mob mob ? kind(mob).shot() : MobKind.ARROW;
		return Weapons.afterArmor(player, difficulty(player).scale(damage), player.damageSources().thrown(shot, shooter));
	}

	/** What a pass of the ender dragon costs the player at most with what they wear. */
	static double pass(LocalPlayer player, Mob dragon) {
		return DragonRules.pass(head(player, dragon), difficulty(player).scale(DragonRules.BREATH));
	}

	/** What a blow of its head costs them with what they wear. */
	static double head(LocalPlayer player, Mob dragon) {
		return hurts(player, dragon, DragonRules.HEAD);
	}

	/**
	 * What it costs them when it flies through them: a blow of its head and one of a wing. Vanilla: after one, only a greater one counts for half a second ({@code
	 * LivingEntity.hurtServer}). Measured on hard in iron armor: the most that one of 230 charges took was this, 14.6, without the fall after it.
	 */
	static double charge(LocalPlayer player, Mob dragon) {
		return head(player, dragon) + hurts(player, dragon, DragonRules.WING);
	}

	static Difficulty difficulty(LocalPlayer player) {
		return Difficulty.valueOf(player.level().getDifficulty().name());
	}

	/** What every one of its kind begins with, because the server does not tell all of what this one has. */
	@SuppressWarnings("unchecked") // the type of a living entity is one of a living entity
	private static AttributeSupplier usual(LivingEntity mob) {
		return DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) mob.getType());
	}

	/**
	 * Whether nothing keeps the mob from being pushed away when it stands before the player, such as the steps of a stairway that it comes down.
	 */
	private static boolean hasRoom(LocalPlayer player, Mob mob, int blocks) {
		Vec3 way = mob.position().subtract(player.position()).horizontal().normalize();
		return way.lengthSqr() > 0 && IntStream.rangeClosed(1, blocks)
			.allMatch(far -> player.level().noCollision(player, player.getBoundingBox().move(way.scale(far))));
	}

	/** How much room is above the mob, up to the height of a jump, because no push lifts it higher. */
	private static double above(Mob mob) {
		AABB body = mob.getBoundingBox();
		return Shapes.collide(Direction.Axis.Y, body, mob.level().getBlockCollisions(mob, body.expandTowards(0, Body.JUMP_HEIGHT, 0)), Body.JUMP_HEIGHT);
	}

	/** Whether a sword that hits that part of the mob would also hit something beside it that is not to be hit. */
	static boolean hasBystander(LocalPlayer player, Mob mob, AABB part) {
		AABB swept = part;
		swept = new AABB(swept.minX + SWEEP.minX, swept.minY + SWEEP.minY, swept.minZ + SWEEP.minZ, swept.maxX + SWEEP.maxX, swept.maxY + SWEEP.maxY,
			swept.maxZ + SWEEP.maxZ);
		return !player.level().getEntitiesOfClass(LivingEntity.class, swept, beside -> beside != player && beside != mob && beside.isAlive()
			&& beside.distanceToSqr(player) < SWEEP_REACH * SWEEP_REACH && !mayBeHit(player, beside, mob)).isEmpty();
	}

	/** Whether it is no harm when a sword that is meant for that mob hits this one as well. What carries one of them into the fight is a part of it, such as a horse or a chicken. */
	private static boolean mayBeHit(LocalPlayer player, Entity beside, Mob meant) {
		return mayBeShot(player, beside, meant.getType()) || beside instanceof Mob mob && spared(mob) == null
			&& (mob instanceof Enemy && !livesInPeace(player, mob) || mob.getPassengers().stream().anyMatch(rider -> rider == meant || mayBeHit(player, rider, meant)));
	}

	/**
	 * Whether it is no harm when an arrow that is meant for a mob of that kind meets this one. An arrow flies farther than a sword reaches, to where hostile
	 * mobs have not noticed the player yet, such as piglins. So of these only those may be hit that are after them already.
	 *
	 * @param kind null when it is meant for no mob
	 */
	static boolean mayBeShot(LocalPlayer player, Entity beside, EntityType<?> kind) {
		return beside instanceof Mob mob && spared(mob) == null && (mob.getType() == kind || attacks(player, mob));
	}
}
