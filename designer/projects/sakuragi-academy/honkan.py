"""Taisho brick hall with a clock belvedere and twin staircases."""

from components.blocks import LIGHT, PITCH, stairs
from components.roofs import hips

from .model import CFG, ROOF, TRIM, WOOD, P, Part
from .rooms import furnish

PROGRAM = [
    ["admissions", "infirmary", "lockers", "administration", "office", "lockers", "counselling", "lounge"],
    ["faculty", "languages", "conference", "reading", "faculty", "faculty", "rest", "archive"],
    ["council", "debate", "alumni", "principal", "conference", "archive", "office", "faculty"],
    ["literature", "archive", "reading", "languages", "music", "atelier", "tea", "chess"],
    ["broadcast", "photo", "alumni", "conference", "reading", "debate", "theatre", "music"],
]


def clock(a, x, z, base):
    # Four luminous dials with contrasting hands.
    for dx, dz in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        for i in range(-6, 7):
            for j in range(-6, 7):
                d = i * i + j * j
                if d > 38:
                    continue
                b = "gold_block" if d >= 30 else "calcite"
                if 19 <= d < 30 and (not i or not j or {abs(i), abs(j)} == {2, 4}):
                    b = "black_concrete"
                if (i, j) in ((-3, 2), (-2, 1), (-1, 1), (1, 1), (2, 2), (3, 2), (4, 3)):
                    b = "black_concrete"
                if d == 0:
                    b = "gold_block"
                if d in (9, 13) and b == "calcite":
                    b = LIGHT
                a.put(x + 11 * dx + i * dz, base + j, z + 11 * dz + i * dx, b)


def belfry(a, x, z, base, flights):
    # Last public landing is below the sealed clock machinery.
    top = base + flights * PITCH
    cap = top + 13
    for y in range(base, top + 1, PITCH):
        a.ring(x - 10, z - 10, x + 10, z + 10, P["main"], y + 1, 5)
        for d in (-1, 1):
            for t in (-6, 0, 6):
                a.box(x + t - 1, y + 1, z + d * 10, x + t + 1, y + 4, z + d * 10, "glass")
                a.box(x + d * 10, y + 1, z + t - 1, x + d * 10, y + 4, z + t + 1, "glass")
        a.tile(x - 10, z - 10, x + 10, z + 10, WOOD, y + 6)
        a.lights(x - 8, z - 8, x + 8, z + 8, y + 6)
        a.ring(x - 10, z - 10, x + 10, z + 10, TRIM, y + 6)
        if y < top:
            a.flight(x - 1, y, z + 3, material="dark_oak")
            for u in (x - 2, x + 2):
                a.tile(u, z - 2, u, z + 3, "dark_oak_fence", y + 7)
        for k in (z - 7, z + 7):
            for u in (x - 8, x + 4):
                a.tile(u, k, u + 4, k, stairs("dark_oak", "south" if k > z else "north"), y + 1)
        a.marker("observatory" if y == top else "tower gallery", x, y, z + 6)
    a.ring(x - 10, z - 10, x + 10, z + 10, P["main"], top + 7, 6)
    for i in (-10, 10):
        for j in (-10, 10):
            a.box(x + i, base + 1, z + j, x + i, cap, z + j, TRIM)
            a.box(x + i, cap, z + j, x + i, cap + 3, z + j, "gold_block")
    clock(a, x, z, top + 6)
    a.tile(x - 11, z - 11, x + 11, z + 11, TRIM, cap)
    hips(a, x - 11, z - 11, x + 11, z + 11, cap + 1, 3, ROOF)
    a.put(x, cap + 3, z, "gold_block")
    a.cover(x - 10, z - 10, x + 10, z + 10, cap)


