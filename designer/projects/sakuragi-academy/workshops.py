"""Rooms for making, growing, talking and listening."""

from components.blocks import LIGHT, PITCH, facing

from .model import RISER, TRIM, P

# One letter for each floor block. The two rows of dots at the sides are open sea.
ATLAS = (
    ".......www....wwwww.wwww...",
    ".gggg.www..ggg.gggggggggg..",
    ".ggggggg..ggg.gggggggggg...",
    "..ggggg....gggsssggggg.g...",
    "...ggg....ssssssggggg..g...",
    "....g.....sssss..gg.g......",
    ".....ggg...ggg....g..gg....",
    ".....gggg..ggg.........g...",
    ".....ggg....gg......ggg....",
    ".....gg.....g.......sssg...",
    "......g..............gg....",
)
LAND = {".": "blue_concrete", "g": "green_concrete", "s": "smooth_sandstone", "w": "white_concrete"}


def woodshop(r):
    # Timber stands by the wall. Benches surround a boat under construction.
    r.floor(0, 0, 26, 11, "birch_planks")
    for u, wood, high in ((0, "oak_log", 4), (1, "birch_log", 3), (2, "spruce_log", 4), (3, "cherry_log", 2)):
        r.line(u, 0, u, 0, wood, 1, high)
    for u in (1, 20):
        for v in (4, 8):
            r.line(u, v, u + 4, v, "stripped_oak_wood")
            r.item(u + 1, v, "crafting_table")
            r.item(u + 4, v, facing("stonecutter", "south"), 2)
            r.seat(u + 2, v + 1)
    r.line(11, 6, 16, 6, "spruce_planks")
    for v in (5, 7):
        r.line(10, v, 16, v, "spruce_slab")
        r.line(11, v, 16, v, "spruce_planks")
        for u in (12, 14, 16):
            r.item(u, v, "spruce_fence", 2)
    r.item(10, 6, "spruce_planks")
    r.line(9, 6, 9, 6, "spruce_planks", 1, 2)
    r.line(13, 6, 13, 6, "stripped_spruce_wood", 2, 4)
    r.line(20, 0, 26, 0, facing("barrel", "south"), 1, 2)
    r.line(9, 0, 10, 0, "fletching_table")
    r.mark("woodshop", 13, 10)


def repairs(r):
    # Bicycles hang by the window. Tools and an anvil stand in reach.
    for u in (1, 4, 7):
        r.line(u, 0, u + 1, 0, "iron_bars", 1, 2)
        r.line(u, 1, u + 1, 1, "black_concrete")
    r.line(4, 5, 8, 6, "smooth_stone")
    r.item(5, 5, facing("anvil", "south"), 2)
    r.item(7, 6, "red_wool", 2)
    r.item(8, 5, "lantern", 2)
    r.line(0, 3, 0, 10, facing("barrel", "east"), 1, 2)
    r.line(10, 0, 11, 0, "smithing_table")
    r.item(12, 1, facing("blast_furnace", "west"))
    r.item(12, 3, "cauldron")
    r.line(12, 6, 12, 10, "iron_block")
    r.items([(12, 6), (12, 7)], "black_wool", 2)
    r.mark("repairs", 6, 10)


