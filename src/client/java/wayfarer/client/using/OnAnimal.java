package wayfarer.client.using;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalRules.Unfit;

import java.util.List;

/** What the player does to an animal with one kind of item. Client thread only. */
interface OnAnimal {
	/** What the item does to animals, or null if it is not for any. */
	static OnAnimal of(Item item) {
		if (item == Items.SHEARS) return new Shearing();
		if (item == Items.BUCKET) return new Milking();
		Feeding feeding = new Feeding(item);
		return feeding.kinds().isEmpty() ? null : feeding;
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

	/** Why, when nothing has come of the click. */
	default Unfit unmoved() {
		return Unfit.UNMOVED;
	}

	/** Whether something drops by it. */
	default boolean drops() {
		return false;
	}

	/** Adds to the reply what has come of it, besides that. */
	default void tell(Kv reply, LocalPlayer player, Animal animal) {
	}
}
