"""Shared rooms of the four residences, for meals, baths, laundry and long evenings.

A long room is 27 blocks wide and has four doors at U = 2, 10, 16 and 24.
"""

from components.blocks import LIGHT, facing

from .fittings import crown, tatami
from .model import TRIM, P


def hearth(r):
    # Sofas around an open fire, tables for cards and the harvest on the shelf.
    r.line(26, 4, 26, 8, P["main"], 1, 5)
    r.line(26, 5, 26, 7, "polished_andesite", 1, 2)
    r.item(26, 6, facing("jack_o_lantern", "west"))
    r.floor(16, 1, 25, 11, "orange_terracotta")
    r.floor(18, 3, 24, 9, "red_terracotta")
    for v in range(4, 9):
        r.seat(18, v, "west", "dark_oak_stairs")
    for u in range(20, 24):
        r.seat(u, 2, "north", "dark_oak_stairs")
        r.seat(u, 10, "south", "dark_oak_stairs")
    r.line(21, 5, 22, 7, "cherry_slab")
    r.line(2, 0, 11, 0, "bookshelf")
    r.items([(2, 0), (5, 0), (11, 0)], "pumpkin", 2)
    r.items([(3, 0), (8, 0)], "lantern", 2)
    for u, v in ((4, 4), (10, 4), (7, 8)):
        r.line(u, v, u + 1, v + 1, "stripped_spruce_wood")
        r.item(u, v, "orange_carpet" if v == 4 else "yellow_carpet", 2)
        r.seat(u, v - 1, "north", "spruce_stairs")
        r.seat(u + 1, v + 2, "south", "spruce_stairs")
    r.line(0, 6, 0, 7, "hay_block", 1, 2)
    r.item(1, 6, "hay_block")
    r.item(1, 6, facing("carved_pumpkin", "east"), 2)
    r.mark("hearth", 13, 8)


def supper(r):
    # An open kitchen serves two long tables laid for the harvest.
    r.line(1, 0, 12, 0, TRIM)
    for u in (2, 3, 9):
        r.item(u, 0, facing("smoker", "south"))
    r.items([(5, 0), (6, 0)], "cauldron")
    r.line(12, 0, 12, 0, "iron_block", 1, 3)
    r.line(3, 3, 10, 3, TRIM)
    r.items([(3, 3), (8, 3)], "cake", 2)
    r.items([(4, 3), (10, 3)], "melon", 2)
    r.item(6, 3, "lantern", 2)
    r.line(0, 5, 0, 10, facing("barrel", "east"), 1, 2)
    r.items([(4, 7), (5, 7), (4, 8)], "hay_block")
    r.items([(6, 7), (5, 8)], "pumpkin")
    r.item(4, 7, "pumpkin", 2)
    for v in (3, 8):
        r.line(15, v, 24, v + 1, "spruce_planks")
        for u in range(15, 25):
            r.item(u, v + u % 2, "orange_carpet" if v == 3 else "red_carpet", 2)
        for u in range(15, 25, 2):
            r.seat(u, v - 1, "north", "spruce_stairs")
            r.seat(u + 1, v + 2, "south", "spruce_stairs")
        r.item(16, v + 1, "lantern", 2)
        r.item(21, v, "pumpkin", 2)
    r.mark("supper", 12, 10)


