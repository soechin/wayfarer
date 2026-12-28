"""Rooms for the hours outside lessons, such as arrival, breaks and study.

A long room is 27 blocks wide and has four doors at U = 2, 10, 16 and 24.
"""

from components.blocks import LIGHT, facing

from .model import TRIM, P


def porch(r):
    """Outer doors in the pier between the two northern windows. Shoes come off on the stone floor."""
    for u in (12, 13):
        r.a.door(r.x + u, r.y, r.z - 1, "south", True)
    r.floor(0, 0, 26, 1, "stone_bricks")


def arrivals(r):
    # Shoe racks stand across the hall with benches between them.
    porch(r)
    for u in (3, 8, 17, 22):
        r.line(u, 3, u, 9, facing("barrel", "west"), 1, 2)
        r.line(u + 1, 3, u + 1, 9, facing("barrel", "east"), 1, 2)
        r.line(u, 3, u + 1, 9, "spruce_slab", 3, 3)
    for u in (6, 20):
        r.line(u, 4, u, 8, "spruce_slab")
    for u in (10, 16):
        r.item(u, 0, "cauldron")
        r.item(u, 0, facing("end_rod", "up"), 2)
    r.mark("arrivals", 13, 7)


def foyer(r):
    # The senior foyer keeps its racks at the walls around the school crest.
    porch(r)
    r.line(0, 2, 0, 11, facing("barrel", "east"))
    r.line(26, 2, 26, 11, facing("barrel", "west"), 1, 3)
    for u, side in ((5, "west"), (21, "east")):
        r.line(u, 3, u, 10, facing("barrel", side), 1, 2)
        inner = 6 if u == 5 else 20
        r.line(inner, 3, inner, 10, "dark_oak_planks", 1, 2)
        r.line(min(u, inner), 3, max(u, inner), 10, "dark_oak_slab", 3, 3)
    for u, v in ((13, 3), (11, 5), (15, 5), (12, 8), (14, 8)):
        r.floor(u - 1, v - 1, u + 1, v + 1, "pink_terracotta")
    r.floor(12, 5, 14, 6, "gold_block")
    for u in (8, 18):
        r.line(u, 5, u, 8, TRIM)
        r.items([(u, 5), (u, 7)], "gold_block", 2)
        r.items([(u, 6), (u, 8)], "glass", 2)
    r.mark("foyer", 13, 10)


def shop(r):
    # The school shop. A striped awning over the counter and shelves of stock.
    r.line(0, 6, 10, 6, "birch_planks")
    for u in range(13):
        r.item(u, 6, "red_wool" if u % 2 else "white_wool", 5)
        r.item(u, 7, "red_wool" if u % 2 else "white_wool", 5)
    r.items([(2, 6), (7, 6)], "cake", 2)
    r.items([(0, 6), (5, 6), (10, 6)], "lantern", 2)
    for u, stock in ((2, "hay_block"), (4, "melon"), (6, "pumpkin"), (8, "hay_block")):
        r.line(u, 1, u + 1, 1, "birch_planks")
        r.line(u, 1, u + 1, 1, stock, 2, 2)
    r.line(0, 1, 0, 4, "iron_block")
    r.line(0, 1, 0, 4, "light_blue_stained_glass", 2, 3)
    r.line(0, 9, 0, 11, facing("barrel", "east"), 1, 2)
    r.line(12, 9, 12, 11, facing("barrel", "west"))
    r.mark("shop", 6, 10)


def materials(r):
    # Charts, a globe and crates to borrow for lessons.
    r.line(0, 0, 0, 11, "spruce_planks")
    r.line(0, 0, 0, 1, "bookshelf", 2, 4)
    r.line(0, 6, 0, 7, "bookshelf", 2, 4)
    for v in (2, 9):
        r.line(3, v, 9, v, facing("barrel", "north"), 1, 2)
        r.line(3, v + 1, 9, v + 1, facing("barrel", "south"), 1, 2)
    r.items([(4, 2), (8, 3), (5, 10)], facing("chest", "south"), 3)
    r.line(6, 6, 7, 7, "dark_oak_planks")
    for h in (2, 3):
        r.line(6, 6, 7, 7, "blue_concrete", h, h)
    r.items([(6, 6), (7, 7)], "green_concrete", 2)
    r.items([(7, 6)], "green_concrete", 3)
    for v, color in ((2, "white"), (5, "lime"), (8, "orange")):
        r.line(12, v, 12, v + 1, color + "_concrete", 2, 4)
    r.mark("materials", 10, 6)


