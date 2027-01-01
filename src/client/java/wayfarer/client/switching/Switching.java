package wayfarer.client.switching;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.Names;
import wayfarer.core.breaking.Aftermath;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;
import wayfarer.core.switching.SwitchRules.Block;

import java.util.concurrent.Future;

/** Opens and closes doors, works levers and buttons, and sets repeaters and the like, one {@link Switch} at a time. Client thread only. */
public final class Switching {
	private final PlayerControl control;
	private final Dropping.PickedUp then;

	/** @param then how the player gets what comes off a block that the AI has named */
	public Switching(PlayerControl control, Dropping.PickedUp then) {
		this.control = control;
		this.then = then;
	}

	/**
	 * Checks whether there is something to switch, and switches it until {@code cancelled} is done.
	 *
	 * @param state the one that the AI wants, or null
	 */
	public Started start(BlockPos pos, String state, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("switch blocks");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Started outOfReach = BlockClick.refused(player, pos, SwitchRules.KINDS, isThere(player, pos));
		if (outOfReach != null) return outOfReach;
		boolean restricted = Switches.read(player.level().getBlockState(pos), pos).kind().needsBuilding();
		unavailable = restricted ? control.unavailableTo("change") : null;
		if (unavailable != null) return Started.answered(unavailable);
		ToolResult answer = answerTo(player, pos, state);
		return answer != null ? Started.answered(answer) : control.start(player, then.after(player, Switch.of(player, pos, state)), cancelled);
	}

	/**
	 * Checks whether there is something to switch for a player whose game mode allows it.
	 *
	 * @param state the one that the AI wants, or null
	 */
	public static Ready ready(LocalPlayer player, BlockPos pos, String state) {
		ToolResult answer = answerTo(player, pos, state);
		return answer != null ? Ready.answered(answer) : Ready.to(Switch.of(player, pos, state));
	}

	/** The reply when there is nothing to switch, or null. */
	private static ToolResult answerTo(LocalPlayer player, BlockPos pos, String state) {
		ToolResult impossible = impossible(player, pos);
		if (impossible != null) return impossible;
		Block block = Switches.read(player.level().getBlockState(pos), pos);
		ToolResult invalid = SwitchRules.invalid(block, state);
		return invalid != null ? invalid : answer(player, pos, SwitchRules.target(block, state));
	}

	private static boolean isThere(LocalPlayer player, BlockPos pos) {
		return Switches.read(player.level().getBlockState(pos), pos) != null;
	}

	/** Why the player cannot click on something to switch there, or null. */
	private static ToolResult impossible(LocalPlayer player, BlockPos pos) {
		return BlockClick.impossible(player, pos, SwitchRules.KINDS, isThere(player, pos));
	}

	/** The reply when the player does not click on it, or null. */
	private static ToolResult answer(LocalPlayer player, BlockPos pos, String target) {
		ToolResult impossible = impossible(player, pos);
		if (impossible != null) return impossible;
		BlockState state = player.level().getBlockState(pos);
		return SwitchRules.answer(Switches.read(state, pos), target, BlockSurroundings.changing(player, pos, Switches.clicked(state)));
	}

	/**
	 * Clicks on a block until it is in the state that the AI wants, and waits for the server after each click. Then it waits until a player who
	 * has lost the floor by it has landed, and all that comes off the block has done so. It does not matter what they have in hand.
	 * Vanilla ({@code MultiPlayerGameMode.performUseItemOn} and {@code ServerPlayerGameMode.useItemOn}): for one who does not sneak, the block
	 * comes first, and the item only when the block does nothing. So an axe takes no rust off a copper door, but a block would be placed
	 * against an iron one, which {@link SwitchRules} refuse.
	 */
	private static final class Switch implements Dropping {
		private final LocalPlayer player;
		private final BlockPos pos;
		private final Block block;
		private final String target;
		/** Whether the player stood on a block at the start, or what they ride did. */
		private final boolean stood;
		private final ItemsAround around;
		/** Follows what comes off with the block, and the player who falls, after the last click. */
		private final Aftermath aftermath = new Aftermath();
		private final ClientInput standing = new RestInput();
		private BlockClick click;
		private ClickProgress progress;
		/** The state that this click is to bring, or null before the player has aimed. */
		private String next;
		/** The state that the last click has brought, as the server has confirmed it, or null before that. */
		private String reached;

