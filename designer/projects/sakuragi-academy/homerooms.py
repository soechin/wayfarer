"""Twelve homerooms, one for each month from entrance in April to graduation in March.

Pupils face east so that daylight from the northern windows falls from their left.
"""

from components.blocks import LIGHT, facing

from .model import P

BOARD = "green_concrete"


def board(r, art=(), low=2):
    """A framed blackboard on the east wall. Art lists drawings as v, height and block."""
    r.line(12, 2, 12, 11, "dark_oak_planks", low, low + 2)
    r.line(12, 3, 12, 10, BOARD, low, low + 2)
    for v, h, block in art:
        r.item(12, v, block, low + h)


def lockers(r, first=1, last=11):
    r.line(0, first, 0, last, facing("barrel", "east"))


def lectern(r, v=6):
    """The teacher stands between it and the board."""
    r.item(10, v, facing("lectern", "east"))


def april(r):
    # Entrance ceremony. Neat rows below a cherry bough and petals on the board.
    petals = ((3, 2), (4, 1), (4, 2), (5, 2), (8, 0), (9, 2), (10, 0), (10, 1))
    board(r, [(v, h, "pink_concrete") for v, h in petals])
    lectern(r)
    lockers(r, 3)
    r.line(0, 0, 0, 0, "cherry_log", 1, 4)
    r.line(0, 0, 3, 1, P["sakura"], 5, 5)
    r.line(1, 0, 2, 0, P["sakura"], 4, 4)
    r.item(0, 1, P["sakura"], 4)
    for u in (3, 6, 9):
        for v in range(1, 12, 2):
            r.desk(u, v)
    r.mark("april", 10, 12)


def may(r):
    # Groups of four around joined desks. Seedlings on the window ledge.
    board(r, [(v, 0, "lime_concrete") for v in (3, 5, 7, 9)] + [(v, 1, "yellow_concrete") for v in (3, 7)])
    lectern(r)
    lockers(r, 5, 8)
    r.line(1, 0, 11, 0, "moss_block")
    for u in range(1, 12):
        r.item(u, 0, ("azalea", "fern", "flowering_azalea")[u % 3], 2)
    for u in (3, 8):
        for v in (2, 9):
            for k in (v, v + 1):
                r.desk(u, k, "east")
                r.desk(u + 1, k, "west")
    r.mark("may", 6, 7)


def june(r):
    # The rainy season. Umbrella stands, hydrangeas and tanks for tadpoles.
    rain = ((3, 2), (4, 0), (5, 1), (6, 2), (7, 0), (8, 1), (9, 2), (10, 0))
    board(r, [(v, h, "light_blue_concrete") for v, h in rain])
    lectern(r)
    for u in (1, 5, 9):
        r.line(u, 0, u + 2, 0, "stripped_oak_wood")
        r.line(u, 0, u + 2, 0, "light_blue_stained_glass", 2, 2)
        r.item(u + 1, 0, LIGHT, 3)
    for v in (2, 4, 6):
        r.item(0, v, "azalea_leaves")
        r.item(0, v, "blue_wool" if v == 4 else "purple_wool", 2)
    for v in (9, 10, 11):
        r.item(0, v, "cauldron")
        r.item(0, v, facing("end_rod", "up"), 2)
    for u in (3, 6, 9):
        for v in (2, 6, 10):
            r.desk(u, v)
            r.desk(u, v + 1)
    r.mark("june", 7, 8)


def july(r):
    # Cleaning before the holidays. Chairs stand on the desks at the back.
    board(r, [(v, 1, "lime_terracotta") for v in range(4, 9)])
    lectern(r, 2)
    for u in (0, 1, 3, 4):
        for v in (1, 2, 4, 5, 7, 8, 10):
            r.item(u, v, P["desk"])
            r.seat(u, v, "west" if u % 3 else "east", h=2)
    for u, v in ((7, 3), (10, 8)):
        r.item(u, v, "cauldron")
        r.floor(u - 1, v + 1, u + 1, v + 2, "light_blue_concrete")
    r.line(11, 0, 12, 0, facing("barrel", "south"), 1, 3)
    for u in (8, 9):
        r.item(u, 0, "hay_block")
        r.line(u, 0, u, 0, "dark_oak_fence", 2, 3)
    r.mark("july", 7, 11)


