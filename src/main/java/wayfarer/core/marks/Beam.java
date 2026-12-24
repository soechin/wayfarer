package wayfarer.core.marks;

import wayfarer.core.nav.Way.Spot;

import java.util.ArrayList;
import java.util.List;

/**
 * The lights at the goal of a walk: a ring on the floor, and above it a beam of lights that gets thinner toward its top.
 *
 * @param height 0 for a goal that is so near that the beam would be in the way of the view
 * @param radius of the beam at its foot
 */
public record Beam(Spot goal, double height, double radius) {
	/** Design choice: right in front of the player a beam hides what is behind it, and the ring is enough. */
	static final double TOO_NEAR = 3;
	/** Design choice: about as high as a small tree, so that it does not stand out more than it has to. */
	static final double LOWEST = 5;
	/** Design choice: from 40 blocks away it shows above the trees and hills before it, which one of 10 blocks did not in a drawing. */
	static final double HIGHEST = 20;
	/** Derived: the highest one at 40 blocks. */
	private static final double HEIGHT_PER_BLOCK = 0.5;
	/** Design choice: a high beam is seen from afar, where a narrow one would be thinner than a pixel. */
	private static final double NARROWEST = 0.26;
	private static final double WIDEST = 0.48;
	/** Design choice: how many lights there are to a block of height, so that they look like a beam and not like single lights. */
	private static final int DENSITY = 28;
	private static final int RING_MOTES = 14;
	/** Design choice: just inside the block. */
	private static final double RING_RADIUS = 0.45;
	private static final double RING_SIZE = 0.8;
	private static final double SMALLEST = 0.5;
	/** How much smaller and nearer to the middle the lights are at the top. */
	private static final double TAPER = 0.4;

	/** @param distance from the eyes of the player to the goal */
	public static Beam at(Spot goal, double distance) {
		if (distance < TOO_NEAR) return new Beam(goal, 0, 0);
		double height = Math.clamp(distance * HEIGHT_PER_BLOCK, LOWEST, HIGHEST);
		return new Beam(goal, height, NARROWEST + (WIDEST - NARROWEST) * (height - LOWEST) / (HIGHEST - LOWEST));
	}

	public List<Mote> ring() {
		List<Mote> motes = new ArrayList<>();
		for (int i = 0; i < RING_MOTES; i++) motes.add(around((double) i / RING_MOTES, RING_RADIUS, 0, RING_SIZE));
		return motes;
	}

	/** How many lights the beam needs at any time. */
	public int motes() {
		return (int) Math.round(height * DENSITY);
	}

	/**
	 * One light of the beam, for four random numbers from 0 to 1. The higher up, the fewer there are.
	 *
	 * @param rise from the foot to the top
	 * @param turn around the middle
	 * @param out  from the middle to the side
	 * @param size from the smallest to the largest
	 */
	public Mote mote(double rise, double turn, double out, double size) {
		// Derived: the density falls evenly to 0 at the top, and the square root of an even number spreads like that.
		double up = 1 - Math.sqrt(1 - rise);
		double taper = 1 - TAPER * up;
		return around(turn, radius * Math.sqrt(out) * taper, up * height, (SMALLEST + (1 - SMALLEST) * size) * taper);
	}

	/** The light in this direction from the middle, {@code from} blocks away and {@code up} blocks above the foot. */
	private Mote around(double turn, double from, double up, double size) {
		double angle = turn * 2 * Math.PI;
		return new Mote(goal.x() + Math.cos(angle) * from, goal.y() + Trail.ABOVE_FLOOR + up, goal.z() + Math.sin(angle) * from, size);
	}
}
