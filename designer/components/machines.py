"""Machines that the works of several projects are made of. Hoppers hand on one item in 8 ticks as long as there are more."""

from .blocks import Stack, facing

BODY = "polished_deepslate"
PANE = "glass"
# HopperBlockEntity puts an item only on others of its kind. One with a name matches nothing that a player brings, so it
# keeps a slot shut. Paper does not burn, so a furnace takes none of it.
FILLER = "paper"
SHUT = "Filter"
# AbstractContainerMenu.getRedstoneSignalFromContainer: 1 + 14 * (items / 64 / 5 slots), rounded down. So 22 items in
# a hopper give a signal of 1 and 23 one of 2, and 4 of the 22 are fillers.
SORTED = 18
SIDES = {(1, 0, 0): "east", (-1, 0, 0): "west", (0, 0, 1): "south", (0, 0, -1): "north", (0, -1, 0): "down"}


def comparator(source, mode="compare"):
    return f"comparator[facing={source},mode={mode}]"


def repeater(source, delay=1):
    return f"repeater[facing={source},delay={delay}]"


def conveyor(a, side, *corners):
    """Hoppers from the first of these places over each corner to the last one, which hands on to this side."""
    places = [corners[0]]
    for corner in corners[1:]:
        while places[-1] != corner:
            places.append(tuple(p + (q > p) - (q < p) for p, q in zip(places[-1], corner)))
    for place, after in zip(places, places[1:]):
        a.put(*place, facing("hopper", SIDES[tuple(q - p for p, q in zip(place, after))]))
    a.put(*places[-1], facing("hopper", side))


def sorter(a, x, y, z, item):
    """The slice of the sorter that takes one kind of item out of the row of hoppers at (x, y, z) and hands it on to the
    east, two below. It reaches 3 to the west.

    The filter below the row lets go of an item only while it holds more than SORTED of them: the comparator then
    gives a signal of 2, which reaches the repeater, and the torch that locks the hopper below goes out.
    """
    a.box(x - 3, 1, z, x - 1, y - 4, z, BODY)
    a.put(x, y - 1, z, facing("hopper", "west"))
    a.fill(x, y - 1, z, Stack(0, item, SORTED), *(Stack(n, FILLER, 1, SHUT) for n in range(1, 5)))
    a.put(x, y - 2, z, facing("hopper", "east"))
    # One item always stays behind here when it locks. With this one in it from the beginning, as many come out as went in.
    a.fill(x, y - 2, z, Stack(0, item))
    a.box(x - 2, y - 2, z, x - 1, y - 2, z, BODY)
    a.put(x - 1, y - 1, z, comparator("east"))
    a.put(x - 2, y - 1, z, "redstone_wire")
    a.put(x - 3, y - 3, z, BODY)
    a.put(x - 3, y - 2, z, "redstone_wire")
    a.put(x - 2, y - 3, z, repeater("west"))
    a.put(x - 1, y - 3, z, BODY)
    a.put(x, y - 3, z, facing("redstone_wall_torch", "east"))


def loop(columns, rows):
    """A closed way over a grid with an even number of rows, from its southwest corner."""
    places = [(0, k) for k in range(rows)]
    for k in reversed(range(rows)):
        across = range(1, columns)
        places += [(i, k) for i in (across if (rows - 1 - k) % 2 == 0 else reversed(across))]
    return [(i, -k) for i, k in places]


def ring(a, x, y, z, columns, rows):
    """Hoppers that hand one item around. It begins in the first one, at (x, y, z), and the rows follow to the north.

    HopperBlockEntity.tryMoveInItem lets a hopper that was empty wait 7 ticks, whichever of the two ticks first. So the
    item stays 7 ticks in each, also after the world was loaded anew.
    """
    places = loop(columns, rows)
    for (i, k), (u, v) in zip(places, places[1:] + places[:1]):
        a.put(x + i, y, z + k, facing("hopper", SIDES[u - i, 0, v - k]))
    a.fill(x, y, z, Stack(0, FILLER, 1, "Clock"))
