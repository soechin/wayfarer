"""The hall between the stairs of the main building and the landings of its tower. No two look alike."""

from components.blocks import LIGHT, between, facing, stairs

from .model import TRIM, WOOD
from .signs import plate

# The ring in the middle of each floor.
DIAMONDS = ("pink_terracotta", "light_blue_concrete", "lime_terracotta", "orange_terracotta", "blue_concrete")


def welcome(a, x, z, y):
    # Two cherry trees on either side and a carpet from door to door.
    for k, K in ((z + 1, z + 14), (z + 26, z + 39)):
        a.tile(x - 2, k, x + 2, K, "red_terracotta", y)
    for u in (x - 11, x + 11):
        for k in (z + 9, z + 31):
            a.box(u, y + 1, k, u, y + 3, k, "cherry_log")
            for i in between(-2, 2):
                for j in between(-2, 2):
                    if abs(i) + abs(j) < 4:
                        a.put(u + i, y + 4, k + j, "cherry_leaves")
                    if abs(i) + abs(j) < 2:
                        a.put(u + i, y + 5, k + j, "cherry_leaves")


def globe(a, x, z, y):
    # The world to the north, the cups of the school to the south.
    for i in between(-2, 2):
        for j in between(-2, 2):
            for h in between(-2, 2):
                if i * i + j * j + h * h <= 5:
                    land = (i * 3 + j * 5 + h * 2) % 7 < 3
                    a.put(x + i, y + 3 + h, z + 7 + j, "lime_wool" if land else "blue_wool")
    a.tile(x - 3, z + 32, x + 3, z + 33, "dark_oak_planks", y + 1)
    for u, prize in ((-3, "gold_block"), (-1, "amethyst_block"), (1, "gold_block"), (3, "target")):
        a.put(x + u, y + 2, z + 32, prize)
    a.tile(x - 3, z + 33, x + 3, z + 33, "glass", y + 2)
    a.tile(x - 3, z + 32, x + 3, z + 33, "glass", y + 3)


def hourglass(a, x, z, y):
    # Time runs to the north. To the south two kings meet on the last squares of a game.
    for h in (1, 5):
        a.tile(x - 1, z + 6, x + 1, z + 8, "dark_oak_planks", y + h)
    for h in (2, 4):
        a.ring(x - 1, z + 6, x + 1, z + 8, "glass", y + h)
        a.put(x, y + h, z + 7, "smooth_sandstone")
    a.put(x, y + 3, z + 7, "smooth_sandstone")
    for u in (-1, 1):
        for k in (6, 8):
            a.box(x + u, y + 2, z + k, x + u, y + 4, z + k, "dark_oak_fence")
    for u in between(-4, 3):
        for k in between(29, 36):
            a.put(x + u, y, z + k, ("white_concrete", "black_concrete")[(u + k) % 2])
    pieces = ((-2, 31, "white", 3), (1, 34, "black", 3), (2, 30, "white", 1), (-3, 34, "black", 1))
    for u, k, color, high in pieces:
        a.box(x + u, y + 1, z + k, x + u, y + high, z + k, color + "_concrete")
        if high > 1:
            a.put(x + u, y + 4, z + k, "gold_block")


def muses(a, x, z, y):
    # A dancer of marble to the north and a fountain of crystals to the south.
    a.tile(x - 1, z + 6, x + 1, z + 8, TRIM, y + 1)
    a.box(x, y + 2, z + 7, x, y + 4, z + 7, "quartz_pillar")
    a.put(x - 1, y + 4, z + 7, "smooth_quartz")
    a.put(x + 1, y + 3, z + 7, "smooth_quartz")
    a.put(x, y + 5, z + 7, "smooth_quartz")
    a.ring(x - 3, z + 30, x + 3, z + 36, TRIM, y + 1)
    a.tile(x - 2, z + 31, x + 2, z + 35, "light_blue_stained_glass", y + 1)
    for u, k, high in ((0, 33, 4), (-1, 33, 2), (1, 33, 3), (0, 32, 3), (0, 34, 2)):
        a.box(x + u, y + 1, z + k, x + u, y + high, z + k, "amethyst_block")


def orrery(a, x, z, y):
    # Planets on long arms around a lamp to the north. The great telescope points south.
    k = z + 7
    a.box(x, y + 1, k, x, y + 2, k, "polished_deepslate")
    a.put(x, y + 3, k, LIGHT)
    a.put(x, y + 4, k, "gold_block")
    a.tile(x + 1, k, x + 3, k, "iron_bars", y + 3)
    a.tile(x - 4, k, x - 1, k, "iron_bars", y + 3)
    a.tile(x, k + 1, x, k + 2, "iron_bars", y + 3)
    a.tile(x, k - 4, x, k - 1, "iron_bars", y + 3)
    for u, v, color in ((4, 0, "blue"), (-5, 0, "orange"), (0, 3, "red"), (0, -5, "yellow")):
        a.put(x + u, y + 3, k + v, color + "_wool")
    for v, h in ((30, 2), (31, 2), (32, 3), (33, 3), (34, 4), (35, 4)):
        a.put(x, y + h, z + v, "white_concrete" if v < 35 else "gold_block")
        if v in (32, 34):
            a.put(x, y + h - 1, z + v, "white_concrete")
    a.box(x, y + 1, z + 32, x, y + 1, z + 32, "polished_deepslate")
    a.put(x, y + 1, z + 29, stairs("dark_oak", "north"))


