package wayfarer.client.breaking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hand;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.Names;
import wayfarer.client.world.OtherPlayers;
import wayfarer.client.world.Sight;
import wayfarer.client.world.Tools;
import wayfarer.core.breaking.Aftermath;
import wayfarer.core.breaking.BreakProgress;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.Drops;
import wayfarer.core.breaking.ToolWish;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Breaks blocks the player can see and reach, one {@link Break} at a time. Client thread only. */
public final class Breaking {
	private final PlayerControl control;
	private final Dropping.PickedUp then;

	/** @param then how the player gets what a block drops that the AI has named */
	public Breaking(PlayerControl control, Dropping.PickedUp then) {
		this.control = control;
		this.then = then;
	}

	/** Checks whether the block may and can be broken with such a tool, and starts breaking it until {@code cancelled} is done. */
	public Started start(BlockPos pos, ToolWish wish, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableTo("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		// First, so that the player does not walk to the block without the tool.
		ToolResult unfit = Tools.refusal(player, wish);
		if (unfit != null) return Started.answered(unfit);
		// The AI has named this very block, and hears what becomes of what it drops.
		Started refused = Started.refused(() -> Hindrance.of(player, pos, !BlockSurroundings.nothing(player.level(), pos), impossible(player, pos, false, wish)));
		return refused != null ? refused : control.start(player, then.after(player, Break.of(player, pos, false, wish)), cancelled);
	}

	/**
	 * Checks whether the block may and can be broken. The action ends as soon as nothing more comes off or down because of the block. What it drops is left
	 * to the caller, so a block stays from which that would fall into water or lava right below.
	 */
	public static Ready ready(LocalPlayer player, BlockPos pos) {
		return ready(player, pos, ToolWish.ANY);
	}

	/** The same with a tool as the AI wants it. */
	public static Ready ready(LocalPlayer player, BlockPos pos, ToolWish wish) {
		ToolResult impossible = impossible(player, pos, true, wish);
		return impossible != null ? Ready.answered(impossible) : Ready.to(Break.of(player, pos, true, wish));
	}

	/** Why the block may not or cannot be broken now, or null. */
	private static ToolResult impossible(LocalPlayer player, BlockPos pos, boolean careful, ToolWish wish) {
		ToolResult refused = refusal(player, pos, careful, wish);
		if (refused != null || Tools.ticks(player, player.level().getBlockState(pos), pos, wish).isPresent()) return refused;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "it would take longer than " + BreakProgress.MAX_SECONDS + " seconds with the best "
				+ (wish.isAny() ? "tool you carry" : "tool of those you have chosen"),
			"when you are in water or in the air, stand on a floor with your head above water and call it again; otherwise get a better tool first");
	}

