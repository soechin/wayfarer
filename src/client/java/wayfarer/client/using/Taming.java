package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Tames an animal with what it likes, one after the other until it is tamed. Vanilla: each one tames it only by chance, a wolf and a cat by one in three and a
 * parrot by one in ten ({@code Wolf.tryToTame}, {@code Cat.tryToTame} and {@code Parrot.mobInteract}), whatever it got before. So it does not matter when
 * another one of the kind gets the next.
 */
record Taming(Item food) implements OnAnimal {
	/** Vanilla: {@code mobInteract} of their classes. A wolf is tamed with nothing that it eats. */
	private static final Map<EntityType<?>, Predicate<ItemStack>> LIKED = Map.of(EntityTypes.WOLF, stack -> stack.is(Items.BONE),
		EntityTypes.CAT, stack -> stack.is(ItemTags.CAT_FOOD), EntityTypes.PARROT, stack -> stack.is(ItemTags.PARROT_FOOD));

	@Override
	public List<EntityType<?>> kinds() {
		ItemStack stack = new ItemStack(food);
		return LIKED.entrySet().stream().filter(entry -> entry.getValue().test(stack)).<EntityType<?>>map(Map.Entry::getKey).toList();
	}

	/** {@inheritDoc} Vanilla: a click on one that is tamed feeds it or makes it sit or get up, or the player eats the fish themselves. */
	@Override
	public Unfit unfit(Animal animal) {
		return isTame(animal) ? Unfit.TAMED : animal instanceof Wolf wolf && wolf.isAngry() ? Unfit.ANGRY : null;
	}

	/** {@inheritDoc} Vanilla: the server tells of the animal before it tells what the player carries ({@code ServerLevel.tick}). */
	@Override
	public boolean worked(Animal animal, Before before) {
		return isTame(animal) || before.isAnswered();
	}

	@Override
	public boolean goesOn(Animal animal) {
		return !isTame(animal);
	}

	@Override
	public int patience(LocalPlayer player, EntityType<?> kind) {
		return Luring.patience(player, kind);
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Animal animal) {
		reply.put("tamed", isTame(animal)).put("left", Carried.count(player, food));
	}

	private static boolean isTame(Animal animal) {
		return ((TamableAnimal) animal).isTame();
	}
}
