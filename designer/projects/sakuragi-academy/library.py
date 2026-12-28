"""The central library. A cherry tree grows through the hall, and every floor has reading places of its own kind."""

from components.blocks import LIGHT, between, facing, stairs

from .fittings import WOOLS
from .halls import shell
from .model import ROOF, TRIM, WOOD, P, Part
from .signs import plate

DARK = "dark_oak_planks"
SHELF = "bookshelf"
X, Z = 250, 100
COVERS = ("red", "yellow", "light_blue", "lime", "magenta", "orange", "white", "purple")


def zone(a, label, x, y, z, side, spot):
    """The sign of a part of the library and a place in front of it that must be in reach."""
    plate(a, x, y, z, side, "room." + label)
    a.marker(label, spot[0], y // 6 * 6, spot[1])


def leaves(a, x, y, z, radius):
    for i in between(-radius, radius):
        for j in between(-radius, radius):
            for h in between(-2, 2):
                if i * i + j * j + 3 * h * h <= radius * radius + 1 and (x + i, y + h, z + j) not in a.blocks:
                    a.put(x + i, y + h, z + j, P["sakura"])


def tree(a):
    """It rises from a bench on the ground floor to the glass roof."""
    log = "cherry_log"
    a.ring(X - 3, Z - 3, X + 3, Z + 3, TRIM, 1)
    a.tile(X - 2, Z - 2, X + 2, Z + 2, "moss_block", 1)
    for d, side in ((-4, "south"), (4, "north")):
        a.tile(X - 3, Z + d, X + 3, Z + d, stairs("cherry", side), 1)
    for d, side in ((-4, "east"), (4, "west")):
        a.tile(X + d, Z - 3, X + d, Z + 3, stairs("cherry", side), 1)
    for i in (-3, 3):
        for j in (-3, 3):
            a.put(X + i, 2, Z + j, "lantern")
    a.box(X, 1, Z, X, 15, Z, log)
    for i, j, high in ((1, 0, 7), (-1, 0, 6), (0, 1, 8), (0, -1, 5)):
        a.box(X + i, 1, Z + j, X + i, high, Z + j, log)
    crowns = ((-8, -4, 11, 5), (8, 4, 12, 5), (7, -5, 14, 4), (-7, 5, 14, 4), (0, 0, 15, 5))
    for i, j, h, radius in crowns:
        a.tile(min(X, X + i), Z, max(X, X + i), Z, log, h - 1)
        a.tile(X + i, min(Z, Z + j), X + i, max(Z, Z + j), log, h - 1)
        a.put(X + i, h, Z + j, LIGHT)
    for i, j, h, radius in crowns:
        leaves(a, X + i, h, Z + j, radius)


def directory(a):
    """What is on which floor, for those who come in from the south."""
    a.box(X - 3, 2, Z + 10, X + 3, 3, Z + 10, DARK)
    for u in (X - 3, X + 3):
        a.put(u, 1, Z + 10, DARK)
        a.put(u, 4, Z + 10, "lantern")
    for n, u in enumerate((X - 2, X, X + 2), 1):
        plate(a, u, 3, Z + 11, "south", f"sign.library-{n}")


def counter(a):
    """Books are lent to the west of the entrance."""
    a.ring(233, 115, 243, 121, DARK, 1)
    a.clear(233, 1, 118, 233, 1, 119)
    for u in (233, 243):
        a.box(u, 2, 115, u, 4, 115, DARK)
    a.tile(233, 115, 243, 115, DARK, 5)
    for u, item in ((235, "black_concrete"), (238, "red_carpet"), (241, "black_concrete")):
        a.put(u, 2, 115, item)
        a.put(u, 1, 117, stairs("birch", "south"))
    for u in (237, 238, 239):
        a.put(u, 1, 120, facing("barrel", "north"))
    a.put(243, 2, 118, SHELF)
    a.put(243, 2, 120, "lantern")
    a.put(238, 4, 115, LIGHT)
    zone(a, "counter", 244, 3, 115, "east", (246, 115))
    plate(a, 238, 5, 114, "north", "room.counter")


def novelties(a):
    """The new books lie on a stepped table to the east of the entrance."""
    a.tile(259, 116, 267, 120, DARK, 1)
    a.tile(261, 117, 265, 119, SHELF, 2)
    a.tile(262, 118, 264, 118, SHELF, 3)
    a.put(263, 4, 118, "lantern")
    for i, u in enumerate(range(259, 268)):
        a.put(u, 2, 116, COVERS[i % 8] + "_carpet")
        a.put(u, 2, 120, COVERS[(i + 3) % 8] + "_carpet")
    zone(a, "novelties", 262, 3, 117, "north", (263, 114))
    plate(a, 264, 3, 119, "south", "room.novelties")


def nursery(a):
    """Children read in the belly of a whale. A caterpillar guards the other books."""
    for u in between(219, 234):
        for k in between(78, 111):
            shore = 97 + (u % 7 > 3) + (u % 5 > 2)
            a.put(u, 0, k, "light_blue_concrete" if k < shore else "smooth_sandstone")
    for u in (221, 226, 231):
        for k in (81, 88, 95):
            a.put(u, 0, k, LIGHT)
    # The whale swims to the hall with an open mouth.
    for i in between(-6, 6):
        for j in between(-4, 4):
            for h in between(1, 4):
                r = i * i / 38 + j * j / 17 + (h - 1) ** 2 / 14
                inside = i * i / 24 + j * j / 9 + (h - 1) ** 2 / 7
                if r <= 1 < inside:
                    a.put(226 + i, h, 88 + j, "white_wool" if h == 1 else "blue_wool")
    a.clear(230, 1, 87, 232, 2, 89)
    a.box(231, 3, 86, 231, 3, 90, "blue_wool")
    for j in (-4, 4):
        a.put(228, 2, 88 + j, "black_wool")
    a.put(226, 4, 88, LIGHT)
    a.put(226, 5, 88, "light_blue_stained_glass")
    for k in (86, 87, 89, 90):
        a.put(219, 1 + (k % 2 == 0), k, "blue_wool")
        a.put(219, 1, k, "blue_wool")
    a.put(224, 1, 86, SHELF)
    a.put(224, 1, 90, SHELF)
    a.put(226, 1, 88, "yellow_carpet")
    # Low shelves with bright lids behind the whale.
    for i, u in enumerate(range(221, 233, 2)):
        a.tile(u, 79, u + 1, 79, SHELF, 1)
        a.tile(u, 79, u + 1, 79, COVERS[i] + "_carpet", 2)
    for i, (u, k) in enumerate(((222, 82), (225, 81), (228, 82), (231, 81), (223, 94), (229, 94))):
        a.put(u, 1, k, COVERS[(i + 2) % 8] + "_carpet")
    for i, u in enumerate(range(220, 231, 2)):
        a.box(u, 1, 103, u + 1, 1 + i % 2, 103, ("lime_wool", "green_wool")[i % 2])
        a.tile(u, 104, u + 1, 104, SHELF, 1)
    a.box(232, 1, 102, 233, 3, 104, "red_wool")
    for k in (102, 104):
        a.put(233, 3, k, "white_wool")
        a.put(232, 4, k, "yellow_wool")
    for i, (u, k) in enumerate(((221, 100), (224, 99), (228, 100), (222, 107), (226, 108), (230, 107))):
        a.put(u, 1, k, ("red_wool", "orange_wool", "pink_wool")[i % 3])
    zone(a, "picturebooks", 234, 2, 103, "east", (234, 99))
    plate(a, 232, 3, 88, "east", "room.whale")


def periodicals(a):
    """Newspapers on two long tables, bright magazines on a wall and sofas to read them."""
    rows = ("ryswbg", "gowrys", "bpyogr")
    for h, row in enumerate(rows, 1):
        for i, letter in enumerate(row):
            for u, block in ((268 + 2 * i, WOOLS[letter]), (269 + 2 * i, SHELF)):
                a.box(u, h, 95, u, h, 95, block)
    a.tile(268, 95, 279, 95, DARK, 4)
    a.put(270, 5, 95, "lantern")
    a.put(277, 5, 95, "lantern")
    a.tile(268, 80, 272, 81, "birch_planks", 1)
    a.tile(275, 80, 279, 81, "birch_planks", 1)
    for u in (268, 270, 272, 276, 278):
        a.put(u, 2, 80 + u % 4 // 2, "white_carpet" if u % 4 else "black_carpet")
        a.put(u, 1, 79, stairs("spruce", "north"))
        a.put(u, 1, 82, stairs("spruce", "south"))
    a.tile(270, 87, 277, 91, "red_carpet", 1)
    for k, side in ((86, "north"), (92, "south")):
        a.tile(271, k, 276, k, stairs("dark_oak", side), 1)
    a.tile(272, 88, 275, 90, DARK, 1)
    a.put(273, 2, 89, "white_carpet")
    a.put(274, 2, 88, "lantern")
    for i, (u, k) in enumerate(((268, 99), (278, 101), (269, 106), (277, 107))):
        a.put(u, 1, k, stairs(("birch", "spruce", "cherry", "dark_oak")[i], "west" if u < 273 else "east"))
        a.put(u, 1, k + 1, "dark_oak_slab")
    a.ring(272, 102, 274, 104, TRIM, 1)
    a.put(273, 1, 103, "moss_block")
    a.put(273, 2, 103, "azalea")
    zone(a, "periodicals", 267, 3, 95, "west", (266, 97))


def catalogue(a):
    """Screens to look for a book and a chest of cards for those who like it the old way."""
    for i, u in enumerate((237, 241, 245)):
        a.tile(u - 1, 80, u + 1, 80, "birch_planks", 1)
        a.put(u, 2, 80, "black_concrete")
        a.put(u + 1, 2, 80, ("white_carpet", "lantern", "yellow_carpet")[i])
        a.put(u, 1, 81, stairs("birch", "south"))
    for u in between(236, 239):
        a.box(u, 1, 85, u, 2, 85, facing("barrel", "south"))
    a.tile(236, 85, 239, 85, DARK, 3)
    zone(a, "catalogue", 240, 3, 85, "east", (241, 85))


def listening(a):
    """Three booths for music and films, each in another colour."""
    for i, color in enumerate(("red", "yellow", "purple")):
        u = 254 + 4 * i
        a.box(u, 1, 78, u, 3, 81, color + "_stained_glass")
        a.box(u, 4, 78, u + 3, 4, 78, DARK)
        a.put(u + 2, 1, 78, ("jukebox", "note_block", "black_concrete")[i])
        a.put(u + 2, 2, 78, ("note_block", "black_concrete", "light_blue_stained_glass")[i])
        a.put(u + 2, 1, 81, stairs("dark_oak", "south"))
    a.box(266, 1, 78, 266, 4, 81, DARK)
    zone(a, "listening", 266, 3, 82, "south", (264, 84))


def ground(a):
    tree(a)
    directory(a)
    counter(a)
    novelties(a)
    nursery(a)
    periodicals(a)
    catalogue(a)
    listening(a)
    for i, (u, k) in enumerate(((239, 92), (257, 92), (239, 107), (257, 107))):
        wood = ("birch", "spruce", "dark_oak", "oak")[i]
        a.tile(u, k, u + 4, k + 1, wood + "_planks", 1)
        for d in (0, 2, 4):
            a.put(u + d, 1, k - 1, stairs(wood, "north"))
            a.put(u + d, 1, k + 2, stairs(wood, "south"))
        a.put(u + 1 + i % 2, 2, k, "lantern")
        a.put(u + 3, 2, k + 1, COVERS[i] + "_carpet")


def sciences(a, y):
    """Eight shelves, each with something of its subject on top."""
    subjects = (
        ("mathematics", "quartz_pillar", 3),
        ("physics", "iron_block", 2),
        ("chemistry", "lime_stained_glass", 3),
        ("astronomy", "gold_block", 3),
        ("geology", "amethyst_block", 2),
        ("biology", "azalea_leaves", 3),
        ("medicine", "bone_block", 2),
        ("engineering", "oxidized_copper", 3),
    )
    for n, (subject, thing, high) in enumerate(subjects):
        k = 79 + 4 * n
        west = 221 + n % 3
        a.box(west, y + 1, k, 231, y + high, k, SHELF)
        a.put(230 - 2 * (n % 2), y + high + 1, k, thing)
        a.put(west + 1 + n % 2, y + high + 1, k, "lantern")
        if n % 3:
            a.put(west - 1, y + 1, k, stairs("spruce", "east"))
        plate(a, 232, y + 2, k, "east", "sign." + subject)
    zone(a, "sciencebooks", 232, y + 3, 91, "east", (233, 93))


def novels(a, y):
    """Shelves in two circles around an armchair."""
    x, z = 275, 91
    for i in between(-6, 6):
        for j in between(-6, 6):
            d = i * i + j * j
            if 26 <= d < 38 and min(abs(i), abs(j)) > 1:
                a.box(x + i, y + 1, z + j, x + i, y + 3, z + j, SHELF)
            if 8 <= d < 14 and min(abs(i), abs(j)):
                a.box(x + i, y + 1, z + j, x + i, y + 2, z + j, SHELF)
            if d < 8:
                a.put(x + i, y + 1, z + j, "red_carpet")
    a.put(x, y + 1, z, stairs("dark_oak", "north"))
    a.put(x + 1, y + 1, z, "dark_oak_slab")
    for i in (-4, 4):
        for j in (-4, 4):
            a.put(x + i, y + 4, z + j, "lantern")
    for i, subject in ((-2, "fiction"), (2, "poetry")):
        plate(a, x + i, y + 2, z + 6, "south", "sign." + subject)
    # Seats in the windows, with the thickest volumes between them.
    for k in (102, 107, 111):
        a.box(278, y + 1, k, 280, y + 2, k, SHELF)
        a.put(279, y + 3, k, "lantern")
    for k in (104, 109):
        a.tile(280, k, 280, k + 1, stairs("cherry", "east"), y + 1)
    a.box(270, y + 1, 101, 270, y + 3, 105, SHELF)
    zone(a, "novels", 269, y + 3, 103, "west", (267, 103))


def maps(a, y):
    """The earth on its stand between two tables with charts."""
    for i in between(-2, 2):
        for j in between(-2, 2):
            for h in between(-2, 2):
                if i * i + j * j + h * h <= 5:
                    land = (i * 5 + j * 3 + h * 2) % 7 < 3
                    a.put(X + i, y + 3 + h, 81 + j, "green_wool" if land else "light_blue_wool")
    a.tile(X - 1, 80, X + 1, 82, DARK, y + 1)
    charts = {
        240: ("bbglbb", "bgglgb", "bbyybb"),
        255: ("yyosyy", "yosssy", "glssyy"),
    }
    for u, rows in charts.items():
        a.tile(u, 80, u + 5, 82, "birch_planks", y + 1)
        for j, row in enumerate(rows):
            for i, letter in enumerate(row):
                a.put(u + i, y + 2, 80 + j, WOOLS[letter].replace("_wool", "_carpet"))
        for d in (1, 4):
            a.put(u + d, y + 1, 83, stairs("birch", "south"))
    for u in (237, 263):
        a.box(u, y + 1, 79, u, y + 4, 79, facing("barrel", "south"))
        a.put(u, y + 5, 79, DARK)
    a.put(X, y + 1, 83, DARK)
    zone(a, "maps", X, y + 1, 84, "south", (X, 86))


def carrels(a, y):
    """Quiet desks with a wall on both sides. Nobody has left one as it was."""
    left = ("lantern", "white_carpet", "purple_candle", "cake", "yellow_carpet", "azalea", "red_candle", "bookshelf")
    for n, u in enumerate(range(233, 266, 4)):
        for row, (k, side) in enumerate(((117, "south"), (121, "north"))):
            if abs(u + 2 - X) < 4:
                continue
            back = k + (2 if side == "south" else -2)
            thing = left[(n + 3 * row) % 8]
            a.tile(u + 1, k, u + 3, k, "birch_planks", y + 1)
            a.put(u + 1 + (n + row) % 3, y + 2, k, thing if thing != "azalea" else "azalea_leaves")
            a.put(u + 2, y + 1, (k + back) // 2, stairs(("birch", "cherry", "spruce")[(n + row) % 3], side))
            a.box(u, y + 1, k, u, y + 2, k, "smooth_quartz")
    for k in (117, 121):
        a.box(X - 5, y + 1, k, X - 5, y + 2, k, "smooth_quartz")
        a.box(269, y + 1, k, 269, y + 2, k, "smooth_quartz")
    a.ring(X - 2, 118, X + 2, 120, DARK, y + 1)
    a.put(X, y + 1, 119, DARK)
    a.box(X, y + 2, 119, X, y + 3, 119, DARK)
    a.put(X, y + 4, 119, "lantern")
    zone(a, "carrels", X, y + 3, 118, "north", (X, 115))


def treasury(a, y):
    """Old books behind bars, and behind the last shelf a room that is on no plan."""
    a.tile(219, 78, 231, 110, DARK, y)
    for u in (222, 227):
        for k in (81, 88, 95, 102, 109):
            a.put(u, y, k, LIGHT)
    a.box(231, y + 1, 78, 231, y + 5, 110, "iron_bars")
    for k in (78, 84, 90, 96, 100, 105, 110):
        a.box(231, y + 1, k, 231, y + 5, k, DARK)
    for k in (77, 110):
        a.box(219, y + 1, k, 231, y + 5, k, DARK)
    a.clear(231, y + 1, 97, 231, y + 3, 99)
    # One shelf is missing in the corner, where another shelf hides the gap.
    a.box(219, y + 1, 84, 230, y + 5, 84, SHELF)
    a.clear(220, y + 1, 84, 220, y + 2, 84)
    a.box(221, y + 1, 85, 221, y + 4, 87, SHELF)
    a.tile(224, 80, 226, 82, "purple_carpet", y + 1)
    a.put(225, y + 1, 81, "enchanting_table")
    for u, k in ((222, 79), (228, 79), (223, 83), (228, 83)):
        a.box(u, y + 1, k, u, y + 2, k, SHELF)
        a.put(u, y + 3, k, "purple_candle")
    a.put(230, y + 1, 79, facing("chest", "south"))
    a.put(229, y + 4, 83, "cobweb")
    zone(a, "secret", 225, y + 3, 83, "north", (225, 83))
    for n, k in enumerate((88, 92, 102, 106)):
        west = 220 + n % 2
        a.box(west, y + 1, k, 226 + n % 3, y + 4 + n % 2, k, SHELF)
        a.put(west + 2, y + 1, k + 1, "cobweb")
    a.tile(222, 97, 227, 98, "spruce_planks", y + 1)
    for u, item in ((223, "red_candle"), (225, "white_carpet"), (227, "red_candle")):
        a.put(u, y + 2, 97, item)
    for u in (224, 226):
        a.put(u, y + 1, 96, stairs("spruce", "north"))
    for k in (90, 94, 104):
        a.put(229, y + 1, k, facing("lectern", "east"))
    zone(a, "oldbooks", 232, y + 3, 100, "east", (233, 98))


def fireside(a, y):
    """Armchairs before a fire of brick, a game of chess and a bear that no longer minds."""
    brick = P["main"]
    a.box(272, y + 1, 78, 279, y + 5, 80, brick)
    a.clear(274, y + 1, 79, 277, y + 3, 80)
    a.tile(274, 79, 277, 79, "polished_blackstone", y + 1)
    a.tile(274, 79, 277, 79, "orange_stained_glass", y + 2)
    a.tile(274, 78, 277, 78, LIGHT, y + 2)
    a.tile(272, 81, 279, 81, DARK, y + 4)
    a.put(273, y + 5, 81, "lantern")
    a.put(278, y + 5, 81, "red_candle")
    bear = ("n.nnn.n", ".nnnnn.", ".nnnnn.", "n.nnn.n", "..nnn..", "...n...")
    for j, row in enumerate(bear):
        for i, letter in enumerate(row):
            if letter != ".":
                a.put(272 + i, y + 1, 84 + j, "brown_carpet")
    for u, k, side, wood in ((270, 84, "west", "cherry"), (270, 88, "west", "dark_oak"), (281, 85, "east", "spruce")):
        a.tile(u, k, u, k + 1, stairs(wood, side), y + 1)
        a.put(u, y + 1, k + 2, "dark_oak_slab")
    a.put(270, y + 1, 91, DARK)
    a.put(270, y + 2, 91, "lantern")
    for i in between(0, 3):
        for j in between(0, 3):
            a.put(274 + i, y + 1, 95 + j, ("white_concrete", "black_concrete")[(i + j) % 2])
    for i, j, piece in ((0, 0, "white_candle"), (2, 1, "white_candle"), (1, 2, "red_candle"), (3, 3, "red_candle")):
        a.put(274 + i, y + 2, 95 + j, piece)
    a.put(272, y + 1, 96, stairs("birch", "west"))
    a.put(279, y + 1, 97, stairs("birch", "east"))
    a.box(270, y + 1, 103, 281, y + 3, 103, SHELF)
    a.clear(275, y + 1, 103, 276, y + 3, 103)
    a.tile(270, 103, 281, 103, DARK, y + 4)
    for u in (272, 279):
        a.put(u, y + 5, 103, "lantern")
    a.tile(271, 106, 279, 108, "green_carpet", y + 1)
    for u in (271, 278):
        a.tile(u, 110, u + 1, 110, stairs("dark_oak", "south"), y + 1)
    zone(a, "fireside", 269, y + 3, 103, "west", (267, 103))


def arts(a, y):
    """A grand piano, scores and three paintings on their easels."""
    black = "black_concrete"
    a.tile(246, 80, 251, 82, black, y + 2)
    a.tile(247, 79, 250, 79, black, y + 2)
    a.tile(246, 83, 251, 83, "smooth_quartz", y + 2)
    for u in (247, 249, 251):
        a.put(u, y + 3, 83, "black_carpet")
    for u, k in ((246, 83), (251, 83), (248, 79)):
        a.put(u, y + 1, k, black)
    a.box(246, y + 3, 80, 246, y + 4, 82, black)
    a.put(249, y + 1, 85, stairs("dark_oak", "south"))
    pictures = {
        237: ("sss", "wgw", "ggg"),
        256: ("kyk", "bkb", "bbb"),
        261: ("wrw", "rrr", "wgw"),
    }
    for u, rows in pictures.items():
        for h, row in enumerate(rows):
            for i, letter in enumerate(row):
                a.put(u + i, y + 4 - h, 81, WOOLS[letter])
        for d in (0, 2):
            a.put(u + d, y + 1, 81, "spruce_fence")
    a.box(241, y + 1, 79, 243, y + 3, 79, SHELF)
    a.put(242, y + 4, 79, "note_block")
    zone(a, "scores", 242, y + 3, 80, "south", (243, 84))


def dictionary(a, y):
    """An open book as large as a room, with every word of the language in it."""
    for i in between(-9, 9):
        high = 1 if abs(i) in (0, 8, 9) else 2
        for k in between(115, 122):
            if abs(i) == 9 or k in (115, 122):
                a.put(X + i, y + 1, k, "red_wool")
                continue
            for h in between(1, high):
                a.put(X + i, y + h, k, "white_concrete")
            if k % 2 == 0 and 2 <= abs(i) <= 7 and not (i < 0 and k < 120) and (i * 3 + k) % 11:
                a.put(X + i, y + high, k, "gray_wool")
    flower = (".pp.", "pyyp", ".pp.")
    for j, row in enumerate(flower):
        for i, letter in enumerate(row):
            if letter != ".":
                a.put(X - 6 + i, y + 2, 116 + j, WOOLS[letter])
    a.tile(X, 115, X, 122, "yellow_wool", y + 1)
    for n, u in enumerate((231, 235, 264, 268)):
        a.box(u, y + 1, 116, u, y + 2 + n % 2, 121, SHELF)
        a.put(u, y + 3 + n % 2, 117 + n, "lantern")
    zone(a, "dictionary", X + 2, y + 1, 114, "north", (X + 2, 113))


def library():
    a = Part("library")
    shell(a, X, 76, 32, 48, 18, P["main"], WOOD, ROOF)
    for y in (6, 12):
        a.tile(218, 76, 282, 124, WOOD, y)
        a.clear(236, y, 89, 264, y, 111)
        a.ring(235, 88, 265, 112, "dark_oak_fence", y + 1)
        a.lights(221, 78, 279, 122, y, 4)
        a.ring(217, 75, 283, 125, TRIM, y)
        for u in (217, 283):
            for k in (75, 125):
                a.put(u, y, k, LIGHT)
    ground(a)
    for furnish in (sciences, novels, maps, carrels):
        furnish(a, 6)
    for furnish in (treasury, fireside, arts, dictionary):
        furnish(a, 12)
    for y in (0, 6):
        for u in (222, 276):
            a.flight(u, y, 119, material="dark_oak")
            for col in (u - 1, u + 3):
                a.tile(col, 114, col, 119, "dark_oak_fence", y + 7)
    for u in (222, 276):
        a.tile(u, 120, u + 2, 120, "dark_oak_fence", 13)
    for u in (220, 280):
        a.put(u, 0, 121, LIGHT)
    skylight(a)
    return a


def skylight(a):
    a.tile(234, 87, 266, 113, "glass", 18)
    for u in range(234, 267, 4):
        a.tile(u, 87, u, 113, TRIM, 18)
    for v in range(87, 114, 4):
        a.tile(234, v, 266, v, TRIM, 18)
        for u in range(234, 267, 4):
            a.put(u, 18, v, LIGHT)
    for r in range(3):
        a.ring(233 + r, 86 + r, 267 - r, 114 - r, TRIM, 19 + r)
        a.ring(234 + r, 87 + r, 266 - r, 113 - r, "glass", 19 + r)
    a.tile(236, 89, 264, 111, "light_blue_stained_glass", 21)
    a.ring(218, 76, 282, 124, "stone_brick_wall", 19)
