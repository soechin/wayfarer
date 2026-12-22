package wayfarer.client.breaking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;
import wayfarer.core.breaking.BreakProgress;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.ToolChoice;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.ArrayList;
import java.util.List;

/** Breaks blocks the player can see and reach, one {@link Break} at a time. Client thread only. */
public final class Breaking {
	private final PlayerControl control;

	public Breaking(PlayerControl control) {
		this.control = control;
	}

	/** Checks whether the block may and can be broken, and starts breaking it. */
	public Started start(BlockPos pos) {
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (mc.gameMode.getPlayerMode().isBlockPlacingRestricted()) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you cannot break blocks in "
				+ mc.gameMode.getPlayerMode().getName() + " mode", "ask the player, then try again"));
		}
		ToolResult refused = refusal(player, pos);
		if (refused != null) return Started.answered(refused);
		BlockState state = mc.level.getBlockState(pos);
		List<ToolChoice.Slot> hotbar = hotbar(player, state, pos);
		int estimate = BreakProgress.ticks(hotbar.get(ToolChoice.best(hotbar, player.getInventory().getSelectedSlot())).progress());
		if (BreakProgress.tooSlow(estimate)) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "it would take longer than " + BreakProgress.MAX_SECONDS
				+ " seconds with the best tool in your hotbar", "get a better tool, and stand on the ground with your head out of water"));
		}
		return control.start(player, new Break(player, pos, state, new BreakProgress(estimate), new ClientInput()));
	}

	/** Breaking one block. The player stands still: the input presses nothing. */
	private record Break(LocalPlayer player, BlockPos pos, BlockState state, BreakProgress progress, ClientInput input) implements Action {
		@Override
		public String doing() {
			return "breaking " + name();
		}

		@Override
		public int maxTicks() {
			return progress.maxTicks();
		}

		@Override
		public ToolResult tick() {
			Minecraft mc = Minecraft.getInstance();
			BlockState now = player.level().getBlockState(pos);
			boolean gone = !now.is(state.getBlock());
			if (progress.hitting()) {
				if (gone && !now.isAir()) return notBroken("the block turned into " + BlockSurroundings.id(now));
				ToolResult refused = gone ? null : refusal(player, pos);
				if (refused != null) return refused;
			}
			AttackKey key = (AttackKey) mc;
			BlockChanges changes = (BlockChanges) player.level();
			return switch (progress.tick(key.wayfarer$attacked(), gone, changes.wayfarer$lastSent(), changes.wayfarer$acknowledged())) {
				case HITTING -> {
					Inventory inventory = player.getInventory();
					inventory.setSelectedSlot(ToolChoice.best(hotbar(player, state, pos), inventory.getSelectedSlot()));
					player.lookAt(EntityAnchorArgument.Anchor.EYES, Sight.of(player, pos).aim());
					key.wayfarer$attack(pos);
					yield null;
				}
				case CONFIRMING -> null;
				case BROKEN -> ToolResult.ok(Kv.of("OK").put("broke", BlockSurroundings.id(state)).put("pos", text(pos)));
				case BLOCKED -> notBroken(mc.gui.screen() == null ? "something is in front of " + name() + ", such as a mob"
					: "the player has a screen open");
				case TOO_LONG -> notBroken(name() + " was not broken after " + BreakProgress.MAX_SECONDS + " seconds");
				case PUT_BACK -> notBroken("the server put " + name() + " back; it may not allow breaking blocks here");
				case UNCONFIRMED -> notBroken("the server did not answer whether " + name() + " is broken");
			};
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return switch (why) {
				case LEFT_WORLD -> ToolResult.error(ErrorCode.NOT_IN_WORLD, "left the world while " + doing());
				case RESPAWNED -> notBroken("you respawned or changed dimension while " + doing());
				case PAUSED -> ToolResult.error(ErrorCode.PAUSED, "the player paused the AI while " + doing());
				case DIED -> notBroken("you died while " + doing());
				case CANCELLED -> notBroken("the call was cancelled while " + doing());
			};
		}

		private String name() {
			return BlockSurroundings.id(state) + " at " + text(pos);
		}

		private static ToolResult notBroken(String reason) {
			return ToolResult.error(ErrorCode.NOT_BROKEN, reason);
		}
	}

	/**
	 * Why the block cannot be hit now, or null. What the player cannot see comes first, so that no answer tells what is
	 * hidden behind other blocks.
	 */
	private static ToolResult refusal(LocalPlayer player, BlockPos pos) {
		if (!player.isWithinBlockInteractionRange(pos, 0)) return tooFar(player, pos);
		Sight sight = Sight.of(player, pos);
		if (sight.blocker() != null) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, BlockSurroundings.name(player.level(), sight.blocker()) + " is in front of "
				+ text(pos), "break that first, or go where you can see the block");
		}
		BlockState state = player.level().getBlockState(pos);
		if (state.isAir()) return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no block at " + text(pos), "pick another block");
		if (sight.aim() == null) return tooFar(player, pos);
		String rule = BreakRules.refusal(BlockSurroundings.of(player, pos));
		if (rule != null) return ToolResult.error(ErrorCode.NOT_ALLOWED, rule);
		if (ToolChoice.best(hotbar(player, state, pos), player.getInventory().getSelectedSlot()) < 0) {
			return ToolResult.error(ErrorCode.NOT_ALLOWED, BlockSurroundings.id(state) + " drops nothing when broken with what is in your"
				+ " hotbar", "put the right tool in the hotbar first");
		}
		return null;
	}

	private static ToolResult tooFar(LocalPlayer player, BlockPos pos) {
		return ToolResult.error(ErrorCode.CANNOT_REACH, text(pos) + " is too far away; you reach " + player.blockInteractionRange()
			+ " blocks from your eyes");
	}

	/** What each hotbar slot would do to the block. */
	private static List<ToolChoice.Slot> hotbar(LocalPlayer player, BlockState state, BlockPos pos) {
		Inventory inventory = player.getInventory();
		int inHand = inventory.getSelectedSlot();
		List<ToolChoice.Slot> slots = new ArrayList<>();
		// Vanilla answers only for the item in hand. Nothing else sees the slots change, as they are put back at once.
		for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
			inventory.setSelectedSlot(slot);
			ItemStack item = inventory.getSelectedItem();
			// Vanilla: a spear attacks only when the key goes down, so holding it breaks nothing (Minecraft.continueAttack).
			boolean breaks = item.canDestroyBlock(state, player.level(), pos, player) && !item.has(DataComponents.PIERCING_WEAPON);
			boolean creative = player.hasInfiniteMaterials();
			slots.add(new ToolChoice.Slot(!breaks ? 0 : creative ? 1 : state.getDestroyProgress(player, player.level(), pos),
				creative || player.hasCorrectToolForDrops(state), item.isDamageableItem()));
		}
		inventory.setSelectedSlot(inHand);
		return slots;
	}

	private static String text(BlockPos pos) {
		return pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}
}
