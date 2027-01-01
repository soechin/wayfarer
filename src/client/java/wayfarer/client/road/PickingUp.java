package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import wayfarer.client.control.Action;
import wayfarer.client.control.Dropping;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.ItemsAround;
import wayfarer.core.breaking.Drops;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ToolResult;
import wayfarer.core.road.PickUp;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * An action that makes something drop, and then picking that up: only what was not there before, and only where a way leads to it and back. The player digs
 * and places nothing for it, and leads around doors. Cost: one who stands in a doorway gets only what comes to them there. Client thread only.
 */
public final class PickingUp implements Action {
	private final LocalPlayer player;
	private final Dropping first;
	/** Whether the player goes back at the end to where they were when that was done. */
	private final boolean returns;
	/** Whether the reply is one line, for the news. */
	private final boolean inShort;
	/** Where they were at the start. */
	private final BlockPos from;
	/** Whether they stood on a block then, or what they ride did. */
	private final boolean stood;
	private final Drops drops;
	private final Gathering gathering;
	private final Access access;
	private final SmallThings doing = new SmallThings();
	/** The reply of the first action once that is done, or null before. */
	private ToolResult done;
	private AABB area;
	/** For how many ticks it has been done. */
	private int ticks;
	/** Where to go back to, or null before the player has looked for something to pick up. */
	private Pos stand;
	private boolean goesBack;

	private PickingUp(LocalPlayer player, Dropping first, boolean returns, boolean inShort) {
		this.player = player;
		this.first = first;
		this.returns = returns;
		this.inShort = inShort;
		from = player.blockPosition();
		stood = BlockSurroundings.stands(player);
		// Vanilla: the client knows of none that is farther away.
		double known = SectionPos.sectionToBlockCoord(EntityTypes.ITEM.clientTrackingRange());
		drops = new Drops(ItemsAround.read(items(player.getBoundingBox().inflate(known))));
		gathering = new Gathering(player, () -> area, item -> drops.added(ItemsAround.read(item)) > 0);
		access = new Access(player, _ -> false);
	}

	/** For an action during which the player stands still: they go back to where they stood. */
	public static Action andBack(LocalPlayer player, Dropping first) {
		return new PickingUp(player, first, true, false);
	}

	/** For one that takes them about anyway: they stay where they have picked up the last one. */
	public static Action andStay(LocalPlayer player, Dropping first) {
		return new PickingUp(player, first, false, false);
	}

	/** The same for what the player does by themselves, of which the AI is told in one line. */
	public static Action andTellInShort(LocalPlayer player, Dropping first) {
		return new PickingUp(player, first, false, true);
	}

	private List<ItemEntity> items(AABB where) {
		return player.level().getEntitiesOfClass(ItemEntity.class, where);
	}

	@Override
	public String doing() {
		return first.doing();
	}

	@Override
	public Phrase title() {
		return first.title();
	}

	@Override
	public String howFar() {
		return done == null ? first.howFar() : null;
	}

	@Override
	public Phrase quickMove() {
		return done == null ? first.quickMove() : null;
	}

	@Override
	public Entity foe() {
		return done == null ? first.foe() : null;
	}

	@Override
	public Work work() {
		return done == null ? first.work() : null;
	}

	@Override
	public Way way() {
		Action walk = done == null ? first : doing.running();
		return walk == null ? null : walk.way();
	}

	@Override
	public Goal toward() {
		return done == null ? first.toward() : null;
	}

	@Override
	public boolean weighsShots() {
		return done == null && first.weighsShots();
	}

	@Override
	public boolean spares(ItemStack stack) {
		return done != null || first.spares(stack);
	}

	@Override
	public void afterAnAside() {
		if (done == null) first.afterAnAside();
	}

	@Override
	public ClientInput input() {
		return done == null ? first.input() : doing.input();
	}

	/** The first one may have no end of its own. */
	@Override
	public int maxTicks() {
		return (int) Math.min(Integer.MAX_VALUE, (long) first.maxTicks() + PickUp.MAX_TICKS);
	}

