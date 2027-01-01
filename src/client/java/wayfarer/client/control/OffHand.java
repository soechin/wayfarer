package wayfarer.client.control;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Names;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.repairing.Mending;
import wayfarer.core.repairing.Mending.Worn;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * Holds something worn with the mending enchantment in the off hand while experience comes, and puts back what was there. That goes on beside what the player
 * is doing: nothing waits for it. Client thread only.
 */
public final class OffHand {
	/**
	 * What is in the off hand for a moment.
	 *
	 * @param slot   where it was in the inventory, and what it has taken the place of is now
	 * @param before that, or nothing
	 */
	private record Lent(int slot, Item item, ItemStack before) {
	}

	/**
	 * Design choice: for how many ticks the server can still say that it was otherwise. Vanilla: it ignores the click when it has opened another menu that the
	 * client has not heard of ({@code ServerGamePacketListenerImpl.handleContainerClick}), and what the player has just picked up can lie in the slot already. Cost:
	 * when the user puts such a thing into the off hand right after it has come back, it goes out of there once.
	 */
	private static final int WATCHED = WaitLimits.SECOND;

	private final Predicate<LocalPlayer> hunted;
	private final Mending<ExperienceOrb> mending = new Mending<>();
	/** Null while the off hand holds what the AI or the user has put there. */
	private Lent lent;
	/** What has just been given back, as long as it is {@link #WATCHED}, or null. */
	private Lent returned;
	private int watched;

	/** @param hunted whether something is after the player, so that they need what they have in the off hand */
	public OffHand(Predicate<LocalPlayer> hunted) {
		this.hunted = hunted;
	}

	/**
	 * To be called in every tick, before the player does anything else.
	 *
	 * @param during what they are doing, or null while the AI thinks
	 * @param may    whether nobody else moves the player
	 * @return what there is to show of it, or null
	 */
	Phrase tick(LocalPlayer player, Action during, boolean may) {
		boolean comes = mending.comes(orbs(player), during != null && during.bringsExperience());
		boolean fights = during != null && during.foe() != null && during.foe().isAlive();
		boolean mends = comes && may && !fights && !hunted.test(player);
		if (returned != null) watch(player);
		if (lent != null && !(mends && staysLent(player, during))) giveBack(player);
		return mends && lent == null ? lend(player, during) : null;
	}

	/** The same as at the end of the experience, before an action starts. What that puts into the off hand stays there. */
	void release(LocalPlayer player) {
		giveBack(player);
		returned = null;
	}

	/** The player has left the world. */
	void forget() {
		lent = null;
		returned = null;
	}

	/** Puts what belongs into the off hand back there, at once and before the server answers. When nothing can move, that waits. */
	private void giveBack(LocalPlayer player) {
		if (lent == null || !canMove(player)) return;
		// It is not there when the user has moved it, or when the player has lost it by dying.
		if (player.getOffhandItem().is(lent.item())) {
			int home = home(player, lent);
			// Cost: when there is no empty slot either, what has taken the place of the lent thing comes into the off hand, so that no tool misses that.
			if (home < 0) home = player.getInventory().getFreeSlot();
			swap(player, home < 0 ? lent.slot() : home);
			returned = lent;
			watched = 0;
		}
		lent = null;
	}

	/** Gives it back once more when the server says that it is still there, or that something else has come into an off hand that was empty. */
	private void watch(LocalPlayer player) {
		ItemStack held = player.getOffhandItem();
		boolean wrong = returned.before().isEmpty() ? !held.isEmpty() : held.is(returned.item()) && !returned.before().is(returned.item());
		int home = home(player, returned);
		if (wrong && home >= 0 && canMove(player)) swap(player, home);
		if (++watched >= WATCHED) returned = null;
	}

	private static List<ExperienceOrb> orbs(LocalPlayer player) {
		return player.level().getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(Mending.REACH),
			orb -> orb.distanceToSqr(player) <= Mending.REACH * Mending.REACH);
	}

	private boolean staysLent(LocalPlayer player, Action during) {
		ItemStack held = player.getOffhandItem();
		return held.is(lent.item()) && isMended(held, during) && (!lent.before().isEmpty() || Mending.hasWayBack(Carried.free(player)));
	}

	private Phrase lend(LocalPlayer player, Action during) {
		if (!canMove(player) || Hand.showsItems() || player.isUsingItem() || !isToSpare(player)) return null;
		Inventory inventory = player.getInventory();
		// What is in hand is repaired there.
		List<Worn> worn = IntStream.range(0, Inventory.INVENTORY_SIZE).filter(slot -> slot != inventory.getSelectedSlot() && isMended(inventory.getItem(slot), during))
			.mapToObj(slot -> new Worn(slot, inventory.getItem(slot).getDamageValue(), inventory.getItem(slot).getMaxDamage())).toList();
		int slot = Mending.mostWorn(worn).map(Worn::slot).orElse(-1);
		if (slot < 0) return null;
		Item item = inventory.getItem(slot).getItem();
		lent = new Lent(slot, item, player.getOffhandItem().copy());
		returned = null;
		swap(player, slot);
		return HudText.MENDING.of(Names.of(item));
	}

	/**
	 * Whether the off hand is free for it: empty, or with a shield that needs no repair itself. Design choice: anything else was put there for a reason, such as a
	 * totem of undying, and would count as carried in the inventory, where the tools use it up. Cost: with a torch there, only what the player holds or wears is
	 * repaired.
	 */
	private static boolean isToSpare(LocalPlayer player) {
		ItemStack held = player.getOffhandItem();
		return held.isEmpty() ? Mending.hasWayBack(Carried.free(player)) : held.has(DataComponents.BLOCKS_ATTACKS) && !canMend(held);
	}

	private static boolean isMended(ItemStack stack, Action during) {
		return canMend(stack) && (during == null || during.spares(stack));
	}

	private static boolean canMend(ItemStack stack) {
		return stack.isDamaged() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.REPAIR_WITH_XP);
	}

	/**
	 * Vanilla: the server ignores clicks into the inventory while another menu is open, and all those of a spectator and of a dead player
	 * ({@code ServerGamePacketListenerImpl.handleContainerClick}). In their own inventory the player can have something at the mouse.
	 */
	private static boolean canMove(LocalPlayer player) {
		return player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty() && !player.isSpectator() && !player.isDeadOrDying();
	}

	/** The slot with what belongs into the off hand, which is where it was put unless somebody has moved it, or -1 when it is gone. */
	private static int home(LocalPlayer player, Lent thing) {
		Inventory inventory = player.getInventory();
		return IntStream.concat(IntStream.of(thing.slot()), IntStream.range(0, Inventory.INVENTORY_SIZE))
			.filter(slot -> ItemStack.matches(inventory.getItem(slot), thing.before())).findFirst().orElse(-1);
	}

	private static void swap(LocalPlayer player, int slot) {
		new MenuClicks(player, player.inventoryMenu).swapWithOffHand(slot);
	}
}
