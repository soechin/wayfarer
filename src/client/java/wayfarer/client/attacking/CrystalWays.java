package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import wayfarer.client.breaking.Tools;
import wayfarer.client.nav.Walking;
import wayfarer.client.road.Pillar;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Health;
import wayfarer.core.attacking.CrystalRules;
import wayfarer.core.attacking.CrystalSpot;
import wayfarer.core.attacking.Refuge;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ToolResult;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Finds the end crystal that the player gets at by hand, and the way up to it. Client thread only. */
final class CrystalWays {
	/**
	 * What came of it.
	 *
	 * @param refused why there is none, or null
	 */
	record Found(EndCrystal crystal, CrystalSpot spot, ToolResult refused) {
		private static Found none(ToolResult refused) {
			return new Found(null, null, refused);
		}
	}

	/** Derived: to fall one block takes 5 ticks, as in {@code Body.fallTicks}. */
	private static final int FALL = 5;
	/** Estimated, not measured: how long it takes besides to place the cover, to hit the crystal, and to walk over the pillar and back. */
	private static final int REST = 10 * WaitLimits.SECOND;

	private final LocalPlayer player;
	private final Pillar pillar;
	private final Grid grid;
	private final Pos place;
	private final Dragon dragon;

	/**
	 * @param pillar what the player has for it, and what is there of it already
	 * @param dragon the one that is around, which throws players off, so that they reckon with a fall from up there, or null
	 */
	CrystalWays(LocalPlayer player, Pillar pillar, Grid grid, Pos place, Dragon dragon) {
		this.player = player;
		this.pillar = pillar;
		this.grid = grid;
		this.place = place;
		this.dragon = dragon;
	}

	/** The way whose foot is the nearest to walk to. When there is none, the answer is about the nearest crystal. */
	Found find() {
		List<TargetCrystal> all = TargetCrystal.around(player).stream().sorted(Comparator.comparing(player::distanceToSqr)).map(one -> new TargetCrystal(player, one)).toList();
		if (all.isEmpty()) return Found.none(CrystalRules.none());
		List<TargetCrystal> fair = all.stream().filter(one -> one.spared() == null).toList();
		if (fair.isEmpty()) return Found.none(all.getFirst().spared());
		BlockPos nearest = fair.getFirst().crystal().blockPosition();
		ToolResult unable = Walking.unable(player, place, new Goal(nearest.getX(), null, nearest.getZ()));
		if (unable != null) return Found.none(unable);
		Map<CrystalSpot, EndCrystal> ways = new LinkedHashMap<>();
		for (TargetCrystal one : fair) {
			for (CrystalSpot spot : CrystalSpot.around(grid, BlockSurroundings.pos(one.crystal().blockPosition()))) ways.put(spot, one.crystal());
		}
		return ways.isEmpty() ? Found.none(CrystalRules.noRoom(BlockSurroundings.text(nearest))) : among(ways);
	}

	private Found among(Map<CrystalSpot, EndCrystal> ways) {
		Map<Pos, CrystalSpot> feet = new LinkedHashMap<>();
		Map<Pos, CrystalSpot> others = new LinkedHashMap<>();
		for (CrystalSpot way : ways.keySet()) {
			if (pillar.blocks().isEmpty() || way.foot().equals(place)) (whyNot(way) == null ? feet : others).put(way.foot(), way);
			(whyNot(way.onTop()) == null ? feet : others).put(way.near(), way.onTop());
		}
		PathFinder.Result route = search(grid, feet);
		if (route.failure() == PathFinder.Failure.START_NOT_STANDABLE) return Found.none(Walking.notStanding(player, ""));
		if (!route.found()) {
			CrystalSpot any = ways.keySet().iterator().next();
			if (grid.isBarredByBreath(through -> search(through, feet).found())) return Found.none(CrystalRules.breathing(text(any.crystal())));
			PathFinder.Result other = search(grid, others);
			return Found.none(other.found() ? whyNot(others.get(end(other))) : CrystalRules.noWay(text(any.crystal()), text(any.foot())));
		}
		CrystalSpot way = feet.get(end(route));
		EndCrystal crystal = ways.entrySet().stream().filter(one -> one.getKey().stand().equals(way.stand())).findFirst().orElseThrow().getValue();
		boolean far = route.ticks() + ticks(way) > WaitLimits.LONGEST_CALL;
		return far ? Found.none(CrystalRules.far(text(way.crystal()), text(way.foot()))) : new Found(crystal, way, null);
	}

	/** To the nearest to walk to. */
	private PathFinder.Result search(Grid world, Map<Pos, CrystalSpot> feet) {
		return PathFinder.search(world, place, Refuge.oneOf(feet.keySet()), PathFinder.MAX_VISITED);
	}

	private Pos end(PathFinder.Result route) {
		return route.steps().isEmpty() ? place : route.steps().getLast();
	}

	/** Why the player had better not take that way once they are at its foot, or null. */
	private ToolResult whyNot(CrystalSpot way) {
		String crystal = text(way.crystal());
		if (needed(way) > pillar.carried()) return CrystalRules.fewBlocks(crystal, needed(way), pillar.carried());
		if (ticks(way) > WaitLimits.LONGEST_CALL) return CrystalRules.slow(crystal, WaitLimits.LONGEST_CALL / WaitLimits.SECOND);
		return dragon != null && Carried.count(player, Items.WATER_BUCKET) == 0
			? CrystalRules.deep(crystal, way.height(), MobFacts.head(player, dragon.entity()), Health.left(player)) : null;
	}

	private static String text(Pos pos) {
		return BlockSurroundings.text(BlockSurroundings.at(pos));
	}

	private int needed(CrystalSpot way) {
		return way.height() + way.toPlace(grid).size();
	}

	/** How long it takes from the foot up and down again. */
	private double ticks(CrystalSpot way) {
		double each = pillar.ticks(way.foot());
		double digging = way.toDig(grid).stream().map(BlockSurroundings::at).mapToDouble(at -> Tools.ticks(player, player.level().getBlockState(at), at)
			.orElse(WaitLimits.LONGEST_CALL)).sum();
		return needed(way) * (each + FALL) + pillar.blocks().size() * (pillar.breaking(way.foot()) + FALL) + digging + REST;
	}
}
