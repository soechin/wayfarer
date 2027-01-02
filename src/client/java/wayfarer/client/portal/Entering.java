package wayfarer.client.portal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.control.Action;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Ready;
import wayfarer.client.control.RestInput;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.nav.WalkingOn;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.CauseOfDeath;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Way;
import wayfarer.core.observe.Coords;
import wayfarer.core.portal.PortalProgress;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

import java.util.concurrent.Future;

/** Walks into portals that are open and waits until they have taken the player away, one {@link Passage} at a time. Client thread only. */
public final class Entering {
	private static final String CALL_AGAIN = "call enter_portal again";

	private final PlayerControl control;

	public Entering(PlayerControl control) {
		this.control = control;
	}

	/**
	 * Checks whether {@code pos} is in an open portal that the player can walk into, and starts that until {@code cancelled} is done. For a player in
	 * the air it starts a {@link Landing} instead, because the way begins where they come down.
	 */
	public Started start(BlockPos pos, Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		BlockState portal = mc.level.getBlockState(pos);
		Grid grid = Walking.around(player, LevelGrid.intoPortal(player, portal));
		boolean open = portal.is(Blocks.NETHER_PORTAL) || portal.is(Blocks.END_PORTAL);
		// A place that is not loaded has no blocks yet. That there is no route to it says so.
		if (!open && grid.cell(pos.getX(), pos.getY(), pos.getZ()).kind() != Cell.Kind.UNLOADED) return Started.answered(noPortal(mc.level, pos));
		// Vanilla: whoever came through a portal has to be out of it for half a second first (Player.getDimensionChangingDelay). The client is
		// not told of that (Entity.portalCooldown).
		if (inNetherPortal(player)) {
			return Started.answered(ToolResult.error(ErrorCode.NOT_ALLOWED, "you are in a portal already", "when you have just come through it,"
				+ " leave it with goto, then call enter_portal; otherwise call get_status, because it takes you away after 4 seconds"));
		}
		Goal goal = Goal.at(BlockSurroundings.pos(lowest(mc.level, pos)));
		ToolResult unable = Walking.unable(player, Walking.place(player, grid), goal);
		if (unable != null) return Started.answered(unable);
		if (Landing.isNeeded(player)) return control.start(player, Landing.ready(player, doing(pos), HudText.ENTERING_PORTAL.of()), cancelled);
		Ready walk = WalkingOn.ready(player, () -> Walking.to(player, Walking.around(player, LevelGrid.intoPortal(player, portal)), goal, NextStep.from("a place beside the portal")));
		return walk.action() == null ? Started.answered(walk.answer()) : control.start(player, new Passage(player, pos, walk.action()), cancelled);
	}

	private static String doing(BlockPos pos) {
		return "going into the portal at " + BlockSurroundings.text(pos);
	}

	private static ToolResult noPortal(Level level, BlockPos pos) {
		return ToolResult.error(ErrorCode.INVALID_ARGUMENT, BlockSurroundings.name(level, pos) + " is no open nether_portal"
			+ " or end_portal", "call get_surroundings: it lists the portals near you. To open one, call use"
			+ " with flint_and_steel in an obsidian frame, or with ender_eye on an end_portal_frame");
	}

	/** The block of a nether portal that the player stands in, in the same column; an end portal is only one block high. */
	private static BlockPos lowest(Level level, BlockPos pos) {
		BlockPos lowest = pos;
		while (level.getBlockState(lowest.below()).is(Blocks.NETHER_PORTAL)) lowest = lowest.below();
		return lowest;
	}

	private static boolean inNetherPortal(LocalPlayer player) {
		return player.getInBlockState().is(Blocks.NETHER_PORTAL);
	}

	/** Whether the player has touched an end portal. Before that they stand over it for a moment, on the edge of what is around it. */
	private static boolean inEndPortal(LocalPlayer player) {
		BlockPos feet = player.blockPosition();
		BlockState state = player.level().getBlockState(feet);
		return state.is(Blocks.END_PORTAL) && player.getY() - feet.getY() < state.getShape(player.level(), feet).max(Direction.Axis.Y);
	}

