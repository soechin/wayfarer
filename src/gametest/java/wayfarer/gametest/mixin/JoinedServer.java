package wayfarer.gametest.mixin;

import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Decides which server the player has chosen from the list. */
@Mixin(ClientCommonPacketListenerImpl.class)
public interface JoinedServer {
	@Mutable
	@Final
	@Accessor("serverData")
	void wayfarer$setServerData(ServerData server);
}
