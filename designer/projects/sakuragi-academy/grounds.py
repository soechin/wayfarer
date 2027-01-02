"""Campus axis, seasonal gardens and paths connecting the freestanding buildings."""

from math import cos, hypot, pi, sin

from components.blocks import LIGHT, between, facing, stairs
from components.roofs import hips

from .labels import labels
from .model import CFG, ROOF, TRIM, P, Part
from .signs import entrance, plate


def boughs(a, x, z, n, leaves=None):
    """The trunk and crown of a tree. Alternating asymmetrical boughs break up long rows."""
    bloom = leaves or P["sakura"]
    wood = "cherry_log" if not leaves else "oak_log"
    h = 5 + n % 3
    a.box(x, 0, z, x, h + 1, z, wood)
    for i, k, j in ((0, 0, h + 2), (-2, 0, h), (2, 1, h + 1), (0, -2, h + 1), (0, 2, h)):
        if n % 2:
            i, k = -i, -k
        for u in range(-2, 3):
            for v in range(-2, 3):
                for dy in range(-1, 2):
                    if u * u + v * v + dy * dy * 2 <= 6 and (x + i + u, j + dy, z + k + v) not in a.blocks:
                        a.put(x + i + u, j + dy, z + k + v, bloom)
    for s in (-1, 1):
        a.box(x + s, h - 1, z, x + s, h, z, wood)
        a.put(x + 2 * s, h, z, wood)
        a.put(x, h - 1, z + s, wood)


def tree(a, x, z, n, leaves=None):
    boughs(a, x, z, n, leaves)
    a.ring(x - 2, z - 2, x + 2, z + 2, "polished_andesite")
    for i in (-1, 1):
        for k in (-1, 1):
            a.put(x + i, 0, z + k, "flowering_azalea_leaves")


def lamp(a, x, z):
    a.put(x, 0, z, "stone_bricks")
    a.box(x, 1, z, x, 3, z, "dark_oak_fence")
    a.put(x, 4, z, LIGHT)
    a.put(x, 5, z, "dark_prismarine_slab")


def gate():
    a = Part("front-gate")
    a.tile(228, 489, 272, 500, "polished_andesite")
    a.tile(242, 489, 258, 500, "smooth_stone")
    for s in (-1, 1):
        for d in (9, 20):
            u = 250 + s * d
            a.box(u - 1, 0, 492, u + 1, 10, 496, P["main"])
            for y in (1, 7, 10):
                a.tile(u - 2, 491, u + 2, 497, TRIM, y)
            a.put(u, 8, 496, LIGHT)
        u = 250 + s * 15
        a.box(u - 3, 0, 492, u + 3, 3, 496, "stone_bricks")
        a.box(u - 3, 4, 494, u + 3, 7, 494, "iron_bars")
        hips(a, u - 7, 490, u + 7, 498, 11, 3, ROOF)
        for k in (490, 498):
            a.box(250 + s * 9, 6, k, 250 + s * 9, 10, k, "dark_oak_planks")
            a.put(250 + s * 9, 6, k, LIGHT)
    a.box(241, 9, 492, 259, 11, 496, "dark_oak_planks")
    a.tile(239, 491, 261, 497, ROOF, 12)
    for j in range(5):
        u = 10 - 2 * j
        a.tile(250 - u, 491, 250 + u, 497, P["main"], 13 + j)
        for i in (250 - u, 250 + u):
            a.tile(i, 491, i, 497, ROOF, 13 + j)
    for i, k in ((0, 0), (0, 1), (0, -1), (-1, 0), (1, 0)):
        a.put(250 + i, 14 + k, 497, "gold_block" if not i and not k else "pink_concrete")
    a.marker("south gate", 250, 0, 500)
    # The name stands upright on the pillars, one character below the other.
    for u in (241, 259):
        a.sign(u, 4, 497, "south", *labels["sign.school"])
    return a


def avenue():
    a = Part("sakura-avenue")
    s = CFG["avenue"]
    a.tile(241, 341, 259, 488, P["path"])
    for d in (-1, 1):
        for j in (7, 9):
            a.tile(250 + d * j, 341, 250 + d * j, 488, "polished_andesite" if j == 9 else TRIM)
        for n, k in enumerate(range(s["first"], s["last"] + 1, s["spacing"])):
            tree(a, 250 + d * s["offset"], k, n + d)
            lamp(a, 250 + d * 8, k + 5)
            a.tile(250 + d * 11, k + 4, 250 + d * 11, k + 8, stairs("spruce", "west" if d < 0 else "east"), 1)
            a.tile(250 + d * 11, k + 4, 250 + d * 11, k + 8, "stone_bricks")
            for i in (17, 28, 39):
                if i != 17 and n % 2 == 0:
                    tree(a, 250 + d * i, k, n, "oak_leaves" if i == 39 else None)
    return a


