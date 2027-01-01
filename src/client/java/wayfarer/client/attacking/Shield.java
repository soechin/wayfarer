package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.control.UseKey;
import wayfarer.core.attacking.Footwork;
import wayfarer.core.attacking.SeenBlows;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * The shield in the off hand of the player, which they raise between two hits. Client thread only.
 *
 * <p>Vanilla: an item in use keeps the player from hitting ({@code Minecraft.handleKeybinds}). But they can lower it, hit and raise it again in
 * the same tick, so it costs no hit. It blocks 5 ticks after that ({@code BlocksAttacks.blockDelaySeconds}), and only what comes from the
 * front.
 */
final class Shield {
	/** Vanilla: a creeper explodes this many ticks after it began to swell ({@code Creeper.DEFAULT_MAX_SWELL}). */
	private static final int FUSE = 30;
	/** Vanilla: when it counts as swollen altogether ({@code Creeper.getSwelling}). */
	private static final int SWOLLEN = FUSE - 2;
	/**
	 * Measured: the client hears late that it swells. Of 23 explosions, 19 came a tick sooner than by what the client shows, and 4 came two ticks sooner, with the
	 * server on the same computer.
	 */
	private static final int SWELLS_LATE = 2;

	/** Derived: the client sees a blow a tick after it, and the server hears of what the player does then in the next one. */
	static final int SEEN_LATE = 2;

	private final LocalPlayer player;
	private final SeenBlows<Mob> blows = new SeenBlows<>();

	Shield(LocalPlayer player) {
		this.player = player;
	}

	/**
	 * Takes note of which of these mobs hit; to be called in every tick. Vanilla: {@code MeleeAttackGoal} and {@code MeleeAttack} let a mob swing an arm with
	 * its blow, also a hoglin, which has none. A polar bear stands on its hind legs for the last half second before it can strike and comes down when it does,
	 * or when it begins to wait anew ({@code PolarBearMeleeAttackGoal}). Others show nothing, such as a slime, a phantom and a vex.
	 */
	void watch(Collection<Mob> mobs) {
		blows.watch(mobs.stream().filter(Mob::isSwinging).collect(Collectors.toSet()),
			mobs.stream().filter(mob -> mob instanceof PolarBear bear && bear.isStanding()).collect(Collectors.toSet()), player.level().getGameTime());
	}

	/** For how many ticks the mob cannot hit, because the player has just seen it hit. */
	int quiet(Mob mob) {
		return blows.quiet(mob, MobFacts.every(mob) - SEEN_LATE, player.level().getGameTime());
	}

	/** In how many ticks it blocks when the player stands behind it from now on, or {@link Footwork#UNGUARDED}. */
	int untilUp() {
		if (isUp()) return Math.max(0, Footwork.OPEN - player.getTicksUsingItem());
		return isReady(player) ? Footwork.OPEN : Footwork.UNGUARDED;
	}

	/** In how many ticks a creeper that swells explodes at the soonest. */
	static int untilBlast(Creeper creeper) {
		return Math.max(1, FUSE - SWELLS_LATE - Math.round(creeper.getSwelling(1) * SWOLLEN));
	}

	/**
	 * Whether it is for the blows of that mob, which it is not when they break it or wear it off fast. Vanilla: an axe, or the hit of a warden, keeps the player from
	 * raising it again for a while ({@code LivingEntity.getSecondsToDisableBlocking}), and what hurts by touch, such as a slime, does so in every tick and leaves no
	 * moment to hit ({@code AbstractCubeMob.playerTouch}). Design choice. Cost: none that showed in 96 fights in a dead end.
	 */
	static boolean isFor(Mob mob) {
		return mob.getSecondsToDisableBlocking() == 0 && MobFacts.every(mob) > Footwork.OPEN;
	}

	/** Whether the player holds one that can be raised. Vanilla: after the hit of an axe it cannot for 5 seconds. */
	static boolean isReady(LocalPlayer player) {
		ItemStack held = player.getOffhandItem();
		return held.has(DataComponents.BLOCKS_ATTACKS) && !player.getCooldowns().isOnCooldown(held);
	}

	/** Raises it in the coming tick, or keeps it raised, unless the player uses something else. */
	void raise() {
		if (isUp()) key().wayfarer$hold();
		else if (isReady(player)) key().wayfarer$useOffHand();
	}

	/** Lowers it at once. */
	void lower() {
		if (isUp()) key().wayfarer$letGo();
	}

	private boolean isUp() {
		return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND && player.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
	}

	private static UseKey key() {
		return (UseKey) Minecraft.getInstance();
	}
}
