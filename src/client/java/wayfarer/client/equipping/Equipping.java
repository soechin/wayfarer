package wayfarer.client.equipping;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import wayfarer.client.control.InventoryChange;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Names;
import wayfarer.core.equipping.EquipRules;
import wayfarer.core.equipping.EquipRules.Piece;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Puts on what the player carries or takes it in the off hand, and takes it off, one {@link Change} at a time. Client thread only. */
public final class Equipping {
	private final PlayerControl control;

	public Equipping(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the item can be put on or taken off, and starts doing it until {@code cancelled} is done.
	 *
	 * @param name    id of the item
	 * @param offHand whether to put it into the off hand, where everything can be, or to take off only what is there
	 */
	public Started start(String name, boolean takeOff, boolean offHand, Future<?> cancelled) {
		// Vanilla: the server ignores the clicks of a spectator into a menu (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("change what you wear");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		if (!takeOff && !offHand && Carried.placeToWear(player, new ItemStack(item)) == null) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, Carried.id(item) + " cannot be worn",
				"name something to wear, such as armor or a shield; to put it into your off hand, call equip with off_hand=true; for tools, weapons and blocks no call "
					+ "is needed: break_block, attack and place_block take them in hand by themselves"));
		}
		Change change = takeOff ? new TakingOff(player, item, offHand) : new PuttingOn(player, item, offHand);
		return control.start(player, change.ready(), cancelled);
	}

	/** @param place where the player wears it or is to wear it */
	private static Piece piece(LocalPlayer player, ItemStack stack, EquipmentSlot place) {
		// Vanilla: ArmorSlot.mayPickup, which the slot of the off hand does not have.
		boolean cursed = isOnBody(place) && !player.isCreative() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
		int enchantments = (int) stack.getEnchantments().keySet().stream().filter(enchantment -> !enchantment.is(EnchantmentTags.CURSE)).count();
		return new Piece(Carried.id(stack.getItem()), stack.getCount(), Carried.uses(stack), Carried.precious(stack), enchantments, cursed);
	}

	private static boolean isOnBody(EquipmentSlot place) {
		return place.getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
	}

	/** One change of what the player wears or has in the off hand. */
	private abstract static class Change extends InventoryChange {
		final Item item;

		Change(LocalPlayer player, Item item) {
			super(player, ErrorCode.NOT_EQUIPPED);
			this.item = item;
		}

		String name() {
			return Carried.id(item);
		}

		void click(int slot, ContainerInput kind) {
			click(slot, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, kind);
		}

		/** What is there, or null. */
		Piece there(EquipmentSlot place) {
			ItemStack stack = player.getItemBySlot(place);
			return stack.isEmpty() ? null : piece(player, stack, place);
		}

		/** The number of the slot in {@link Inventory}. */
		static int slot(EquipmentSlot place) {
			return place == EquipmentSlot.OFFHAND ? Inventory.SLOT_OFFHAND : place.getIndex(Inventory.INVENTORY_SIZE);
		}
	}

	private static final class PuttingOn extends Change {
		private final boolean offHand;
		private final EquipmentSlot place;
		/** Where it lies in the inventory. */
		private int from;
		/** What the player had before in its place, or null. */
		private Piece before;

		PuttingOn(LocalPlayer player, Item item, boolean offHand) {
			super(player, item);
			this.offHand = offHand;
			this.place = offHand ? EquipmentSlot.OFFHAND : Carried.placeToWear(player, new ItemStack(item));
		}

		@Override
		public String doing() {
			return "putting " + (offHand ? name() + " into your off hand" : "on " + name());
		}

		@Override
		public Phrase title() {
			return (offHand ? HudText.PUTTING_IN_OFF_HAND : HudText.PUTTING_ON).of(Names.of(item));
		}

		@Override
		protected ToolResult prepare() {
			Inventory inventory = player.getInventory();
			List<Integer> slots = IntStream.range(0, Inventory.INVENTORY_SIZE)
				.filter(slot -> offHand ? !inventory.getItem(slot).isEmpty() : Carried.placeToWear(player, inventory.getItem(slot)) != null).boxed().toList();
			List<Piece> pieces = slots.stream().map(slot -> piece(player, inventory.getItem(slot), place)).toList();
			before = there(place);
			EquipRules.Choice choice = offHand ? EquipRules.hold(name(), pieces, before) : EquipRules.putOn(name(), Carried.place(place), pieces, before);
			if (choice.answer() != null) return choice.answer();
			from = slots.get(choice.piece());
			return null;
		}

		/** Picks it up, puts it on, and puts down there what the mouse holds then: what was there before, or the rest of a stack. */
		@Override
		protected void move() {
			click(from, ContainerInput.PICKUP);
			click(slot(place), ContainerInput.PICKUP);
			click(from, ContainerInput.PICKUP);
		}

		@Override
		protected boolean moved() {
			return player.inventoryMenu.getCarried().isEmpty() && EquipRules.isOn(name(), before, there(place));
		}

		@Override
		protected ToolResult done() {
			return EquipRules.wears(Carried.place(place), there(place), before == null ? null : before.id());
		}
	}

	private static final class TakingOff extends Change {
		private final boolean offHand;
		private EquipmentSlot place;
		private Piece piece;

		TakingOff(LocalPlayer player, Item item, boolean offHand) {
			super(player, item);
			this.offHand = offHand;
		}

		@Override
		public String doing() {
			return place == EquipmentSlot.OFFHAND ? "taking " + name() + " out of your off hand" : "taking off " + name();
		}

		@Override
		public Phrase title() {
			return (place == EquipmentSlot.OFFHAND ? HudText.TAKING_FROM_OFF_HAND : HudText.TAKING_OFF).of(Names.of(item));
		}

		@Override
		protected ToolResult prepare() {
			// What is worn comes first, for one of which the player has another in the off hand.
			List<EquipmentSlot> places = Stream.concat(EquipmentSlot.VALUES.stream().filter(Equipping::isOnBody), Stream.of(EquipmentSlot.OFFHAND))
				.filter(one -> !player.getItemBySlot(one).isEmpty()).toList();
			ToolResult refused = offHand ? EquipRules.takeBack(name(), there(EquipmentSlot.OFFHAND)) : EquipRules.takeOff(name(), places.stream().map(this::there).toList());
			if (refused != null) return refused;
			place = offHand ? EquipmentSlot.OFFHAND : places.stream().filter(one -> player.getItemBySlot(one).is(item)).findFirst().orElseThrow();
			piece = there(place);
			boolean room = wouldBePutOn() ? player.getInventory().getFreeSlot() >= 0 : Carried.tooMuch(player, Stream.of(player.getItemBySlot(place).copy())) == null;
			return room ? null : ToolResult.error(ErrorCode.NOT_EQUIPPED, "there is no room for " + name() + " in the inventory", Room.MAKE);
		}

		/** Vanilla: a shift-click on armor in the off hand puts it on when nothing is worn there ({@code InventoryMenu.quickMoveStack}). */
		private boolean wouldBePutOn() {
			return place == EquipmentSlot.OFFHAND && isOnBody(player.getEquipmentSlotForItem(player.getItemBySlot(place)));
		}

		@Override
		protected void move() {
			// Vanilla: the key that changes the hands also moves what is in the off hand to a slot under the mouse.
			if (wouldBePutOn()) click(player.getInventory().getFreeSlot(), Inventory.SLOT_OFFHAND, ContainerInput.SWAP);
			else click(slot(place), ContainerInput.QUICK_MOVE);
		}

		@Override
		protected boolean moved() {
			return player.getItemBySlot(place).isEmpty();
		}

		@Override
		protected ToolResult done() {
			return EquipRules.tookOff(piece);
		}
	}
}
