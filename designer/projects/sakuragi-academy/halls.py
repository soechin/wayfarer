"""Civic buildings, athletics halls and the northern cultural precinct."""

from components.blocks import LIGHT, facing, stairs
from components.roofs import hips

from .model import ROOF, TRIM, WOOD, P, Part


def shell(a, x, z, w, d, h, wall, floor, roof):
    l, r, end = x - w, x + w, z + d
    a.tile(l, z, r, end, floor)
    a.ring(l, z, r, end, wall, 1, h - 1)
    for v in (z, end):
        for u in range(l + 3, r - 2, 6):
            a.box(u - 1, 2, v, u + 1, h - 2, v, "glass")
        a.box(x - 4, 1, v, x + 4, h - 1, v, wall)
        for j in (-2, -1, 1, 2):
            a.door(x + j, 0, v, "north" if v == end else "south", True)
        a.box(x - 3, 4, v, x + 3, h - 2, v, "light_blue_stained_glass")
    for u in (l, r):
        for v in range(z + 4, end - 3, 6):
            a.box(u, 3, v - 1, u, h - 2, v + 2, "glass")
        for v in range(z, end + 1, 6):
            a.box(u, 1, v, u, h - 1, v, "stripped_spruce_wood")
    a.tile(l - 1, z - 1, r + 1, end + 1, roof, h)
    a.lights(l + 2, z + 2, r - 2, end - 2, h)
    a.cover(l, z, r, end, h)
    a.marker(a.name, x, 0, end - 2)


def library():
    a = Part("library")
    x, z = 250, 76
    shell(a, x, z, 32, 48, 18, P["main"], WOOD, ROOF)
    for y in (0, 6, 12):
        if y:
            a.tile(218, 76, 282, 124, WOOD, y)
            a.clear(236, y, 89, 264, y, 111)
            a.ring(235, 88, 265, 112, "dark_oak_fence", y + 1)
            a.lights(221, 78, 279, 122, y, 4)
            a.ring(217, 75, 283, 125, TRIM, y)
        for side in (-1, 1):
            for i in (18, 21, 24, 27):
                for v in (80, 93, 106):
                    u = x + side * i
                    a.box(u, y + 1, v, u, y + 3, v + (5 if v == 106 else 8), "bookshelf")
                    a.put(u, y + 4, v + 4, "lantern")
            for k in (82, 118):
                u = x + side * 9
                a.tile(u - 3, k, u + 3, k + 1, "dark_oak_planks", y + 1)
                for j in (-2, 0, 2):
                    a.put(u + j, y + 1, k - 1, stairs("spruce", "north"))
                    a.put(u + j, y + 1, k + 2, stairs("spruce", "south"))
                a.put(u, y + 2, k, LIGHT)
            a.marker("stacks", x + side * 20, y, 91)
        a.marker("reading room", x, y, 116)
    for y in (0, 6):
        for u in (222, 276):
            a.flight(u, y, 119, material="dark_oak")
            for col in (u - 1, u + 3):
                a.tile(col, 114, col, 119, "dark_oak_fence", y + 7)
    for v in (94, 100, 106):
        for u in (242, 258):
            a.tile(u - 4, v, u + 4, v + 1, "spruce_planks", 1)
            for dx in range(-3, 4, 2):
                a.put(u + dx, 1, v - 1, stairs("birch", "north"))
                a.put(u + dx, 1, v + 2, stairs("birch", "south"))
            a.put(u, 2, v, "lantern")
    a.tile(234, 87, 266, 113, "glass", 18)
    for u in range(234, 267, 4):
        a.tile(u, 87, u, 113, TRIM, 18)
    for v in range(87, 114, 4):
        a.tile(234, v, 266, v, TRIM, 18)
        for u in range(234, 267, 4):
            a.put(u, 18, v, LIGHT)
    for r in range(3):
        a.ring(233 + r, 86 + r, 267 - r, 114 - r, TRIM, 19 + r)
        a.ring(234 + r, 87 + r, 266 - r, 113 - r, "glass", 19 + r)
    a.tile(236, 89, 264, 111, "light_blue_stained_glass", 21)
    a.ring(218, 76, 282, 124, "stone_brick_wall", 19)
    return a


