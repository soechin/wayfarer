"""Bedrooms of the four residences. Each one shows who lives there.

A long room is 27 blocks wide and has four doors at U = 2, 10, 16 and 24.
"""

from components.blocks import LIGHT, facing

from .fittings import crown, dome, tatami
from .model import TRIM, P


def reader(r):
    # Three alcoves in a wall of books and a corner to read in.
    r.line(11, 1, 12, 10, "bookshelf", 1, 3)
    for v, color in ((2, "red"), (5, "orange"), (8, "yellow")):
        r.clear(11, v, 12, v + 1, 3)
        r.bed(11, v, "east", color)
        r.item(12, v + 1, P["desk"])
        r.item(12, v + 1, "lantern", 2)
    r.line(11, 1, 12, 10, "spruce_slab", 4, 4)
    r.line(0, 1, 0, 10, "bookshelf")
    r.items([(0, 3), (0, 8)], "lantern", 2)
    r.floor(2, 3, 7, 8, "red_terracotta")
    r.line(4, 5, 5, 6, "cherry_slab")
    for v in (5, 6):
        r.seat(3, v, "west", "spruce_stairs")
        r.seat(6, v, "east", "spruce_stairs")
    for u, high in ((3, 1), (4, 2), (5, 1), (8, 3)):
        r.books(u, 1, 1, high)
    r.mark("reader", 8, 11)


def tailor(r):
    # Rolls of cloth in every colour, a cutting table and three dresses in the making.
    for v, color in ((2, "orange"), (5, "pink"), (8, "yellow")):
        r.bed(1, v, "west", color)
        r.item(0, v + 1, P["desk"])
        r.item(0, v + 1, "lantern", 2)
    cloth = ("red", "orange", "yellow", "lime", "green", "light_blue", "blue", "purple", "magenta", "pink")
    for n, color in enumerate(cloth):
        r.line(12, n + 1, 12, n + 1, color + "_wool", 1, 2 + n * 2 % 3)
    r.line(5, 4, 8, 5, "birch_planks")
    r.items([(5, 4), (6, 4), (6, 5)], "red_carpet", 2)
    r.items([(8, 5)], "white_carpet", 2)
    r.seat(6, 3, "north")
    r.seat(7, 6)
    for u in (3, 5, 7):
        r.item(u, 0, facing("loom", "south"))
    for u, color in ((4, "magenta"), (6, "light_blue"), (8, "white")):
        r.item(u, 9, "birch_fence")
        r.item(u, 9, color + "_wool", 2)
    r.mark("tailor", 6, 11)


def treehouse(r):
    # Platforms on both sides of an old maple with a bridge past its trunk. Two more beds lie below.
    r.floor(0, 0, 26, 9, "moss_block")
    for u, v in ((1, 6), (6, 9), (10, 3), (11, 8), (15, 4), (16, 9), (23, 8), (25, 3), (13, 7), (9, 1)):
        r.floor(u, v, u, v, "orange_terracotta" if u % 2 else "red_terracotta")
    r.line(12, 2, 13, 3, "oak_log", 1, 5)
    for i, j, h, block in crown(3, 1):
        if (i, j) not in ((0, 0), (1, 0), (0, 1), (1, 1)) and 2 + j >= 0:
            r.item(12 + i, 2 + j, block, 5)
    r.line(9, 6, 16, 6, "birch_planks", 3, 3)
    for u, way in ((3, 1), (22, -1)):
        far = u + 5 * way
        r.line(min(u, far), 2, max(u, far), 6, "birch_planks", 3, 3)
        for i in (u, far):
            for v in (2, 6):
                r.line(i, v, i, v, "oak_log", 1, 2)
        r.line(u, 2, u, 6, "spruce_fence", 4, 4)
        r.items([(u + i * way, 6) for i in (1, 3, 4)], "spruce_fence", 4)
        r.line(far, 2, far, 5, "spruce_fence", 4, 4)
        for i, color in ((2, "orange"), (4, "red")):
            r.bed(u + i * way, 3, "north", color, 4)
        r.item(u + 2 * way, 8, "oak_log")
        r.line(u + 2 * way, 7, u + 2 * way, 7, "oak_log", 1, 2)
    r.line(4, 3, 7, 3, P["desk"])
    r.item(5, 3, "lantern", 2)
    for u in (4, 6):
        r.seat(u, 4)
    for u in (19, 21):
        r.bed(u, 4, "north", "yellow")
    r.mark("treehouse", 13, 10)


