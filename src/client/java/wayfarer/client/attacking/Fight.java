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
import wayfarer.client.control.Action;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Hand;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.AttackRules;
import wayfarer.core.attacking.AttackRules.Candidate;
import wayfarer.core.attacking.AttackRules.Trait;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.FightProgress;
import wayfarer.core.attacking.FightProgress.Click;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Attacking a kind of mob until one is dead and no other mob is after the player. The player stands still and hits what comes into reach,
 * also mobs of other kinds that attack them meanwhile.
 *
 * <p>Vanilla: a hit pushes a mob away, however little it hurts ({@code LivingEntity.dealDefaultKnockback}), and the player reaches farther
 * than most mobs. So hitting each time it counts keeps them off.
 */
final class Fight implements Action {
	/**
	 * What to hit now.
	 *
	 * @param mob     null when none is in reach
	 * @param refused the reply when none of the kind is in reach or coming, otherwise null
	 * @param more    whether any mob is after the player
	 */
	private record Found(Mob mob, Vec3 aim, ToolResult refused, boolean more) {
	}

	private final LocalPlayer player;
	private final EntityType<?> kind;
	private final ClientInput input = new ClientInput();
	private final FightProgress progress = new FightProgress();
	/** Those that the player has hit and that were alive in the last tick. */
	private final Set<Mob> struck = new HashSet<>();
	/** The mob that was clicked on last, or null. */
	private Mob clicked;
	/** Whether that was in the last tick. */
	private boolean justClicked;
	/** Those that have been after somebody in this fight. Vanilla: a spider that leaps at the player does not look angry meanwhile. */
	private final Set<Mob> angry = new HashSet<>();
	/** What hurt the player last, so far. */
	private DamageSource harm;
	/** The kinds of those that the player has killed, one for each. */
	private final List<EntityType<?>> killed = new ArrayList<>();
	/** Where the last one of the kind that was asked for died. */
	private BlockPos place;
	/** Whether a creeper that the player was to kill has blown up. */
	private boolean blewUp;

	Fight(LocalPlayer player, EntityType<?> kind) {
		this.player = player;
		this.kind = kind;
		harm = player.getLastDamageSource();
	}

	@Override
	public String doing() {
		return "attacking " + MobSight.id(kind);
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return FightProgress.MAX_TICKS;
	}

	/**
	 * Why the player cannot attack any of the kind now, or had better not, or null.
	 *
	 * @param anyway whether to attack also when that would likely kill them
	 */
	ToolResult refusal(boolean anyway) {
		ToolResult refused = find().refused();
		if (refused != null || anyway) return refused;
		return Nearby.of(Mob.class, player).stream().filter(mob -> mob.getType() == kind && MobFacts.spared(mob) == null)
			.min(Comparator.comparing(player::distanceToSqr)).filter(MobFacts::hitsBack).map(this::tooDangerous).orElse(null);
	}

	private ToolResult tooDangerous(Mob mob) {
		List<FightOdds.Foe> foes = MobFacts.opponents(player, mob).stream().map(one -> MobFacts.foe(player, one)).toList();
		String weapon = Weapons.name(player.getInventory().getItem(Weapons.best(player, mob)));
		return FightOdds.refusal(MobSight.id(kind), weapon, foes, player.getHealth());
	}

	@Override
	public ToolResult tick() {
		Click click = !justClicked ? Click.NONE : ((AttackKey) Minecraft.getInstance()).wayfarer$attacked() ? Click.SENT : Click.MISSED;
		if (click == Click.SENT) struck.add(clicked);
		justClicked = false;
		boolean reacted = clicked != null && (clicked.hurtTime > 0 || clicked.isDeadOrDying());
		countKilled();
		Found found = find();
		if (!found.more() && place != null) return won();
		if (!found.more() && found.refused() != null) return blewUp ? gone() : found.refused();
		FightProgress.State state = progress.tick(click, reacted, found.mob() != null, hurtBySomebody());
		if (state != FightProgress.State.FIGHTING) return place != null ? won() : gaveUp(state);
		if (found.mob() != null && progress.mayHit() && isReady(found.mob())) hit(found);
		return null;
	}

	/** Whether a mob has hurt the player since the last tick. Hunger and fire do not come from one, and go on wherever the player stands. */
	private boolean hurtBySomebody() {
		DamageSource before = harm;
		harm = player.getLastDamageSource();
		return harm != null && harm != before && harm.getEntity() != null;
	}