def court(a, x, z, w, d, floor):
    # Basketball court with painted key, free throw lines, centre circle and hoops.
    white = "white_concrete"
    a.tile(x - w, z - d, x + w, z + d, floor)
    a.ring(x - w, z - d, x + w, z + d, white)
    a.tile(x, z - d, x, z + d, white)
    for i in range(-4, 5):
        for j in range(-4, 5):
            if 12 <= i * i + j * j <= 18:
                a.put(x + i, 0, z + j, white)
    for s in (-1, 1):
        edge = x + w * s
        u = edge - 7 * s
        a.tile(min(edge, u) + 1, z - 4, max(edge, u) - 1, z + 4, "orange_terracotta")
        a.ring(min(edge, u), z - 4, max(edge, u), z + 4, white)
        a.box(edge + 2 * s, 0, z, edge + 2 * s, 6, z, "polished_andesite")
        a.tile(edge - 2, z, edge + 2, z, "iron_block", 6)
        a.box(edge - 2 * s, 5, z - 2, edge - 2 * s, 8, z + 2, "glass")
        a.put(edge - 2 * s, 5, z, "white_concrete")
        a.put(edge - 3 * s, 5, z, "red_concrete")
        a.put(edge - 3 * s, 4, z, "iron_bars")


def auditorium(gym):
    a = Part("gym" if gym else "auditorium")
    x, w, z = (63, 39, 302) if gym else (350, 35, 304)
    end = z + 54
    wall = P["facade"] if gym else P["main"]
    shell(a, x, z, w, 54, 12, wall, "birch_planks" if gym else WOOD, TRIM)
    # Shallow barrel vault. Transverse ribs and clerestory bands.
    for j in range(6):
        inset = j * 4
        tile = "polished_andesite" if gym else ROOF
        for k in (z - 1 + inset, end - 3 - inset):
            a.tile(x - w - 1, k, x + w + 1, k + 4, tile, 13 + j)
        if j == 5:
            a.tile(x - w - 1, z + inset, x + w + 1, end - inset, tile, 13 + j)
        for u in (x - w, x + w):
            a.tile(u, z + inset, u, end - inset, tile, 13 + j)
        a.ring(x - w - 1, z - 1 + inset, x + w + 1, end + 1 - inset, "stone_bricks", 13 + j)
    for u in range(x - w + 3, x + w, 8):
        for k in (z, end):
            a.box(u, 1, k, u, 11, k, TRIM)
        a.tile(u, z + 1, u, end - 1, WOOD, 11)
        for k in range(z + 4, end, 6):
            a.put(u, 11, k, LIGHT)
    # Restore entrance openings through the rhythmic piers.
    for u, y, k in a.doors:
        a.clear(u, y, k, u, y + 1, k)
    if gym:
        court(a, x, z + 27, 24, 13, "oak_planks")
        for side in (-1, 1):
            for j in range(5):
                k = z + 27 + side * (17 + j)
                for dx in (-27, 4):
                    a.box(x + dx, 1, k, x + dx + 23, j + 1, k, "spruce_planks")
                    a.tile(x + dx, k, x + dx + 23, k, stairs("birch", "north" if side < 0 else "south"), j + 1)
                for u in (x - 29, x - 28, x + 28, x + 29):
                    if j:
                        a.box(u, 1, k, u, j, k, "stone_bricks")
                    a.step(u, j + 1, k, "north" if side < 0 else "south", "stone_brick")
        for side in (-1, 1):
            u = x + side * (w - 1)
            a.box(u, 5, z + 22, u, 9, z + 32, "black_concrete")
            for v in (24, 25, 29, 30):
                a.box(u, 6, z + v, u, 8, z + v, "yellow_concrete")
            a.put(u, 7, z + 27, LIGHT)
    else:
        a.box(x - 26, 1, z + 5, x + 26, 2, z + 15, "dark_oak_planks")
        a.box(x - 24, 3, z + 5, x + 24, 10, z + 5, "red_wool")
        a.box(x - 14, 4, z + 5, x + 14, 9, z + 5, "white_wool")
        for side in (-1, 1):
            for u in (x + side * 25, x + side * 18):
                a.box(u, 3, z + 6, u, 10, z + 10, "red_wool")
            for u in range(x + side * 16 - 2, x + side * 16 + 3):
                a.step(u, 1, z + 17, "north", "dark_oak")
                a.step(u, 2, z + 16, "north", "dark_oak")
                a.put(u, 1, z + 16, WOOD)
        for j in range(13):
            k = z + 21 + 2 * j
            for start in (-29, -13, 3, 19):
                a.tile(x + start, k, x + start + 10, k, stairs("dark_oak", "south"), 1)
                a.tile(x + start, k, x + start + 10, k, "red_terracotta")
        a.marker("stage", x, 2, z + 13)
    return a


