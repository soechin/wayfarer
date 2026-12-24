package wayfarer.client.attacking;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import wayfarer.Wayfarer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Reflex;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Nearby;
import wayfarer.core.attacking.FightNews;
import wayfarer.core.attacking.FightOdds;
import wayfarer.core.attacking.FightOdds.Foe;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/**
 * Lets the player hit back by themselves, because an AI needs seconds to answer, in which a mob kills. They begin when a mob has hurt them in
 * close combat, or when a hostile one is in reach, which is before it can hurt them. Client thread only.
 */
public final class Defending implements Reflex {
	/**
	 * Design choice: how long a hit counts as an attack when the player cannot fight at once, because they are in the air. Cost: a mob that
	 * has hurt them and is gone by then is not fought.
	 */
	private static final int RECENT = WaitLimits.SECOND;
	/**
	 * Design choice: how long mobs that the player could not beat start no other fight, so that the AI can go on, or get away: a walk is 43
	 * blocks long by then (vanilla: 4.3 blocks a second). Cost: they hit the player meanwhile.
	 */
	private static final int LEFT_ALONE = 10 * WaitLimits.SECOND;

	private final FightNews news;
	private Harm harm;
	/** The player that this is about; there is a new object after respawning. */
	private LocalPlayer watched;
	private int ticks;
	/** The mob that has hurt the player last in close combat, or null. */
	private Mob attacker;
	private int attackedAt;
	/** The last fight. */
	private Defense defense;
	/** Those that it did not beat, and until when they are left alone. */
	private List<Mob> undefeated = List.of();
	private int leftAloneUntil;
	/** Those of which the AI was told that the player does not fight them. */
	private final Set<Mob> told = Collections.newSetFromMap(new WeakHashMap<>());

	/** To be made before the {@code PlayerControl} that asks it, so that it has seen what happened in a tick when it is asked. */
	public Defending(FightNews news) {
		this.news = news;
		ClientTickEvents.START_CLIENT_TICK.register(this::watch);
	}

	private void watch(Minecraft mc) {
		ticks++;
		if (mc.player == null) news.forget();
		if (mc.player != watched) {
			watched = mc.player;
			attacker = null;
			harm = watched == null ? null : new Harm(watched);
		}
		if (watched == null) return;
		DamageSource source = harm.take(watched);
		if (source != null && source.getDirectEntity() instanceof Mob mob) {
			attacker = mob;
			attackedAt = ticks;
		}
	}

	@Override
	public Action defend(LocalPlayer player) {
		List<Mob> attackers = attackers(player);
		// A push in the air throws the player farther, and one who jumps over a gap has to get to the other side first.
		if (attackers.isEmpty() || !player.onGround() && !player.isInWater() && !player.onClimbable()) return null;
		Mob first = attackers.getFirst();
		List<Foe> foes = MobFacts.foes(player, first);
		if (!MobFacts.mayFight(first) || !FightOdds.survives(foes, player.getHealth())) {
			Object cost = MobFacts.mayFight(first) ? Math.round(FightOdds.loss(foes)) : null;
			if (told.add(first)) news.tell(Kv.of("attacked").put("by", MobSight.id(first.getType())).put("fought", false).put("cost", cost).toString());
			return null;
		}
		defense = new Defense(player, attackers);
		news.begin(defense.by());
		return defense;
	}

	@Override
	public void ended(ToolResult reply, Throwable bug) {
		if (bug != null) Wayfarer.LOGGER.error("The player stopped defending themselves", bug);
		news.over(bug == null ? reply.text() : Kv.of("attacked").put("by", defense.by()).put("stopped", "error").toString());
		undefeated = bug == null ? defense.undefeated() : Nearby.of(Mob.class, watched);
		leftAloneUntil = ticks + LEFT_ALONE;
	}

	@Override
	public ToolResult untold() {
		return news.refusal();
	}

	/** The one that has just hurt the player, and those that are about to. */
	private List<Mob> attackers(LocalPlayer player) {
		boolean recent = attacker != null && attacker.isAlive() && ticks - attackedAt <= RECENT;
		// Neutral mobs can be after somebody else, so they have to hurt the player first.
		Stream<Mob> near = Nearby.of(Mob.class, player).stream().filter(mob -> !(mob instanceof NeutralMob) && MobFacts.attacks(mob)
			&& MobSight.of(player, mob).aim() != null);
		return Stream.concat(recent ? Stream.of(attacker) : Stream.empty(), near).distinct()
			.filter(mob -> ticks > leftAloneUntil || !undefeated.contains(mob)).toList();
	}
}
