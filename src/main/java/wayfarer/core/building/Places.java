package wayfarer.core.building;

import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.stream.Stream;

/** Where a player can be. What is asked about a block takes no longer where there are many of them than where there are few. */
public interface Places {
	boolean has(Pos place);

	/** All of them. */
	Stream<Pos> stream();

	/** Those between these two corners. */
	List<Pos> between(Pos low, Pos high);

	/** What {@link #hasGrown} is to be asked with from now on. */
	default int time() {
		return 0;
	}

	/** Whether any between these two corners can have come to them since a {@link #time}. So whoever has found none there has to look again only then. */
	default boolean hasGrown(Pos low, Pos high, int since) {
		return false;
	}
}