	/** One way through a portal. On the other side there is a new player object. */
	private static final class Passage implements Action {
		private final LocalPlayer player;
		private final BlockPos pos;
		private final Action walk;
		private final PortalProgress progress = new PortalProgress();
		/** For when the player does not walk. */
		private final ClientInput rest = new RestInput();
		/** Whether the player is through with the walk, because they are in the portal. */
		private boolean entered;
		/** Whether that is an end portal, which they fall through while the server answers. */
		private boolean falls;

		Passage(LocalPlayer player, BlockPos pos, Action walk) {
			this.player = player;
			this.pos = pos;
			this.walk = walk;
		}

		@Override
		public String doing() {
			return Entering.doing(pos);
		}

		@Override
		public Phrase title() {
			return HudText.ENTERING_PORTAL.of();
		}

		@Override
		public Way way() {
			return entered ? null : walk.way();
		}

		@Override
		public ClientInput input() {
			return entered ? rest : walk.input();
		}

		@Override
		public void afterAnAside() {
			walk.afterAnAside();
		}

		@Override
		public int maxTicks() {
			return PortalProgress.maxTicks(walk.maxTicks());
		}

		/** On the other side it is over in a moment, and then it has worked. Whoever has died is back without going through. */
		@Override
		public boolean outlasts(Interruption why) {
			return why == Interruption.RESPAWNED && !CauseOfDeath.hasDied(player) || why == Interruption.ATTACKED && Minecraft.getInstance().player != player;
		}

		@Override
		public ToolResult tick() {
			Minecraft mc = Minecraft.getInstance();
			// Vanilla: when a player leaves the end for the first time, the server waits until they close the credits (ServerPlayer.showEndCredits).
			if (mc.gui.screen() instanceof WinScreen credits) credits.onClose();
			boolean away = mc.player != player;
			if (!away && !entered) {
				ToolResult stopped = walkOn();
				if (!entered) return stopped;
			}
			return switch (progress.tick(away, mc.player.connection.hasClientLoaded(), falls || inNetherPortal(player))) {
				case WAITING -> null;
				case THROUGH -> ToolResult.ok(Kv.of("OK").put("dim", mc.player.level().dimension().identifier()).put("pos", here(mc.player)));
				case NOT_LOADED -> ToolResult.error(ErrorCode.TIMEOUT, "the portal took you away, but the world around you has not loaded",
					"call get_status");
				case OUTSIDE -> ToolResult.error(ErrorCode.STUCK, "something moved you out of the portal, or it is gone; stopped at " + here(player),
					CALL_AGAIN);
				case NOT_TAKEN -> ToolResult.error(ErrorCode.TIMEOUT, "the portal did not take you away in "
					+ PortalProgress.TAKING / WaitLimits.SECOND + " seconds; this server may not allow it", "leave it with goto and call enter_portal again;"
					+ " when that fails too, tell the user");
			};
		}

		/** Walks until the player is in the portal; answers why the walk ended before, or null. */
		private ToolResult walkOn() {
			falls = inEndPortal(player);
			entered = falls;
			if (entered) return null;
			if (!progress.walksOn()) {
				return ToolResult.error(ErrorCode.STUCK, "the way to the portal at " + BlockSurroundings.text(pos) + " takes longer than one call; stopped at "
					+ here(player), CALL_AGAIN + " to go on from there");
			}
			ToolResult walked = walk.tick();
			if (walked == null) return null;
			entered = walked.ok();
			if (entered) return null;
			return walked.code() == ErrorCode.STUCK ? ToolResult.error(ErrorCode.STUCK, walked.reason(), CALL_AGAIN) : walked;
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return (why == Interruption.RESPAWNED ? Interruption.DIED : why).reply(doing(), ErrorCode.STUCK);
		}

		private static String here(LocalPlayer player) {
			return Coords.block(player.getX(), player.getY(), player.getZ());
		}
	}
}
