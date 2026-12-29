package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.Container;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.LevelGrid;
import wayfarer.core.building.Spill;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Where a helper block would fall into a hopper when the player takes it away again, one that is there or that the work brings there meanwhile. In creative
 * mode nothing drops. Client thread only.
 */
final class Spills {
	private final LocalPlayer player;
	/** Whether a block is one that goes again as well. */
	private final Predicate<Pos> isHelper;
	/** The places right over the hoppers. */
	private final Set<Pos> over;
	private final int lowest;
	/** What was found out for each place, until a block changes. */
	private final Map<Pos, Boolean> known = new HashMap<>();

	Spills(LocalPlayer player, Set<Pos> hoppers, Predicate<Pos> isHelper) {
		this.player = player;
		this.isHelper = isHelper;
		over = hoppers.stream().map(hopper -> hopper.up(1)).collect(Collectors.toSet());
		lowest = over.stream().mapToInt(Pos::y).min().orElse(Integer.MAX_VALUE);
	}

	/** Takes note that the blocks look different now. */
	void changed() {
		known.clear();
	}

	/** Whether one at {@code block} would. */
	boolean isLost(Pos block) {
		if (block.y() < lowest || player.hasInfiniteMaterials()) return false;
		return known.computeIfAbsent(block, _ -> isNear(block) && Spill.reaches(block, this::filled, this::isTaken));
	}

	/** Whether there is a hopper that it could get to if nothing were in between. */
	private boolean isNear(Pos block) {
		return over.stream().anyMatch(place -> place.y() <= block.y() && Spill.isWithin(block, place, Spill.aside(block.y() - place.y())));
	}

	/** Below the lowest hopper, nothing matters any more. */
	private double filled(Pos place) {
		if (place.y() < lowest) return 1;
		return isHelper.test(place) ? 0 : LevelGrid.top(player.level(), BlockSurroundings.at(place));
	}

	/** Whether a hopper takes what is there. Vanilla: from under a container it takes only what is in that ({@code HopperBlockEntity.suckInItems}). */
	private boolean isTaken(Pos place) {
		return over.contains(place) && !(player.level().getBlockEntity(BlockSurroundings.at(place)) instanceof Container);
	}

	/** Whether one of the hoppers is so near that it can keep a pillar from where the player would see and reach that place. */
	boolean isBeside(Pos place, double range) {
		return !player.hasInfiniteMaterials() && over.stream().anyMatch(hopper -> hopper.y() <= place.y() && hopper.distance(place) <= range + 1);
	}
}
