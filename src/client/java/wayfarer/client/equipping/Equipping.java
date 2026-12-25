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
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Puts on what the player carries, and takes it off, one {@link Change} at a time. Client thread only. */
public final class Equipping {
	private final PlayerControl control;

	public Equipping(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the item can be put on or taken off, and starts doing it until {@code cancelled} is done.
	 *
	 * @param name id of the item
	 */
	public Started start(String name, boolean takeOff, Future<?> cancelled) {
		// Vanilla: the server ignores the clicks of a spectator into a menu (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("change what you wear");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		if (!takeOff && Carried.placeToWear(player, new ItemStack(item)) == null) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, Carried.id(item) + " cannot be worn",
				"name something to wear, such as armor or a shield; for tools, weapons and blocks no call is needed: "
					+ "break_block, attack and place_block take them in hand by themselves"));
		}
		Change change = takeOff ? new TakingOff(player, item) : new PuttingOn(player, item);
		return control.start(player, change.ready(), cancelled);
	}

	private static Piece piece(LocalPlayer player, ItemStack stack) {
		// Vanilla: ArmorSlot.mayPickup.
		boolean cursed = !player.isCreative() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
		int enchantments = (int) stack.getEnchantments().keySet().stream().filter(enchantment -> !enchantment.is(EnchantmentTags.CURSE)).count();
		return new Piece(Carried.id(stack.getItem()), stack.getCount(), Carried.uses(stack), Carried.precious(stack), enchantments, cursed);
	}

	/** One change of what the player wears. */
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

		/** The number of the slot in {@link Inventory}. */
		static int slot(EquipmentSlot place) {
			return place == EquipmentSlot.OFFHAND ? Inventory.SLOT_OFFHAND : place.getIndex(Inventory.INVENTORY_SIZE);
		}
	}

	private static final class PuttingOn extends Change {
		private final EquipmentSlot place;
		/** Where it lies in the inventory. */
		private int from;
		private Piece piece;
		/** What the player wore before in its place, or null. */
		private Piece before;

		PuttingOn(LocalPlayer player, Item item) {
			super(player, item);
			this.place = Carried.placeToWear(player, new ItemStack(item));
		}

		@Override
		public String doing() {
			return "putting on " + name();
		}

		@Override
		public Phrase title() {
			return HudText.PUTTING_ON.of(Names.of(item));
		}

		@Override
		protected ToolResult prepare() {
			Inventory inventory = player.getInventory();
			List<Integer> slots = IntStream.range(0, Inventory.INVENTORY_SIZE)
				.filter(slot -> Carried.placeToWear(player, inventory.getItem(slot)) != null).boxed().toList();
			List<Piece> pieces = slots.stream().map(slot -> piece(player, inventory.getItem(slot))).toList();
			before = worn();
			EquipRules.Choice choice = EquipRules.putOn(name(), pieces, before);
			if (choice.answer() != null) return choice.answer();
			from = slots.get(choice.piece());
			piece = pieces.get(choice.piece());
			return null;
		}

		private Piece worn() {
			ItemStack worn = player.getItemBySlot(place);
			return worn.isEmpty() ? null : piece(player, worn);
		}

		/** Picks it up, puts it on, and puts down there what the mouse holds then: what was worn before, or the rest of a stack. */
		@Override
		protected void move() {
			click(from, ContainerInput.PICKUP);
			click(slot(place), ContainerInput.PICKUP);
			click(from, ContainerInput.PICKUP);
		}

		@Override
		protected boolean moved() {
			return player.inventoryMenu.getCarried().isEmpty() && EquipRules.isOn(name(), before, worn());
		}

		@Override
		protected ToolResult done() {
			return EquipRules.wears(piece, before == null ? null : before.id());
		}
	}

	private static final class TakingOff extends Change {
		private EquipmentSlot place;
		private Integer uses;

		TakingOff(LocalPlayer player, Item item) {
			super(player, item);
		}

		@Override
		public String doing() {
			return "taking off " + name();
		}

		@Override
		public Phrase title() {
			return HudText.TAKING_OFF.of(Names.of(item));
		}

		@Override
		protected ToolResult prepare() {
			List<EquipmentSlot> places = EquipmentSlot.VALUES.stream().filter(one -> !Carried.worn(player, one).isEmpty()).toList();
			ToolResult refused = EquipRules.takeOff(name(), places.stream().map(one -> piece(player, player.getItemBySlot(one))).toList());
			if (refused != null) return refused;
			place = places.stream().filter(one -> player.getItemBySlot(one).is(item)).findFirst().orElseThrow();
			ItemStack worn = player.getItemBySlot(place);
			uses = Carried.uses(worn);
			return Carried.tooMuch(player, Stream.of(worn.copy())) == null ? null : ToolResult.error(ErrorCode.NOT_EQUIPPED,
				"there is no room for " + name() + " in the inventory", Room.MAKE);
		}

		@Override
		protected void move() {
			click(slot(place), ContainerInput.QUICK_MOVE);
		}

		@Override
		protected boolean moved() {
			return player.getItemBySlot(place).isEmpty();
		}

		@Override
		protected ToolResult done() {
			return ToolResult.ok(Kv.of("OK").put("took_off", name()).put("uses", uses));
		}
	}
}