def camper(r):
    # Four tents around a fire of pumpkins and a fir that is far from any forest.
    r.floor(0, 0, 26, 10, "moss_block")
    tents = ((3, "orange", "white"), (9, "yellow", "brown"), (17, "red", "white"), (23, "light_blue", "blue"))
    for c, cloth, bed in tents:
        wool = cloth + "_wool"
        for half, h in ((2, 1), (1, 2), (0, 3)):
            r.line(c - half, 1, c + half, 1, wool, h, h)
            for u in {c - half, c + half}:
                r.line(u, 2, u, 4, wool, h, h)
        r.bed(c, 3, "north", bed)
        r.item(c + 1, 2, "lantern")
    r.line(13, 1, 13, 1, "spruce_log", 1, 4)
    for h in (3, 4):
        for u, v in ((12, 1), (14, 1), (13, 0), (13, 2)):
            r.item(u, v, "spruce_leaves", h)
    r.item(13, 1, "spruce_leaves", 5)
    r.item(13, 8, facing("jack_o_lantern", "south"))
    r.items([(12, 8), (14, 8), (13, 7), (13, 9)], "stone_brick_slab")
    for u in (10, 16):
        r.line(u, 7, u, 9, "stripped_oak_wood")
    r.line(12, 5, 14, 5, "stripped_oak_wood")
    r.line(22, 8, 24, 8, "spruce_log")
    r.item(23, 8, "spruce_log", 2)
    r.items([(3, 8), (4, 8)], facing("chest", "south"))
    r.item(5, 8, "cauldron")
    r.mark("camper", 13, 11)


def painter(r):
    # Paint on the floor, canvases at every stage and a wall that turned into a picture.
    splashes = ("light_blue_concrete", "pink_terracotta", "gold_block", "green_concrete", "white_concrete")
    places = ((4, 2), (5, 6), (6, 5), (7, 8), (8, 3), (9, 9), (3, 7), (7, 6), (9, 5), (4, 10))
    for n, (u, v) in enumerate(places):
        r.floor(u, v, u + n % 2, v, splashes[n % 5])
    r.line(12, 1, 12, 11, "light_blue_concrete", 3, 4)
    r.line(12, 1, 12, 11, "lime_concrete", 2, 2)
    r.line(12, 1, 12, 11, "green_concrete")
    r.line(12, 2, 12, 4, "red_wool", 3, 4)
    r.item(12, 3, "oak_log", 2)
    r.items([(12, 8), (12, 9)], "yellow_concrete", 4)
    r.line(12, 6, 12, 8, "lime_concrete", 3, 3)
    r.loft(1, 2, "west", "red", ((1, 4), (1, 3)))
    r.item(0, 2, facing("barrel", "east"))
    r.item(0, 2, "orange_wool", 2)
    for v, color in ((7, "blue"), (10, "yellow")):
        r.bed(1, v, "west", color)
    r.item(0, 8, P["desk"])
    r.item(0, 8, "lantern", 2)
    hill = ((0, 2, "green_wool"), (1, 2, "green_wool"), (1, 3, "red_wool"))
    pictures = ((), ((0, 2, "light_blue_wool"),), hill)
    for (u, v), picture in zip(((4, 4), (8, 5), (5, 8)), pictures, strict=True):
        r.line(u, v, u + 1, v, "birch_fence")
        r.line(u, v, u + 1, v, "white_wool", 2, 3)
        for i, h, block in picture:
            r.item(u + i, v, block, h)
        r.seat(u, v + 1)
    r.items([(8, 1), (10, 1)], "cauldron")
    r.mark("painter", 8, 11)