def commons(dining):
    center = 156 if dining else 344
    a = Part("refectory" if dining else "exhibition-hall")
    shell(a, center, 200, 28, 36, 9, P["facade"], "polished_diorite", TRIM)
    a.ring(center - 28, 200, center + 28, 236, "light_blue_stained_glass", 10)
    for side in (-1, 1):
        u = center + side * 22
        if dining:
            a.box(u, 1, 206, u, 1, 230, "quartz_block")
            for v in range(207, 231, 4):
                a.put(u, 2, v, "lantern")
                a.put(u + side * 3, 1, v, facing("smoker", "west" if side > 0 else "east"))
                a.put(u + side * 3, 1, v + 1, "crafting_table")
                a.put(u + side * 3, 1, v + 2, "cauldron")
        else:
            for v in range(205, 231, 5):
                a.box(u + side * 5, 2, v, u + side * 5, 6, v + 3, "black_concrete")
                a.box(
                    u + side * 5, 3, v + 1, u + side * 5, 5, v + 2, "orange_wool" if v % 2 else "light_blue_wool"
                )
        for j in (7, 16):
            u = center + side * j
            for k in range(206, 232, 6):
                if dining:
                    a.tile(u - 3, k, u + 3, k + 1, "birch_planks", 1)
                    for dx in (-2, 0, 2):
                        a.put(u + dx, 1, k - 1, stairs("spruce", "north"))
                        a.put(u + dx, 1, k + 2, stairs("spruce", "south"))
                else:
                    a.tile(u - 2, k - 1, u + 2, k + 1, "polished_blackstone", 1)
                    a.box(u - 1, 2, k, u + 1, 2 + (k + j) % 3, k, "oxidized_copper" if k % 4 else "gold_block")
                    a.put(u, 3 + (k + j) % 3, k, "amethyst_block")
                    a.ring(u - 2, k - 1, u + 2, k + 1, "glass", 2, 3)
    for u in range(center - 25, center + 26, 5):
        a.tile(u, 204, u, 232, "glass", 9)
    return a


def japanese(name, x, z, w, d):
    a = Part(name)
    shell(a, x, z, w, d, 7, "birch_planks", "bamboo_planks", "dark_oak_planks")
    for k in (z, z + d):
        for u in range(x - w, x + w + 1, 4):
            if abs(u - x) > 3:
                a.box(u, 1, k, u, 6, k, "dark_oak_planks")
        a.tile(x - w - 1, k, x + w + 1, k, "dark_oak_planks", 6)
    hips(a, x - w - 2, z - 2, x + w + 2, z + d + 2, 8, 5, ROOF)
    for s in (-1, 1):
        for t in (-1, 1):
            i, k = x + s * (w + 2), z + d // 2 + t * (d // 2 + 2)
            a.put(i, 9, k, "polished_blackstone")
            a.put(i, 10, k, "gold_block")
    if name == "kyudo":
        for k in range(z + 4, z + d - 1, 4):
            a.box(x + w - 2, 1, k - 1, x + w - 2, 4, k + 1, "white_wool")
            a.put(x + w - 2, 2, k, "red_wool")
            a.tile(x - w + 4, k, x + w - 4, k, "smooth_sandstone")
            a.put(x - w + 2, 1, k, facing("barrel", "east"))
    elif name == "dojo":
        for i in (-24, -8, 8, 24):
            a.tile(x + i - 6, z + 4, x + i + 6, z + d - 4, "lime_terracotta")
            a.ring(x + i - 6, z + 4, x + i + 6, z + d - 4, "red_terracotta")
            a.ring(x + i - 3, z + 7, x + i + 3, z + d - 7, "smooth_sandstone")
    else:
        for i in (-7, 7):
            a.tile(x + i - 4, z + 3, x + i + 4, z + d - 3, "green_terracotta")
            a.tile(x + i - 3, z + 8, x + i + 3, z + 9, "cherry_slab", 1)
            for u in (-2, 0, 2):
                for k in (z + 6, z + 11):
                    a.put(x + i + u, 1, k, "red_carpet")
            a.put(x + i, 1, z + 1, "bookshelf")
    return a


def greenhouse():
    a = Part("botanical-house")
    shell(a, 350, 62, 29, 30, 7, "glass", "moss_block", "glass")
    hips(a, 320, 61, 380, 93, 8, 5, "glass")
    for u in range(322, 380, 7):
        for j in range(5):
            if 320 + j <= u <= 380 - j:
                a.tile(u, 61 + j, u, 62 + j, TRIM, 8 + j)
                a.tile(u, 92 - j, u, 93 - j, TRIM, 8 + j)
        if 324 <= u <= 376:
            a.tile(u, 65, u, 89, TRIM, 12)
    for u in range(325, 377, 5):
        if abs(350 - u) < 4:
            continue
        for k in (66, 78):
            a.tile(u - 1, k, u + 1, k + 9, "dirt", 1)
            a.ring(u - 1, k, u + 1, k + 9, "spruce_planks", 1)
            for j in (2, 4, 6, 8):
                a.put(u, 2, k + j, "flowering_azalea_leaves" if j % 4 else "azalea_leaves")
    a.tile(347, 63, 353, 91, "polished_andesite")
    return a
