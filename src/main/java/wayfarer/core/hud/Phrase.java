package wayfarer.core.hud;

import java.util.List;

/**
 * A text for the player, which the client shows in the language of the game. What the AI is told is always English and does not come from here.
 *
 * @param key  in the language files of this mod, see {@link HudText}, or in those of vanilla, such as {@code item.minecraft.iron_pickaxe}
 * @param args what stands in the places of the text: phrases, or strings, which are the same in every language
 */
public record Phrase(String key, List<Object> args) {
	public Phrase(String key, Object... args) {
		this(key, List.of(args));
	}
}
