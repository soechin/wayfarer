package wayfarer.client.world;

/**
 * The numbers the client gives its block changes, to tell whether the server has answered one. Until then the client shows
 * its own guess. Mixed into {@code ClientLevel}.
 */
public interface BlockChanges {
	/** The number of the last change sent to the server. */
	int wayfarer$lastSent();

	/** The number of the last change the server has answered; it has answered all before it, too. */
	int wayfarer$acknowledged();
}
