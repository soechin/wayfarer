package wayfarer.client.repairing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.Carried;
import wayfarer.core.repairing.Choice;
import wayfarer.core.repairing.Piece;
import wayfarer.core.repairing.SmithOrder;
import wayfarer.core.repairing.SmithRules;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Upgrades gear to netherite and puts trims on armor at smithing tables, one {@link Visit} at a time. Client thread only. */
public final class SmithingTable {
	/** What the AI calls the block. */
	private static final String TABLE = "smithing_table";
	private static final String TOOL = "smith";

	private final PlayerControl control;

	public SmithingTable(PlayerControl control) {
		this.control = control;
	}

	/**
	 * What the AI asks for.
	 *
	 * @param item     id of what to change
	 * @param template id of the smithing template to use up for that
	 * @param material id of what else to use up
	 * @param apply    whether to do it, and not only to look
	 */
	public record Wish(String item, String template, String material, boolean apply) {
	}

	/** Checks whether the smithing table can be used this way, and starts using it until {@code cancelled} is done. */
	public Started start(BlockPos pos, Wish wish, Future<?> cancelled) {
		// Vanilla: a spectator can open the table, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("use a " + TABLE);
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		for (String id : List.of(wish.item(), wish.template(), wish.material())) {
			if (Carried.item(id) == null) return Started.answered(Carried.noItem(id));
		}
		ToolResult impossible = BlockClick.impossible(player, pos, TABLE, player.level().getBlockState(pos).is(Blocks.SMITHING_TABLE));
		if (impossible != null) return Started.answered(impossible);
		Item item = Carried.item(wish.item());
		Item template = Carried.item(wish.template());
		Item material = Carried.item(wish.material());
		Holder<TrimMaterial> color = new ItemStack(material).get(DataComponents.PROVIDES_TRIM_MATERIAL);
		SmithOrder order = new SmithOrder(Carried.id(item), Carried.id(template), Carried.id(material), color == null ? null : Bench.name(color));
		ToolResult unfit = SmithRules.unfit(order, takes(player, RecipePropertySet.SMITHING_BASE, item),
			takes(player, RecipePropertySet.SMITHING_TEMPLATE, template), takes(player, RecipePropertySet.SMITHING_ADDITION, material));
		if (unfit != null) return Started.answered(unfit);
		Visit visit = new Visit(player, pos, order, wish.apply());
		ToolResult refused = visit.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, visit, cancelled);
	}

	/** Whether vanilla lets the player put it there ({@code SmithingMenu.createInputSlotDefinitions}). */
	private static boolean takes(LocalPlayer player, ResourceKey<RecipePropertySet> place, Item item) {
		return player.level().recipeAccess().propertySet(place).test(new ItemStack(item));
	}

	/** One visit to a smithing table. */
	private static final class Visit extends BenchVisit<SmithingMenu> {
		private final SmithOrder order;

		Visit(LocalPlayer player, BlockPos pos, SmithOrder order, boolean apply) {
			super(player, pos, TABLE, SmithingScreen.class, apply);
			this.order = order;
		}

		@Override
		String tool() {
			return TOOL;
		}

		@Override
		Bench bench(SmithingMenu menu) {
			return new Bench(player, menu, SmithingMenu.RESULT_SLOT, SmithingMenu.BASE_SLOT, SmithingMenu.ADDITIONAL_SLOT, SmithingMenu.TEMPLATE_SLOT);
		}

		@Override
		Choice choose(List<Piece> carried) {
			return SmithRules.choose(order, carried);
		}

		@Override
		ToolResult useless(Piece before, Piece makes) {
			return SmithRules.useless(order, before, makes);
		}

		@Override
		ToolResult offered(Choice choice, Piece before, Piece makes) {
			return SmithRules.offered(order, choice, before, makes);
		}

		@Override
		ToolResult taken(Choice choice, Piece before, Piece makes) {
			return SmithRules.done(order, makes);
		}
	}
}
