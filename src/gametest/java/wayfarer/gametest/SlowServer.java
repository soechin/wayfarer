package wayfarer.gametest;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * What the server does with clicks into a menu, with hits on blocks and with meals while a test makes it slow or strict, when it tells of blocks that change,
 * and what the player finds while a screen closes. Server thread only.
 */
public final class SlowServer {
	/** With which click it begins, by the number of its slot, or null for a server as usual. */
	private static IntPredicate first;
	/** Whether it answers those clicks at once with everything as it was, and does nothing with them. */
	private static boolean refuses;
	private static boolean holdsHits;
	private static final List<Runnable> HELD = new ArrayList<>();
	private static Runnable before = () -> {
	};
	private static boolean refusesMeals;
	private static boolean keepsBlocks;
	private static ItemStack found = ItemStack.EMPTY;

	private SlowServer() {
	}

	/** From such a click on, it hears of none until {@link #goOn}, as over a slow connection. */
	static void holdFrom(IntPredicate slot) {
		first = slot;
		refuses = false;
	}

	/** It hears of no hit on a block until {@link #goOn}, as over a slow connection. */
	static void holdHits() {
		holdsHits = true;
	}

	/** Called in place of a hit that has arrived, or of the end of one; answers whether it hears of that only later. */
	public static boolean takesHit(Runnable hit) {
		if (holdsHits) HELD.add(hit);
		return holdsHits;
	}

	/** It takes back every click, as a server that protects a place does. */
	static void refuseAll() {
		refuse(_ -> true);
	}

	/** The same with such clicks only. */
	static void refuse(IntPredicate slot) {
		first = slot;
		refuses = true;
	}

	/** This happens just before it hears of the next click. */
	static void beforeAClick(Runnable what) {
		before = what;
	}

	/** Whether it takes back every meal at its end. */
	static void refuseMeals(boolean refuses) {
		refusesMeals = refuses;
	}

	public static boolean refusesMeals() {
		return refusesMeals;
	}

	/** Whether it keeps to itself which blocks change, as over a slow connection. It tells of all of them in the next tick after that. */
	static void keepBlocks(boolean keeps) {
		keepsBlocks = keeps;
	}

	public static boolean keepsBlocks() {
		return keepsBlocks;
	}

	/** Whether there are clicks or hits that it has not heard of yet. */
	static boolean holds() {
		return !HELD.isEmpty();
	}

	/** Hears of them now, all in this tick, and is as usual after that. */
	static void goOn() {
		first = null;
		holdsHits = false;
		List<Runnable> clicks = List.copyOf(HELD);
		HELD.clear();
		clicks.forEach(Runnable::run);
	}

	/** Called in place of a click that has arrived; answers whether the server does nothing with it by itself. */
	public static boolean takes(ServerPlayer player, int slot, Runnable click) {
		before.run();
		before = () -> {
		};
		if (first == null || HELD.isEmpty() && !first.test(slot)) return false;
		if (refuses) player.containerMenu.sendAllDataToRemote();
		else HELD.add(click);
		return true;
	}

	/** The player picks this up in the moment in which they close the next screen: the client has closed it, and the server has not heard of that. */
	static void findWhenClosing(ItemStack item) {
		found = item;
	}

	/** Called when it hears that the player has closed a screen, before it does anything. */
	public static void closes(ServerPlayer player) {
		if (found.isEmpty()) return;
		player.getInventory().add(found);
		found = ItemStack.EMPTY;
		// Vanilla does so in every tick (ServerPlayer.tick), and tells it to the screen that it takes for open.
		player.containerMenu.broadcastChanges();
	}
}
