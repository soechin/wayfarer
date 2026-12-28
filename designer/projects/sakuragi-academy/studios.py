"""Rooms of the arts building. The hall of sculpture takes the two upper storeys below a skylight."""

from math import cos, radians, sin

from components.blocks import LIGHT, between, facing

from .model import TRIM

DYES = ("red", "orange", "yellow", "lime", "light_blue", "blue", "purple", "magenta")
CLAY = ("orange_terracotta", "brown_terracotta", "cyan_terracotta", "red_terracotta", "pink_terracotta")


def orchestra(r):
    # Chairs in half circles face the conductor. The drums stand on the highest step.
    r.line(0, 0, 4, 11, "dark_oak_planks")
    r.line(0, 0, 1, 11, "dark_oak_planks", 2, 2)
    for v, drum in ((1, "oxidized_copper"), (4, "oxidized_copper"), (7, "gold_block"), (10, "red_concrete")):
        r.item(1, v, drum, 3)
        r.item(1, v, "white_carpet", 4)
    for v in (1, 3, 5, 7, 9, 11):
        r.seat(3, v, "west", "dark_oak_stairs", 2)
    taken = set()
    for radius, step in ((5, 30), (9, 20)):
        for turn in range(180 - 3 * step, 181 + 3 * step, step):
            u, v = round(20 + radius * cos(radians(turn))), round(5 + 0.95 * radius * sin(radians(turn)))
            if 5 < u < 19 and 0 <= v <= 10 and (u, v) not in taken:
                taken.update((u + i, v + j) for i in (-1, 0, 1) for j in (-1, 0, 1))
                r.seat(u, v, "west")
                if (u + 1, v) != (20, 5):
                    r.item(u + 1, v, "dark_oak_fence")
                    r.item(u + 1, v, "white_carpet", 2)
    r.line(20, 4, 21, 6, "dark_oak_planks")
    r.item(20, 5, facing("lectern", "east"), 2)
    # A harp, a grand piano and two double basses wait at the wall.
    r.line(23, 1, 23, 1, "gold_block", 1, 4)
    r.line(24, 1, 25, 1, "gold_block", 4, 4)
    r.line(24, 1, 24, 1, "iron_bars", 2, 3)
    r.item(24, 1, "gold_block")
    r.line(25, 1, 25, 1, "spruce_planks", 1, 3)
    r.line(23, 8, 25, 10, "black_concrete")
    r.line(24, 8, 25, 9, "black_concrete", 2, 2)
    r.line(22, 8, 22, 10, "quartz_slab")
    r.seat(21, 9, "west", "dark_oak_stairs")
    for u in (7, 9):
        r.line(u, 0, u, 0, "spruce_planks", 1, 2)
        r.line(u, 0, u, 0, "dark_oak_fence", 3, 4)
    r.mark("orchestra", 22, 12)


def pottery(r):
    # A kiln like a beehive, four wheels with half-made pots and the shelves of the finished ones.
    r.floor(0, 0, 12, 11, "polished_andesite")
    r.line(0, 1, 3, 4, "bricks", 1, 2)
    r.line(1, 1, 2, 4, "bricks", 3, 3)
    r.line(0, 2, 3, 3, "bricks", 3, 3)
    r.line(1, 2, 2, 3, "bricks", 4, 4)
    r.item(1, 2, "bricks", 5)
    r.items([(3, 2), (3, 3)], facing("furnace", "east"))
    r.items([(3, 2), (3, 3)], "orange_stained_glass", 2)
    for n, (u, v) in enumerate(((5, 5), (8, 5), (5, 9), (8, 9))):
        r.item(u, v, "smooth_stone")
        r.item(u, v, CLAY[n], 2)
        if n % 3 == 0:
            r.item(u, v, CLAY[n], 3)
        r.seat(u + 1, v, "east", "spruce_stairs")
    for v in between(1, 10):
        r.item(12, v, "spruce_planks")
        r.item(12, v, "cauldron" if v % 4 == 2 else CLAY[v % 5], 2)
        r.item(12, v, "spruce_planks", 3)
        if v % 3:
            r.item(12, v, CLAY[(v * 2 + 1) % 5], 4)
    r.line(0, 7, 0, 10, "packed_mud", 1, 2)
    r.item(0, 10, "packed_mud", 3)
    r.line(5, 0, 10, 0, "spruce_planks")
    r.items([(5, 0), (8, 0)], "cauldron")
    r.items([(6, 0), (10, 0)], "orange_terracotta", 2)
    r.mark("pottery", 10, 11)