def august(r):
    # A film evening in the holidays. Curtains, a screen, cushions and melons.
    r.line(1, 0, 11, 0, "black_wool", 2, 4)
    r.line(12, 1, 12, 12, "black_concrete", 1, 5)
    r.line(12, 2, 12, 11, "white_concrete", 2, 4)
    r.line(12, 5, 12, 7, "light_blue_concrete", 3, 4)
    r.item(12, 8, "yellow_concrete", 4)
    r.item(1, 6, P["desk"])
    r.item(1, 6, facing("dispenser", "east"), 2)
    for u in (3, 5, 7):
        for v in range(2, 12, 2):
            if v != 6:
                r.item(u, v, "red_carpet" if u % 4 == 3 else "blue_carpet")
    r.line(0, 0, 0, 4, P["desk"])
    r.items([(0, 1), (0, 3)], "melon", 2)
    r.item(0, 2, "lantern", 2)
    r.items([(0, 0), (0, 4)], "cake", 2)
    for v in (9, 10, 11):
        r.item(0, v, P["desk"])
        r.seat(0, v, "west", h=2)
    r.mark("august", 9, 6)


def september(r):
    # Preparing the festival. A great sign lies on the floor to be painted.
    board(r, [(v, h, "orange_concrete") for v in (4, 9) for h in (0, 1, 2)] + [(6, 1, "yellow_concrete")])
    r.line(1, 0, 11, 0, P["desk"])
    r.items([(2, 0), (6, 0)], "crafting_table")
    r.items([(3, 0), (9, 0)], "orange_wool", 2)
    r.items([(4, 0), (10, 0)], "white_wool", 2)
    r.line(0, 2, 0, 10, P["desk"])
    for v in range(3, 10, 2):
        r.seat(0, v, "west", h=2)
    r.floor(3, 4, 9, 9, "white_concrete")
    r.floor(4, 5, 8, 8, "yellow_concrete")
    r.floor(5, 6, 7, 7, "orange_concrete")
    for (u, v), color in (((2, 4), "orange"), ((10, 5), "yellow"), ((10, 8), "white")):
        r.item(u, v, "cauldron")
        r.item(u, v, color + "_carpet", 2)
    for v in (2, 11):
        for u in range(13):
            r.item(u, v, ("orange_wool", "yellow_wool", "white_wool")[u % 3], 5)
    r.mark("september", 6, 11)


def october(r):
    # Choir contest. Risers for the singers, a piano and desks stacked away.
    board(r, [(v, h, "white_concrete") for v in range(3, 11) for h in (0, 2)], 3)
    r.line(11, 2, 11, 11, "dark_oak_planks", 1, 2)
    r.line(10, 2, 10, 11, "dark_oak_planks")
    r.item(6, 7, facing("lectern", "west"))
    r.line(3, 0, 6, 1, "black_concrete")
    r.line(3, 0, 5, 0, "black_concrete", 2, 2)
    r.line(3, 2, 6, 2, "quartz_slab")
    r.seat(4, 3)
    r.items([(8, 0), (9, 0)], "note_block")
    for v in range(2, 12):
        r.item(0, v, P["desk"])
        r.item(0, v, P["desk"], 2)
        if v % 2:
            r.seat(0, v, "west", h=3)
    r.mark("october", 6, 9)


def november(r):
    # Reading weeks. A carpeted corner between shelves and tables to share.
    board(r, [(v, 1, "brown_terracotta") for v in (4, 5, 8, 9)])
    lectern(r)
    r.line(0, 0, 0, 8, "bookshelf", 1, 3)
    r.line(1, 0, 11, 0, "bookshelf")
    r.items([(3, 0), (8, 0)], "lantern", 2)
    r.floor(1, 1, 5, 6, "green_terracotta")
    r.items([(2, 2), (4, 2), (2, 5), (4, 5)], "red_carpet")
    r.item(3, 3, "cherry_slab")
    r.item(5, 8, facing("lectern", "south"))
    for v in (2, 9):
        r.line(8, v, 9, v + 1, P["desk"])
        for k in (v, v + 1):
            r.seat(7, k, "west")
            r.seat(10, k, "east")
    r.line(1, 10, 3, 10, P["desk"])
    for u in (1, 3):
        r.seat(u, 11)
    r.mark("november", 6, 11)