def musician(r):
    # Drums by the window, three guitars and foam against the neighbours.
    for v in range(8):
        for h in (3, 4):
            r.item(0, v, "gray_wool" if (v + h) % 2 else "black_wool", h)
    for v, color in ((2, "red"), (4, "white"), (6, "black")):
        r.bed(1, v, "west", color)
    for v in (3, 5):
        r.item(0, v, "note_block")
        r.item(0, v, "lantern", 2)
    for v, color in ((9, "red"), (10, "light_blue"), (11, "yellow")):
        r.item(0, v, color + "_concrete")
        r.line(0, v, 0, v, "dark_oak_fence", 2, 3)
    r.floor(5, 1, 11, 8, "red_terracotta")
    r.item(8, 1, "red_concrete")
    for u in (7, 9):
        r.item(u, 2, "red_concrete")
        r.item(u, 2, "white_carpet", 2)
    for u in (6, 10):
        r.item(u, 1, "spruce_fence")
        r.item(u, 1, "yellow_carpet", 2)
    for u in (4, 12):
        r.line(u, 0, u, 0, "black_concrete", 1, 2)
        r.item(u, 0, "note_block", 3)
    r.item(8, 5, facing("end_rod", "up"))
    for u in (6, 10):
        r.item(u, 6, "jukebox" if u == 6 else "note_block")
    for u in (5, 7, 9):
        r.seat(u, 9)
    r.mark("musician", 6, 11)


def collector(r):
    # Treasures on plinths, framed butterflies and two beds in the middle to watch over them.
    r.line(12, 1, 12, 11, "white_concrete", 2, 4)
    wings = ("orange", "light_blue", "yellow", "magenta", "lime", "red")
    for n, (v, h) in enumerate((v, h) for v in (2, 4, 6, 8, 10) for h in (2, 4)):
        r.item(12, v, wings[n % 6] + "_concrete", h)
    r.line(0, 1, 0, 11, facing("barrel", "east"))
    finds = ("gold_block", "amethyst_block", "target", "dead_brain_coral_block", "oxidized_copper", "jukebox")
    for (u, v), find in zip(((3, 2), (6, 2), (9, 2), (3, 9), (6, 9), (9, 9)), finds, strict=True):
        r.item(u, v, TRIM)
        r.item(u, v, find, 2)
        r.item(u, v, "glass", 3)
    r.floor(3, 4, 9, 7, "red_terracotta")
    r.line(6, 5, 6, 6, "bookshelf")
    r.item(6, 5, "lantern", 2)
    r.bed(4, 5, "west", "brown")
    r.bed(8, 5, "east", "orange")
    r.mark("collector", 6, 11)


def futons(r):
    # The big room. Twelve sleepers lie head to head and the pillows have just flown.
    tatami(r, 26)
    for n, u in enumerate((2, 6, 10, 14, 18, 22)):
        r.bed(u, 3, "south", ("white", "green")[n % 2])
        r.bed(u, 8, "north", ("green", "white")[n % 2])
    r.items([(8, 4), (16, 7), (20, 4)], "lantern")
    r.items([(4, 5), (12, 6), (17, 5), (13, 9), (20, 6), (8, 7)], "white_wool")
    r.line(26, 1, 26, 10, facing("barrel", "west"), 1, 2)
    for v, color in ((1, "white"), (4, "green"), (8, "red")):
        r.line(26, v, 26, v + 1, color + "_wool", 3, 3)
    r.mark("futons", 13, 11)


def calligrapher(r):
    # Two scrolls read mountain and river. The ink on the low table is still wet.
    tatami(r, 12)
    r.line(0, 1, 0, 5, "white_wool", 1, 5)
    r.line(0, 7, 0, 11, "white_wool", 1, 5)
    r.line(0, 1, 0, 5, "black_wool", 2, 2)
    for v in (1, 3, 5):
        r.line(0, v, 0, v, "black_wool", 3, 5 if v == 3 else 4)
    for v in (7, 9, 11):
        r.line(0, v, 0, v, "black_wool", 2, 4)
    r.line(4, 5, 7, 6, "dark_oak_planks")
    r.items([(4, 5), (5, 5), (6, 6)], "white_carpet", 2)
    r.item(7, 5, "black_carpet", 2)
    r.items([(4, 4), (6, 7)], "red_carpet")
    r.line(4, 0, 8, 0, "birch_fence")
    r.items([(4, 0), (6, 0), (8, 0)], "white_wool", 2)
    for v in (3, 8):
        r.bed(11, v, "east", "white" if v == 3 else "black")
    r.item(12, 5, "dark_oak_planks")
    r.item(12, 5, "lantern", 2)
    r.mark("calligrapher", 6, 10)


