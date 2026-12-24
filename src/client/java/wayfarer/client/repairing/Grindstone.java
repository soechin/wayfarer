package wayfarer.client.repairing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.Carried;
import wayfarer.core.repairing.Choice;
import wayfarer.core.repairing.GrindstoneRules;
import wayfarer.core.repairing.Piece;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Takes off enchantments and joins worn things at grindstones, one {@link Visit} at a time. Client thread only. */
public final class Grindstone {
	/** What the AI calls the block and the tool. */
	private static final String GRINDSTONE = "grindstone";

	private final PlayerControl control;

	public Grindstone(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the grindstone can be used this way, and starts using it until {@code cancelled} is done.
	 *
	 * @param join  whether to make one out of two, and not to take the enchantments off one
	 * @param apply whether to do it, and not only to look
	 */
	public Started start(BlockPos pos, String name, boolean join, boolean apply, Future<?> cancelled) {
		// Vanilla: a spectator can open the grindstone, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick).
		ToolResult unavailable = control.unavailableToSpectators("use a " + GRINDSTONE);
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(name);
		if (item == null) return Started.answered(Carried.noItem(name));
		ToolResult impossible = BlockClick.impossible(player, pos, GRINDSTONE, player.level().getBlockState(pos).is(Blocks.GRINDSTONE));
		if (impossible != null) return Started.answered(impossible);
		Visit visit = new Visit(player, pos, Carried.id(item), join, apply);
		ToolResult refused = visit.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, visit, cancelled);
	}

	/** One visit to a grindstone. */
	private static final class Visit extends BenchVisit<GrindstoneMenu> {
		private final String item;
		private final boolean join;

		Visit(LocalPlayer player, BlockPos pos, String item, boolean join, boolean apply) {
			super(player, pos, GRINDSTONE, GrindstoneScreen.class, apply);
			this.item = item;
			this.join = join;
		}

		@Override
		Choice choose(List<Piece> carried) {
			return GrindstoneRules.choose(item, join, carried);
		}

		@Override
		ToolResult useless(Piece before, Piece makes) {
			return GrindstoneRules.useless(join, before, makes);
		}

		@Override
		ToolResult offered(Choice choice, Piece before, Piece makes) {
			return GrindstoneRules.offered(join, choice, before, makes);
		}

		@Override
		ToolResult taken(Choice choice, Piece before, Piece makes) {
			return GrindstoneRules.done(join, choice, before, makes);
		}
	}
}