def main_hall():
    a = Part("honkan-and-clock")
    spec = CFG["main"]
    x, z, levels = spec["x"], spec["z"], spec["floors"]
    left, right, top = x - 75, x + 75, levels * PITCH
    brick = P["main"]
    for y in range(0, top + 1, PITCH):
        a.tile(left, z, right, z + 40, WOOD, y)
        a.tile(left, z + 17, right, z + 23, "polished_diorite", y)
        a.tile(x - 14, z + 1, x + 14, z + 39, "polished_diorite", y)
        for i in (-13, 13):
            a.tile(x + i, z + 1, x + i, z + 39, "polished_blackstone", y)
        for v in (17, 23):
            a.tile(left, z + v, right, z + v, "polished_blackstone", y)
        for u in range(-5, 6):
            for v in range(-5, 6):
                radius = abs(u) + abs(v)
                if radius <= 5:
                    a.put(
                        x + u, y, z + 20 + v, {0: "gold_block", 3: "pink_terracotta", 5: brick}.get(radius, TRIM)
                    )
        if y:
            a.lights(left + 3, z + 3, right - 3, z + 37, y, 5)
        a.ring(left - 1, z - 1, right + 1, z + 41, TRIM, y)
        a.ring(left, z, right, z + 40, "stone_bricks" if not y else TRIM, y)
    for n in range(levels):
        y = PITCH * n
        a.ring(left, z, right, z + 40, brick, y + 1, 5)
        for u in (left, right):
            for k in range(z + 5, z + 40, 6):
                a.box(u, y + 2, k - 1, u, y + 4, k + 1, "glass")
        for side in (-1, 1):
            edge = x - 75 if side < 0 else x + 15
            for v in (z + 16, z + 24):
                a.box(edge, y + 1, v, edge + 60, y + 5, v, "birch_planks")
            for u in range(edge, edge + 61, 15):
                for k in (z, z + 24):
                    if left < u < right:
                        a.box(u, y + 1, k, u, y + 5, k + 16, brick)
                for k in (z - 1, z + 41):
                    a.box(u, y + 1, k, u, y + 5, k, TRIM)
            for j in range(4):
                u = edge + j * 15
                for rev in (False, True):
                    k = z + 40 if rev else z
                    for i in (3, 7, 11):
                        a.box(u + i - 1, y + 2, k, u + i + 1, y + 4, k, "glass")
                        a.put(u + i, y + 5, k, TRIM)
                        a.tile(u + i - 1, k, u + i + 1, k, TRIM, y + 1)
                    wall = z + 24 if rev else z + 16
                    a.box(u + 5, y + 3, wall, u + 10, y + 4, wall, "glass")
                    for dx in (3, 11):
                        a.door(u + dx, y, wall, "south" if rev else "north")
                    idx = j + (4 if side == 1 else 0)
                    kind = PROGRAM[n % len(PROGRAM)][(idx + (3 if rev else 0)) % 8]
                    furnish(a, u + 1, y, z + (39 if rev else 1), kind, "red", rev)
            # Open at both ends. Keep the east-west route in front of the stairs.
            u = x + side * 8
            a.flight(u - 1, y, z + 20, material="quartz")
            for i in (u - 2, u + 2):
                a.tile(i, z + 15, i, z + 20, "dark_oak_fence", y + 7)
            for k in (z + 6, z + 33):
                a.tile(u - 2, k, u + 2, k, stairs("dark_oak", "north" if k < z + 20 else "south"), y + 1)
        for k in (z, z + 40):
            for u in range(x - 12, x + 13, 4):
                a.box(u - 1, y + 1, k, u + 1, y + 4, k, "light_blue_stained_glass")
                a.put(u, y + 5, k, TRIM)
            for i in (-14, -6, 6, 14):
                v = k - 1 if k == z else k + 1
                a.box(x + i, y + 1, v, x + i, y + 5, v, TRIM)
        a.marker("honkan hall", x, y, z + 24)
    for side in (-1, 1):
        k = z + 20 + 20 * side
        for dx in (-4, -3, -1, 0, 2, 3):
            a.door(x + dx, 0, k, "north" if side == 1 else "south", True)
        v = k + 5 * side
        for i in (-12, -6, 6, 12):
            a.box(x + i, 0, v, x + i, 10, v, "quartz_pillar")
            a.tile(x + i - 1, v - 1, x + i + 1, v + 1, "stone_bricks")
            a.tile(x + i - 1, v - 1, x + i + 1, v + 1, TRIM, 11)
        a.tile(x - 14, min(k, v) - 1, x + 14, max(k, v) + 1, TRIM, 12)
        for j in range(6):
            w = 13 - 2 * j
            a.tile(x - w, min(k, v), x + w, max(k, v), brick, 13 + j)
            for edge in (-w, w):
                a.tile(x + edge, min(k, v), x + edge, max(k, v), ROOF, 13 + j)
        a.put(x, 15, v, "gold_block")
    # Low hipped wings and two raised end pavilions.
    for u in (left - 1, x + 13):
        hips(a, u, z - 1, u + 63, z + 41, top + 1, 5, ROOF)
    for u in (left + 9, right - 9):
        hips(a, u - 9, z + 5, u + 9, z + 35, top + 6, 4, ROOF)
    a.ring(x - 12, z - 1, x + 12, z + 41, "stone_brick_wall", top + 1)
    a.clear(x - 12, top + 1, z + 11, x + 12, top + 1, z + 31)
    belfry(a, x, z + 20, top, spec["tower_flights"])
    a.cover(left, z, right, z + 40, top, top + 6)
    return a
