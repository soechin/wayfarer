package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.SneakInput;
import wayfarer.client.world.ItemsAround;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/** What the player does with one kind of item to change a place. Client thread only. */
interface Use {
	/**
	 * Where to look to use the item, or why that is not possible.
	 *
	 * @param at      the point to look at, or null, also while a mob is in the way
	 * @param refused the reply when it is not possible, or null
	 */
	record Aim(Vec3 at, ToolResult refused) {
		static Aim no(ToolResult refused) {
			return new Aim(null, refused);
		}
	}

	/**
	 * What the server's answer to the click has brought.
	 *
	 * @param before what was in the place before
	 * @param now    what was there when the server answered
	 * @param usedUp whether the server has used up the item, or nothing tells because the player is in creative mode
	 */
	record Result(BlockPos pos, BlockState before, BlockState now, boolean usedUp) {
		boolean changed() {
			return !now.equals(before);
		}
	}

	/**
	 * Whether the player sneaks meanwhile, so that nothing opens that they click on. Vanilla ({@code MultiPlayerGameMode.performUseItemOn}):
	 * a block does nothing by itself for one who sneaks with something in hand.
	 */
	default boolean sneaks() {
		return true;
	}

	/** Where the player looks from at the click. */
	default Vec3 eyes(LocalPlayer player) {
		return sneaks() ? SneakInput.eyes(player) : player.getEyePosition();
	}

	/** Where to look to use the item on the place at {@code pos}, or why the player cannot or may not. */
	Aim aim(LocalPlayer player, BlockPos pos);

	/**
	 * Presses the use key in the coming tick, if as the player looks now that changes the place at {@code pos} and no other; answers
	 * whether it does.
	 */
	boolean press(LocalPlayer player, BlockPos pos);

	/** Whether the server has let the player use the item. */
	default boolean worked(Result result) {
		return result.changed();
	}

	/** Whether to use the item once more after this, when the AI wants it used several times. What does nothing any more ends that anyway. */
	default boolean goesOn(Result result) {
		return true;
	}

	/** Whether something has dropped by it, from what was there before the first use to what is there after the last. */
	default boolean drops(Result result) {
		return false;
	}

	/** Where what has dropped by it at {@code pos} can be. */
	default AABB area(BlockPos pos) {
		return ItemsAround.area(new AABB(pos));
	}

	/** The answer when it has not {@link #worked}. */
	default ToolResult nothing(String doing) {
		return ToolResult.error(ErrorCode.NOT_USED, "the server undid " + doing + "; it may not allow it here");
	}

	/** Adds to the reply what has come of it, from what was there before the first use to what is there after the last. */
	void tell(Kv reply, LocalPlayer player, Result result);
}
