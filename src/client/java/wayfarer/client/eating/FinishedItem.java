package wayfarer.client.eating;

/** Whether the server has said that the player finished the item in use, such as food. Mixed into {@code LocalPlayer}. */
public interface FinishedItem {
	/** Whether it has said so since {@link #wayfarer$forgetFinished}. */
	boolean wayfarer$finished();

	void wayfarer$forgetFinished();
}
