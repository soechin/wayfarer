package wayfarer.client.equipping;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.Carried;
import wayfarer.core.equipping.EquipProgress;
import wayfarer.core.equipping.EquipRules;
import wayfarer.core.equipping.EquipRules.Piece;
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
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		// Vanilla: the server ignores clicks into a menu then (ServerGamePacketListenerImpl.handleContainerClick).
		if (player.isSpectator()) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you cannot change what you wear in spectator mode",
				"ask the player, then try again"));
		}
		Item item = Carried.item(name);
		if (item == null) return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, "there is no item " + name));
		if (!takeOff && place(player, new ItemStack(item)) == null) {
			return Started.answered(ToolResult.error(ErrorCode.INVALID_ARGUMENT, Carried.id(item) + " cannot be worn",
				"name armor or something else to wear; break_block and place_block take things in hand by themselves"));
		}
		Change change = takeOff ? new TakingOff(player, item) : new PuttingOn(player, item);
		ToolResult answer = change.prepare();
		return answer != null ? Started.answered(answer) : control.start(player, change, cancelled);
	}

	/** Where on the body the player can wear it, or null. What belongs into the off hand, such as a shield, is not worn. */
	private static EquipmentSlot place(LocalPlayer player, ItemStack stack) {
		EquipmentSlot place = player.getEquipmentSlotForItem(stack);
		return isOnBody(place) && player.isEquippableInSlot(stack, place) ? place : null;
	}

	private static boolean isOnBody(EquipmentSlot place) {
		return place.getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
	}

	private static Piece piece(LocalPlayer player, ItemStack stack) {
		// Vanilla: ArmorSlot.mayPickup.
		boolean cursed = !player.isCreative() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
		int enchantments = (int) stack.getEnchantments().keySet().stream().filter(enchantment -> !enchantment.is(EnchantmentTags.CURSE)).count();
		return new Piece(Carried.id(stack.getItem()), stack.getCount(), Carried.uses(stack), Carried.precious(stack), enchantments, cursed);
	}

	/** One change of what the player wears, with clicks into their inventory, which does not open. The player stands still. */
	private abstract static class Change implements Action {
		final LocalPlayer player;
		final Item item;
		private final EquipProgress progress = new EquipProgress();
		private final ClientInput input = new ClientInput();

		Change(LocalPlayer player, Item item) {
			this.player = player;
			this.item = item;
		}

		/** Finds what to move, with what the player carries and wears now; answers the reply when there is nothing to move, or null. */
		abstract ToolResult prepare();

		/** Asks the server to move it, all in this tick, so that as little as possible comes in between. */
		abstract void move();

		/** Whether the server has moved it. */
		abstract boolean moved();

		abstract ToolResult done();

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return EquipProgress.MAX_TICKS;
		}

		@Override
		public ToolResult tick() {
			return switch (progress.tick(Minecraft.getInstance().gui.screen() != null, moved())) {
				case WAITING -> null;
				case MOVING -> {
					// The player can have moved items since the call began, while they had a screen open.
					ToolResult answer = prepare();
					if (answer == null) move();
					yield answer;
				}
				case DONE -> done();
				case BLOCKED -> ToolResult.error(ErrorCode.NOT_EQUIPPED, "the player has a screen open");
				case UNCONFIRMED -> ToolResult.error(ErrorCode.NOT_EQUIPPED, "the server did not confirm " + doing() + "; it may not allow it");
			};
		}

		/** Cost: once the server has been asked, it goes on with it. */
		@Override
		public ToolResult interrupted(Interruption why) {
			return why.reply(doing(), ErrorCode.NOT_EQUIPPED);
		}

		String name() {
			return Carried.id(item);
		}

		/**
		 * Clicks on a slot of the inventory without moving anything here yet, unlike vanilla. So what the client sees afterwards is what
		 * the server has done. Cost: it takes a round trip until the player sees it.
		 *
		 * <p>Vanilla ({@code ServerGamePacketListenerImpl.handleContainerClick}): the server tells what the first click has changed, as the
		 * packet does not say that the client knows. That makes the state id of the clicks after it in the same tick an old one, and to
		 * those the server answers with everything, also with what the mouse holds.
		 *
		 * @param slot its number in {@link Inventory}
		 */
		void click(int slot, ContainerInput kind) {
			InventoryMenu menu = player.inventoryMenu;
			int index = menu.findSlot(player.getInventory(), slot).orElseThrow();
			player.connection.send(new ServerboundContainerClickPacket(menu.containerId, menu.getStateId(), (short) index,
				(byte) AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, kind, Int2ObjectMaps.emptyMap(),
				HashedStack.create(menu.getCarried(), player.connection.decoratedHashOpsGenenerator())));
		}

		/** The number of the armor slot in {@link Inventory}. */
		static int slot(EquipmentSlot place) {
			return place.getIndex(Inventory.INVENTORY_SIZE);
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
			this.place = place(player, new ItemStack(item));
		}

		@Override
		public String doing() {
			return "putting on " + name();
		}

		@Override
		ToolResult prepare() {
			Inventory inventory = player.getInventory();
			List<Integer> slots = IntStream.range(0, Inventory.INVENTORY_SIZE).filter(slot -> place(player, inventory.getItem(slot)) != null).boxed().toList();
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
		void move() {
			click(from, ContainerInput.PICKUP);
			click(slot(place), ContainerInput.PICKUP);
			click(from, ContainerInput.PICKUP);
		}

		@Override
		boolean moved() {
			return player.inventoryMenu.getCarried().isEmpty() && EquipRules.isOn(name(), before, worn());
		}

		@Override
		ToolResult done() {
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
		ToolResult prepare() {
			List<EquipmentSlot> places = EquipmentSlot.VALUES.stream().filter(one -> isOnBody(one) && !player.getItemBySlot(one).isEmpty()).toList();
			ToolResult refused = EquipRules.takeOff(name(), places.stream().map(one -> piece(player, player.getItemBySlot(one))).toList());
			if (refused != null) return refused;
			place = places.stream().filter(one -> player.getItemBySlot(one).is(item)).findFirst().orElseThrow();
			ItemStack worn = player.getItemBySlot(place);
			uses = Carried.uses(worn);
			return Carried.tooMuch(player, Stream.of(worn.copy())) == null ? null : ToolResult.error(ErrorCode.NOT_EQUIPPED,
				"there is no room for " + name() + " in the inventory", "place or use up something you carry first");
		}

		@Override
		void move() {
			click(slot(place), ContainerInput.QUICK_MOVE);
		}

		@Override
		boolean moved() {
			return player.getItemBySlot(place).isEmpty();
		}

		@Override
		ToolResult done() {
			return ToolResult.ok(Kv.of("OK").put("took_off", name()).put("uses", uses));
		}
	}
}
