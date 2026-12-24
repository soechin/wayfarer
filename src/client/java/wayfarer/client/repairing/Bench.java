package wayfarer.client.repairing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Enchantments;
import wayfarer.core.items.Stack.Part;
import wayfarer.core.repairing.Choice;
import wayfarer.core.repairing.Piece;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** An anvil or the like that is open on the player's screen: what lies in it, and what comes out. Client thread only. */
final class Bench {
	private final LocalPlayer player;
	private final AbstractContainerMenu menu;
	private final MenuClicks clicks;
	/** Where things go in, first the one that it changes. */
	private final List<Slot> inputs;
	private final Slot input;
	private final Slot result;
	/** Where the things in it came from, in the same order, as many as were put in. */
	private final List<Slot> homes = new ArrayList<>();
	/** What the client has put in first, before the server has told what lies there. */
	private ItemStack put;
	/** What lay there when the server was asked for what comes out. */
	private ItemStack before;

	/**
	 * @param result the number of the slot where something comes out
	 * @param inputs the numbers of those where things go in, in the order of {@link Choice#parts}
	 */
	Bench(LocalPlayer player, AbstractContainerMenu menu, int result, int... inputs) {
		this.player = player;
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
		this.inputs = Arrays.stream(inputs).mapToObj(menu::getSlot).toList();
		this.input = this.inputs.getFirst();
		this.result = menu.getSlot(result);
	}

	/** What the rules have to know of a stack. */
	static Piece piece(ItemStack stack) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		return new Piece(Carried.stack(stack), stack.isDamageableItem() ? stack.getMaxDamage() : null, name == null ? null : name.getString(),
			Enchantments.of(stack), Enchantments.worth(stack), trim(stack));
	}

	private static String trim(ItemStack stack) {
		ArmorTrim trim = stack.get(DataComponents.TRIM);
		return trim == null ? null : name(trim.pattern()) + ":" + name(trim.material());
	}

	/** What the AI calls a pattern or a material of a trim. One without an id comes from a command. */
	static String name(Holder<?> holder) {
		return holder.unwrapKey().map(key -> key.identifier().toShortString()).orElse("unknown");
	}

	static List<Piece> pieces(Stream<ItemStack> stacks) {
		return stacks.map(Bench::piece).toList();
	}

	/** What the player carries, slot by slot. */
	List<Piece> carried() {
		return pieces(clicks.inventory().stream().map(Slot::getItem));
	}

	/** Puts the things in, which the client does on its own first, as vanilla does. */
	void putIn(Choice choice) {
		List<Slot> carried = clicks.inventory();
		for (Part part : choice.parts()) {
			Slot home = carried.get(part.stack());
			clicks.move(home, part.count(), inputs.get(homes.size()));
			homes.add(home);
		}
	}

	/** Asks the server to tell what is in it now. */
	void ask() {
		put = input.getItem();
		clicks.askForEverything();
	}

	/**
	 * Whether the server has told since that everything was put in. Vanilla: when it tells everything, the client gets a new stack for each
	 * slot, even for one that stays the same, and when the player picks something up, only for the slot where that goes
	 * ({@code ClientPacketListener.handleContainerContent}, {@code handleContainerSetSlot}). It can also tell how it was between two of the clicks.
	 */
	boolean isTold() {
		return input.getItem() != put && isFilled() && menu.getCarried().isEmpty();
	}

	/** Whether everything that was put in lies there. */
	boolean isFilled() {
		return inputs.subList(0, homes.size()).stream().allMatch(Slot::hasItem);
	}

	/** What comes out; empty if nothing does. */
	ItemStack result() {
		return result.getItem();
	}

	/**
	 * Asks the server for what comes out, without taking it here yet, so that nobody takes it for done before the server has done it. It goes to
	 * where the first thing came from, if that was all there was. The last click picks up that thing, which is only still there when the
	 * server has refused. So there is something to see in both cases, and nothing else that changes meanwhile looks like an answer.
	 */
	void take() {
		before = input.getItem().copy();
		Slot home = homes.getFirst();
		if (home.hasItem()) {
			clicks.request(result.index, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
		} else {
			clicks.request(result.index, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
			clicks.request(home.index, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
		}
		clicks.askForEverythingAfter(input.index);
	}

	/** Whether the server has given out what comes out: what it was made of is gone. */
	boolean isTaken() {
		return !ItemStack.matches(input.getItem(), before) && !isRefused();
	}

	/** Whether the server has not given it: it is the first thing that the mouse holds now. */
	boolean isRefused() {
		return ItemStack.matches(menu.getCarried(), before);
	}

	/** Takes out what was put in, also what the mouse has picked up of it. What finds no room stays. */
	void giveBack() {
		if (!menu.getCarried().isEmpty()) clicks.pickUp(input);
		for (int i = 0; i < homes.size(); i++) {
			if (inputs.get(i).hasItem()) clicks.moveBack(inputs.get(i), homes.get(i));
		}
	}

	/** Whether the inventory has no room for what still lies in it. Vanilla then throws it on the ground when the screen closes. */
	boolean isStuck() {
		return player.containerMenu == menu && Carried.tooMuch(player, inputs.stream().map(slot -> slot.getItem().copy())) != null;
	}
}
