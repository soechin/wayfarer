package wayfarer.client.tools;

/** What the AI reads in the same words in every tool that lists animals. */
final class PetText {
	/** How to read what {@code MobSight} tells of a tame one. */
	static final String LINES = "A tame animal has more in brackets, such as wolf[yours,sitting,health=12/40]: yours is your own pet, and tame is somebody else's, or a "
		+ "horse or the like, of which your game is not told the owner; sitting is there when it sits, and health= when it is yours and hurt. ";

	private PetText() {
	}
}
