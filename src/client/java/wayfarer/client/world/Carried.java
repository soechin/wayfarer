package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import wayfarer.core.items.Stack;
import wayfarer.core.observe.Equipment.Place;
import wayfarer.core.observe.ItemDetails;
import wayfarer.core.observe.ItemList;
import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Items by their ids, and what of them is in the player's inventory, without the off hand and what they wear. Client thread only. */
public final class Carried {
	/**
	 * What the AI asks for where it has to say which potion it means.
	 *
	 * @param name as {@link #name} has it, or only the id for a potion of any kind
	 */
	public record Named(Item item, String name) {
	}

	private Carried() {
	}

	/** The item with this id, with or without {@code minecraft:}, or null if there is none. */
	public static Item item(String id) {
		Identifier identifier = Identifier.tryParse(id);
		return identifier == null ? null : BuiltInRegistries.ITEM.getOptional(identifier).orElse(null);
	}

	/**
	 * The item that places this block, such as that of a sign for one on a wall, or null. Vanilla: a cauldron with water in it belongs to the item of the empty one,
	 * which does not place it.
	 */
	public static BlockItem placing(Block block) {
		return block.asItem() instanceof BlockItem item && (item.getBlock() == block || item instanceof StandingAndWallBlockItem) ? item : null;
	}

