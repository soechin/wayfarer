package wayfarer.client.attacking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.breaking.Breaking;
import wayfarer.client.control.Action;
import wayfarer.client.control.AttackKey;
import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Pillar;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Health;
import wayfarer.client.world.Names;
import wayfarer.core.attacking.CrystalRules;
import wayfarer.core.attacking.CrystalSpot;
import wayfarer.core.attacking.DragonRules;
import wayfarer.core.building.BlockLines;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Letting an end crystal on its pillar explode by hand, see {@link CrystalSpot}: the player goes to the foot of the pillar, places blocks under their own feet until
 * they are up beside it, and one in front of them to hide behind, hits the crystal, and comes down over the blocks, which they take away again. When something goes
 * wrong on the way up, they come down the same way. Client thread only.
 */
final class CrystalClimb implements Action {
	/**
	 * Design choice: how often something may go wrong on the way up, such as a push of the dragon while the player places a block, and again on the way down. Cost: when it
	 * never works, they try it so often in vain.
	 */
	private static final int MOST_TROUBLES = 5;
	/**
	 * Design choice: how long to wait for a player who was moved off to come down, which is enough for a fall from the highest pillar. Cost: one who does not come down,
	 * such as one with levitation, hears of it only then.
	 */
	private static final int COMING_DOWN = 10 * WaitLimits.SECOND;

	private final LocalPlayer player;
	private final boolean anyway;
	/** The blocks under their feet. */
	private final Pillar pillar;
	/** Those in front of them that the explosion may leave there. */
	private final Deque<Pos> front = new ArrayDeque<>();
	/** Those of them that they could not take away. */
	private final List<Pos> kept = new ArrayList<>();
	private final Consumer<List<Pos>> leaves;
	private final SmallThings doing = new SmallThings();
	/** The crystal and the way up to it, or null as long as the player comes down from an earlier one. */
	private EndCrystal crystal;
	private CrystalSpot spot;
	private boolean exploded;
	/** Why it does not explode, or null. */
	private ToolResult failed;
	private int troubles;
	/** The last thing that went wrong, or null. */
	private ToolResult trouble;
	/** How many ticks the player has been in the air. */
	private int inTheAir;
	/** The same since they have hit the crystal, or 0. */
	private int sinceHit;

	private CrystalClimb(LocalPlayer player, boolean anyway, Pillar pillar, Consumer<List<Pos>> leaves) {
		this.player = player;
		this.anyway = anyway;
		this.pillar = pillar;
		this.leaves = leaves;
	}

	/**
	 * @param anyway whether to do it also when the dragon would likely kill the player
	 * @param left   the blocks under the feet that an earlier one has left there, the highest last. When the player is still up there, they come down over them
	 * @param leaves is told at the end which are there
	 */
	static Ready of(LocalPlayer player, boolean anyway, List<Pos> left, Consumer<List<Pos>> leaves) {
		CrystalClimb climb = new CrystalClimb(player, anyway, Pillar.of(player), leaves);
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		boolean there = !left.isEmpty() && left.stream().allMatch(climb::isThere);
		if (there && PathFinder.find(grid, place, Goal.at(left.getLast().up(1))).found()) left.forEach(climb.pillar::raised);
		ToolResult refused = climb.choose(grid, place);
		return refused == null || !climb.pillar.blocks().isEmpty() ? Ready.to(climb) : Ready.answered(refused);
	}

	/** Finds the crystal and the way to it; answers why there is none, or null. */
	private ToolResult choose(Grid grid, Pos place) {
		ToolResult weak = CrystalRules.weak(Health.left(player));
		Dragon dragon = anyway ? null : Dragon.around(player);
		if (weak == null && dragon != null) weak = DragonRules.refusal(MobFacts.pass(player, dragon.entity()), Health.left(player), player.getMaxHealth());
		if (weak != null) return weak;
		CrystalWays.Found found = new CrystalWays(player, pillar, grid, place, dragon).find();
		crystal = found.crystal();
		spot = found.spot();
		return found.refused();
	}

	private boolean isThere(Pos block) {
		return !state(block).isAir();
	}

