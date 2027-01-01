package wayfarer.client.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.observe.DayTime;
import wayfarer.core.observe.SeenPlayer;
import wayfarer.core.others.Assaults;
import wayfarer.core.others.Bedtime;
import wayfarer.core.others.Matter;
import wayfarer.core.others.OthersNews;
import wayfarer.core.respawning.DeathCause;
import wayfarer.core.result.ForeignText;
import wayfarer.core.sleeping.SleepRules.Sleepers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Watches what happens to the other players: that they go to bed, are attacked, die, come or go. Client thread only. */
public final class OthersWatch {
	/** What the event about those in bed is about; the others are about a player, whose name has no space. */
	private static final String BED = "in bed";
	/** Vanilla: the translation keys of the messages ({@code PlayerList.placeNewPlayer}, {@code ServerGamePacketListenerImpl.removePlayerFromWorld}). */
	private static final String JOINED = "multiplayer.player.joined";
	private static final String JOINED_RENAMED = "multiplayer.player.joined.renamed";
	private static final String LEFT = "multiplayer.player.left";
	private static final String DEATH = "death.";
	/**
	 * Design choice: vanilla counts the player themselves too, and says so before it tells them that they lie down, which follows with the next tick of the server
	 * ({@code ServerEntity.sendChanges}). Half a second is enough for that. Cost: the AI hears of others so much later.
	 */
	private static final int SETTLING = WaitLimits.SECOND / 2;

	/**
	 * What the server has said last about those who sleep.
	 *
	 * @param sleepers with the player themselves
	 * @param at       the game time of the message
	 */
	private record Said(Sleepers sleepers, long at) {
	}

	/** @param by the kind of the mob that has hit them last */
	private record Hit(DamageSource source, String by) {
	}

	private final OthersNews news;
	private Bedtime bedtime = new Bedtime();
	private Assaults assaults = newAssaults();
	/** Until it is clear whether the player themselves is one of them, or null. */
	private Said said;
	/** What has hit each of the others last. */
	private final Map<UUID, Hit> hits = new HashMap<>();

	private OthersWatch(OthersNews news) {
		this.news = news;
	}

	private static Assaults newAssaults() {
		return new Assaults(CombatTracker.RESET_COMBAT_STATUS_TIME);
	}

	/** Keeps {@code news} up to date. To be called before a {@code PlayerControl} is made, so that work winds up in the same tick. */
	public static void register(OthersNews news) {
		OthersWatch watch = new OthersWatch(news);
		ClientReceiveMessageEvents.GAME.register((message, _) -> watch.hear(message));
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			if (mc.player == null) watch.forget();
			else if (!mc.isPaused()) watch.look(mc.player);
		});
	}

	private void forget() {
		news.forget();
		bedtime = new Bedtime();
		assaults = newAssaults();
		said = null;
		hits.clear();
	}

	private void hear(Component message) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;
		Sleepers sleepers = SleepMessage.sleepers(message);
		if (sleepers != null) said = new Said(sleepers, player.level().getGameTime());
		if (!(message.getContents() instanceof TranslatableContents text)) return;
		Object[] args = text.getArgs();
		if (args.length == 0) return;
		HoverEvent.EntityTooltipInfo who = player(args[0]);
		if (who == null || who.uuid.equals(player.getUUID())) return;
		String name = ForeignText.word(who.name.map(Component::getString).orElse(""));
		switch (text.getKey()) {
			case JOINED, JOINED_RENAMED -> news.joined(name);
			case LEFT -> {
				news.left(name);
				isSafe(name);
			}
			default -> {
				if (!text.getKey().startsWith(DEATH)) return;
				DeathCause cause = DeathMessage.cause(message, who.uuid);
				news.died(name, cause.of(), cause.killer());
				isSafe(name);
			}
		}
	}

	/** Vanilla: a name in a message tells whose it is when the mouse is over it ({@code Entity.getDisplayName}). Null when it is not that of a player, but of a pet. */
	private static HoverEvent.EntityTooltipInfo player(Object name) {
		return name instanceof Component text && text.getStyle().getHoverEvent() instanceof HoverEvent.ShowEntity(HoverEvent.EntityTooltipInfo who)
			&& who.type == EntityTypes.PLAYER ? who : null;
	}

	/** Their fight is over, because they are dead or gone. */
	private void isSafe(String name) {
		assaults.ends(name);
		news.isOver(name);
	}

	private void look(LocalPlayer player) {
		lookForSleepers(player);
		lookForFights(player);
	}

	private void lookForSleepers(LocalPlayer player) {
		long today = DayTime.daysOver(player.level().getOverworldClockTime());
		List<String> names = others(player).stream().filter(Player::isSleeping).map(OtherPlayers::name).sorted().toList();
		if (said != null && player.level().getGameTime() - said.at() >= SETTLING) {
			// With enough of them the night passes, and nobody waits any more.
			int sleeping = said.sleepers().areTooFew() ? said.sleepers().sleeping() - (player.isSleeping() ? 1 : 0) : 0;
			bedtime.says(today, sleeping, said.sleepers().needed());
			said = null;
		}
		if (!player.isSleeping() && bedtime.isNews(today)) news.happens(BED, bedtime.matter(names));
		if (!bedtime.isOver(today)) news.goesOn(BED, bedtime.matter(names));
		else if (news.isOver(BED)) bedtime.unheard();
	}

	private void lookForFights(LocalPlayer player) {
		long now = player.level().getGameTime();
		for (Player other : others(player)) {
			String name = OtherPlayers.name(other);
			Hit before = hits.get(other.getUUID());
			DamageSource source = other.getLastDamageSource();
			if (source != null && (before == null || before.source() != source)) {
				// Falls and fire are not the business of somebody else, and what players do to each other is not either.
				before = source.getEntity() instanceof Mob mob ? new Hit(source, MobSight.id(mob.getType())) : new Hit(source, null);
				hits.put(other.getUUID(), before);
				if (before.by() != null && assaults.begins(name, other.distanceTo(player), now)) news.happens(name, matter(player, other, before.by()));
			}
			if (before != null && before.by() != null) news.goesOn(name, matter(player, other, before.by()));
		}
		assaults.over(now).forEach(news::isOver);
	}

	private static Matter matter(LocalPlayer player, Player other, String by) {
		return Assaults.matter(new SeenPlayer(OtherPlayers.name(other), new SeenPlayer.Where.At(other.getX(), other.getY(), other.getZ()),
			new SeenPlayer.Body(other.getHealth(), other.getMaxHealth(), false)), by, player.getX(), player.getY(), player.getZ());
	}

	private static List<? extends Player> others(LocalPlayer player) {
		return player.level().players().stream().filter(one -> one != player && !one.isSpectator()).toList();
	}
}