	/** The answer when there is no item with this id. */
	public static ToolResult noItem(String id) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no item " + id,
			"write its id, such as oak_planks; get_status lists the ids of what you carry");
	}

	/** The id as the AI is told it, without {@code minecraft:}. */
	public static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toShortString();
	}

	/** What the AI calls it where that matters: its id, and for a potion which one it is as well, such as {@code potion[healing]}. */
	public static String name(ItemStack stack) {
		String kind = potion(stack);
		return id(stack.getItem()) + (kind == null ? "" : "[" + kind + "]");
	}

	/** What the AI means with such a name, or null if there is no such item. */
	public static Named named(String name) {
		int details = name.indexOf('[');
		Item item = item(details < 0 ? name : name.substring(0, details));
		return item == null ? null : new Named(item, id(item) + (details < 0 ? "" : name.substring(details)));
	}

	public static int count(LocalPlayer player, Item item) {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/**
	 * How many blocks the player can place with that item: as many as they carry, but in creative mode {@link CarriedBlocks#UNLIMITED} of every kind. Vanilla:
	 * placing uses up none there ({@code ItemStack.consume}), and the inventory of that mode has them all.
	 */
	public static int toPlace(LocalPlayer player, Item item) {
		int count = count(player, item);
		return player.hasInfiniteMaterials() && item instanceof BlockItem && (count > 0 || exists(player, item) && slotForNew(player) >= 0) ? CarriedBlocks.UNLIMITED : count;
	}

	/** Whether the item is one of this world. Vanilla: the server gives out none that belongs to an experiment that is off ({@code handleSetCreativeModeSlot}). */
	public static boolean exists(LocalPlayer player, Item item) {
		return item.isEnabled(player.level().enabledFeatures());
	}

	/**
	 * The inventory slot for what creative mode gives the player: the first empty one, which is in the hotbar if possible. With none, that of a plain block, the
	 * last one, because creative mode gives that again at any time; -1 when there is none of these either. Cost: a full inventory loses that block.
	 */
	public static int slotForNew(LocalPlayer player) {
		Inventory inventory = player.getInventory();
		int free = inventory.getFreeSlot();
		return free >= 0 ? free : IntStream.range(0, Inventory.INVENTORY_SIZE).filter(slot -> inventory.getItem(slot).getItem() instanceof BlockItem
			&& asMade(inventory.getItem(slot))).max().orElse(-1);
	}

	/** How many inventory slots are empty. */
	public static int free(LocalPlayer player) {
		return (int) player.getInventory().getNonEquipmentItems().stream().filter(ItemStack::isEmpty).count();
	}

	/** The first inventory slot with such an item, the one in hand if possible, or -1 if there is none. */
	public static int slot(LocalPlayer player, Predicate<ItemStack> wanted) {
		Inventory inventory = player.getInventory();
		if (wanted.test(inventory.getSelectedItem())) return inventory.getSelectedSlot();
		return IntStream.range(0, Inventory.INVENTORY_SIZE).filter(slot -> wanted.test(inventory.getItem(slot))).findFirst().orElse(-1);
	}

	/**
	 * How often the item can still be used before it breaks, or null if it does not wear out. Vanilla: it breaks when its damage reaches
	 * the most it can take ({@code ItemStack.applyDamage}).
	 */
	public static Integer uses(ItemStack stack) {
		return stack.isDamageableItem() ? stack.getMaxDamage() - stack.getDamageValue() : null;
	}

	/** Which potion it holds, such as {@code healing} or {@code water}, or null. That can be an arrow as well as a bottle. */
	public static String potion(ItemStack stack) {
		return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().map(Registered::id).orElse(null);
	}

	/** What it is beyond its id. The enchantments of an enchanted book are those that an anvil takes from it. */
	public static ItemDetails details(ItemStack stack) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		return new ItemDetails(potion(stack), Enchantments.of(stack), name == null ? null : name.getString());
	}

	/** Where the player can wear it, or null: on the body, or in the off hand for a shield. */
	public static EquipmentSlot placeToWear(LocalPlayer player, ItemStack stack) {
		EquipmentSlot place = player.getEquipmentSlotForItem(stack);
		return (isOnBody(place) || place == EquipmentSlot.OFFHAND) && player.isEquippableInSlot(stack, place) ? place : null;
	}

	/** What the player wears there; nothing when they only hold it, such as a torch in the off hand. */
	public static ItemStack worn(LocalPlayer player, Place place) {
		EquipmentSlot slot = slot(place);
		ItemStack stack = player.getItemBySlot(slot);
		return isOnBody(slot) || placeToWear(player, stack) == slot ? stack : ItemStack.EMPTY;
	}

	/** Where vanilla keeps what is there. */
	public static EquipmentSlot slot(Place place) {
		return switch (place) {
			case MAIN_HAND -> EquipmentSlot.MAINHAND;
			case OFF_HAND -> EquipmentSlot.OFFHAND;
			case HEAD -> EquipmentSlot.HEAD;
			case CHEST -> EquipmentSlot.CHEST;
			case LEGS -> EquipmentSlot.LEGS;
			case FEET -> EquipmentSlot.FEET;
		};
	}

	/** The other way round, for a slot that a player has. */
	public static Place place(EquipmentSlot slot) {
		return Stream.of(Place.values()).filter(place -> slot(place) == slot).findFirst().orElseThrow();
	}

	private static boolean isOnBody(EquipmentSlot place) {
		return place.getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
	}

	/** As a line for the AI is made of it. */
	public static ItemList.Item listed(ItemStack stack) {
		return new ItemList.Item(id(stack.getItem()), stack.getCount(), uses(stack));
	}

	/** What the rules have to know to choose between stacks. Of an enchanted book, the enchantments are those that it holds. */
	public static Stack stack(ItemStack stack) {
		return new Stack(id(stack.getItem()), stack.getCount(), EnchantmentHelper.getEnchantmentsForCrafting(stack).size(), uses(stack));
	}

	/**
	 * Whether it is as it was made. Design choice: a block that uses things up by the number, such as a furnace, only gets such ones, so that
	 * nothing damaged, enchanted or renamed is lost. Cost: that counts as missing, and worn out iron tools cannot be smelted into nuggets.
	 */
	public static boolean asMade(ItemStack stack) {
		return stack.getComponentsPatch().isEmpty();
	}

	/** Whether it is made of diamond or netherite, which is what it is repaired with. */
	public static boolean precious(ItemStack stack) {
		return stack.isValidRepairItem(new ItemStack(Items.DIAMOND)) || stack.isValidRepairItem(new ItemStack(Items.NETHERITE_INGOT));
	}

	/**
	 * The first of these items that the inventory has no room for, or null when there is room for all. Vanilla would throw it on the
	 * ground, or leave it where it is.
	 */
	public static ItemStack tooMuch(LocalPlayer player, Stream<ItemStack> items) {
		return without(player, items).findFirst().orElse(null);
	}

	/** What is left of these items when as much of them as it has room for is in the inventory. */
	public static List<ItemStack> homeless(LocalPlayer player, Stream<ItemStack> items) {
		return without(player, items).toList();
	}

	private static Stream<ItemStack> without(LocalPlayer player, Stream<ItemStack> items) {
		SimpleContainer inventory = new SimpleContainer(player.getInventory().getNonEquipmentItems().stream().map(ItemStack::copy)
			.toArray(ItemStack[]::new));
		return items.map(inventory::addItem).filter(stack -> !stack.isEmpty());
	}
}