def bonsai(r):
    # Small trees on two steps along the wall. Their gardeners sleep on a raised floor.
    r.floor(0, 0, 12, 11, "polished_andesite")
    r.line(0, 1, 0, 10, "stripped_spruce_wood", 1, 2)
    r.line(1, 1, 1, 10, "stripped_spruce_wood")
    leaves = ("azalea_leaves", "spruce_leaves", "flowering_azalea_leaves", "oak_leaves")
    for n, v in enumerate(range(1, 11, 3)):
        r.item(0, v, "brown_terracotta", 3)
        r.item(0, v, leaves[n], 4)
        r.item(1, v + 1, "smooth_stone", 2)
        r.item(1, v + 1, "oak_log" if n % 2 else leaves[3 - n], 3)
        if n % 2:
            # A cascade hangs beside its trunk.
            r.line(1, v, 1, v, leaves[n], 2, 3)
    r.line(8, 2, 12, 9, "bamboo_planks")
    for v, color in ((4, "lime"), (7, "green")):
        r.bed(10, v, "east", color, 2)
    r.item(12, 2, "lantern", 2)
    r.line(4, 4, 5, 5, "dark_oak_planks")
    r.item(4, 4, "brown_terracotta", 2)
    r.item(4, 4, "azalea_leaves", 3)
    r.item(4, 7, "red_carpet")
    r.items([(4, 0), (6, 0)], "cauldron")
    r.mark("bonsai", 5, 10)


def swordsman(r):
    # A marked floor to practise on, armour by the window and a dummy that took many hits.
    r.floor(0, 0, 12, 11, "birch_planks")
    for a, b in (((2, 2), (9, 2)), ((2, 9), (9, 9)), ((2, 2), (2, 9)), ((9, 2), (9, 9))):
        r.floor(*a, *b, "white_concrete")
    r.line(0, 1, 0, 11, "dark_oak_planks", 2, 4)
    r.line(0, 2, 0, 10, "bamboo_planks", 3, 3)
    for u, sash in ((3, "blue"), (6, "red"), (9, "white")):
        r.item(u, 0, "black_wool")
        r.item(u, 0, sash + "_wool", 2)
        r.item(u, 0, "iron_bars", 3)
    r.item(5, 6, "stripped_oak_wood")
    r.item(5, 6, "hay_block", 2)
    r.items([(4, 6), (6, 6)], "spruce_fence", 2)
    r.item(5, 6, "target", 3)
    for v, color in ((3, "blue"), (9, "white")):
        r.bed(11, v, "east", color)
    r.line(12, 6, 12, 7, TRIM)
    r.items([(12, 6), (12, 7)], "gold_block", 2)
    r.mark("swordsman", 6, 11)


def cabin(r):
    # Below deck. Four bunks, the wheel by the window and a chart with a red cross.
    r.floor(0, 0, 12, 11, "dark_oak_planks")
    for v in (2, 6, 10):
        r.line(0, v, 12, v, "stripped_spruce_wood", 5, 5)
    r.loft(12, 4, "north", "blue", ((12, 6), (12, 5)), under="white")
    r.loft(12, 8, "south", "white", ((12, 6), (12, 7)), under="blue")
    r.item(6, 1, "dark_oak_planks")
    r.item(6, 1, facing("barrel", "south"), 2)
    r.items([(5, 1), (7, 1)], "dark_oak_fence", 2)
    r.item(6, 1, "dark_oak_fence", 3)
    r.line(4, 5, 7, 7, "spruce_planks")
    for n, (u, v) in enumerate((u, v) for u in range(4, 8) for v in (5, 6, 7)):
        r.item(u, v, "green_carpet" if n in (1, 2, 4, 9) else "blue_carpet", 2)
    r.item(4, 6, "red_carpet", 2)
    r.seat(3, 6, "west", "dark_oak_stairs")
    r.line(0, 6, 0, 7, facing("barrel", "east"), 1, 3)
    r.item(0, 0, "gold_block")
    r.item(0, 1, facing("chest", "east"))
    r.mark("cabin", 6, 11)


