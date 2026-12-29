"""Where the machines stand. Bamboo grows in the west, iron comes from the north, and the hoppers lie in the east."""

from components.blocks import LIGHT, Part, Stack, between, facing
from components.labels import table
from components.machines import (
    BODY,
    FILLER,
    PANE,
    SHUT,
    busy,
    conveyor,
    crafter,
    feeder,
    full,
    grove,
    press,
    repeater,
    sorter,
)

labels = table(__file__)
WIDTH, DEPTH = 45, 27
ENTRY = (WIDTH - 1, 0, 13)
GROUND, FLOOR = "smooth_stone", "polished_andesite"
PLANKS = "bamboo_planks"
# The centers of the double rows of bamboo and where they stand. Their hoppers bring it to the row at BELT, where the
# saws are.
GROVES, WEST, LENGTH, HIGH = (4, 10, 16, 22), 2, 16, 6
BELT, COLLECTOR = 13, WEST + LENGTH + 1
SAW = COLLECTOR + 2
# The blast furnace hands on the iron one above the crafters, and its fuel passes two above that.
FURNACE, SMELTED, SMELTER = 27, 3, 12
# The crafters for chests and hoppers.
BENCH, BENCH_Z, LOW = 32, 17, 2
# The deck, and under it the row that sorts what the player pours in.
DECK, ROW, SORTER, IRON_Z = 9, 8, 26, 6
DECK_END, STAIRS = 28, 3
COUNTER = 41


def floor(block, y):
    return y == 0 or y == DECK and block in (FLOOR, LIGHT, PANE)


def ground():
    a = Part("ground")
    a.tile(0, 0, WIDTH - 1, DEPTH - 1, GROUND)
    a.lights(2, 1, WIDTH - 1, DEPTH - 1, 0, 6)
    return a


def bamboo(a):
    for z in GROVES:
        grove(a, WEST, HIGH, z, LENGTH)
        for row in (z - 2, z + 2):
            a.put(COLLECTOR - 1, HIGH, row, facing("hopper", "east"))
        for x in (WEST - 1, COLLECTOR - 1):
            a.box(x, 1, z, x, HIGH + 4, z, BODY)
            a.put(x, HIGH + 5, z, PANE)
    ends = [row for z in GROVES for row in (z - 2, z + 2)]
    conveyor(a, "south", (COLLECTOR, HIGH, min(ends)), (COLLECTOR, HIGH, BELT - 1))
    conveyor(a, "north", (COLLECTOR, HIGH, max(ends)), (COLLECTOR, HIGH, BELT + 1))
    conveyor(a, "down", (COLLECTOR, HIGH, BELT), (SAW, HIGH, BELT))


def saws(a):
    """Nine bamboo become a block, and that two planks. Both wait while planks lie in the second hopper behind them. When
    they no longer get on, the first one is the last to fill up, and has room for what is still on the way."""
    y = HIGH - 1
    press(a, SAW, y, BELT, "south", *range(9))
    press(a, SAW + 1, y, BELT, "north", 0)
    busy(a, SAW + 3, y, BELT, "south")
    a.put(SAW + 3, y - 1, BELT + 4, BODY)
    a.box(SAW + 1, y - 1, BELT + 4, SAW + 2, y - 1, BELT + 4, BODY)
    a.box(SAW + 1, y, BELT + 4, SAW + 3, y, BELT + 4, "redstone_wire")
    a.put(SAW + 1, y + 1, BELT + 4, BODY)
    busy(a, SAW + 3, y, BELT, "north")
    a.box(SAW + 2, y - 1, BELT - 4, SAW + 3, y - 1, BELT - 4, BODY)
    a.box(SAW + 2, y, BELT - 4, SAW + 3, y, BELT - 4, "redstone_wire")
    # These wires do not reach up to those that pass above.
    a.put(SAW + 3, y + 1, BELT - 3, BODY)
    a.put(SAW + 2, y + 1, BELT - 4, BODY)
    # The planks pass the furnace on the way to the bench.
    conveyor(a, "down", (SAW + 2, y, BELT), (BENCH, y, BELT), (BENCH, y, BENCH_Z), (BENCH, LOW + 1, BENCH_Z))


def deck(a):
    a.box(COLLECTOR, DECK, 1, DECK_END, DECK, STAIRS, FLOOR)
    a.lights(COLLECTOR, 1, DECK_END, STAIRS, DECK, 4)
    a.box(COLLECTOR, DECK, STAIRS + 1, COLLECTOR + 2, DECK, DEPTH - 2, PANE)
    a.lights(COLLECTOR + 1, STAIRS + 1, COLLECTOR + 1, DEPTH - 2, DECK, 4)
    for x in (COLLECTOR + 2, DECK_END):
        for z in (1, STAIRS):
            a.box(x, 1, z, x, DECK - 1, z, BODY)
    a.box(COLLECTOR + 2, 1, DEPTH - 2, COLLECTOR + 2, DECK - 1, DEPTH - 2, BODY)
    z = STAIRS - 1
    a.box(SORTER - 1, DECK + 1, z - 1, SORTER, DECK + 2, z - 1, BODY)
    a.put(SORTER - 1, DECK + 1, z, "chest[facing=south,type=right]")
    a.put(SORTER, DECK + 1, z, "chest[facing=south,type=left]")
    a.sign(SORTER, DECK + 2, z, "south", *labels["input"])
    a.sign(SORTER - 1, DECK + 2, z, "south", *labels["bamboo"])
    a.marker("input", SORTER, DECK, z + 1)
    a.marker("grove", COLLECTOR, DECK, DEPTH - 3)
    for j in range(DECK):
        x = DECK_END + DECK - j
        for k in between(1, STAIRS):
            a.step(x, j + 1, k, "west", "stone_brick")
            if j:
                a.put(x, j, k, BODY)


