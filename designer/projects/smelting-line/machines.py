"""The machines of the works. All of them run on hoppers, which hand on one item in 8 ticks as long as there are more."""

from components.blocks import Stack, between, facing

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
# How many furnaces a bank has. In the 56 ticks of its clock at most 7 items come. They pass from one empty hopper to the
# next in 7 ticks and follow each other in 8, so no two of them lie in the same of 8 hoppers when the furnaces are fed.
# With 7 the first two would meet above the last furnace, which would have twice as much to do as the others.
FURNACES = 8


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


def bank(a, x, y, z):
    """A row of furnaces from x on that smelt what comes in at (x, y + 3) and hand it on in the row at y. They take their
    fuel out of a conveyor that passes at (y + 2, z + 1).

    What goes in passes over all of them. The hoppers that feed the furnaces are locked but for 7 ticks in 56, so each
    takes one item of those that lie above them, and all burn at once.
    """
    last = x + FURNACES - 1
    for i in between(x, last):
        a.put(i, y + 1, z, facing("furnace", "north"))
        a.fill(i, y + 1, z, Stack(1, "bamboo_planks", 64))
        a.put(i, y + 2, z, facing("hopper", "down"))
        # The fuel comes from behind. With one open slot, a hopper does not hoard what other furnaces need.
        a.put(i, y + 1, z + 1, facing("hopper", "north"))
        a.fill(i, y + 1, z + 1, Stack(0, "bamboo_planks", 64), *(Stack(n, FILLER, 1, SHUT) for n in range(1, 5)))
    conveyor(a, "east", (x, y, z), (last, y, z))
    conveyor(a, "east", (x, y + 3, z), (last, y + 3, z))
    a.put(last + 1, y + 3, z, BODY)
    # The lock. The torch lights the wire above the blocks beside the feeding hoppers until the clock comes round.
    a.box(x, y + 2, z - 1, last, y + 2, z - 1, BODY)
    a.box(x, y + 3, z - 1, last, y + 3, z - 1, "redstone_wire")
    a.put(x + 1, y + 3, z - 2, facing("redstone_wall_torch", "south"))
    a.put(x + 1, y + 3, z - 3, BODY)
    a.put(x + 2, y + 2, z - 3, BODY)
    a.put(x + 2, y + 3, z - 3, comparator("east"))
    # The clock, whose first hopper stands beside the comparator.
    ring(a, x + 3, y + 3, z - 3, 4, 2)


def ready(a, x, y, z):
    """Stops the crafter at (x, y, z) while it could make the wrong thing or too much. A signal in the repeater west of the
    comparator that switches it does that.

    One stone alone becomes a button, and two a pressure plate. CrafterBlockEntity.getRedstoneSignal counts the slots
    that are closed or hold something, so all 9 are only when stone lies in each of the four open ones. A full composter
    gives 8, and what the comparator beside the crafter has more than that puts out the torch behind it. After the
    crafter has fired, this takes 8 ticks, and it fires again after 16.

    The other signal comes from the hopper at the end of the water. It gets through 10 pieces of wire when it is 10 or
    more, which means 206 bricks. The 114 for which there is room then are more than float at the same time, so none lies
    there until it disappears, even when the barrel is full.
    """
    a.box(x - 2, y - 1, z + 1, x, y - 1, z + 1, BODY)
    a.put(x - 2, y, z + 1, "composter[level=8]")
    a.put(x - 1, y, z + 1, comparator("west"))
    a.put(x, y, z + 1, comparator("north", "subtract"))
    a.put(x, y, z + 2, BODY)
    a.put(x - 1, y, z + 2, facing("redstone_wall_torch", "west"))
    a.put(x + 8, y - 1, z + 1, comparator("north"))
    a.box(x - 1, y - 1, z + 2, x + 8, y - 1, z + 2, "redstone_wire")
    a.put(x - 2, y - 1, z + 2, repeater("east"))
    # Below the hoppers that bring the stone, and up to the comparator.
    a.box(x - 3, y - 1, z - 1, x - 3, y - 1, z + 2, "redstone_wire")
    for i in (0, 1):
        a.put(x - 3 + i, y - 1 + i, z - 2, BODY)
        a.put(x - 3 + i, y + i, z - 2, "redstone_wire")
    a.put(x - 1, y, z - 2, BODY)
    a.put(x - 1, y + 1, z - 2, repeater("west"))


def order(a, x, y, z):
    """A crafter at (x, y, z) that makes 16 times stone bricks for each push of a button at (x + 10, y, z - 2).

    An item waits in a ring of 36 hoppers. The button lets it go, and until it is back after 35 * 7 = 245 ticks, the
    torch behind the comparator beside the crafter is lit. The comparator takes its own signal back over a repeater,
    which switches it on and off again once in 16 ticks, for the first time after 2. So the crafter fires 16 times, the
    last time after 2 + 15 * 16 = 242 ticks, for 4 bricks each. It does not while ready() says no.
    """
    a.put(x, y, z, "crafter[orientation=east_up]")
    a.fill(x, y, z, *(Stack(n) for n in (2, 5, 6, 7, 8)))
    # The bricks float to the counter behind glass.
    a.box(x + 1, y - 1, z - 1, x + 8, y - 1, z + 1, BODY)
    a.put(x + 8, y - 1, z, facing("hopper", "east"))
    a.put(x + 9, y - 1, z, facing("barrel", "east"))
    for k in (z - 1, z + 1):
        a.box(x + 1, y, k, x + 8, y, k, PANE)
    a.box(x + 1, y + 1, z, x + 8, y + 1, z, PANE)
    ready(a, x, y, z)
    a.extras.append(("Fill with water", f"{x + 1},{y},{z}"))
    # The comparator that switches itself on and off.
    a.box(x, y, z - 2, x, y, z - 1, BODY)
    a.box(x + 1, y, z - 2, x + 2, y, z - 2, BODY)
    a.box(x, y + 1, z - 1, x, y + 1, z, "redstone_wire")
    a.box(x + 1, y + 1, z - 1, x + 2, y + 1, z - 1, "redstone_wire")
    a.put(x + 2, y + 1, z - 2, "redstone_wire")
    a.put(x + 1, y + 1, z - 2, repeater("east", 3))
    a.put(x, y + 1, z - 2, comparator("north", "subtract"))
    a.put(x, y + 1, z - 3, facing("redstone_wall_torch", "south"))
    # The ring with the item that waits.
    a.put(x, y + 1, z - 4, BODY)
    a.put(x + 1, y, z - 4, BODY)
    a.put(x + 1, y + 1, z - 4, comparator("east"))
    ring(a, x + 2, y + 1, z - 4, 6, 6)
    # The button puts out the torch below the waiting item.
    a.put(x + 2, y - 1, z - 4, BODY)
    a.put(x + 2, y, z - 4, "redstone_torch")
    a.box(x + 3, y - 1, z - 4, x + 7, y - 1, z - 4, "redstone_wire")
    a.box(x + 7, y - 1, z - 3, x + 7, y - 1, z - 2, "redstone_wire")
    a.put(x + 8, y - 1, z - 2, BODY)
    a.put(x + 8, y, z - 2, "redstone_wire")
    a.put(x + 9, y, z - 2, BODY)
    a.put(x + 10, y, z - 2, "stone_button[face=wall,facing=east]")