def models(r):
    # A miniature of the town. Streets, a river, a station and the school.
    r.line(2, 3, 10, 9, "green_concrete")
    r.line(2, 6, 10, 6, "smooth_stone")
    r.line(6, 3, 6, 9, "smooth_stone")
    r.line(8, 3, 8, 9, "light_blue_concrete")
    r.item(8, 6, "smooth_stone")
    r.line(3, 4, 4, 4, P["main"], 2, 2)
    r.item(4, 4, P["main"], 3)
    r.item(3, 8, TRIM, 2)
    r.items([(5, 8), (10, 4), (9, 8)], P["sakura"], 2)
    r.line(10, 7, 10, 8, "spruce_planks", 2, 2)
    r.item(10, 8, P["roof"], 3)
    r.item(5, 3, "white_concrete", 2)
    r.line(12, 1, 12, 11, "dark_oak_planks")
    for v in range(1, 11, 3):
        r.item(12, v, "glass", 2)
        r.item(12, v + 1, ("red_wool", "blue_wool", "yellow_wool", "white_wool")[v // 3], 2)
    r.line(0, 2, 0, 10, P["desk"])
    r.items([(0, 2), (0, 10)], "lantern", 2)
    for v in (4, 8):
        r.seat(1, v, "east")
    r.mark("models", 6, 11)


def canteen(r):
    # Lunch for the classes. Ranges under a hood, a pass and the serving trolleys.
    r.floor(0, 0, 26, 13, "polished_diorite")
    for u in range(4, 13):
        r.item(u, 0, facing("smoker" if u % 2 else "furnace", "south"))
    r.line(4, 0, 12, 1, "iron_block", 5, 5)
    r.line(15, 0, 25, 0, TRIM)
    for u in (16, 19, 22):
        r.item(u, 0, "cauldron")
    r.line(4, 5, 12, 5, "smooth_stone")
    r.items([(5, 5), (11, 5)], "pumpkin", 2)
    r.item(8, 5, "melon", 2)
    r.line(15, 4, 24, 5, "smooth_stone")
    for u in range(15, 25, 2):
        r.item(u, 4, "white_carpet", 2)
    r.items([(16, 5), (23, 5)], "cake", 2)
    for u in (5, 9, 19, 23):
        r.line(u, 9, u + 1, 9, "iron_block")
        r.item(u, 9, "cake", 2)
        r.item(u + 1, 9, "white_carpet", 2)
    r.line(0, 0, 0, 5, "hay_block")
    r.line(0, 0, 0, 2, "hay_block", 2, 2)
    r.line(0, 8, 0, 10, facing("barrel", "east"), 1, 3)
    r.line(26, 3, 26, 9, "iron_block")
    r.mark("canteen", 14, 8)


def nursery(r):
    # Beds under the glass roof, a tree in the middle and benches for potting.
    r.floor(0, 0, 26, 13, "stone_bricks")
    plants = ("fern", "azalea", "poppy", "flowering_azalea", "dandelion")
    for u in (1, 7, 16, 22):
        for v in (2, 7):
            r.line(u, v, u + 3, v + 2, "moss_block")
            for i in range(4):
                for k in range(3):
                    if (i + k) % 2 == 0:
                        r.item(u + i, v + k, plants[(u + i + k) % 5], 2)
    r.line(12, 4, 14, 6, "moss_block")
    r.line(13, 5, 13, 5, "oak_log", 2, 4)
    for i, k in ((-1, 0), (1, 0), (0, -1), (0, 1), (-1, 1), (1, -1)):
        r.item(13 + i, 5 + k, "oak_leaves", 4)
    r.line(12, 4, 14, 6, "oak_leaves", 5, 5)
    r.line(9, 0, 17, 0, "spruce_planks")
    r.items([(10, 0), (13, 0), (16, 0)], "azalea_leaves", 2)
    r.items([(0, 0), (26, 0)], "composter")
    r.line(0, 5, 0, 5, "cauldron")
    r.mark("nursery", 13, 9)


def specimens(r):
    # The skeleton of a dinosaur between cases of minerals and corals.
    r.floor(2, 4, 10, 8, "smooth_sandstone")
    r.line(3, 6, 8, 6, "bone_block", 3, 3)
    for u in (4, 7):
        r.line(u, 5, u, 5, "bone_block", 1, 3)
        r.line(u, 7, u, 7, "bone_block", 1, 3)
    r.line(9, 6, 9, 6, "bone_block", 3, 4)
    r.line(9, 6, 10, 6, "bone_block", 5, 5)
    r.item(2, 6, "bone_block", 2)
    r.line(2, 6, 2, 6, "bone_block", 3, 3)
    stones = ("amethyst_block", "oxidized_copper", "gold_block", "prismarine_bricks", "dead_brain_coral_block")
    r.line(1, 0, 10, 0, "dark_oak_planks")
    for n, u in enumerate(range(1, 11, 2)):
        r.item(u, 0, stones[n], 2)
        r.item(u + 1, 0, "glass", 2)
    r.line(0, 2, 0, 10, "bookshelf", 1, 2)
    for v in (3, 6, 9):
        r.item(0, v, stones[v // 3], 2)
    r.line(12, 2, 12, 10, facing("barrel", "west"))
    r.mark("specimens", 6, 10)


def lecture(r):
    # Six levels rise from the lectern to the doors on the second floor.
    r.a.clear(r.x, r.y + PITCH, r.z, r.x + 24, r.y + PITCH, r.z + 13)
    r.line(0, 1, 0, 12, "dark_oak_planks", 2, 9)
    r.line(0, 2, 0, 11, "green_concrete", 3, 5)
    r.line(0, 3, 0, 10, "white_concrete", 7, 9)
    r.line(3, 5, 3, 7, "dark_oak_planks")
    r.item(3, 6, facing("lectern", "west"))
    r.items([(0, 0), (0, 13)], LIGHT, 4)
    r.items([(7, 5), (7, 8)], "lantern", 2)
    for tier in range(PITCH + 1):
        u = 7 + 3 * tier
        end = min(u + 2, 26)
        if tier:
            r.line(u, 0, end, 11, "spruce_planks", 1, tier)
            r.line(u, 0, end, 11, RISER, tier, tier)
            for v in (6, 7):
                r.a.step(r.x + u, r.y + tier, r.z + v, "east", "spruce")
        if tier < PITCH:
            for v in (1, 2, 3, 4, 5, 8, 9, 10):
                r.item(u, v, P["desk"], tier + 1)
                r.seat(u + 1, v, "east", h=tier + 1)
        if tier > 1:
            r.line(u, 11, end - (tier == PITCH), 11, "dark_oak_fence", tier + 1, tier + 1)
    # The landing crosses the lower aisle to the upper corridor.
    r.line(25, 12, 26, 13, RISER, PITCH, PITCH)
    r.line(25, 12, 25, 13, "dark_oak_fence", PITCH + 1, PITCH + 1)
    r.mark("lecture", 5, 9)


def seminar(r):
    # Three tables between whiteboards, each for a group of its own.
    r.line(6, 0, 6, 4, "white_concrete", 1, 3)
    r.line(1, 7, 5, 7, "white_concrete", 1, 3)
    for u, v, color in ((3, 3, "yellow"), (9, 3, "light_blue"), (9, 9, "pink")):
        r.line(u, v, u + 1, v, "birch_planks")
        r.item(u, v, color + "_carpet", 2)
        for i in (0, 1):
            r.seat(u + i, v - 1, "north")
            r.seat(u + i, v + 1)
    r.line(0, 9, 0, 11, "bookshelf", 1, 2)
    r.item(12, 0, "azalea_leaves")
    r.mark("seminar", 5, 10)


def geography(r):
    # The world on the floor. Walk from one continent to the next.
    for v, row in enumerate(ATLAS, 1):
        for u, letter in enumerate(row):
            r.floor(u, v, u, v, LAND[letter])
    r.line(1, 0, 25, 0, "bookshelf")
    r.items([(5, 0), (13, 0), (21, 0)], "lantern", 2)
    r.items([(9, 0), (17, 0)], "cartography_table")
    for v in (9, 10):
        r.line(0, v, 0, v, "dark_oak_planks", 1, 2)
    r.mark("geography", 13, 12)


def court(r):
    # A practice court. Judges in the north, the public in the south.
    r.line(8, 1, 18, 1, "dark_oak_planks", 1, 3)
    r.line(9, 2, 17, 2, "dark_oak_planks", 1, 2)
    for u in (11, 13, 15):
        r.line(u, 1, u, 1, "red_wool", 4, 4)
    r.item(13, 2, "gold_block", 3)
    for u in (4, 20):
        r.line(u, 5, u + 2, 5, "dark_oak_planks")
        r.seat(u, 6, "south", "dark_oak_stairs")
        r.seat(u + 2, 6, "south", "dark_oak_stairs")
        r.item(u + 1, 5, "white_carpet", 2)
    r.line(12, 5, 14, 5, "dark_oak_fence")
    r.line(0, 8, 11, 8, "dark_oak_fence")
    r.line(15, 8, 26, 8, "dark_oak_fence")
    for v in (9, 11):
        for start in (4, 17):
            for u in range(start, start + 6):
                r.seat(u, v, "south", "dark_oak_stairs")
    r.line(0, 1, 0, 6, "bookshelf")
    r.line(26, 1, 26, 6, "bookshelf", 1, 3)
    r.mark("court", 13, 7)


def listening(r):
    # Soundproof booths with screens for films and languages.
    r.line(0, 0, 12, 0, "gray_wool", 1, 5)
    r.line(3, 0, 9, 0, "black_concrete", 2, 4)
    r.line(4, 0, 8, 0, "light_blue_concrete", 3, 4)
    for u in (1, 5, 9):
        for v in (3, 7):
            r.line(u, v, u + 2, v, "smooth_stone")
            r.item(u + 1, v, "black_concrete", 2)
            if u < 9:
                r.line(u + 3, v, u + 3, v + 1, "gray_wool", 1, 2)
            r.seat(u + 1, v + 1)
            r.item(u, v, "note_block", 2)
    r.items([(0, 0), (12, 0)], LIGHT, 5)
    r.mark("listening", 6, 11)


WORKSHOPS = {
    f.__name__: f
    for f in (
        woodshop,
        repairs,
        models,
        canteen,
        nursery,
        specimens,
        lecture,
        seminar,
        geography,
        court,
        listening,
    )
}
