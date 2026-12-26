package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.building.Need;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/** What there is to do at the site in one tick. Client thread only. */
final class Tasks {
	/**
	 * Design choice: so many layers above the lowest one that is not finished are placed as well, which makes one storey, so that the player does not go
	 * around the building once for each layer. Measured with three buildings of 212 to 288 blocks: 6,590 game ticks together, and 7,030 with 2. Cost: when
	 * the call ends early, some blocks are up there while others are missing below them.
	 */
	private static final int AHEAD = 5;

	private final LocalPlayer player;
	private final Site site;
	private final Set<Pos> left;
	private final List<Task> all = new ArrayList<>();
	private final Map<Stage, Reachable> reachable = new EnumMap<>(Stage.class);
	/** How many layers the first stage takes at a time, besides the lowest one. */
	private final int ahead;
	private boolean lacksBlocks;

	/**
	 * @param needs what the design still takes
	 * @param now  whether something may be done at that place now
	 * @param ever whether it may be done at all
	 * @param help the helper block that a place needs beside it, or null
	 */
	Tasks(LocalPlayer player, Site site, List<Pos> left, List<Need> needs, Predicate<Pos> now, Predicate<Pos> ever, Task help) {
		this.player = player;
		this.site = site;
		this.left = new HashSet<>(left);
		Function<Pos, String> carried = site.carried();
		List<Pos> open = left.stream().filter(place -> ever.test(place) && (!site.isLoaded(place) || site.space(place) != Site.Space.TAKEN)).toList();
		for (Pos place : open) {
			String item = carried.apply(place);
			if (item == null || !now.test(place) || !site.isLoaded(place) || site.falls(place)) continue;
			all.add(site.space(place) == Site.Space.PLANT ? Task.digging(place) : Task.placing(place, item));
		}
		lacksBlocks = !open.isEmpty() && open.stream().allMatch(place -> carried.apply(place) == null);
		// With too few blocks, nothing is missing further down than it has to.
		ahead = needs.stream().allMatch(need -> need.missing() == 0) ? AHEAD : 0;
		if (help != null) all.addFirst(help);
	}

	/** Whether something is left to do, and the player carries nothing for it. */
	boolean lacksBlocks() {
		return lacksBlocks;
	}

	/** Whether that place still needs its block. */
	boolean isLeft(Pos place) {
		return left.contains(place);
	}

	/** Whether there is one among those that still need their block. */
	boolean anyLeft(Predicate<Pos> which) {
		return left.stream().anyMatch(which);
	}

	Reachable of(Stage stage) {
		return switch (stage) {
			case LOWEST -> of(stage, ahead);
			case CLOSED_IN -> of(stage, 0);
			case ANY, LEAVING_A_WAY_OUT, CLOSED_IN_ANY -> reachable.computeIfAbsent(Stage.ANY, _ -> new Reachable(player, all, site::isSolid));
		};
	}

	/** Those of the lowest layer and of so many above it. */
	private Reachable of(Stage stage, int above) {
		int highest = all.stream().filter(task -> task.target() == null).mapToInt(task -> task.pos().y()).min().orElse(0) + above;
		return reachable.computeIfAbsent(stage, _ -> new Reachable(player, all.stream().filter(task -> task.target() != null || task.pos().y() <= highest).toList(),
			site::isSolid));
	}
}
