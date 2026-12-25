package wayfarer.client.storing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Containers;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.storing.ChestRules;
import wayfarer.core.storing.ChestRules.Way;

import java.util.List;
import java.util.concurrent.Future;

/** Looks into chests, puts items in and takes them out, one {@link Visit} at a time. Client thread only. */
public final class Storing {
	private final PlayerControl control;

	public Storing(PlayerControl control) {
		this.control = control;
	}

	/** Checks whether the chest can be used this way, and starts using it until {@code cancelled} is done. */
	public Started start(BlockPos pos, Order order, Future<?> cancelled) {
		// Vanilla: a spectator can look into a chest, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("use a chest");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		for (String item : order.items()) {
			if (Carried.item(item) == null) return Started.answered(Carried.noItem(item));
		}
		List<String> items = order.items().stream().map(item -> Carried.id(Carried.item(item))).distinct().toList();
		BlockState state = player.level().getBlockState(pos);
		ToolResult impossible = BlockClick.impossible(player, pos, "chest", Containers.is(state));
		if (impossible != null) return Started.answered(impossible);
		Visit visit = new Visit(player, pos, state, new Order(order.way(), items, order.count()));
		ToolResult refused = visit.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, visit, cancelled);
	}

	/** One visit to a chest. */
	private static final class Visit extends StationVisit<AbstractContainerMenu> {
		private final BlockPos pos;
		private final String name;
		private final Order order;
		/** Null before it is open. */
		private OpenChest chest;

		Visit(LocalPlayer player, BlockPos pos, BlockState state, Order order) {
			super(player, pos, BlockSurroundings.id(state), screen(state), ErrorCode.NOT_MOVED);
			this.pos = pos;
			this.name = BlockSurroundings.name(player.level(), pos);
			this.order = order;
		}

		private static Class<? extends AbstractContainerScreen<? extends AbstractContainerMenu>> screen(BlockState state) {
			return state.is(BlockTags.SHULKER_BOXES) ? ShulkerBoxScreen.class : ContainerScreen.class;
		}

		@Override
		protected ToolResult refusal() {
			ToolResult tooLittle = order.way() != Way.PUT ? null : ChestRules.choose(Way.PUT, name, order.items(), order.count(),
				player.getInventory().getNonEquipmentItems().stream().map(Carried::stack).toList()).answer();
			return tooLittle != null ? tooLittle : Chests.refusal(player, pos);
		}

		@Override
		protected ToolResult move(AbstractContainerMenu menu) {
			chest = new OpenChest(player, menu);
			return order.way() == null ? null : chest.move(name, order);
		}

		@Override
		protected boolean kept() {
			return chest.kept();
		}

		@Override
		protected String putBack() {
			return ChestRules.putBack(order.way(), chest.outcomes());
		}

		@Override
		protected String unconfirmed() {
			return chest.unconfirmed(order.way());
		}

		@Override
		protected ToolResult done() {
			if (order.way() != null) return ChestRules.moved(order.way(), chest.free(), Carried.free(player), chest.moved(order.way()));
			BlockPos other = Chests.otherHalf(player.level(), pos);
			return ChestRules.looked(other == null ? null : BlockSurroundings.text(other), chest.free(), Carried.free(player), chest.items());
		}
	}
}
