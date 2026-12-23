package wayfarer.client.placing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;
import wayfarer.core.placing.CarriedBlocks;
import wayfarer.core.placing.PlaceProgress;
import wayfarer.core.placing.PlaceRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Places blocks where the player can see and reach, one {@link Place} at a time. Client thread only. */
public final class Placing {
	/** Derived: a jump lasts 12 ticks until the player lands at the same height (steps of {@code Body.jumpHeight}). */
	private static final int LANDING_TICKS = 12;

	private final PlayerControl control;

	public Placing(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether the block can be placed, and starts placing it until {@code cancelled} is done.
	 *
	 * @param block id of the block as an item, without {@code minecraft:}
	 */
	public Started start(BlockPos pos, String block, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableTo("place");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		if (player.isPassenger()) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you are riding something, and would get off to place a block",
				"ask the player, then try again"));
		}
		int slot = Supplies.slot(player, block);
		if (slot < 0) return Started.answered(missing(player, block));
		ItemStack item = player.getInventory().getItem(slot);
		if (Supplies.goesOnWater(item)) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, block + " goes on water, which place_block cannot click on",
				"use one of the other blocks you carry"));
		}
		ToolResult refused = refusal(player, pos, block, Spot.find(player, pos, item), false);
		return refused != null ? Started.answered(refused) : control.start(player, new Place(player, pos, block), cancelled);
	}

	/** Placing one block. The player sneaks and stands still, or jumps on the spot when the block goes where they stand. */
	private static final class Place implements Action {
		private final LocalPlayer player;
		private final BlockPos pos;
		private final String block;
		private final SneakInput input = new SneakInput();
		private final PlaceProgress progress = new PlaceProgress();
		private final BlockPos from;
		/** What was in the place before the last click. */
		private BlockState before;
		/** What the last click was to put there, or null before the first one. */
		private BlockState placed;
		/** Whether that does not stay there, as sand without a block below. */
		private boolean comesDown;
		/** Whether the player has jumped for it. */
		private boolean jumped;
		/** Whether the server has confirmed the block. */
		private boolean confirmed;
		/** The reply, once it is clear that the block does not get there. */
		private ToolResult failed;

		Place(LocalPlayer player, BlockPos pos, String block) {
			this.player = player;
			this.from = player.blockPosition();
			this.pos = pos;
			this.block = block;
		}

		@Override
		public String doing() {
			return "placing " + name();
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return PlaceProgress.MAX_TICKS + LANDING_TICKS;
		}

		/** A player who has jumped lands before the reply. */
		@Override
		public ToolResult tick() {
			input.jump(false);
			if (failed == null && !confirmed) failed = place();
			if (failed == null && !confirmed || jumped && !player.onGround()) return null;
			return confirmed ? placed() : failed;
		}

		/** Goes on with placing the block; answers why that is no longer possible, or null. */
		private ToolResult place() {
			BlockState now = player.level().getBlockState(pos);
			// Not whether it is the block itself: a sponge becomes a wet one, and a second slab makes a double one of the first.
			boolean there = comesDown || !now.equals(before);
			boolean clicked = ((UseKey) Minecraft.getInstance()).wayfarer$used() && placed != null;
			BlockChanges changes = (BlockChanges) player.level();
			return switch (progress.tick(clicked, there, changes.wayfarer$lastSent(), changes.wayfarer$acknowledged())) {
				case PLACING -> aim(now);
				case CONFIRMING -> null;
				case PLACED -> {
					confirmed = true;
					yield null;
				}
				case BLOCKED -> notPlaced(Minecraft.getInstance().gui.screen() != null ? "the player has a screen open"
					: player.isUsingItem() ? "the player is using an item, such as a shield"
					: jumped ? "a jump did not get you out of " + BlockSurroundings.text(pos) + ", or something else is in the way, such as a mob"
					: "something is in the way of " + name() + ", such as a mob");
				case TAKEN_BACK -> notPlaced("the server took " + name() + " back; it may not allow placing blocks here");
				case UNCONFIRMED -> notPlaced("the server did not answer whether " + name() + " is placed");
			};
		}

		private ToolResult placed() {
			BlockPos now = player.blockPosition();
			return ToolResult.ok(Kv.of("OK").put("placed", BlockSurroundings.id(placed)).put("pos", BlockSurroundings.text(pos))
				.put("you", now.equals(from) ? null : BlockSurroundings.text(now)).put("falls", comesDown ? true : null)
				.put("left", Supplies.all(player).getOrDefault(block, 0)));
		}

		/** Takes the block in hand, looks at the spot and clicks on it; answers why that is no longer possible, or null. */
		private ToolResult aim(BlockState now) {
			int slot = Supplies.slot(player, block);
			if (slot < 0) return missing(player, block);
			Spot spot = Spot.find(player, pos, player.getInventory().getItem(slot));
			ToolResult refused = refusal(player, pos, block, spot, jumped && !player.onGround());
			if (refused != null) return refused;
			Hand.hold(player, slot);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, spot.hit().getLocation());
			// Without a block to place, a mob is in the way. With something else in hand, the click would use that.
			if (spot.placed() == null || !input.aimed() || !Supplies.is(player.getMainHandItem(), block)) return null;
			if (spot.bodyInIt()) {
				boolean busy = Minecraft.getInstance().gui.screen() != null || player.isUsingItem();
				input.jump(!busy);
				jumped |= !busy;
				return null;
			}
			before = now;
			placed = spot.placed();
			comesDown = BlockSurroundings.comesDown(player.level(), pos, placed);
			((UseKey) Minecraft.getInstance()).wayfarer$use(spot.hit().getBlockPos(), spot.hit().getDirection());
			return null;
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return confirmed ? placed() : why.reply(doing(), ErrorCode.NOT_PLACED);
		}

		private String name() {
			return block + " at " + BlockSurroundings.text(pos);
		}

		private static ToolResult notPlaced(String reason) {
			return ToolResult.error(ErrorCode.NOT_PLACED, reason);
		}
	}

	private static ToolResult missing(LocalPlayer player, String block) {
		return ToolResult.error(ErrorCode.NO_ITEM, CarriedBlocks.missing(block, Supplies.all(player)));
	}

	/**
	 * Why the block cannot be placed now, or null. What the player cannot see comes first, so that no answer tells what is
	 * hidden behind other blocks.
	 *
	 * @param spot    where to click, or null if there is no such spot
	 * @param jumping whether the player is in the air because they jump out of the place
	 */
	private static ToolResult refusal(LocalPlayer player, BlockPos pos, String block, Spot spot, boolean jumping) {
		Sight sight = Sight.of(player, Spot.eye(player), pos);
		ToolResult obstacle = sight.obstacle(player, pos);
		if (obstacle != null) return obstacle;
		if (BlockSurroundings.nothing(player.level(), pos)) {
			if (spot == null) {
				return ToolResult.error(ErrorCode.CANNOT_REACH, "you see no side of a block beside " + BlockSurroundings.text(pos)
					+ " to place it against", "place it from another side, or place a block beside it first");
			}
		} else if (sight.aim() == null) {
			return Sight.tooFar(player, pos);
		}
		String rule = PlaceRules.refusal(BlockSurroundings.place(player, pos, block, spot == null, spot == null ? null : spot.placed(),
			spot != null && spot.bodyInIt(), jumping));
		return rule == null ? null : ToolResult.error(ErrorCode.NOT_ALLOWED, rule, "pick another place");
	}
}
