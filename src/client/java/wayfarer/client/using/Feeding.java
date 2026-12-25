package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FlowerBlock;
import wayfarer.client.world.Carried;
import wayfarer.core.result.Kv;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;
import java.util.Map;

/** Feeds an animal. A grown one is then ready to have young with another one that was fed, and a young one grows faster. */
record Feeding(Item food) implements OnAnimal {
	/**
	 * What animals eat to have young. Vanilla: {@code isFood} of their classes. Not here: those that have to be tamed or won over first, such
	 * as wolves, horses and ocelots; hoglins, which attack; happy ghasts, of which only young ones eat; and pandas, which eat bamboo also when
	 * nothing comes of it. A camel counts as tamed from the start ({@code Camel.isTamed}), and does not take the player on its back when they
	 * hold what it eats.
	 */
	private static final Map<EntityType<?>, TagKey<Item>> FOOD = Map.ofEntries(Map.entry(EntityTypes.ARMADILLO, ItemTags.ARMADILLO_FOOD),
		Map.entry(EntityTypes.AXOLOTL, ItemTags.AXOLOTL_FOOD), Map.entry(EntityTypes.BEE, ItemTags.BEE_FOOD),
		Map.entry(EntityTypes.CAMEL, ItemTags.CAMEL_FOOD), Map.entry(EntityTypes.CHICKEN, ItemTags.CHICKEN_FOOD),
		Map.entry(EntityTypes.COW, ItemTags.COW_FOOD),
		Map.entry(EntityTypes.FOX, ItemTags.FOX_FOOD), Map.entry(EntityTypes.FROG, ItemTags.FROG_FOOD),
		Map.entry(EntityTypes.GOAT, ItemTags.GOAT_FOOD), Map.entry(EntityTypes.MOOSHROOM, ItemTags.COW_FOOD),
		Map.entry(EntityTypes.PIG, ItemTags.PIG_FOOD), Map.entry(EntityTypes.RABBIT, ItemTags.RABBIT_FOOD),
		Map.entry(EntityTypes.SHEEP, ItemTags.SHEEP_FOOD), Map.entry(EntityTypes.SNIFFER, ItemTags.SNIFFER_FOOD),
		Map.entry(EntityTypes.STRIDER, ItemTags.STRIDER_FOOD), Map.entry(EntityTypes.TURTLE, ItemTags.TURTLE_FOOD));

	@Override
	public List<EntityType<?>> kinds() {
		ItemStack stack = new ItemStack(food);
		return FOOD.entrySet().stream().filter(entry -> stack.is(entry.getValue()) && !(entry.getKey() == EntityTypes.BEE && harmsBees()))
			.<EntityType<?>>map(Map.Entry::getKey).toList();
	}

	/** Vanilla ({@code Bee.mobInteract}): wither roses and open eyeblossoms are bee food, too, but a bee only takes harm from them. */
	private boolean harmsBees() {
		return food instanceof BlockItem item && item.getBlock() instanceof FlowerBlock flower && flower.getBeeInteractionEffect() != null;
	}

	/** {@inheritDoc} Vanilla ({@code Armadillo.mobInteract}): one that is rolled up takes nothing, and the player would eat the food themselves. */
	@Override
	public Unfit unfit(Animal animal) {
		return animal instanceof Armadillo armadillo && armadillo.isScared() ? Unfit.ROLLED_UP : null;
	}

	/** {@inheritDoc} Vanilla: the client does not know when an animal was fed or had young. */
	@Override
	public Unfit unmoved() {
		return Unfit.NOT_HUNGRY;
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Animal animal) {
		reply.put("baby", animal.isBaby() ? true : null).put("left", Carried.count(player, food));
	}
}
