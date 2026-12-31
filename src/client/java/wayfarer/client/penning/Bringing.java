package wayfarer.client.penning;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import wayfarer.client.control.Action;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Hand;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.switching.Switching;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.MobSight;
import wayfarer.client.world.Names;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Footprint;
import wayfarer.core.penning.Gate;
import wayfarer.core.penning.PenPlan;
import wayfarer.core.penning.PenPlan.Facts;
import wayfarer.core.penning.PenReport;
import wayfarer.core.penning.PenReport.GateState;
import wayfarer.core.penning.PenRules;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.CallTime;
import wayfarer.core.switching.SwitchRules;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Brings one animal into a pen: one small thing after the other, as {@link PenPlan} says. When something goes wrong, the gate is closed before the call ends, if
 * the player still can. Client thread only.
 */
final class Bringing implements Action {
	/**
	 * Design choice: how much time a call has to have left for the player to open the gate for the animal, so that it does not end while that is open. Derived: at
	 * most 20 seconds until it is there ({@link Welcoming}), 5 until it is through ({@link LeadingIn}) and 30 until the gate is closed ({@link Closing}), and 5
	 * for the way out. Cost: with less time left, the call ends behind the closed gate with the animal on the lead.
	 */
	private static final int IN_AND_OUT = 60 * WaitLimits.SECOND;
	/** Design choice: how often something may go wrong, as when an animal pushes the player off their way. Cost: what never works is tried so often. */
	private static final int MOST_FAILURES = 5;
	/** Design choice: how long the player waits after that, so that whoever was in the way can go on. Derived: with {@link #MOST_FAILURES} it costs about a second in a call. */
	private static final int AFTER_FAILURE = 5;
	/** Derived: the body of a player who is so far from the middle of the gate is out of its block, 0.5 and half of the 0.6 that they are wide. */
	private static final double THROUGH = 0.8;

	private final LocalPlayer player;
	private final EntityType<?> kind;
	private final Enclosure pen;
	private final Gate gate;
	/** Where the player goes on to in the pen, so that the animal comes in after them, see {@link Enclosure#waitingPlace}. */
	private final Pos waits;
	private final Dropping.PickedUp then;
	private final AnimalChoice choice;
	private final Motions motions;
	private final Herd herd;
	private final Leads leads;
	private final CallTime time = new CallTime(WaitLimits.LONGEST_CALL, WaitLimits.LONGEST_CALL);
	private final SmallThings doing = new SmallThings();
	/** The one to bring in, or null before it is chosen. */
	private Mob animal;
	/** Whether it has been on the lead in this call. */
	private boolean wasLed;
	/** Whether it has been in the pen in this call. */
	private boolean wasIn;
	/** Whether it has not come through the open gate, so that this is to be closed before the next try. */
	private boolean calledOff;
	/** Whether the lead does not draw it to the gate from where it is, see {@link PenPlan.Facts#astray}, and the player has not led it around yet. */
	private boolean astray;
	/** Whether it has not come to the gate in this call although it should have. */
	private boolean keptAway;
	/** Whether the player has led it away from the gate to take it off the lead. */
	private boolean away;
	private int failures;
	/** For how long the player still stands after the last of them. */
	private int pause;
	/** For how long the player still waits at most until the animal that they have led around stands. */
	private int settling;
	/** For how long the player has waited at the gate, see {@link Motions#isGoodToOpen}. */
	private int waited;
	/** Why the player gives up, or null. */
	private ToolResult givenUp;
	/** Whether they have not been able to close the gate. */
	private boolean staysOpen;
	/** For how many ticks nothing has been left to do. */
	private int settled;

	/**
	 * @param animal the one that is on the player's lead already, or null
	 * @param then   how the player gets the lead back
	 */
	Bringing(LocalPlayer player, EntityType<?> kind, Mob animal, Enclosure pen, Gate gate, Pos waits, AnimalChoice choice, Dropping.PickedUp then) {
		this.player = player;
		this.kind = kind;
		this.animal = animal;
		this.pen = pen;
		this.gate = gate;
		this.waits = waits;
		this.choice = choice;
		this.then = then;
		motions = new Motions(player, pen);
		herd = new Herd(player.level(), pen, gate);
		leads = new Leads(player);
	}

	@Override
	public String doing() {
		return "bringing " + MobSight.id(kind) + " into the pen with the gate at " + BlockSurroundings.text(BlockSurroundings.at(gate.pos()));
	}

	@Override
	public Phrase title() {
		return HudText.PENNING.of(Names.of(kind));
	}

