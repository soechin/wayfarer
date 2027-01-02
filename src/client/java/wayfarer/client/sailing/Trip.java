package wayfarer.client.sailing;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import wayfarer.client.control.Action;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.nav.WalkingOn;
import wayfarer.client.road.PickingUp;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.sailing.SailReport;
import wayfarer.core.sailing.Shore;
import wayfarer.core.sailing.Voyage;

import java.util.List;
import java.util.function.Consumer;

/**
 * One call to sail: to the water, onto it, over it, out of the boat, and the boat along again, or the part of it that is still to do for a player who sits in one. A
 * player who does not get to a shore in this call stays in the boat. Client thread only.
 */
final class Trip implements Action {
	/** The hint for who does not get to the water there any more, because they have stepped aside to where no way leads on. */
	private static final String CALL_AGAIN = "call it again with the same target: it looks for water that you get to from there";

	/** Something that they do at the water with a single click. */
	interface OneClick extends Action {
		/** Whether the click may have been made, after which there is never another one. */
		boolean hasClicked();
	}

	private final LocalPlayer player;
	private final WaysOver ways;
	private final OwnBoat own;
	private final SmallThings doing = new SmallThings();
	/** What comes next, or null while something goes on. */
	private Runnable next;
	private ToolResult reply;
	/** The boat that they get into or sit in, or null as long as they carry it. */
	private AbstractBoat boat;
	/** The click at the water that goes on now, or null. */
	private OneClick clicking;
	/** Begins with that again. */
	private Runnable again;
	/** Whether they have stepped aside since they have got to where they walked. */
	private boolean aside;
	private Rowing rowing;
	/** Set once they take it along, or null. */
	private TakingBoat taking;
	/** Where they stand when they begin to take it along, or null when they do that from the water. */
	private Pos shore;
	private int ticks;
	/** Whether they stay on the way, because something has happened that the AI decides about first. What is done at the shore goes on to its end. */
	private boolean windsUp;

	private Trip(LocalPlayer player, WaysOver ways, OwnBoat own) {
		this.player = player;
		this.ways = ways;
		this.own = own;
	}

	/** For a player who sits in a boat or gets into it from where they are, or whose own boat floats beside where that way begins. */
	static Trip in(LocalPlayer player, WaysOver ways, OwnBoat own, AbstractBoat boat, Voyage voyage) {
		Trip trip = new Trip(player, ways, own);
		trip.boat = boat;
		Pos from = voyage.start().from();
		trip.next = player.getVehicle() == boat ? () -> trip.row(voyage) : from == null ? () -> trip.board(voyage) : () -> trip.walk(from, () -> trip.board(voyage));
		return trip;
	}

	/** For one who carries a boat. */
	static Trip with(LocalPlayer player, WaysOver ways, OwnBoat own, Launching launching, Voyage voyage) {
		Trip trip = new Trip(player, ways, own);
		trip.next = () -> trip.walk(voyage.start().from(), () -> trip.launch(launching, voyage));
		return trip;
	}

	/** For one whose boat is on no water. They get out of it and take it along. */
	static Trip out(LocalPlayer player, WaysOver ways, OwnBoat own, AbstractBoat boat) {
		Trip trip = new Trip(player, ways, own);
		trip.boat = boat;
		trip.next = () -> trip.begin(Ready.to(new GettingOut(player, boat, null, false)), trip::landed);
		return trip;
	}

	/** For one on land who only takes their own boat along. @param beside the place from which they reach it */
	static Trip back(LocalPlayer player, WaysOver ways, OwnBoat own, AbstractBoat boat, Pos beside) {
		Trip trip = new Trip(player, ways, own);
		trip.boat = boat;
		trip.next = () -> trip.walk(beside, trip::landed);
		return trip;
	}

	private void walk(Pos to, Runnable then) {
		goTo(to, () -> {
			if (windsUp) reply = ToolResult.ok(SailReport.stopped(here(), left(), null));
			else then.run();
		});
	}

	private void goTo(Pos to, Runnable then) {
		aside = false;
		Grid grid = Walking.around(player);
		// Who swims does it where they are, see WaysOver.
		if (grid.swims(Walking.place(player, grid))) next = then;
		else begin(WalkingOn.ready(player, () -> Walking.to(player, Walking.around(player), Goal.at(to), CALL_AGAIN)), () -> {
			aside = false;
			then.run();
		});
	}

	private void launch(Launching launching, Voyage voyage) {
		click(voyage, launching, () -> {
			boat = launching.boat();
			own.put(boat);
			board(voyage);
		});
	}

	private void board(Voyage voyage) {
		click(voyage, new Boarding(player, boat), () -> row(voyage));
	}

	/** Goes back to the place from which they reach the water each time that they have stepped aside before the click, because it can be out of sight from there. */
	private void click(Voyage voyage, OneClick click, Runnable then) {
		again = () -> click(voyage, click, then);
		Pos from = voyage.start().from();
		if (aside && from != null) {
			goTo(from, again);
			return;
		}
		clicking = click;
		begin(Ready.to(click), () -> {
			clicking = null;
			then.run();
		});
	}

