package wayfarer.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.LevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wayfarer.client.world.BrewSounds;

import java.util.HashSet;
import java.util.Set;

/** Remembers which brewing stands were done. Vanilla sends it only for the sound ({@code BrewingStandBlockEntity.doBrew}). */
@Mixin(ClientLevel.class)
public abstract class BrewSoundsMixin implements BrewSounds {
	@Unique
	private final Set<BlockPos> wayfarer$brewed = new HashSet<>();

	@Override
	public Set<BlockPos> wayfarer$takeBrewed() {
		Set<BlockPos> brewed = Set.copyOf(wayfarer$brewed);
		wayfarer$brewed.clear();
		return brewed;
	}

	@SuppressWarnings("unused") // Mixin calls it
	@Inject(method = "levelEvent(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/core/BlockPos;I)V", at = @At("HEAD"))
	private void wayfarer$hear(Entity source, int type, BlockPos pos, int data, CallbackInfo ci) {
		if (type == LevelEvent.SOUND_BREWING_STAND_BREW) wayfarer$brewed.add(pos.immutable());
	}
}
