package wayfarer.client.mixin;

import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads what the server says about an open furnace. Vanilla only shows it, as a flame and an arrow. */
@Mixin(AbstractFurnaceMenu.class)
public interface FurnaceMenuAccessor {
	/** The numbers by their index, such as {@code AbstractFurnaceBlockEntity.DATA_LIT_TIME}. */
	@Accessor("data")
	ContainerData wayfarer$data();
}