def games(r):
    # Table tennis at one end, board games and a floor-sized dice trail at the other.
    for u in (2, 9):
        r.line(u, 4, u + 4, 6, "green_concrete")
        r.line(u + 2, 4, u + 2, 6, "white_stained_glass_pane", 2, 2)
    r.line(4, 0, 11, 0, "spruce_slab")
    r.line(0, 1, 0, 3, facing("barrel", "east"))
    trail = [(u, 1) for u in range(16, 26)]
    trail += [(25, v) for v in range(2, 11)]
    trail += [(u, 10) for u in range(24, 15, -1)]
    for n, (u, v) in enumerate(trail):
        color = ("red_concrete", "yellow_concrete", "blue_concrete", "white_concrete")[n % 4]
        r.floor(u, v, u, v, color)
    r.line(15, 1, 15, 1, "white_concrete")
    for u in (18, 22):
        for v in (4, 7):
            r.item(u, v, "white_concrete" if (u + v) % 4 else "black_concrete")
            r.seat(u - 1, v, "west")
            r.seat(u + 1, v, "east")
    r.item(26, 0, "jukebox")
    r.mark("games", 14, 9)


def study(r):
    # Quiet booths. Dividers separate the readers and every desk has a lamp.
    for v in (1, 5, 9):
        r.line(1, v, 25, v, "dark_oak_planks", 1, 2)
        for u in range(1, 26, 4):
            r.line(u, v + 1, u, v + 1, "dark_oak_planks", 1, 2)
        for u in range(2, 25, 4):
            r.line(u, v + 1, u + 2, v + 1, P["desk"])
            r.item(u, v + 1, "lantern", 2)
            r.seat(u + 1, v + 2)
    # A gangway through the middle joins the rows.
    for v in (1, 5, 9):
        for k in (v, v + 1, v + 2):
            r.clear(13, k, 13, k)
    r.mark("study", 13, 12)


def records(r):
    # A listening lounge with shelves of records and two loudspeakers.
    for u in (0, 11):
        r.line(u, 0, u + 1, 1, "black_concrete", 1, 4)
        r.line(u, 1, u + 1, 1, "note_block", 2, 3)
    r.line(4, 0, 8, 0, "dark_oak_planks")
    r.item(6, 0, "jukebox", 2)
    r.items([(4, 0), (8, 0)], "lantern", 2)
    for v in range(3, 12):
        r.line(0, v, 0, v, ("bookshelf", "black_concrete", "bookshelf", "red_wool")[v % 4], 1, 2)
    r.floor(2, 3, 9, 9, "red_terracotta")
    for u in range(4, 8):
        r.seat(u, 8, "south", "dark_oak_stairs")
    for v in (5, 6):
        r.seat(2, v, "west", "dark_oak_stairs")
        r.seat(9, v, "east", "dark_oak_stairs")
    r.line(5, 5, 6, 5, "cherry_slab")
    r.mark("records", 6, 11)


def careers(r):
    # Prospectuses under the colours of the universities and tables for advice.
    for v, color in ((1, "blue"), (4, "red"), (7, "purple"), (10, "green")):
        r.line(0, v, 0, v + 1, "bookshelf", 1, 3)
        r.line(0, v, 0, v + 1, color + "_wool", 4, 4)
    r.line(1, 0, 11, 0, "bookshelf")
    r.items([(3, 0), (9, 0)], "lantern", 2)
    for v in (3, 8):
        r.line(5, v, 7, v, "dark_oak_planks")
        r.item(6, v, "white_carpet", 2)
        r.seat(6, v - 1, "north")
        r.seat(5, v + 1)
        r.seat(7, v + 1)
    r.line(12, 6, 12, 7, "white_concrete", 2, 4)
    r.item(12, 6, "light_blue_concrete", 3)
    r.line(12, 9, 12, 11, facing("barrel", "west"))
    r.mark("careers", 4, 11)


