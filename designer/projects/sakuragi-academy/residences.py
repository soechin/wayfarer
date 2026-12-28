"""Walls, balconies and roofs of the four residences.

Maple is a brick house below maples, Pine a timbered inn, Iris a garden by the water
and Snow a lodge in the mountains.
"""

from typing import Callable, NamedTuple

from components.blocks import LIGHT, PITCH, facing, stairs

from .facades import DEPTH, WIDTH, benches, parapet, ridge, stairhouse
from .fittings import crown, dome
from .model import ROOF, TRIM, WOOD, P


def washing(a, u, y, z):
    """Maple. Shirts and sheets dry in the wind."""
    for i in (-6, 6):
        a.tile(u + i - 6, z + 25, u + i + 6, z + 25, "iron_bars", y + 4)
        for j, J, color in ((-4, -3, "white"), (-1, -1, "orange"), (1, 1, "red"), (3, 4, "yellow")):
            a.box(u + i + j, y + 2, z + 25, u + i + J, y + 3, z + 25, color + "_wool")
    a.put(u, y + 1, z + 25, "pumpkin")


def blinds(a, u, y, z):
    """Pine. Rolled blinds, seats to look at the garden and a lantern on its post."""
    for i in (-6, 6):
        a.tile(u + i - 4, z + 26, u + i + 4, z + 26, "bamboo_planks", y + 5)
        a.tile(u + i - 2, z + 26, u + i + 2, z + 26, "bamboo_planks", y + 4)
        a.tile(u + i - 1, z + 24, u + i + 1, z + 24, stairs("dark_oak", "north"), y + 1)
    a.put(u, y + 1, z + 25, "dark_oak_fence")
    a.put(u, y + 2, z + 25, "lantern")


def boxes(a, u, y, z):
    """Iris. Flower boxes along the whole rail."""
    a.tile(u - 11, z + 25, u + 11, z + 25, "moss_block", y + 1)
    for i in range(-11, 12):
        if i % 3:
            a.put(u + i, y + 2, z + 25, ("allium", "cornflower", "lily_of_the_valley", "azalea")[i % 4])


def woodpile(a, u, y, z):
    """Snow. Firewood for the winter below snow that slid from the eaves."""
    for i, high in ((-10, 2), (-9, 3), (-8, 3), (-2, 1), (-1, 2), (0, 2), (3, 1), (9, 2), (10, 1)):
        a.box(u + i, y + 1, z + 25, u + i, y + high, z + 25, "spruce_log")
        a.put(u + i, y + high + 1, z + 25, "white_carpet")
    a.tile(u + 4, z + 25, u + 7, z + 25, "red_wool", y + 1)


