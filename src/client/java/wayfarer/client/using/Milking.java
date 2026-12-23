package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;

/** Fills a bucket with milk. An animal gives it as often as it is asked. */
record Milking() implements OnAnimal {
	@Override
	public List<EntityType<?>> kinds() {
		return List.of(EntityTypes.COW, EntityTypes.MOOSHROOM, EntityTypes.GOAT);
	}

	@Override
	public ToolResult refusal(LocalPlayer player) {
		return Bucket.noRoom(player, Items.MILK_BUCKET);
	}

	@Override
	public Unfit unfit(Animal animal) {
		return animal.isBaby() ? Unfit.YOUNG : null;
	}

	@Override
	public Item counted() {
		return Items.MILK_BUCKET;
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Animal animal) {
		reply.put("carry", Carried.id(Items.MILK_BUCKET));
	}
}
