"""The botanical house. Four climates meet at a pond under one glass roof."""

from math import hypot

from components.blocks import LIGHT, between, stairs
from components.roofs import hips

from .halls import shell
from .model import TRIM, Part
from .signs import plate

X, Z = 350, 77
PATH = "polished_andesite"
# The colours of a rainbow from the outside to the inside.
RAINBOW = ("poppy", "orange_tulip", "dandelion", "fern", "cornflower", "blue_orchid", "allium")


def foliage(a, x, y, z, radius, high, block):
    """A round crown that leaves everything in its way as it is."""
    for i in between(-radius, radius):
        for j in between(-radius, radius):
            for h in between(-high, high):
                spread = (i * i + j * j) / (radius * radius + 1) + h * h / (high * high + 0.5)
                if spread <= 1 and (x + i, y + h, z + j) not in a.blocks:
                    a.put(x + i, y + h, z + j, block)


def name(a, label, x, z, side):
    """A post beside the path with the name of the garden behind it."""
    a.box(x, 1, z, x, 2, z, "stripped_spruce_wood")
    d = 1 if side == "south" else -1
    plate(a, x, 2, z + d, side, "room." + label)
    a.marker(label, x, 0, z + d)


def rainforest(a, x, z):
    """Tall trees, a waterfall over mossy rocks, bamboo and a parrot."""
    for i in between(0, 22):
        for j in between(0, 10):
            a.put(x + i, 0, z + j, "podzol" if (i * 5 + j * 7 + i * j) % 9 < 4 else "moss_block")
    for i, j, high in ((9, 4, 9), (15, 6, 6), (4, 8, 5)):
        a.box(x + i, 1, z + j, x + i, high, z + j, "jungle_log")
    a.box(x + 10, 1, z + 4, x + 10, 8, z + 4, "jungle_log")
    a.box(x + 9, 1, z + 5, x + 10, 7, z + 5, "jungle_log")
    for i, j, high in ((8, 4, 2), (11, 5, 1), (9, 6, 2), (10, 3, 1)):
        a.box(x + i, 1, z + j, x + i, high, z + j, "jungle_log")
    foliage(a, x + 9, 9, z + 4, 5, 2, "jungle_leaves")
    foliage(a, x + 15, 6, z + 6, 3, 1, "jungle_leaves")
    foliage(a, x + 4, 5, z + 8, 2, 1, "jungle_leaves")
    # Water of glass falls from the rocks in the corner.
    for i in between(0, 5):
        for j in between(0, 3):
            high = 5 - max(i - 1, j, 0) - (i + j) % 2
            if high > 0:
                a.box(x + i, 1, z + j, x + i, high, z + j, ("stone", "mossy_cobblestone")[(i + 2 * j) % 2])
    a.box(x + 2, 1, z + 3, x + 3, 4, z + 3, "light_blue_stained_glass")
    a.tile(x + 1, z + 4, x + 4, z + 6, "light_blue_stained_glass")
    a.put(x + 2, 3, z + 2, LIGHT)
    for i, j, high in ((18, 1, 6), (20, 0, 5), (21, 2, 6), (19, 3, 5), (17, 3, 4), (22, 4, 5)):
        a.box(x + i, 1, z + j, x + i, high, z + j, "bamboo_fence")
        a.put(x + i, high + 1, z + j, "jungle_leaves")
    for i, j, plant in (
        (7, 9, "fern"),
        (12, 8, "fern"),
        (13, 3, "fern"),
        (18, 8, "blue_orchid"),
        (20, 7, "fern"),
        (6, 4, "azalea"),
        (12, 1, "flowering_azalea"),
        (17, 9, "fern"),
    ):
        a.put(x + i, 0, z + j, "moss_block")
        a.put(x + i, 1, z + j, plant)
    a.put(x + 13, 1, z + 9, "melon")
    a.put(x + 14, 4, z + 6, "red_wool")
    a.put(x + 13, 4, z + 6, "yellow_wool")
    a.put(x + 13, 5, z + 6, "red_wool")
    name(a, "rainforest", x + 14, z + 10, "south")


