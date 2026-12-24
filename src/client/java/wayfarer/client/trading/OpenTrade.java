package wayfarer.client.trading;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.core.items.Stack;
import wayfarer.core.items.Stack.Part;
import wayfarer.core.trading.Goods;
import wayfarer.core.trading.Offer;
import wayfarer.core.trading.Offer.Cost;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** The screen of a trader that is open for the player: what is offered, what lies there to pay, and what comes out. Client thread only. */
final class OpenTrade {
	/** Vanilla: the first two slots are for what is paid, and the third for what comes out ({@code MerchantMenu.PAYMENT1_SLOT} and those after it). */
	private static final int FIRST = 0;
	private static final int SECOND = 1;
	private static final int RESULT = 2;

	private final LocalPlayer player;
	private final MerchantMenu menu;
	private final MenuClicks clicks;
	private final Slot first;
	private final Slot second;
	private final Slot result;
	/** The offer that it is about, as it was when the player paid for it last, or null before one is chosen. */
	private MerchantOffer offer;
	/** Its number in the list of the trader. */
	private int index;
	/** What the client has put in first, before the server has told what lies there. */
	private ItemStack put;

	OpenTrade(LocalPlayer player, MerchantMenu menu) {
		this.player = player;
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
		this.first = menu.getSlot(FIRST);
		this.second = menu.getSlot(SECOND);
		this.result = menu.getSlot(RESULT);
	}

	/** All that the trader offers now, and nothing before the server has told it. */
	List<Offer> offers() {
		return menu.getOffers().stream().map(this::offer).toList();
	}

	private Offer offer(MerchantOffer offered) {
		List<Cost> price = new ArrayList<>();
		for (Payment payment : payments(offered)) {
			price.add(new Cost(goods(payment.price), Stack.count(stacks(carried(), payment.cost), Carried.id(payment.price.getItem()))));
		}
		return new Offer(goods(offered.getResult()), price, offered.getMaxUses() - offered.getUses());
	}

	private static Goods goods(ItemStack stack) {
		return new Goods(Carried.id(stack.getItem()), stack.getCount(), stack.getMaxStackSize(), Carried.details(stack));
	}

	/**
	 * One of the things to pay.
	 *
	 * @param cost  what counts as such
	 * @param price it and how many, as it is now
	 */
	private record Payment(ItemCost cost, ItemStack price) {
	}

	private static List<Payment> payments(MerchantOffer offered) {
		return Stream.concat(Stream.of(new Payment(offered.getItemCostA(), offered.getCostA())),
			offered.getItemCostB().stream().map(cost -> new Payment(cost, offered.getCostB()))).toList();
	}

	/** What the player carries, slot by slot. */
	private List<ItemStack> carried() {
		return clicks.inventory().stream().map(Slot::getItem).toList();
	}

	/**
	 * What the rules have to know of them. What may not be given away is as good as an empty slot: vanilla takes anything that has what the offer
	 * asks for, also when it has a name, is enchanted or damaged ({@code ItemCost.test}).
	 */
	private static List<Stack> stacks(List<ItemStack> carried, ItemCost cost) {
		return carried.stream().map(stack -> Carried.stack(ItemStack.isSameItemSameComponents(stack, cost.itemStack()) ? stack : ItemStack.EMPTY)).toList();
	}

	private static List<Part> parts(List<ItemStack> carried, Payment payment, int trades) {
		return Stack.take(stacks(carried, payment.cost), Carried.id(payment.price.getItem()), payment.price.getCount() * trades, Stack.LEAST_MISSED_FIRST);
	}

	/** Everything below is about this one of the {@link #offers}. */
	void choose(int index) {
		this.index = index;
		offer = menu.getOffers().get(index);
	}

	/** The chosen offer as it is now, or null when the trader does not make it any more. Vanilla: whenever something changes, the server tells all offers once more. */
	Offer now() {
		return index < menu.getOffers().size() ? offer(menu.getOffers().get(index)) : null;
	}

	/** The most of so many trades for which there is room. */
	int fits(int trades) {
		int most = trades;
		while (most > 0 && !allFit(most)) most--;
		return most;
	}

	/** Goes through them as they are made: what is paid for some at once can free the slot that they need. */
	private boolean allFit(int trades) {
		SimpleContainer left = new SimpleContainer(carried().stream().map(ItemStack::copy).toArray(ItemStack[]::new));
		Offer each = offer(offer);
		int done = 0;
		while (done < trades) {
			int next = each.atOnce(trades - done);
			for (Payment payment : payments(offer)) parts(left.getItems(), payment, next).forEach(part -> left.removeItem(part.stack(), part.count()));
			if (!left.addItem(given(next)).isEmpty()) return false;
			done += next;
		}
		return true;
	}