CENTRES = (welcome, globe, hourglass, muses, orrery)


def corridor(a, u, k, y, turn, side):
    """Something between two doors. Neighbours and the floors above each other differ."""
    low, high = (
        (TRIM, "azalea_leaves"),
        (facing("barrel", side), "white_carpet"),
        ("bookshelf", "bookshelf"),
        (TRIM, "flowering_azalea_leaves"),
        ("dark_oak_slab", None),
    )[turn % 5]
    a.tile(u, k, u + 1, k, low, y + 1)
    if high:
        a.put(u + turn % 2, y + 2, k, high)


def benches(a, x, z, y):
    for k in (z - 7, z + 7):
        for u in (x - 8, x + 4):
            a.tile(u, k, u + 4, k, stairs("dark_oak", "south" if k > z else "north"), y + 1)


def name(a, x, z, y, label):
    """Mark a landing of the tower, with a sign between its windows."""
    a.marker(label, x, y, z + 6)
    plate(a, x + 3, y + 3, z + 9, "north", "sign.tower", "room." + label)


def landing(a, x, z, y):
    # The keeper waits here with coal for the stove and a lantern for the way up.
    benches(a, x, z, y)
    a.put(x + 9, y + 1, z + 9, facing("furnace", "west"))
    a.box(x + 9, y + 2, z + 9, x + 9, y + 5, z + 9, "polished_deepslate")
    a.tile(x - 9, z + 9, x - 8, z + 9, "dark_oak_planks", y + 1)
    a.put(x - 9, y + 2, z + 9, "lantern")
    for u in (x - 9, x + 9):
        a.put(u, y + 1, z - 9, TRIM)
        a.put(u, y + 2, z - 9, "azalea_leaves")
    name(a, x, z, y, "tower gallery")


def gears(a, x, z, y):
    # Wheels of gold and copper mesh on both sides. A shaft runs up through the ceiling.
    wheel = (".mmm.", "mmkmm", "mkgkm", "mmkmm", ".mmm.")
    for u, metals in ((x - 7, "gcg"), (x + 7, "cgc")):
        for metal, k in zip(metals, (z - 6, z - 1, z + 4), strict=True):
            for h, row in enumerate(wheel, 1):
                for j, letter in enumerate(row):
                    if letter != ".":
                        block = {
                            "k": "polished_blackstone",
                            "g": "iron_block",
                            "m": "gold_block" if metal == "g" else "oxidized_copper",
                        }[letter]
                        a.put(u, y + h, k + j, block)
    a.box(x - 5, y + 1, z + 8, x - 5, y + 5, z + 8, "iron_block")
    a.box(x + 5, y + 1, z - 8, x + 5, y + 5, z - 8, "iron_block")
    a.tile(x + 3, z + 8, x + 5, z + 8, WOOD, y + 1)
    a.put(x + 4, y + 2, z + 8, "lantern")
    name(a, x, z, y, "gears")


def bells(a, x, z, y):
    # Four bells of different size below two beams.
    for k in (z - 6, z + 7):
        a.tile(x - 9, k, x + 9, k, "dark_oak_planks", y + 5)
    for i, j, wide, low in ((-6, -6, 1, 2), (6, -6, 1, 3), (-6, 7, 1, 1), (6, 7, 0, 3)):
        u, k = x + i, z + j
        a.put(u, y + 4, k, "gold_block")
        a.box(u - wide, y + low, k - wide, u + wide, y + 3, k + wide, "gold_block")
        if wide and low < 3:
            a.clear(u, y + low, k, u, y + low, k)
    a.put(x + 6, y + 2, z + 7, "gold_block")
    name(a, x, z, y, "bells")


def lookout(a, x, z, y):
    # Lines to the four winds in the floor, telescopes at the windows and a map of the campus.
    for t in between(-9, 9):
        for i, j in ((t, 7), (t, -6), (-6, t), (6, t)):
            if a.blocks.get((x + i, y, z + j)) != LIGHT:
                a.put(x + i, y, z + j, TRIM)
    for i, j, side in ((-6, -9, "north"), (6, 9, "south"), (-9, 6, "west"), (9, -6, "east")):
        a.put(x + i, y + 1, z + j, "polished_deepslate")
        a.put(x + i, y + 2, z + j, facing("lightning_rod", side))
    a.tile(x + 7, z + 7, x + 8, z + 8, "dark_oak_planks", y + 1)
    a.put(x + 7, y + 2, z + 7, "green_carpet")
    a.put(x + 8, y + 2, z + 8, "lantern")
    for i, j, side in ((-9, -6, "west"), (-9, 1, "west"), (9, 1, "east"), (0, -9, "north")):
        a.put(x + i, y + 1, z + j, stairs("dark_oak", side))
    name(a, x, z, y, "observatory")


LANDINGS = (landing, gears, bells, lookout)
