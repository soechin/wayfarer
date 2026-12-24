package wayfarer.client.repairing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringUtil;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.repairing.AnvilOrder;
import wayfarer.core.repairing.AnvilRules;
import wayfarer.core.repairing.Choice;
import wayfarer.core.repairing.Piece;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Repairs, joins and names things at anvils, one {@link Visit} at a time. Client thread only. */
public final class Anvil {
	/** What the AI calls the block, whether it is damaged or not, and the tool. */
	private static final String ANVIL = "anvil";

	private final PlayerControl control;

	public Anvil(PlayerControl control) {
		this.control = control;
	}

	/**
	 * What the AI asks for.
	 *
	 * @param item        id of what to change
	 * @param with        id of what to use up for that, or null
	 * @param most        how many of that at most, or null
	 * @param enchantment one that the enchanted book must have, or null
	 * @param name        the name to give it, or null
	 * @param apply       whether to do it, and not only to look
	 */
	public record Wish(String item, String with, Integer most, String enchantment, String name, boolean apply) {
	}

	/** Checks whether the anvil can be used this way, and starts using it until {@code cancelled} is done. */
	public Started start(BlockPos pos, Wish wish, Future<?> cancelled) {
		// Vanilla: a spectator can open the anvil, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("use an " + ANVIL);
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(wish.item());
		if (item == null) return Started.answered(Carried.noItem(wish.item()));
		Item with = wish.with() == null ? null : Carried.item(wish.with());
		if (with == null && wish.with() != null) return Started.answered(Carried.noItem(wish.with()));
		AnvilOrder order = new AnvilOrder(Carried.id(item), with == null ? null : Carried.id(with),
			with != null && new ItemStack(item).isValidRepairItem(new ItemStack(with)), wish.most(), wish.enchantment(), wish.name());
		ToolResult invalid = AnvilRules.invalid(order, wish.name() == null ? null : StringUtil.filterText(wish.name()), AnvilMenu.MAX_NAME_LENGTH);
		if (invalid != null) return Started.answered(invalid);
		ToolResult impossible = BlockClick.impossible(player, pos, ANVIL, isAnvil(player.level().getBlockState(pos)));
		if (impossible != null) return Started.answered(impossible);
		Visit visit = new Visit(player, pos, order, wish.apply());
		ToolResult refused = visit.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, visit, cancelled);
	}

	/** Also a chipped or damaged one. */
	private static boolean isAnvil(BlockState state) {
		return state.is(BlockTags.ANVIL);
	}

	/** One visit to an anvil. */
	private static final class Visit extends BenchVisit<AnvilMenu> {
		private final BlockPos pos;
		private final AnvilOrder order;
		/** Null before it is open. */
		private AnvilMenu menu;
		/** What the block was before it was used. */
		private BlockState anvil;

		Visit(LocalPlayer player, BlockPos pos, AnvilOrder order, boolean apply) {
			super(player, pos, ANVIL, AnvilScreen.class, apply);
			this.pos = pos;
			this.order = order;
		}

		@Override
		Choice choose(List<Piece> carried) {
			return AnvilRules.choose(order, carried);
		}

		/**
		 * Tells the server the name. Vanilla: the screen does so by itself, with the one that the item has, when that is put in and when the size of
		 * the window changes ({@code AnvilScreen.onNameChanged}, {@code resize}).
		 */
		@Override
		boolean prepare(AnvilMenu open, Piece before) {
			menu = open;
			anvil = block();
			String name = AnvilRules.name(order, before);
			boolean changes = menu.setItemName(name);
			if (changes) player.connection.send(new ServerboundRenameItemPacket(name));
			return changes;
		}

		@Override
		ToolResult useless(Piece before, Piece makes) {
			return AnvilRules.useless(order, before, makes, menu.getCost());
		}

		@Override
		ToolResult unaffordable(Choice choice) {
			return AnvilRules.tooExpensive(choice, menu.getCost(), player.experienceLevel, player.hasInfiniteMaterials());
		}

		@Override
		ToolResult offered(Choice choice, Piece before, Piece makes) {
			return AnvilRules.offered(order, choice, before, makes, menu.getCost(), player.experienceLevel);
		}

		@Override
		ToolResult taken(Choice choice, Piece before, Piece makes) {
			BlockState now = block();
			return AnvilRules.done(order, choice, makes, player.experienceLevel, isAnvil(now) ? BlockSurroundings.id(now) : null,
				isAnvil(now) && !now.is(anvil.getBlock()));
		}

		private BlockState block() {
			return player.level().getBlockState(pos);
		}
	}
}
