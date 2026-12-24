package wayfarer.client.storing;

import wayfarer.core.storing.ChestRules.Way;

import java.util.List;

/**
 * What the AI wants of a chest.
 *
 * @param way   null to only look into it
 * @param items ids of what to move, each once
 * @param count how many of it when there is one, or null for all
 */
public record Order(Way way, List<String> items, Integer count) {
}
