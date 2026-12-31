package wayfarer.client.sailing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import wayfarer.client.control.PlayerControl;
import wayfarer.client.control.PlayerControl.Started;
import wayfarer.client.control.Riding;
import wayfarer.client.nav.Landing;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.Carried;
import wayfarer.core.hud.HudText;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.sailing.Voyage;

import java.util.concurrent.Future;
import java.util.function.Predicate;

/** Takes the player over water in their boat, one {@link Trip} at a time. Client thread only. */
public final class Sailing {
	/** The hint for one whose boat floats where they do not get to it, before what it says to one who has none. */
	private static final String BESIDE_IT = "when there is land right beside that boat, call goto there, then call it again; when there is none, ";

	private final PlayerControl control;
	private final Predicate<LocalPlayer> underFire;
	private final OwnBoat own = new OwnBoat();

	/** @param underFire whether something hurts the player where they are that they do not get to, such as a guardian below them */
	public Sailing(PlayerControl control, Predicate<LocalPlayer> underFire) {
		this.control = control;
		this.underFire = underFire;
	}

	/**
	 * Finds a way over the water toward {@code goal} and starts to take it until {@code cancelled} is done. For a player in the air it starts a {@link Landing}
	 * instead, because the way to the water begins where they come down.
	 */
	public Started start(Goal goal, Future<?> cancelled) {
		ToolResult unavailable = control.unavailable();
		if (unavailable != null) return Started.answered(unavailable);
		LocalPlayer player = Minecraft.getInstance().player;
		AbstractBoat boat = Riding.boat(player);
		ToolResult unable = boat == null ? Walking.unable(player) : null;
		if (unable == null) unable = Walking.beyondBorder(player, goal);
		if (unable != null) return Started.answered(unable);
		WaysOver ways = WaysOver.of(player, goal, underFire);
		if (boat != null) return seated(player, boat, ways, cancelled);
		if (Landing.isNeeded(player)) {
			return control.start(player, Landing.ready(player, "sailing to " + Walking.text(goal), HudText.SAILING.of(Walking.text(goal))), cancelled);
		}
		return onFoot(player, ways, cancelled);
	}

	private Started seated(LocalPlayer player, AbstractBoat boat, WaysOver ways, Future<?> cancelled) {
		Voyage voyage = ways.afloat(boat);
		if (voyage != null) return control.start(player, Trip.in(player, ways, own, boat, voyage), cancelled);
		if (!ways.floats(boat)) return control.start(player, Trip.out(player, ways, own, boat), cancelled);
		return Started.answered(ToolResult.error(ErrorCode.NO_PATH, "you sit in a boat, and no shore was found where you can get out of it: the ground there has to be at most"
			+ " as high as the water, with 2 blocks of room above it", "break_block the top of a bank within your reach, down to the height of the water, then call it again; when none is within your reach, call it with x and z of water beside one first"));
	}

	private Started onFoot(LocalPlayer player, WaysOver ways, Future<?> cancelled) {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		if (!grid.standable(place) && !grid.swims(place)) return Started.answered(Walking.notStanding(player, ""));
		int slot = Carried.slot(player, Boats::isBoat);
		AbstractBoat floating = own.near(player);
		String noUse = "";
		String next = "";
		// One in which a mob has sat down has room for them as a rule, but the one that they carry is the better one then.
		if (floating != null && (slot < 0 || !floating.isVehicle())) {
			WaysOver.OnFoot found = ways.onFoot(grid, place, floating);
			if (found.voyage() != null && Boats.hasSeat(floating, player)) return control.start(player, Trip.in(player, ways, own, floating, found.voyage()), cancelled);
			String why = found.beside() == null ? "you do not get to it from here" : Boats.whyLeft(player, floating, true);
			// They need it no more, as when something came in between before they could take it along.
			if (why == null) return control.start(player, Trip.back(player, ways, own, floating, found.beside()), cancelled);
			noUse = ", and your " + Boats.name(floating) + " is of no use: " + why;
			if (found.beside() == null) next = BESIDE_IT;
		}
		if (slot < 0) return Started.answered(ToolResult.error(ErrorCode.NO_ITEM, "you carry no boat" + noUse, next + "call craft for one, such as oak_boat, then call it again"));
		Item item = player.getInventory().getItem(slot).getItem();
		WaysOver.OnFoot found = ways.onFoot(grid, place, item);
		if (found.voyage() == null) return Started.answered(none(ways.goal(), found.beside() != null));
		return control.start(player, Trip.with(player, ways, own, new Launching(player, item, found.voyage().start().corner()), found.voyage()), cancelled);
	}

	private static ToolResult none(Goal goal, boolean water) {
		if (!water) return ToolResult.error(ErrorCode.NO_PATH, "no water was found that you can walk to and that carries a boat: it needs still water 2 blocks wide with nothing"
			+ " on it such as a lily_pad or a mob, and a place to stand beside it that is at most 1 block higher and where nothing such as sugar_cane is in front of you",
			"call goto to a place beside such water, then call it again; when there is none, call make_path with the same target, which digs and places blocks");
		return ToolResult.error(ErrorCode.NO_PATH, "no way over the water was found that takes you nearer to " + Walking.text(goal) + " than you are and is quicker than to walk",
			"call goto with the same target, and make_path when goto finds no way");
	}
}
