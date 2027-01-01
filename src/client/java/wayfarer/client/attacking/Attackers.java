package wayfarer.client.attacking;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.Unbeaten;
import wayfarer.core.control.WaitLimits;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/** Knows which mobs attack the player, so that they defend themselves, whether they are doing something else or not. Client thread only. */
public final class Attackers {
	/**
	 * Design choice: how long a hit counts as an attack when the player cannot fight at once, because they are in the air. Cost: a mob that
	 * has hurt them and is gone by then is not fought.
	 */
	private static final int RECENT = WaitLimits.SECOND;
	private Harm harm;
	/** The player that this is about; there is a new object after respawning. */
	private LocalPlayer watched;
	private int ticks;
	/** The mob that has hurt the player last, or null. */
	private Mob attacker;
	private int attackedAt;
	/** Those that have hurt the player, or that the player has hit: one of these that lives in peace with them otherwise and looks angry is after them, not after somebody else. */
	private final Set<Mob> known = Collections.newSetFromMap(new WeakHashMap<>());
	private final Unbeaten<Mob> unbeaten = new Unbeaten<>();

	/** To be made before the {@code PlayerControl}, so that it has seen what happened in a tick when it is asked. */
	public Attackers() {
		ClientTickEvents.START_CLIENT_TICK.register(this::watch);
		AttackEntityCallback.EVENT.register((_, level, _, entity, _) -> {
			// The server of a world on this computer tells of the same hit, in its own thread.
			if (level.isClientSide() && entity instanceof Mob mob) known.add(mob);
			return InteractionResult.PASS;
		});
	}

	private void watch(Minecraft mc) {
		ticks++;
		if (mc.player != watched) {
			watched = mc.player;
			attacker = null;
			harm = watched == null ? null : new Harm(watched);
		}
		if (watched == null) return;
		DamageSource source = harm.take(watched);
		if (source != null && source.getEntity() instanceof Mob mob) {
			attacker = mob;
			attackedAt = ticks;
			known.add(mob);
		}
	}

	/** Those to fight now: the one that has just hurt the player, and those that are about to. */
	List<Mob> of(LocalPlayer player) {
		boolean recent = attacker != null && attacker.isAlive() && ticks - attackedAt <= RECENT;
		Stream<Mob> near = Nearby.of(Mob.class, player).stream().filter(mob -> (known.contains(mob) || !MobFacts.livesInPeace(player, mob))
			&& MobFacts.isAfterSomebody(player, mob) && MobFacts.isAboutToHurt(player, mob));
		return Stream.concat(recent ? Stream.of(attacker) : Stream.empty(), near).distinct()
			.filter(mob -> !isLeftAlone(player, mob, recent && mob == attacker)).toList();
	}

	/** @param hasHurt whether it has just hurt the player, for which it has to be beside them unless it shoots */
	private boolean isLeftAlone(LocalPlayer player, Mob mob, boolean hasHurt) {
		boolean inReach = MobSight.of(player, mob).aim() != null || hasHurt && !MobFacts.shoots(mob);
		return unbeaten.isLeftAlone(mob, mob.hurtTime > 0, inReach, () -> Course.canFight(player, mob, Stream.concat(Stream.of(mob), after(player)).distinct().toList()), ticks);
	}

	/** Those near the player that are after them. */
	private Stream<Mob> after(LocalPlayer player) {
		return Nearby.of(Mob.class, player).stream()
			.filter(mob -> MobFacts.attacks(player, mob) || known.contains(mob) && mob.isAggressive() && MobFacts.hitsBack(mob));
	}

	/**
	 * Those near the player that are after them and can hurt them although the player does not fight them: archers that they do not get to, and what they do not hit,
	 * such as an iron golem. Any other one is fought before it can.
	 */
	List<Mob> notFought(LocalPlayer player) {
		return after(player).filter(mob -> MobFacts.shoots(mob) || !MobFacts.mayFight(mob) || unbeaten.isInVain(mob)).toList();
	}

	/**
	 * Whether the player could need their shield at any moment: a mob near them is after them, in reach or not, something flies at them from farther away, or there
	 * is an ender dragon, which charges from anywhere.
	 */
	public boolean areAfter(LocalPlayer player) {
		return after(player).findAny().isPresent() || Blocking.isShotAt(player)
			|| player.level().dragonParts().stream().anyMatch(part -> part.parentMob.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.DYING);
	}

	/** Whether there is any of these, so that the player had better not stay here. */
	public boolean isUnderFire(LocalPlayer player) {
		return !notFought(player).isEmpty();
	}

	/** Takes note of how a fight with them went. */
	void fought(Defense defense) {
		unbeaten.outOfReach(defense.outOfReach(), ticks);
		unbeaten.inVain(defense.inVain());
	}

	/** The same when it ended with a bug: then the player fights none of those near them again, so that the AI can go on. */
	void foughtInVain() {
		unbeaten.inVain(Nearby.of(Mob.class, watched));
	}
}