	private BlockState state(Pos block) {
		return player.level().getBlockState(BlockSurroundings.at(block));
	}

	@Override
	public String doing() {
		return spot == null ? "coming down" : "attacking " + name();
	}

	private String name() {
		return "end_crystal at " + BlockSurroundings.text(crystal.blockPosition());
	}

	@Override
	public Phrase title() {
		return HudText.ATTACKING.of(Names.of(EntityTypes.END_CRYSTAL));
	}

	@Override
	public Way way() {
		return doing.running() == null ? null : doing.running().way();
	}

	@Override
	public Work work() {
		return doing.running() == null ? null : doing.running().work();
	}

	@Override
	public Entity foe() {
		return crystal;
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
		doing.goOn();
		ToolResult reply = doing.running() == null ? next() : null;
		if (reply != null) leaves.accept(pillar.blocks());
		return reply;
	}

	/** Begins with what comes next; answers the reply when that is nothing. */
	private ToolResult next() {
		if (!player.onGround()) {
			if (++inTheAir <= COMING_DOWN) return null;
			return told(false);
		}
		inTheAir = 0;
		Grid grid = Walking.around(player);
		Pos place = Walking.place(player, grid);
		if (exploded || failed != null || spot == null && !pillar.blocks().isEmpty()) return down(grid, place);
		if (spot == null) return choose(grid, place);
		if (goesUp(place) && grid.breath().bar(place, place.up(1))) {
			failed = CrystalRules.breathing(BlockSurroundings.text(crystal.blockPosition()));
			return told(true);
		}
		up(grid, place);
		return null;
	}

	/** Whether the next step is one straight up, onto a block that goes under their feet. */
	private boolean goesUp(Pos place) {
		return !place.equals(spot.stand()) && crystal.isAlive() && (place.equals(spot.near()) || isOnTheirBlocks(place));
	}

	private void up(Grid grid, Pos place) {
		if (place.equals(spot.stand())) hit();
		else if (!crystal.isAlive()) fail(CrystalRules.gone(BlockSurroundings.text(crystal.blockPosition())));
		else if (place.equals(spot.near())) prepare(grid, place);
		else if (!isOnTheirBlocks(place)) walk(grid, place, pillar.blocks().isEmpty() ? List.of(spot.foot()) : List.of(spot.near(), top()));
		else raise(place, false);
	}

	/** Whether the next block goes under the feet there. */
	private boolean isOnTheirBlocks(Pos place) {
		return spot.isOnTheWay(place) && !place.equals(spot.top()) && (pillar.blocks().isEmpty() ? place.equals(spot.foot()) : pillar.holds(place));
	}

	/** Where the player stands on the highest block that is under their feet. */
	private Pos top() {
		return pillar.blocks().getLast().up(1);
	}

	/** Makes room for what hides the player, places it, and gets up behind it. */
	private void prepare(Grid grid, Pos place) {
		List<Pos> dig = spot.toDig(grid);
		List<Pos> missing = spot.toPlace(grid);
		if (!dig.isEmpty()) doing.begin(Breaking.ready(player, BlockSurroundings.at(dig.getFirst())), this::isTrouble);
		else if (!missing.isEmpty()) raise(missing.getFirst(), true);
		else raise(place, false);
	}

	private void raise(Pos to, boolean inFront) {
		if (pillar.carried() == 0) {
			fail(CrystalRules.usedUp());
			return;
		}
		doing.begin(pillar.raise(to), result -> {
			if (isTrouble(result)) return;
			if (inFront) front.addLast(to);
			else pillar.raised(to);
		});
	}

	private boolean isTrouble(ToolResult result) {
		if (result.ok()) return false;
		trouble = CrystalRules.trouble(result);
		if (++troubles > MOST_TROUBLES) fail(trouble);
		return true;
	}

	private void fail(ToolResult why) {
		failed = why;
		troubles = 0;
	}

	/** To the first of these places to which there is a way. */
	private void walk(Grid grid, Pos place, List<Pos> places) {
		if (!goes(grid, place, places)) fail(isBarred(grid, place, places) ? CrystalRules.breathing(BlockSurroundings.text(crystal.blockPosition())) : CrystalRules.movedOff());
	}

