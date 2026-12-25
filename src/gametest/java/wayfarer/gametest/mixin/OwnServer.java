package wayfarer.gametest.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Decides whether the world is one on this computer: the game takes it for one on a server when this is null. */
@Mixin(Minecraft.class)
public interface OwnServer {
	@Accessor("singleplayerServer")
	void wayfarer$setSingleplayerServer(IntegratedServer server);
}
