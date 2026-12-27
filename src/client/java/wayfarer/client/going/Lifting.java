package wayfarer.client.going;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.road.Climbing;
import wayfarer.client.road.Pillar;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.core.going.Lift;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;
import wayfarer.core.road.FloorBlocks;
import wayfarer.core.road.HelperBlocks;

import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The {@link Lift} of a player with what they carry: the blocks that a road is made of, too. */
final class Lifting {
	/**
	 * Measured: how many ticks it takes to place one block and to stand on it. 96 walks up walls of 2 and 3 blocks, with dirt, cobblestone or netherrack and 4
	 * different tools, against the same walk on level ground: a wall took {@code blocks * (17 + the ticks to dig one) + 19} longer
	 * than a step, and 5 less in 3 of them.
	 */
	private static final int RAISE = 17;
	/** Measured in the same walks: how many ticks it takes besides to stop at the foot, to go to the edge up there and to set out again. */
	private static final int REST = 19;

	private Lifting() {
	}

	/** With what the player carries now and the world as it is. */
	static Lift of(LocalPlayer player, Grid grid) {
		HelperBlocks blocks = blocks(player);
		Pillar pillar = new Pillar(player, blocks);
		return player.mayBuild() && blocks.all() > 0 ? new Lift(blocks.all(), (foot, needed) -> ticks(player, grid, pillar, foot, needed)) : Lift.NONE;
	}

	private static HelperBlocks blocks(LocalPlayer player) {
		return new HelperBlocks(FloorBlocks.ALL, id -> Carried.toPlace(player, Carried.item(id)));
	}

	/** Getting up a wall. */
	static Climbing climb(LocalPlayer player, Pos foot, Pos top, int blocks) {
		return new Climbing(player, new Pillar(player, blocks(player)), foot, top, blocks);
	}

	/** As in {@link Lift.Ticks}. Not beside water or lava, because there the blocks would have to stay, see {@code BreakRules}. */
	private static double ticks(LocalPlayer player, Grid grid, Pillar pillar, Pos foot, int blocks) {
		if (!pillar.fits(grid, foot, blocks) || IntStream.range(0, blocks).mapToObj(foot::up).anyMatch(block -> isBesideFluid(player, block))) {
			return Double.POSITIVE_INFINITY;
		}
		return blocks * (RAISE + pillar.breaking(foot)) + REST;
	}

	private static boolean isBesideFluid(LocalPlayer player, Pos block) {
		return Stream.concat(block.beside().stream(), Stream.of(block.up(1)))
			.anyMatch(at -> !player.level().getFluidState(BlockSurroundings.at(at)).isEmpty());
	}
}
