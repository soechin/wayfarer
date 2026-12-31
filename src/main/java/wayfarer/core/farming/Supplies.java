package wayfarer.core.farming;

/** What the player carries for a field. */
public interface Supplies {
	/** How many of what is planted for that crop, but for those in the off hand. */
	int seeds(Crop crop);

	/** Whether there are such in the off hand, from where the player does not plant. */
	boolean hasInOffHand(Crop crop);

	FieldRules.Hoe hoe();

	/** Whether the inventory has room for what one of that crop drops. */
	boolean hasRoom(Crop crop);
}
