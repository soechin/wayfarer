package wayfarer.client.attacking;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import wayfarer.Wayfarer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Reflex;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.Reaction;
import wayfarer.core.control.ReflexNews;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/**
 * Lets the player fight by themselves, because an AI needs seconds to answer, in which a mob kills. They begin when a mob has hurt them, also with
 * an arrow, or when a hostile one is in reach, which is before it can hurt them. Client thread only.
 */
public final class Defending implements Reflex {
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

	private final ReflexNews news;
	private Harm harm;
	/** The player that this is about; there is a new object after respawning. */
	private LocalPlayer watched;
	private int ticks;
	/** The mob that has hurt the player last, or null. */
	private Mob attacker;
	private int attackedAt;
	/** The fight that goes on, or null. A fight knows the player and with them their whole world, so none is kept after its end. */
	private Defense defense;
	/** Those that have hurt the player, or that the player has hit: a neutral mob of these that looks angry is after them, not after somebody else. */
	private final Set<Mob> known = Collections.newSetFromMap(new WeakHashMap<>());
	/** Those that the last fight did not beat, those that did not come into reach, and until when they are left alone. After that both lists are empty. */
	private List<Mob> undefeated = List.of();
	private List<Mob> absent = List.of();
	private int leftAloneUntil;
	/** Those of which the AI was told that the player does not fight them. */
	private final Set<Mob> told = Collections.newSetFromMap(new WeakHashMap<>());

	/** To be made before the {@code PlayerControl} that asks it, so that it has seen what happened in a tick when it is asked. */
	public Defending(ReflexNews news) {
		this.news = news;
		ClientTickEvents.START_CLIENT_TICK.register(this::watch);
		AttackEntityCallback.EVENT.register((_, level, _, entity, _) -> {
			// The server of a world on this computer tells of the same hit, in its own thread.
			if (level.isClientSide() && entity instanceof Mob mob) known.add(mob);
			return InteractionResult.PASS;
		});
	}

	private void watch(Minecraft mc) {
		ticks++;
		if (mc.player == null) news.forget();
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

	@Override
	public Action.Interruption why() {
		return Action.Interruption.ATTACKED;
	}

	@Override
	public Action react(LocalPlayer player, Goal toward) {
		List<Mob> attackers = attackers(player);
		// A push in the air throws the player farther, and one who jumps over a gap has to get to the other side first.
		if (attackers.isEmpty() || PlayerMotion.inTheAir(player)) return null;
		for (Mob mob : attackers) {
			if (!MobFacts.mayFight(mob) && told.add(mob)) news.tell(Kv.of("attacked").put("by", MobSight.id(mob.getType())).put("fought", false).toString());
		}
		List<Mob> foes = attackers.stream().filter(MobFacts::mayFight).toList();
		if (foes.isEmpty()) return null;
		defense = new Defense(player, foes, toward);
		news.begin(Reaction.fight(defense.by()));
		return defense;
	}

	@Override
	public void ended(ToolResult reply, Throwable bug) {
		if (bug != null) Wayfarer.LOGGER.error("The player stopped defending themselves", bug);
		news.over(bug == null ? reply.text() : Kv.of("attacked").put("by", defense.by()).put("stopped", "error").toString());
		undefeated = bug == null ? defense.undefeated() : Nearby.of(Mob.class, watched);
		absent = defense.absent();
		leftAloneUntil = ticks + LEFT_ALONE;
		defense = null;
	}

	@Override
	public ToolResult untold() {
		return news.refusal();
	}

	/** The one that has just hurt the player, and those that are about to. One that did not come begins no other fight before it is in reach. */
	private List<Mob> attackers(LocalPlayer player) {
		boolean recent = attacker != null && attacker.isAlive() && ticks - attackedAt <= RECENT;
		Stream<Mob> near = Nearby.of(Mob.class, player).stream().filter(mob -> (!(mob instanceof NeutralMob) || known.contains(mob)) && MobFacts.attacks(player, mob)
			&& MobFacts.isAboutToHurt(player, mob) && !(absent.contains(mob) && MobSight.of(player, mob).aim() == null));
		return Stream.concat(recent ? Stream.of(attacker) : Stream.empty(), near).distinct()
			.filter(mob -> !undefeated.contains(mob)).toList();
	}
}
