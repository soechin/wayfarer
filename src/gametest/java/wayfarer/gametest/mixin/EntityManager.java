package wayfarer.gametest.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reaches what decides which entities of a world the players are shown. */
@Mixin(ServerLevel.class)
public interface EntityManager {
	@Accessor("entityManager")
	PersistentEntitySectionManager<Entity> wayfarer$entityManager();
}
