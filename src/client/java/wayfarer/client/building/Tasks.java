package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import wayfarer.core.building.Hold;
import wayfarer.core.building.Need;
import wayfarer.core.building.Part;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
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
	private final LocalPlayer player;
	private final Site site;
	private final Look look;
	private final Set<Pos> left;
	private final List<Task> all = new ArrayList<>();
	private final Map<Stage, Reachable> reachable = new EnumMap<>(Stage.class);
	/** Those of the stretch on which the player works, or null as long as nobody has asked. */
	private Reachable within;
	private final Views views;
	private final Map<Integer, Views> alsoUp = new HashMap<>();
	private final Others others;
	/** Those for which the player has too few blocks of a kind for all the places that need one, and the lowest layer in which that kind is still to come. */
	private final Map<Task, Integer> few = new HashMap<>();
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
	Tasks(LocalPlayer player, Site site, Look look, Views views, Rooms rooms, double near, List<Pos> left, Map<Pos, Part> parts, Part part, List<Need> needs, Predicate<Pos> now,
			Predicate<Pos> ever, List<Pos> helpers, Task help) {
		this.player = player;
		this.site = site;
		this.look = look;
		this.left = new HashSet<>(left);
		Function<Pos, String> carried = site.carried();
		List<Pos> every = left.stream().filter(place -> ever.test(place) && (!site.isLoaded(place) || site.space(place) != Site.Space.TAKEN)).toList();
		List<Pos> open = every.stream().filter(place -> parts.get(place).compareTo(part) <= 0).toList();
		Set<String> missing = needs.stream().filter(need -> need.missing() > 0).map(Need::item).collect(Collectors.toSet());
		Map<String, List<Task>> scarce = new HashMap<>();
		for (Pos place : open) {
			// The place can be one of the design itself, whose block comes after the helper block.
			if (help != null && place.equals(help.pos())) continue;
			String item = carried.apply(place);
			if (item == null || !now.test(place) || !site.isLoaded(place) || site.falls(place) || site.wakes(place)) continue;
			Task task = switch (site.space(place)) {
				case PLANT -> Task.digging(site.plant(place));
				case UNSET -> Task.setting(place);
				default -> Task.placing(place, item);
			};
			all.add(task);
			if (!task.sets() && missing.contains(site.needed(place))) scarce.computeIfAbsent(site.needed(place), _ -> new ArrayList<>()).add(task);
		}
		scarce.values().forEach(tasks -> {
			int lowest = lowest(tasks);
			tasks.forEach(task -> few.put(task, lowest));
		});
		Set<Pos> lacking = open.stream().filter(place -> carried.apply(place) == null).collect(Collectors.toSet());
		lacksBlocks = !every.isEmpty() && every.stream().allMatch(place -> carried.apply(place) == null);
		// Where a helper block is, that of the design is still to come.
		Set<Pos> placed = Stream.concat(all.stream().filter(Task::builds).map(Task::pos), helpers.stream().filter(this.left::contains)).collect(Collectors.toSet());
		this.views = views;
		others = new Others(site, look, views, rooms, near, Stream.concat(helpers.stream(), open.stream()).toList(), Stream.concat(helpers.stream(), every.stream()).toList(), placed, lacking);
		if (help != null) all.addFirst(help);
	}

	/** The lowest layer of these in which one can be placed. A doorway stays open to the end, and does not hold up what is above it. */
	private int lowest(List<Task> tasks) {
		return tasks.stream().map(Task::pos).filter(place -> Hold.touches(place, look::stands) && !look.closesForGood(place)).findFirst().orElse(tasks.getFirst().pos()).y();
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

	/** From where the player can place which block when they get up on the building over a pillar, too, of so many blocks at the most. */
	Views alsoUp(int highest) {
		return alsoUp.computeIfAbsent(highest, most -> views.from(look.alsoUp(most)));
	}

	/** All that can be placed at some time, whether the player carries the blocks for it or not, and the helper blocks that are to be taken away. */
	Others others() {
		return others;
	}

	/** What can be done at some time in one stage or another. */
	List<Task> all() {
		return all;
	}

	/** Whether there is nothing in that stage that is not in the one before it. */
	boolean isSame(Stage stage) {
		return stage == Stage.ANY && few.isEmpty();
	}

	Reachable of(Stage stage) {
		return switch (stage) {
			// Of what there is too little, nothing is missing further down than it has to.
			case LOWEST -> few.isEmpty() ? of(Stage.ANY) : reachable.computeIfAbsent(stage, _ -> new Reachable(player, site, all.stream().filter(this::isLowest).toList()));
			case ANY, LEAVING_A_WAY_OUT, EARLY, CLOSED_IN, CUTTING_OFF, CUTTING_OFF_CLOSED_IN -> reachable.computeIfAbsent(Stage.ANY, _ -> new Reachable(player, site, all));
		};
	}

	/** What can be done on a stretch of the building, which is the same as long as these tasks are. */
	Reachable on(Set<Pos> stretch) {
		// The next helper block belongs to it wherever that is. Of what there is too little, the lowest layer of all of the building comes first.
		if (within == null) within = new Reachable(player, site, all.stream().filter(task -> task.target() != null || stretch.contains(task.pos()) && isLowest(task)).toList());
		return within;
	}

	/** Whether nothing of what a task takes is missing further down. */
	boolean isLowest(Task task) {
		return task.pos().y() <= few.getOrDefault(task, Integer.MAX_VALUE);
	}
}