	private void countKilled() {
		for (Mob mob : struck) {
			if (mob.isDeadOrDying()) {
				killed.add(mob.getType());
				if (mob.getType() == kind) place = mob.blockPosition();
			} else if (mob.isRemoved() && mob.getType() == kind && mob instanceof Creeper) {
				blewUp = true;
			}
		}
		struck.removeIf(mob -> !mob.isAlive());
	}

	/** A mob that hits back is hit as soon as that counts, to push it away; for any other the player waits for the full charge. */
	private boolean isReady(Mob mob) {
		return mob.hurtTime == 0 && (MobFacts.hitsBack(mob) || player.getAttackStrengthScale(0) >= 1);
	}

	private void hit(Found found) {
		Hand.hold(player, Weapons.best(player, found.mob()));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, found.aim());
		clicked = found.mob();
		justClicked = true;
		((AttackKey) Minecraft.getInstance()).wayfarer$attack(clicked);
	}

	private Found find() {
		List<Mob> mobs = Nearby.of(Mob.class, player).stream().filter(mob -> mob.getType() == kind || angry.contains(mob) || MobFacts.attacks(mob)).toList();
		List<MobSight> sights = mobs.stream().map(mob -> MobSight.of(player, mob)).toList();
		List<Candidate> candidates = mobs.stream().map(mob -> new Candidate(sights.get(mobs.indexOf(mob)).seen(mob), MobFacts.spared(mob), traits(mob)))
			.toList();
		AttackRules.Choice choice = AttackRules.choose(MobSight.id(kind), candidates, player.entityInteractionRange());
		boolean more = AttackRules.goesOn(candidates);
		return choice.mob() < 0 ? new Found(null, null, choice.refused(), more)
			: new Found(mobs.get(choice.mob()), sights.get(choice.mob()).aim(), choice.refused(), more);
	}

	private Set<Trait> traits(Mob mob) {
		Set<Trait> traits = EnumSet.noneOf(Trait.class);
		if (mob.getType() == kind) traits.add(Trait.WANTED);
		if (MobFacts.hitsBack(mob)) traits.add(Trait.HITS_BACK);
		if (mob.isAggressive()) angry.add(mob);
		if (angry.contains(mob)) traits.add(Trait.ANGRY);
		if (struck.contains(mob)) traits.add(Trait.STRUCK);
		if (mob.hurtTime > 0) traits.add(Trait.RECOVERING);
		if (mob.isBaby()) traits.add(Trait.YOUNG);
		return traits;
	}

	private ToolResult won() {
		long count = killed.stream().filter(one -> one == kind).count();
		String others = killed.stream().filter(one -> one != kind).map(MobSight::id).distinct().collect(Collectors.joining(","));
		return ToolResult.ok(Kv.of("OK").put("killed", MobSight.id(kind)).put("n", count > 1 ? count : null).put("pos", BlockSurroundings.text(place))
			.put("also", others.isEmpty() ? null : others).put("with", Weapons.name(player.getMainHandItem())).put("health", player.getHealth()));
	}

	private ToolResult gone() {
		return ToolResult.error(ErrorCode.NOT_KILLED, "the creeper has blown up", "call get_status to see how you are");
	}

	private ToolResult gaveUp(FightProgress.State state) {
		String name = MobSight.id(kind);
		return switch (state) {
			case FIGHTING -> throw new IllegalStateException("the fight goes on");
			case NONE_CAME -> ToolResult.error(ErrorCode.NOT_KILLED, "no " + name + " has come into reach", "go closer with goto, or away from it");
			case HURT_FROM_AFAR -> ToolResult.error(ErrorCode.NOT_KILLED, "you were hurt while no " + name + " was in reach", "go where nothing can shoot at you");
			case BLOCKED -> ToolResult.error(ErrorCode.NOT_KILLED, Hand.busy(player) != null ? Hand.busy(player) : "something is in the way of " + doing());
			case NO_EFFECT -> ToolResult.error(ErrorCode.NOT_KILLED, "your hits do nothing to the " + name, "get away from it; the server may not allow it here");
			case TOO_LONG -> ToolResult.error(ErrorCode.NOT_KILLED, "the " + name + " is still alive after a minute", "call attack again, or get away from it");
		};
	}

	/** Cost: a click that was sent still counts. */
	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_KILLED);
	}
}