def glassworks(r):
    # Glass glows in the furnace. A tree of coloured glass grows in the middle.
    r.floor(0, 0, 12, 11, "bricks")
    r.line(0, 2, 2, 7, "polished_deepslate")
    r.line(0, 2, 2, 7, "polished_deepslate", 4, 4)
    r.line(0, 2, 1, 7, "polished_deepslate", 2, 3)
    r.line(0, 3, 0, 6, LIGHT, 2, 3)
    r.line(1, 3, 1, 6, "orange_stained_glass", 2, 3)
    for v in (2, 7):
        r.line(2, v, 2, v, "polished_deepslate", 2, 3)
    r.line(1, 4, 1, 5, "polished_deepslate", 5, 5)
    r.line(7, 5, 7, 5, "lime_stained_glass", 1, 5)
    r.item(7, 5, LIGHT, 0)
    branches = ((1, 0, 2, "red"), (0, -1, 3, "yellow"), (-1, 0, 4, "light_blue"), (0, 1, 3, "magenta"))
    for i, j, h, color in branches:
        for reach, high in ((1, h), (2, h), (2, h + 1)):
            r.item(7 + reach * i, 5 + reach * j, color + "_stained_glass", high)
        r.item(7 + i, 5 + j, "purple_stained_glass", 5)
    r.line(12, 1, 12, 10, "birch_planks")
    for v in between(1, 10):
        if v % 2:
            r.line(12, v, 12, v, DYES[v * 3 % 8] + "_stained_glass", 2, 2 + v // 2 % 2)
    r.line(4, 0, 10, 0, "smooth_stone")
    r.item(4, 0, "lantern", 2)
    r.item(6, 0, "cyan_stained_glass", 2)
    r.item(7, 0, "white_stained_glass", 2)
    r.item(10, 0, facing("anvil", "east"), 2)
    r.items([(4, 9), (0, 9)], "cauldron")
    r.mark("glassworks", 8, 10)


def weaving(r):
    # A carpet grows on a loom as wide as the window. New cloth dries in the colours of the rainbow.
    r.floor(0, 0, 12, 11, "birch_planks")
    for u in (1, 11):
        r.line(u, 1, u, 1, "dark_oak_planks", 1, 5)
    r.line(2, 1, 10, 1, "dark_oak_planks", 5, 5)
    r.line(2, 1, 10, 1, "dark_oak_planks")
    carpet = ("w.w.w.w.w", "wwwwwwwww", "rorbybror")
    r.picture(2, 1, 4, carpet)
    r.seat(6, 2, None, "dark_oak_stairs")
    for n, v in enumerate((4, 6, 8)):
        for u in (3, 9):
            r.line(u, v, u, v, "birch_fence", 1, 3)
        r.line(3, v, 9, v, "birch_fence", 4, 4)
        for u in between(4, 8):
            if u != 6:
                r.line(u, v, u, v, DYES[(u + 3 * n) % 8] + "_wool", 2 + (u + n) % 2, 3)
    for n, v in enumerate((3, 5, 7, 9)):
        r.item(0, v, "cauldron")
        r.item(0, v, ("red", "blue", "yellow", "green")[n] + "_carpet", 2)
    r.line(12, 3, 12, 10, "birch_planks")
    for v in between(3, 10):
        r.item(12, v, DYES[v % 8] + "_wool", 2)
        if v % 3:
            r.item(12, v, DYES[(v + 4) % 8] + "_wool", 3)
    r.items([(2, 10), (10, 10)], facing("loom", r.front))
    r.mark("weaving", 6, 11)


def studio(r):
    # A band records behind the glass. The desk with its coloured faders stands in front of it.
    r.floor(0, 0, 12, 11, "dark_oak_planks")
    r.line(0, 6, 9, 6, "gray_wool")
    r.line(0, 6, 9, 6, "glass", 2, 3)
    r.line(0, 6, 9, 6, "gray_wool", 4, 5)
    for v in between(0, 5):
        for u in (0, 12):
            for h in between(1, 5):
                r.item(u, v, ("gray_wool", "black_wool")[(v + h) % 2], h)
    r.floor(2, 1, 6, 4, "red_terracotta")
    r.item(4, 3, "red_concrete")
    r.item(4, 3, "white_carpet", 2)
    r.items([(3, 2), (5, 2)], "note_block")
    r.items([(3, 2), (5, 2)], "white_carpet", 2)
    for u in (2, 6):
        r.line(u, 3, u, 3, "iron_bars", 1, 2)
        r.item(u, 3, "yellow_carpet", 3)
    r.seat(4, 1, r.back)
    r.line(9, 4, 9, 4, "iron_bars", 1, 2)
    r.item(9, 4, "black_wool", 3)
    r.line(8, 1, 10, 1, "iron_bars")
    r.line(8, 1, 10, 1, "quartz_slab", 2, 2)
    r.line(2, 8, 8, 8, "polished_blackstone")
    for u, color in enumerate(("lime", "lime", "yellow", "orange", "red", "light_blue", "blue"), 2):
        r.item(u, 8, color + "_carpet", 2)
    r.items([(4, 9), (6, 9)], facing("dark_oak_stairs", r.front))
    for u in (0, 11):
        r.line(u, 8, u, 8, "black_concrete", 1, 3)
        r.item(u, 8, "note_block", 2)
    for v in (9, 11):
        r.item(12, v, "gold_block", 3)
        r.item(12, v, "black_wool", 4)
        r.item(12, v, "black_wool", 2)
    r.mark("studio", 5, 11)


def atelier(r):
    # The floor is a palette. Everybody paints the same pumpkin and no two pictures agree.
    for u in range(27):
        for v in range(12):
            if ((u - 13) / 10) ** 2 + ((v - 5) / 5.6) ** 2 <= 1 and (u - 6) ** 2 + (v - 7) ** 2 > 2:
                r.floor(u, v, u, v, "bamboo_planks")
    blobs = (
        (5, 4, "white_concrete"),
        (8, 1, "red_terracotta"),
        (12, 0, "orange_terracotta"),
        (16, 0, "gold_block"),
        (20, 2, "lime_terracotta"),
        (21, 6, "blue_concrete"),
        (18, 9, "pink_terracotta"),
    )
    for u, v, block in blobs:
        r.floor(u, v, u + 1, v + 1, block)
    r.line(12, 4, 14, 5, TRIM)
    r.item(12, 4, "pumpkin", 2)
    r.item(14, 4, "melon", 2)
    r.item(13, 5, "red_carpet", 2)
    r.item(14, 5, "lantern", 2)
    views = (
        (8, 2, ("sso", "sno")),
        (17, 2, ("yyr", "oor")),
        (7, 6, ("kkk", "kok")),
        (18, 5, ("gol", "ogo")),
        (9, 9, ("www", "wow")),
        (15, 9, ("bob", "ovo")),
    )
    for u, v, rows in views:
        r.items([(u, v), (u + 2, v)], "dark_oak_fence")
        r.line(u, v, u + 2, v, "dark_oak_planks", 2, 2)
        r.picture(u, v, 4, rows)
        r.item(u + 1, v + (1 if v < 9 else -1), "birch_slab")
    r.line(0, 1, 0, 10, "dark_oak_planks")
    for v in between(1, 10):
        r.item(0, v, DYES[v % 8] + "_wool", 2)
    # Every colour has its place around the wheel.
    for n in range(48):
        turn = radians(7.5 * n)
        for reach in (1, 2):
            v, h = round(5 + reach * sin(turn)), round(3 + reach * cos(turn))
            r.item(26, v, DYES[n // 6] + "_wool", h)
    r.item(26, 5, "white_wool", 3)
    r.mark("atelier", 13, 11)


def sculpture(r):
    # A horse steps out of the raw stone. A mobile turns below the skylight.
    r.gallery(26, "dark_oak_fence")
    r.floor(0, 0, 26, 13, "white_concrete")
    r.items([(5, 1), (5, 8), (12, 1), (12, 8), (19, 1), (19, 8), (25, 1), (25, 8)], LIGHT, 0)

    def stone(u):
        return "stone" if u < 12 else "smooth_quartz"

    r.line(8, 3, 21, 7, "polished_andesite")
    for u, v in ((10, 4), (10, 6), (17, 4)):
        r.line(u, v, u, v, stone(u), 2, 4)
    # One foot is in the air.
    r.line(19, 6, 20, 6, "smooth_quartz", 5, 5)
    r.line(20, 6, 20, 6, "smooth_quartz", 3, 4)
    for u in between(9, 18):
        r.line(u, 4, u, 6, stone(u), 5, 7)
    for i, (low, high) in enumerate(((7, 9), (8, 10), (9, 10), (9, 10), (9, 9)), 17):
        r.line(i, 5, i, 5, "smooth_quartz", low, high)
    r.item(18, 5, "smooth_quartz", 11)
    r.items([(19, 4), (19, 6)], "black_concrete", 10)
    r.line(16, 5, 16, 5, "gold_block", 8, 9)
    r.line(17, 5, 17, 5, "gold_block", 10, 10)
    r.line(8, 5, 8, 5, "stone", 3, 6)
    # The scaffold stands where the masons still work.
    for v in (2, 8):
        r.line(9, v, 9, v, "spruce_fence", 1, 4)
    r.line(9, 2, 11, 2, "spruce_planks", 5, 5)
    r.line(11, 2, 11, 2, "spruce_fence", 1, 4)
    r.item(10, 2, "lantern", 6)
    r.line(9, 8, 11, 8, "spruce_planks", 5, 5)
    r.line(11, 8, 11, 8, "spruce_fence", 1, 4)
    r.line(3, 5, 8, 5, "iron_bars", 11, 11)
    r.line(3, 5, 3, 5, "iron_bars", 9, 10)
    r.line(3, 4, 3, 6, "red_wool", 8, 8)
    r.item(8, 5, "iron_bars", 10)
    r.line(8, 3, 8, 7, "iron_bars", 9, 9)
    r.line(8, 2, 8, 3, "yellow_wool", 8, 8)
    r.line(8, 7, 8, 8, "blue_wool", 8, 8)
    r.line(5, 5, 5, 6, "black_wool", 10, 10)
    r.line(23, 1, 25, 3, "calcite", 1, 3)
    r.line(24, 2, 24, 2, "calcite", 4, 5)
    r.line(24, 6, 25, 8, "calcite")
    r.item(24, 7, "calcite", 2)
    busts = ((1, "smooth_quartz"), (3, "polished_deepslate"), (7, "smooth_sandstone"), (9, "oxidized_copper"))
    for v, bust in busts:
        r.item(0, v, "quartz_pillar")
        r.item(0, v, bust, 2)
        r.item(0, v, facing("carved_pumpkin", "east") if v == 7 else bust, 3)
    r.mark("sculpture", 14, 10)


def darkroom(r):
    # Bright lamps on one side, red light and wet pictures on the other.
    r.floor(0, 0, 5, 5, "light_blue_concrete")
    r.line(0, 0, 5, 0, "light_blue_wool", 1, 5)
    r.item(3, 2, "birch_slab")
    for u, v in ((0, 4), (5, 3)):
        r.line(u, v, u, v, "dark_oak_fence", 1, 2)
        r.item(u, v, LIGHT, 3)
        r.item(u, v, "white_wool", 4)
    r.line(3, 7, 3, 7, "dark_oak_fence", 1, 2)
    r.item(3, 7, "black_concrete", 3)
    r.item(3, 6, "glass", 3)
    r.line(6, 0, 6, 8, "black_wool", 1, 5)
    r.line(7, 0, 12, 0, "black_wool", 1, 5)
    r.line(12, 1, 12, 10, "black_wool", 1, 5)
    r.line(9, 8, 11, 8, "black_wool", 1, 5)
    r.line(7, 8, 8, 8, "black_wool", 4, 5)
    r.floor(7, 1, 11, 8, "polished_blackstone")
    r.items([(8, 1), (10, 1)], LIGHT, 4)
    r.items([(8, 2), (10, 2), (7, 1), (9, 1), (11, 1)], "red_stained_glass", 4)
    r.items([(8, 1), (10, 1)], "red_stained_glass", 3)
    r.line(7, 1, 11, 1, "smooth_stone")
    for u, tray in ((7, "red_carpet"), (8, "light_blue_carpet"), (10, "yellow_carpet")):
        r.item(u, 1, tray, 2)
    r.picture(12, 1, 3, ("wawkwaw", "kwawkwk"), "v")
    r.line(11, 4, 11, 6, "smooth_stone")
    r.line(11, 5, 11, 5, "iron_block", 2, 3)
    for v in (9, 11):
        r.line(0, v, 0, v, facing("barrel", "east"))
    for v, row in ((8, "sgs"), (10, "ryr")):
        r.picture(0, v - 1, 3, (row,), "v")
    r.mark("darkroom", 3, 10)


def animation(r):
    # A ball bounces from frame to frame. The great drum in the middle makes its pictures move.
    r.floor(0, 0, 12, 11, "birch_planks")
    for v in between(0, 10):
        for h in between(1, 5):
            # Holes run along both edges of the film and a dark bar parts the frames.
            edge = "white_wool" if v % 2 else "black_wool"
            r.item(12, v, edge if h in (1, 5) else "black_wool" if v % 2 else "light_blue_wool", h)
    for v, h in ((0, 4), (2, 3), (4, 2), (6, 3), (8, 4), (10, 3)):
        r.item(12, v, "red_wool", h)
    r.line(5, 3, 7, 7, "dark_oak_planks")
    r.line(4, 4, 8, 6, "dark_oak_planks")
    ring = ((5, 3), (6, 3), (7, 3), (8, 4), (8, 5), (8, 6), (7, 7), (6, 7), (5, 7), (4, 6), (4, 5), (4, 4))
    for n, (u, v) in enumerate(ring):
        r.item(u, v, "black_wool" if n % 2 else "glass", 2)
        r.item(u, v, "black_wool", 3)
    r.item(6, 5, LIGHT)
    r.item(6, 5, "gold_block", 2)
    r.item(6, 5, "orange_wool", 3)
    for v in (2, 5, 8):
        r.item(1, v, LIGHT)
        r.item(1, v, "white_carpet", 2)
        r.item(1, v - 1, "birch_planks")
        r.item(1, v - 1, ("lantern", "lime_carpet", "pink_carpet")[v // 3], 2)
        r.seat(2, v, "east")
    # The hero of the film, a cat.
    r.line(9, 0, 10, 1, "orange_wool", 1, 3)
    r.items([(9, 1), (10, 1)], "yellow_wool", 3)
    r.items([(9, 0), (10, 0)], "orange_wool", 4)
    r.items([(9, 1), (10, 1)], "white_wool")
    r.item(8, 0, "orange_wool")
    r.line(7, 0, 7, 0, "orange_wool", 1, 2)
    r.mark("animation", 6, 10)


def monsters(r):
    # A monster walks through a town of cardboard. The camera follows it on rails.
    r.floor(5, 0, 26, 9, "polished_andesite")
    r.line(26, 0, 26, 9, "lime_concrete", 1, 5)
    r.line(19, 0, 25, 0, "lime_concrete", 1, 5)
    town = (
        (6, 1, 2, 3, "bricks"),
        (6, 4, 2, 1, "white_concrete"),
        (6, 7, 2, 2, "cyan_terracotta"),
        (9, 1, 1, 4, "light_blue_concrete"),
        (9, 4, 2, 2, "smooth_sandstone"),
        (9, 7, 1, 3, "orange_terracotta"),
        (12, 1, 2, 2, "white_concrete"),
        (12, 7, 2, 1, "bricks"),
        (22, 2, 2, 3, "smooth_stone"),
        (23, 6, 1, 2, "pink_terracotta"),
    )
    for u, v, wide, high, wall in town:
        r.line(u, v, u + wide - 1, v + 1, wall, 1, high)
        r.line(u, v + 1, u + wide - 1, v + 1, "yellow_stained_glass", high, high)
        if high > 2:
            r.item(u, v, "iron_bars", high + 1)
    r.item(12, 4, "stone")
    r.items([(13, 4), (12, 5)], "stone_brick_slab")
    for v in (3, 6):
        r.line(17, v, 18, v, "green_concrete", 1, 2)
        r.item(16, v, "green_concrete")
    r.line(17, 3, 19, 6, "green_concrete", 2, 3)
    r.line(16, 4, 16, 5, "lime_concrete", 2, 3)
    r.line(16, 4, 18, 5, "green_concrete", 4, 4)
    r.line(15, 4, 17, 5, "green_concrete", 5, 5)
    r.item(15, 4, "orange_wool", 4)
    r.items([(15, 3), (15, 6)], "green_concrete", 3)
    r.items([(16, 3), (16, 6)], "green_concrete", 3)
    r.line(16, 6, 16, 6, "yellow_wool", 5, 5)
    r.line(20, 4, 20, 5, "green_concrete", 1, 2)
    r.line(21, 5, 21, 5, "green_concrete")
    r.items([(19, 4), (19, 5)], "purple_wool", 4)
    r.item(20, 4, "purple_wool", 3)
    r.line(5, 10, 21, 10, "iron_block", 0, 0)
    r.line(13, 10, 14, 10, "polished_deepslate")
    r.item(14, 10, "black_concrete", 2)
    r.item(13, 10, facing("dark_oak_stairs", "west"), 2)
    r.line(1, 2, 1, 4, "dark_oak_planks")
    r.items([(1, 2), (1, 4)], "lantern", 2)
    r.item(1, 3, "black_concrete", 2)
    r.seat(2, 3, "east", "dark_oak_stairs")
    for v in (0, 9):
        r.line(3, v, 3, v, "dark_oak_fence", 1, 3)
        r.item(3, v, LIGHT, 4)
    r.line(0, 7, 0, 10, facing("barrel", "east"))
    r.items([(0, 7), (0, 9)], "green_wool", 2)
    r.mark("monsters", 13, 12)


STUDIOS = {
    f.__name__: f
    for f in (
        orchestra,
        pottery,
        glassworks,
        weaving,
        studio,
        atelier,
        sculpture,
        darkroom,
        animation,
        monsters,
    )
}