def december(r):
    # A Christmas party around a tree that reaches the ceiling.
    lights = ("red_concrete", "yellow_concrete", "white_concrete")
    board(r, [(v, 2 if v % 2 else 1, lights[v % 3]) for v in range(3, 11)])
    r.line(3, 5, 3, 5, "spruce_log", 1, 4)
    for h, reach in ((2, 2), (3, 2), (4, 1)):
        for i in range(-reach, reach + 1):
            for k in range(-reach, reach + 1):
                if (i or k) and abs(i) + abs(k) <= reach:
                    r.item(3 + i, 5 + k, "spruce_leaves", h)
    r.items([(1, 5), (3, 7)], "red_wool", 2)
    r.items([(5, 5), (3, 3)], "gold_block", 3)
    r.item(3, 5, LIGHT, 5)
    r.items([(4, 4), (2, 6)], "red_wool")
    r.items([(4, 6), (2, 4)], "lime_concrete")
    for v, side in ((2, "north"), (9, "south")):
        r.line(7, v, 10, v, P["desk"])
        for u in (7, 8, 9, 10):
            r.seat(u, v + (1 if side == "south" else -1), side)
        r.item(8, v, "cake", 2)
        r.item(10, v, "red_candle", 2)
    r.line(1, 0, 11, 0, "snow_block")
    r.line(0, 9, 0, 11, facing("barrel", "east"))
    r.mark("december", 7, 6)


def january(r):
    # Mock examinations. Few desks, far apart, and a clock beside the board.
    board(r, [(3, 1, "white_concrete"), (4, 1, "white_concrete")])
    r.line(12, 9, 12, 11, "calcite", 2, 4)
    r.item(12, 10, "black_concrete", 3)
    r.item(12, 10, "black_concrete", 4)
    lectern(r)
    for u in (3, 6, 9):
        for v in (1, 4, 7, 10):
            r.desk(u, v, top="white_carpet")
    r.line(0, 0, 0, 2, "bookshelf", 1, 3)
    r.line(0, 3, 0, 5, "bookshelf", 1, 2)
    r.line(0, 6, 0, 10, "bookshelf")
    r.line(0, 7, 0, 9, "red_concrete", 3, 4)
    r.mark("january", 7, 12)


def february(r):
    # The debating final. Two teams, a jury and rows for the public.
    board(
        r,
        [(v, h, "red_concrete") for v in (3, 4) for h in (0, 1)]
        + [(v, h, "blue_concrete") for v in (9, 10) for h in (0, 1, 2)],
    )
    for v, back, color in ((3, "north", "red"), (9, "south", "blue")):
        r.line(5, v, 8, v, P["desk"])
        r.items([(5, v), (8, v)], color + "_carpet", 2)
        for u in range(5, 9):
            r.seat(u, v + (1 if back == "south" else -1), back)
    r.line(10, 5, 10, 7, "dark_oak_planks")
    for v in (5, 6, 7):
        r.seat(11, v, "east")
    r.item(7, 6, facing("lectern", "west"))
    for u in (1, 3):
        for v in (2, 3, 4, 5, 7, 8, 9, 10):
            r.seat(u, v, "west")
    r.mark("february", 5, 6)


def march(r):
    # Graduation morning. The board is one great cherry tree over empty desks.
    r.line(12, 1, 12, 12, "dark_oak_planks", 1, 5)
    r.line(12, 2, 12, 11, "light_blue_concrete", 2, 5)
    r.line(12, 2, 12, 11, BOARD)
    r.line(12, 6, 12, 7, "brown_terracotta", 1, 3)
    r.line(12, 3, 12, 10, "pink_concrete", 4, 4)
    r.line(12, 4, 12, 9, "pink_concrete", 5, 5)
    r.items([(12, 3), (12, 9), (12, 4)], "pink_concrete", 3)
    r.items([(12, 5), (12, 8)], "white_concrete", 5)
    for u in (3, 6, 9):
        for v in (1, 3, 5, 7, 9):
            r.desk(u, v, top="pink_carpet" if (u + v) % 4 else "white_carpet")
    r.floor(0, 11, 11, 12, "red_terracotta")
    for u, color in ((1, "pink"), (4, "white"), (7, "pink"), (10, "white")):
        r.item(u, 0, color + "_wool", 5)
        r.item(u, 0, color + "_wool", 4)
    lockers(r, 2, 9)
    r.line(0, 3, 0, 8, P["sakura"], 2, 2)
    r.mark("march", 6, 12)


HOMEROOMS = {
    f.__name__: f
    for f in (
        april,
        may,
        june,
        july,
        august,
        september,
        october,
        november,
        december,
        january,
        february,
        march,
    )
}