	private void row(Voyage voyage) {
		rowing = new Rowing(player, boat, ways, voyage, ticks);
		if (windsUp) rowing.windUp();
		begin(Ready.to(rowing), () -> {
			Float yaw = rowing.yawAshore();
			Pos to = rowing.shore();
			boolean there = rowing.isThere();
			rowing = null;
			if (yaw != null) begin(Ready.to(new GettingOut(player, boat, yaw, Shore.isOverTheTop(to, Boats.height(boat)))), () -> goAshore(to));
			else if (windsUp && !there) reply = ToolResult.ok(SailReport.stopped(here(), left(), Boats.id(boat)));
			else reply = ToolResult.ok(SailReport.afloat(here(), there ? 0 : left(), Boats.id(boat)));
		});
	}

	/** From the top of the boat they jump onto the shore in the same way as somebody who swims there leaps out of the water. */
	private void goAshore(Pos to) {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		// Also on top of the boat, because there is nothing but water below it.
		if (!grid.swims(place)) {
			landed();
			return;
		}
		doing.begin(Ready.to(Walking.along(player, grid, Goal.at(to), place, List.of(to), false)), result -> {
			if (result.ok()) next = this::landed;
			// They have fallen into the water, for example. The next call begins with getting into the boat again.
			else reply = result.adding(boatNow());
		});
	}

	/** Takes the boat along, unless it has to stay. */
	private void landed() {
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		if (grid.standable(place)) shore = place;
		String why = Boats.whyLeft(player, boat, own.is(boat));
		if (why == null && !Shore.picksUp(grid.floor(place), Boats.height(boat))) {
			own.put(boat);
			why = SailReport.TOO_HIGH;
		}
		if (why != null) {
			reply = told(why, "");
			return;
		}
		taking = new TakingBoat(player, boat);
		doing.begin(Ready.to(PickingUp.andStay(player, taking)), this::taken);
	}

	private void taken(ToolResult result) {
		String text = result.ok() ? result.text() : "";
		int sections = text.indexOf('\n');
		String more = sections < 0 ? "" : text.substring(sections);
		String why = result.ok() ? null : result.reason();
		// They have swum to the boat, or stand on the edge of the shore. However that ends, the reply says where they are.
		doing.begin(shore == null ? Ready.answered(result) : Walking.to(player, Walking.around(player), Goal.at(shore), null), _ -> reply = told(why, more));
	}

	/** @param why why they have left the boat there, or null when it is gone */
	private ToolResult told(String why, String more) {
		return ToolResult.ok(SailReport.ashore(here(), left(), why == null ? null : Boats.name(boat), why) + more);
	}

	/** Begins with one part of it. When that does not work, the call ends. */
	private void begin(Ready ready, Runnable then) {
		Consumer<ToolResult> ended = result -> {
			if (result.ok()) next = then;
			else reply = result;
		};
		doing.begin(ready, ended);
	}

	private String here() {
		return BlockSurroundings.text(player.blockPosition());
	}

	private int left() {
		return ways.goal().steps(BlockSurroundings.pos(player.blockPosition()));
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
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public ClientInput input() {
		return doing.input();
	}

	@Override
	public int maxTicks() {
		return WaitLimits.LONGEST_CALL;
	}

	@Override
	public void afterAnAside() {
		if (doing.running() != null) doing.running().afterAnAside();
		aside = true;
		if (clicking != null && !clicking.hasClicked()) {
			clicking = null;
			next = again;
		}
	}

	/**
	 * Who rows away is out of reach sooner than they could fight: a boat goes 8 blocks a second, and no mob in the water is as fast. Cost: an arrow can still hit them
	 * on the way. Vanilla: nobody raises a shield while they row ({@code LocalPlayer.isHandsBusy}), and to stop for each arrow would keep them in reach for longer.
	 */
	@Override
	public boolean outlasts(Interruption why) {
		return why == Interruption.ATTACKED && rowing != null && rowing.getsAway();
	}

	@Override
	public boolean windsUp() {
		windsUp = true;
		if (rowing != null) rowing.windUp();
		return true;
	}

	@Override
	public ToolResult tick() {
		ticks++;
		if (next == null) {
			doing.goOn();
		} else {
			Runnable now = next;
			next = null;
			now.run();
		}
		return reply;
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		return why.reply(doing(), ErrorCode.STUCK).adding("; you are at " + here() + boatNow());
	}

	/** Where the boat is, for the end of an error. */
	private String boatNow() {
		String dropped = taking == null ? null : taking.dropped();
		if (dropped != null) return ", and your " + Boats.id(boat) + " is an item at " + dropped + " that you have not picked up yet; when that is on land, call goto there to pick it up,"
			+ " otherwise call craft for another one";
		if (boat == null || boat.isRemoved()) return "";
		if (player.getVehicle() == boat) return ", in the " + Boats.id(boat);
		String why = Boats.whyLeft(player, boat, own.is(boat));
		if (why != null) return ", and the " + Boats.name(boat) + " stays there: " + why;
		// They can have sat in it before the call, and then the next one would not know it.
		own.put(boat);
		return ", and your " + Boats.name(boat) + " stays on the water until you call sail again";
	}
}
