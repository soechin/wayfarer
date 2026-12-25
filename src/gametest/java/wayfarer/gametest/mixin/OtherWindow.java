package wayfarer.gametest.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Decides whether another window is in front. The test framework ignores what the system says, and has the game always in front. */
@Mixin(Window.class)
public interface OtherWindow {
	@Accessor("focused")
	void wayfarer$setFocused(boolean focused);
}
