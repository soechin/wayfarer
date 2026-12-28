"""The exhibition hall. Buildings from all over the world stand here as models, no two alike."""

from math import sin

from components.blocks import LIGHT, between, facing

from .halls import shell
from .model import TRIM, P, Part
from .signs import plate

STAND = "polished_blackstone"
SEA = "light_blue_stained_glass"
SAND = "smooth_sandstone"
STONE = "stone_bricks"
QUARTZ = "smooth_quartz"


def plinth(a, label, x, z, X, Z, side, ground=STAND, at=None):
    """The base of a model with its name on the edge towards the visitors."""
    a.tile(x, z, X, Z, ground, 1)
    a.ring(x, z, X, Z, STAND, 1)
    u = (x + X) // 2 if at is None else at
    k, step = (Z, 1) if side == "south" else (z, -1)
    a.put(u, 2, k, STAND)
    plate(a, u, 2, k + step, side, "room." + label)
    a.marker(label, u, 0, k + step)


def great_wall(a, x, z):
    """It climbs over the hills from tower to tower."""
    plinth(a, "greatwall", x, z, x + 19, z + 8, "south", "moss_block")
    ridge = [round(1.6 + 1.6 * sin(u / 2.7)) for u in range(20)]
    for u in range(1, 19):
        for j in range(1, 8):
            high = max(0, ridge[u] - abs(j - 4) // 2)
            if high:
                a.box(x + u, 2, z + j, x + u, 1 + high, z + j, "moss_block")
    for u in range(20):
        j = 4 + round(1.4 * sin(u / 3.1))
        top = 3 + ridge[u]
        a.box(x + u, 2, z + j - 1, x + u, top, z + j + 1, STONE)
        if u % 2:
            for d in (-1, 1):
                a.put(x + u, top + 1, z + j + d, STONE)
    for u in (4, 15):
        j = 4 + round(1.4 * sin(u / 3.1))
        a.box(x + u - 1, 2, z + j - 2, x + u + 1, 7, z + j + 2, STONE)
        for d in (-1, 1):
            a.put(x + u, 6, z + j + 2 * d, "black_concrete")
        for i in (-1, 1):
            for d in (-2, 0, 2):
                a.put(x + u + i, 8, z + j + d, STONE)


def pyramid(a, x, z):
    """Cheops with a golden tip. The Sphinx lies before it."""
    plinth(a, "pyramid", x, z, x + 8, z + 8, "south", SAND, x + 7)
    for h in range(4):
        a.tile(x + 1 + h, z + h, x + 7 - h, z + 6 - h, "gold_block" if h == 3 else SAND, 2 + h)
    a.tile(x + 1, z + 8, x + 4, z + 8, "orange_terracotta", 2)
    a.put(x + 1, 3, z + 8, "orange_terracotta")
    a.put(x + 1, 4, z + 8, "gold_block")


def stonehenge(a, x, z):
    """Some of the lintels have fallen in four thousand years."""
    plinth(a, "stonehenge", x, z, x + 8, z + 8, "south", "moss_block", x + 4)
    for u, k in ((1, 2), (1, 6), (7, 2), (7, 6), (2, 1), (6, 1), (2, 7), (6, 7)):
        a.box(x + u, 2, z + k, x + u, 5, z + k, "stone")
    a.box(x + 1, 6, z + 2, x + 1, 6, z + 6, "stone")
    a.box(x + 2, 6, z + 1, x + 6, 6, z + 1, "stone")
    a.box(x + 7, 5, z + 6, x + 7, 5, z + 6, "mossy_cobblestone")
    a.tile(x + 7, z + 3, x + 7, z + 5, "mossy_cobblestone", 2)
    a.box(x + 3, 2, z + 4, x + 3, 4, z + 4, "andesite")
    a.box(x + 5, 2, z + 4, x + 5, 4, z + 4, "andesite")
    a.tile(x + 3, z + 4, x + 5, z + 4, "andesite", 5)


def parthenon(a, x, z):
    """Columns on all sides, a gable and Athena in gold."""
    plinth(a, "parthenon", x, z, x + 8, z + 8, "south", at=x + 4)
    a.tile(x, z + 1, x + 8, z + 7, QUARTZ, 2)
    for u in range(0, 9, 2):
        for k in (1, 7):
            a.box(x + u, 3, z + k, x + u, 5, z + k, "quartz_pillar")
    for u in (0, 8):
        for k in (3, 5):
            a.box(x + u, 3, z + k, x + u, 5, z + k, "quartz_pillar")
    a.box(x + 4, 3, z + 4, x + 4, 4, z + 4, "gold_block")
    a.tile(x, z + 1, x + 8, z + 7, QUARTZ, 6)
    a.tile(x, z + 2, x + 8, z + 6, "red_terracotta", 7)
    a.tile(x, z + 4, x + 8, z + 4, "red_terracotta", 8)
    a.put(x + 4, 6, z + 4, LIGHT)


def windmill(a, x, z):
    """Tulips below the sails."""
    plinth(a, "windmill", x, z, x + 8, z + 8, "south", "moss_block", x + 7)
    a.box(x + 2, 2, z + 1, x + 6, 3, z + 5, P["main"])
    a.box(x + 3, 4, z + 2, x + 5, 6, z + 4, "white_concrete")
    a.tile(x + 3, z + 2, x + 5, z + 4, "dark_oak_planks", 7)
    a.put(x + 4, 8, z + 3, "dark_oak_planks")
    a.put(x + 4, 2, z + 5, "dark_oak_planks")
    a.put(x + 4, 6, z + 5, "polished_blackstone")
    for d in (-1, 1):
        a.box(min(x + 4, x + 4 + 3 * d), 6, z + 6, max(x + 4, x + 4 + 3 * d), 6, z + 6, "dark_oak_fence")
        a.box(x + 4 + 2 * d, 7 if d < 0 else 5, z + 6, x + 4 + 2 * d, 7 if d < 0 else 5, z + 6, "white_wool")
        a.box(x + 4 + 3 * d, 7 if d < 0 else 5, z + 6, x + 4 + 3 * d, 7 if d < 0 else 5, z + 6, "white_wool")
    a.box(x + 4, 4, z + 6, x + 4, 8, z + 6, "dark_oak_fence")
    a.box(x + 5, 7, z + 6, x + 5, 8, z + 6, "white_wool")
    a.box(x + 3, 4, z + 6, x + 3, 5, z + 6, "white_wool")
    for u, flower in ((1, "red"), (2, "red"), (3, "orange"), (5, "white"), (6, "pink")):
        a.put(x + u, 2, z + 7, flower + "_tulip")


def taj_mahal(a, x, z):
    """A dome of white marble between four minarets."""
    plinth(a, "tajmahal", x, z, x + 8, z + 8, "south", at=x + 4)
    a.tile(x + 1, z + 1, x + 7, z + 7, QUARTZ, 2)
    for u in (0, 8):
        for k in (0, 8):
            a.box(x + u, 2, z + k, x + u, 6, z + k, "quartz_pillar")
            a.put(x + u, 7, z + k, "gold_block")
    a.box(x + 2, 3, z + 2, x + 6, 4, z + 6, "calcite")
    for u, k in ((4, 2), (4, 6), (2, 4), (6, 4)):
        a.box(x + u, 3, z + k, x + u, 4, z + k, "black_concrete")
    a.tile(x + 2, z + 2, x + 6, z + 6, "calcite", 5)
    a.box(x + 3, 6, z + 3, x + 5, 6, z + 5, "calcite")
    a.tile(x + 3, z + 4, x + 5, z + 4, "calcite", 7)
    a.tile(x + 4, z + 3, x + 4, z + 5, "calcite", 7)
    a.put(x + 4, 8, z + 4, "gold_block")
    for u in (2, 6):
        for k in (2, 6):
            a.put(x + u, 6, z + k, "calcite")


def moai(a, x, z):
    """Two giants look out for ships. One wears a red hat, a third has never stood up."""
    plinth(a, "moai", x, z, x + 8, z + 8, "south", "moss_block", x + 4)
    a.tile(x + 1, z + 1, x + 7, z + 3, "stone", 2)
    for u, high in ((1, 7), (5, 6)):
        a.box(x + u, 3, z + 1, x + u + 2, high, z + 2, "andesite")
        a.box(x + u, high - 1, z + 3, x + u + 2, high - 1, z + 3, "andesite")
        a.put(x + u + 1, high - 2, z + 3, "andesite")
        a.put(x + u + 1, high - 3, z + 3, "stone")
        for i in (0, 2):
            a.put(x + u + i, high - 2, z + 2, "black_concrete")
        a.box(x + u, 3, z + 3, x + u + 2, 3, z + 3, "andesite")
    a.tile(x + 1, z + 1, x + 3, z + 2, "red_terracotta", 8)
    a.tile(x + 1, z + 6, x + 3, z + 7, "andesite", 2)
    a.put(x + 2, 3, z + 6, "stone")
    a.put(x + 6, 2, z + 6, "fern")


def eiffel(a, x, z):
    """Four legs meet high above the ground."""
    iron = "brown_terracotta"
    plinth(a, "eiffel", x, z, x + 8, z + 8, "north", at=x + 4)
    c, m = x + 4, z + 4
    for i in (-1, 1):
        for j in (-1, 1):
            for h, near, far in ((2, 3, 4), (3, 2, 3)):
                u, U = sorted((c + near * i, c + far * i))
                k, K = sorted((m + near * j, m + far * j))
                if h == 2:
                    k, K = sorted((m + 2 * j, m + 3 * j))
                a.tile(u, k, U, K, iron, h)
    a.tile(c - 2, m - 2, c + 2, m + 2, iron, 4)
    a.ring(c - 2, m - 2, c + 2, m + 2, "iron_bars", 5)
    a.ring(c - 1, m - 1, c + 1, m + 1, iron, 5)
    a.tile(c - 1, m - 1, c + 1, m + 1, iron, 6)
    a.box(c, 7, m, c, 7, m, iron)
    a.put(c, 8, m, facing("lightning_rod", "up"))
    a.put(c, 5, m, LIGHT)


def torii(a, x, z):
    """The gate of Itsukushima stands in the sea."""
    red, black = "red_concrete", "black_concrete"
    plinth(a, "torii", x, z, x + 8, z + 8, "north", SEA, x + 4)
    for u, k in ((2, 2), (6, 6), (6, 2), (2, 6)):
        a.put(x + u, 0, z + k, LIGHT)
    m = z + 5
    for u in (2, 6):
        a.box(x + u, 2, m, x + u, 7, m, red)
        for d in (-1, 1):
            a.box(x + u, 2, m + d, x + u, 3, m + d, red)
        a.put(x + u, 1, m, black)
    a.tile(x + 1, m, x + 7, m, red, 5)
    a.put(x + 4, 6, m, "gold_block")
    a.tile(x + 1, m, x + 7, m, red, 7)
    a.tile(x, m, x + 8, m, black, 8)


def tower_bridge(a, x, z):
    """The road leads through two towers over the Thames."""
    plinth(a, "towerbridge", x, z, x + 19, z + 8, "north", SEA, x + 10)
    for u in (3, 9, 15):
        a.put(x + u, 0, z + 5, LIGHT)
    m = z + 5
    for u in (5, 14):
        a.box(x + u - 1, 2, m - 2, x + u + 1, 6, m + 2, "stone_bricks")
        a.box(x + u - 1, 4, m - 1, x + u + 1, 5, m + 1, "light_blue_concrete")
        for d in (-2, 2):
            a.put(x + u, 5, m + d, "white_concrete")
            for i in (-1, 1):
                a.put(x + u + i, 7, m + d, "calcite")
        a.tile(x + u, m - 1, x + u, m + 1, "polished_deepslate", 7)
        a.put(x + u, 8, m, "polished_deepslate")
    a.tile(x, m - 1, x + 19, m + 1, "polished_andesite", 3)
    a.clear(x + 4, 4, m, x + 6, 5, m)
    a.clear(x + 13, 4, m, x + 15, 5, m)
    for u in (0, 19):
        a.box(x + u, 2, m - 1, x + u, 2, m + 1, "stone_bricks")
    for d in (-1, 1):
        for i, high in enumerate((4, 4, 5, 6)):
            for u in (x + i, x + 19 - i):
                a.box(u, 4, m + d, u, high, m + d, "light_blue_concrete")
        a.tile(x + 7, m + d, x + 12, m + d, "iron_bars", 4)
        a.tile(x + 7, m + d, x + 12, m + d, "light_blue_concrete", 6)


def taipei(a, x, z):
    """The tallest model grows into the glass tower on the roof. Each part opens like a bamboo joint."""
    glass, joint = "cyan_terracotta", "oxidized_copper"
    plinth(a, "taipei", x - 3, z - 3, x + 3, z + 3, "south")
    a.box(x - 2, 2, z - 2, x + 2, 3, z + 2, "polished_andesite")
    for y in (4, 6, 8, 10, 12, 14):
        a.tile(x - 1, z - 1, x + 1, z + 1, glass, y)
        a.tile(x - 2, z - 2, x + 2, z + 2, joint, y + 1)
        for i in (-2, 2):
            for j in (-2, 2):
                a.clear(x + i, y + 1, z + j, x + i, y + 1, z + j)
        for i, j in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            a.put(x + i, y, z + j, LIGHT if y % 4 == 0 else glass)
    for i, j in ((-2, 0), (2, 0), (0, -2), (0, 2)):
        a.put(x + i, 5, z + j, "gold_block")
    a.box(x, 16, z, x, 17, z, joint)
    a.box(x, 18, z, x, 19, z, "iron_bars")


# Where the northwest corner of each model goes, or its middle for the one below the tower of glass.
MODELS = {
    great_wall: (-26, 2),
    parthenon: (7, 2),
    windmill: (18, 2),
    pyramid: (-26, 14),
    stonehenge: (-15, 14),
    taipei: (0, 18),
    taj_mahal: (7, 14),
    moai: (18, 14),
    eiffel: (-26, 26),
    torii: (-15, 26),
    tower_bridge: (7, 26),
}


def exhibition():
    a = Part("exhibition-hall")
    x, z, top = 344, 200, 20
    shell(a, x, z, 28, 36, 9, P["facade"], "polished_diorite", TRIM, top - 9)
    a.ring(x - 28, z, x + 28, z + 36, SEA, 10)
    for u in range(x - 25, x + 26, 5):
        a.tile(u, z + 4, u, z + 32, "glass", 9)
    # A tower of glass over the tallest model.
    a.clear(x - 6, 9, z + 12, x + 6, 9, z + 24)
    a.ring(x - 7, z + 11, x + 7, z + 25, TRIM, 9)
    a.ring(x - 7, z + 11, x + 7, z + 25, "glass", 10, top - 10)
    a.tile(x - 7, z + 11, x + 7, z + 25, "glass", top)
    for y in (14, top):
        a.ring(x - 7, z + 11, x + 7, z + 25, TRIM, y)
    for u in (x - 7, x, x + 7):
        for k in (z + 11, z + 18, z + 25):
            if (u, k) != (x, z + 18):
                a.box(u, 10, k, u, top, k, TRIM)
                a.put(u, 14, k, LIGHT)
    for model, (i, j) in MODELS.items():
        model(a, x + i, z + j)
    for u in (x - 5, x + 5):
        for k in between(z + 28, z + 31):
            if k % 3:
                a.put(u, 1, k, "azalea_leaves")
    return a
