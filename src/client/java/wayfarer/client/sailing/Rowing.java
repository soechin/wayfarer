package wayfarer.client.sailing;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import wayfarer.client.control.Action;
import wayfarer.client.control.WalkInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.sailing.Boat;
import wayfarer.core.sailing.Helmsman;
import wayfarer.core.sailing.RowProgress;
import wayfarer.core.sailing.Voyage;

import java.util.stream.Stream;

/**
 * Rows the boat in which the player sits along a {@link Voyage}, and looks for the way again where more of the world has been loaded or where something has got into it.
 * It does not end a part of the way where somebody shoots at them, because they would lie still there until the next call. Client thread only.
 */
final class Rowing implements Action {
	/** Design choice: how near to where the way is known it is looked for again, in blocks. Derived: a boat needs 2 seconds for that, and glides 4 blocks. Cost: several searches there. */
	private static final double SOON = 16;

	private final LocalPlayer player;
	private final AbstractBoat boat;
	private final WaysOver ways;
	private final RowProgress progress;
	private final WalkInput input = new WalkInput();
	private Voyage voyage;
	private Helmsman helmsman;
	/** What the player has pressed last. */
	private Keys pressed = Keys.NONE;
	private double rowed;
	private int ticks;
	private boolean windsUp;
	/** For how many ticks the boat has lain where nobody knows how it goes on. */
	private int waited;

	/** @param before for how many ticks the call has gone on already */
	Rowing(LocalPlayer player, AbstractBoat boat, WaysOver ways, Voyage voyage, int before) {
		this.player = player;
		this.boat = boat;
		this.ways = ways;
		progress = new RowProgress(before);
		take(voyage, Voyage.FARTHEST);
	}

	/** @param most see {@link Voyage#part} */
	private void take(Voyage found, double most) {
		voyage = found.part(ways.goal(), most, ways.before());
		helmsman = new Helmsman(voyage);
		progress.changesTo(helmsman.left(Boats.read(boat)));
	}

	/** Which way to look to get out onto the shore, or null when the boat is at none. */
	Float yawAshore() {
		return voyage.end() == Voyage.End.SHORE ? (float) helmsman.yawAshore(Boats.read(boat)) : null;
	}

	/** The place on the shore onto which they get out there. */
	Pos shore() {
		return voyage.shore();
	}

	/** Whether the boat is at the target, which is on the water. */
	boolean isThere() {
		return voyage.end() == Voyage.End.THERE && helmsman.isThere(Boats.read(boat));
	}

	/** Whether the player gets away from whoever attacks them just by rowing on. At the shore they do not, where a creeper would wait for them. */
	boolean getsAway() {
		return !progress.isHeldUp() && !helmsman.pushes();
	}

	@Override
	public String doing() {
		return "sailing to " + Walking.text(ways.goal());
	}

	@Override
	public Phrase title() {
		return HudText.SAILING.of(Walking.text(ways.goal()));
	}

	@Override
	public Goal toward() {
		return ways.goal();
	}

	@Override
	public Way way() {
		Boat now = Boats.read(boat);
		Stream<Way.Spot> ahead = voyage.corners().stream().skip(helmsman.toward()).map(this::spot);
		int left = (int) Math.ceil(helmsman.left(now));
		return new Way(Stream.concat(Stream.of(new Way.Spot(now.x(), boat.getY(), now.z())), ahead).toList(), spot(voyage.last()), (int) rowed, (int) rowed + left);
	}

	private Way.Spot spot(Pos corner) {
		return new Way.Spot(corner.x(), boat.getY(), corner.z());
	}

	@Override
	public ClientInput input() {
		return input;
	}

	@Override
	public int maxTicks() {
		return WaitLimits.LONGEST_CALL;
	}

	/** The player has pressed nothing meanwhile, and the boat has glided on. */
	@Override
	public void afterAnAside() {
		pressed = Keys.NONE;
	}

	/** The boat stays where it is by then, as at the end of a call, or where nobody shoots at them any more. */
	void windUp() {
		windsUp = true;
	}

	@Override
	public ToolResult tick() {
		if (boat.isRemoved()) return stuck("your boat is gone, such as broken; you are at " + here(), "call goto, which swims to the shore when you are in the water");
		if (player.getVehicle() != boat) return stuck("something took you out of the boat; you are at " + here() + ", and it floats at " + BlockSurroundings.text(boat.blockPosition()), null);
		ticks++;
		Boat now = Boats.read(boat);
		rowed += now.speed();
		if (ticks % WaitLimits.SECOND == 0 && helmsman.left(now) <= SOON) {
			if (voyage.end() == Voyage.End.ONWARD) lookOn(Voyage.FARTHEST - rowed);
			else if (voyage.end() == Voyage.End.PART && ways.isUnderFire()) lookOn(2 * SOON);
		}
		if (isOver(now)) return ToolResult.ok("rowed");
		if (windsUp && !ways.isUnderFire()) return cutShort();
		return switch (progress.tick(helmsman.left(now))) {
			case ROW -> row(now);
			case LOOK_AGAIN -> lookAgain();
			case STUCK -> stuck("the boat gets no farther; you sit in it at " + here(), null);
			case TOO_LATE -> cutShort();
		};
	}

	private ToolResult cutShort() {
		voyage = voyage.cutShort();
		return ToolResult.ok("rowed");
	}

	private boolean isOver(Boat now) {
		if (voyage.shore() != null) return helmsman.isAshore(now);
		return helmsman.isThere(now) && (voyage.end() != Voyage.End.ONWARD || ++waited >= WaitLimits.BLOCKED);
	}

	private ToolResult row(Boat now) {
		Keys next = helmsman.next(now, pressed, ways.waters(boat));
		if (next == null && progress.isOffTheWay()) return lookAgain();
		press(next == null ? Keys.NONE : next);
		return null;
	}

	private void press(Keys keys) {
		pressed = keys;
		input.set(keys, false, false);
	}

	/**
	 * Goes on where the way was not known before, if it is now, or where the call would have ended.
	 *
	 * @param most see {@link Voyage#part}
	 */
	private void lookOn(double most) {
		Voyage found = ways.afloat(boat);
		if (found == null) return;
		if (found.end() != Voyage.End.ONWARD || !found.last().equals(voyage.last())) waited = 0;
		take(found, most);
	}

	private ToolResult lookAgain() {
		press(Keys.NONE);
		Voyage found = ways.afloat(boat);
		if (found == null) return stuck("no way over the water leads on from here any more; you sit in the boat at " + here(), null);
		take(found, Voyage.FARTHEST - rowed);
		return null;
	}

	private String here() {
		return BlockSurroundings.text(player.blockPosition());
	}

	private static ToolResult stuck(String reason, String next) {
		return next == null ? ToolResult.error(ErrorCode.STUCK, reason) : ToolResult.error(ErrorCode.STUCK, reason, next);
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK);
	}
}
