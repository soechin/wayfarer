package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import wayfarer.client.control.Action;
import wayfarer.client.control.Hand;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

/** Using a bucket on one place, until the server has confirmed that the place has changed. The player sneaks and stands still. */
final class UsingBucket implements Action {
	private final LocalPlayer player;
	private final BlockPos pos;
	private final BucketItem item;
	private final SneakInput input = new SneakInput();
	private final ClickProgress progress = new ClickProgress();
	/** What was in the place before the click, or null before that. */
	private BlockState before;

	UsingBucket(LocalPlayer player, BlockPos pos, BucketItem item) {
		this.player = player;
		this.pos = pos;
		this.item = item;
	}

	@Override
	public String doing() {
		return "using " + Carried.id(item) + " at " + BlockSurroundings.text(pos);
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return ClickProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		boolean clicked = before != null && ((UseKey) Minecraft.getInstance()).wayfarer$used();
		BlockChanges changes = (BlockChanges) player.level();
		BlockState now = changes.wayfarer$answered();
		return switch (progress.tick(clicked, now != null && !now.equals(before), changes.wayfarer$lastSent(), changes.wayfarer$acknowledged())) {
			case CLICKING -> aim(changes);
			case CONFIRMING -> null;
			case DONE -> used(now);
			case BLOCKED -> notUsed(Hand.busy(player) != null ? Hand.busy(player) : "something is in the way of " + doing() + ", such as a mob");
			case TAKEN_BACK -> notUsed("the server undid " + doing() + "; it may not allow it here");
			case UNCONFIRMED -> notUsed("the server did not answer whether " + doing() + " has worked");
		};
	}

	/** Takes the item in hand, looks at the place and uses it; answers why that is no longer possible, or null. */
	private ToolResult aim(BlockChanges changes) {
		ToolResult missing = Using.refusal(player, item);
		if (missing != null) return missing;
		Buckets.Aim aim = Buckets.aim(player, pos, item);
		if (aim.at() == null) return aim.refused();
		Hand.hold(player, Carried.slot(player, stack -> stack.is(item)));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, player.getEyePosition().add(aim.at().subtract(SneakInput.eyes(player))));
		if (!input.aimed() || !player.getMainHandItem().is(item) || !Buckets.meets(player, pos, item)) return null;
		before = player.level().getBlockState(pos);
		changes.wayfarer$watch(pos);
		((UseKey) Minecraft.getInstance()).wayfarer$useInHand();
		return null;
	}

	private ToolResult used(BlockState now) {
		FluidState fluid = now.getFluidState();
		Item after = Buckets.after(item, before);
		return ToolResult.ok(Kv.of("OK").put("used", Carried.id(item)).put("pos", BlockSurroundings.text(pos))
			// Water in lichen is what matters, and not the lichen.
			.put("now", fluid.isEmpty() ? BlockSurroundings.id(now) : BlockSurroundings.name(fluid))
			// In creative mode a full bucket stays full.
			.put("carry", Carried.count(player, after) == 0 ? null : Carried.id(after)));
	}

	/** Cost: once the server has been told of the click, it goes on with it. */
	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.NOT_USED);
	}

	private static ToolResult notUsed(String reason) {
		return ToolResult.error(ErrorCode.NOT_USED, reason);
	}
}
