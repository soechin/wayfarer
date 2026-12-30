package wayfarer.client.using;

import net.minecraft.world.entity.animal.Animal;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.AnimalProgress;
import wayfarer.core.using.UseRules;

import java.util.HashSet;
import java.util.Set;

/** How far one call has come with an item on animals. That can take several actions, with a walk before each. Client thread only. */
final class AnimalUses {
	/** Those with which nothing has come of a click. */
	final Set<Animal> unmoved = new HashSet<>();
	private AnimalProgress progress;

	/** @param patience for how many game ticks the player waits in the whole call until they can click */
	AnimalProgress progress(int patience) {
		if (progress == null) progress = new AnimalProgress(patience);
		return progress;
	}

	/** The error with how often the call has used the item before that. */
	ToolResult after(ToolResult error) {
		return progress == null ? error : UseRules.after(error, progress.uses());
	}
}
