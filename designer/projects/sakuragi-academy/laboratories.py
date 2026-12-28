"""Rooms of the science building. The hall of life takes two storeys."""

from math import cos, radians, sin

from components.blocks import LIGHT, between, facing

from .fittings import dome
from .model import TRIM

# The periodic table with one letter for each family of elements.
ELEMENTS = (
    "a................n",
    "ab..........mooohn",
    "ab..........pmoohn",
    "abttttttttttpmmohn",
    "abttttttttttppmmhn",
    "abftttttttttpppphn",
    "abetttttttttpppphn",
    "",
    "..fffffffffffffff.",
    "..eeeeeeeeeeeeeee.",
)
FAMILIES = {
    "a": "red_terracotta",
    "b": "orange_terracotta",
    "t": "light_blue_concrete",
    "p": "lime_terracotta",
    "m": "cyan_terracotta",
    "o": "green_concrete",
    "h": "bamboo_planks",
    "n": "blue_concrete",
    "f": "pink_terracotta",
    "e": "brown_terracotta",
}
# Samples on the table by their group and period.
SAMPLES = {
    (8, 4): "iron_block",
    (11, 4): "oxidized_copper",
    (14, 2): "black_concrete",
    (16, 3): "yellow_wool",
    (11, 6): "gold_block",
    (18, 2): "orange_stained_glass",
    (17, 3): "lime_stained_glass",
    (14, 3): "polished_deepslate",
    (1, 3): "white_wool",
}
RAINBOW = ("red", "orange", "yellow", "lime", "light_blue", "blue", "purple")


def curve(points):
    """Join places in a plane, so that each one shares a side with the one before."""
    path = []
    for u, v in points:
        place = round(u), round(v)
        if path and place == path[-1]:
            continue
        if path and place[0] != path[-1][0] and place[1] != path[-1][1]:
            path.append((place[0], path[-1][1]))
        path.append(place)
    return path


