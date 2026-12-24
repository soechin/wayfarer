package wayfarer.gametest.mixin;

import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reaches the entities of a world by the 16 blocks in each direction that they are in, which the server shows or hides together. */
@Mixin(PersistentEntitySectionManager.class)
public interface EntitySections {
	@Accessor("sectionStorage")
	EntitySectionStorage<?> wayfarer$sections();
}
