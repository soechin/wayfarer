package wayfarer.client.sleeping;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.StrawBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.BlockClick;
import wayfarer.client.control.Hindrance;
import wayfarer.client.control.MouseHold;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.RestInput;
import wayfarer.client.world.SleepMessage;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.DayTime;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.sleeping.SleepProgress;
import wayfarer.core.sleeping.SleepRules;
import wayfarer.core.sleeping.SleepRules.Bed;
import wayfarer.core.sleeping.SleepRules.Refusal;
import wayfarer.core.sleeping.SleepRules.Sleepers;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;

/** Sleeps in a bed until the morning, or makes it the spawn by day, one {@link Rest} at a time. Client thread only. */
public final class Sleeping {
	/**
	 * What the messages of the server mean, by their translation keys, because the text depends on the language. Vanilla: the last two are
	 * literals in {@code AbstractBedBlock.useWithoutItem} and {@code ServerPlayer.startSleepInBed}.
	 */
	private static final Map<String, Refusal> MEANING = Map.of(
		key(BedSleepingProblem.TOO_FAR_AWAY.message()), Refusal.TOO_FAR,
		key(BedSleepingProblem.OBSTRUCTED.message()), Refusal.COVERED,
		key(BedRule.CAN_SLEEP_WHEN_DARK.asProblem().message()), Refusal.DAY,
		key(BedSleepingProblem.NOT_SAFE.message()), Refusal.MONSTERS,
		"block.minecraft.bed.occupied", Refusal.OCCUPIED,
		"sleep.not_possible", Refusal.NIGHT_STAYS);

	private final PlayerControl control;
	/** What the server has said last about sleeping, or null. */
	private Refusal said;
	/** How many sleep by now, or null when it has not said so. */
	private Sleepers sleepers;

	public Sleeping(PlayerControl control) {
		this.control = control;
		ClientReceiveMessageEvents.GAME.register((message, _) -> {
			Refusal meant = MEANING.get(key(message));
			if (meant != null) said = meant;
			Sleepers now = SleepMessage.sleepers(message);
			if (now != null) sleepers = now;
		});
	}

	/** Empty for a message that is not translated. */
	private static String key(Component message) {
		return message.getContents() instanceof TranslatableContents translated ? translated.getKey() : "";
	}

	/** Checks whether there is a bed that the player can use, and lies down in it until {@code cancelled} is done. */
	public Started start(BlockPos pos, Future<?> cancelled) {
		ToolResult unavailable = control.unavailableToSpectators("sleep");
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		Started refused = Started.refused(() -> hindrance(player, pos));
		return refused != null ? refused : control.start(player, new Rest(player, pos), cancelled);
	}

	/** Why the player does not lie down in the bed there from where they stand, or null. */
	private static Hindrance hindrance(LocalPlayer player, BlockPos pos) {
		BlockState there = player.level().getBlockState(pos);
		boolean isBed = there.getBlock() instanceof AbstractBedBlock;
		ToolResult impossible = BlockClick.impossible(player, pos, "bed", isBed);
		if (impossible != null) return Hindrance.of(player, pos, isBed, impossible);
		// Vanilla: a click destroys beds in the nether and the end, but only in singleplayer does the client know that (EnvironmentAttributes.BED_RULE
		// is not synced, DimensionType.NETWORK_CODEC). Cost: beds in the dimensions of other mods are refused, too.
		ResourceKey<Level> dimension = player.level().dimension();
		if (!dimension.equals(Level.OVERWORLD)) {
			return Hindrance.anywhere(SleepRules.destroyed(there.getBlock() instanceof StrawBedBlock, dimension.identifier().toString(),
				dimension.equals(Level.NETHER) || dimension.equals(Level.END)));
		}
		Bed bed = Beds.read(player, pos);
		// The server throws a villager out of the bed and says nothing, so this is asked before the click.
		if (there.getValue(AbstractBedBlock.OCCUPIED)) return Hindrance.anywhere(refused(player, pos, Refusal.OCCUPIED, bed));
		// The bed must be nearer than for a click, by day, too.
		return Beds.isBeside(player, pos) ? null : new Hindrance(refused(player, pos, Refusal.TOO_FAR, bed), List.of(pos), true);
	}

