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
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Looks at what enchanting tables offer, one {@link Visit} at a time. Client thread only. */
public final class Enchanting {
	/** What the AI calls the block: its id. */
	private static final String TABLE = "enchanting_table";

	private final PlayerControl control;

	public Enchanting(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the table can be used this way, and starts using it until {@code cancelled} is done.
	 *
	 * @param name id of the item
	 */
	public Started start(BlockPos pos, String name, Future<?> cancelled) {
		// Vanilla: a spectator can open the table, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("use an " + TABLE);
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		ToolResult impossible = BlockClick.impossible(player, pos, TABLE, player.level().getBlockState(pos).is(Blocks.ENCHANTING_TABLE));
		if (impossible != null) return Started.answered(impossible);
		Visit visit = new Visit(player, pos, Carried.id(item));
		ToolResult refused = visit.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, visit, cancelled);
	}

	/** One visit to an enchanting table. */
	private static final class Visit extends StationVisit<EnchantmentMenu> {
		private final BlockPos pos;
		/** The id of the item. */
		private final String item;
		private final EnchantProgress progress = new EnchantProgress();
		/** Null before it is open. */
		private OpenTable table;
		/** The reply, or null before there is one. */
		private ToolResult reply;

		Visit(LocalPlayer player, BlockPos pos, String item) {
			super(player, pos, TABLE, EnchantmentScreen.class, ErrorCode.NOT_ENCHANTED);
			this.pos = pos;
			this.item = item;
		}

		@Override
		protected ToolResult refusal() {
			return EnchantRules.choose(item, player.getInventory().getNonEquipmentItems().stream().map(OpenTable::piece).toList()).answer();
		}

		@Override
		protected ToolResult move(EnchantmentMenu menu) {
			table = new OpenTable(player, menu);
			return table.putIn(item);
		}

		@Override
		protected boolean worked() {
			return reply != null;
		}

		@Override
		protected void goOn() {
			reply = switch (progress.tick(!table.item().isEmpty(), table.offers())) {
				case WAITING -> null;
				case OFFERED -> {
					ToolResult offered = EnchantRules.offered(item, shelves(), table.offers(), OpenTable.purse(player));
					table.takeOut();
					yield offered;
				}
				case TAKEN_BACK -> notEnchanted("the server put the " + item + " back; it may not allow using this " + TABLE);
				case UNANSWERED -> notEnchanted("the server did not tell what the " + TABLE + " offers; it may not allow using it");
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
		protected ToolResult done() {
			return reply;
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
