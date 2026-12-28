"""Taisho brick hall with a clock belvedere and twin staircases."""

from components.blocks import LIGHT, PITCH, stairs
from components.roofs import hips

from .lobby import CENTRES, DIAMONDS, LANDINGS, corridor
from .model import CFG, ROOF, TRIM, WOOD, P, Part
from .rooms import furnish
from .signs import entrance, room, storey

# Rooms of each floor in the north-west, the south-west, the north-east and the south-east, with their
# width in bays. An empty side is the balcony of the hall below.
PLANS = [
    (
        [("admissions", 2), ("infirmary", 2)],
        [("fossils", 4)],
        [("history", 3), ("lost", 1)],
        [("parlour", 2), ("counselling", 1), ("daycare", 1)],
    ),
    (
        [("faculty", 4)],
        [],
        [("conference", 2), ("principal", 2)],
        [("vault", 1), ("printing", 1), ("rest", 2)],
    ),
    (
        [("languages", 3), ("radio", 1)],
        [("railway", 4)],
        [("flight", 4)],
        [("etiquette", 2), ("puppets", 2)],
    ),
    (
        [("kites", 1), ("paintings", 3)],
        [("oldtown", 4)],
        [],
        [("ballroom", 4)],
    ),
    (
        [("planetarium", 2), ("clockwork", 1), ("pigeons", 1)],
        [("festival", 2), ("capsule", 1), ("hideout", 1)],
        [("musicbox", 1), ("organ", 3)],
        [],
    ),
]
BAY = 15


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
    for n, furnishing in zip(range(flights + 1), LANDINGS, strict=True):
        furnishing(a, x, z, base + n * PITCH)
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


def wing_side(a, u, y, z, rooms, reverse, n, below):
    """The rooms on one side of a corridor, with their windows and the wall between them and the corridor.

    Without rooms the doors lead to the balcony of the hall below.
    """
    front, wall, start, near = (z + 40, z + 24, z + 39, z + 23) if reverse else (z, z + 16, z + 1, z + 17)
    side = "north" if reverse else "south"
    k, K = sorted((front, wall))
    a.box(u, y + 1, wall, u + 4 * BAY, y + 5, wall, "birch_planks")
    a.box(u + 4 * BAY, y + 1, k, u + 4 * BAY, y + 5, K, P["main"])
    outside = front + (1 if reverse else -1)
    for j in range(5):
        a.box(u + j * BAY, y + 1, outside, u + j * BAY, y + 5, outside, TRIM)
    for j in range(4):
        edge = u + j * BAY
        for i in (3, 7, 11):
            a.box(edge + i - 1, y + 2, front, edge + i + 1, y + 4, front, "glass")
            a.put(edge + i, y + 5, front, TRIM)
            a.tile(edge + i - 1, front, edge + i + 1, front, TRIM, y + 1)
        a.box(edge + 5, y + 3, wall, edge + 10, y + 4, wall, "glass")
        corridor(a, edge + 6, near, y, n + j + 2 * reverse, side)
    for kind, bays in rooms or below:
        width = bays * BAY
        middle = (width // 2 + 1, width // 2 + 2) if bays > 2 else ()
        for dx in (3, *middle, width - 4):
            a.door(u + dx, y, wall, "south" if reverse else "north")
        a.box(u, y + 1, k, u, y + 5, K, P["main"])
        for dx in (4, width - 5)[:bays]:
            room(a, u + dx, y + 3, near, side, kind, not rooms)
        if rooms:
            furnish(a, u + 1, y, start, kind, "red", reverse)
        u += width


def outdoor_lamps(a, left, z, right, top):
    """Lamps in the ledges, the roofs and the closed clockwork, so that no monster comes by night."""
    for (u, y, k), block in list(a.blocks.items()):
        if block not in (ROOF, TRIM) or (u, y + 1, k) in a.blocks or (u, y + 2, k) in a.blocks:
            continue
        across, along = u % 8 == 2, k % 8 == 4
        ledge = u in (left - 1, right + 1) and along or k in (z - 1, z + 41) and across
        if 0 < y <= top and ledge or y > top and across and along:
            a.put(u, y, k, LIGHT)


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
                    colors = {0: "gold_block", 3: DIAMONDS[y // PITCH % len(DIAMONDS)], 5: brick}
                    a.put(x + u, y, z + 20 + v, colors.get(radius, TRIM))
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
        for i, rooms in enumerate(PLANS[n]):
            wing_side(a, left if i < 2 else x + 15, y, z, rooms, bool(i % 2), n, PLANS[n - 1][i])
        for end in (-1, 1):
            # Open at both ends. Keep the east-west route in front of the stairs.
            u = x + end * 8
            a.flight(u - 1, y, z + 20, material="quartz")
            for i in (u - 2, u + 2):
                a.tile(i, z + 15, i, z + 20, "dark_oak_fence", y + 7)
            for k in (z + 6, z + 33):
                a.tile(u - 2, k, u + 2, k, stairs("dark_oak", "north" if k < z + 20 else "south"), y + 1)
        CENTRES[n](a, x, z, y)
        for i, side in ((-14, "east"), (14, "west")):
            for k in (z + 15, z + 25):
                storey(a, x + i, y + 3, k, side, n + 1)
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
        for dx in (-6, 6):
            entrance(a, x + dx, k + 2 * side, "south" if side == 1 else "north")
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
        a.put(x, 12, v + side, LIGHT)
    # Low hipped wings and two raised end pavilions.
    for u in (left - 1, x + 13):
        hips(a, u, z - 1, u + 63, z + 41, top + 1, 5, ROOF)
    for u in (left + 9, right - 9):
        hips(a, u - 9, z + 5, u + 9, z + 35, top + 6, 4, ROOF)
    a.ring(x - 12, z - 1, x + 12, z + 41, "stone_brick_wall", top + 1)
    a.clear(x - 12, top + 1, z + 11, x + 12, top + 1, z + 31)
    belfry(a, x, z + 20, top, spec["tower_flights"])
    a.cover(left, z, right, z + 40, top, top + 6)
    outdoor_lamps(a, left, z, right, top)
    return a