def canopy(r):
    # Beds with curtains, a dressing table and flowers along the wall.
    for u, cloth, color in ((2, "pink", "white"), (6, "magenta", "pink"), (10, "purple", "purple")):
        for i in (u - 1, u + 1):
            for v in (1, 2):
                r.line(i, v, i, v, "cherry_fence", 1, 3)
        r.line(u - 1, 1, u + 1, 2, cloth + "_wool", 4, 4)
        r.bed(u, 2, "north", color)
    r.floor(3, 5, 9, 10, "pink_terracotta")
    r.floor(5, 6, 7, 9, "white_concrete")
    r.line(12, 5, 12, 8, "cherry_planks")
    r.line(12, 5, 12, 8, "light_blue_stained_glass", 2, 3)
    for v in (6, 7):
        r.seat(11, v, "west", "cherry_stairs")
    r.line(0, 4, 0, 11, "moss_block")
    for n, v in enumerate(range(4, 12)):
        r.item(0, v, ("allium", "lily_of_the_valley", "cornflower", "flowering_azalea")[n % 4], 2)
    r.item(6, 7, "cherry_slab")
    r.mark("canopy", 6, 10)


def lagoon(r):
    # Huts on a painted lagoon. A boardwalk joins them and a boat lies between.
    r.floor(0, 0, 26, 12, "light_blue_concrete")
    r.floor(0, 9, 26, 10, "birch_planks")
    for u in (2, 10, 16, 24):
        r.floor(u, 11, u, 13, "birch_planks")
    # Every builder had another idea of a hut.
    huts = (
        (3, 1, 5, "birch_fence", "hay_block", "cyan"),
        (9, 2, 4, "spruce_fence", "spruce_leaves", "pink"),
        (17, 1, 4, "dark_oak_fence", "red_wool", "yellow"),
        (23, 2, 6, "bamboo_planks", "bamboo_planks", "lime"),
    )
    for n, (c, v, far, post, thatch, color) in enumerate(huts):
        r.floor(c - 2, v, c + 2, far, "bamboo_planks")
        r.floor(c, far + 1, c, 8, "birch_planks")
        for u in (c - 2, c + 2):
            for k in (v, far):
                r.line(u, k, u, k, post, 1, 3)
        r.line(c - 2, v, c + 2, far, thatch, 4, 4)
        if n % 2 == 0:
            r.line(c - 1, v + 1, c + 1, far - 1, thatch, 5, 5)
        r.bed(c, v + 2, "north", color)
        side = c + 1 - n % 2 * 2
        r.item(side, v + 1, "stripped_oak_wood")
        r.item(side, v + 1, "lantern", 2)
    for u in (12, 14):
        r.line(u, 3, u, 6, "spruce_planks")
    r.items([(13, 2), (13, 7)], "spruce_planks")
    r.item(13, 4, "white_wool")
    for u, v in ((6, 7), (20, 7), (12, 8), (6, 12), (13, 12), (20, 12)):
        r.floor(u, v, u, v, "lime_terracotta")
    for u, v in ((5, 7), (14, 8), (21, 12)):
        r.floor(u, v, u, v, "orange_terracotta")
    r.mark("lagoon", 13, 10)


