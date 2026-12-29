"""Where the machines stand. Everything falls from the deck on the west side to the counter in the east."""

from components.blocks import LIGHT, Part, Stack, facing
from components.labels import table
from components.machines import BODY, PANE, conveyor, sorter

from .machines import FURNACES, bank, order

labels = table(__file__)
WIDTH, DEPTH = 38, 30
ENTRY = (WIDTH - 1, 0, 14)
GROUND, FLOOR = "smooth_stone", "polished_andesite"
# The goods run south from the chest at START in hoppers below the deck at x = SORTER. The fuel leaves them first, and the
# other goods go on two below.
DECK, TOP, ROW, SORTER, START = 11, 10, 8, 4, 3
FUEL_ITEM, FUEL_SORTER = "bamboo_planks", 6
FIRST = 7
LAST = FIRST + FURNACES - 1
COUNTER = 32
# Each bank lies one below the one before, because the fuel passes them one after the other and hoppers never lift.
LINES = {9: ("cobblestone", 3), 16: ("sand", 2), 23: ("raw_iron", 1)}
STONE = min(LINES)
REST = 26
DECK_END = 8
SAMPLES = 12


def floor(block, y):
    return y == 0 or y == DECK and block in (FLOOR, LIGHT)


def ground():
    a = Part("ground")
    a.tile(0, 0, WIDTH - 1, DEPTH - 1, GROUND)
    a.lights(3, 3, WIDTH - 1, DEPTH - 1, 0, 6)
    return a


def deck(a):
    """Where the player pours in what they have, with the stairs that lead up to it."""
    a.box(1, DECK, 0, DECK_END, DECK, START + 2, FLOOR)
    a.lights(2, 1, DECK_END, START + 2, DECK, 4)
    for x in (1, DECK_END):
        for z in (0, START + 2):
            a.box(x, 1, z, x, DECK - 1, z, BODY)
    a.box(SORTER - 1, DECK + 1, START - 1, SORTER, DECK + 2, START - 1, BODY)
    a.put(SORTER - 1, DECK + 1, START, "chest[facing=south,type=right]")
    a.put(SORTER, DECK + 1, START, "chest[facing=south,type=left]")
    a.sign(SORTER, DECK + 2, START, "south", *labels["input"])
    a.sign(SORTER - 1, DECK + 2, START, "south", *labels["goods"])
    a.marker("input", SORTER + 1, DECK, START + 1)
    for j in range(DECK):
        x = DECK_END + DECK - j
        for z in range(START):
            a.step(x, j + 1, z, "west", "stone_brick")
            if j:
                a.put(x, j, z, BODY)


def sorting(a):
    turn = FUEL_SORTER + 1
    # What no filter takes falls to the ground.
    conveyor(
        a,
        "down",
        *((SORTER, DECK, START), (SORTER, TOP, START), (SORTER, TOP, turn), (SORTER, ROW, turn)),
        *((SORTER, ROW, REST), (SORTER, 2, REST)),
    )
    sorter(a, SORTER, TOP, FUEL_SORTER, FUEL_ITEM)
    a.put(SORTER, 1, REST, facing("barrel", "south"))
    a.box(SORTER + 1, 1, REST, SORTER + 1, 2, REST, BODY)
    a.sign(SORTER + 1, 2, REST + 1, "south", *labels["rest"])
    a.marker("rest", SORTER, 0, REST + 1)


def smelting(a):
    for z, (item, y) in LINES.items():
        sorter(a, SORTER, ROW, z, item)
        # The fuel passes below on the way to the next bank. A hopper takes out of the one above it, so they lie apart.
        conveyor(a, "east", (SORTER + 1, ROW - 2, z), (FIRST - 1, ROW - 2, z), (FIRST - 1, y + 3, z))
        bank(a, FIRST, y, z)
        if y > 1:
            a.box(FIRST, 1, z, FIRST, y - 1, z, BODY)


def fuel(a):
    """One conveyor past all furnaces. It passes the hopper of a furnace only when that is full, and at its end lies what
    nobody needs yet. All of them are full from the beginning, so none runs dry as long as the player brings what they
    burn."""
    west, east = FIRST - 2, LAST + 2
    corners = [(SORTER + 1, ROW, FUEL_SORTER), (east, ROW, FUEL_SORTER)]
    here, there = east, west
    for z, (_, y) in LINES.items():
        corners += [(here, y + 2, corners[-1][2]), (here, y + 2, z + 1), (there, y + 2, z + 1)]
        here, there = there, here
    x, y, z = corners[-1]
    conveyor(a, "down", *corners)
    a.put(x, y - 1, z, facing("barrel", "south"))
    a.put(x, y - 2, z, BODY)
    a.sign(x, y - 2, z + 1, "south", *labels["fuel"])


def counter(a):
    # One sees the machines through the glass.
    a.box(COUNTER, 1, 1, COUNTER, 1, REST, BODY)
    a.box(COUNTER, 2, 1, COUNTER, 3, REST, PANE)
    for z in LINES:
        a.marker("counter", COUNTER + 1, 0, z)
    for z, name in ((16, "glass"), (23, "iron")):
        y = LINES[z][1]
        conveyor(a, "east", (LAST + 1, y, z), (COUNTER - 1, y, z), (COUNTER - 1, 1, z))
        a.put(COUNTER, 1, z, facing("barrel", "east"))
        a.sign(COUNTER + 1, 2, z, "east", *labels[name])
    # The stone passes a chest on its way to the crafter.
    y = LINES[STONE][1]
    conveyor(a, "east", (LAST + 1, y, STONE), (21, y, STONE))
    a.put(22, y, STONE, facing("chest", "south"))
    a.put(22, y - 1, STONE, facing("hopper", "east"))
    order(a, 23, y - 1, STONE)
    a.sign(COUNTER + 1, 2, STONE, "east", *labels["bricks"])
    a.sign(COUNTER + 1, 3, STONE - 2, "east", *labels["order"])
    a.put(COUNTER + 1, 1, SAMPLES, facing("chest", "east"))
    a.sign(COUNTER + 1, 2, SAMPLES, "east", *labels["samples"])
    goods = [*(item for item, _ in LINES.values()), FUEL_ITEM]
    a.fill(COUNTER + 1, 1, SAMPLES, *(Stack(n, goods[n % len(goods)], 64) for n in range(16)))


def parts():
    yield ground()
    a = Part("machines")
    a.attach = True
    deck(a)
    sorting(a)
    smelting(a)
    fuel(a)
    counter(a)
    yield a
