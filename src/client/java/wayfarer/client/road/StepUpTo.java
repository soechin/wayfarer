package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.Action;
import wayfarer.client.control.RestInput;
import wayfarer.client.control.SneakInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Imagined;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Closer;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.function.BooleanSupplier;

/**
 * A step up to something that the player does not get at where they stand, as past what is in front of their eyes there: they sneak toward it as far as they get
 * without leaving the block that they stand on, and stand up again. In the middle of a nether portal, for example, the crosshair meets nothing but the portal,
 * wherever they look (vanilla {@code NetherPortalBlock.SHAPES}: a pane 4/16 thick). Client thread only.
 */
public final class StepUpTo implements Action {
	private final LocalPlayer player;
	private final Pos place;
	private final Vec3 target;
	private final SneakInput sneaking = new SneakInput();
	private final ClientInput standing = new RestInput();
	private boolean there;
	private int ticks;

	private StepUpTo(LocalPlayer player, Pos place, Vec3 target) {
		this.player = player;
		this.place = place;
		this.target = target;
	}

	/**
	 * The step up to {@code target}, or null when the player is as close already, does not stand in a place, or it does not help.
	 *
	 * @param works whether they get at it where they stand
	 */
	public static StepUpTo ifItHelps(LocalPlayer player, Grid grid, Vec3 target, BooleanSupplier works) {
		Pos place = Walking.place(player, grid);
		if (!player.onGround() || !grid.holds(place, player.getY()) || Closer.isThere(PlayerMotion.of(player), place, target.x, target.z)) return null;
		Vec3 end = new Vec3(Closer.closest(place.x(), target.x), player.getY(), Closer.closest(place.z(), target.z));
		return Imagined.ask(player, end, works::getAsBoolean) ? new StepUpTo(player, place, target) : null;
	}

	@Override
	public ClientInput input() {
		return there ? standing : sneaking;
	}

	@Override
	public String doing() {
		return "stepping closer";
	}

	@Override
	public Phrase title() {
		return HudText.WALKING.of(BlockSurroundings.text(BlockPos.containing(target)));
	}

	@Override
	public int maxTicks() {
		return WaitLimits.BLOCKED;
	}

	/** {@inheritDoc} It also ends when the time is up, as for a player whom something holds back. */
	@Override
	public ToolResult tick() {
		Motion motion = PlayerMotion.of(player);
		there |= Closer.isThere(motion, place, target.x, target.z);
		// On ground that burns they go on sneaking.
		boolean up = there && (player.getPose() == Pose.STANDING || RestInput.burns(player));
		if (up || ++ticks >= maxTicks()) return ToolResult.ok("OK");
		if (there) return null;
		float yaw = Closer.yaw(motion, place, target.x, target.z);
		if (!Float.isNaN(yaw)) player.setYRot(yaw);
		// Before they sneak, one tick would take them farther than there is room for.
		sneaking.walk(Float.isNaN(yaw) || !player.isShiftKeyDown() ? Keys.NONE : Keys.FORWARD);
		return null;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK);
	}
}