def medallion(a, x, z, r):
    # Five-petal school crest with a brass centre in the pavement.
    for i in range(-r, r + 1):
        for k in range(-r, r + 1):
            radius = hypot(i, k)
            if radius > r:
                continue
            b = "polished_diorite"
            if any(
                (i - sin(t * 2 * pi / 5) * r * 0.47) ** 2 + (k + cos(t * 2 * pi / 5) * r * 0.47) ** 2
                <= (0.27 * r) ** 2
                for t in range(5)
            ):
                b = "pink_terracotta"
            if radius < 0.22 * r:
                b = "gold_block" if radius < 0.11 * r else TRIM
            if r - 1 < radius or r - 4 < radius < r - 3:
                b = "polished_blackstone"
            a.put(x + i, 0, z + k, b)


def forecourt():
    a = Part("fountain-plaza")
    medallion(a, 250, 321, 19)
    for i in range(-7, 8):
        for k in range(-7, 8):
            d = hypot(i, k)
            if d <= 7:
                a.put(250 + i, 0, 321 + k, "prismarine_bricks")
                if d >= 5.9:
                    a.put(250 + i, 1, 321 + k, TRIM)
                if d < 2:
                    a.box(250 + i, 1, 321 + k, 250 + i, 4, 321 + k, "quartz_pillar")
                if d < 3:
                    a.put(250 + i, 4, 321 + k, TRIM)
    a.put(250, 4, 321, LIGHT)
    a.extras.append(("Place a single fountain water source over the lantern", "250,5,321"))
    for d in (-1, 1):
        for t in (-1, 1):
            tree(a, 250 + 24 * d, 321 + t * 11, d + t)
            lamp(a, 250 + 14 * d, 321 + t * 14)
    return a


def quadrangle():
    a = Part("blossom-quadrangle")
    medallion(a, 250, 192, 26)
    for u in (211, 289):
        for k in (153, 165, 177, 207, 219, 231):
            tree(a, u, k, k)
        for k in (187, 197):
            lamp(a, u, k)
    for u in (228, 272):
        for k in (155, 229):
            a.tile(u - 8, k - 6, u + 8, k + 6, "polished_diorite")
            for i in (u - 7, u, u + 7):
                for j in (k - 5, k + 5):
                    a.box(i, 1, j, i, 5, j, "dark_oak_planks")
                    a.put(i, 6, j, LIGHT)
            for j in (k - 5, k + 5):
                a.tile(u - 8, j, u + 8, j, "dark_oak_planks", 7)
                a.tile(
                    u - 6,
                    j - 1 if j > k else j + 1,
                    u + 6,
                    j - 1 if j > k else j + 1,
                    stairs("spruce", "south" if j > k else "north"),
                    1,
                )
            for i in range(u - 8, u + 9, 2):
                a.tile(i, k - 6, i, k + 6, "spruce_planks", 8)
                a.put(i, 9, k, "flowering_azalea_leaves")
            a.marker("pergola", u, 0, k)
    a.marker("blossom crest", 250, 0, 192)
    return a