def desert(a, x, z):
    """Dunes, an arch of red rock, the ribs of a whale and cactuses with a flower."""
    for i in between(0, 22):
        for j in between(0, 10):
            a.put(x + i, 0, z + j, "red_sand" if (i - 14) ** 2 + (j - 3) ** 2 * 3 < 40 else "sand")
            dune = round(2.4 - hypot(i - 4, (j - 1) * 1.6) / 2.4)
            if dune > 0:
                a.box(x + i, 1, z + j, x + i, dune, z + j, "sand")
    layers = ("orange_terracotta", "red_terracotta", "orange_terracotta", "smooth_sandstone", "red_terracotta")
    for i in between(10, 18):
        for h in between(1, 5):
            inside = ((i - 14) / 2.6) ** 2 + (h / 3.6) ** 2
            outside = ((i - 14) / 4.6) ** 2 + (h / 5.6) ** 2
            if outside <= 1 < inside:
                a.tile(x + i, z + 2, x + i, z + 3 + (h < 3), layers[h - 1], h)
    for i in (2, 4, 6):
        a.box(x + i, 1, z + 5, x + i, 3 - i // 6, z + 5, "bone_block")
        a.box(x + i, 1, z + 8, x + i, 3 - i // 6, z + 8, "bone_block")
    a.tile(x + 1, z + 9, x + 7, z + 9, "bone_block")
    for i, j, high in ((9, 6, 3), (20, 2, 3), (18, 7, 2), (12, 8, 1), (21, 9, 3), (1, 7, 2)):
        a.box(x + i, 1, z + j, x + i, high, z + j, "cactus")
        if high > 1:
            a.put(x + i, high + 1, z + j, "cactus_flower")
    for i, j in ((10, 9), (15, 7), (20, 5), (8, 7), (17, 9), (4, 6)):
        a.put(x + i, 1, z + j, "dead_bush")
    name(a, "desert", x + 9, z + 10, "south")


def rainbow(a, x, z):
    """Seven kinds of flowers in seven arches around a bench."""
    for i in between(0, 22):
        for j in between(0, 10):
            band = int(12.2 - hypot(i - 11, (10.4 - j) * 1.1))
            a.put(x + i, 0, z + j, "moss_block")
            if 0 <= band < 7 and i not in (10, 11, 12):
                a.put(x + i, 1, z + j, RAINBOW[band])
    a.tile(x + 10, z, x + 12, z + 10, "smooth_stone")
    a.tile(x + 9, z + 9, x + 13, z + 10, "smooth_stone")
    a.tile(x + 10, z + 10, x + 12, z + 10, stairs("cherry", "south"), 1)
    for i in (1, 19):
        a.box(x + i, 1, z + 2, x + i, 4, z + 2, "cherry_log")
        foliage(a, x + i, 5, z + 2, 2, 1, "cherry_leaves")
    name(a, "rainbow", x + 8, z, "north")


def mushrooms(a, x, z):
    """Giant mushrooms light a small house that is one of them."""
    a.tile(x, z, x + 22, z + 10, "mycelium")
    stem = "mushroom_stem"
    red, brown = "red_mushroom_block", "brown_mushroom_block"
    giants = ((4, 4, 5, 3, red), (9, 8, 3, 2, brown), (19, 3, 4, 3, brown), (13, 2, 2, 1, red))
    for i, j, high, reach, block in giants:
        a.box(x + i, 1, z + j, x + i, high, z + j, stem)
        for u in between(-reach, reach):
            for k in between(-reach, reach):
                if abs(u) == abs(k) == reach > 1:
                    continue
                edge = max(abs(u), abs(k)) == reach
                a.put(x + i + u, high + 1, z + j + k, block)
                if block == red and edge and reach > 1:
                    a.put(x + i + u, high, z + j + k, block)
        a.put(x + i, high + 1, z + j, "shroomlight")
    # The house has a door, a window and a spotted roof.
    a.ring(x + 14, z + 6, x + 18, z + 10, stem, 1, 3)
    a.clear(x + 16, 1, z + 6, x + 16, 2, z + 6)
    a.put(x + 14, 2, z + 8, "yellow_stained_glass")
    a.put(x + 18, 2, z + 8, "yellow_stained_glass")
    a.tile(x + 13, z + 5, x + 19, z + 11, red, 4)
    a.tile(x + 14, z + 6, x + 18, z + 10, red, 5)
    a.tile(x + 15, z + 7, x + 17, z + 9, red, 6)
    for i, j, h in ((14, 6, 5), (17, 7, 6), (18, 9, 5), (13, 8, 4), (16, 5, 4)):
        a.put(x + i, h, z + j, "white_wool")
    a.put(x + 16, 4, z + 8, "shroomlight")
    a.put(x + 17, 1, z + 9, "crafting_table")
    for i, j in ((1, 1), (7, 2), (11, 5), (12, 9), (21, 7), (2, 8), (16, 1), (6, 7)):
        a.put(x + i, 1, z + j, ("red_mushroom", "brown_mushroom")[(i + j) % 2])
    name(a, "mushrooms", x + 11, z, "north")
    # Under a block that lets no light through, mycelium turns into dirt sooner or later.
    for i in between(x, x + 22):
        for j in between(z, z + 10):
            if a.blocks.get((i, 1, j), "red_mushroom") not in ("red_mushroom", "brown_mushroom"):
                a.put(i, 0, j, "dirt")


def pond(a):
    """Leaves as large as a table and one open flower in the middle of the house."""
    for i in between(-8, 8):
        for j in between(-8, 8):
            d = hypot(i, j)
            if d < 8.5:
                a.clear(X + i, 1, Z + j, X + i, 3, Z + j)
                a.put(X + i, 0, Z + j, PATH if d > 4.5 else "light_blue_stained_glass")
            if 4.5 < d < 5.6:
                a.put(X + i, 1, Z + j, TRIM)
    for i, j in ((-3, 0), (3, 1), (0, -3), (1, 3)):
        a.put(X + i, 0, Z + j, LIGHT)
    for i, j in ((-2, -2), (2, -2), (-2, 2)):
        a.tile(X + i, Z + j, X + i + 1, Z + j, "lime_carpet", 1)
    a.tile(X - 1, Z, X + 1, Z, "pink_wool", 1)
    a.tile(X, Z - 1, X, Z + 1, "pink_wool", 1)
    a.put(X, 1, Z, LIGHT)
    a.put(X, 2, Z, "yellow_wool")
    for i, j in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        a.put(X + i, 2, Z + j, "pink_wool")
    plate(a, X, 1, Z + 6, "south", "room.pond")
    a.marker("pond", X, 0, Z + 6)


def greenhouse():
    a = Part("botanical-house")
    shell(a, X, 62, 29, 30, 7, "glass", "moss_block", "glass", 5)
    # Beams instead of a ceiling leave the trees their light and their height.
    a.clear(322, 7, 63, 378, 7, 91)
    hips(a, 320, 61, 380, 93, 8, 5, "glass")
    for u in between(322, 378):
        if (u - 322) % 7:
            continue
        a.tile(u, 62, u, 92, TRIM, 7)
        for k in (66, 71, 77, 83, 88):
            a.put(u, 7, k, LIGHT)
        for j in range(5):
            if 320 + j <= u <= 380 - j:
                a.tile(u, 61 + j, u, 62 + j, TRIM, 8 + j)
                a.tile(u, 92 - j, u, 93 - j, TRIM, 8 + j)
        if 324 <= u <= 376:
            a.tile(u, 65, u, 89, TRIM, 12)
    a.tile(347, 63, 353, 91, PATH)
    a.tile(322, 76, 378, 78, PATH)
    rainforest(a, 323, 64)
    desert(a, 355, 64)
    rainbow(a, 323, 80)
    mushrooms(a, 355, 80)
    pond(a)
    return a
