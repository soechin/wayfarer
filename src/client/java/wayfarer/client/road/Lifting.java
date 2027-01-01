package wayfarer.client.road;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.going.Lift;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Pos;

import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The {@link Lift} of a player with what they carry: the blocks that a road is made of, too. */
final class Lifting {
	/** Measured in the walks of {@link Pillar#ticks}: how many ticks it takes besides to stop at the foot, to go to the edge up there and to set out again. */
	private static final int REST = 19;

	/** Measured: how many ticks it takes to place one block and to stand on it. In 4 climbs, 26 for one and the jump onto the wall, and 37 to 39 for two. */
	private static final int RAISE = 13;

	private Lifting() {
	}

	/** With what the player carries now and the world as it is. */
	static Lift of(LocalPlayer player, Grid grid) {
		Pillar pillar = Pillar.of(player);
		return player.mayBuild() && pillar.carried() > 0 ? new Lift(pillar.carried(), (foot, needed) -> ticks(player, grid, pillar, foot, needed)) : Lift.NONE;
	}

	/** The same for blocks that stay there, so that it takes only the time to place them. */
	static Lift toStay(LocalPlayer player, Grid grid) {
		Pillar pillar = Pillar.of(player);
		return player.mayBuild() && pillar.carried() > 0
			? new Lift(pillar.carried(), (foot, needed) -> pillar.fits(grid, foot, needed) ? needed * RAISE : Double.POSITIVE_INFINITY) : Lift.NONE;
	}

	/** Getting up a wall. */
	static Climbing climb(LocalPlayer player, Pos foot, Pos top, int blocks) {
		return new Climbing(player, Pillar.of(player), foot, top, blocks);
	}

	/** As in {@link Lift.Ticks}. Not beside water or lava, because there the blocks would have to stay, see {@code BreakRules}. */
	private static double ticks(LocalPlayer player, Grid grid, Pillar pillar, Pos foot, int blocks) {
		if (!pillar.fits(grid, foot, blocks) || IntStream.range(0, blocks).mapToObj(foot::up).anyMatch(block -> isBesideFluid(player, block))) {
			return Double.POSITIVE_INFINITY;
		}
		return blocks * pillar.ticks(foot) + REST;
	}

	private static boolean isBesideFluid(LocalPlayer player, Pos block) {
		return Stream.concat(block.beside().stream(), Stream.of(block.up(1)))
			.anyMatch(at -> !player.level().getFluidState(BlockSurroundings.at(at)).isEmpty());
	}
}
