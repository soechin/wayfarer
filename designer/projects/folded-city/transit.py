"""Circulation built in world gravity. Coordinates of a landing refer to its floor."""

from components.blocks import LIGHT, between, facing

from .fold import height
from .haven import LANE, LOWER
from .model import (
    BANKS, BEAM, BRASS, COPPER, DECK, LEVELS, PATINA, RAIL,
    RIVER, SUMMIT, TEAL, TRAIL, attached, rail,
)

# The western stair of each pair runs on the south side. Both landings span the well.
LEFT, RIGHT = 113, 124
RISE = RIGHT - LEFT - 1


def gate(name, x, y, z):
    """Keep the lever's only possible support on the north, directly on the lamp."""
    a = attached(name + "-gate")
    a.box(x - 4, y + 1, z, x + 4, y + 4, z, TEAL)
    for side in (-1, 1):
        a.box(x + side, y + 1, z, x + side, y + 3, z, COPPER)
        a.put(x + 3 * side, y + 2, z, "redstone_lamp" if side > 0 else LIGHT)
    a.put(x, y + 3, z, BRASS)
    a.clear(x, y + 1, z, x, y + 2, z)
    a.marker("checkpoint", x, y, z + 2)
    a.marker("exit", x, y, z - 2)
    a.marker("signal", x + 3, y, z + 2)
    yield a
    # Part.door reserves the opening in this pass, then closes it in its own section.
    switches = attached(name + "-controls")
    for dz in (-1, 1):
        switches.put(x, y + 1, z + dz, "stone_pressure_plate")
    switches.put(x + 3, y + 2, z + 1, facing("lever", "south"))
    switches.door(x, y, z, "north", material="iron")
    yield switches


def river_bridges():
    a = attached("canal-bridges")
    a.local = True
    for z in (101, 168, 202):
        for i in between(-12, 12):
            h = min(4, 13 - abs(i))
            x = RIVER + i
            for k in between(z - 3, z + 3):
                if abs(k - z) == 3:
                    rail(a, x, h + 1, k)
                    a.put(x, h, k, BEAM)
                elif abs(i) >= 9:
                    a.step(x, h, k, "east" if i < 0 else "west", "spruce")
                else:
                    a.put(x, h, k, TRAIL if k == z else DECK)
                if h > 1:
                    a.put(x, h - 1, k, BEAM)
                if abs(i) in (6, 7):
                    a.box(x, 1, k, x, 2, k, PATINA)
        a.marker("canal crossing", RIVER, 4, z)
    return a


def viaduct():
    """Nine flights to the first concourse, with a level rest after every ten stairs."""
    a = attached("long-ascent")
    flights = LEVELS[0] // RISE
    for n in range(flights):
        z = 143 - n * (RISE + 3)
        for j in range(RISE + (3 if n + 1 < flights else 0)):
            y = n * RISE + min(j + 1, RISE)
            k = z - j
            for x in between(124, 130):
                # The entire pier below the landing travels with this flight.
                a.runs[x, k] = n
                if x in (124, 130):
                    a.put(x, y, k, COPPER)
                    rail(a, x, y + 1, k)
                elif j < RISE:
                    a.step(x, y, k, "north", "spruce")
                else:
                    a.put(x, y, k, TRAIL)
                if y > 1:
                    a.put(x, y - 1, k, BEAM)
        k = z - RISE + 1
        for x in (124, 129):
            for y in between(height(k) + 1, (n + 1) * RISE - 2):
                a.box(x, y, k, x + 1, y, k, TEAL if y % 6 else PATINA)
                if y % 10 == 0:
                    a.box(126, y, k, 128, y, k, LIGHT if y % 20 else COPPER)
    return a


def switchbacks():
    a = attached("high-stair")
    a.local = True
    for i, base in enumerate(range(LEVELS[0], SUMMIT + 1, RISE)):
        west = i % 2 == 0
        left, right = (RIGHT, 128) if west else (109, LEFT)
        a.tile(left, 13, right, 23, DECK, base)
        for z in between(13, 23):
            rail(a, right if west else left, base + 1, z)
        for x in between(left, right):
            if base != SUMMIT:
                a.put(x, base + 1, 13, RAIL)
            if base not in LEVELS:
                a.put(x, base + 1, 23, RAIL)
        # Close the gap between the incoming and outgoing flights.
        a.box(left if west else right, base + 1, 17, left if west else right, base + 1, 19, RAIL)
        if base == LEVELS[0]:
            a.box(left, base + 1, 14, left, base + 1, 16, RAIL)
        if base == SUMMIT:
            a.box(right, base + 1, 13, right, base + 1, 16, RAIL)
        a.marker("landing", left + 2, base, 18)
        if base in LEVELS:
            a.tile(left, 24, right, 24, TRAIL, base)
            for x in (left, right):
                a.put(x, base + 1, 24, RAIL)
        if base == SUMMIT:
            a.tile(left, 3, right, 12, TRAIL, base)
            a.tile(right + 1, 3, BANKS[0] - 1, 9, DECK, base)
            for x in between(left, BANKS[0] - 1):
                a.put(x, base + 1, 3, RAIL)
                if x > right:
                    a.put(x, base + 1, 9, RAIL)
            for z in between(4, 12):
                a.put(left, base + 1, z, RAIL)
                if z > 9:
                    a.put(right, base + 1, z, RAIL)
            a.marker("headwaters", BANKS[0] - 2, base, 5)
            break
        lane = 21 if west else 15
        for j in between(1, RISE):
            x = RIGHT - j if west else LEFT + j
            for z in between(lane - 2, lane + 2):
                y = base + j
                a.put(x, y - 1, z, BEAM)
                if abs(z - lane) == 2:
                    a.put(x, y, z, COPPER)
                    rail(a, x, y + 1, z)
                else:
                    a.step(x, y, z, "west" if west else "east", "spruce")
    for x in (109, 128):
        for z in (13, 23):
            a.box(x, LEVELS[0], z, x, SUMMIT, z, BEAM)
            for y in range(LEVELS[0] + 5, SUMMIT, RISE):
                a.put(x, y, z, LIGHT)
                a.put(x + (1 if x == 109 else -1), y, z, COPPER)
    return a


def gallery(y, spans):
    """A transverse service walk. The new deck runs through each fallen high-rise."""
    a = attached(f"gallery-{y}")
    a.local = True
    landing = range(109, LEFT + 1) if (y - LEVELS[0]) // RISE % 2 else range(RIGHT, 129)
    for x in between(5, 235):
        inside = any(lo <= x <= hi for lo, hi in spans)
        for z in between(25, 29):
            a.put(x, y, z, TRAIL if z == 27 else DECK)
            if not inside and z in (25, 29):
                if z == 25 and x in landing:
                    continue
                if z == 29 and y == LOWER[0] and (124 <= x <= 130 or abs(x - LANE) <= 2):
                    continue
                rail(a, x, y + 1, z)
                a.put(x, y - 1, z, COPPER)
        if x in (5, 235):
            a.box(x, y + 1, 25, x, y + 1, 29, RAIL)
    for x in (6, 234):
        a.marker("end of concourse", x, y, 27)
    return a
