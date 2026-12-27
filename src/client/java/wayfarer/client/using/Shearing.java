package wayfarer.client.using;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;

/** Takes the wool of a sheep, which drops on the ground. */
record Shearing() implements OnAnimal {
	@Override
	public List<EntityType<?>> kinds() {
		return List.of(EntityTypes.SHEEP);
	}

	@Override
	public Unfit unfit(Animal animal) {
		return animal.isBaby() ? Unfit.YOUNG : ((Sheep) animal).isSheared() ? Unfit.SHEARED : null;
	}

	/** {@inheritDoc} Only the server shears, and tells the client that the sheep has no wool. */
	@Override
	public boolean worked(Animal animal, Before before) {
		return ((Sheep) animal).isSheared();
	}

	@Override
	public boolean drops() {
		return true;
	}
}
