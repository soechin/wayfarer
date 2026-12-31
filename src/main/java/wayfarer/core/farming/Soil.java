package wayfarer.core.farming;

/**
 * What there is to know of one place of a field.
 *
 * @param ground id of the block that a crop stands on there, or would stand on
 * @param turns  whether a hoe makes farmland of that block when there is only air above it
 * @param on     id of what is right above it
 * @param free   whether that is only air
 * @param ripe   whether it is a crop that is fully grown
 * @param light  whether there is enough light for a crop on farmland to grow
 */
public record Soil(String ground, boolean turns, String on, boolean free, boolean ripe, boolean light) {
}