def iron(a):
    """Only raw iron goes on to the furnace. The rest lies in a barrel on the ground."""
    z, rest = STAIRS - 1, IRON_Z + 2
    conveyor(a, "down", (SORTER, DECK, z), (SORTER, ROW, z), (SORTER, ROW, rest), (SORTER, 2, rest))
    sorter(a, SORTER, ROW, IRON_Z, "raw_iron")
    a.put(SORTER, 1, rest, facing("barrel", "south"))
    a.box(SORTER + 1, 1, rest, SORTER + 1, 2, rest, BODY)
    a.sign(SORTER + 1, 2, rest + 1, "south", *labels["rest"])
    a.marker("rest", SORTER, 0, rest + 1)
    x, y = FURNACE, SMELTED
    conveyor(a, "down", (x, y + 3, IRON_Z), (x, y + 3, SMELTER))
    feeder(a, x, y + 2, SMELTER)
    a.put(x, y + 1, SMELTER, facing("blast_furnace", "north"))
    a.fill(x, y + 1, SMELTER, Stack(1, PLANKS, 64))
    # The fuel comes from behind. With one open slot, a hopper does not hoard what the bench needs.
    a.put(x, y + 1, SMELTER + 1, facing("hopper", "north"))
    a.fill(x, y + 1, SMELTER + 1, Stack(0, PLANKS, 64), *(Stack(n, FILLER, 1, SHUT) for n in range(1, 5)))
    conveyor(a, "down", (x, y, SMELTER), (BENCH + 1, y, SMELTER), (BENCH + 1, y, BENCH_Z))


def bench(a):
    """Eight planks become a chest, which goes straight into the crafter beside it, and there with five iron a hopper.

    A crafter puts what comes into the first empty slot, whatever belongs there. So a chest lies in the middle from the
    beginning, and the iron finds only its own five slots. The next chest comes when all of them are full, and joins the
    first one. Right after that, the same signal makes the hopper, which takes one chest and leaves the other.
    """
    x, y, z = BENCH, LOW, BENCH_Z
    press(a, x, y, z, "south", 0, 1, 2, 3, 5, 6, 7, 8)
    crafter(a, x + 1, y, z, 0, 2, 3, 4, 5, 7, stacks=(Stack(4, "chest"),))
    # The signal for the chest reaches the crafter for hoppers from below, 4 ticks later.
    a.box(x, y - 1, z + 3, x + 1, y - 1, z + 3, "redstone_wire")
    for k in (2, 1):
        a.put(x + 1, y - 1, z + k, repeater("south"))
    a.put(x + 1, y - 1, z, BODY)
    # No chest comes while an iron is missing.
    a.put(x + 1, y - 1, z - 1, BODY)
    full(a, x + 1, y, z - 1, "south", x + 2)
    a.box(x, y - 1, z - 2, x + 1, y - 1, z - 2, BODY)
    a.box(x, y, z - 2, x + 1, y, z - 2, "redstone_wire")
    a.put(x - 1, y, z - 2, BODY)
    a.put(x - 2, y, z - 2, facing("redstone_wall_torch", "west"))
    a.put(x - 2, y - 1, z - 2, "redstone_wire")
    a.box(x - 3, y - 1, z - 2, x - 3, y - 1, z + 4, "redstone_wire")
    a.put(x - 2, y - 1, z + 4, "redstone_wire")
    # And none while the last hopper is still there.
    busy(a, x + 3, y, z, "south")
    a.box(x + 1, y - 1, z + 4, x + 3, y - 1, z + 4, BODY)
    a.box(x + 1, y, z + 4, x + 3, y, z + 4, "redstone_wire")
    a.put(x + 1, y + 1, z + 4, BODY)
    # While all five slots hold iron, a signal climbs to the clock of the furnace and stops it. It would only burn what the
    # chests are made of.
    a.put(x + 2, y - 1, z - 2, BODY)
    a.put(x + 2, y, z - 2, "redstone_wire")
    for i in range(4):
        a.put(x + 2, y - 1 + i, z - 3 - i, BODY)
        a.put(x + 2, y + i, z - 3 - i, "redstone_wire")
    for i in (x + 1, x + 2):
        a.put(i, y + 2, z - 7, BODY)
        a.put(i, y + 3, z - 7, "redstone_wire")
    conveyor(a, "east", (x + 2, y, z), (COUNTER - 1, y, z), (COUNTER - 1, 1, z))


def counter(a):
    """One sees the machines through the glass."""
    a.box(COUNTER, 1, STAIRS + 2, COUNTER, 1, DEPTH - 2, BODY)
    a.box(COUNTER, 2, STAIRS + 2, COUNTER, 3, DEPTH - 2, PANE)
    a.put(COUNTER, 1, BENCH_Z, facing("barrel", "east"))
    a.sign(COUNTER + 1, 2, BENCH_Z, "east", *labels["hoppers"])
    a.marker("counter", COUNTER + 1, 0, BENCH_Z)
    a.put(COUNTER + 1, 1, BENCH_Z - 4, facing("chest", "east"))
    a.sign(COUNTER + 1, 2, BENCH_Z - 4, "east", *labels["samples"])
    a.fill(COUNTER + 1, 1, BENCH_Z - 4, *(Stack(n, "raw_iron", 64) for n in range(4)))


def parts():
    yield ground()
    a = Part("machines")
    a.attach = True
    deck(a)
    iron(a)
    saws(a)
    bench(a)
    bamboo(a)
    counter(a)
    yield a
