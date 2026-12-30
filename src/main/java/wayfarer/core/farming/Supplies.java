package wayfarer.core.farming;

/** What the player carries for a field. */
public interface Supplies {
	/** How many of what is planted for that crop. */
	int seeds(Crop crop);

	FieldRules.Hoe hoe();

	/** Whether the inventory has room for what one of that crop drops. */
	boolean hasRoom(Crop crop);
}
