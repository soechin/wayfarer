package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import wayfarer.core.nav.PathFinder;
import wayfarer.core.observe.NearbyList;

import java.util.List;

/** The mobs and items around the player that the AI is told of. */
public final class Nearby {
	/** For mobs, items and blocks. For animals there is {@link #ANIMAL_RADIUS}. */
	public static final int RADIUS = NearbyList.RADIUS;
	/**
	 * Design choice: as far as one goto goes, because animals are worth a walk and stay about where they are. The client knows all of them
	 * there, because the server tells it of every kind at least 128 blocks away (vanilla {@code EntityType.clientTrackingRange}), unless
	 * the view distance is less than 4 chunks. Cost: a longer reply, with a line for each kind.
	 */
	public static final int ANIMAL_RADIUS = PathFinder.MAX_DISTANCE;

	private Nearby() {
	}

	/** Those of a type that are alive and near enough to the player, or to a mob, to be told of. */
	public static <E extends Entity> List<E> of(Class<E> type, Entity middle) {
		return of(type, middle, RADIUS);
	}

	/**
	 * The same with another distance.
	 *
	 * @param radius how far away they are at most, except for animals
	 */
	public static <E extends Entity> List<E> of(Class<E> type, Entity middle, int radius) {
		return middle.level().getEntitiesOfClass(type, middle.getBoundingBox().inflate(ANIMAL_RADIUS),
			e -> e.isAlive() && e.position().distanceTo(middle.position()) <= (isAnimal(e) ? ANIMAL_RADIUS : radius));
	}

	/** Whether it is an animal to look for. Vanilla has hostile ones as well, such as the hoglin: those are mobs to keep away from. */
	public static boolean isAnimal(Entity entity) {
		return entity instanceof Animal && entity.getType().getCategory().isFriendly();
	}

	/** Whether it is somebody's pet or mount. */
	public static boolean isTame(Entity entity) {
		return entity instanceof TamableAnimal animal && animal.isTame() || entity instanceof AbstractHorse horse && horse.isTamed();
	}

	/**
	 * Whether it is a pet of the player. Vanilla: the server tells the owner of a {@code TamableAnimal}, such as a wolf, a cat or a parrot, but of a horse and its
	 * like only that it is tame ({@code AbstractHorse.owner}).
	 */
	public static boolean isOwn(LocalPlayer player, Entity entity) {
		return entity instanceof TamableAnimal animal && animal.isTame() && animal.isOwnedBy(player);
	}
}
