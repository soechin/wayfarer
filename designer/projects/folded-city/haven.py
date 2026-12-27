"""A suspended market, an evacuation route through the clocks and a lookout over the spires."""

from components.blocks import LIGHT, between

from .model import (
    BEAM, BRASS, COPPER, DECK, IVORY, PATINA, TRAIL, WINDOW, attached, rail, workshop,
)

# Timber joints where the new floor enters the old masonry, given as floor Y and centre Z.
LOWER = (90, 143)
UPPER = (130, 65)
LANE = 120
CABINS = ((51, "orange"), (69, "light_blue"), (89, "red"), (103, "yellow"), (121, "green"))


def hatch(a, x, y, z):
    a.clear(x, y + 1, z - 1, x + 1, y + 3, z + 1)
    a.tile(x, z - 1, x + 1, z + 1, TRAIL, y)
    a.marker("east passage", x, y, z)


def cabin(a, x, y, z, color):
    a.ring(x - 4, z - 4, x + 4, z + 4, DECK, y + 1, 4)
    for i in (-4, 4):
        for j in (-4, 4):
            a.box(x + i, y + 1, z + j, x + i, y + 4, z + j, BEAM)
        a.box(x - 2, y + 2, z + i, x + 2, y + 3, z + i, WINDOW)
        a.box(x + i, y + 2, z - 2, x + i, y + 3, z + 2, WINDOW)
    # Salvaged sailcloth over a sealed deck, each stripe wraps over the ridge.
    a.tile(x - 5, z - 5, x + 5, z + 5, COPPER, y + 5)
    a.put(x, y + 5, z, LIGHT)
    a.cover(x - 5, z - 5, x + 5, z + 5, y + 5)
    for j in between(-5, 5):
        h = y + 6 + (5 - abs(j)) // 2
        a.box(x - 5, h - 1, z + j, x + 5, h, z + j, color + "_wool" if (j + 5) % 4 < 2 else IVORY)
    workshop(a, x - 2, y, z - 3)
    a.bed(x, y + 1, z + 2, "east", color)
    side = "west" if x > LANE else "east"
    a.door(x + (4 if side == "east" else -4), y, z, side, material="spruce")
    a.marker("cabin", x, y, z)


def footway(a, y, start, end, portal, homes):
    """Outline the union of the porches, the walkway and the clock access."""
    deck = {(x, z) for z in between(start, end) for x in between(LANE - 3, LANE + 3)}
    deck.update((x, z) for x in between(105, LANE) for z in between(portal - 3, portal + 3))
    if y == UPPER[0]:
        deck.update((u, v) for u in between(99, LANE) for v in between(139, 147))
    for x, z, _ in homes:
        deck.update((u, v) for u in between(x - 6, x + 6) for v in between(z - 6, z + 6))
    for x, z in sorted(deck):
        a.put(x, y, z, TRAIL if x == LANE else DECK)
        if z % 6 == 0:
            a.put(x, y - 1, z, BEAM)
        if x == 105 and abs(z - portal) <= 1 or y == LOWER[0] and z == start and abs(x - LANE) <= 2:
            continue
        if any((x + i, z + j) not in deck for i, j in ((-1, 0), (1, 0), (0, -1), (0, 1))):
            rail(a, x, y + 1, z)
    for x, z, color in homes:
        cabin(a, x, y, z, color)
    a.marker("observation deck", LANE, y, end - 1)


def village():
    a = attached("sail-market")
    a.local = True
    y, z = LOWER
    homes = [(LANE + (9 if n % 2 else -9), k, color) for n, (k, color) in enumerate(CABINS)]
    footway(a, y, 30, z + 3, z, homes)
    # Parabolic supports hang between pairs of timber bents.
    for x in (LANE - 2, LANE + 2):
        for k in between(33, 141):
            u = (k - 33) % 36 - 18
            h = 6 + u * u // 54
            if abs(u) == 18:
                a.box(x, y + 1, k, x, y + h + 1, k, BEAM)
                a.put(x, y + h + 2, k, LIGHT)
            a.box(x, y + h, k, x, y + h + 1, k, "iron_bars")
            if u % 6 == 0 and abs(u) != 18:
                a.put(x, y + h - 1, k, LIGHT)
    return a


def lookout():
    a = attached("needle-walk")
    y, z = UPPER
    footway(a, y, z - 3, 150, z, [(LANE + 9, 91, "orange"), (LANE - 9, 114, "light_blue")])
    a.marker("between the needles", 100, y, 143)
    for k in (75, 101, 126, 145):
        for x in (LANE - 3, LANE + 3):
            a.box(x, y + 1, k, x, y + 6, k, PATINA)
        a.tile(LANE - 3, k, LANE + 3, k, COPPER, y + 6)
        a.put(LANE, y + 6, k, LIGHT)
        a.put(LANE, y + 7, k, BRASS)
    return a