def lamps(a, near, far, start, rise, y, across):
    """Lamps in the tiles keep monsters off the roof and out of the loft."""
    last = len(rise) - 1
    for i in range(near + 3, far, 5):
        for t in (2, last // 4 + 1, last // 2, last - last // 4 - 1, last - 2):
            if across == "z":
                a.put(i, y + rise[t], start + t, LIGHT)
            else:
                a.put(start + t, y + rise[t], i, LIGHT)


def gable(width, run=2):
    """Heights of both slopes. Run is the way that takes one step up."""
    return [1 + min(i, width - 1 - i) // run for i in range(width)]


def maples(a, x, z, y):
    """Maple. A red gable with a chimney on one side, three maples on the other."""
    l, r = x - WIDTH, x - 8
    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    rise = gable(r - l + 1)
    ridge(a, z, z + DEPTH, l, rise, y, "red_terracotta", P["main"], "x")
    lamps(a, z, z + DEPTH, l, rise, y, "x")
    c = (l + r) // 2
    for k in (z, z + DEPTH):
        a.box(c - 3, y + 1, k, c + 3, y + 3, k, "glass")
        a.box(c, y + 1, k, c, y + 4, k, TRIM)
    a.box(l + 5, y + 4, z + 6, l + 6, y + 10, z + 7, P["main"])
    a.tile(l + 4, z + 5, l + 7, z + 8, TRIM, y + 11)
    for u, k, trunk in ((x + 13, z + 6, 4), (x + 21, z + 15, 5), (x + 29, z + 6, 4)):
        a.tile(u - 2, k - 2, u + 2, k + 2, P["main"], y + 1)
        a.tile(u - 1, k - 1, u + 1, k + 1, "moss_block", y + 1)
        for i, j, h, block in crown(4, 4):
            a.put(u + i, y + trunk + h, k + j, block)
        a.box(u, y + 2, k, u, y + trunk + 1, k, "oak_log")
        a.put(u, y + trunk + 3, k, LIGHT)
        a.put(u + 2, y + 2, k + 2, "lantern")
    for u, k in ((x + 9, z + 13), (x + 16, z + 2), (x + 25, z + 10), (x + 30, z + 18), (x + 14, z + 18)):
        for i in range(3):
            if a.blocks[u + i, y, k] != LIGHT:
                a.put(u + i, y, k, ("orange_terracotta", "red_terracotta", "gold_block")[i])
    benches(a, x, z, y, (10, 26))


def timbered(a, x, z, y):
    """Pine. Dark posts in white walls, two tiled roofs with deep eaves and a gravel garden between them."""
    for floor in range(0, y, PITCH):
        for u in (-34, -20, 20, 34):
            for k in (z, z + DEPTH):
                a.box(x + u, floor + 1, k, x + u, floor + 5, k, "dark_oak_planks")
        for u in (x - WIDTH, x + WIDTH):
            for k in (z + 7, z + 13, z + 15):
                a.box(u, floor + 1, k, u, floor + 5, k, "dark_oak_planks")
    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    rise = gable(DEPTH + 5)
    for near, far in ((x - WIDTH - 1, x - 8), (x + 8, x + WIDTH + 1)):
        ridge(a, near, far, z - 2, rise, y, ROOF, P["facade"])
        # The eaves hang free in front of the walls.
        lamps(a, near, far, z - 2, rise, y, "z")
        middle = z + DEPTH // 2
        a.tile(near, middle, far, middle, "polished_blackstone", y + max(rise) + 1)
        for u in (near, far):
            a.put(u, y + max(rise) + 2, middle, "gold_block")
            a.put(u, y + max(rise) + 3, middle, facing("end_rod", "up"))
            for k in (z + 4, z + 11, z + 18):
                a.box(u, y + 1, k, u, y + rise[k - z + 2] - 1, k, "dark_oak_planks")
            a.tile(u, z + 3, u, z + 19, "dark_oak_planks", y + 2)
    for u in (x - 6, x + 6):
        a.put(u, y + 1, z + 18, "stone_brick_wall")
        a.put(u, y + 2, z + 18, "lantern")
    for k in (17, 19, 21):
        for u in range(x - 5, x + 6):
            if a.blocks[u, y, z + k] != LIGHT:
                a.put(u, y, z + k, "white_concrete")
    a.put(x - 4, y + 1, z + 20, "andesite")
    a.put(x + 4, y + 1, z + 20, "mossy_cobblestone")


def watergarden(a, x, z, y):
    """Iris. A zigzag boardwalk crosses the pond to a pavilion of violet glass."""
    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    l, r = x - 31, x - 9
    a.tile(l, z + 3, r, z + 16, TRIM, y + 1)
    a.tile(l + 1, z + 4, r - 1, z + 15, "light_blue_stained_glass", y + 1)
    # Boards change sides at every turn, as in the iris gardens of old.
    for n, u in enumerate(range(l, r + 1)):
        k = z + 8 + (n // 5) % 2 * 3
        a.tile(u, k, u, k + 1, "birch_planks", y + 1)
        if n % 5 == 0 and n:
            a.tile(u, z + 8, u, z + 12, "birch_planks", y + 1)
    for n, (u, k) in enumerate(((3, 5), (7, 14), (11, 5), (15, 14), (19, 5), (2, 14), (20, 14))):
        a.tile(l + u, z + k, l + u + 1, z + k, "moss_block", y + 1)
        for i in (0, 1):
            a.put(l + u + i, y + 2, z + k, "allium" if (n + i) % 2 else "cornflower")
    for u, k in ((l, z + 3), (r, z + 3), (l, z + 16), (r, z + 16)):
        a.put(u, y + 2, k, "lantern")
    c, m = x + 21, z + 9
    a.tile(c - 5, m - 5, c + 5, m + 5, "stone_brick_slab", y + 1)
    for i, j, h in dome(5):
        if h:
            a.put(c + i, y + 3 + h, m + j, "purple_stained_glass")
    a.ring(c - 4, m - 4, c + 4, m + 4, TRIM, y + 4)
    for i in (-4, 4):
        for j in (-4, 4):
            a.box(c + i, y + 1, m + j, c + i, y + 3, m + j, "quartz_pillar")
    a.put(c, y + 1, m, "cherry_planks")
    a.put(c, y + 2, m, "lantern")
    for u in (x + 10, x + 28):
        for k in (z + 4, z + 11):
            a.tile(u, k, u + 2, k + 4, "moss_block", y + 1)
            for n in range(0, 15, 2):
                a.put(u + n % 3, y + 2, k + n // 3, ("allium", "azalea", "blue_orchid")[n % 3])
    benches(a, x, z, y, (10, 26))


def lodgehouse(a, x, z, y):
    """Snow. A steep gable with a fir behind its great window and a deck to watch the stars."""
    l, r = x - WIDTH, x - 8
    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    rise = gable(r - l + 1, 1)
    ridge(a, z, z + DEPTH, l, rise, y, "snow_block", "stripped_spruce_wood", "x")
    lamps(a, z, z + DEPTH, l, rise, y, "x")
    c = (l + r) // 2
    for k in (z, z + DEPTH):
        for i in range(-9, 10):
            if i % 4:
                a.box(c + i, y + 2, k, c + i, y + 11 - abs(i), k, "glass")
        a.tile(c - 9, k, c + 9, k, "stripped_spruce_wood", y + 5)
    for k in (z + 7, z + 15):
        a.box(c, y + 1, k, c, y + 9, k, "spruce_log")
        for h, reach in ((3, 3), (4, 2), (5, 3), (6, 2), (7, 2), (8, 1), (9, 1)):
            for i in range(-reach, reach + 1):
                for j in range(-reach, reach + 1):
                    if 0 < abs(i) + abs(j) <= reach:
                        a.put(c + i, y + h, k + j, LIGHT if abs(i) == reach == 3 else "spruce_leaves")
        a.put(c, y + 10, k, "gold_block")
    a.box(l + 5, y + 5, z + 10, l + 6, y + 13, z + 12, "stone_bricks")
    a.tile(l + 5, z + 10, l + 6, z + 12, "stone_brick_slab", y + 14)
    # Snow on the deck, the telescope below its dome and a snowman.
    for u in range(x + 8, x + WIDTH):
        for k in range(z + 1, z + DEPTH):
            if (u * 5 + k * 3) % 7 < 4 and a.blocks[u, y, k] != LIGHT:
                a.put(u, y, k, "snow_block")
    c, m = x + 21, z + 9
    for i, j, h in dome(5):
        a.put(c + i, y + 1 + h, m + j, "light_blue_stained_glass" if h > 1 else TRIM)
    a.clear(c, y + 1, m + 4, c, y + 2, m + 5)
    a.put(c - 1, y + 1, m, "polished_andesite")
    a.box(c - 1, y + 2, m - 1, c - 1, y + 2, m + 1, "polished_deepslate")
    a.put(c + 2, y + 1, m, "lantern")
    a.box(x + 30, y + 1, z + 17, x + 30, y + 3, z + 17, "snow_block")
    a.put(x + 30, y + 4, z + 17, "black_wool")
    for u in (x + 11, x + 28):
        a.box(u, y + 1, z + 5, u, y + 2, z + 5, "snow_block")
        a.put(u, y + 3, z + 5, "lantern")
    benches(a, x, z, y, (10, 22))


class House(NamedTuple):
    # Walls from the ground floor up. The last one also serves the floors above.
    walls: list
    window: str
    deck: str
    rail: str
    post: str
    balcony: Callable
    roof: Callable


HOUSES = {
    "dorm-maple": House(
        walls=[P["main"], "birch_planks"],
        window="glass",
        deck="birch_planks",
        rail="dark_oak_fence",
        post="stripped_spruce_wood",
        balcony=washing,
        roof=maples,
    ),
    "dorm-pine": House(
        walls=[P["facade"]],
        window="white_stained_glass",
        deck="dark_oak_planks",
        rail="dark_oak_fence",
        post="dark_oak_planks",
        balcony=blinds,
        roof=timbered,
    ),
    "dorm-iris": House(
        walls=["prismarine_bricks", P["facade"]],
        window="glass",
        deck="smooth_stone",
        rail="birch_fence",
        post="quartz_pillar",
        balcony=boxes,
        roof=watergarden,
    ),
    "dorm-snow": House(
        walls=["stone_bricks", "stripped_spruce_wood"],
        window="glass",
        deck=WOOD,
        rail="spruce_fence",
        post="spruce_log",
        balcony=woodpile,
        roof=lodgehouse,
    ),
}


def balconies(a, x, z, y, house):
    """Sheltered galleries off the corridor, one on each side of the stairs."""
    for s in (-1, 1):
        u = x + 20 * s
        a.tile(u - 12, z + 23, u + 12, z + 26, house.deck, y)
        a.tile(u - 12, z + 26, u + 12, z + 26, house.rail, y + 1)
        for i in (-12, 12):
            a.tile(u + i, z + 23, u + i, z + 26, house.rail, y + 1)
        for i in (-12, 0, 12):
            a.box(u + i, y + 1, z + 26, u + i, y + 5, z + 26, house.post)
        for i in (-6, 6):
            a.clear(u + i - 1, y + 1, z + 22, u + i + 1, y + 3, z + 22)
            a.put(u + i, y + 5, z + 22, LIGHT)
        house.balcony(a, u, y, z)
        a.tile(u - 12, z + 23, u + 12, z + 26, TRIM, y + 6)
        a.marker("loggia", u, y, z + 24)
        a.cover(u - 12, z + 23, u + 12, z + 26, y + 6)
