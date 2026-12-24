package wayfarer.client.brewing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import wayfarer.client.control.MenuClicks;
import wayfarer.client.world.Carried;
import wayfarer.core.brewing.Order;
import wayfarer.core.brewing.Order.Load;
import wayfarer.core.brewing.Order.Supplies;
import wayfarer.core.brewing.Stand;
import wayfarer.core.items.Stack;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** A brewing stand that is open on the player's screen: what is in it, and what moves in and out. Client thread only. */
final class OpenStand {
	/** Vanilla: {@code BrewingStandMenu.INGREDIENT_SLOT} and {@code FUEL_SLOT}. The bottles come before them. */
	private static final int INGREDIENT_SLOT = 3;
	private static final int FUEL_SLOT = 4;

	private final BrewingStandMenu menu;
	private final MenuClicks clicks;

	OpenStand(LocalPlayer player, BrewingStandMenu menu) {
		this.menu = menu;
		this.clicks = new MenuClicks(player, menu);
	}

	/** What is in it, as far as the server has told. */
	Stand read() {
		ItemStack ingredient = menu.getSlot(INGREDIENT_SLOT).getItem();
		return new Stand(names(menu.slots.stream().limit(Stand.PLACES).map(Slot::getItem)), ingredient.isEmpty() ? null : Carried.id(ingredient.getItem()),
			ingredient.getCount(), menu.getFuel(), menu.getSlot(FUEL_SLOT).getItem().getCount(), menu.getBrewingTicks());
	}

	/** The slots with the bottles and what lies there to brew with, as far as there is something in them. */
	private List<Slot> filled() {
		return menu.slots.stream().limit(INGREDIENT_SLOT + 1).filter(Slot::hasItem).toList();
	}

	/** The bottles in it and what lies there to brew with. */
	Stream<ItemStack> contents() {
		return filled().stream().map(slot -> slot.getItem().copy());
	}

	/** What the player has once the {@link #contents} are out. */
	Supplies supplies(String ingredient) {
		List<Stack> asMade = Stream.concat(carried(), contents()).filter(Carried::asMade).map(Carried::stack).toList();
		return new Supplies(names(carried().filter(OpenStand::isPotion)), names(contents().filter(OpenStand::isPotion)), Stack.count(asMade, ingredient),
			Stack.count(asMade, Order.FUEL));
	}

	private Stream<ItemStack> carried() {
		return clicks.inventory().stream().map(Slot::getItem);
	}

	/** The name of every single item. */
	static List<String> names(Stream<ItemStack> stacks) {
		return stacks.flatMap(stack -> Collections.nCopies(stack.getCount(), Carried.name(stack)).stream()).toList();
	}

	/** Whether it is a potion as it was brewed, without a name or anything else of its own. */
	private static boolean isPotion(ItemStack stack) {
		return stack.is(ItemTags.BREWING_POTION_INPUTS) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion()
			.filter(kind -> ItemStack.isSameItemSameComponents(stack, PotionContents.createItemStack(stack.getItem(), kind))).isPresent();
	}

	/** Takes out the {@link #contents} and puts in what is ordered, all in this tick, so that nothing can come in between. */
	void move(Load load, String ingredient) {
		filled().forEach(clicks::moveAll);
		for (int place = 0; place < load.count(); place++) put(stack -> isPotion(stack) && Carried.name(stack).equals(load.bottle()), place);
		if (load.count() > 0) put(isAsMade(ingredient), INGREDIENT_SLOT);
		if (load.powder() > 0) put(isAsMade(Order.FUEL), FUEL_SLOT);
	}

	private static Predicate<ItemStack> isAsMade(String item) {
		return stack -> Carried.id(stack.getItem()).equals(item) && Carried.asMade(stack);
	}

	/** Puts one of them into a slot of the brewing stand. Not with a shift-click, which puts blaze powder where the fuel belongs. */
	private void put(Predicate<ItemStack> wanted, int into) {
		clicks.move(clicks.inventory().stream().filter(slot -> wanted.test(slot.getItem())).findFirst().orElseThrow(), 1, menu.getSlot(into));
	}
}
