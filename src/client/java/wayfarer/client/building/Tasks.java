package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.building.Hold;
import wayfarer.core.building.Need;
import wayfarer.core.building.Part;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
	private final Views views;
	private final Others others;
	/** The highest layer that the first stage takes. */
	private final int highest;
	private boolean lacksBlocks;

	/**
	 * @param parts   to which part each place belongs that needs a block
	 * @param part    the one whose turn it is
	 * @param needs   what the design still takes
	 * @param near    how far from a place a block can be that is in the way there
	 * @param now     whether something may be done at that place now
	 * @param ever    whether it may be done at all
	 * @param helpers those that are to be taken away again
	 * @param help    the next one of the helper blocks that lead to a place, or null
	 */
	Tasks(LocalPlayer player, Site site, Look look, Views views, double near, List<Pos> left, Map<Pos, Part> parts, Part part, List<Need> needs, Predicate<Pos> now,
			Predicate<Pos> ever, List<Pos> helpers, Task help) {
		this.player = player;
		this.site = site;
		this.left = new HashSet<>(left);
		Function<Pos, String> carried = site.carried();
		List<Pos> every = left.stream().filter(place -> ever.test(place) && (!site.isLoaded(place) || site.space(place) != Site.Space.TAKEN)).toList();
		List<Pos> open = every.stream().filter(place -> parts.get(place).compareTo(part) <= 0).toList();
		for (Pos place : open) {
			// The place can be one of the design itself, whose block comes after the helper block.
			if (help != null && place.equals(help.pos())) continue;
			String item = carried.apply(place);
			if (item == null || !now.test(place) || !site.isLoaded(place) || site.falls(place) || site.wakes(place)) continue;
			all.add(site.space(place) == Site.Space.PLANT ? Task.digging(site.plant(place)) : Task.placing(place, item));
		}
		Set<Pos> lacking = open.stream().filter(place -> carried.apply(place) == null).collect(Collectors.toSet());
		lacksBlocks = !every.isEmpty() && every.stream().allMatch(place -> carried.apply(place) == null);
		// With too few blocks, nothing is missing further down than it has to.
		int ahead = needs.stream().allMatch(need -> need.missing() == 0) ? AHEAD : 0;
		// A doorway stays open to the end, and does not hold up what is above it.
		highest = all.stream().map(Task::pos).filter(place -> Hold.touches(place, site::isSolid) && !look.closesForGood(place)).findFirst()
			.or(() -> left.stream().findFirst()).map(Pos::y).orElse(0) + ahead;
		// Where a helper block is, that of the design is still to come.
		Set<Pos> placed = Stream.concat(all.stream().filter(Task::builds).map(Task::pos), helpers.stream().filter(this.left::contains)).collect(Collectors.toSet());
		this.views = views;
		others = new Others(site, look, views, near, Stream.concat(helpers.stream(), open.stream()).toList(), placed, lacking);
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

	/** From where the player can place which block. */
	Views views() {
		return views;
	}

	/** All that can be placed at some time, whether the player carries the blocks for it or not, and the helper blocks that are to be taken away. */
	Others others() {
		return others;
	}

	/** What can be done at some time in one stage or another. */
	List<Task> all() {
		return all;
	}

	Reachable of(Stage stage) {
		return switch (stage) {
			case LOWEST -> of(stage, highest);
			case CLOSED_IN -> of(stage, all.stream().filter(task -> task.target() == null).mapToInt(task -> task.pos().y()).min().orElse(0));
			case ANY, LEAVING_A_WAY_OUT, EARLY, CUTTING_OFF, CLOSED_IN_ANY -> reachable.computeIfAbsent(Stage.ANY, _ -> new Reachable(player, site, all));
		};
	}

	/** Those of the layers up to that one. */
	private Reachable of(Stage stage, int highest) {
		return reachable.computeIfAbsent(stage, _ -> new Reachable(player, site, all.stream().filter(task -> task.target() != null || task.pos().y() <= highest).toList()));
	}
}
