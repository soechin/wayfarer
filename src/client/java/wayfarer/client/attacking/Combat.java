package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Hand;
import wayfarer.client.nav.SteppingDown;
import wayfarer.client.nav.Walking;
import wayfarer.client.attacking.Steps.Fighter;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.Health;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.AttackRules;
import wayfarer.core.attacking.AttackRules.Candidate;
import wayfarer.core.attacking.AttackRules.Trait;
import wayfarer.core.attacking.Evasion;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.FightProgress;
import wayfarer.core.attacking.FightProgress.Click;
import wayfarer.core.attacking.Footwork.Choice;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.attacking.Footwork.Step;
import wayfarer.core.attacking.Hurt;
import wayfarer.core.attacking.Loot;
import wayfarer.core.attacking.Patience;
import wayfarer.core.breaking.Drops;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.shooting.Aim;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * How the player fights, whether the AI has asked for it or not: they go where {@link Course} leads, step out of the way of blows and arrows
 * meanwhile, and hit what comes into reach, by turns when there are several.
 *
 * <p>Vanilla: a hit pushes a mob away, however little it hurts ({@code LivingEntity.dealDefaultKnockback}), and the player reaches farther
 * than most mobs. So hitting each time it counts keeps them off.
 */
final class Combat {
	/**
	 * What to hit now.
	 *
	 * @param mob     null when none is in reach
	 * @param refused the reply when none of the kind that was asked for is in reach or coming, otherwise null
	 * @param prey    an animal of that kind to go after, or null
	 * @param more    whether any mob is after the player
	 */
	record Found(Mob mob, Vec3 aim, ToolResult refused, Mob prey, boolean more) {
		/** Whether the player goes after an animal now, which they do only while nothing is after them. */
		boolean isHunt() {
			return prey != null && !more;
		}
	}

	/**
	 * Design choice: a mob that is there in this time still belongs to the fight. Cost: the fight is over although one farther away is still coming,
	 * and begins anew when it is there.
	 */
	private static final int SOON = 3 * WaitLimits.SECOND;
	private final LocalPlayer player;
	/** The kind that the AI wants to be attacked, or null when the player only defends themselves. */
	private final EntityType<?> wanted;
	private final FightProgress progress;
	private final Harm harm;
	private final Footing footing = new Footing();
	private final SteppingDown down = new SteppingDown();
	private final Course course;
	private final Steps steps;
	private final Shield shield;
	private final Archery archery;
	private final Evasion evasion = new Evasion();
	private boolean steppingBack;
	/** Whether they get down from something that is no floor, such as a stalagmite, because no way begins there and they could not step aside. */
	private boolean steppingDown;
	/** Those that the player has hit, and when they did so last, in game time. */
	private final Map<Mob, Long> struck = new HashMap<>();
	/** Those that have been after somebody in this fight, or that the player shoots at. Vanilla: a spider that leaps at the player does not look angry meanwhile. */
	private final Set<Mob> angry;
	/** The one to hit or to go after, or the last such one as long as it is alive, or null. */
	private Mob foe;
	/** The mob that was clicked on last, or null. */
	private Mob clicked;
	/** Whether that was in the last tick. */
	private boolean justClicked;
	/** Whether the player has shot an arrow in the last tick. */
	private boolean hasShot;
	/** How many ticks ago that was. */
	private int sinceClick;
	private final Patience patience = new Patience();
	/** How far it was in the last tick to where the player goes. */
	private double far;
	/** The kinds of those that the player has killed, one for each. */
	private final List<EntityType<?>> killed = new ArrayList<>();
	/** Where the last one of the wanted kind died, or null. */
	private BlockPos place;
	/** The kinds of those that have died of something else meanwhile, one for each. */
	private final List<EntityType<?>> died = new ArrayList<>();
	/** When the last one of all these died, in game time. */
	private long lastDeath;
	private final Loot loot;
	/** For how many ticks the player has waited for it. */
	private int waitedForLoot;
	/** Whether a creeper has blown up. */
	private boolean blewUp;
	/** Whether one has gone away. */
	private boolean gone;
	/** Those of which one of these is noted already. */
	private final Set<Mob> over = new HashSet<>();

