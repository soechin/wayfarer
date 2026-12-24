package wayfarer.client.switching;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;
import wayfarer.core.switching.SwitchRules.Block;

import java.util.concurrent.Future;

/** Opens and closes doors and the like, and works levers and buttons, one {@link Click} at a time. Client thread only. */
public final class Switching {
	private final PlayerControl control;

	public Switching(PlayerControl control) {
		this.control = control;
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
		ToolResult impossible = impossible(player, pos);
		if (impossible != null) return Started.answered(impossible);
		Block block = Switches.read(player.level().getBlockState(pos), pos);
		ToolResult invalid = SwitchRules.invalid(block, state);
		if (invalid != null) return Started.answered(invalid);
		String target = SwitchRules.target(block, state);
		ToolResult answer = answer(player, pos, target);
		return answer != null ? Started.answered(answer) : control.start(player, new Click(player, pos, block, target), cancelled);
	}

	/** Why the player cannot click on something to switch there, or null. */
	private static ToolResult impossible(LocalPlayer player, BlockPos pos) {
		return BlockClick.impossible(player, pos, SwitchRules.KINDS, Switches.read(player.level().getBlockState(pos), pos) != null);
	}

	/** The reply when the player does not click on it, or null. */
	private static ToolResult answer(LocalPlayer player, BlockPos pos, String target) {
		ToolResult impossible = impossible(player, pos);
		if (impossible != null) return impossible;
		return SwitchRules.answer(Switches.read(player.level().getBlockState(pos), pos), target, BlockSurroundings.fallThrough(player, pos));
	}

	/**
	 * One click on a block that switches. It does not matter what the player has in hand. Vanilla ({@code MultiPlayerGameMode.performUseItemOn}
	 * and {@code ServerPlayerGameMode.useItemOn}): for one who does not sneak, the block comes first, and the item only when the block does
	 * nothing. So an axe takes no rust off a copper door, but a block would be placed against an iron one, which {@link SwitchRules} refuse.
	 */
	private static final class Click implements Action {
		private final LocalPlayer player;
		private final BlockPos pos;
		private final Block block;
		private final String target;
		private final BlockClick click;
		private final ClickProgress progress = new ClickProgress();
		private final ClientInput standing = new ClientInput();

		Click(LocalPlayer player, BlockPos pos, Block block, String target) {
			this.player = player;
			this.pos = pos;
			this.block = block;
			this.target = target;
			this.click = new BlockClick(player, pos, block.id());
		}

		@Override
		public String doing() {
			return SwitchRules.doing(block, target);
		}

		@Override
		public ClientInput input() {
			return standing;
		}

		@Override
		public int maxTicks() {
			return ClickProgress.MAX_TICKS;
		}

		@Override
		public ToolResult tick() {
			return switch (progress()) {
				case CLICKING -> click();
				case CONFIRMING -> null;
				case DONE -> SwitchRules.reply(answered(), true);
				case BLOCKED -> notSwitched(click.obstacle());
				case TAKEN_BACK -> notSwitched("the server has " + BlockSurroundings.described(changes().wayfarer$answered()) + " there after " + doing()
					+ "; it may not allow it");
				case UNCONFIRMED -> notSwitched("the server did not answer whether " + doing() + " has worked");
			};
		}

		private ClickProgress.State progress() {
			Block now = answered();
			return progress.tick(click.clicked(), now != null && now.state().equals(target), changes().wayfarer$lastSent(), changes().wayfarer$acknowledged());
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
			if (answer != null) return answer;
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
			ClickProgress.State state = progress();
			if (state == ClickProgress.State.DONE) return SwitchRules.reply(answered(), true);
			boolean unanswered = state == ClickProgress.State.CONFIRMING || state == ClickProgress.State.UNCONFIRMED;
			return why.reply(doing() + (unanswered ? ", after a click that the server had not confirmed yet" : ""), ErrorCode.NOT_SWITCHED);
		}
	}
}
