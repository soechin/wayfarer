package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Hand;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.AttackRules;
import wayfarer.core.attacking.AttackRules.Candidate;
import wayfarer.core.attacking.AttackRules.Trait;
import wayfarer.core.attacking.FightProgress;
import wayfarer.core.attacking.FightProgress.Click;
import wayfarer.core.attacking.Footwork.Goal;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Ground;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
	private final FightProgress progress = new FightProgress();
	private final Harm harm;
	private final Footing footing = new Footing();
	private final Course course;
	private final Steps steps;
	private final Shield shield;
	private boolean steppingBack;
	/** Those that the player has hit and that were alive in the last tick. */
	private final Set<Mob> struck = new HashSet<>();
	/** Those that have been after somebody in this fight. Vanilla: a spider that leaps at the player does not look angry meanwhile. */
	private final Set<Mob> angry;
	/** The one to hit or to go after, or the last such one as long as it is alive, or null. */
	private Mob foe;
	/** The mob that was clicked on last, or null. */
	private Mob clicked;
	/** Whether that was in the last tick. */
	private boolean justClicked;
	/** The kinds of those that the player has killed, one for each. */
	private final List<EntityType<?>> killed = new ArrayList<>();
	/** Where the last one of the wanted kind died, or null. */
	private BlockPos place;
	/** Whether a creeper has blown up. */
	private boolean blewUp;
	/** The kinds of those that have died of something else meanwhile, one for each. */
	private final List<EntityType<?>> died = new ArrayList<>();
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
		angry = new HashSet<>(attackers);
		harm = new Harm(player);
		shield = new Shield(player);
		steps = new Steps(player, shield);
		this.course = course;
	}

	ClientInput input() {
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
		return foe != null && foe.isAlive() ? foe : course.mob();
	}

	/** Whether the player has not fought to the end but got away, or is about to. When none is left there was nothing to get away from. */
	boolean gotAway() {
		return course.isLeaving() && (gone || !alive().isEmpty());
	}

	/** Those that are after the player or were hit, and are still alive. */
	List<Mob> alive() {
		return Stream.concat(angry.stream(), struck.stream()).filter(Mob::isAlive).distinct().toList();
	}

	/** Those of them that shoot and are still near, such as one from which the player hides. */
	List<Mob> archers() {
		return alive().stream().filter(mob -> MobFacts.shoots(mob) && player.distanceTo(mob) <= Nearby.RADIUS).toList();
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
		FightProgress.State state = progress.tick(click, reacted, found.mob() != null || found.isHunt(), angry.stream().anyMatch(this::comes), shot);
		steppingBack = !found.isHunt() && footing.isSteppingBack(player);
		steps.rest();
		if (state != FightProgress.State.FIGHTING || steppingBack) return state;
		List<Mob> threats = threats();
		shield.watch(threats);
		steps.watch(alive());
		boolean hits = found.mob() != null && progress.mayHit() && isReady(found.mob()) && steps.pushesAway(found.mob())
			&& shield.mayHit(steps.isOpenAfterHitting(found.mob(), threats));
		if (hits) hit(found);
		if (!found.isHunt()) step(threats, hits);
		if (!threats.isEmpty() && steps.stands()) shield.raise();
		else shield.lower();
		return state;
	}

	/**
	 * Moves the player, who looks at the body of the mob that is about to come into reach, or else where they go. Vanilla: an enderman does not come as
	 * long as they look into its eyes ({@code EndermanFreezeWhenLookedAt}).
	 */
	private void step(List<Mob> threats, boolean hits) {
		List<Mob> mobs = alive().stream().filter(mob -> MobFacts.hitsBack(mob) && (mob.getType() == wanted || comes(mob))).toList();
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		course.tick(mobs, grid, place);
		Ground ground = new Ground(grid);
		Goal goal = course.goal(ground, place);
		Mob next = threats.stream().filter(mob -> !course.isLeaving() && !MobFacts.shoots(mob) && comes(mob)).findFirst().orElse(null);
		if (!hits && next != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, next.getBoundingBox().getCenter());
		else if (!hits && goal != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(goal.x(), player.getEyeY(), goal.z()));
		steps.take(mobs, ground, place, goal, course.isLeaving(), hits || !progress.mayHit() ? clicked : null);
		if (!hits && steps.stands() && !threats.isEmpty()) player.lookAt(EntityAnchorArgument.Anchor.EYES, threats.getFirst().getBoundingBox().getCenter());
	}

	/** The mobs that attack the player and that they see, the nearest first. */
	private List<Mob> threats() {
		return alive().stream().filter(mob -> MobFacts.hitsBack(mob) && player.hasLineOfSight(mob)).sorted(Comparator.comparing(player::distanceToSqr)).toList();
	}

	/** Takes note of those that are not there any more, and why. */
	private void countOver() {
		for (Mob mob : Stream.concat(angry.stream(), struck.stream()).filter(mob -> !mob.isAlive() && over.add(mob)).distinct().toList()) {
			if (mob.isDeadOrDying()) {
				DamageSource source = mob.getLastDamageSource();
				(source != null && source.getEntity() == player ? killed : died).add(mob.getType());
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

	private void hit(Found found) {
		shield.lower();
		Hand.hold(player, Weapons.best(player, found.mob()));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, found.aim());
		clicked = found.mob();
		justClicked = true;
		((AttackKey) Minecraft.getInstance()).wayfarer$attack(clicked);
	}

	/**
	 * Takes note of what the last hit has done, and looks which mob is next.
	 *
	 * @param cutOff those that the player cannot walk to
	 */
	Found look(Set<Mob> cutOff) {
		if (justClicked && ((AttackKey) Minecraft.getInstance()).wayfarer$attacked()) struck.add(clicked);
		countOver();
		Nearby.of(Mob.class, player).stream().filter(this::isAngry).forEach(angry::add);
		List<Mob> mobs = Nearby.of(Mob.class, player).stream().filter(mob -> mob.getType() == wanted || angry.contains(mob)).toList();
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
		return MobFacts.attacks(mob) || mob.isAggressive() && MobFacts.mayFight(mob) && angry.stream().anyMatch(other -> other.getType() == mob.getType());
	}

	private Set<Trait> traits(Mob mob, boolean inReach, boolean cutOff) {
		Set<Trait> traits = EnumSet.noneOf(Trait.class);
		if (mob.getType() == wanted) traits.add(Trait.WANTED);
		if (MobFacts.hitsBack(mob)) traits.add(Trait.HITS_BACK);
		if (angry.contains(mob) && (mob.getType() == wanted || inReach || comes(mob))) traits.add(Trait.ANGRY);
		if (struck.contains(mob)) traits.add(Trait.STRUCK);
		if (mob.hurtTime > 0) traits.add(Trait.RECOVERING);
		if (mob.isBaby()) traits.add(Trait.YOUNG);
		if (cutOff) traits.add(Trait.CUT_OFF);
		return traits;
	}

	/**
	 * Whether to reckon with one that is out of reach: it is near, or the player gets away from it, or it is an archer that they go to or hide
	 * from. Vanilla: a skeleton shoots from up to 15 blocks away ({@code AbstractSkeleton.bowGoal}), which is a little less than they look.
	 */
	private boolean comes(Mob mob) {
		boolean far = course.isLeaving() || MobFacts.shoots(mob) && !course.leadsNowhere();
		double most = far ? Nearby.RADIUS : player.entityInteractionRange() + SOON * MobFacts.foe(player, mob).step();
		return mob.isAlive() && player.distanceTo(mob) <= Math.min(Nearby.RADIUS, most);
	}
}