	/** What so many trades give. */
	private ItemStack given(int trades) {
		return offer.getResult().copyWithCount(offer.getResult().getCount() * trades);
	}

	/** Whether there is room for what so many trades give, once they are paid. */
	boolean hasRoom(int trades) {
		return Carried.tooMuch(player, Stream.of(given(trades))) == null;
	}

	/**
	 * Tells the server which offer it is about, as vanilla does ({@code MerchantScreen.postButtonClick}). Vanilla then puts in as much as it finds to
	 * pay with, also what may not be given away, so all of that is taken out again.
	 */
	void select() {
		menu.setSelectionHint(index);
		menu.tryMoveItems(index);
		player.connection.send(new ServerboundSelectTradePacket(index));
		for (Slot slot : List.of(first, second)) {
			if (slot.hasItem()) clicks.moveAll(slot);
		}
	}

	/** Puts in exactly what so many trades cost now, and asks the server to tell what is in it then. */
	void pay(int trades) {
		choose(index);
		Slot into = first;
		for (Payment payment : payments(offer)) {
			Slot slot = into;
			List<Slot> carried = clicks.inventory();
			parts(carried(), payment, trades).forEach(part -> clicks.move(carried.get(part.stack()), part.count(), slot));
			into = second;
		}
		put = first.getItem();
		clicks.askForEverything();
	}

	/**
	 * Whether the server has told since that exactly this is in it and what comes out. Vanilla: when it tells everything, the client gets a new
	 * stack for each slot, even for one that stays the same ({@code ClientPacketListener.handleContainerContent}).
	 */
	boolean isPaid(int trades) {
		return first.getItem() != put && first.getItem().getCount() == offer.getCostA().getCount() * trades
			&& second.getItem().getCount() == offer.getCostB().getCount() * trades && menu.getCarried().isEmpty()
			&& ItemStack.matches(result.getItem(), offer.getResult());
	}

	/**
	 * Asks the server for so many trades, without doing them here yet, so that nobody takes them for done before the server has done them. What
	 * comes out stays with the mouse. The last clicks take out what was not used up. So there is something to see in every case, and nothing else
	 * that changes meanwhile looks like an answer.
	 */
	void take(int trades) {
		for (int i = 0; i < trades; i++) clicks.request(RESULT, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
		clicks.request(FIRST, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		clicks.request(SECOND, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		clicks.askForEverything();
	}

	/** Whether something to pay lies in it. */
	boolean isFilled() {
		return first.hasItem() || second.hasItem();
	}

	/** How many trades the server has done, once nothing {@link #isFilled} any more: the mouse holds what they gave. */
	int taken() {
		return menu.getCarried().getCount() / offer.getResult().getCount();
	}

	/**
	 * Asks the server to put what the mouse holds into the inventory, to where vanilla puts it, without doing it here yet: the player can pick up
	 * something first that takes the room. What finds no room goes into the second slot. So there is something to see in every case.
	 */
	void putAway() {
		clicks.request(FIRST, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
		clicks.request(FIRST, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		clicks.request(FIRST, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
		clicks.askForEverythingAfter(SECOND);
	}

	/** Whether the server has done that. */
	boolean isPutAway() {
		return menu.getCarried().isEmpty() && !first.hasItem();
	}

	/** Asks the server in the same way to put back what lies there to pay. What finds no room stays, and the mouse holds what is left of the first. */
	void giveBack() {
		clicks.request(SECOND, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		clicks.request(FIRST, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		clicks.askForEverythingAfter(FIRST);
	}

	/** Whether the server has done that: the first slot is the last that it empties. */
	boolean isGivenBack() {
		return !first.hasItem();
	}

	/** Whether there was no room for a part of it, after either of them. Vanilla throws that on the ground when the screen closes, if there still is none then. */
	boolean isStuck() {
		return isFilled() || !menu.getCarried().isEmpty();
	}

	/** How many the player carries of each thing to pay, also of those that may not be given away. */
	List<Integer> purse() {
		return payments(offer).stream().map(payment -> Carried.count(player, payment.price.getItem())).toList();
	}

	/** How many of what the offer gives the player carries, all of the same kind. */
	int carries() {
		return carried().stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, offer.getResult())).mapToInt(ItemStack::getCount).sum();
	}
}