		/** For something of which {@link #answerTo} has nothing to say. */
		static Switch of(LocalPlayer player, BlockPos pos, String state) {
			Block block = Switches.read(player.level().getBlockState(pos), pos);
			return new Switch(player, pos, block, SwitchRules.target(block, state));
		}

		private Switch(LocalPlayer player, BlockPos pos, Block block, String target) {
			this.player = player;
			this.pos = pos;
			this.block = block;
			this.target = target;
			stood = BlockSurroundings.stands(player);
			around = new ItemsAround(player.level(), pos,
				BlockSurroundings.goesWith(player.level(), pos, Switches.clicked(player.level().getBlockState(pos))));
			startClick();
		}

		private void startClick() {
			click = new BlockClick(player, pos, block.id(), false);
			progress = new ClickProgress();
		}

		@Override
		public String doing() {
			return SwitchRules.doing(block, target);
		}

		@Override
		public Phrase title() {
			return HudText.SWITCHING.of(Names.of(player.level().getBlockState(pos)));
		}

		@Override
		public Work work() {
			return Work.using(pos);
		}

		@Override
		public ClientInput input() {
			return standing;
		}

		@Override
		public int maxTicks() {
			return block.kind().maxTicks();
		}

		@Override
		public AABB area() {
			return around.alone() ? null : around.area();
		}

		@Override
		public ToolResult tick() {
			return withSoFar(step());
		}

		/** With what the clicks before have done to the block, when it did not get to the state that the AI wants. */
		private ToolResult withSoFar(ToolResult answer) {
			return answer == null || reached == null ? answer : answer.adding(SwitchRules.soFar(block, reached));
		}

		private ToolResult step() {
			if (aftermath.begun()) return watch();
			return switch (progress()) {
				case CLICKING -> click();
				case CONFIRMING -> null;
				case DONE -> {
					reached = next;
					if (reached.equals(target)) yield watch();
					startClick();
					yield click();
				}
				case BLOCKED -> click.blocked(ErrorCode.NOT_SWITCHED);
				case TAKEN_BACK -> notSwitched("the server has " + BlockSurroundings.described(changes().wayfarer$answered()) + " there after " + doing()
					+ "; it may not allow it");
				case UNCONFIRMED -> notSwitched("the server did not answer whether " + doing() + " has worked");
			};
		}

		/** Answers once nothing more comes off it, and the player stands on the ground again, or when that takes too long. */
		private ToolResult watch() {
			boolean falling = stood && !BlockSurroundings.stands(player);
			return around.alone() && !falling || aftermath.over(around.moreToCome(), falling) ? switched() : null;
		}

		private ToolResult switched() {
			return SwitchRules.reply(block, target);
		}

		private ClickProgress.State progress() {
			Block now = answered();
			return progress.tick(click.clicked(), now != null && now.state().equals(next), changes().wayfarer$lastSent(), changes().wayfarer$acknowledged());
		}

		/** The block as the server has it since the click, or null before that and when it is gone. */
		private Block answered() {
			BlockState now = changes().wayfarer$answered();
			return now == null ? null : Switches.read(now, pos);
		}

		/** Those of the world the click is in, also when the player has left it since. */
		private BlockChanges changes() {
			return (BlockChanges) player.level();
		}

		/** Clicks, unless somebody else has switched it meanwhile, which a click would undo. */
		private ToolResult click() {
			ToolResult answer = answer(player, pos, target);
			if (answer != null) return answer.ok() && reached != null ? switched() : answer;
			next = block.kind().next(Switches.read(player.level().getBlockState(pos), pos).state());
			changes().wayfarer$watch(pos);
			click.click();
			return null;
		}

		private static ToolResult notSwitched(String reason) {
			return ToolResult.error(ErrorCode.NOT_SWITCHED, reason);
		}

		/** What a button does can end the action, such as a trap or a portal. Cost: once the server has been told of the click, it goes on with it. */
		@Override
		public ToolResult interrupted(Interruption why) {
			if (aftermath.begun()) return switched();
			ClickProgress.State state = progress();
			if (state == ClickProgress.State.DONE) {
				reached = next;
				if (reached.equals(target)) return switched();
			}
			return withSoFar(why.reply(ClickProgress.soFar(doing(), state), ErrorCode.NOT_SWITCHED));
		}
	}
}
