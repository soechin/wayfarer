package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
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

/** Using an item on one place, until the server has confirmed it. The player stands still. */
final class UsingOnPlace implements Action {
	private final LocalPlayer player;
	private final BlockPos pos;
	private final Item item;
	private final Use use;
	private final SneakInput sneaking = new SneakInput();
	private final ClientInput standing = new ClientInput();
	private final ClickProgress progress = new ClickProgress();
	/** Whether the player has looked at the place for a tick, in which the server heard whether they sneak. */
	private boolean looked;
	/** What was in the place before the click, or null before that. */
	private BlockState before;
	/** How many of the item the player carried then. */
	private int carried;

	UsingOnPlace(LocalPlayer player, BlockPos pos, Item item, Use use) {
		this.player = player;
		this.pos = pos;
		this.item = item;
		this.use = use;
	}

	@Override
	public String doing() {
		return "using " + Carried.id(item) + " at " + BlockSurroundings.text(pos);
	}

	@Override
	public ClientInput input() {
		return use.sneaks() ? sneaking : standing;
	}

	@Override
	public int maxTicks() {
		return ClickProgress.MAX_TICKS;
	}

	@Override
	public ToolResult tick() {
		Use.Result result = result();
		return switch (progress(result)) {
			case CLICKING -> aim();
			case CONFIRMING -> null;
			case DONE -> used(result);
			case BLOCKED -> notUsed(Hand.busy(player) != null ? Hand.busy(player) : "something is in the way of " + doing() + ", such as a mob");
			case TAKEN_BACK -> use.nothing(doing());
			case UNCONFIRMED -> notUsed("the server did not answer whether " + doing() + " has worked");
		};
	}

	/** What the server's answer has brought, or null before that. */
	private Use.Result result() {
		BlockState now = changes().wayfarer$answered();
		return before == null || now == null ? null : new Use.Result(pos, before, now, carried - Carried.count(player, item));
	}

	/** How far the click is after the last tick. */
	private ClickProgress.State progress(Use.Result result) {
		boolean clicked = before != null && ((UseKey) Minecraft.getInstance()).wayfarer$used();
		boolean worked = result != null && use.worked(player, result);
		return progress.tick(clicked, worked, changes().wayfarer$lastSent(), changes().wayfarer$acknowledged());
	}

	/** Those of the world the click is in, also when the player has left it since. */
	private BlockChanges changes() {
		return (BlockChanges) player.level();
	}

	/** Takes the item in hand, looks at the place and uses it; answers why that is no longer possible, or null. */
	private ToolResult aim() {
		ToolResult missing = Using.refusal(player, item);
		if (missing != null) return missing;
		Use.Aim aim = use.aim(player, pos);
		if (aim.at() == null) return aim.refused();
		Hand.hold(player, Carried.slot(player, stack -> stack.is(item)));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, player.getEyePosition().add(aim.at().subtract(use.eyes(player))));
		boolean aimed = use.sneaks() ? sneaking.aimed() : looked;
		looked = true;
		if (!aimed || !player.getMainHandItem().is(item) || !use.press(player, pos)) return null;
		before = player.level().getBlockState(pos);
		carried = Carried.count(player, item);
		changes().wayfarer$watch(pos);
		return null;
	}

	private ToolResult used(Use.Result result) {
		Kv reply = Kv.of("OK").put("used", Carried.id(item)).put("pos", BlockSurroundings.text(pos));
		use.tell(reply, player, result);
		return ToolResult.ok(reply);
	}

	/**
	 * What was used can take the player to another dimension, as the last ender eye does. The server answers the click first, but the client
	 * can learn both between two ticks. Cost: once the server has been told of the click, it goes on with it.
	 */
	@Override
	public ToolResult interrupted(Interruption why) {
		Use.Result result = result();
		return progress(result) == ClickProgress.State.DONE ? used(result) : why.reply(doing(), ErrorCode.NOT_USED);
	}

	private static ToolResult notUsed(String reason) {
		return ToolResult.error(ErrorCode.NOT_USED, reason);
	}
}