def gardens():
    a = Part("gardens")
    for x, z, w, d in ((215, 35, 14, 22), (285, 35, 14, 22), (155, 167, 27, 18), (345, 167, 27, 18)):
        for i in range(-w, w + 1):
            for k in range(-d, d + 1):
                if i * i / (w * w) + k * k / (d * d) < 1:
                    b = "smooth_sandstone" if int(hypot(i * 1.2, k)) % 4 else "birch_planks"
                    a.put(x + i, 0, z + k, b)
        for s in (-1, 1):
            u = x + s * (w // 2)
            a.box(u - 2, 1, z - 1, u + 2, 1, z + 1, "moss_block")
            a.box(u, 2, z, u + 1, 3, z, "andesite")
            a.put(u, 4, z, "stone")
            for k in (-10, 10):
                tree(a, u, z + k, u + k, "flowering_azalea_leaves" if k < 0 else None)
        for k in (-6, 6):
            lamp(a, x, z + k)
    for u in (27, 99, 401, 473):
        for k in (152, 201, 250, 290):
            tree(a, u, k, k)
    for u in (8, 492):
        for j, k in enumerate(range(15, 488, 15)):
            tree(a, u, k, j, "oak_leaves" if j % 2 else None)
    return a


def cycle_sheds():
    a = Part("bicycle-sheds")
    for c in (75, 425):
        for x in (c - 20, c + 20):
            a.tile(x - 14, 261, x + 14, 281, "stone_bricks")
            for k in (262, 280):
                for u in range(x - 14, x + 15, 7):
                    a.box(u, 1, k, u, 5, k, "polished_andesite")
            a.tile(x - 15, 260, x + 15, 282, "cyan_stained_glass", 6)
            for u in range(x - 14, x + 15, 7):
                a.tile(u, 260, u, 282, "polished_andesite", 6)
                a.put(u, 6, 271, LIGHT)
            for k in (265, 274):
                for u in range(x - 12, x + 13, 2):
                    a.tile(u, k, u, k + 3, "iron_bars", 1)
            a.marker("cycle rack", x, 0, 271)
            a.cover(x - 14, 261, x + 14, 281, 6)
        for i, shade in ((-2, "red"), (2, "blue")):
            a.box(c + i - 1, 0, 262, c + i + 1, 3, 262, shade + "_concrete")
            a.put(c + i, 2, 262, LIGHT)
            a.put(c + i, 1, 262, facing("barrel", "south"))
            plate(a, c + i, 3, 263, "south", "sign.cycles", "sign.junior" if c < 250 else "sign.senior")
    return a


def boundary():
    a = Part("perimeter")
    edge = CFG["size"] - 1
    west, east = 228, 272
    spacing = 10
    a.ring(0, 0, edge, edge, "stone_bricks")
    a.ring(0, 0, edge, edge, "iron_bars", 1, 2)
    for j in range(0, edge + 1, spacing):
        for u, v in ((0, j), (edge, j), (j, 0), (j, edge)):
            a.box(u, 0, v, u, 3, v, P["main"])
            a.put(u, 4, v, LIGHT if j % 40 == 0 else "stone_brick_slab")
    a.clear(west, 0, edge, east, 5, edge)

    # Design choice. Seven bays keep the existing 28 sections at the cost
    # of smaller batches. Each bay has nine three-block columns and a post.
    bays = 7
    a.batch = bays * ((spacing - 1) * 3 + 5)
    # Walk clockwise from the gate. Each side owns its first corner.
    for x in range(west - 1, 0, -1):
        a.runs[x, edge] = len(a.runs)
    for z in range(edge, 0, -1):
        a.runs[0, z] = len(a.runs)
    for x in range(edge):
        a.runs[x, 0] = len(a.runs)
    for z in range(edge):
        a.runs[edge, z] = len(a.runs)
    for x in range(edge, east, -1):
        a.runs[x, edge] = len(a.runs)
    return a


def paths(occupied, entries):
    a = Part("walkways")

    def pave(i, k, stone):
        if (i, 0, k) not in occupied:
            a.put(i, 0, k, stone)

    for v in (12, 52, 101, 144, 194, 247, 299, 365, 484):
        for i in between(14, 486):
            for j in range(-2, 3):
                pave(i, v + j, P["path"] if abs(j) < 2 else "polished_andesite")
    for u in (14, 112, 194, 306, 388, 486, 250):
        for k in between(12, 484):
            for j in range(-2, 3):
                pave(u + j, k, P["path"] if abs(j) < 2 else "polished_andesite")
    for i, k, s in entries:
        for j in range(1, 27):
            if (i, 0, k + s * j) in occupied or (i, 0, k + s * j) in a.blocks:
                break
            for dx in range(-2, 3):
                pave(i + dx, k + s * j, P["path"])
    return a


def gatehouse():
    a = Part("gatehouse")
    a.tile(275, 484, 289, 496, "polished_diorite")
    a.ring(275, 484, 289, 496, P["main"], 1, 5)
    for v in (484, 496):
        for u in (277, 284):
            a.box(u, 2, v, u + 3, 4, v, "glass")
    for u in (275, 289):
        a.box(u, 2, 486, u, 4, 494, "glass")
    a.door(282, 0, 496, "north", True)
    a.door(282, 0, 484, "south", True)
    entrance(a, 283, 497, "south")
    entrance(a, 283, 483, "north")
    a.tile(274, 483, 290, 497, TRIM, 6)
    a.lights(277, 486, 287, 494, 6, 4)
    a.cover(275, 484, 289, 496, 6)
    hips(a, 273, 482, 291, 498, 7, 4, ROOF)
    a.tile(277, 487, 277, 493, "dark_oak_planks", 1)
    for k in (488, 491):
        a.put(278, 1, k, stairs("spruce", "east"))
        a.put(277, 2, k, "black_concrete")
    a.put(277, 2, 493, "lantern")
    a.box(288, 1, 485, 288, 3, 487, facing("barrel", "west"))
    a.tile(288, 489, 288, 494, stairs("dark_oak", "east"), 1)
    a.tile(286, 490, 286, 493, "cherry_slab", 1)
    a.marker("guard desk", 280, 0, 490)
    return a