def saloon(r):
    # Sofas by the hearth, drinks machines and a long table for company.
    r.line(11, 0, 15, 0, P["main"], 1, 5)
    r.line(12, 0, 14, 0, "smooth_stone", 2, 2)
    r.item(13, 0, facing("furnace", "south"))
    r.floor(9, 2, 17, 7, "red_terracotta")
    for v in range(3, 7):
        r.seat(9, v, "west", "dark_oak_stairs")
        r.seat(17, v, "east", "dark_oak_stairs")
    r.line(12, 4, 14, 5, "cherry_slab")
    for u in (0, 2, 4):
        color = ("red", "blue", "white")[u // 2]
        r.line(u, 0, u + 1, 0, color + "_concrete", 1, 3)
        r.line(u, 0, u, 0, "light_blue_stained_glass", 2, 3)
    for v in (4, 8):
        r.line(2, v, 5, v, "birch_planks")
        for u in (2, 5):
            r.seat(u, v - 1, "north")
            r.seat(u, v + 1)
    r.line(20, 0, 26, 0, "birch_planks")
    r.items([(20, 0), (26, 0)], "flowering_azalea_leaves", 2)
    r.line(20, 5, 25, 6, "spruce_planks")
    for u in (20, 22, 24):
        r.seat(u, 4, "north", "spruce_stairs")
        r.seat(u, 7, "south", "spruce_stairs")
    r.items([(21, 5), (24, 6)], "lantern", 2)
    r.mark("saloon", 13, 10)


def pantry(r):
    # Hot water, a sink and high tables for a quick lunch.
    r.line(1, 0, 9, 0, TRIM)
    r.item(2, 0, "cauldron")
    r.item(4, 0, "brewing_stand", 2)
    r.item(6, 0, "cake", 2)
    r.item(8, 0, facing("smoker", "south"))
    r.line(11, 0, 12, 0, "iron_block", 1, 3)
    for v, color in ((3, "red"), (5, "blue")):
        r.line(0, v, 0, v + 1, color + "_concrete", 1, 3)
    for u in (3, 8):
        for v in (5, 9):
            r.line(u, v, u, v, "stripped_spruce_wood")
            r.item(u, v, "spruce_slab", 2)
            r.seat(u - 1, v, "west")
            r.seat(u + 1, v, "east")
    r.line(0, 9, 0, 11, "azalea_leaves")
    r.mark("pantry", 6, 12)


def press(r):
    # The school magazine. Pages dry on the layout table beside the press.
    r.line(3, 4, 8, 6, "birch_planks")
    for u in range(3, 9):
        r.item(u, 5 if u % 2 else 4, "white_carpet", 2)
    r.items([(4, 6), (7, 6)], "lantern", 2)
    for u in (4, 7):
        r.seat(u, 3, "north")
        r.seat(u, 7)
    r.line(2, 0, 4, 0, "iron_block", 1, 2)
    r.item(3, 0, facing("loom", "south"), 2)
    r.item(5, 0, "cartography_table")
    for u, high in ((7, 1), (8, 3), (9, 2), (10, 2)):
        r.line(u, 0, u, 0, "white_concrete", 1, high)
    r.line(12, 1, 12, 10, "dark_oak_planks", 2, 4)
    for v in range(2, 10, 2):
        r.item(12, v, "white_wool", 3)
        r.item(12, v + 1, ("yellow_wool", "light_blue_wool")[v % 4 // 2], 4)
    r.line(0, 7, 0, 11, facing("barrel", "east"))
    r.mark("press", 6, 11)


def dance(r):
    # A sprung floor in front of a wall of mirrors with a barre.
    r.floor(1, 1, 25, 11, "birch_planks")
    r.line(0, 0, 0, 12, "iron_block", 1, 4)
    r.line(0, 1, 0, 11, "light_blue_stained_glass", 2, 4)
    r.line(1, 2, 1, 10, "birch_fence")
    r.line(4, 0, 22, 0, "birch_fence")
    r.line(26, 2, 26, 10, "spruce_slab")
    r.line(25, 0, 26, 0, "note_block", 1, 3)
    r.item(26, 12, "jukebox")
    for u in (6, 13, 20):
        for v in (4, 8):
            r.floor(u, v, u, v, "pink_terracotta")
    r.items([(6, 0), (13, 0), (20, 0)], LIGHT, 5)
    r.mark("dance", 13, 6)


DAILY = {
    f.__name__: f
    for f in (arrivals, foyer, shop, materials, games, study, records, careers, saloon, pantry, press, dance)
}
