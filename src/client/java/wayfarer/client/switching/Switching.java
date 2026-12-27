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
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.world.ArrivingItem;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.Names;
import wayfarer.core.breaking.Drops;
import wayfarer.core.control.ClickProgress;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.items.Gain;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.switching.SwitchRules;
import wayfarer.core.switching.SwitchRules.Block;

import java.util.List;
import java.util.concurrent.Future;

/** Opens and closes doors, works levers and buttons, and sets repeaters and the like, one {@link Switch} at a time. Client thread only. */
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
		boolean restricted = Switches.read(player.level().getBlockState(pos), pos).kind().needsBuilding();
		unavailable = restricted ? control.unavailableTo("change") : null;
		return unavailable != null ? Started.answered(unavailable) : control.start(player, ready(player, pos, state), cancelled);
	}

	/**
	 * Checks whether there is something to switch for a player whose game mode allows it.
	 *
	 * @param state the one that the AI wants, or null
	 */
	public static Ready ready(LocalPlayer player, BlockPos pos, String state) {
		ToolResult impossible = impossible(player, pos);
		if (impossible != null) return Ready.answered(impossible);
		Block block = Switches.read(player.level().getBlockState(pos), pos);
		ToolResult invalid = SwitchRules.invalid(block, state);
		if (invalid != null) return Ready.answered(invalid);
		String target = SwitchRules.target(block, state);
		ToolResult answer = answer(player, pos, target);
		return answer != null ? Ready.answered(answer) : Ready.to(new Switch(player, pos, block, target));
	}

	/** Why the player cannot click on something to switch there, or null. */
	private static ToolResult impossible(LocalPlayer player, BlockPos pos) {
		return BlockClick.impossible(player, pos, SwitchRules.KINDS, Switches.read(player.level().getBlockState(pos), pos) != null);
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
	 * has lost the floor by it has landed, and what has come off the block lies on the ground. It does not matter what they have in hand.
	 * Vanilla ({@code MultiPlayerGameMode.performUseItemOn} and {@code ServerPlayerGameMode.useItemOn}): for one who does not sneak, the block
	 * comes first, and the item only when the block does nothing. So an axe takes no rust off a copper door, but a block would be placed
	 * against an iron one, which {@link SwitchRules} refuse.
	 */
	private static final class Switch implements Action {
		private final LocalPlayer player;
		private final BlockPos pos;
		private final Block block;
		private final String target;
		/** Where the player was at the start. */
		private final BlockPos from;
		/** Whether they stood on a block then, or what they ride did. */
		private final boolean stood;
		/** What they carried. */
		private final List<ItemList.Item> had;
		private final ItemsAround around;
		/** Follows what comes off with the block, and the player who falls, after the last click. */
		private final Drops drops = new Drops();
		private final ClientInput standing = new RestInput();
		private BlockClick click;
		private ClickProgress progress;
		/** The state that this click is to bring, or null before the player has aimed. */
		private String next;
		/** The state that the last click has brought, as the server has confirmed it, or null before that. */
		private String reached;

		Switch(LocalPlayer player, BlockPos pos, Block block, String target) {
			this.player = player;
			this.pos = pos;
			this.block = block;
			this.target = target;
			from = player.blockPosition();
			stood = BlockSurroundings.stands(player);
			had = ArrivingItem.inventory(player);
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
		public ToolResult tick() {
			return withSoFar(step());
		}

		/** With what the clicks before have done to the block, when it did not get to the state that the AI wants. */
		private ToolResult withSoFar(ToolResult answer) {
			return answer == null || reached == null ? answer : answer.adding(SwitchRules.soFar(block, reached));
		}

		private ToolResult step() {
			if (drops.watching()) return watch();
			return switch (progress()) {
				case CLICKING -> click();
				case CONFIRMING -> null;
				case DONE -> {
					reached = next;
					if (reached.equals(target)) yield watch();
					startClick();
					yield click();
				}
				case BLOCKED -> notSwitched(click.obstacle());
				case TAKEN_BACK -> notSwitched("the server has " + BlockSurroundings.described(changes().wayfarer$answered()) + " there after " + doing()
					+ "; it may not allow it");
				case UNCONFIRMED -> notSwitched("the server did not answer whether " + doing() + " has worked");
			};
		}

		/** Answers once what came off lies on the ground, and the player stands on it again, or when that takes too long. */
		private ToolResult watch() {
			boolean falling = stood && !BlockSurroundings.stands(player);
			if (around.alone() && !falling) return switched();
			return drops.watch(around.alone() ? List.of() : around.items(), around.moreToCome(), falling) ? switched() : null;
		}

		private ToolResult switched() {
			BlockPos now = player.blockPosition();
			return SwitchRules.reply(block, target, now.equals(from) ? null : BlockSurroundings.text(now),
				drops.lines(kind -> Gain.of(kind, had, ArrivingItem.inventory(player))));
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
			if (reached == null) drops.before(around.items());
			click.click();
			return null;
		}

		private static ToolResult notSwitched(String reason) {
			return ToolResult.error(ErrorCode.NOT_SWITCHED, reason);
		}

		/** What a button does can end the action, such as a trap or a portal. Cost: once the server has been told of the click, it goes on with it. */
		@Override
		public ToolResult interrupted(Interruption why) {
			if (drops.watching()) return switched();
			ClickProgress.State state = progress();
			if (state == ClickProgress.State.DONE) {
				reached = next;
				if (reached.equals(target)) return switched();
			}
			return withSoFar(why.reply(ClickProgress.soFar(doing(), state), ErrorCode.NOT_SWITCHED));
		}
	}
}
