package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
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

	@Override
	public Item counted() {
		return Items.SHEARS;
	}

	/** {@inheritDoc} Only the server shears, and tells the client that the sheep has no wool. */
	@Override
	public boolean worked(Animal animal, Before before) {
		return ((Sheep) animal).isSheared();
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Animal animal) {
		reply.put("drops", Carried.id(Items.WOOL.pick(((Sheep) animal).getColor())));
	}
}
