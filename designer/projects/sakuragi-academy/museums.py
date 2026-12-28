"""Exhibitions of the main building. The skeleton and the biplane take two storeys.

A long room has a pair of doors in the middle. A hall keeps V = 11 to 14 of the next storey as a balcony.
"""

from components.blocks import LIGHT, between, facing

from .model import TRIM


def path(r, u, v, heights, block, step=1):
    """A slanting row of blocks. Each column reaches the height of the one before."""
    last = heights[0]
    for i, h in enumerate(heights):
        r.line(u + i * step, v, u + i * step, v, block, min(h, last), max(h, last))
        last = h


def fossils(r):
    # A long-necked giant looks over the balcony. A flying reptile and the great volcano watch.
    r.gallery(58, "dark_oak_fence")
    r.floor(0, 0, 58, 10, "smooth_sandstone")
    for u in range(4, 58, 10):
        r.items([(u, 0), (u, 9)], LIGHT, 0)
    bone = "bone_block"
    r.line(20, 5, 37, 5, bone, 6, 6)
    for u in (22, 35):
        r.line(u, 3, u, 7, bone, 5, 5)
        for v in (3, 7):
            r.line(u, v, u, v, bone, 1, 4)
            r.item(u + 1, v, bone)
    for u in (25, 27, 29, 31, 33):
        r.line(u, 3, u, 7, bone, 6, 6)
        for v in (3, 7):
            r.line(u, v, u, v, bone, 3 + abs(u - 29) // 4, 5)
    path(r, 38, 5, (6, 7, 7, 8, 8, 9, 9, 10), bone)
    r.line(45, 5, 50, 5, bone, 10, 10)
    r.line(46, 4, 48, 6, bone, 10, 10)
    r.items([(47, 4), (47, 6)], "black_concrete", 10)
    path(r, 19, 5, (6, 5, 5, 4, 4, 3, 3, 2, 2, 1, 1, 1), bone, -1)
    # The reptile hangs above the place where students dig.
    r.line(2, 5, 6, 5, bone, 9, 9)
    r.item(7, 5, "orange_wool", 9)
    r.line(4, 0, 4, 10, bone, 9, 9)
    r.line(3, 1, 3, 9, "brown_wool", 9, 9)
    r.line(4, 5, 4, 5, "iron_bars", 10, 11)
    r.floor(1, 2, 6, 8, "brown_terracotta")
    r.items([(1, 2), (2, 2), (1, 3), (6, 8), (5, 8), (6, 7)], "packed_mud")
    r.line(3, 4, 3, 6, bone)
    r.item(5, 4, bone)
    r.item(1, 8, "crafting_table")
    r.item(1, 8, "lantern", 2)
    # The jaws of a hunter and a nest with one early hatchling.
    r.line(52, 1, 56, 3, TRIM)
    r.line(52, 1, 55, 3, bone, 2, 2)
    r.line(52, 1, 56, 3, bone, 4, 4)
    r.line(55, 1, 56, 3, bone, 3, 3)
    r.items([(54, 1), (54, 3)], "black_concrete", 4)
    r.line(52, 7, 55, 10, "hay_block")
    r.line(53, 8, 54, 9, "moss_block")
    r.items([(53, 8), (54, 9)], "white_wool", 2)
    r.item(54, 8, "lime_wool", 2)
    for u, stone in ((12, "orange_stained_glass"), (15, "amethyst_block"), (43, "yellow_stained_glass")):
        r.item(u, 9, TRIM)
        r.item(u, 9, stone, 2)
    volcano = (
        "sssssssssss",
        "sssoosssyys",
        "sssorsssyys",
        "ssnnrnsssss",
        "ssnnrnnssss",
        "snnnrrnnsss",
        "gnnnnrnngsg",
        "ggnnnnngggg",
        "ggggglggggg",
    )
    r.picture(58, 0, 10, volcano, "v")
    r.mark("fossils", 29, 12)


def history(r):
    # The first classroom, the old gate with its founder and what the pupils wore and won.
    r.floor(0, 0, 12, 11, "dark_oak_planks")
    r.line(0, 3, 0, 8, "black_concrete", 2, 3)
    r.line(2, 4, 2, 7, "dark_oak_planks")
    r.item(2, 7, "red_candle", 2)
    tops = ("black_carpet", "red_candle", "white_carpet", "bookshelf", "black_carpet", "cobweb")
    for n, (u, v) in enumerate((u, v) for u in (5, 8, 11) for v in (3, 5, 7, 9)):
        r.item(u, v, "dark_oak_planks")
        r.seat(u + 1, v, "east", "dark_oak_stairs")
        if n % 5 < 3:
            r.item(u, v, tops[(n * 2 + n // 5) % 6], 2)
    r.line(4, 0, 6, 0, "note_block")
    r.line(4, 0, 6, 0, "dark_oak_planks", 2, 2)
    r.floor(15, 0, 29, 11, "polished_andesite")
    for u in (16, 27):
        r.line(u, 5, u + 1, 6, "bricks", 1, 4)
        r.line(u, 5, u + 1, 6, TRIM, 5, 5)
    r.line(18, 5, 26, 5, "iron_bars", 5, 5)
    r.line(21, 1, 23, 3, TRIM)
    r.line(22, 2, 22, 2, "quartz_pillar", 2, 4)
    r.items([(21, 2), (23, 2)], "smooth_quartz", 4)
    r.item(22, 2, "smooth_quartz", 5)
    r.item(22, 3, "gold_block")
    r.items([(17, 1), (27, 1)], "azalea_leaves")
    prizes = ("gold_block", "target", "jukebox", "gold_block", "melon", "amethyst_block")
    for n, u in enumerate((32, 36, 40)):
        r.line(u, 2, u + 1, 2, "dark_oak_planks")
        r.item(u, 2, prizes[2 * n], 2)
        r.item(u + 1, 2, prizes[2 * n + 1], 2)
        r.line(u, 2, u + 1, 2, "glass", 3, 3)
    for u, cloth, hat in ((32, "black", "yellow"), (35, "blue", "white"), (38, "purple", "red")):
        r.item(u, 7, "dark_oak_fence")
        r.line(u, 7, u, 7, cloth + "_wool", 2, 3)
        r.item(u, 7, hat + "_wool", 4)
    r.item(35, 6, "red_wool", 3)
    r.picture(43, 1, 4, ("nnnaabbssgg", "nknakbkskgk", "nnnaabbssgg"), "v")
    r.mark("history", 22, 11)


def languages(r):
    # One corner of London, one of Paris and one of Beijing.
    r.floor(0, 0, 13, 9, "polished_andesite")
    r.line(1, 1, 3, 3, "red_concrete", 1, 4)
    r.clear(2, 2, 2, 3, 3)
    for h in (2, 3):
        r.items([(1, 2), (3, 2), (2, 1)], "glass", h)
    r.line(6, 0, 12, 3, "red_wool", 1, 4)
    for h in (2, 4):
        r.line(6, 3, 11, 3, "glass", h, h)
    r.items([(6, 3), (12, 3)], LIGHT)
    r.line(0, 6, 1, 7, "smooth_sandstone", 1, 5)
    r.item(1, 7, "white_wool", 4)
    r.item(1, 6, "gold_block", 5)
    r.line(6, 6, 8, 7, "dark_oak_planks")
    r.items([(6, 6), (8, 7)], "cake", 2)
    for u in (6, 8):
        r.seat(u, 5, r.back, "dark_oak_stairs")
        r.seat(u, 8, r.front, "dark_oak_stairs")
    for u in (16, 22):
        r.line(u, 3, u, 3, "birch_fence", 1, 3)
    for u in range(16, 23):
        r.line(u, 0, u, 3, ("red_wool", "white_wool")[u % 2], 4, 4)
    r.line(16, 0, 22, 0, "birch_planks")
    for u in (17, 18, 20, 21):
        r.item(u, 0, "hay_block" if u % 3 else "cake", 2)
    for u, v in ((17, 6), (21, 7)):
        r.item(u, v, "birch_planks")
        r.item(u, v, "red_candle" if u == 17 else "lantern", 2)
        r.seat(u - 1, v, "west")
        r.seat(u + 1, v, "east")
    for u, v in ((25, 3), (27, 3), (25, 5), (27, 5)):
        r.line(u, v, u, v, "iron_block", 1, 2)
    r.line(25, 3, 27, 5, "iron_block", 3, 3)
    r.line(26, 4, 26, 4, "iron_block", 4, 5)
    r.floor(30, 1, 42, 9, "red_terracotta")
    for u in (31, 41):
        for v in (2, 9):
            r.line(u, v, u, v, "red_concrete", 1, 4)
    for v in (2, 9):
        r.line(31, v, 41, v, "yellow_wool", 5, 5)
    for u in (31, 41):
        r.line(u, 2, u, 9, "yellow_wool", 5, 5)
    r.items([(34, 9), (38, 9), (34, 2), (38, 2)], "red_wool", 4)
    r.line(35, 5, 37, 6, "dark_oak_planks")
    r.items([(35, 5), (37, 6)], "white_carpet", 2)
    r.item(36, 5, "lantern", 2)
    for u in (35, 37):
        r.seat(u, 4, r.back, "dark_oak_stairs")
        r.seat(u, 7, r.front, "dark_oak_stairs")
    r.picture(43, 3, 4, ("yryyry", "rryyrr", "yrrrry", "yyrryy"), "v")
    r.mark("languages", 24, 12)


def railway(r):
    # Three trains cross a river and a mountain. Whoever likes may drive a full-size cab.
    r.line(6, 2, 50, 8, "spruce_planks")
    r.line(7, 3, 49, 7, "moss_block")
    r.line(22, 3, 24, 7, "light_blue_concrete")
    for v in (3, 7):
        r.line(8, v, 48, v, "polished_deepslate")
    for u in (8, 48):
        r.line(u, 3, u, 7, "polished_deepslate")
    for u in range(32, 47):
        for v in range(3, 8):
            high = 5 - int((abs(u - 39) + 1.4 * abs(v - 5)) / 1.7)
            low = 3 if v in (3, 7) else 2
            if high >= low:
                r.line(u, v, u, v, "stone", low, high)
                r.item(u, v, "snow_block" if high == 5 else "moss_block" if high < 4 else "stone", high)
    r.item(39, 1, LIGHT, 0)
    r.line(12, 3, 16, 3, "red_concrete", 2, 2)
    r.item(17, 3, "iron_block", 2)
    r.line(26, 7, 30, 7, "blue_concrete", 2, 2)
    r.item(31, 7, "white_concrete", 2)
    r.line(48, 4, 48, 5, "yellow_concrete", 2, 2)
    homes = (
        (10, 5, "white_concrete", "red"),
        (12, 6, "birch_planks", "blue"),
        (20, 5, "bricks", "green"),
        (18, 6, "white_concrete", "orange"),
    )
    for u, v, wall, roof in homes:
        r.item(u, v, wall, 2)
        r.item(u, v, roof + "_wool", 3)
    r.line(14, 5, 16, 5, "bricks", 2, 2)
    r.item(15, 5, "gold_block", 3)
    r.line(26, 5, 30, 5, "smooth_quartz", 2, 2)
    r.item(28, 5, "polished_deepslate", 3)
    r.items([(9, 4), (11, 4), (19, 4), (21, 6), (25, 4), (31, 4), (47, 6)], "azalea_leaves", 2)
    r.items([(13, 4), (17, 6), (25, 6)], "cherry_leaves", 2)
    r.line(0, 2, 0, 8, "lime_concrete", 1, 5)
    r.line(0, 3, 0, 7, "glass", 3, 4)
    r.items([(0, 2), (0, 8)], LIGHT, 2)
    r.line(1, 3, 1, 7, "polished_deepslate")
    r.items([(1, 3), (1, 6)], "red_candle", 2)
    r.seat(3, 4, "east", "dark_oak_stairs")
    r.seat(3, 6, "east", "dark_oak_stairs")
    r.line(54, 2, 54, 6, "dark_oak_planks")
    r.items([(54, 3), (54, 5)], "black_concrete", 2)
    r.items([(54, 2), (54, 6)], "lime_stained_glass", 2)
    r.seat(55, 4, "east")
    r.line(58, 0, 58, 5, facing("barrel", "west"), 1, 2)
    for u in (11, 14, 19, 33, 38, 45):
        r.seat(u, 10)
    r.mark("railway", 29, 12)


def ball(r, u, v, h, radius, colors):
    """The striped skin of a balloon."""
    for i in between(-radius, radius):
        for j in between(-radius, radius):
            for k in between(-radius, radius):
                size = i * i + j * j + k * k
                if (radius - 1.2) ** 2 <= size <= (radius + 0.2) ** 2:
                    r.item(u + i, v + j, colors[(i + radius) // 2 % len(colors)] + "_wool", h + k)


def flight(r):
    # A biplane hangs from the roof between paper planes. A balloon and a rocket wait for the start.
    r.gallery(58, "iron_bars")
    r.floor(0, 2, 58, 8, "black_concrete")
    for u in range(2, 56, 6):
        r.floor(u, 5, u + 2, 5, "white_concrete")
    for u in range(4, 58, 10):
        r.items([(u, 1), (u, 9)], LIGHT, 0)
    r.line(20, 5, 33, 5, "red_wool", 5, 6)
    r.line(26, 4, 32, 6, "red_wool", 5, 6)
    r.item(27, 5, "glass", 7)
    r.line(28, 0, 30, 10, "red_wool", 5, 5)
    r.line(28, 0, 30, 10, "red_wool", 8, 8)
    for v in (1, 9):
        r.line(28, v, 30, v, "yellow_wool", 8, 8)
        r.line(28, v, 28, v, "dark_oak_fence", 6, 7)
        r.line(30, v, 30, v, "dark_oak_fence", 6, 7)
    r.line(29, 5, 29, 5, "dark_oak_fence", 7, 7)
    r.line(34, 5, 34, 5, "iron_block", 5, 6)
    r.line(35, 5, 35, 5, "dark_oak_planks", 3, 8)
    r.line(20, 3, 21, 7, "red_wool", 6, 6)
    r.line(20, 5, 21, 5, "yellow_wool", 7, 7)
    r.item(20, 5, "yellow_wool", 8)
    for v in (4, 6):
        r.item(31, v, "dark_oak_fence", 4)
        r.item(31, v, "black_concrete", 3)
    r.line(29, 2, 29, 2, "iron_bars", 9, 11)
    r.line(29, 8, 29, 8, "iron_bars", 9, 11)
    r.line(20, 5, 20, 5, "iron_bars", 9, 11)
    for u, v, h, color in ((7, 3, 9, "white"), (12, 7, 7, "light_blue"), (15, 2, 10, "pink")):
        r.line(u - 2, v - 1, u - 1, v + 1, color + "_wool", h, h)
        r.line(u, v, u + 1, v, color + "_wool", h, h)
        r.line(u - 1, v, u - 1, v, "iron_bars", h + 1, 11)
    ball(r, 51, 5, 8, 3, ("yellow", "orange", "white"))
    r.item(51, 5, LIGHT, 7)
    r.line(50, 4, 52, 6, "stripped_oak_wood")
    r.item(51, 5, "hay_block")
    for u, v in ((50, 4), (52, 4), (50, 6), (52, 6)):
        r.line(u, v, u, v, "birch_fence", 2, 5)
    r.line(41, 5, 43, 5, "white_concrete", 2, 8)
    r.line(42, 4, 42, 6, "white_concrete", 2, 8)
    r.line(42, 5, 42, 5, "red_concrete", 9, 10)
    r.item(42, 6, "light_blue_stained_glass", 6)
    r.line(40, 5, 44, 5, "red_concrete", 1, 2)
    r.line(42, 3, 42, 7, "red_concrete", 1, 2)
    r.item(42, 5, "white_concrete", 2)
    r.line(2, 8, 5, 8, "polished_deepslate")
    r.items([(2, 8), (5, 8)], "black_concrete", 2)
    r.item(4, 8, "lime_stained_glass", 2)
    r.seat(3, 9, r.front)
    r.line(16, 9, 18, 9, "iron_block")
    r.items([(16, 9), (18, 9)], "polished_deepslate", 2)
    r.item(17, 9, facing("blast_furnace", r.front), 2)
    r.mark("flight", 29, 12)


ART = (
    ("sssswwsss", "swwssbwws", "wbbwbbbsw", "bbbbbbbbb"),
    ("sssswssss", "ssswrwsss", "ssrrrrrss", "srrrrrrrg"),
    ("bybbwwbyb", "bbwwsbwbb", "kbbwwbbbk", "kkbbykbyk"),
    ("yosssyoys", "oyosyoyos", "sgsssgsgs", "sgnnngnnn"),
    ("rrkwwkyyk", "rrkwwkwwk", "kkkkkkkkk", "wwkbbkwwk"),
    ("pkpppkppp", "pkkkkkppp", "pkykykppp", "pkkpkkkkk"),
)


def paintings(r):
    # Six great pictures on both sides of three walls: wave, mountain, night, sunflowers, squares and cat.
    for n, u in enumerate((2, 17, 32)):
        r.line(u, 5, u + 8, 7, TRIM)
        r.line(u, 6, u + 8, 6, "white_concrete", 2, 5)
        r.picture(u, 7, 5, ART[2 * n])
        r.picture(u, 5, 5, ART[2 * n + 1])
        r.line(u + 3, 1, u + 5, 1, "dark_oak_slab")
        r.line(u + 3, 10, u + 5, 10, "dark_oak_slab")
    r.line(13, 5, 14, 6, TRIM)
    r.line(13, 5, 13, 5, "oxidized_copper", 2, 4)
    r.item(14, 5, "oxidized_copper", 4)
    r.line(28, 5, 29, 6, TRIM)
    r.line(29, 5, 29, 5, "quartz_pillar", 2, 3)
    r.item(29, 5, "smooth_quartz", 4)
    r.item(28, 6, "gold_block", 2)
    # A student copies the cat.
    r.item(41, 10, "birch_fence")
    r.item(41, 10, "white_wool", 2)
    r.item(42, 10, "crafting_table")
    r.line(0, 9, 0, 11, "dark_oak_planks")
    r.item(0, 9, "lantern", 2)
    r.mark("paintings", 22, 12)


def kites(r):
    # Kites on the walls and below the ceiling, bamboo and paper on the table.
    shapes = (
        (0, 1, ("..r..", ".ryr.", "ryyyr", ".ryr.", "..r..")),
        (0, 7, ("bb.bb", "bwbwb", ".bwb.", "..b..", "..b..")),
        (13, 0, (".ggg.", "gkgkg", "ggggg", ".grg.", "..r..")),
        (13, 6, ("m...m", "mpmpm", "mmpmm", ".mmm.", "m...m")),
    )
    for u, v, rows in shapes:
        r.picture(u, v, 5, rows, "v")
    for u, v, color, tail in ((5, 2, "orange", "white"), (9, 9, "light_blue", "yellow")):
        r.line(u - 1, v, u + 1, v, color + "_wool", 5, 5)
        r.line(u, v - 1, u, v + 1, color + "_wool", 5, 5)
        r.line(u + 2, v, u + 3, v, tail + "_wool", 5, 5)
    r.line(4, 5, 8, 6, "birch_planks")
    for u, v, sheet in ((4, 5, "red"), (5, 5, "white"), (7, 6, "yellow"), (8, 5, "light_blue")):
        r.item(u, v, sheet + "_carpet", 2)
    r.item(6, 5, "lantern", 2)
    r.seat(5, 4, r.back)
    r.seat(7, 7)
    r.line(2, 0, 3, 0, "bamboo_planks", 1, 3)
    r.line(8, 0, 10, 0, facing("barrel", r.front))
    r.items([(8, 0), (10, 0)], "white_wool", 2)
    r.mark("kites", 6, 12)


def shop(r, u, U, wall, eaves, floor):
    """An open front between two side walls, with a striped awning over the street."""
    r.floor(u, 0, U, 6, floor)
    for side in (u, U):
        r.line(side, 0, side, 5, wall, 1, 4)
    r.line(u, 6, U, 6, wall, 4, 4)
    r.line(u, 6, U, 6, "dark_oak_planks", 5, 5)
    for i in between(u, U):
        r.item(i, 7, eaves[(i - u) % len(eaves)] + "_wool", 4)


def oldtown(r):
    # A street of sixty years ago: sweets, a barber, noodles, a cinema and the first televisions.
    r.floor(0, 7, 58, 12, "polished_andesite")
    shop(r, 0, 10, "birch_planks", ("pink", "white"), "oak_planks")
    r.line(1, 4, 9, 4, "oak_planks")
    sweets = ("red", "yellow", "lime", "orange", "magenta", "light_blue", "purple")
    for u in range(1, 10):
        r.item(u, 4, sweets[u % 7] + "_stained_glass", 2)
        r.line(u, 0, u, 0, sweets[(u * 3) % 7] + "_wool", 1, 1 + u % 3)
    r.seat(5, 3, r.back)
    shop(r, 12, 20, "white_concrete", ("blue", "white", "red"), "white_concrete")
    for u in (14, 17):
        r.seat(u, 3, r.front, "dark_oak_stairs")
        r.item(u, 1, TRIM)
        r.line(u, 0, u, 0, "glass", 2, 3)
        r.item(u, 0, TRIM)
    r.item(19, 1, "cauldron")
    for h, color in enumerate(("red", "white", "blue"), 1):
        r.item(21, 6, color + "_concrete", h)
    shop(r, 23, 33, "spruce_planks", ("red",), "smooth_stone")
    r.line(24, 4, 32, 4, "stripped_spruce_wood")
    for u in (25, 27, 30):
        r.item(u, 4, "white_carpet", 2)
        r.seat(u, 5, r.front, "spruce_stairs")
    for u in (24, 26, 30, 32):
        r.item(u, 6, "red_wool", 3)
    r.items([(25, 0), (29, 0)], facing("smoker", r.front))
    r.items([(27, 0), (31, 0)], "cauldron")
    shop(r, 35, 46, "bricks", ("yellow", "black"), "red_terracotta")
    r.picture(36, 3, 5, ("bbggbbbbbb", "bbgyggbbrr", "bbgggbbarr", "kkkggkkaak"))
    r.line(36, 3, 45, 3, "bricks")
    r.line(38, 5, 39, 5, "dark_oak_planks")
    r.item(38, 5, "gold_block", 2)
    r.line(43, 5, 44, 5, "red_concrete")
    r.items([(43, 5), (44, 5)], "yellow_wool", 2)
    shop(r, 48, 58, "stripped_spruce_wood", ("lime", "white"), "birch_planks")
    for u, h in ((50, 1), (52, 1), (54, 1), (51, 3), (53, 3)):
        r.item(u, 0, "black_concrete", h)
    r.line(49, 0, 55, 0, "spruce_planks", 2, 2)
    r.items([(50, 0), (54, 0)], "note_block", 3)
    r.line(57, 1, 57, 3, "jukebox")
    r.line(50, 4, 53, 4, "spruce_planks")
    r.item(51, 4, "white_stained_glass", 2)
    r.item(53, 4, "black_concrete", 2)
    for u in (11, 34, 47):
        r.line(u, 9, u, 9, "dark_oak_fence", 1, 3)
        r.item(u, 9, "lantern", 4)
    r.line(21, 9, 21, 9, "red_concrete", 1, 2)
    r.line(4, 10, 7, 10, "spruce_slab")
    r.mark("oldtown", 29, 12)


MUSEUMS = {
    "fossils": fossils,
    "history": history,
    "languages": languages,
    "railway": railway,
    "flight": flight,
    "paintings": paintings,
    "kites": kites,
    "oldtown": oldtown,
}