	@Override
	public boolean outlasts(Interruption why) {
		return done == null && first.outlasts(why);
	}

	@Override
	public ToolResult tick() {
		if (done == null) return after(first.tick());
		ticks++;
		look();
		doing.goOn();
		boolean over = doing.running() == null && !goOn();
		if (!over && ticks < PickUp.MAX_TICKS) return null;
		doing.interrupt(Interruption.CANCELLED);
		return told(this::why);
	}

	/** Takes note of what the first action has answered and of what it has made drop, which can burn before it is over. */
	private ToolResult after(ToolResult result) {
		area = first.area();
		look();
		if (result == null || !result.ok()) return result;
		done = result;
		gathering.expect();
		return area == null ? told(this::why) : null;
	}

	private void look() {
		if (area != null) drops.look(ItemsAround.read(items(area)));
	}

	/** Begins with the next small thing, or waits; answers whether there is anything to do. */
	private boolean goOn() {
		if (gathering.waits() || drops.isUnclear() || stood && !BlockSurroundings.stands(player) && ticks <= Drops.MAX_TICKS) return true;
		Grid grid = Walking.sneaking(player).withoutDoorways().andBack();
		Pos place = Walking.place(player, grid);
		if (stand == null) stand = place;
		ItemEntity item = first.mayFetch() && ticks <= PickUp.LAST_START ? access.next(grid, place, gathering.lyingThere()) : null;
		if (item != null) {
			goTo(item, grid, place);
			return true;
		}
		if (!returns || goesBack || place.equals(stand)) return false;
		goesBack = true;
		PathFinder.Result route = PathFinder.find(grid, place, Goal.at(stand));
		if (route.found()) walk(grid, place, route);
		return route.found();
	}

	private void goTo(ItemEntity item, Grid grid, Pos place) {
		// From elsewhere, as in water, there is a way out, but none back.
		PathFinder.Result route = grid.standable(place) ? access.way(grid, place, item) : null;
		if (route != null && route.found()) {
			gathering.goesFor(item);
			Action closer = access.closer(place, route, item);
			if (closer == null) walk(grid, place, route);
			else begin(closer);
		} else {
			gathering.findsNoWay(item);
		}
	}

	private void walk(Grid grid, Pos place, PathFinder.Result route) {
		Pos end = route.steps().isEmpty() ? place : route.steps().getLast();
		// However it ends, what to do next is up to where the player is then.
		begin(Walking.along(player, grid, Goal.at(end), place, route.steps(), true));
	}

	private void begin(Action next) {
		doing.begin(Ready.to(next), _ -> {
		});
	}

	private String why(Drops.Item lying) {
		boolean fits = !(player.level().getEntity(lying.entity()) instanceof ItemEntity item) || Carried.tooMuch(player, Stream.of(item.getItem().copy())) == null;
		return PickUp.why(fits, !gathering.isOutOfReach(lying.entity()), ticks <= PickUp.LAST_START);
	}

	private ToolResult told(Function<Drops.Item, String> why) {
		if (inShort) {
			List<Drops.Item> lying = drops.left().stream().sorted(Comparator.comparing(item -> player.distanceToSqr(item.x(), item.y(), item.z()))).toList();
			return ToolResult.ok(area == null ? done.text() : PickUp.inShort(done, gathering.gotKinds(), lying));
		}
		BlockPos now = player.blockPosition();
		String you = now.equals(from) ? null : BlockSurroundings.text(now);
		return ToolResult.ok(area == null ? PickUp.told(done, you) : PickUp.told(done, you, gathering.got(), drops.lines(gathering::got, why)));
	}

	/** Once the first action is done, the reply says so, with what the player has picked up so far. */
	@Override
	public ToolResult interrupted(Interruption why) {
		ToolResult result = done == null ? after(first.interrupted(why)) : null;
		if (done == null) return result;
		doing.interrupt(why);
		// No place there is of any use any more.
		if (inShort && Interruption.OTHER_DIMENSION.equals(why.word(player))) return ToolResult.ok(PickUp.inShort(done, gathering.gotKinds(), List.of()));
		return told(_ -> null);
	}
}
