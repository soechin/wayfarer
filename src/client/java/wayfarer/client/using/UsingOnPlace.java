package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hand;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Names;
import wayfarer.client.world.OtherPlayers;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.UseRules;

import java.util.function.IntSupplier;

/** Using an item on one place, once or several times, until the server has confirmed it. The player stands still. */
final class UsingOnPlace implements Dropping {
	private final LocalPlayer player;
	private final BlockPos pos;
	private final Item item;
	/** The inventory slot to take it from. */
	private final IntSupplier slot;
	private final Use use;
	private final SneakInput sneaking = new SneakInput();
	private final ClientInput standing = new RestInput();
	/** How often to use it at most. */
	private final int times;
	private ClickProgress progress = new ClickProgress();
	/** Whether the player has looked at the place for a tick, in which the server heard whether they sneak. */
	private boolean looked;
	/** What was in the place before the click, or null before that. */
	private BlockState before;
	/** What the player carried then. */
	private Before hand;
	/** How often the item has been used. */
	private int done;
	/** What was in the place before the first use. */
	private BlockState first;
	/** What the last use has brought, or null before that. */
	private Use.Result last;

	UsingOnPlace(LocalPlayer player, BlockPos pos, Item item, IntSupplier slot, Use use, int times) {
		this.player = player;
		this.pos = pos;
		this.item = item;
		this.slot = slot;
		this.use = use;
		this.times = times;
	}

	@Override
	public String doing() {
		return "using " + Carried.id(item) + " at " + BlockSurroundings.text(pos);
	}

	@Override
	public Phrase title() {
		return HudText.USING.of(Names.of(item));
	}

	@Override
	public Work work() {
		return Work.using(pos);
	}

	@Override
	public ClientInput input() {
		return use.sneaks() ? sneaking : standing;
	}

	@Override
	public int maxTicks() {
		return ClickProgress.MAX_TICKS * times;
	}

	@Override
	public AABB area() {
		return last != null && use.drops(all()) ? use.area(pos) : null;
	}

	@Override
	public ToolResult tick() {
		Use.Result result = result();
		ToolResult over = switch (progress(result)) {
			case CLICKING -> aim();
			case CONFIRMING -> null;
			case DONE -> next(result);
			case BLOCKED -> notUsed(Hand.busyWithIt(player) != null ? Hand.busyWithIt(player) : OtherPlayers.inTheWay(player, pos, doing()));
			case TAKEN_BACK -> use.nothing(doing());
			case UNCONFIRMED -> notUsed("the server did not answer whether " + doing() + " has worked");
		};
		// Why it does not go on, the next call tells. What has been done is what the AI has to know now.
		return over != null && done > 0 ? used() : over;
	}

	/** Goes on with the next use, or answers when this was the last one. */
	private ToolResult next(Use.Result result) {
		count(result);
		if (isLast(result)) return used();
		progress = new ClickProgress();
		before = null;
		return aim();
	}

	private boolean isLast(Use.Result result) {
		return done == times || !use.goesOn(result);
	}

	private void count(Use.Result result) {
		if (done++ == 0) first = result.before();
		last = result;
	}

	/** What the server's answer has brought, or null before that. */
	private Use.Result result() {
		BlockState now = changes().wayfarer$answered();
		return before == null || now == null ? null : new Use.Result(pos, before, now, hand.usedUp());
	}

	/** How far the click is after the last tick. */
	private ClickProgress.State progress(Use.Result result) {
		boolean clicked = before != null && ((UseKey) Minecraft.getInstance()).wayfarer$used();
		boolean worked = result != null && use.worked(result);
		return progress.tick(clicked, worked, changes().wayfarer$lastSent(), changes().wayfarer$acknowledged());
	}

	/** Those of the world the click is in, also when the player has left it since. */
	private BlockChanges changes() {
		return (BlockChanges) player.level();
	}

	/** Takes the item in hand, looks at the place and uses it; answers why that is no longer possible, or null. */
	private ToolResult aim() {
		ToolResult missing = Using.gone(player, item);
		if (missing != null) return missing;
		Use.Aim aim = use.aim(player, pos);
		if (aim.at() == null) return aim.refused();
		boolean held = Hand.hold(player, slot.getAsInt());
		player.lookAt(EntityAnchorArgument.Anchor.EYES, player.getEyePosition().add(aim.at().subtract(use.eyes(player))));
		boolean aimed = use.sneaks() ? sneaking.aimed() : looked;
		looked = true;
		if (!aimed || !held || !player.getMainHandItem().is(item) || !use.press(player, pos)) return null;
		before = player.level().getBlockState(pos);
		hand = Before.of(player, item);
		changes().wayfarer$watch(pos);
		return null;
	}

	private ToolResult used() {
		Kv reply = Kv.of("OK").put("used", Carried.id(item)).put("n", done == 1 ? null : done).put("pos", BlockSurroundings.text(pos));
		use.tell(reply, player, all());
		return ToolResult.ok(reply);
	}

	/** What all uses together have brought. */
	private Use.Result all() {
		return new Use.Result(pos, first, last.now(), last.usedUp());
	}

	/**
	 * What was used can take the player to another dimension, as the last ender eye does. The server answers the click first, but the client
	 * can learn both between two ticks. Cost: once the server has been told of the click, it goes on with it.
	 */
	@Override
	public ToolResult interrupted(Interruption why) {
		Use.Result result = result();
		ClickProgress.State state = progress(result);
		if (state == ClickProgress.State.DONE) {
			count(result);
			if (isLast(result)) return used();
		}
		boolean unanswered = state == ClickProgress.State.CONFIRMING || state == ClickProgress.State.UNCONFIRMED;
		return why.reply(UseRules.soFar(doing(), done, unanswered), ErrorCode.NOT_USED);
	}

	private static ToolResult notUsed(String reason) {
		return ToolResult.error(ErrorCode.NOT_USED, reason);
	}
}
