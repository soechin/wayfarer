package wayfarer.gametest.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where packets go in, to be carried over by a thread of its own. */
@Mixin(Connection.class)
public interface ConnectionChannel {
	@Accessor("channel")
	Channel wayfarer$channel();
}
