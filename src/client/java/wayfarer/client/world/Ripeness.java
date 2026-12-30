package wayfarer.client.world;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Whether a crop is fully grown. */
public final class Ripeness {
	private Ripeness() {
	}

	/**
	 * Vanilla: a crop grows until its {@code age} is the highest that this kind has ({@code CropBlock.isMaxAge} and {@code MAX_AGE} of the others).
	 *
	 * @param crop a block that has an {@code age}
	 */
	public static boolean isRipe(BlockState crop) {
		Property<?> age = crop.getBlock().getStateDefinition().getProperty("age");
		return crop.getValue(age).equals(age.getPossibleValues().getLast());
	}
}
