package wayfarer.client.respawning;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.world.CauseOfDeath;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.observe.Coords;
import wayfarer.core.respawning.DeathCause;
import wayfarer.core.respawning.DeathNews;
import wayfarer.core.respawning.RespawnProgress;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Brings a dead player back to life. Client thread only. */
public final class Respawning {
	private final PlayerControl control;
	private final DeathNews deaths;

	/** @param deaths forgets a death when the reply tells of it */
	public Respawning(PlayerControl control, DeathNews deaths) {
		this.control = control;
		this.deaths = deaths;
	}

	/** Checks whether the player is dead and may come back, and starts it until {@code cancelled} is done. */
	public Started start(Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		if (unavailable == null) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you are not dead", "call get_status to see where you are"));
		}
		if (unavailable.code() != ErrorCode.DEAD) return Started.answered(unavailable);
		Minecraft mc = Minecraft.getInstance();
		// Vanilla: the server turns the player into a spectator there (ServerGamePacketListenerImpl.handleClientCommand), who can do
		// nothing with these tools. Design choice: whether to look around like that is up to the player.
		if (mc.level.getLevelData().isHardcore()) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you cannot come back to life in a hardcore world",
				"ask the user what to do"));
		}
		DeathCause cause = ((CauseOfDeath) mc.player).wayfarer$causeOfDeath();
		// The dead do not move, so the keyboard stays.
		return control.start(mc.player, new Respawn(mc.player.input, new RespawnProgress(), cause, deaths), cancelled);
	}

	/**
	 * Coming back to life. The game makes a new player object for it, so the player is looked up in every tick.
	 *
	 * @param cause what killed the player, or null if the server has not told
	 */
	private record Respawn(ClientInput input, RespawnProgress progress, DeathCause cause, DeathNews deaths) implements Action {
		@Override
		public String doing() {
			return "respawning";
		}

		@Override
		public Phrase title() {
			return HudText.RESPAWNING.of();
		}

		/** A mob that attacks at once has to wait until the player can move. */
		@Override
		public boolean outlasts(Interruption why) {
			return why == Interruption.DIED || why == Interruption.RESPAWNED || why == Interruption.ATTACKED;
		}

		@Override
		public int maxTicks() {
			return RespawnProgress.MAX_TICKS;
		}

		@Override
		public ToolResult tick() {
			LocalPlayer player = Minecraft.getInstance().player;
			return switch (progress.tick(!player.isDeadOrDying(), player.connection.hasClientLoaded())) {
				case ASKING -> {
					// What the button of the death screen does (DeathScreen.init). The game closes that screen when the server answers.
					player.respawn();
					yield null;
				}
				case WAITING -> null;
				case DONE -> respawned(player);
				case DIED_AGAIN -> ToolResult.error(ErrorCode.DEAD, "you came back to life, but died again");
				case NOT_LOADED -> ToolResult.error(ErrorCode.TIMEOUT, "you are alive again, but the world around you has not loaded",
					"call get_status");
				case UNCONFIRMED -> ToolResult.error(ErrorCode.DEAD, "you are still dead, because the server did not answer");
			};
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return why.reply(doing(), ErrorCode.DEAD);
		}

		private ToolResult respawned(LocalPlayer player) {
			deaths.forget();
			Kv reply = Kv.of("OK")
				.put("dim", player.level().dimension().identifier())
				.put("pos", Coords.block(player.getX(), player.getY(), player.getZ()));
			player.getLastDeathLocation().ifPresent(died -> reply
				.put("died_dim", died.dimension().identifier())
				.put("died_pos", Coords.block(died.pos().getX(), died.pos().getY(), died.pos().getZ())));
			DeathCause known = cause == null ? new DeathCause(null, null) : cause;
			return ToolResult.ok(reply.put("died_of", known.of()).put("killer", known.killer()).quote("hint", known.next("died_pos", "died_dim")));
		}
	}
}
