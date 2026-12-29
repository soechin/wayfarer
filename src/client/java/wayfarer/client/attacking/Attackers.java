package wayfarer.client.attacking;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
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
	/**
	 * Design choice: how long mobs that the player could not beat, or that did not come, start no other fight, so that the AI can go on, or get away: a walk is 43
	 * blocks long by then (vanilla: 4.3 blocks a second). Cost: they hit the player meanwhile.
	 */
	private static final int LEFT_ALONE = 10 * WaitLimits.SECOND;

	private Harm harm;
	/** The player that this is about; there is a new object after respawning. */
	private LocalPlayer watched;
	private int ticks;
	/** The mob that has hurt the player last, or null. */
	private Mob attacker;
	private int attackedAt;
	/** Those that have hurt the player, or that the player has hit: a neutral mob of these that looks angry is after them, not after somebody else. */
	private final Set<Mob> known = Collections.newSetFromMap(new WeakHashMap<>());
	/** Those that the last fight did not beat, those that did not come into reach, and until when they are left alone. After that both lists are empty. */
	private List<Mob> undefeated = List.of();
	private List<Mob> absent = List.of();
	private int leftAloneUntil;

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
		if (ticks > leftAloneUntil) {
			undefeated = List.of();
			absent = List.of();
		}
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

	/** The one that has just hurt the player, and those that are about to. One that did not come begins no other fight before it is in reach. */
	List<Mob> of(LocalPlayer player) {
		boolean recent = attacker != null && attacker.isAlive() && ticks - attackedAt <= RECENT;
		Stream<Mob> near = Nearby.of(Mob.class, player).stream().filter(mob -> (!(mob instanceof NeutralMob) || known.contains(mob)) && MobFacts.attacks(player, mob)
			&& MobFacts.isAboutToHurt(player, mob) && !(absent.contains(mob) && MobSight.of(player, mob).aim() == null));
		return Stream.concat(recent ? Stream.of(attacker) : Stream.empty(), near).distinct()
			.filter(mob -> !undefeated.contains(mob)).toList();
	}

	/** Takes note of how a fight with them went. */
	void fought(Defense defense) {
		leaveAlone(defense.undefeated(), defense.absent());
	}

	/** The same when it ended with a bug: then nobody near is fought for a while. */
	void foughtInVain(Defense defense) {
		leaveAlone(Nearby.of(Mob.class, watched), defense.absent());
	}

	private void leaveAlone(List<Mob> undefeated, List<Mob> absent) {
		this.undefeated = undefeated;
		this.absent = absent;
		leftAloneUntil = ticks + LEFT_ALONE;
	}
}
