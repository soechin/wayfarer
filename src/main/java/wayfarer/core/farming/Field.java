package wayfarer.core.farming;

import wayfarer.core.building.BlockLines;
import wayfarer.core.building.LevelRules;
import wayfarer.core.farming.FieldRules.Plan;
import wayfarer.core.farming.FieldRules.Work;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.AreaList;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** A field as it is now, with what is to be done in it. */
public final class Field {
	/** One place of it. */
	public record Place(Pos ground, Soil soil, Plan plan) {
		/** The block that the player works on: the crop itself, or the ground for it. */
		public Pos block() {
			return plan.work() == Work.HARVEST ? ground.up(1) : ground;
		}

		/** Whether wild grass stands where the player is to till or to plant, so that they break that first. */
		public boolean isOvergrown() {
			return (plan.work() == Work.TILL || plan.work() == Work.PLANT) && !soil.free();
		}

		/** Whether there is something to do, with these supplies or others. */
		private boolean isLeft() {
			return switch (plan.work()) {
				case HARVEST, TILL, PLANT, STAYS -> true;
				default -> false;
			};
		}

		private String kind() {
			if (soil.ground().equals(LevelRules.UNKNOWN)) return AreaList.NOT_LOADED;
			return plan.work() == Work.HARVEST ? soil.on() : soil.ground();
		}
	}

	private final List<Place> places;
	private final Supplies supplies;
	/** In how many places the player will still plant each crop without tilling. */
	private final Map<Crop, Integer> waiting = new EnumMap<>(Crop.class);
	/** Why something is not done for lack of supplies. */
	private final Map<Plan, String> lacks = new HashMap<>();

	/** @param open whether the player may still get at the place that has this ground, rather than having given it up */
	public Field(List<Place> places, Supplies supplies, Predicate<Pos> open) {
		this.places = places;
		this.supplies = supplies;
		of(Work.PLANT).filter(place -> open.test(place.ground())).forEach(place -> waiting.merge(place.plan().crop(), 1, Integer::sum));
	}

	/** What the player can do now with what they carry. */
	public List<Place> todo() {
		return places.stream().filter(place -> place.isLeft() && why(place) == null).toList();
	}

	/** Everything that there is to do, whatever the player carries, and what cannot be done. */
	public List<Place> left() {
		return places.stream().filter(Place::isLeft).toList();
	}

	/**
	 * The same for a reply, each with the reason why it is left.
	 *
	 * @param failed what went wrong with the place that has this ground, or null
	 */
	public List<BlockLines.Block> left(Function<Pos, String> failed) {
		return left().stream().map(place -> new BlockLines.Block(place.block(), place.kind(), why(place) == null ? failed.apply(place.ground()) : why(place))).toList();
	}

	/** Why the place cannot be done now, or null. The same for all places with the same plan, so it is found out once for each. */
	private String why(Place place) {
		Plan plan = place.plan();
		if (plan.why() != null) return plan.why();
		if (!lacks.containsKey(plan)) lacks.put(plan, FieldRules.lack(plan, supplies, waiting.getOrDefault(plan.crop(), 0)));
		return lacks.get(plan);
	}

	/** What is on the ground that could be planted otherwise. */
	List<BlockLines.Block> taken() {
		return of(Work.TAKEN).map(place -> new BlockLines.Block(place.ground().up(1), place.soil().on(), null)).toList();
	}

	/** How many places are like that. */
	int count(Work work) {
		return (int) of(work).count();
	}

	/** The same for one crop. */
	int count(Work work, Crop crop) {
		return (int) of(work).filter(place -> place.plan().crop() == crop).count();
	}

	private Stream<Place> of(Work work) {
		return places.stream().filter(place -> place.plan().work() == work);
	}

	/** Whether there is a crop, or ground that is ready for one or can be made so. */
	public boolean isField() {
		return count(Work.NONE) + count(Work.TAKEN) < places.size();
	}

	/** Whether nothing in it has to do with a field, not even ground with something else on it. */
	public boolean isNothing() {
		return count(Work.NONE) == places.size();
	}
}