def jam(r):
    # Jars in every colour of autumn, two stoves and the fruit that is still to be cooked.
    fruit = ("red", "orange", "yellow", "magenta", "lime")
    for h in (1, 3, 5):
        r.line(12, 1, 12, 10, "spruce_planks", h, h)
    for n, (v, h) in enumerate((v, h) for v in range(1, 11) for h in (2, 4)):
        r.item(12, v, fruit[(n // 3 + h) % 5] + "_stained_glass", h)
    r.line(4, 4, 8, 4, P["main"])
    for u in (5, 7):
        r.item(u, 4, facing("smoker", "south"))
        r.item(u, 4, "cauldron", 2)
    r.line(4, 8, 7, 8, "birch_planks")
    r.items([(4, 8), (7, 8)], "red_stained_glass", 2)
    r.item(5, 8, "orange_stained_glass", 2)
    r.line(0, 1, 0, 8, facing("barrel", "east"))
    for n, v in enumerate(range(1, 9)):
        r.item(0, v, ("red_wool", "pumpkin", "yellow_wool", "melon")[n % 4], 2)
    r.items([(3, 0), (4, 0), (8, 0), (9, 0)], "pumpkin")
    r.mark("jam", 6, 11)


def autumn(r):
    # Three maples indoors. A path of stone winds between fallen leaves to the tea table.
    r.floor(0, 0, 26, 11, "moss_block")
    for u in range(27):
        for v in range(12):
            if (u * 7 + v * 11) % 9 == 0:
                r.floor(u, v, u, v, ("orange_terracotta", "red_terracotta", "gold_block")[(u + v) % 3])
    r.floor(0, 10, 26, 11, "smooth_stone")
    r.floor(9, 6, 10, 9, "smooth_stone")
    r.floor(17, 5, 18, 9, "smooth_stone")
    for u, v in ((4, 4), (13, 3), (22, 5)):
        for i, j, h, block in crown(3, 2):
            r.item(u + i, v + j, block, 4 + h)
        r.line(u, v, u, v, "oak_log", 1, 4)
        r.items([(u - 1, v), (u + 1, v), (u, v + 1)], "stripped_oak_wood")
    r.line(8, 3, 9, 4, "cherry_slab")
    r.items([(8, 2), (9, 5)], "red_carpet")
    for u in (12, 13, 14):
        r.seat(u, 8, "south", "spruce_stairs")
    r.items([(17, 1), (19, 8), (1, 9)], "lantern")
    r.items([(18, 2), (0, 8), (25, 9)], "pumpkin")
    r.mark("autumn", 13, 10)


def bathhouse(r):
    # A tub of cypress and a pool between rocks below a picture of the great mountain.
    # Coloured glass stands for the water, so nothing has to be filled by hand.
    r.floor(0, 0, 26, 13, "polished_andesite")
    r.line(2, 4, 11, 8, "light_blue_stained_glass")
    r.a.ring(r.x + 2, r.z + 4, r.x + 11, r.z + 8, "stripped_oak_wood", r.y + 1)
    for i in range(-5, 6):
        for j in range(-4, 5):
            size = i * i / 25 + j * j / 16
            if size <= 0.5:
                r.item(19 + i, 5 + j, "light_blue_stained_glass")
            elif size <= 1.05:
                r.item(19 + i, 5 + j, ("mossy_cobblestone", "andesite", "stone")[(i * 2 + j) % 3])
    r.item(23, 3, "stone", 2)
    r.item(23, 4, "spruce_leaves", 2)
    r.line(26, 1, 26, 11, "light_blue_concrete", 1, 5)
    for h, half in ((1, 5), (2, 3), (3, 2), (4, 1)):
        r.line(26, 6 - half, 26, 6 + half, "blue_concrete", h, h)
    r.line(26, 5, 26, 7, "white_concrete", 4, 4)
    r.item(26, 6, "white_concrete", 3)
    r.line(1, 0, 12, 0, TRIM)
    for u in (2, 5, 8, 11):
        r.item(u, 0, "cauldron")
        r.item(u, 1, "birch_slab")
    # Split curtains hang behind the outer doors.
    for u, color in ((1, "blue_wool"), (23, "red_wool")):
        r.line(u, 12, u + 2, 12, color, 4, 5)
    r.line(12, 11, 14, 11, "bamboo_planks")
    r.items([(12, 11), (14, 11)], "white_wool", 2)
    r.mark("bathhouse", 13, 9)


def banquet(r):
    # Cushions along two low tables on the mats. A scroll and branches fill the alcove.
    tatami(r, 26)
    r.line(0, 3, 0, 9, "cherry_planks")
    for v in (2, 10):
        r.line(0, v, 0, v, "dark_oak_planks", 1, 5)
    r.line(0, 3, 0, 9, "dark_oak_planks", 5, 5)
    r.line(0, 5, 0, 7, "white_wool", 2, 4)
    r.item(0, 6, "red_wool", 3)
    r.item(0, 4, "flowering_azalea_leaves", 2)
    r.item(0, 8, "lantern", 2)
    for v, color in ((3, "green"), (8, "red")):
        r.line(5, v, 22, v, "dark_oak_slab")
        for u in range(5, 23, 2):
            r.item(u, v - 1, color + "_carpet")
            r.item(u + 1, v + 1, color + "_carpet")
    r.items([(3, 2), (24, 2), (3, 9), (24, 9)], "lantern")
    for u in (3, 9, 17, 23):
        r.item(u, 0, "spruce_leaves")
    r.mark("banquet", 13, 6)


def karuta(r):
    # Two games of cards on the floor. The reader sits at the desk below the poems.
    tatami(r, 12)
    for v in (2, 7):
        for u in range(3, 10):
            for k in (v, v + 1):
                if (u + k) % 3:
                    r.item(u, k, "white_carpet")
        r.items([(4, v - 1), (8, v - 1), (4, v + 2), (8, v + 2)], "red_carpet" if v == 2 else "blue_carpet")
    poems = ("white_wool", "pink_wool", "white_wool", "yellow_wool", "white_wool", "light_blue_wool")
    for n, poem in enumerate(poems):
        r.line(0, 1 + 2 * n, 0, 1 + 2 * n, poem, 2, 4)
        r.item(0, 1 + 2 * n, "black_wool", 2 + n % 3)
    r.line(1, 5, 1, 6, "dark_oak_planks")
    r.item(1, 5, "lantern", 2)
    r.line(12, 6, 12, 7, TRIM, 1, 2)
    r.items([(12, 6), (12, 7)], "gold_block", 3)
    r.mark("karuta", 11, 11)


def zen(r):
    # Raked gravel flows around three islands of rock. Cushions wait on the veranda.
    for v in range(10):
        r.floor(0, v, 26, v, "white_concrete" if v % 2 else "polished_diorite")
    r.floor(0, 10, 26, 13, "dark_oak_planks")
    for c, k, high in ((5, 4, 3), (14, 3, 2), (21, 6, 2)):
        for i in range(-3, 4):
            for j in range(-3, 4):
                size = i * i + j * j
                if size <= 10:
                    ring = "polished_diorite" if 4 < size <= 8 else "white_concrete"
                    r.floor(c + i, k + j, c + i, k + j, "moss_block" if size <= 2 else ring)
        r.line(c, k, c, k, "andesite", 1, high)
        r.item(c + 1, k, "mossy_cobblestone")
        r.item(c, k - 1, "stone")
    r.line(24, 2, 24, 2, "spruce_log", 1, 3)
    r.line(23, 2, 25, 2, "spruce_leaves", 4, 4)
    r.line(24, 1, 24, 3, "spruce_leaves", 4, 4)
    r.item(9, 7, "stone_brick_wall")
    r.item(9, 7, "stone_bricks", 2)
    r.item(9, 7, "lantern", 3)
    for n, u in enumerate((3, 7, 11, 15, 19, 23)):
        r.item(u, 10, ("purple_carpet", "green_carpet")[n % 2])
    r.mark("zen", 13, 12)


def aquarium(r):
    # A tank along the whole wall and a round one with seats around it.
    r.floor(0, 0, 26, 11, "blue_concrete")
    for u in range(1, 24, 4):
        r.floor(u, (u * 5) % 9 + 1, u + 2, (u * 5) % 9 + 1, "light_blue_concrete")
    r.line(24, 0, 26, 11, "light_blue_stained_glass", 1, 5)
    r.line(24, 0, 26, 11, "smooth_sandstone")
    shoal = ("orange", "yellow", "magenta", "orange", "lime", "red")
    for (v, h), fish in zip(((1, 4), (3, 2), (4, 4), (6, 3), (8, 4), (10, 3)), shoal, strict=True):
        r.item(24, v, fish + "_wool", h)
    for v, high in ((2, 3), (5, 2), (7, 4), (9, 2)):
        r.line(25, v, 25, v, "green_wool", 2, high)
    for v in (1, 6, 10):
        r.line(26, v, 26, v, LIGHT, 3, 3)
    for h in range(1, 6):
        for i in range(-2, 3):
            for j in range(-2, 3):
                if i * i + j * j <= 5:
                    r.item(11 + i, 5 + j, "light_blue_stained_glass", h)
    r.line(11, 5, 11, 5, LIGHT, 2, 4)
    for i, j, h, fish in ((-2, 0, 2, "orange"), (2, 1, 3, "yellow"), (0, 2, 4, "pink"), (1, -2, 2, "white")):
        r.item(11 + i, 5 + j, fish + "_wool", h)
    for i in (-1, 0, 1):
        r.seat(11 + i, 9, "south", "cherry_stairs")
        r.seat(7, 5 + i, "west", "cherry_stairs")
        r.seat(15, 5 + i, "east", "cherry_stairs")
    for v in (3, 7):
        r.seat(20, v, "west", "cherry_stairs")
        r.seat(20, v + 1, "west", "cherry_stairs")
    r.line(1, 0, 5, 0, "cherry_planks")
    r.items([(1, 0), (4, 0)], "flowering_azalea_leaves", 2)
    r.item(3, 0, "lantern", 2)
    r.line(0, 6, 0, 7, "bookshelf", 1, 3)
    r.mark("aquarium", 17, 11)


def laundry(r):
    # A wall of machines, sheets on the line and a table to fold them on.
    r.floor(0, 0, 12, 11, "light_blue_concrete")
    for v in range(1, 11):
        shell = "white_concrete" if v % 2 else "iron_block"
        r.line(0, v, 0, v, shell, 1, 3)
        r.item(0, v, "cyan_stained_glass" if v % 2 else "white_stained_glass", 1 if v % 2 else 2)
    r.line(5, 4, 8, 5, "birch_planks")
    r.items([(5, 4), (8, 5)], "white_wool", 2)
    r.items([(6, 5)], "pink_wool", 2)
    r.items([(7, 4)], "purple_carpet", 2)
    r.line(3, 8, 11, 8, "iron_bars", 5, 5)
    for u, U, color in ((3, 4, "white"), (6, 6, "purple"), (8, 9, "light_blue"), (11, 11, "yellow")):
        r.line(u, 8, U, 8, color + "_wool", 3, 4)
    for v in (2, 4, 6):
        r.item(12, v, "cauldron")
        r.item(12, v + 1, TRIM)
    r.items([(3, 0), (4, 0), (8, 0)], "composter")
    r.items([(3, 0), (8, 0)], "white_wool", 2)
    r.mark("laundry", 6, 11)


def florist(r):
    # Flowers on rising steps, a wreath on the wall and a table to tie the bunches on.
    flowers = ("allium", "cornflower", "blue_orchid", "lily_of_the_valley", "poppy", "dandelion")
    r.line(1, 0, 11, 0, "spruce_planks")
    r.line(1, 0, 11, 0, "moss_block", 2, 2)
    r.line(1, 1, 11, 1, "moss_block")
    for u in range(1, 12):
        r.item(u, 0, flowers[u // 2], 3)
        r.item(u, 1, flowers[(u // 2 + 2) % 6], 2)
    r.line(0, 3, 0, 9, "dark_oak_planks", 1, 5)
    for i, j in ((-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, 1), (-1, 1), (1, -1)):
        r.item(0, 6 + i, "flowering_azalea_leaves" if i * j else "azalea_leaves", 3 + j)
    r.line(4, 5, 8, 6, "birch_planks")
    r.items([(4, 5), (7, 6)], "purple_carpet", 2)
    r.item(5, 6, "azalea_leaves", 2)
    r.item(8, 5, "lantern", 2)
    r.seat(5, 4, "north")
    r.seat(7, 7)
    r.items([(12, 9), (12, 11)], "composter")
    r.line(12, 6, 12, 7, "purple_wool", 1, 3)
    r.mark("florist", 6, 10)


def breakfast(r):
    # Round tables by the water. The buffet stands at the wall to the stairs.
    for u in range(27):
        for v in range(12):
            r.floor(u, v, u, v, "white_concrete" if (u + v) % 2 else "light_blue_concrete")
    r.line(0, 1, 0, 10, "birch_planks", 1, 2)
    r.line(2, 2, 2, 9, "birch_planks")
    r.items([(2, 2), (2, 6)], "cake", 2)
    r.items([(2, 3), (2, 8)], "melon", 2)
    r.item(2, 4, "brewing_stand", 2)
    r.item(2, 9, "lantern", 2)
    r.items([(0, 3), (0, 7)], "flowering_azalea_leaves", 3)
    cloths = ("purple", "white", "pink", "yellow", "blue")
    for (u, v), cloth in zip(((8, 3), (15, 4), (22, 3), (11, 8), (19, 9)), cloths, strict=True):
        r.item(u, v, "stripped_oak_wood")
        for i, j, back in ((-1, 0, "west"), (1, 0, "east"), (0, -1, "north"), (0, 1, "south")):
            r.item(u + i, v + j, "birch_planks")
            r.item(u + i, v + j, cloth + "_carpet", 2)
            r.seat(u + 2 * i, v + 2 * j, back)
        r.item(u, v, "lantern", 2)
    r.mark("breakfast", 6, 10)


def lodge(r):
    # A chimney of rough stone in the middle warms sofas on all four sides.
    r.floor(7, 0, 19, 11, "white_concrete")
    r.line(12, 4, 14, 6, "stone_bricks", 1, 5)
    for u, v, side in ((13, 4, "north"), (13, 6, "south"), (12, 5, "west"), (14, 5, "east")):
        r.item(u, v, facing("jack_o_lantern", side))
        r.item(u, v, "mossy_cobblestone", 4)
    for i in range(-2, 3):
        r.seat(13 + i, 1, "north", "spruce_stairs")
        r.seat(13 + i, 9, "south", "spruce_stairs")
        r.seat(8, 5 + i, "west", "spruce_stairs")
        r.seat(18, 5 + i, "east", "spruce_stairs")
    r.line(26, 1, 26, 11, "spruce_log", 1, 3)
    r.items([(26, 2), (26, 5), (26, 9)], "stripped_spruce_wood", 2)
    r.items([(26, 4), (26, 8)], "stripped_spruce_wood")
    r.line(22, 3, 23, 6, "stripped_spruce_wood")
    r.items([(22, 3), (23, 6)], "lantern", 2)
    for v in (3, 5):
        r.seat(21, v, "west", "spruce_stairs")
        r.seat(24, v + 1, "east", "spruce_stairs")
    r.line(1, 0, 5, 0, facing("barrel", "south"))
    r.items([(1, 0), (4, 0)], "white_wool", 2)
    r.line(2, 4, 4, 7, "bookshelf")
    r.line(2, 4, 4, 7, "white_carpet", 2, 2)
    r.items([(3, 5), (3, 6)], "red_carpet", 2)
    r.mark("lodge", 13, 11)


def skis(r):
    # Skis in pairs along the wall, sledges on the floor and one ski on the waxing bench.
    r.line(0, 1, 0, 11, "spruce_planks", 1, 5)
    for v, color in ((1, "red"), (4, "blue"), (7, "yellow"), (10, "lime")):
        r.line(1, v, 1, v + 1, color + "_concrete", 1, 4)
    r.line(4, 6, 8, 6, "spruce_planks")
    r.line(4, 6, 8, 6, "orange_carpet", 2, 2)
    r.items([(4, 9), (8, 9)], "cauldron")
    for v, color in ((2, "red"), (4, "light_blue")):
        r.line(5, v, 7, v, color + "_wool")
        r.item(8, v, "spruce_fence")
    r.line(12, 1, 12, 10, facing("barrel", "west"), 1, 2)
    for v in (1, 2, 5, 6, 9, 10):
        r.item(12, v, "black_wool" if v < 9 else "brown_wool", 3)
    r.line(3, 0, 9, 0, "spruce_slab")
    r.mark("skis", 6, 11)


def mailroom(r):
    # A pigeonhole for everyone, a red letter box and parcels that nobody has fetched yet.
    r.line(0, 1, 0, 10, facing("barrel", "east"), 1, 4)
    r.line(4, 4, 4, 9, "dark_oak_planks")
    r.item(4, 5, "white_carpet", 2)
    r.item(4, 7, "lantern", 2)
    r.seat(5, 5, "east")
    parcels = ("spruce_planks", "brown_wool", "oak_planks", "white_wool", "birch_planks")
    piles = ((8, 0, 1), (9, 0, 2), (10, 0, 3), (11, 0, 2), (9, 1, 1), (10, 1, 2), (11, 1, 1), (11, 2, 1))
    for n, (u, v, high) in enumerate(piles):
        for h in range(1, high + 1):
            r.item(u, v, parcels[(n + h) % 5], h)
        r.item(u, v, ("red_carpet", "blue_carpet", "yellow_carpet")[n % 3], high + 1)
    r.line(12, 6, 12, 7, "red_concrete", 1, 2)
    r.item(12, 6, "black_concrete", 2)
    r.items([(8, 8), (9, 8), (8, 9)], "brown_wool")
    r.item(8, 8, "white_wool", 2)
    r.mark("mailroom", 6, 11)


def cocoa(r):
    # A bar for hot chocolate with a cup that is big enough to bathe in.
    r.line(2, 0, 9, 0, "spruce_planks")
    r.items([(3, 0), (5, 0)], "cauldron")
    r.item(7, 0, facing("smoker", "south"))
    r.line(2, 3, 9, 3, "dark_oak_planks")
    r.items([(3, 3), (6, 3)], "cake", 2)
    r.item(8, 3, "lantern", 2)
    for u in (2, 4, 6, 8):
        r.seat(u, 4, "south", "dark_oak_stairs")
    r.line(0, 2, 0, 9, "black_concrete", 2, 4)
    r.items([(0, 3), (0, 4), (0, 6), (0, 7)], "white_wool", 4)
    r.item(0, 3, "brown_wool", 3)
    r.item(0, 6, "pink_wool", 3)
    r.item(0, 7, "white_wool", 2)
    # The cup with its handle, chocolate and two marshmallows.
    r.line(8, 7, 11, 10, TRIM, 1, 2)
    r.line(9, 8, 10, 9, "brown_terracotta", 1, 2)
    r.items([(9, 8), (10, 9)], "white_wool", 3)
    r.items([(7, 8), (7, 9)], TRIM, 2)
    r.items([(3, 8)], "stripped_spruce_wood")
    r.item(3, 8, "red_carpet", 2)
    r.seat(2, 8, "west", "dark_oak_stairs")
    r.seat(4, 8, "east", "dark_oak_stairs")
    r.mark("cocoa", 5, 11)


def snowball(r):
    # Two forts of snow face each other. Neither side will tidy up the snowman between them.
    r.floor(0, 0, 26, 12, "snow_block")
    for wall, back, flag in ((6, 5, "red"), (20, 21, "blue")):
        r.line(wall, 1, wall, 10, "snow_block", 1, 2)
        for v in range(1, 11, 2):
            r.item(wall, v, "snow_block", 3)
        for v in (1, 10):
            r.line(min(wall, back) - (wall < 13), v, max(wall, back) + (wall > 13), v, "snow_block", 1, 2)
        far = wall - 3 if wall < 13 else wall + 3
        r.line(far, 5, far, 5, "spruce_fence", 1, 4)
        r.line(far, 6, far, 7, flag + "_wool", 3, 4)
        r.items([(far, 8), (far, 9)], "white_wool")
        r.item(far, 8, "white_wool", 2)
    r.line(13, 5, 13, 5, "snow_block", 1, 3)
    r.item(13, 5, "black_wool", 4)
    r.items([(12, 5), (14, 5)], "spruce_fence", 2)
    r.line(10, 2, 11, 2, "snow_block", 1, 2)
    r.line(15, 9, 16, 9, "snow_block", 1, 2)
    r.items([(9, 7), (17, 3), (12, 9), (15, 3)], "white_wool")
    r.mark("snowball", 13, 10)


COMMONS = {
    f.__name__: f
    for f in (
        hearth,
        supper,
        jam,
        autumn,
        bathhouse,
        banquet,
        karuta,
        zen,
        aquarium,
        laundry,
        florist,
        breakfast,
        lodge,
        skis,
        mailroom,
        cocoa,
        snowball,
    )
}