	private static ToolResult refused(LocalPlayer player, BlockPos pos, Refusal refusal, Bed bed) {
		return SleepRules.refused(refusal, bed, () -> Beds.nearestFree(player, pos));
	}

	/** One click on a bed, and the night after it. */
	private final class Rest implements Action {
		private final LocalPlayer player;
		private final BlockPos pos;
		/** How it was before the night, after which it can be gone. */
		private final Bed bed;
		private final long time;
		private final BlockClick click;
		private final SleepProgress progress = new SleepProgress();
		private final MouseHold mouse = new MouseHold();
		private final ClientInput input = new RestInput();

		Rest(LocalPlayer player, BlockPos pos) {
			this.player = player;
			this.pos = pos;
			this.bed = Beds.read(player, pos);
			this.time = time();
			this.click = new BlockClick(player, pos, "the bed", true);
		}

		private long time() {
			return player.level().getOverworldClockTime();
		}

		@Override
		public String doing() {
			return "sleeping in " + bed.name();
		}

		@Override
		public Phrase title() {
			return HudText.SLEEPING.of();
		}

		@Override
		public Work work() {
			return Work.using(pos);
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public int maxTicks() {
			return SleepProgress.MAX_TICKS;
		}

		@Override
		public ToolResult tick() {
			if (!click.clicked()) {
				said = null;
				sleepers = null;
			}
			return switch (progress.tick(click.clicked(), said, player.isSleeping(), sleepers != null && sleepers.areTooFew())) {
				case CLICKING -> {
					mouse.remember();
					click.click();
					yield null;
				}
				case WAITING -> null;
				case AWAKE -> {
					closeScreen();
					yield SleepRules.awake(bed, DayTime.daysOver(time()) > DayTime.daysOver(time), time() == time);
				}
				case REFUSED -> refused(player, pos, said, bedNow());
				case STILL_NIGHT -> {
					getUp();
					yield said == Refusal.NIGHT_STAYS ? refused(player, pos, said, bed) : SleepRules.stillNight(bed, sleepers);
				}
				case BLOCKED -> click.blocked(ErrorCode.NOT_SLEPT);
				case UNCONFIRMED -> {
					getUp();
					yield notSlept("the server did not answer the click on " + bed.name() + "; it may not allow it");
				}
			};
		}

		/** What is above it and which monsters are near can have changed since the call began. */
		private Bed bedNow() {
			return player.level().getBlockState(pos).getBlock() instanceof AbstractBedBlock ? Beds.read(player, pos) : bed;
		}

		private static ToolResult notSlept(String reason) {
			return ToolResult.error(ErrorCode.NOT_SLEPT, reason);
		}

		/** Leaves the bed. When the server has not let the player lie down yet, they get up as soon as it has. */
		private void getUp() {
			// What the button Leave Bed does (InBedChatScreen.sendWakeUp).
			player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SLEEPING));
			if (!player.isSleeping()) return;
			// And what the client does when the server answers (ClientPacketListener.handleAnimate), so that nothing is left to come after this.
			player.stopSleepInBed(false, false);
			closeScreen();
		}

		/** Closes the chat that vanilla opens in bed as it does when the player wakes up: a message that they have begun stays open. */
		private void closeScreen() {
			Minecraft mc = Minecraft.getInstance();
			if (mc.gui.screen() instanceof InBedChatScreen screen) screen.onPlayerWokeUp();
			if (mc.gui.screen() == null) mouse.restore();
		}

		/** Cost: before the server has answered the click, the player lies down for a moment all the same, and then the game takes the mouse. */
		@Override
		public ToolResult interrupted(Interruption why) {
			boolean stops = why == Interruption.PAUSED || why == Interruption.CANCELLED || why == Interruption.ATTACKED
				|| why == Interruption.IN_LAVA || why == Interruption.IN_BREATH;
			boolean lain = progress.hasLain() || player.isSleeping();
			if (stops && click.clicked() && Minecraft.getInstance().player == player) getUp();
			return why.reply(doing(), ErrorCode.NOT_SLEPT).adding(SleepRules.soFar(bed, click.clicked(), lain));
		}
	}
}
