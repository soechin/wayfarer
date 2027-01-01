package wayfarer.gametest.mixin;

import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Has the world count as open to others, without opening it to the network: vanilla tells who sleeps only there ({@code ServerLevel.announceSleepStatus}). */
@Mixin(IntegratedServer.class)
public interface PublishedServer {
	@Accessor("publishedPort")
	void wayfarer$setPublishedPort(int port);
}