def twins(r):
    # One half mirrors the other, only the colour differs.
    r.floor(6, 0, 6, 11, "white_concrete")
    halves = ((-1, "west", "pink", "pink_terracotta"), (1, "east", "light_blue", "light_blue_concrete"))
    for side, toward, color, rug in halves:
        wall = 6 + 6 * side
        near = 6 + 5 * side
        far = 6 + 2 * side
        r.floor(min(near, far), 5, max(near, far), 9, rug)
        r.bed(near, 3, toward, color)
        r.item(wall, 2, P["desk"])
        r.item(wall, 2, "lantern", 2)
        r.line(wall, 6, wall, 9, "bookshelf", 1, 2)
        r.item(wall, 6, color + "_wool", 3)
        r.item(wall, 9, color + "_concrete", 3)
        # A bear of wool sits at the foot of the bed.
        r.line(near, 1, near, 1, color + "_wool", 1, 2)
        r.seat(6 + side, 7, toward)
        r.items([(6 + i * side, 0) for i in (2, 3, 4)], P["desk"])
        r.seat(6 + 3 * side, 1)
        for u in (2, 4):
            r.item(6 + u * side, 4, color + "_wool", 5)
    r.item(6, 7, "black_concrete")
    r.item(6, 4, "white_wool", 5)
    r.mark("twins", 6, 10)


def diver(r):
    # A yellow submarine on the sea floor with a berth at each end.
    r.floor(0, 0, 12, 11, "blue_concrete")
    r.a.ring(r.x + 2, r.z + 3, r.x + 10, r.z + 7, "yellow_concrete", r.y + 1, 3)
    r.line(3, 3, 9, 7, "yellow_concrete", 4, 4)
    r.line(5, 5, 7, 5, "yellow_concrete", 5, 5)
    for u in (4, 8):
        for v in (3, 7):
            r.item(u, v, "glass", 2)
    r.line(2, 5, 2, 5, "glass", 2, 2)
    r.items([(10, 4), (10, 5), (10, 6)], "glass", 2)
    r.clear(6, 7, 6, 7, 2)
    r.bed(4, 5, "west", "blue")
    r.bed(8, 5, "east", "cyan")
    r.item(6, 4, "iron_block")
    r.item(6, 4, "lantern", 2)
    r.line(1, 5, 1, 5, "iron_bars", 1, 3)
    r.items([(1, 4), (1, 6)], "iron_bars", 2)
    for u, v, high in ((0, 1, 4), (0, 9, 3), (2, 10, 2), (5, 0, 2), (11, 1, 1), (4, 1, 3)):
        r.line(u, v, u, v, "green_wool", 1, high)
    r.items([(8, 1), (12, 9)], "pink_wool")
    r.items([(9, 1), (0, 7)], "magenta_wool")
    r.item(11, 9, "orange_wool")
    for u, v in ((2, 1), (10, 9), (3, 9)):
        r.item(u, v, "orange_wool", 5)
    r.mark("diver", 6, 10)


def sleeper(r):
    # A night train. Three compartments with four berths each open on the corridor of the carriage.
    r.floor(0, 0, 26, 5, "red_terracotta")
    r.line(0, 6, 26, 6, "blue_concrete", 1, 5)
    r.line(0, 6, 26, 6, "yellow_concrete", 4, 4)
    for u in (9, 17):
        r.line(u, 0, u, 5, "birch_planks", 1, 5)
    for left, right, c in ((0, 8, 4), (10, 16, 13), (18, 26, 22)):
        for u, colors in ((left, ("red", "blue")), (right, ("blue", "red"))):
            r.loft(u, 3, "north", colors[0], ((u, 5), (u, 4)), "birch_planks", under=colors[1])
        r.clear(c, 6, c, 6, 3)
        for u in (c - 2, c + 2):
            r.line(u, 6, u, 6, "glass", 2, 3)
        r.line(c, 0, c, 1, "birch_planks")
        r.item(c, 0, "lantern", 2)
    r.floor(0, 7, 26, 7, "gold_block")
    r.item(18, 9, "iron_block")
    r.item(19, 9, "iron_block")
    r.item(18, 9, "cake", 2)
    r.item(19, 9, "brewing_stand", 2)
    r.items([(6, 9), (7, 9), (8, 10)], "spruce_planks")
    r.item(6, 9, "red_carpet", 2)
    r.mark("sleeper", 13, 11)