	/**
	 * @param wanted    the kind to attack also when it does not attack the player, or null
	 * @param attackers those that are after the player already, as far as that is known
	 * @param course    where to go meanwhile
	 */
	Combat(LocalPlayer player, EntityType<?> wanted, Collection<Mob> attackers, Course course) {
		this.player = player;
		this.wanted = wanted;
		progress = new FightProgress(wanted != null);
		angry = new HashSet<>(attackers);
		harm = new Harm(player);
		shield = new Shield(player);
		steps = new Steps(player, shield);
		archery = new Archery(player);
		this.course = course;
		// Vanilla: the client knows of none that is farther away. Those come nearer when the player goes after an animal.
		double known = SectionPos.sectionToBlockCoord(EntityTypes.ITEM.clientTrackingRange());
		loot = new Loot(ItemsAround.read(player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(known))));
	}

	/** Why the player had better not shoot at the one of the wanted kind that they could, or null. To be asked after {@link #canShoot}. */
	ToolResult tooDangerous() {
		return course.tooMuch() == 0 ? null : FightOdds.refusal("the " + MobSight.id(wanted), "bow", course.tooMuch(), Health.left(player));
	}

	ClientInput input() {
		if (steppingDown) return down.input();
		return steppingBack ? footing.input() : steps.input();
	}

	/** The kinds of those that the player has killed, one for each. */
	List<EntityType<?>> killed() {
		return killed;
	}

	/** Where the last one of the wanted kind died, or null. */
	BlockPos place() {
		return place;
	}

	/** The kinds of those that have died of something else meanwhile, as in the sun, one for each. */
	List<EntityType<?>> died() {
		return died;
	}

	boolean blewUp() {
		return blewUp;
	}

	/** Whether one has gone away, or nothing is known of what became of any. */
	boolean isGone() {
		return gone || killed.isEmpty() && died.isEmpty() && !blewUp;
	}

	/** The one that the player fights now, also while it is out of reach for a moment, or else the one to which they go, or null. */
	Mob foe() {
		if (course.target() != null) return course.target();
		return foe != null && foe.isAlive() ? foe : course.mob();
	}

	/** Whether the player has not fought to the end but got away, or is about to. When none is left there was nothing to get away from. */
	boolean gotAway() {
		return course.isLeaving() && (gone || !alive().isEmpty());
	}

	/** Those near the player that lie there now, the nearest first. */
	private List<Drops.Item> items() {
		return ItemsAround.read(Nearby.of(ItemEntity.class, player).stream().sorted(Comparator.comparing(player::distanceToSqr)).toList());
	}

	/**
	 * Whether what the mobs have dropped does not lie on the ground yet. The player stands still meanwhile. To be called in every tick in which nothing is
	 * after them any more. It lasts at most {@link Drops#MAX_TICKS} in a fight.
	 */
	boolean awaitsLoot() {
		if (killed.isEmpty() && died.isEmpty() || gotAway() || waitedForLoot >= Drops.MAX_TICKS) return false;
		if (!loot.isComing(items(), player.level().getGameTime() - lastDeath)) return false;
		waitedForLoot++;
		rest();
		return true;
	}

	/** Has the player stand still in the coming tick, for when they have nothing to do but wait. */
	void rest() {
		justClicked = false;
		steppingBack = false;
		steppingDown = false;
		steps.rest();
		shield.lower();
		archery.lower();
	}

	/** Adds what the mobs have dropped and still lies there, in short, at the end of a line. */
	Kv addLootTo(Kv line) {
		return killed.isEmpty() && died.isEmpty() ? line : loot.addTo(line, items());
	}

	/** Those that are after the player or were hit, and are still alive. */
	List<Mob> alive() {
		return Stream.concat(angry.stream(), struck.keySet().stream()).filter(Mob::isAlive).distinct().toList();
	}

	/**
	 * Those of them that shoot, such as one from which the player hides. Vanilla: some hit from farther away than the player looks for mobs, a ghast from up
	 * to 64 blocks ({@code Ghast.GhastShootFireballGoal}).
	 */
	List<Mob> archers() {
		return alive().stream().filter(MobFacts::shoots).toList();
	}

	/** The one that the player has hit last, or tried to, or null. */
	Mob clicked() {
		return clicked;
	}

	/** Goes on with what {@link #look} has found. */
	FightProgress.State tick(Found found) {
		Click click = !justClicked ? Click.NONE : ((AttackKey) Minecraft.getInstance()).wayfarer$attacked() ? Click.SENT : Click.MISSED;
		justClicked = false;
		boolean reacted = clicked != null && (clicked.hurtTime > 0 || clicked.isDeadOrDying());
		DamageSource source = harm.take(player);
		if (source != null && source.getEntity() instanceof Mob mob && MobFacts.mayFight(mob)) angry.add(mob);
		// Hunger and fire do not come from a mob, and go on wherever the player stands.
		boolean shot = source != null && source.getEntity() != null && source.getDirectEntity() != source.getEntity();
		FightProgress.State state = progress.tick(click, reacted, found.mob() != null || found.isHunt() || hasShot, angry.stream().anyMatch(this::comes), shot);
		hasShot = false;
		steppingBack = !found.isHunt() && footing.isSteppingBack(player);
		steppingDown = !steppingBack && down.goesOn(player);
		steps.rest();
		if (state != FightProgress.State.FIGHTING || steppingBack || steppingDown) return state;
		sinceClick++;
		List<Mob> mobs = foes(found);
		shield.watch(mobs);
		steps.watch(around(found));
		archery.watch(mobs);
		if (mobs.isEmpty() && found.mob() != null) hitNow(found);
		else if (!found.isHunt() && step(mobs, found)) return state;
		// Also in the tick of a hit, after which vanilla handles the use key.
		if (!mobs.isEmpty() && steps.stands()) shield.raise();
		else shield.lower();
		return state;
	}

	/** All that the player has to do with now: those that are after them or were hit, and the one that they can hit, such as an animal. */
	private List<Mob> around(Found found) {
		return Stream.concat(alive().stream(), Stream.ofNullable(found.mob())).distinct().toList();
	}

	/** Those of them that can hurt the player and are to be reckoned with, the nearest first. */
	private List<Mob> foes(Found found) {
		return around(found).stream().filter(mob -> MobFacts.hitsBack(mob) && (mob.getType() == wanted || comes(mob)))
			.sorted(Comparator.comparing(mob -> mob.position().subtract(player.position()).horizontalDistanceSqr())).toList();
	}

	/** Hits the mob in reach as soon as that counts, when nothing threatens the player. */
	private void hitNow(Found found) {
		if (progress.mayHit() && isReady(found.mob()) && steps.pushesAway(found.mob())) hit(found.mob(), found.aim());
	}

	/** Whether it does nothing to the player as long as they do not hit it. Vanilla: a mob has to be angry to strike, and the client is told of that. */
	private boolean isCalm(Mob mob) {
		return !MobFacts.hitsBack(mob) || !angry.contains(mob) && !struck.containsKey(mob);
	}

	/**
	 * Does what is best now. In water and on a ladder the player stays where they are. They look at the body of the mob that they can hit or that is
	 * next, or else where they go. Vanilla: an enderman does not come as long as they look into its eyes ({@code EndermanFreezeWhenLookedAt}).
	 *
	 * @return whether they stand and shoot, with both hands on the bow
	 */
	private boolean step(List<Mob> threats, Found found) {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		course.tick(threats, grid, place, archery, evasion.isHeldUp());
		if (course.target() != null && found.mob() == null && !archery.isTooLate(threats)) {
			Step aside = evades(threats, new Ground(grid), place);
			if (aside == null) {
				shoot(course.target());
				return true;
			}
			archery.lower();
			steps.take(aside);
			return false;
		}
		archery.lower();
		boolean stays = player.isInWater() || player.onClimbable();
		boolean leaves = course.isLeaving() && !stays;
		Ground ground = stays ? null : new Ground(grid);
		Goal goal = stays ? null : course.goal(ground, place);
		// Also the animal in reach that the AI wants, although others are about.
		List<Mob> mobs = Stream.concat(threats.stream(), Stream.ofNullable(found.mob())).distinct().toList();
		Map<Mob, Vec3> open = new HashMap<>();
		for (Mob mob : mobs) {
			Vec3 aim = isReady(mob) && steps.pushesAway(mob) ? MobSight.of(player, mob).aim() : null;
			if (aim != null) open.put(mob, aim);
		}
		Mob next = mobs.stream().filter(open::containsKey).findFirst().orElseGet(() -> threats.stream()
			.filter(mob -> !leaves && (stays || !MobFacts.shoots(mob)) && player.hasLineOfSight(mob)).findFirst().orElse(null));
		if (next != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, next.getBoundingBox().getCenter());
		else if (goal != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(goal.x(), player.getEyeY(), goal.z()));
		double before = goal == null ? 0 : Math.hypot(goal.x() - player.getX(), goal.z() - player.getZ());
		Set<Mob> calm = mobs.stream().filter(this::isCalm).collect(Collectors.toSet());
		Choice choice = steps.choose(mobs, ground, place, goal, leaves,
			new Fighter(progress.mayHit() ? null : clicked, sinceClick, open.keySet(), calm, harm.hurt(player), patience.within()));
		steps.take(choice.step());
		if (choice.hit() == Choice.NOBODY) {
			// A mob that comes nearer by itself does not get the player on.
			boolean goes = !choice.step().stands() && before < far;
			far = before;
			patience.tick(goes || goal == null && !choice.could());
			return false;
		}
		Mob mob = mobs.get(choice.hit());
		hit(mob, open.get(mob));
		patience.hit();
		return false;
	}

	/** The step to take instead of going on with the bow, because something is shot at the player, or null. */
	private Step evades(List<Mob> threats, Ground ground, Pos place) {
		Hurt hurt = harm.hurt(player);
		return evasion.next(archery.isBusy() ? steps.aside(threats, ground, place, hurt, false, archery.ticksLeft() + 1) : null,
			steps.aside(threats, ground, place, hurt, false, 0), Shield.isReady(player) ? steps.aside(threats, ground, place, hurt, true, 0) : null);
	}

	private void shoot(Mob mob) {
		shield.lower();
		if (!archery.shoot(mob)) return;
		hasShot = true;
		evasion.shot();
		struck.put(mob, player.level().getGameTime());
	}

	/**
	 * Looks for one of the wanted kind that the player can shoot, because there is no way to it, and has them fight it although it is not after them. To be
	 * asked before the fight begins. Design choice: it looks only at those in sight, because the others cannot be shot. Cost: the player shoots one although
	 * there may be a way to another one behind a wall.
	 */
	boolean canShoot() {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		course.tick(player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(Aim.FARTHEST), mob -> mob.isAlive() && mob.getType() == wanted
			&& MobFacts.spared(mob) == null && MobFacts.hitsBack(mob) && player.hasLineOfSight(mob)), grid, place, archery, false);
		return course.target() != null && !Course.hasLongWay(grid, place, course.target()) && angry.add(course.target());
	}

	/**
	 * Whether the player has killed it. The client is not always told of the last hit: vanilla does not tell it of one that comes within 10 ticks after
	 * another one, as after the fire of the sun ({@code LivingEntity.hurtServer}). So the last hit of the player counts for as
	 * long as in vanilla ({@code LivingEntity.resolvePlayerResponsibleForDamage}).
	 */
	private boolean isKill(Mob mob) {
		DamageSource source = mob.getLastDamageSource();
		return source != null && source.getEntity() == player
			|| struck.containsKey(mob) && player.level().getGameTime() - struck.get(mob) <= LivingEntity.PLAYER_HURT_EXPERIENCE_TIME;
	}

	/** Takes note of those that are not there any more, and why. */
	private void countOver() {
		for (Mob mob : Stream.concat(angry.stream(), struck.keySet().stream()).filter(mob -> !mob.isAlive() && over.add(mob)).distinct().toList()) {
			if (mob.isDeadOrDying()) {
				(isKill(mob) ? killed : died).add(mob.getType());
				lastDeath = player.level().getGameTime();
				if (mob.getType() == wanted) place = mob.blockPosition();
			} else if (mob instanceof Creeper creeper && creeper.getSwelling(1) > 0) {
				blewUp = true;
			} else {
				gone = true;
			}
		}
	}

	/** A mob that hits back is hit as soon as that counts, to push it away; for any other the player waits for the full charge. */
	private boolean isReady(Mob mob) {
		return mob.hurtTime == 0 && (MobFacts.hitsBack(mob) || player.getAttackStrengthScale(0) >= 1);
	}

	private void hit(Mob mob, Vec3 aim) {
		shield.lower();
		archery.lower();
		Hand.hold(player, Weapons.best(player, mob));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
		clicked = mob;
		justClicked = true;
		sinceClick = 0;
		((AttackKey) Minecraft.getInstance()).wayfarer$attack(clicked);
	}

	/**
	 * Takes note of what the last hit has done, and looks which mob is next.
	 *
	 * @param cutOff those that the player cannot walk to
	 */
	Found look(Set<Mob> cutOff) {
		if (justClicked && ((AttackKey) Minecraft.getInstance()).wayfarer$attacked()) struck.put(clicked, player.level().getGameTime());
		countOver();
		Nearby.of(Mob.class, player).stream().filter(this::isAngry).forEach(angry::add);
		List<Mob> mobs = Stream.concat(Nearby.of(Mob.class, player).stream().filter(mob -> mob.getType() == wanted || angry.contains(mob)),
			angry.stream().filter(this::comes)).distinct().toList();
		List<MobSight> sights = mobs.stream().map(mob -> MobSight.of(player, mob)).toList();
		List<Candidate> candidates = mobs.stream().map(mob -> {
			MobSight sight = sights.get(mobs.indexOf(mob));
			return new Candidate(sight.seen(mob), MobFacts.spared(mob), traits(mob, sight.aim() != null, cutOff.contains(mob)));
		}).toList();
		AttackRules.Choice choice = AttackRules.choose(wanted == null ? "mob" : MobSight.id(wanted), candidates, player.entityInteractionRange());
		boolean more = AttackRules.goesOn(candidates);
		Mob prey = choice.prey() < 0 ? null : mobs.get(choice.prey());
		Found found = choice.mob() < 0 ? new Found(null, null, choice.refused(), prey, more)
			: new Found(mobs.get(choice.mob()), sights.get(choice.mob()).aim(), choice.refused(), prey, more);
		if (found.mob() != null) foe = found.mob();
		else if (found.isHunt()) foe = prey;
		return found;
	}

	/** Whether it is after the player: a hostile mob, or one of a kind that has hurt them already, as the others of a pack of wolves. */
	private boolean isAngry(Mob mob) {
		return MobFacts.attacks(player, mob) || mob.isAggressive() && MobFacts.mayFight(mob) && angry.stream().anyMatch(other -> other.getType() == mob.getType());
	}

	private Set<Trait> traits(Mob mob, boolean inReach, boolean cutOff) {
		Set<Trait> traits = EnumSet.noneOf(Trait.class);
		if (mob.getType() == wanted) traits.add(Trait.WANTED);
		if (MobFacts.hitsBack(mob)) traits.add(Trait.HITS_BACK);
		if (angry.contains(mob) && (mob.getType() == wanted || inReach || comes(mob))) traits.add(Trait.ANGRY);
		if (struck.containsKey(mob)) traits.add(Trait.STRUCK);
		if (mob.hurtTime > 0) traits.add(Trait.RECOVERING);
		if (mob.isBaby()) traits.add(Trait.YOUNG);
		if (cutOff) traits.add(Trait.CUT_OFF);
		if (mob == foe) traits.add(Trait.HUNTED);
		return traits;
	}

	/**
	 * Whether to reckon with one that is out of reach: it is near, or the player gets away from it, or it is an archer that they go to, hide from or shoot.
	 * Vanilla: a skeleton shoots from up to 15 blocks away ({@code AbstractSkeleton.bowGoal}), which is a little less than they look. With a bow, the player
	 * also shoots back at what shoots from farther away.
	 */
	private boolean comes(Mob mob) {
		if (!mob.isAlive() || mob == course.target()) return mob.isAlive();
		boolean archer = MobFacts.shoots(mob) && !course.leadsNowhere();
		double most = archer && Bow.isReady(player) ? Aim.FARTHEST : archer || course.isLeaving() ? Nearby.RADIUS
			: Math.min(Nearby.RADIUS, player.entityInteractionRange() + SOON * MobFacts.foe(player, mob).step());
		return player.distanceTo(mob) <= most;
	}
}
