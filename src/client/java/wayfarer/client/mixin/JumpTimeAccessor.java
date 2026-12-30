package wayfarer.client.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Sets for how long another press of jump begins or ends flying. Vanilla begins to count with the first press ({@code LocalPlayer.aiStep}). */
@Mixin(Player.class)
public interface JumpTimeAccessor {
	@Accessor("jumpTriggerTime")
	void wayfarer$setJumpTriggerTime(int ticks);
}