def kotatsu(r):
    # A quilt around the warm table, oranges on top and a stove with its firewood.
    r.floor(2, 2, 10, 10, "white_concrete")
    r.floor(3, 3, 9, 9, "red_terracotta")
    r.a.ring(r.x + 4, r.z + 4, r.x + 8, r.z + 8, "red_carpet", r.y + 1)
    r.line(5, 5, 7, 7, "spruce_planks")
    r.items([(5, 6), (6, 5), (6, 6)], "orange_carpet", 2)
    r.item(7, 7, "lantern", 2)
    for u, v, color in ((1, 2, "red"), (1, 9, "white"), (11, 3, "orange"), (11, 10, "brown")):
        r.bed(u, v, "west" if u == 1 else "east", color)
    r.item(6, 0, facing("furnace", "south"))
    r.line(6, 0, 6, 0, "polished_deepslate", 2, 5)
    r.line(3, 0, 4, 0, "spruce_log", 1, 2)
    r.line(8, 0, 10, 0, "spruce_log")
    r.line(12, 5, 12, 8, "bookshelf", 1, 2)
    r.line(0, 5, 0, 6, facing("barrel", "east"), 1, 2)
    r.mark("kotatsu", 6, 11)


def igloo(r):
    # A snow house with two beds. Penguins fish through a hole in the ice.
    r.floor(0, 0, 12, 11, "snow_block")
    for i, j, h in dome(4):
        r.item(6 + i, 5 + j, "snow_block", 1 + h)
    r.line(5, 10, 7, 10, "snow_block", 1, 3)
    r.clear(6, 9, 6, 10, 2)
    r.bed(4, 5, "north", "light_blue")
    r.bed(8, 5, "north", "white")
    r.item(6, 3, "lantern")
    r.floor(10, 0, 12, 0, "light_blue_concrete")
    r.floor(11, 1, 12, 1, "light_blue_concrete")
    for u, v in ((12, 3), (11, 2), (1, 10)):
        r.item(u, v, "white_wool")
        r.item(u, v, "black_wool", 2)
    r.item(0, 11, "white_wool")
    r.mark("igloo", 6, 11)


def stargazer(r):
    # Four beds form a star below a painted night sky. The Big Dipper shines from the floor.
    r.floor(0, 0, 12, 11, "blue_concrete")
    r.line(0, 0, 12, 12, "black_concrete", 5, 5)
    r.items([(1, 1), (5, 0), (10, 1), (8, 4), (3, 5), (12, 6), (0, 8), (9, 9), (4, 11), (11, 12)], LIGHT, 5)
    for u, v in ((1, 1), (2, 2), (3, 2), (4, 3), (4, 5), (1, 6), (1, 4)):
        r.floor(u, v, u, v, "gold_block")
    for u, v, toward, color in ((5, 7, "east", "blue"), (9, 7, "west", "purple")):
        r.bed(u, v, toward, color)
    r.bed(7, 9, "north", "light_blue")
    r.bed(7, 5, "south", "black")
    r.item(7, 7, "lantern")
    r.item(7, 2, "spruce_fence")
    r.line(7, 1, 7, 3, "polished_deepslate", 2, 2)
    r.item(7, 1, "glass", 2)
    for u, v, planet in ((2, 9, "orange_terracotta"), (11, 3, "red_concrete"), (2, 3, "yellow_concrete")):
        r.item(u, v, planet, 4)
    r.items([(1, 9), (3, 9)], "white_concrete", 4)
    r.line(12, 9, 12, 11, "bookshelf", 1, 2)
    r.mark("stargazer", 10, 11)


def exam(r):
    # Three high beds with a desk below each and too many books.
    for v, color in ((1, "white"), (5, "light_blue"), (9, "blue")):
        r.loft(11, v, "east", color, ((11, v + 2), (11, v + 1)))
        r.item(12, v, P["desk"])
        r.item(12, v, "lantern", 2)
        r.seat(11, v, "west")
        r.line(12, v + 1, 12, v + 2, "bookshelf", 1, 2)
    r.line(0, 1, 0, 11, "bookshelf")
    r.line(4, 4, 6, 7, P["desk"])
    for u, v, high in ((4, 4, 3), (6, 7, 2), (2, 1, 3), (3, 1, 2), (7, 1, 1), (2, 9, 2)):
        r.line(u, v, u, v, "bookshelf", 2 if v in (4, 7) else 1, high)
    r.items([(5, 5), (6, 5), (4, 6), (5, 7)], "white_carpet", 2)
    r.seat(3, 6, "west")
    r.seat(7, 5, "east")
    r.seat(5, 8)
    r.item(8, 9, "white_concrete")
    r.item(8, 9, "brewing_stand", 2)
    r.mark("exam", 4, 11)


