package wayfarer.client.world;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import wayfarer.core.observe.Effect;

import java.util.List;

/** The effects on the player, as the rules see them. Client thread only. */
public final class Effects {
	private Effects() {
	}

	/** Those that are on the player now. */
	public static List<Effect> on(LocalPlayer player) {
		return player.getActiveEffects().stream().map(Effects::of).toList();
	}

	public static Effect of(MobEffectInstance effect) {
		return new Effect(id(effect.getEffect().value()), effect.getAmplifier(), effect.isInfiniteDuration() ? Effect.ENDLESS : effect.getDuration());
	}

	/** The id as the AI is told it, without {@code minecraft:}. */
	public static String id(MobEffect effect) {
		return BuiltInRegistries.MOB_EFFECT.getKey(effect).toShortString();
	}
}
