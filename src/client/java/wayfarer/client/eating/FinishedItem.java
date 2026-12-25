package wayfarer.client.eating;

/** How often the server has said that the player finished the item in use, such as food. Mixed into {@code LocalPlayer}. */
public interface FinishedItem {
	int wayfarer$finished();
}
