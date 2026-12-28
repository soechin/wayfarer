"""Lane markings are built into the surface so players can run across them."""

from math import hypot

from components.blocks import LIGHT, between, stairs

from .halls import court
from .model import TRIM, Part
from .signs import entrance

LINE = "white_concrete"
TURF = "green_concrete"
CLAY = "red_terracotta"


def fence(a, l, z, r, end, height, gap):
    """Bars around a field. The name hangs on the posts of both ways in."""
    middle = (r + l) // 2
    for k in (z, end):
        for i in between(l, r):
            if abs(i - middle) > gap:
                a.box(i, 1, k, i, height, k, "iron_bars")
        for i in (middle - gap - 1, middle + gap + 1):
            a.box(i, 1, k, i, height, k, "polished_andesite")
            entrance(a, i, *((k + 1, "south") if k == end else (k - 1, "north")), y=2)
    for i in (l, r):
        for k in between(z, end):
            a.box(i, 1, k, i, height, k, "iron_bars")
        for k in range(z, end + 1, 10):
            a.box(i, 1, k, i, height + 1, k, "polished_andesite")
            a.put(i, height + 2, k, LIGHT)


def stadium():
    a = Part("track-and-field")
    x, z = 102, 426
    for i in range(-77, 78):
        for k in range(-44, 45):
            dist = hypot(max(0, abs(i) - 33), k)
            if dist > 44:
                continue
            b = TURF if dist < 29 else CLAY
            if dist >= 28.5 and (round(dist) - 29) % 3 == 0:
                b = LINE
            if abs(i) <= 33 and 29 <= k <= 44 and i in (29, 32):
                b = LINE
            a.put(x + i, 0, z + k, b)
    a.ring(x - 45, z - 23, x + 45, z + 23, LINE)
    a.tile(x, z - 23, x, z + 23, LINE)
    for i in range(-8, 9):
        for k in range(-8, 9):
            if 50 < i * i + k * k < 68:
                a.put(x + i, 0, z + k, LINE)
    for s in (-1, 1):
        goal = x + s * 45
        a.ring(min(goal, goal - 13 * s), z - 14, max(goal, goal - 13 * s), z + 14, LINE)
        for k in (z - 5, z + 5):
            a.box(goal, 1, k, goal, 5, k, TRIM)
        a.tile(goal, z - 5, goal, z + 5, TRIM, 5)
        a.box(goal + s, 1, z - 5, goal + s, 5, z + 5, "white_stained_glass_pane")
        # Join the grandstand stairs to the edge of the track at the same grade.
        a.tile(x - 2, z + s * 45, x + 2, z + s * 45, "stone_bricks")
        for j in range(5):
            k = z + s * (46 + j)
            for u in (x - 36, x + 4):
                a.box(u, 0, k, u + 32, j, k, "stone_bricks")
                a.tile(u, k, u + 32, k, stairs("quartz", "north" if s < 0 else "south"), j + 1)
            for u in (x - 2, x - 1, x, x + 1, x + 2):
                a.box(u, 0, k, u, j, k, "stone_bricks")
                a.step(u, j + 1, k, "north" if s < 0 else "south", "stone_brick")
        for u in (x - 6, x + 6):
            entrance(a, u, z + 51 * s, "north" if s < 0 else "south")
        for t in (-1, 1):
            u, k = x + s * 64, z + t * 39
            a.box(u, 0, k, u, 11, k, "iron_block")
            a.box(u - 2, 11, k, u + 2, 12, k, LIGHT)
    a.marker("kickoff", x, 0, z)
    return a


def swimming():
    a = Part("swimming-pool")
    a.tile(119, 62, 181, 92, TRIM)
    a.ring(119, 62, 181, 92, "blue_concrete")
    a.tile(124, 66, 176, 88, "light_blue_concrete")
    for k in range(66, 89, 4):
        a.tile(124, k, 176, k, "blue_concrete")
        a.put(124, 0, k, LIGHT)
        a.put(176, 0, k, LIGHT)
        a.put(122, 2, k, TRIM)
        a.put(122, 1, k, "iron_block")
    # Raised coping holds water above grade. Stand on the surrounding deck.
    a.ring(123, 65, 177, 89, TRIM, 1)
    for i in range(126, 177, 10):
        a.put(i, 1, 65, LIGHT)
        a.put(i, 1, 89, LIGHT)
    a.extras.append(("Fill the enclosed basin with water sources", "124..176,1,66..88"))
    fence(a, 119, 62, 181, 92, 2, 3)
    a.marker("pool deck", 150, 0, 91)
    return a


def training(tennis):
    a = Part("tennis" if tennis else "basketball")
    x, z = (440, 331) if tennis else (154, 330)
    a.tile(x - 36, z - 27, x + 36, z + 27, "cyan_terracotta")
    for k in (z - 13, z + 13):
        if tennis:
            a.tile(x - 24, k - 10, x + 24, k + 10, TURF)
            a.ring(x - 24, k - 10, x + 24, k + 10, LINE)
            a.ring(x - 24, k - 8, x + 24, k + 8, LINE)
            a.ring(x - 12, k - 8, x + 12, k + 8, LINE)
            a.tile(x - 12, k, x + 12, k, LINE)
            a.tile(x, k - 11, x, k + 11, "iron_bars", 1)
            for j in (-11, 11):
                a.box(x, 1, k + j, x, 2, k + j, TRIM)
        else:
            court(a, x, k, 24, 10, CLAY)
        for u in (x - 32, x + 32):
            a.tile(u, k - 5, u, k + 5, stairs("spruce", "west" if u < x else "east"), 1)
    fence(a, x - 36, z - 27, x + 36, z + 27, 3, 3)
    a.marker(a.name, x, 0, z)
    return a


def baseball():
    a = Part("baseball")
    x, z = 395, 470
    # Home plate faces north. Foul lines extend to the curved outfield wall.
    for i in range(-78, 79):
        for d in range(-5, 98):
            dist = hypot(i, d)
            if dist > 97 or abs(i) > d + 10:
                continue
            b = TURF
            if (
                (d - 25) ** 2 + i * i < 36
                or (abs(i) + abs(d - 25) <= 29 and abs(i) + abs(d - 25) >= 21)
                or dist < 8
            ):
                b = "brown_terracotta"
            if abs(i) == d or abs(i) + abs(d - 25) == 25:
                b = LINE
            if dist >= 96 or abs(i) == d + 10:
                a.box(x + i, 1, z - d, x + i, 3, z - d, "dark_prismarine")
            a.put(x + i, 0, z - d, b)
    for i, d in ((0, 0), (25, 25), (0, 50), (-25, 25), (0, 25)):
        a.tile(x + i - 1, z - d - 1, x + i + 1, z - d + 1, TRIM)
    for u in (x - 5, x + 5):
        entrance(a, u, z + 6, "south", y=2)
    for u in (320, 449):
        a.tile(u, 449, u + 20, 461, "polished_andesite")
        for i in (u, u + 20):
            for k in (449, 461):
                a.box(i, 1, k, i, 5, k, "iron_block")
        a.tile(u, 449, u + 20, 461, "dark_prismarine", 6)
        for k in (454, 457, 460):
            a.tile(u + 2, k, u + 18, k, stairs("birch", "south"), 1)
        a.cover(u, 449, u + 20, 461, 6)
    a.marker("home plate", x, 0, z)
    return a
