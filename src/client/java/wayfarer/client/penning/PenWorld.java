package wayfarer.client.penning;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import wayfarer.client.control.BlockClick;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.client.world.Obstacle;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.nav.Region;
import wayfarer.core.penning.Drawing;
import wayfarer.core.penning.Enclosure;
import wayfarer.core.penning.Footprint;
import wayfarer.core.penning.Gate;

import java.util.List;
import java.util.stream.Stream;

/** What there is to see of a pen, its gate and who is around. Client thread only. */
final class PenWorld {
	/**
	 * Vanilla: an animal that looks for a way looks at so many places at most, 16 for each block of how far it sees ({@code PathNavigation
	 * .updatePathfinderMaxVisitedNodes}), and that is 16 ({@code Mob.createMobAttributes}).
	 */
	private static final int AROUND = 256;

	private PenWorld() {
	}

	/** The pen around that place, or why there is none. */
	static Enclosure.Look look(LocalPlayer player, BlockPos at) {
		return Enclosure.around(animals(player), BlockSurroundings.pos(at), pos -> way(player.level(), pos));
	}

	/** The way that a fence gate there leads through, or null when there is none. */
	private static Pos way(Level level, Pos at) {
		BlockState state = level.getBlockState(BlockSurroundings.at(at));
		if (!(state.getBlock() instanceof FenceGateBlock)) return null;
		Direction way = state.getValue(FenceGateBlock.FACING);
		return new Pos(way.getStepX(), 0, way.getStepZ());
	}

	static boolean isOpen(Level level, Gate gate) {
		BlockState state = level.getBlockState(BlockSurroundings.at(gate.pos()));
		return state.getBlock() instanceof FenceGateBlock && state.getValue(FenceGateBlock.OPEN);
	}

	static Footprint footprint(Entity one) {
		return new Footprint(one.getX(), one.getY(), one.getZ(), one.getBbWidth() / 2);
	}

	/** The pen with its fence. */
	static AABB area(Enclosure pen) {
		return pen.places().stream().map(place -> new AABB(BlockSurroundings.at(place))).reduce(AABB::minmax).orElseThrow().inflate(1);
	}

	/** All mobs in the pen that are not hostile, such as animals and villagers. */
	static List<Mob> in(Level level, Enclosure pen) {
		return around(level, pen).filter(mob -> pen.holds(footprint(mob))).toList();
	}

	/** The same with those in its fence. */
	static Stream<Mob> around(Level level, Enclosure pen) {
		return level.getEntitiesOfClass(Mob.class, area(pen), mob -> mob.isAlive() && !(mob instanceof Enemy)).stream();
	}

	/** Whether an animal in the pen other than the one to come in stands right behind the gate. */
	static boolean isDoorwayTaken(Level level, Enclosure pen, Gate gate, Mob animal) {
		return in(level, pen).stream().anyMatch(mob -> mob != animal && gate.isBehind(footprint(mob)));
	}

	/** How the player draws the animal to the gate from where it is now. */
	static Drawing drawing(LocalPlayer player, Enclosure pen, Gate gate, Mob animal) {
		Grid animals = animals(player);
		return drawing(animals, pen, gate, animal, animals.startBeside(animals.nearestPlace(BlockSurroundings.pos(animal.blockPosition())), animal.getX(), animal.getZ()));
	}

	/** The same once they have led it to the gate. */
	static Drawing drawingFromGate(LocalPlayer player, Enclosure pen, Gate gate, Mob animal) {
		Grid animals = animals(player);
		return drawing(animals, pen, gate, animal, animals.nearestPlace(gate.outside()));
	}

	private static Drawing drawing(Grid animals, Enclosure pen, Gate gate, Mob animal, Pos start) {
		return new Drawing(pen, gate, List.copyOf(Region.around(animals, start, AROUND).ticks().keySet()), animal.leashElasticDistance());
	}

	/** The world for animals, in which no gate is a way. */
	private static Grid animals(LocalPlayer player) {
		return new AnimalGrid(new LevelGrid(player), player.level()).notOntoFences();
	}

	/** Where the player can click on the gate as they stand now, or null when a block or somebody is in front of it, or it is out of reach. */
	static BlockHitResult spot(LocalPlayer player, Gate gate) {
		BlockHitResult spot = BlockClick.spot(player, BlockSurroundings.at(gate.pos()));
		return spot == null || Obstacle.between(player, player.getEyePosition(), spot.getLocation()) != null ? null : spot;
	}
}
