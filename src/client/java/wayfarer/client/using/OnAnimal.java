package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;
import java.util.stream.Stream;

/** What the player does to an animal with one kind of item. Client thread only. */
interface OnAnimal {
	/**
	 * What the item does to animals; empty if it is not for any. When it does several things to a kind, the first is done as long as there is an animal for it: a hurt cat of
	 * the player is healed before a wild one is tamed.
	 */
	static List<OnAnimal> of(Item item) {
		if (item == Items.SHEARS) return List.of(new Shearing());
		if (item == Items.BUCKET) return List.of(new Milking());
		return Stream.<OnAnimal>of(new Feeding(item), new Healing(item), new Taming(item)).filter(use -> !use.kinds().isEmpty()).toList();
	}

	/** The kinds of animals it is for. */
	List<EntityType<?>> kinds();

	/** Why the player cannot use it on any animal now, or null. */
	default ToolResult refusal(LocalPlayer player) {
		return null;
	}

	/** Why it does nothing to this animal now, as far as the client knows, or null. */
	Unfit unfit(Animal animal);

	/** Whether the server has let the player use it on the animal. */
	default boolean worked(Animal animal, Before before) {
		return before.usedUp();
	}

	/** Whether it is not all that the player wants of the animal, so that they use another one as long as they have one. */
	default boolean goesOn(Animal animal) {
		return false;
	}

	/** Why, when nothing has come of the click. */
	default Unfit unmoved() {
		return Unfit.UNMOVED;
	}

	/** For how many game ticks the player waits in a call until they can click on an animal of the kind. */
	default int patience(LocalPlayer player, EntityType<?> kind) {
		return WaitLimits.BLOCKED;
	}

	/** Whether something drops by it. */
	default boolean drops() {
		return false;
	}

	/** Adds to the reply what has come of it, besides that. */
	default void tell(Kv reply, LocalPlayer player, Animal animal) {
	}
}
