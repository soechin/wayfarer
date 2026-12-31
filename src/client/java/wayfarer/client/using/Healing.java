package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.world.Carried;
import wayfarer.client.world.Nearby;
import wayfarer.core.result.Kv;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;
import java.util.Map;

/** Heals a pet of the player that is hurt with what it eats, one after the other until it is whole. */
record Healing(Item food) implements OnAnimal {
	/** Vanilla: {@code isFood} of their classes, and {@code mobInteract}, which heals them with it. A parrot is healed by nothing that it is given. */
	private static final Map<EntityType<?>, TagKey<Item>> FOOD = Map.of(EntityTypes.WOLF, ItemTags.WOLF_FOOD, EntityTypes.CAT, ItemTags.CAT_FOOD);

	@Override
	public List<EntityType<?>> kinds() {
		ItemStack stack = new ItemStack(food);
		return FOOD.entrySet().stream().filter(entry -> stack.is(entry.getValue())).<EntityType<?>>map(Map.Entry::getKey).toList();
	}

	/** {@inheritDoc} Vanilla: one that is not hurt is ready to have young then, or sits down or gets up when it is not. */
	@Override
	public Unfit unfit(Animal animal) {
		if (!Nearby.isTame(animal)) return Unfit.WILD;
		if (!Nearby.isOwn(Minecraft.getInstance().player, animal)) return Unfit.NOT_YOURS;
		return isHurt(animal) ? null : Unfit.NOT_HURT;
	}

	/** {@inheritDoc} Vanilla: the client heals a wolf by itself first ({@code Wolf.mobInteract}), so that it is whole tells nothing yet. */
	@Override
	public boolean worked(Animal animal, Before before) {
		return before.isAnswered();
	}

	@Override
	public boolean goesOn(Animal animal) {
		return isHurt(animal);
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Animal animal) {
		reply.put("health", Kv.share(animal.getHealth(), animal.getMaxHealth())).put("left", Carried.count(player, food));
	}

	private static boolean isHurt(Animal animal) {
		return animal.getHealth() < animal.getMaxHealth();
	}
}
