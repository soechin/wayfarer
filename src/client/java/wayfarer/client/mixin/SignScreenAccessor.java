package wayfarer.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Writes on a sign without typing. */
@Mixin(AbstractSignEditScreen.class)
public interface SignScreenAccessor {
	/**
	 * The four lines that vanilla sends to the server when the screen closes. Unlike what a player types, what is put here does not show on the
	 * client's own sign before the server has told it.
	 */
	@Accessor("messages")
	String[] wayfarer$lines();

	/** The side that the server has opened. */
	@Accessor("slot")
	SignTextSlot wayfarer$slot();
}
