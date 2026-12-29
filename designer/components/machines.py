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
SLOTS = 9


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


def crafter(a, x, y, z, *open_slots, stacks=()):
    """It hands on to the east what it makes from these slots. A click has closed the others."""
    a.put(x, y, z, "crafter[orientation=east_up]")
    stacks = [*(Stack(n) for n in range(SLOTS) if n not in open_slots), *stacks]
    if stacks:
        a.fill(x, y, z, *stacks)


def full(a, x, y, z, toward, column):
    """A comparator at (x, y, z) that gives a signal of 9 while the crafter in that direction holds something in each slot
    that is open, and none before.

    CrafterBlockEntity.getRedstoneSignal counts the slots that are closed or hold something. The comparator lets that
    through when it is as much as what comes from the side. There, in this column, another one reads from a crafter whose
    nine slots are all closed.
    """
    step = 1 if column > x else -1
    a.put(x, y, z, comparator(toward))
    for i in range(column, column + 2 * step, step):
        a.put(i, y - 1, z, BODY)
    a.put(column, y, z, comparator("east" if step > 0 else "west"))
    crafter(a, column + step, y, z)


def press(a, x, y, z, side, *open_slots):
    """A crafter that works by itself. It fires when each open slot holds something, so it never makes what fewer items
    would give, and then once in 20 ticks as long as there is more.

    What makes it do so lies on this side, north or south, and reaches 4 there, 3 to the west and 1 to the east. The
    comparator reads through the block beside the crafter. The same block passes the signal on to the crafter, with less
    than the 15 that would hide the crafter from the comparator. A repeater takes the signal back to the comparator, which
    goes out and on again. A signal in the wire at (x, y, z + 4) or west of it stops the crafter.
    """
    d = 1 if side == "south" else -1
    back = "north" if side == "south" else "south"
    crafter(a, x, y, z, *open_slots)
    a.put(x, y, z + d, BODY)
    a.put(x, y - 1, z + 2 * d, BODY)
    full(a, x, y, z + 2 * d, back, x - 2)
    a.put(x - 1, y - 1, z + 2 * d, BODY)
    a.put(x - 1, y, z + 2 * d, "redstone_wire")
    # Back to the block beside the crafter, over glass where another crafter may stand.
    a.put(x, y, z + 3 * d, BODY)
    for j, floor in ((1, PANE), (2, BODY), (3, BODY)):
        a.put(x + 1, y, z + j * d, floor)
        a.put(x + 1, y + 1, z + j * d, "redstone_wire")
    a.put(x, y + 1, z + d, "redstone_wire")
    a.put(x, y + 1, z + 3 * d, "redstone_wire")
    # The way back to the comparator.
    a.put(x - 1, y - 1, z + 3 * d, BODY)
    a.put(x - 1, y, z + 3 * d, repeater(side, 4))
    for i in (x - 1, x):
        a.put(i, y - 1, z + 4 * d, BODY)
        a.put(i, y, z + 4 * d, "redstone_wire")
    a.put(x, y + 1, z + 4 * d, BODY)


def feeder(a, x, y, z):
    """A hopper at (x, y, z) that lets one item down in 112 ticks, which a blast furnace needs 100 for. So nothing waits in
    the furnace, and it stops soon after the clock does. That one is a ring whose last hopper, at (x + 5, y, z - 2), has
    its east side free for a signal that holds it."""
    a.put(x, y, z, facing("hopper", "down"))
    a.put(x, y, z - 1, facing("redstone_wall_torch", "south"))
    a.put(x, y, z - 2, BODY)
    a.put(x + 1, y - 1, z - 2, BODY)
    a.put(x + 1, y, z - 2, comparator("east"))
    ring(a, x + 2, y, z - 2, 4, 4)


def busy(a, x, y, z, side):
    """A signal at (x, y, z + 3) on this side of a hopper while something lies in it."""
    d = 1 if side == "south" else -1
    back = "north" if side == "south" else "south"
    a.put(x, y, z + d, comparator(back))
    a.put(x, y, z + 2 * d, repeater(back))
    a.put(x, y, z + 3 * d, "redstone_wire")
    for j in (1, 2, 3):
        a.put(x, y - 1, z + j * d, BODY)


def grove(a, x, y, z, length):
    """Two rows of bamboo that cut themselves, back to back, and hoppers below them at y that hand on to the east.

    An observer sees the third piece grow, and the pistons of both rows push the second one away, whereupon the third
    falls, too. The first stays and grows on. What falls lies on mud, which is lower than a block, so that the hopper below
    reaches it: HopperBlockEntity.suckInItems takes nothing through a whole block.
    """
    last = x + length - 1
    a.box(x, y + 3, z, last, y + 3, z, BODY)
    a.box(x, y + 4, z, last, y + 4, z, "redstone_wire")
    # No monster comes into being on glass.
    a.box(x, y + 5, z - 3, last, y + 5, z + 3, PANE)
    for d, side in ((-1, "north"), (1, "south")):
        row = z + 2 * d
        a.box(x, y, row, last, y, row, facing("hopper", "east"))
        a.box(x, y + 1, row, last, y + 1, row, "mud")
        a.box(x, y + 2, row, last, y + 2, row, "bamboo")
        a.box(x, y + 2, z + d, last, y + 2, z + d, BODY)
        a.box(x, y + 3, z + d, last, y + 3, z + d, facing("piston", side))
        a.box(x, y + 4, z + d, last, y + 4, z + d, facing("observer", side))
        # Glass all around, so that nothing falls beside the mud.
        a.box(x - 1, y + 1, z + 3 * d, last + 1, y + 4, z + 3 * d, PANE)
        for i in (x - 1, last + 1):
            a.box(i, y + 1, row, i, y + 4, row, PANE)