	/**
	 * Breaking one block. The player stands still, or falls when it was the floor: the input presses nothing.
	 *
	 * @param stood   whether the player stood on a block at the start, or what they ride did
	 * @param careful as for {@link BlockSurroundings#of}
	 * @param wish    with what, which holds until the block is gone
	 * @param lost    what the AI is told when the block drops nothing for want of a tool, or null. Looked up at the start, because the tool can break with the
	 *                block. Cost: it is wrong when the player gets hold of a better tool while they hit the block
	 */
	private record Break(LocalPlayer player, BlockPos pos, BlockState state, BreakProgress progress, ItemsAround around, boolean stood, boolean careful,
			ToolWish wish, String lost, Aftermath aftermath, ClientInput input) implements Dropping {
		/** For a block of which nothing says that it is {@link #impossible}. */
		static Break of(LocalPlayer player, BlockPos pos, boolean careful, ToolWish wish) {
			((AttackKey) Minecraft.getInstance()).wayfarer$forget();
			BlockState state = player.level().getBlockState(pos);
			return new Break(player, pos, state, new BreakProgress(Tools.ticks(player, state, pos, wish).orElseThrow()),
				new ItemsAround(player.level(), pos, BlockSurroundings.goesWith(player.level(), pos)), BlockSurroundings.stands(player), careful,
				wish, Tools.lost(player, state, pos, wish), new Aftermath(), new RestInput());
		}

		@Override
		public String doing() {
			return "breaking " + name();
		}

		@Override
		public Phrase title() {
			return HudText.BREAKING.of(Names.of(state));
		}

		@Override
		public Work work() {
			return aftermath.begun() ? null : Work.digging(pos);
		}

		@Override
		public AABB area() {
			return around.area();
		}

		@Override
		public boolean spares(ItemStack stack) {
			return !Tools.isTool(stack);
		}

		@Override
		public int maxTicks() {
			return progress.maxTicks() + Drops.MAX_TICKS;
		}

		@Override
		public ToolResult tick() {
			if (aftermath.begun()) return watch();
			if (replaced()) return notBroken("the block turned into " + BlockSurroundings.id(player.level().getBlockState(pos)));
			if (progress.hitting() && !gone()) {
				ToolResult refused = refusal(player, pos, careful, wish);
				if (refused != null) return refused;
			}
			return switch (goOn()) {
				case HITTING -> {
					AttackKey key = (AttackKey) Minecraft.getInstance();
					boolean inHand = Hand.hold(player, Tools.best(player, state, pos, wish).slot());
					player.lookAt(EntityAnchorArgument.Anchor.EYES, Sight.of(player, pos).aim());
					// With something else, the block could drop nothing.
					if (inHand) key.wayfarer$attack(pos);
					else key.wayfarer$forget();
					yield null;
				}
				case CONFIRMING -> null;
				case BROKEN -> watch();
				case BLOCKED -> notBroken(Hand.busyWithIt(player) != null ? Hand.busyWithIt(player)
					: inFront());
				case TOO_LONG -> tooLong();
				case PUT_BACK -> notBroken("the server put " + name() + " back; it may not allow breaking blocks here");
				case UNCONFIRMED -> notBroken("the server did not answer whether " + name() + " is broken");
			};
		}

		private String inFront() {
			String who = OtherPlayers.at(player, pos);
			return who == null ? "something is in front of " + name() + ", such as a mob" : who + " is in front of " + name();
		}

		private ToolResult tooLong() {
			String reason = name() + " was not broken after " + BreakProgress.MAX_SECONDS + " seconds";
			if (!progress.hasLeftOff()) return notBroken(reason);
			return ToolResult.error(ErrorCode.NOT_BROKEN, reason + ", because you had to dodge what attacks you, and each time the block was whole again",
				"kill what attacks you, or put blocks between it and you, then call break_block again");
		}

		@Override
		public void afterAnAside() {
			progress.leaveOff();
		}

		private boolean gone() {
			return !player.level().getBlockState(pos).is(state.getBlock());
		}

		/** Whether another block has come to the place before this one was broken. Ice becomes water when it breaks. */
		private boolean replaced() {
			return progress.hitting() && gone() && !BlockSurroundings.nothing(player.level(), pos);
		}

		private BreakProgress.State goOn() {
			AttackKey key = (AttackKey) Minecraft.getInstance();
			BlockChanges changes = (BlockChanges) player.level();
			return progress.tick(key.wayfarer$attacked(), key.wayfarer$broke(), gone(), changes.wayfarer$lastSent(), changes.wayfarer$acknowledged());
		}

		/** Answers once nothing more comes off or down with it, and the player stands on the ground again, or when that takes too long. */
		private ToolResult watch() {
			boolean falling = stood && !BlockSurroundings.stands(player);
			return around.alone() && !falling || aftermath.over(around.moreToCome(), falling) ? broken() : null;
		}

		private ToolResult broken() {
			return ToolResult.ok(Kv.of("OK").put("broke", BlockSurroundings.id(state)).put("pos", BlockSurroundings.text(pos)).quote("lost", lost));
		}

		/**
		 * Once the block is gone, the reply says so. Once the server has been told that it is, it breaks it all the same, so the reply says that too.
		 */
		@Override
		public ToolResult interrupted(Interruption why) {
			if (aftermath.begun()) return broken();
			if (replaced()) return why.reply(doing(), ErrorCode.NOT_BROKEN);
			BreakProgress.State state = goOn();
			return state == BreakProgress.State.BROKEN ? broken() : why.reply(BreakProgress.soFar(doing(), state), ErrorCode.NOT_BROKEN);
		}

		private String name() {
			return BlockSurroundings.id(state) + " at " + BlockSurroundings.text(pos);
		}

		private static ToolResult notBroken(String reason) {
			return ToolResult.error(ErrorCode.NOT_BROKEN, reason);
		}
	}

	/**
	 * Why the block cannot be hit now, or null.
	 *
	 * @param careful as for {@link BlockSurroundings#of}
	 */
	private static ToolResult refusal(LocalPlayer player, BlockPos pos, boolean careful, ToolWish wish) {
		Sight sight = Sight.of(player, pos);
		boolean nothing = BlockSurroundings.nothing(player.level(), pos);
		ToolResult obstacle = sight.obstacle(player, pos, !nothing);
		if (obstacle != null) return obstacle;
		BlockState state = player.level().getBlockState(pos);
		if (nothing) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no block at " + BlockSurroundings.text(pos)
				+ (state.isAir() ? "" : ", only " + BlockSurroundings.id(state)),
				"call inspect_area around it to see which block is where");
		}
		ToolResult untouchable = sight.untouchable(player, pos);
		if (untouchable != null) return untouchable;
		BreakRules.Block surroundings = BlockSurroundings.of(player, pos, careful);
		String rule = BreakRules.refusal(surroundings);
		if (rule != null) return ToolResult.error(ErrorCode.NOT_ALLOWED, rule, BreakRules.hint(surroundings));
		if (Tools.best(player, state, pos, ToolWish.ANY) == null) {
			// Vanilla: what has a negative destroy speed, such as bedrock, never breaks (BlockBehaviour.getDestroyProgress).
			boolean never = state.getDestroySpeed(player.level(), pos) < 0;
			return ToolResult.error(ErrorCode.NOT_ALLOWED, "nothing you carry can break " + BlockSurroundings.id(state),
				never ? null : "call drop with one kind of item that you can spare, so that an inventory slot is empty, then call it again");
		}
		return Tools.refusal(player, state, pos, wish);
	}
}