	@Override
	public Way way() {
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public Work work() {
		return Work.using(BlockSurroundings.at(gate.pos()));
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
	public ToolResult tick() {
		boolean last = time.tick();
		motions.tick();
		herd.tick();
		doing.goOn();
		if (last) return stopped(outOfTime("it has taken longer than one call may take"));
		if (doing.running() != null) return null;
		if (pause > 0) {
			pause--;
			return null;
		}
		if (settling > 0 && !motions.stands(animal)) {
			settling--;
			return null;
		}
		settling = 0;
		wasLed |= isLed();
		wasIn |= isIn();
		PenPlan.Next next = PenPlan.next(facts());
		if (next == PenPlan.Next.NOTHING || staysOpen) return end();
		settled = 0;
		begin(next);
		return null;
	}

	private boolean isLed() {
		return animal != null && animal.isAlive() && animal.getLeashHolder() == player;
	}

	private boolean isIn() {
		return animal != null && animal.isAlive() && pen.holds(PenWorld.footprint(animal));
	}

	private boolean isInside() {
		return pen.holds(PenWorld.footprint(player));
	}

	private Facts facts() {
		Footprint you = PenWorld.footprint(player);
		boolean at = !calledOff && animal != null && gate.isAt(PenWorld.footprint(animal));
		boolean ready = isReady();
		// Now that all of them stand, they see what comes of going in.
		if (ready && isLed() && !isIn() && !isInside()) astray |= !PenWorld.drawing(player, pen, gate, animal).works(PenWorld.footprint(animal));
		boolean before = gate.isBefore(you, false) || gate.isBefore(you, true);
		return new Facts(isLed(), isIn(), at, isInside(), PenWorld.isOpen(player.level(), gate), before, ready, astray, givenUp != null);
	}

	private boolean isReady() {
		return gate.isSnug(PenWorld.footprint(player)) && motions.isGoodToOpen(animal, waited);
	}

	/**
	 * Vanilla: animals follow whoever holds what they eat ({@code TemptGoal}), so those in the pen would crowd behind the gate. Cost: what is in the off hand
	 * stays there and draws them all the same.
	 */
	private void putFoodAway() {
		List<Mob> others = PenWorld.in(player.level(), pen);
		int slot = Carried.slot(player, stack -> others.stream().noneMatch(mob -> mob instanceof Animal one && one.isFood(stack)));
		if (slot >= 0) Hand.hold(player, slot);
	}

	private void begin(PenPlan.Next next) {
		putFoodAway();
		boolean inside = isInside();
		Pos before = inside ? gate.inside() : gate.outside();
		switch (next) {
			case FETCH -> fetch();
			case TO_GATE -> doing.begin(isLed() ? Ready.to(new Leading(player, animal, before)) : walk(before), this::ended);
			case PRESS -> press();
			case LEAD_AROUND -> leadAround();
			case OPEN -> open(inside);
			case LEAD_IN -> doing.begin(Ready.to(new LeadingIn(player, animal, pen, motions, gate, waits)), this::ledIn);
			case GO_IN -> goThrough(gate.inside(), THROUGH);
			case GO_OUT -> goThrough(gate.outside(), -THROUGH);
			case WELCOME -> openInTime(() -> Ready.to(new Welcoming(player, animal, pen, motions, gate)), this::welcomed);
			case CLOSE -> close(inside);
			case UNTIE -> untie();
			case NOTHING -> throw new IllegalStateException("nothing is left to do");
		}
	}

	/** After what has only not worked out now, such as a click for which somebody was in the way, the player tries again. */
	private void ended(ToolResult result) {
		if (result.ok()) return;
		if (result.code() != ErrorCode.NOT_PENNED && ++failures <= MOST_FAILURES) pause = AFTER_FAILURE;
		else givenUp = result.code() == ErrorCode.NO_PATH ? result : ToolResult.error(ErrorCode.NOT_PENNED, result.reason());
	}

	/** When it does not come to the gate, the player goes out to it again and leads it there from another side. Each time counts there. */
	private void welcomed(ToolResult result) {
		astray = result.code() == ErrorCode.STUCK;
		keptAway |= astray;
		if (!astray) ended(result);
	}

	/** An animal that has not come in is no failure: the player closes the gate and waits for a better moment, for as long as the call has time. */
	private void ledIn(ToolResult result) {
		calledOff = result.code() == ErrorCode.STUCK;
		if (!calledOff) ended(result);
	}

	/** With an animal on the lead, a player outside who is too far away for that goes to the gate no faster than it follows. */
	private void close(boolean inside) {
		boolean leads = givenUp == null && !inside && isLed() && PenWorld.spot(player, gate) == null;
		if (!leads) closeFromHere();
		else doing.begin(Ready.to(new Leading(player, animal, gate.outside())), result -> {
			if (result.ok()) closeFromHere();
			else ended(result);
		});
	}

	private void closeFromHere() {
		doing.begin(Ready.to(new Closing(player, pen, motions, gate)), this::closed);
	}

	private void closed(ToolResult result) {
		calledOff = false;
		staysOpen = !result.ok();
		if (staysOpen && givenUp == null) givenUp = result;
	}

	private Ready walk(Pos place) {
		return Walking.to(player, Walking.around(player), Goal.at(place), Leading.WITH_GOTO);
	}

	private void fetch() {
		if (wasLed || wasIn) {
			givenUp = ToolResult.error(ErrorCode.NOT_PENNED, !animal.isAlive() ? "it has died" : wasIn ? "it has got out of the pen again" : "the lead has come off");
			return;
		}
		if (animal == null) {
			AnimalChoice.Chosen next = choice.next();
			animal = next.animal();
			givenUp = next.refused();
		}
		if (givenUp == null) givenUp = Penning.withoutLead(player);
		if (givenUp == null) doing.begin(Ready.to(new LeadHandling(player, animal, true)), this::fetched);
	}

	private void fetched(ToolResult result) {
		if (result.code() == ErrorCode.NO_PATH && ++failures <= MOST_FAILURES) {
			choice.leave(animal);
			animal = null;
		} else {
			ended(result);
		}
	}

	private void press() {
		waited = 0;
		BooleanSupplier there = () -> {
			if (gate.isSnug(PenWorld.footprint(player))) waited++;
			return isReady();
		};
		doing.begin(Ready.to(new AlongGate(player, gate, 0, there, "something is in front of the gate", WaitLimits.BLOCKED + Motions.PATIENCE)), this::ended);
	}

	private void leadAround() {
		Pos place = PenWorld.drawingFromGate(player, pen, gate, animal).leadingPlace(PenWorld.footprint(animal));
		if (place == null || ++failures > MOST_FAILURES) givenUp = PenRules.notComing(gate);
		else doing.begin(Ready.to(new Leading(player, animal, place)), this::ledAround);
	}

	private void ledAround(ToolResult result) {
		astray = false;
		settling = WaitLimits.BLOCKED;
		ended(result);
	}

	private void open(boolean inside) {
		waited = 0;
		Supplier<Ready> opening = () -> Switching.ready(player, BlockSurroundings.at(gate.pos()), SwitchRules.OPEN);
		// The way out is always open to them.
		if (inside) doing.begin(opening.get(), this::ended);
		else openInTime(opening, this::ended);
	}

	/** Begins with what opens the gate for the animal, unless the call could end before it is closed again. */
	private void openInTime(Supplier<Ready> opening, Consumer<ToolResult> ended) {
		if (time.hasTimeFor(IN_AND_OUT)) doing.begin(opening.get(), ended);
		else givenUp = outOfTime("the way through the gate would take longer than this call has time for");
	}

	/** When the time has gone into leading the animal around, one more call would hardly do better. */
	private ToolResult outOfTime(String reason) {
		return keptAway ? PenRules.notComing(gate) : ToolResult.error(ErrorCode.NOT_PENNED, reason);
	}

	/** Through the open gate, to so far past its middle, see {@link Gate#depth}; to {@code place} when the player does not stand right before it. */
	private void goThrough(Pos place, double depth) {
		BooleanSupplier there = () -> gate.depth(player.getX(), player.getZ()) * Math.signum(depth) >= THROUGH;
		doing.begin(gate.isBefore(PenWorld.footprint(player), isInside()) ? Ready.to(new AlongGate(player, gate, depth, there, "something is in the gate",
			WaitLimits.BLOCKED)) : walk(place), this::ended);
	}

	private void untie() {
		if (away) {
			doing.begin(Ready.to(then.after(player, new LeadHandling(player, animal, false))), this::ended);
		} else {
			away = true;
			doing.begin(Ready.to(new Leading(player, animal, pen.farPlaces(gate).getFirst())), this::ended);
		}
	}

	/** Nothing is left to do. Where the animals are is told to the client a little late, so the player looks at them once more after a moment. */
	private ToolResult end() {
		if (givenUp != null) return stopped(givenUp);
		return ++settled < WaitLimits.REACTION ? null : report(GateState.CLOSED).done();
	}

	/** The error with how things are now. */
	private ToolResult stopped(ToolResult why) {
		boolean clicked = Closing.now(player, motions, gate);
		GateState state = clicked ? GateState.CLICKED : PenWorld.isOpen(player.level(), gate) ? GateState.OPEN : GateState.CLOSED;
		return why.adding(report(state).after());
	}

	private PenReport report(GateState state) {
		String pos = animal == null || !animal.isAlive() ? null : BlockSurroundings.text(animal.blockPosition());
		return new PenReport(MobSight.id(kind), pos, isLed(), isIn(), BlockSurroundings.text(BlockSurroundings.at(gate.pos())), state, herd.count(),
			herd.escaped(animal), isLed() ? null : leads.fallen(), BlockSurroundings.text(player.blockPosition()));
	}

	/** Closes the gate with a last click, if it is open and the player can. */
	@Override
	public ToolResult interrupted(Interruption why) {
		ToolResult reply = why.reply(doing(), ErrorCode.NOT_PENNED);
		if (why == Interruption.LEFT_WORLD || why == Interruption.RESPAWNED) return reply;
		doing.interrupt(why);
		return stopped(reply);
	}
}
