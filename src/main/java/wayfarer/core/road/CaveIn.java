package wayfarer.core.road;

import wayfarer.core.breaking.BreakRules;
import wayfarer.core.nav.Cell;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What happens around blocks that are dug one after another: what comes down after them, and whether water or lava flows out. */
final class CaveIn {
	/**
	 * What digging one block does.
	 *
	 * @param comesDown the falling blocks that lose their hold, nearest first
	 * @param flows     whether there is water or lava in or beside one of the places that become empty
	 * @param quiet     whether neither the block nor one around it is a falling one, so that digging it is the same whatever else
	 *                  is gone
	 */
	record Result(List<Pos> comesDown, boolean flows, boolean quiet) {
	}

	private final Ground ground;
	private final Set<Pos> gone;

	/** @param gone the blocks that are there, but will be gone when the digging begins */
	CaveIn(Ground ground, Set<Pos> gone) {
		this.ground = ground;
		this.gone = new HashSet<>(gone);
	}

	/** The blocks that are gone by now: those that were from the beginning, those dug, and those that have come down. */
	Set<Pos> gone() {
		return gone;
	}

	/** Digs one more block. */
	Result dig(Pos block) {
		gone.add(block);
		List<Pos> emptied = new ArrayList<>(List.of(block));
		boolean flows = ground.material(block).fluid();
		boolean quiet = !ground.material(block).falls();
		// The list grows on the way: each block that comes down can let more come down.
		for (int i = 0; i < emptied.size(); i++) {
			Pos from = emptied.get(i);
			for (Pos at : around(from)) {
				Material material = ground.material(at);
				quiet &= !material.falls();
				// Below something that comes down it does not matter: it does not flow up.
				flows |= material.fluid() && (i == 0 || at.y() >= from.y());
				if (!gone.contains(at) && isNear(at, block) && isLoose(at)) {
					gone.add(at);
					emptied.add(at);
				}
			}
		}
		return new Result(emptied.subList(1, emptied.size()), flows, quiet);
	}

	/**
	 * Whether what is at {@code pos} comes down by now, once a block beside it changes. Vanilla: a falling block falls into air,
	 * fluids, fire and what can be replaced, such as grass ({@code FallingBlock.isFree}). Design choice: into everything open, also
	 * a torch. Cost: gravel on a torch counts as loose, and gravel over fire or over more than one layer of snow as held; the look before
	 * each hit finds out.
	 */
	boolean isLoose(Pos pos) {
		if (!ground.material(pos).falls()) return false;
		Pos below = pos.down(1);
		return gone.contains(below) || ground.cell(below).kind() == Cell.Kind.OPEN || ground.material(below).fluid();
	}

	private static List<Pos> around(Pos pos) {
		List<Pos> around = new ArrayList<>(pos.beside());
		around.add(pos.up(1));
		around.add(pos.down(1));
		return around;
	}

	/** To the side only: a column of gravel comes down however high it is. */
	private static boolean isNear(Pos at, Pos block) {
		return Math.max(Math.abs(at.x() - block.x()), Math.abs(at.z() - block.z())) <= BreakRules.NEAR;
	}
}
