package wayfarer.client.enchanting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.Carried;
import wayfarer.core.enchanting.EnchantProgress;
import wayfarer.core.enchanting.EnchantRules;
import wayfarer.core.enchanting.EnchantRules.Purse;
import wayfarer.core.enchanting.Offer;
import wayfarer.core.items.Room;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Looks at what enchanting tables offer and enchants items, one {@link Visit} at a time. Client thread only. */
public final class Enchanting {
	/** What the AI calls the block: its id. */
	private static final String TABLE = "enchanting_table";

	/** Vanilla: how many offers a table has (the length of {@code EnchantmentMenu.costs}). */
	public static final int OPTIONS = 3;

	private final PlayerControl control;

	public Enchanting(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the table can be used this way, and starts using it until {@code cancelled} is done.
	 *
	 * @param name   id of the item
	 * @param option the offer to take, 1 to {@link #OPTIONS}, or null to only look at them
	 */
	public Started start(BlockPos pos, String name, Integer option, Future<?> cancelled) {
		// Vanilla: a spectator can open the table, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick,
		// handleContainerButtonClick).
		ToolResult unavailable = control.unavailableToSpectators("use an " + TABLE);
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		ToolResult impossible = BlockClick.impossible(player, pos, TABLE, player.level().getBlockState(pos).is(Blocks.ENCHANTING_TABLE));
		if (impossible != null) return Started.answered(impossible);
		Visit visit = new Visit(player, pos, Carried.id(item), option);
		ToolResult refused = visit.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, visit, cancelled);
	}

	/** One visit to an enchanting table. */
	private static final class Visit extends StationVisit<EnchantmentMenu> {
		private final BlockPos pos;
		/** The id of the item. */
		private final String item;
		/** The offer to take, or null. */
		private final Integer option;
		private final EnchantProgress progress = new EnchantProgress();
		/** Null before it is open. */
		private OpenTable table;
		/** What the player had just before they took the offer, or null before that. */
		private Purse before;
		/** The enchantments that the item got, and what it is since then; null before that. */
		private List<String> enchantments;
		private String enchanted;
		/** Why it did not work out or what the table offers, or null. */
		private ToolResult reply;

		Visit(LocalPlayer player, BlockPos pos, String item, Integer option) {
			super(player, pos, TABLE, EnchantmentScreen.class, ErrorCode.NOT_ENCHANTED);
			this.pos = pos;
			this.item = item;
			this.option = option;
		}

		@Override
		protected ToolResult refusal() {
			return OpenTable.choose(player, item, option, player.getInventory().getNonEquipmentItems()).answer();
		}

		@Override
		protected ToolResult move(EnchantmentMenu menu) {
			table = new OpenTable(player, menu);
			return table.putIn(item, option);
		}

		@Override
		protected boolean worked() {
			return reply != null || enchantments != null;
		}

		@Override
		protected void goOn() {
			reply = switch (progress.tick(!table.item().isEmpty(), table.offers(), !table.enchantments().isEmpty())) {
				case WAITING -> null;
				case OFFERED -> {
					List<Offer> offers = table.offers();
					Purse purse = OpenTable.purse(player);
					ToolResult answer = option == null ? EnchantRules.offered(item, shelves(), offers, purse) : EnchantRules.refusal(item, option, offers, purse);
					if (answer == null) {
						table.take(option);
						before = purse;
					} else {
						table.takeOut();
					}
					yield answer;
				}
				case ENCHANTED -> {
					enchantments = table.enchantments();
					enchanted = Carried.id(table.item().getItem());
					table.takeOut();
					yield null;
				}
				case TAKEN_BACK -> notEnchanted("the server put the " + item + " back; it may not allow using this " + TABLE);
				case UNANSWERED -> notEnchanted("the server did not tell what the " + TABLE + " offers; it may not allow using it");
				case UNCONFIRMED -> notEnchanted("the server did not answer, and may not allow enchanting; " + unconfirmed());
			};
		}

		@Override
		protected int goOnTicks() {
			return EnchantProgress.MAX_TICKS;
		}

		/** Vanilla: what is still in the table comes back when it closes ({@code EnchantmentMenu.removed}). */
		@Override
		protected boolean kept() {
			return true;
		}

		@Override
		protected String unconfirmed() {
			return enchantments != null ? EnchantRules.confirmed(item, enchantments) : before != null ? EnchantRules.unconfirmed(item, option, before) : null;
		}

		@Override
		protected ToolResult done() {
			if (table.isStuck()) {
				String known = unconfirmed();
				return ToolResult.error(ErrorCode.NOT_ENCHANTED, "you picked up something, and there is no room for the " + item
					+ " any more, so it falls on the ground" + (known == null ? "" : "; " + known), Room.PICK_UP);
			}
			return enchantments == null ? reply : EnchantRules.enchanted(enchanted, enchantments, OpenTable.purse(player));
		}

		/** How many bookshelves vanilla counts for the table. */
		private int shelves() {
			return (int) EnchantingTableBlock.BOOKSHELF_OFFSETS.stream().filter(offset -> EnchantingTableBlock.isValidBookShelf(player.level(), pos, offset))
				.count();
		}

		private static ToolResult notEnchanted(String reason) {
			return ToolResult.error(ErrorCode.NOT_ENCHANTED, reason);
		}
	}
}
