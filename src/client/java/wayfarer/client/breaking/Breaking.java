package wayfarer.client.breaking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Hand;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.world.ArrivingItem;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.ItemsAround;
import wayfarer.client.world.Names;
import wayfarer.client.world.Sight;
import wayfarer.core.breaking.BreakProgress;
import wayfarer.core.breaking.BreakRules;
import wayfarer.core.breaking.Drops;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.items.Gain;
import wayfarer.core.observe.ItemList;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.Section;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.Future;

/** Breaks blocks the player can see and reach, one {@link Break} at a time. Client thread only. */
public final class Breaking {
	private final PlayerControl control;

	public Breaking(PlayerControl control) {
		this.control = control;
	}

	/** Checks whether the block may and can be broken, and starts breaking it until {@code cancelled} is done. */
	public Started start(BlockPos pos, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableTo("break");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		return control.start(player, ready(player, pos, true), cancelled);
	}

	/**
	 * Checks whether the block may and can be broken.
	 *
	 * @param named whether the AI has named this very block. Then the reply tells what it drops, which takes until that lies on the ground, and water
	 *              or lava right below does not keep it there. Otherwise the action ends as soon as nothing more comes off or down because of the block.
	 */
	public static Ready ready(LocalPlayer player, BlockPos pos, boolean named) {
		ToolResult refused = refusal(player, pos, !named);
		if (refused != null) return Ready.answered(refused);
		BlockState state = player.level().getBlockState(pos);
		OptionalInt ticks = Tools.ticks(player, state, pos);
		if (ticks.isEmpty()) {
			return Ready.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "it would take longer than " + BreakProgress.MAX_SECONDS
				+ " seconds with the best tool you carry", "when you are in water or in the air, stand on a floor with your head above water and call it again; otherwise get a better tool first"));
		}
		((AttackKey) Minecraft.getInstance()).wayfarer$forget();
		return Ready.to(new Break(player, player.blockPosition(), pos, state, new BreakProgress(ticks.getAsInt()),
			new ItemsAround(player.level(), pos, BlockSurroundings.goesWith(player.level(), pos)), BlockSurroundings.stands(player), named,
			new Drops(), ArrivingItem.inventory(player), new RestInput()));
	}

	/**
	 * Breaking one block, and then a look at what it drops. The player stands still, or falls when it was the floor: the input
	 * presses nothing.
	 *
	 * @param from       where the player was at the start
	 * @param stood      whether they stood on a block then, or what they ride did
	 * @param named      as for {@link #ready}
	 * @param had        what the player carried then
	 */
	private record Break(LocalPlayer player, BlockPos from, BlockPos pos, BlockState state, BreakProgress progress, ItemsAround around,
			boolean stood, boolean named, Drops drops, List<ItemList.Item> had, ClientInput input) implements Action {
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
			return drops.watching() ? null : Work.digging(pos);
		}

		@Override
		public int maxTicks() {
			return progress.maxTicks() + Drops.MAX_TICKS;
		}

		@Override
		public ToolResult tick() {
			if (drops.watching()) return watch();
			if (replaced()) return notBroken("the block turned into " + BlockSurroundings.id(player.level().getBlockState(pos)));
			if (progress.hitting() && !gone()) {
				ToolResult refused = refusal(player, pos, !named);
				if (refused != null) return refused;
			}
			return switch (goOn()) {
				case HITTING -> {
					AttackKey key = (AttackKey) Minecraft.getInstance();
					drops.before(around.items());
					boolean inHand = Hand.hold(player, Tools.best(player, state, pos).slot());
					player.lookAt(EntityAnchorArgument.Anchor.EYES, Sight.of(player, pos).aim());
					// With something else, the block could drop nothing.
					if (inHand) key.wayfarer$attack(pos);
					else key.wayfarer$forget();
					yield null;
				}
				case CONFIRMING -> null;
				case BROKEN -> watch();
				case BLOCKED -> notBroken(Hand.busyWithIt(player) != null ? Hand.busyWithIt(player)
					: "something is in front of " + name() + ", such as a mob");
				case TOO_LONG -> notBroken(name() + " was not broken after " + BreakProgress.MAX_SECONDS + " seconds");
				case PUT_BACK -> notBroken("the server put " + name() + " back; it may not allow breaking blocks here");
				case UNCONFIRMED -> notBroken("the server did not answer whether " + name() + " is broken");
			};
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

		/** Answers once what it dropped lies on the ground, and the player stands on it again, or when that takes too long. */
		private ToolResult watch() {
			boolean falling = stood && !BlockSurroundings.stands(player);
			if (!named && around.alone() && !falling) return broken();
			return drops.watch(named ? around.items() : List.of(), around.moreToCome(), falling) ? broken() : null;
		}

		private ToolResult broken() {
			List<String> lines = drops.lines(kind -> Gain.of(kind, had, ArrivingItem.inventory(player)));
			BlockPos now = player.blockPosition();
			return ToolResult.ok(Kv.of("OK").put("broke", BlockSurroundings.id(state)).put("pos", BlockSurroundings.text(pos))
				.put("you", now.equals(from) ? null : BlockSurroundings.text(now)) + "\n"
				+ Section.of(Kv.of("drops").put("none", lines.isEmpty() ? true : null), lines));
		}

		/**
		 * Once the block is gone, the reply says so, with what it has dropped so far. Once the server has been told that it is, it breaks it
		 * all the same, so the reply says that too.
		 */
		@Override
		public ToolResult interrupted(Interruption why) {
			if (drops.watching()) return broken();
			if (replaced()) return why.reply(doing(), ErrorCode.NOT_BROKEN);
			BreakProgress.State state = goOn();
			if (state != BreakProgress.State.BROKEN) return why.reply(BreakProgress.soFar(doing(), state), ErrorCode.NOT_BROKEN);
			watch();
			return broken();
		}

		private String name() {
			return BlockSurroundings.id(state) + " at " + BlockSurroundings.text(pos);
		}

		private static ToolResult notBroken(String reason) {
			return ToolResult.error(ErrorCode.NOT_BROKEN, reason);
		}
	}

	/**
	 * Why the block cannot be hit now, or null. What the player cannot see comes first, so that no answer tells what is
	 * hidden behind other blocks.
	 *
	 * @param careful as for {@link BlockSurroundings#of}
	 */
	private static ToolResult refusal(LocalPlayer player, BlockPos pos, boolean careful) {
		Sight sight = Sight.of(player, pos);
		ToolResult obstacle = sight.obstacle(player, pos);
		if (obstacle != null) return obstacle;
		BlockState state = player.level().getBlockState(pos);
		if (BlockSurroundings.nothing(player.level(), pos)) {
			return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no block at " + BlockSurroundings.text(pos)
				+ (state.isAir() ? "" : ", only " + BlockSurroundings.id(state)),
				"call inspect_area around it to see which block is where");
		}
		ToolResult untouchable = sight.untouchable(player, pos);
		if (untouchable != null) return untouchable;
		BreakRules.Block surroundings = BlockSurroundings.of(player, pos, careful);
		String rule = BreakRules.refusal(surroundings);
		if (rule != null) return ToolResult.error(ErrorCode.NOT_ALLOWED, rule, BreakRules.hint(surroundings));
		if (Tools.best(player, state, pos) == null) {
			// Vanilla: what has a negative destroy speed, such as bedrock, never breaks (BlockBehaviour.getDestroyProgress).
			boolean never = state.getDestroySpeed(player.level(), pos) < 0;
			return ToolResult.error(ErrorCode.NOT_ALLOWED, "nothing you carry can break " + BlockSurroundings.id(state),
				never ? null : "call drop with one kind of item that you can spare, so that an inventory slot is empty, then call it again");
		}
		return null;
	}
}