	/** Whether only dragon's breath keeps them from all of these places. */
	private static boolean isBarred(Grid grid, Pos place, List<Pos> places) {
		return grid.isBarredByBreath(through -> places.stream().anyMatch(to -> PathFinder.find(through, place, Goal.at(to)).found()));
	}

	private boolean goes(Grid grid, Pos place, List<Pos> places) {
		for (Pos to : places) {
			PathFinder.Result route = PathFinder.find(grid, place, Goal.at(to));
			if (!route.found()) continue;
			doing.begin(Ready.to(Walking.along(player, grid, Goal.at(to), place, route.steps(), true)), this::isTrouble);
			return true;
		}
		return false;
	}

	/** Hits the crystal once nothing of the player shows, and waits until the server has told of the explosion. */
	private void hit() {
		if (!crystal.isAlive()) {
			exploded = true;
			troubles = 0;
			return;
		}
		if (sinceHit > 0 && ++sinceHit <= WaitLimits.REACTION) return;
		String pos = BlockSurroundings.text(crystal.blockPosition());
		if (sinceHit > 0 && isTrouble(CrystalRules.missed(pos)) && failed != null) return;
		sinceHit = 0;
		ToolResult refused = Stream.of(new TargetCrystal(player, crystal).spared(), CrystalRules.weak(Health.left(player)),
			ServerExplosion.getSeenPercent(crystal.position(), player) > 0 ? CrystalRules.uncovered(pos) : null).filter(one -> one != null).findFirst().orElse(null);
		if (refused != null) {
			fail(refused);
			return;
		}
		player.lookAt(EntityAnchorArgument.Anchor.EYES, crystal.getBoundingBox().getCenter());
		((AttackKey) Minecraft.getInstance()).wayfarer$attack(crystal);
		sinceHit = 1;
	}

	/** Takes away what is in front of the player and then what is under them; answers the reply once they are down, or cannot get there. */
	private ToolResult down(Grid grid, Pos place) {
		if (spot != null && place.equals(spot.near()) && !front.isEmpty()) {
			Pos block = front.getLast();
			if (isThere(block)) doing.begin(Breaking.ready(player, BlockSurroundings.at(block)), result -> {
				front.removeLast();
				if (!result.ok()) kept.add(block);
			});
			else front.removeLast();
			return null;
		}
		boolean up = pillar.holds(place);
		if (pillar.blocks().isEmpty()) return spot == null ? null : told(false);
		if (troubles == MOST_TROUBLES) return told(up);
		if (up ? grid.breath().bar(place, place.down(1)) : !goes(grid, place, List.of(top()))) {
			if (failed == null && (up || isBarred(grid, place, List.of(top())))) failed = CrystalRules.breathingBelow();
			return told(up);
		}
		if (up) doing.begin(pillar.lower(), result -> {
			if (!isTrouble(result)) pillar.lowered();
		});
		return null;
	}

	/** @param up whether the player still stands on their blocks */
	private ToolResult told(boolean up) {
		if (!exploded) {
			ToolResult why = failed != null ? failed : trouble != null ? trouble : CrystalRules.movedOff();
			return why.adding(CrystalRules.soFar(null, left()));
		}
		return CrystalRules.killed(BlockSurroundings.text(crystal.blockPosition()), TargetCrystal.left(player), player.getHealth(),
			BlockSurroundings.text(player.blockPosition()), up, left());
	}

	/** Their blocks that are still there. */
	private List<BlockLines.Block> left() {
		return Stream.of(pillar.blocks(), front, kept).flatMap(Collection::stream).filter(this::isThere).map(block -> new BlockLines.Block(block, BlockSurroundings.id(state(block)), null))
			.toList();
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		leaves.accept(pillar.blocks());
		boolean gone = exploded || sinceHit > 0 && !crystal.isAlive();
		return why.reply(doing(), ErrorCode.NOT_KILLED).adding(CrystalRules.soFar(gone ? BlockSurroundings.text(crystal.blockPosition()) : null, left()));
	}
}
