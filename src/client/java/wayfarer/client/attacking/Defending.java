package wayfarer.client.attacking;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import wayfarer.Wayfarer;
import wayfarer.client.control.Action;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Reflex;
import wayfarer.client.control.Riding;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.Reaction;
import wayfarer.core.control.ReflexNews;
import wayfarer.core.nav.Goal;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Lets the player fight by themselves, because an AI needs seconds to answer, in which a mob kills. They begin when a mob has hurt them, also with
 * an arrow, or when a hostile one is in reach, which is before it can hurt them. Client thread only.
 */
public final class Defending implements Reflex {
	private final ReflexNews news;
	private final Attackers attackers;
	private final Dropping.PickedUp then;
	/** The kinds of mobs with which the last fight began. */
	private String by = "";
	/** Those of which the AI was told that the player does not fight them. */
	private final Set<Mob> told = Collections.newSetFromMap(new WeakHashMap<>());

	/** @param then how the player gets what the mobs drop */
	public Defending(ReflexNews news, Attackers attackers, Dropping.PickedUp then) {
		this.news = news;
		this.attackers = attackers;
		this.then = then;
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) news.forget();
		});
	}

	@Override
	public Action.Interruption why() {
		return Action.Interruption.ATTACKED;
	}

	@Override
	public Action react(LocalPlayer player, Goal toward) {
		List<Mob> attackers = this.attackers.of(player);
		// A push in the air throws the player farther, and one who jumps over a gap has to get to the other side first.
		if (attackers.isEmpty() || PlayerMotion.inTheAir(player)) return null;
		for (Mob mob : attackers) {
			if (!fights(player, mob) && told.add(mob)) news.tell(Reaction.notFought(MobSight.id(mob.getType()), Riding.away(player)));
		}
		List<Mob> foes = attackers.stream().filter(mob -> fights(player, mob)).toList();
		if (foes.isEmpty()) return null;
		Defense defense = new Defense(player, foes, toward, this.attackers);
		by = defense.by();
		news.begin(Reaction.fight(by));
		return then.after(player, defense);
	}

	/** One who rides stays where they are, so they fight only what they can hit from there. To wait for another one would only keep the AI from getting away. */
	private static boolean fights(LocalPlayer player, Mob mob) {
		return MobFacts.mayFight(mob) && (!player.isPassenger() || MobSight.of(player, mob).aim() != null);
	}

	@Override
	public void ended(ToolResult reply, Throwable bug) {
		if (bug != null) Wayfarer.LOGGER.error("The player stopped defending themselves", bug);
		news.over(bug == null ? reply.text() : Kv.of("attacked").put("by", by).put("stopped", "error").toString());
		if (bug != null) attackers.foughtInVain();
	}

	@Override
	public ToolResult untold() {
		return news.refusal();
	}
}