def messy(r):
    # Nobody tidied up. The beds stand anywhere and the clothes lie everywhere.
    r.bed(1, 2, "west", "lime")
    r.bed(6, 5, "north", "orange")
    r.bed(11, 9, "north", "magenta")
    for color, places in (
        ("red", [(3, 1), (4, 6)]),
        ("blue", [(4, 3), (7, 8)]),
        ("yellow", [(8, 4)]),
        ("white", [(2, 5)]),
        ("orange", [(9, 6)]),
    ):
        r.items(places, color + "_carpet")
    heap = ("yellow", "white", "red", "light_blue", "gray")
    for (u, v), color in zip(((1, 8), (2, 8), (3, 8), (2, 9), (3, 9)), heap, strict=True):
        r.item(u, v, color + "_wool")
    r.item(2, 8, "pink_wool", 2)
    r.line(9, 0, 11, 0, P["desk"])
    r.item(9, 0, "bookshelf", 2)
    r.item(10, 0, "cake", 2)
    r.line(11, 0, 11, 0, "bookshelf", 2, 3)
    r.seat(10, 2, "east")
    r.seat(5, 9, "west")
    r.item(5, 9, facing(P["seat"], "north"), 2)
    r.line(12, 3, 12, 6, facing("barrel", "west"), 1, 2)
    r.items([(12, 3), (12, 5)], "magenta_wool", 3)
    r.item(12, 6, "pumpkin", 3)
    r.items([(0, 5), (0, 6)], "spruce_planks")
    r.item(0, 5, "spruce_planks", 2)
    r.item(8, 9, "jukebox")
    r.mark("messy", 6, 11)


def attic(r):
    # One wide mattress for five below the beams, old trunks and a toy train on its loop.
    for u in (2, 8, 13, 18, 24):
        r.line(u, 0, u, 12, "stripped_spruce_wood", 5, 5)
    r.line(8, 2, 18, 5, "white_wool")
    for u, color in ((9, "red"), (11, "white"), (13, "light_blue"), (15, "white"), (17, "green")):
        r.bed(u, 4, "north", color, 2)
    r.items([(8, 2), (18, 2)], "lantern", 2)
    for a, b in (((20, 2), (25, 2)), ((20, 9), (25, 9)), ((20, 2), (20, 9)), ((25, 2), (25, 9))):
        r.floor(*a, *b, "black_concrete")
    r.items([(20, 4), (20, 6)], "red_concrete")
    r.item(20, 5, "gold_block")
    r.item(20, 3, "polished_deepslate")
    r.line(22, 5, 23, 6, "moss_block")
    r.item(22, 5, "birch_planks", 2)
    r.item(22, 5, "red_wool", 3)
    r.items([(1, 2), (3, 2)], facing("chest", "south"))
    r.line(0, 5, 0, 8, "bookshelf", 1, 3)
    r.line(2, 6, 4, 8, "spruce_slab")
    # A rocking horse.
    r.items([(5, 4), (6, 4)], "stripped_oak_wood")
    r.item(6, 4, "white_wool", 2)
    r.line(9, 0, 17, 0, "red_wool")
    r.mark("attic", 13, 9)


BEDROOMS = {
    f.__name__: f
    for f in (
        reader,
        tailor,
        treehouse,
        camper,
        painter,
        musician,
        collector,
        futons,
        calligrapher,
        bonsai,
        swordsman,
        cabin,
        canopy,
        lagoon,
        twins,
        diver,
        sleeper,
        kotatsu,
        igloo,
        stargazer,
        exam,
        messy,
        attic,
    )
}