def helix(r):
    # The double helix climbs past the balcony. A skeleton and a microscope for giants flank it.
    r.gallery(26, "iron_bars")
    r.floor(0, 0, 26, 13, "smooth_quartz")
    for u in between(7, 19):
        for v in between(0, 10):
            far = (u - 13) ** 2 + (v - 5) ** 2
            if far <= 30:
                r.floor(u, v, u, v, "pink_terracotta" if far <= 20 else "orange_terracotta")
    r.items([(3, 0), (3, 8), (9, 2), (9, 8), (17, 2), (17, 8), (23, 0), (23, 8)], LIGHT, 0)
    pairs = (("red", "lime"), ("yellow", "blue"), ("lime", "red"), ("blue", "yellow"))
    for h in between(1, 10):
        for turn, strand in ((0, "cyan_concrete"), (180, "white_concrete")):
            angles = range(36 * h + turn, 36 * h + turn + 37, 4)
            ring = curve((13 + 3.4 * cos(radians(t)), 5 + 3.4 * sin(radians(t))) for t in angles)
            r.items(ring, strand, h)
            if h % 2:
                end = ring[len(ring) // 2]
                steps = [(13 + (end[0] - 13) * i / 8, 5 + (end[1] - 5) * i / 8) for i in range(9)]
                r.items(curve(steps)[:-1], pairs[h // 2 % 4][turn // 180] + "_wool", h)
    bone = "bone_block"
    for u in (2, 4):
        r.line(u, 3, u, 3, bone, 1, 3)
        r.item(u, 4, bone)
    r.line(2, 3, 4, 3, bone, 4, 4)
    r.line(3, 3, 3, 3, bone, 5, 8)
    for h in (6, 7):
        r.line(1, 3, 5, 3, bone, h, h)
    for u in (1, 5):
        r.line(u, 3, u, 3, bone, 4, 5)
    r.line(2, 2, 4, 3, bone, 9, 10)
    r.items([(2, 3), (4, 3)], "black_concrete", 10)
    r.line(21, 1, 25, 5, "polished_deepslate")
    r.line(23, 1, 23, 1, "polished_deepslate", 2, 9)
    r.line(22, 2, 24, 5, "iron_block", 3, 3)
    r.item(23, 4, LIGHT, 2)
    r.item(23, 4, "lime_stained_glass", 4)
    r.line(23, 2, 23, 3, "polished_deepslate", 8, 8)
    r.line(23, 4, 23, 4, "white_concrete", 7, 10)
    r.item(23, 4, "gold_block", 6)
    r.item(23, 5, "black_concrete", 10)
    r.items([(22, 1), (24, 1)], "gold_block", 5)
    # The beat of a heart runs across the wall.
    beat = ("kkkkrkkkkkk", "kkkkrkkkkkk", "rrrkrrkrrrr", "kkrrkrrrkkk", "kkkkkrkkkkk")
    r.picture(26, 0, 10, beat, "v")
    r.mark("helix", 13, 12)


def elements(r):
    # The table of the elements covers the floor. Samples lie on their own places.
    r.floor(0, 0, 26, 13, "white_concrete")
    for v, row in enumerate(ELEMENTS, 1):
        for i, letter in enumerate(row):
            if letter != ".":
                r.floor(5 + i, v, 5 + i, v, FAMILIES[letter])
    for (group, period), block in SAMPLES.items():
        r.item(4 + group, period, block)
    r.line(0, 1, 0, 10, "dark_oak_planks", 2, 4)
    r.line(0, 2, 0, 9, "green_concrete", 2, 4)
    r.items([(0, 3), (0, 5), (0, 8)], "white_concrete", 3)
    r.line(2, 3, 2, 8, TRIM)
    for v, block in ((3, "brewing_stand"), (4, "lime_stained_glass"), (6, "lantern"), (8, "brewing_stand")):
        r.item(2, v, block, 2)
    r.line(26, 0, 26, 11, "dark_oak_planks")
    cases = ("amethyst_block", "gold_block", "iron_block", "oxidized_copper", "yellow_wool", "black_concrete")
    for n, block in enumerate(cases):
        r.item(26, 2 * n, block, 2)
        r.item(26, 2 * n + 1, "glass", 2)
    r.items([(12, 0), (14, 0)], "azalea_leaves")
    r.mark("elements", 13, 11)


def chemistry(r):
    # A still as high as the room, fume hoods on one side and a wall of coloured bottles.
    r.floor(0, 0, 12, 13, "polished_diorite")
    r.line(0, 1, 0, 9, "iron_block")
    r.line(0, 1, 0, 9, "iron_block", 4, 5)
    for v in between(1, 9):
        if v % 3 == 1:
            r.line(0, v, 0, v, "glass", 2, 3)
        else:
            r.item(0, v, "brewing_stand" if v % 3 == 2 else "cauldron", 2)
    r.line(4, 1, 8, 2, "polished_deepslate")
    column = ("purple", "light_blue", "lime", "yellow")
    for h, color in enumerate(column, 2):
        r.item(5, 1, color + "_stained_glass", h)
    r.line(6, 1, 7, 1, "iron_bars", 5, 5)
    r.line(7, 1, 7, 1, "iron_bars", 3, 4)
    r.item(7, 1, "yellow_stained_glass", 2)
    r.items([(4, 2), (8, 2)], "brewing_stand", 2)
    r.item(4, 1, "lantern", 2)
    for v in (5, 9):
        r.line(3, v, 8, v, TRIM)
        r.item(5, v, "cauldron")
        r.items([(3, v), (7, v)], "brewing_stand", 2)
        r.item(8, v, ("magenta", "orange")[v // 9] + "_stained_glass", 2)
        for u in (3, 5, 7):
            r.seat(u, v + 1)
    for v in between(1, 10):
        r.item(12, v, "spruce_planks")
        for h in (2, 3):
            r.item(12, v, RAINBOW[(v * 3 + h * 2) % 7] + "_stained_glass", h)
        r.item(12, v, "spruce_planks", 4)
    r.mark("chemistry", 6, 11)


def crystals(r):
    # A cave of crystals beside a cut through the crust of the earth.
    r.floor(0, 0, 12, 11, "polished_blackstone")
    ridge = (5, 5, 4, 5, 3, 2, 1, 2, 4, 5)
    for i, high in enumerate(ridge):
        r.line(i, 0, i, 0, "stone", 1, high)
        r.line(0, i, 0, i, "stone" if i % 3 else "polished_deepslate", 1, max(1, high - i // 4))
    r.line(1, 1, 3, 1, "stone", 1, 2)
    r.line(1, 2, 1, 4, "stone")
    r.item(1, 1, "stone", 3)
    spires = (
        (2, 2, "amethyst_block", 4),
        (3, 2, "purple_stained_glass", 2),
        (2, 3, "magenta_stained_glass", 2),
        (6, 2, "light_blue_stained_glass", 3),
        (7, 2, "cyan_stained_glass", 1),
        (6, 3, "cyan_stained_glass", 2),
        (2, 7, "amethyst_block", 2),
        (3, 7, "purple_stained_glass", 1),
        (2, 8, "magenta_stained_glass", 1),
    )
    for u, v, block, high in spires:
        r.line(u, v, u, v, block, 1, high)
    r.items([(3, 3), (7, 3), (3, 8)], LIGHT, 0)
    layers = ("polished_deepslate", "stone", "brown_terracotta", "smooth_sandstone", "dirt")
    for v in between(0, 10):
        fold = (0, 0, 1, 1, 1, 0, 0, 0, -1, -1, 0)[v]
        for h in between(1, 5):
            r.item(12, v, layers[max(0, min(4, h - 1 + fold))], h)
    r.item(12, 3, "gold_block", 2)
    r.item(12, 8, "bone_block", 3)
    r.line(6, 7, 8, 7, "smithing_table")
    r.item(6, 7, "amethyst_block", 2)
    r.item(8, 7, "lantern", 2)
    r.seat(7, 8)
    r.mark("crystals", 5, 10)


def physics(r):
    # A cradle of iron balls, a coil that throws lightning and a prism that splits the light.
    for u in (1, 9):
        r.line(u, 3, u, 3, "polished_blackstone", 1, 5)
        r.line(u, 2, u, 4, "polished_blackstone")
    r.line(2, 3, 8, 3, "polished_blackstone", 5, 5)
    for u in between(4, 7):
        r.line(u, 3, u, 3, "iron_bars", 3, 4)
        r.item(u, 3, "iron_block", 2)
    r.item(2, 3, "iron_bars", 4)
    r.item(2, 3, "iron_block", 3)
    for i in between(-3, 3):
        for j in between(-3, 3):
            if max(abs(i), abs(j)) == 3:
                r.floor(13 + i, 5 + j, 13 + i, 5 + j, "gold_block" if (i + j) % 2 else "black_concrete")
    r.line(12, 4, 14, 6, "polished_deepslate")
    r.line(13, 5, 13, 5, "oxidized_copper", 2, 4)
    r.line(12, 4, 14, 6, "iron_block", 5, 5)
    r.item(13, 5, LIGHT, 5)
    bolts = ((15, 5, 5), (15, 5, 4), (16, 5, 4), (16, 5, 3), (16, 6, 3), (11, 5, 5), (11, 5, 4), (11, 4, 4))
    for u, v, h in bolts:
        r.item(u, v, "light_blue_stained_glass", h)
    r.line(17, 6, 19, 6, "white_wool")
    for i in range(3):
        r.line(20 + i, 6 - i, 20 + i, 6 + i, "glass", 1, 2)
    for n, color in enumerate(RAINBOW):
        v = 3 + n
        r.line(23, 4 + n * 5 // 7, 23, 4 + n * 5 // 7, color + "_carpet")
        r.line(24, v, 25, v, color + "_carpet")
        r.line(26, v, 26, v, color + "_wool", 1, 4)
    for u in (2, 5):
        r.line(u, 8, u + 1, 8, TRIM)
        r.item(u, 8, ("target", "note_block")[u // 5], 2)
        r.seat(u + 1, 9)
    r.line(16, 0, 24, 0, TRIM)
    r.item(16, 0, "lantern", 2)
    r.item(18, 0, "iron_block", 2)
    r.item(19, 0, "gold_block", 2)
    r.item(21, 0, facing("end_rod", "up"), 2)
    r.item(24, 0, "jukebox", 2)
    r.mark("physics", 13, 11)


def computers(r):
    # The machines run an old game on the wall. The servers hum below the window.
    r.floor(0, 0, 12, 11, "polished_blackstone")
    for v in (2, 6, 10):
        r.floor(1, v, 12, v, "light_blue_concrete")
    invader = ("kklkkkkklkk", "kkklkkklkkk", "kklllllllkk", "kllklllkllk", "lllllllllll")
    r.picture(0, 0, 5, invader, "v")
    for u in (4, 8):
        for v in (3, 4, 7, 8):
            r.item(u, v, "smooth_stone")
            r.item(u, v, ("cyan_concrete", "black_concrete", "lime_concrete")[(u + v) % 3], 2)
            r.seat(u + 1, v, "east")
    for u in between(3, 12):
        r.line(u, 0, u, 0, "black_concrete", 1, 3)
        r.item(u, 0, ("lime", "red", "cyan")[u % 3] + "_stained_glass", 1 + u % 2)
    r.line(12, 4, 12, 9, "smooth_stone")
    for v in (4, 6, 8):
        r.item(12, v, "crafting_table", 2)
    r.mark("computers", 6, 11)


def arena(r):
    # Two robots of the pupils box in a ring. The next one waits in parts.
    r.floor(2, 1, 10, 9, "white_concrete")
    r.floor(6, 1, 6, 9, "black_concrete")
    for u in (2, 10):
        for v in (1, 9):
            r.line(u, v, u, v, "red_concrete" if u == 2 else "blue_concrete", 1, 2)
    r.line(3, 1, 9, 1, "iron_bars")
    for u in (2, 10):
        r.line(u, 2, u, 8, "iron_bars")
    for u, toward, body, glove in ((4, 1, "iron_block", "red"), (8, -1, "oxidized_copper", "blue")):
        for v in (4, 6):
            r.item(u, v, "polished_deepslate")
        r.line(u, 4, u, 6, body, 2, 3)
        r.item(u, 5, body, 4)
        r.item(u, 5, ("orange_stained_glass", "lime_stained_glass")[u // 8], 3)
        r.item(u, 5, facing("lightning_rod", "up"), 5)
        v = 4 if toward > 0 else 6
        r.item(u + toward, v, glove + "_wool", 3)
        r.item(u, 10 - v, glove + "_wool", 4)
    r.line(0, 0, 0, 10, "smooth_stone")
    parts = ("iron_block", "crafting_table", "oxidized_copper", "iron_bars", "smithing_table", "lantern")
    for n, block in enumerate(parts):
        r.item(0, 2 * n, block, 2)
    r.line(12, 3, 12, 8, facing("spruce_stairs", "east"))
    r.mark("arena", 6, 11)


def bakery(r):
    # The cake for the whole school stands in the middle. A brick oven bakes the bread.
    r.floor(0, 0, 12, 11, "smooth_quartz")
    r.line(0, 2, 1, 6, "bricks", 1, 3)
    r.items([(1, 3), (1, 5)], facing("furnace", "east"), 2)
    r.items([(1, 3), (1, 5)], facing("smoker", "east"))
    r.line(0, 4, 0, 4, "bricks", 4, 5)
    r.line(0, 8, 0, 10, "hay_block", 1, 2)
    r.line(4, 4, 8, 6, "white_wool")
    r.line(5, 3, 7, 7, "white_wool")
    r.line(5, 4, 7, 6, "pink_wool", 2, 2)
    r.items([(5, 4), (7, 6)], "red_wool", 2)
    r.line(6, 5, 6, 5, "white_wool", 3, 3)
    r.items([(5, 5), (7, 5), (6, 4), (6, 6)], "white_carpet", 3)
    r.item(6, 5, "red_candle", 4)
    r.line(3, 0, 11, 0, TRIM)
    r.item(3, 0, "pumpkin", 2)
    r.items([(5, 0), (6, 0)], "cake", 2)
    r.item(8, 0, "melon", 2)
    r.line(10, 0, 11, 0, "white_wool", 2, 2)
    r.line(12, 2, 12, 10, TRIM)
    r.items([(12, 4), (12, 8)], "cauldron")
    for v, block in ((2, "hay_block"), (3, "cake"), (6, "orange_carpet"), (10, "cake")):
        r.item(12, v, block, 2)
    r.mark("bakery", 6, 10)


def insects(r):
    # A ladybird for giants, a butterfly on the wall and glass boxes full of leaves.
    r.floor(0, 0, 12, 11, "moss_block")
    dots = {(1, 1), (-1, -1), (2, -1), (-2, 1), (1, -2), (-1, 2)}
    for i, j, h in dome(3):
        r.item(6 + i, 5 + j, "black_wool" if i == 0 or (i, j) in dots else "red_wool", h + 1)
    r.item(6, 5, LIGHT, 0)
    r.line(5, 9, 7, 9, "black_wool", 1, 2)
    r.items([(5, 9), (7, 9)], "white_wool", 2)
    r.line(0, 0, 0, 10, "spruce_planks")
    for v in between(0, 10):
        if v % 3 == 0:
            r.line(0, v, 0, v, "glass", 2, 3)
        else:
            r.item(0, v, ("oak_leaves", "azalea_leaves", "cobweb", "flowering_azalea_leaves")[v % 4], 2)
    wings = ("kooo...oook", "koyyo.oyyok", ".kooo.oook.", "..koy.yok..", "...kk.kk...")
    r.picture(12, 0, 5, wings, "v")
    r.line(12, 5, 12, 5, "black_wool", 1, 4)
    r.line(2, 0, 4, 0, "composter")
    r.items([(8, 0), (10, 0)], "fern")
    r.items([(9, 0), (1, 11), (11, 11)], "poppy")
    r.mark("insects", 9, 10)


def space(r):
    # Mission control watches its lander on a moon of its own.
    r.floor(0, 0, 9, 13, "polished_blackstone")
    course = ("kkkkkkkkwwk", "kkkooookwwk", "kookkkkokkk", "sskkkkkkkkk")
    r.picture(0, 0, 5, course, "v")
    for u in (3, 7):
        r.line(u, 2, u, 9, "polished_deepslate")
        for v in (2, 4, 7, 9):
            r.item(u, v, ("light_blue_concrete", "black_concrete", "lime_concrete")[(u + v) % 3], 2)
            r.seat(u + 1, v, "east")
    r.floor(10, 0, 26, 11, "smooth_stone")
    for u, v, reach in ((13, 3, 4), (24, 3, 4), (14, 9, 2), (22, 9, 2)):
        for i in between(-2, 2):
            for j in between(-2, 2):
                if i * i + j * j <= reach:
                    r.floor(u + i, v + j, u + i, v + j, "polished_andesite")
    r.line(10, 0, 26, 0, "black_concrete", 1, 5)
    r.line(26, 1, 26, 11, "black_concrete", 1, 5)
    r.items([(12, 0), (17, 0), (22, 0), (25, 0)], "white_wool", 4)
    r.items([(11, 0), (15, 0), (20, 0)], "yellow_wool", 2)
    for v, h in ((2, 2), (4, 5), (9, 2), (11, 4)):
        r.item(26, v, "white_wool", h)
    for v, h, color in ((6, 3, "green"), (7, 3, "light_blue"), (6, 4, "light_blue"), (7, 4, "white")):
        r.item(26, v, color + "_wool", h)
    r.line(17, 4, 19, 6, "gold_block", 2, 2)
    for u, v in ((16, 5), (20, 5), (18, 3), (18, 7)):
        r.line(u, v, u, v, "iron_bars", 1, 2)
    r.line(17, 4, 19, 6, TRIM, 3, 3)
    r.items([(17, 6), (19, 6)], "black_concrete", 3)
    r.item(18, 5, TRIM, 4)
    r.item(18, 5, facing("end_rod", "up"), 5)
    r.line(23, 6, 23, 6, "white_concrete", 1, 2)
    r.item(23, 6, "orange_stained_glass", 3)
    r.line(12, 6, 12, 6, "iron_bars", 1, 4)
    r.line(13, 6, 14, 6, "red_wool", 4, 4)
    r.line(13, 6, 14, 6, "white_wool", 3, 3)
    r.mark("space", 13, 12)


LABORATORIES = {
    f.__name__: f
    for f in (helix, elements, chemistry, crystals, physics, computers, arena, bakery, insects, space)
}
