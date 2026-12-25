package wayfarer.client.cutting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.block.Blocks;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.StationVisit;
import wayfarer.client.world.Carried;
import wayfarer.core.control.Answer;
import wayfarer.core.cutting.CutOrder;
import wayfarer.core.cutting.CutOrder.Cut;
import wayfarer.core.cutting.CutRules;
import wayfarer.core.items.Stack;
import wayfarer.core.items.Stack.Part;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.concurrent.Future;

/** Cuts blocks at stonecutters, one {@link Visit} at a time, and tells what can be made of them. Client thread only. */
public final class Stonecutter {
	/** What the AI calls the block: its id. */
	private static final String CUTTER = "stonecutter";

	private final PlayerControl control;

	public Stonecutter(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the stonecutter can be used this way, and starts using it until {@code cancelled} is done.
	 *
	 * @param block  id of what to cut
	 * @param result id of what to make of it, or null to only hear what can be made, which does not open the stonecutter
	 * @param count  how many blocks to cut
	 */
	public Started start(BlockPos pos, String block, String result, int count, Future<?> cancelled) {
		// Vanilla: a spectator can open it, but the server ignores their clicks (ServerGamePacketListenerImpl.handleContainerClick,
		// handleContainerButtonClick).
		ToolResult unavailable = control.unavailableToSpectators("use a " + CUTTER);
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Item item = Carried.item(block);
		if (item == null) return Started.answered(Carried.noItem(block));
		Item wanted = result == null ? null : Carried.item(result);
		if (result != null && wanted == null) return Started.answered(Carried.noItem(result));
		ToolResult impossible = BlockClick.impossible(player, pos, CUTTER, player.level().getBlockState(pos).is(Blocks.STONECUTTER));
		if (impossible != null) return Started.answered(impossible);
		String id = Carried.id(item);
		List<ItemStack> options = options(player, item);
		List<Cut> cuts = options.stream().map(stack -> new Cut(Carried.id(stack.getItem()), stack.getCount())).toList();
		ToolResult unfit = CutRules.unfit(id, wanted == null ? null : Carried.id(wanted), cuts);
		if (unfit != null) return Started.answered(unfit);
		if (wanted == null) return Started.answered(CutRules.listed(id, Stack.count(stacks(inventory(player)), id), cuts));
		int index = options.stream().map(ItemStack::getItem).toList().indexOf(wanted);
		Visit visit = new Visit(player, pos, new CutOrder(id, count, cuts.get(index)), options.get(index), index);
		ToolResult refused = visit.refusal();
		return refused != null ? Started.answered(refused) : control.start(player, visit, cancelled);
	}

	/** What vanilla lists for this block on the screen, in that order ({@code StonecutterMenu.setupRecipeList}, {@code StonecutterScreen}). */
	private static List<ItemStack> options(LocalPlayer player, Item block) {
		ContextMap context = SlotDisplayContext.fromLevel(player.level());
		return player.level().recipeAccess().stonecutterRecipes().selectByInput(new ItemStack(block)).entries().stream()
			.map(entry -> entry.recipe().optionDisplay().resolveForFirstStack(context)).toList();
	}

	private static List<ItemStack> inventory(LocalPlayer player) {
		return player.getInventory().getNonEquipmentItems();
	}

	/** What the rules have to know of them. What may not be cut is as good as an empty slot. */
	private static List<Stack> stacks(List<ItemStack> carried) {
		return carried.stream().map(stack -> Carried.stack(Carried.asMade(stack) ? stack : ItemStack.EMPTY)).toList();
	}

	/** One visit to a stonecutter. */
	private static final class Visit extends StationVisit<StonecutterMenu> {
		private final CutOrder order;
		/** What comes out of one block. */
		private final ItemStack makes;
		/** Its number in vanilla's list. */
		private final int index;
		private Answer answer = new Answer();
		/** Null before it is open. */
		private OpenCutter cutter;
		/** How many such blocks the player carried before, also those that may not be cut. */
		private int before;
		/** How many of the result they carried, as far as the client knows, before the server cut the first block. */
		private int had;
		/** Whether the server was asked to cut them. */
		private boolean asked;
		/** How many it has cut, or null before it has told. */
		private Integer cut;
		/** How many of what came out fell on the ground. */
		private int fallen;
		/** Why it did not work out, or null. */
		private ToolResult reply;

		Visit(LocalPlayer player, BlockPos pos, CutOrder order, ItemStack makes, int index) {
			super(player, pos, CUTTER, StonecutterScreen.class, ErrorCode.NOT_CUT);
			this.order = order;
			this.makes = makes;
			this.index = index;
		}

		@Override
		protected ToolResult refusal() {
			return refusal(inventory(player));
		}

		private ToolResult refusal(List<ItemStack> carried) {
			ToolResult tooLittle = CutRules.tooLittle(order, Stack.count(stacks(carried), order.block()));
			return tooLittle != null ? tooLittle : CutRules.noRoom(order, fits(carried, parts(carried)));
		}

		/** Out of which stacks the blocks come. */
		private List<Part> parts(List<ItemStack> carried) {
			return Stack.take(stacks(carried), order.block(), order.count(), Stack.LEAST_MISSED_FIRST);
		}

		/** For how many of what comes out there is room once the blocks are out of these stacks. Vanilla puts it there one block after the other. */
		private int fits(List<ItemStack> carried, List<Part> parts) {
			SimpleContainer left = new SimpleContainer(carried.stream().map(ItemStack::copy).toArray(ItemStack[]::new));
			parts.forEach(part -> left.removeItem(part.stack(), part.count()));
			int fits = 0;
			for (int i = 0; i < order.count(); i++) fits += makes.getCount() - left.addItem(makes.copy()).getCount();
			return fits;
		}

		@Override
		protected ToolResult move(StonecutterMenu menu) {
			cutter = new OpenCutter(player, menu);
			List<ItemStack> carried = cutter.carried();
			ToolResult refused = refusal(carried);
			if (refused != null) return refused;
			before = Carried.count(player, Carried.item(order.block()));
			cutter.putIn(parts(carried), index);
			return null;
		}

		@Override
		protected boolean worked() {
			return cut != null || reply != null;
		}

		@Override
		protected void goOn() {
			// The player can pick up more of it until the server cuts.
			if (cutter.blocks() == order.count()) had = made();
			switch (answer.tick(asked ? !cutter.isFilled() : cutter.isReady(order.count(), makes))) {
				case WAITING -> {
				}
				case TOLD -> {
					if (asked) finish();
					else take();
				}
				case SILENT -> {
					String known = unconfirmed();
					reply = ToolResult.error(ErrorCode.NOT_CUT, "the server " + (cutter.isFilled() ? "did not answer" : "put the items back")
						+ "; it may not allow using this " + CUTTER + (known == null ? "" : "; " + known));
				}
			}
		}

		private void take() {
			reply = CutRules.noRoom(order, fits(inventory(player), List.of()));
			if (reply == null) {
				cutter.take();
				asked = true;
				answer = new Answer();
			} else {
				cutter.giveBack();
			}
		}

		private void finish() {
			cut = order.count() - cutter.uncut();
			fallen = CutRules.fallen(order, cut, made() - had);
			if (cut == order.count()) {
				reply = CutRules.fell(order, fallen);
			} else {
				reply = CutRules.partly(order, cut);
				cutter.giveBack();
			}
		}

		/** How many of the result the player carries. */
		private int made() {
			return Carried.count(player, makes.getItem());
		}

		/** Derived: the server is asked to choose what comes out, and to cut. */
		@Override
		protected int goOnTicks() {
			return 2 * Answer.MAX_TICKS;
		}

		@Override
		protected boolean mayClose() {
			return asked && !cutter.isFilled() && cutter.uncut() == 0;
		}

		/** Vanilla: what is still in it comes back when it closes ({@code StonecutterMenu.removed}). */
		@Override
		protected boolean kept() {
			return true;
		}

		@Override
		protected String unconfirmed() {
			return cut != null ? CutRules.confirmed(order, cut, fallen) : asked ? CutRules.unconfirmed(order, before) : null;
		}

		@Override
		protected ToolResult done() {
			if (cutter.isStuck()) return falls();
			return reply != null ? reply : CutRules.done(order, made(), Stack.count(stacks(inventory(player)), order.block()));
		}
	}
}
