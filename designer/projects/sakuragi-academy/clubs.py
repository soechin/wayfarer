"""Rooms of the clubs. The theatre takes the two lower storeys of the eastern half."""

from components.blocks import LIGHT, between, facing

from .fittings import MAPLE
from .model import TRIM

VELVET = "red_nether_brick_stairs"
# Anderssen against Kieseritzky, London 1851. White has just given mate with the bishop on e7.
IMMORTAL = (
    "r.bk...r",
    "p..pBpNp",
    "n....n..",
    ".p.NP..P",
    "......P.",
    "...P....",
    "P.P.K...",
    "q.....b.",
)
# Height of the body and what tops it.
PIECES = {
    "p": (1, "slab"),
    "r": (2, "slab"),
    "n": (1, "stairs"),
    "b": (2, "fence"),
    "q": (3, "gold"),
    "k": (3, "crown"),
}


def theatre(r):
    # Tonight a balcony waits for its Juliet below a full moon. The best seats are upstairs.
    r.gallery(26, "gold_block")
    r.floor(0, 0, 15, 13, "dark_oak_planks")
    r.floor(0, 5, 15, 5, "red_terracotta")
    r.item(0, 3, LIGHT, 0)
    for u in range(1, 14, 2):
        for v in (1, 2, 3, 4, 6, 7, 8, 9):
            r.seat(u, v, "west", VELVET)
    for first, last in ((4, 8), (12, 14), (18, 22)):
        for u in between(first, last):
            r.seat(u, 13, None, VELVET, 7)
    r.chandelier(7, 5, 10, 11)

    r.line(17, 0, 26, 10, "dark_oak_planks")
    r.items([(17, v) for v in (1, 3, 5, 7, 9)], LIGHT)
    for v in (0, 10):
        r.line(16, v, 16, v, TRIM, 1, 9)
        r.items([(16, v)], "gold_block", 5)
    r.line(16, 0, 16, 10, "gold_block", 10, 10)
    r.line(16, 1, 16, 9, "red_wool", 9, 9)
    for v in (0, 1, 9, 10):
        r.line(17, v, 17, v, "red_wool", 2, 10)
    r.line(17, 2, 17, 8, "red_wool", 9, 10)
    r.items([(17, v) for v in (2, 4, 6, 8)], "yellow_wool", 8)

    night = (
        "bbbbbbbbybb",
        "bbbybbwwbbb",
        "bbbbbwwwwbb",
        "bbbbbwwwwby",
        "bbbbybwwbbb",
        "bbbbbbbbbbb",
        "bbbbbvbbbyb",
        "vvvvvvvbvvv",
        "vvvvvvvvvvv",
    )
    r.picture(26, 0, 10, night, "v")
    r.line(18, 0, 25, 0, "black_wool", 2, 10)
    r.line(18, 10, 25, 10, "black_wool", 1, 5)
    r.line(22, 1, 24, 3, "stone_bricks", 2, 8)
    r.items([(22, 1), (22, 3), (24, 1), (24, 3)], "stone_bricks", 9)
    r.line(22, 2, 22, 2, "yellow_stained_glass", 6, 7)
    r.line(23, 2, 23, 2, LIGHT, 6, 7)
    r.line(20, 1, 21, 3, "stone_bricks", 5, 5)
    r.line(20, 1, 20, 3, "stone_brick_wall", 6, 6)
    r.items([(21, 1), (21, 3)], "stone_brick_wall", 6)
    # Ivy of painted cloth climbs to the balcony.
    r.line(21, 3, 21, 3, "green_wool", 2, 4)
    r.item(21, 2, "lime_wool", 4)
    for h, reach in ((2, 0), (3, 0), (4, 0), (5, 2), (6, 2), (7, 1)):
        r.line(24, 8 - min(reach, 1), 24, 8 + min(reach, 1), "green_wool" if reach else "brown_wool", h, h)
    r.items([(24, 7), (24, 9)], "lime_wool", 6)
    # Spotlights on the rail and wigs for the next act below it.
    for u in (4, 9, 14):
        r.item(u, 11, "black_concrete", 8)
        r.item(u, 10, "yellow_stained_glass", 8)
    r.line(18, 13, 21, 13, "birch_planks")
    for u, wig in enumerate(("yellow_wool", "brown_wool", "orange_wool", "black_wool"), 18):
        r.item(u, 13, wig, 2)
    r.mark("theatre", 8, 11)


def band(r):
    # Cake comes before practice. A turtle watches from its tank.
    r.floor(0, 0, 12, 11, "birch_planks")
    r.floor(1, 0, 8, 4, "red_terracotta")
    r.line(4, 2, 5, 2, "magenta_concrete", 1, 2)
    r.items([(4, 2), (5, 2)], "white_carpet", 3)
    r.item(3, 1, "iron_block")
    r.item(6, 1, "magenta_concrete")
    r.items([(3, 1), (6, 1)], "white_carpet", 2)
    for u in (2, 7):
        r.line(u, 2, u, 2, "iron_bars", 1, 2)
        r.item(u, 2, "yellow_carpet", 3)
    r.seat(4, 0, r.back, "dark_oak_stairs")
    r.line(0, 1, 0, 3, "black_concrete", 1, 2)
    r.items([(0, 1), (0, 3)], "note_block", 2)
    r.item(0, 2, "gray_wool", 3)
    for v in (5, 7):
        r.item(1, v, "dark_oak_fence")
    r.line(1, 5, 1, 7, "quartz_slab", 2, 2)
    r.seat(0, 6, "west", "dark_oak_stairs")
    for v, body in ((0, "r"), (4, "y"), (8, "s")):
        guitar = (".n.", ".n.", "bwb", ".b.", "bbb")
        r.picture(12, v, 5, [row.replace("b", body) for row in guitar], "v")
    r.line(5, 7, 8, 8, "cherry_planks")
    r.items([(5, 7), (8, 8)], "cake", 2)
    r.item(6, 8, "pink_candle", 2)
    r.item(7, 7, "lantern", 2)
    for u in (5, 7):
        r.seat(u, 6, r.back, "cherry_stairs")
        r.seat(u + 1, 9, None, "cherry_stairs")
    r.seat(9, 7, "east", "cherry_stairs")
    r.line(0, 9, 0, 11, "birch_planks")
    r.items([(0, 9), (0, 10)], "light_blue_stained_glass", 2)
    r.item(0, 11, "moss_block", 2)
    r.item(0, 11, "lime_carpet", 3)
    r.line(9, 0, 11, 0, "birch_planks")
    r.item(9, 0, "brewing_stand", 2)
    r.mark("band", 6, 11)


def photo(r):
    # Visitors can step in front of a camera taller than they are. Its ancestors stand on pedestals.
    r.floor(0, 0, 12, 13, "polished_andesite")
    r.line(2, 1, 10, 2, "black_concrete", 1, 4)
    r.line(2, 1, 10, 2, "iron_block", 5, 5)
    r.line(2, 1, 10, 2, "iron_block")
    r.line(9, 2, 10, 2, LIGHT, 5, 5)
    r.item(6, 2, "glass", 5)
    r.item(3, 2, "red_concrete", 4)
    for i in between(-2, 2):
        for h in between(1, 5):
            far = i * i + (h - 3) ** 2
            if far <= 5:
                r.item(6 + i, 3, "polished_deepslate", h)
                r.item(6 + i, 4, "iron_block" if far > 2 else "light_blue_stained_glass", h)
    r.items([(5, 3), (6, 3), (7, 3)], LIGHT, 3)
    r.item(6, 4, "purple_stained_glass", 3)
    r.picture(12, 1, 4, ("sswss", "swwws", "bbbbb"), "v")
    r.picture(12, 7, 4, ("ooooo", "royyo", "bbybb"), "v")
    r.picture(0, 1, 4, ("kkykk", "akaka", "ayaya"), "v")
    r.picture(0, 7, 4, ("ppspp", "ppppp", "gngng"), "v")
    ancestors = ((2, "dark_oak_planks"), (4, "red_wool"), (8, "polished_blackstone"), (10, "gold_block"))
    for u, body in ancestors:
        r.item(u, 8, TRIM)
        r.item(u, 8, body, 2)
        r.item(u, 9, facing("birch_stairs", r.front))
    r.mark("photo", 6, 11)


def tea(r):
    # Stepping stones cross the moss to a hut with a sunken hearth.
    r.floor(0, 0, 12, 13, "moss_block")
    stones = ((2, 13), (2, 12), (3, 11), (4, 10), (5, 9), (6, 8), (10, 13), (10, 12), (9, 11), (8, 10), (7, 9))
    for u, v in stones:
        r.floor(u, v, u, v, "smooth_stone")
    r.floor(4, 0, 12, 6, "bamboo_planks")
    r.floor(4, 3, 12, 3, "dark_oak_planks")
    r.line(3, 0, 12, 7, "dark_oak_planks", 5, 5)
    r.items([(6, 2), (10, 5)], LIGHT, 5)
    r.line(4, 1, 4, 5, "packed_mud", 1, 4)
    r.line(4, 3, 4, 3, "bamboo_fence", 2, 3)
    for u, v in ((4, 0), (4, 6), (12, 6)):
        r.line(u, v, u, v, "stripped_cherry_wood", 1, 4)
    r.floor(8, 3, 8, 3, "black_concrete")
    r.item(8, 3, "cauldron")
    r.item(9, 2, "purple_carpet")
    r.items([(6, 2), (6, 4), (10, 4)], "red_carpet")
    r.line(12, 1, 12, 4, "cherry_planks")
    r.line(12, 2, 12, 2, "white_wool", 2, 4)
    r.item(12, 2, "black_wool", 3)
    r.item(12, 4, "cherry_leaves", 2)
    r.items([(11, 0), (12, 0)], "cherry_slab")
    r.line(0, 0, 0, 11, "bamboo_fence", 1, 2)
    r.item(1, 5, "stone_bricks")
    r.item(1, 5, "stone_brick_wall", 2)
    r.item(1, 5, LIGHT, 3)
    r.item(1, 5, "stone_brick_slab", 4)
    r.item(2, 9, "cauldron")
    r.items([(1, 9), (1, 10)], "mossy_cobblestone")
    r.line(2, 2, 2, 2, "cherry_log", 1, 3)
    for n, (i, j) in enumerate(((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (-1, -1))):
        r.item(2 + i, 2 + j, MAPLE[n % 4], 4)
    r.item(2, 2, MAPLE[1], 5)
    r.items([(3, 4), (1, 7), (12, 9), (12, 11)], "fern")
    r.items([(12, 8), (1, 12), (12, 12)], "azalea")
    r.mark("tea", 7, 5)


def chess(r):
    # The floor is the board. The pieces stand where the Immortal Game ended.
    r.floor(0, 0, 12, 11, "dark_oak_planks")
    for v, row in enumerate(IMMORTAL, 1):
        for u, piece in enumerate(row, 2):
            r.floor(u, v, u, v, "black_concrete" if (u + v) % 2 == 0 else "white_concrete")
            if piece == ".":
                continue
            white = piece.isupper()
            high, top = PIECES[piece.lower()]
            r.line(u, v, u, v, "smooth_quartz" if white else "polished_deepslate", 1, high)
            if top in ("gold", "crown"):
                r.item(u, v, "gold_block", high + 1)
                if top == "crown":
                    r.item(u, v, "iron_bars", high + 2)
            elif top == "stairs":
                side = r.front if white else r.back
                r.item(u, v, facing(("quartz" if white else "dark_oak") + "_stairs", side), high + 1)
            else:
                wood = "birch" if white else "dark_oak"
                r.item(u, v, wood + "_" + top, high + 1)
    # Go and shogi keep to the tables beside it.
    for v, board in ((3, "white_carpet"), (8, "yellow_carpet")):
        r.item(11, v, "bamboo_planks")
        r.item(11, v, board, 2)
        r.seat(11, v - 1, r.back)
        r.seat(11, v + 1)
    r.line(0, 1, 0, 9, "dark_oak_planks")
    for v, cup in ((1, "gold_block"), (3, "iron_block"), (5, "gold_block"), (7, "oxidized_copper")):
        r.item(0, v, cup, 2)
        r.item(0, v + 1, "bookshelf", 2)
    r.item(0, 9, "lantern", 2)
    r.picture(12, 1, 5, ("wwkkwwwww", "wkwkkwkwk", "wkkkkwwkw", "wwwkkwkwk", "wwkkkwwww"), "v")
    r.mark("chess", 6, 11)


def manga(r):
    # The deadline is tomorrow. One artist already sleeps beside the pages.
    r.floor(0, 0, 12, 11, "white_concrete")
    r.floor(3, 2, 9, 7, "birch_planks")
    page = ("kkkkkkkkkkk", "kwwwwkyrryk", "kwkkwkrwwrk", "kwwwwkyrryk", "kkkwkkkkkkk")
    r.picture(12, 0, 5, page, "v")
    series = ("red", "yellow", "light_blue", "lime", "pink", "blue", "orange")
    for v in between(1, 10):
        for h in between(1, 4):
            r.item(0, v, series[(v // 2 + 3 * h) % 7] + ("_wool" if v % 2 else "_concrete"), h)
    r.line(4, 4, 8, 5, "birch_planks")
    r.items([(4, 4), (8, 4), (4, 5), (6, 5)], "white_carpet", 2)
    r.items([(6, 4), (8, 5)], "lantern", 2)
    r.items([(5, 5)], "black_carpet", 2)
    for u in (4, 6, 8):
        r.seat(u, 3, r.back)
        r.seat(u, 6)
    r.line(10, 9, 11, 9, "dark_oak_planks")
    r.item(11, 9, "lantern", 2)
    r.item(10, 9, "white_carpet", 2)
    r.seat(11, 10, None, "dark_oak_stairs")
    r.bed(9, 1, "east", "orange")
    for u, v, high in ((2, 9, 2), (3, 9, 1), (8, 0, 1), (11, 5, 1)):
        r.line(u, v, u, v, "calcite", 1, high)
        r.item(u, v, "white_carpet", high + 1)
    # A pen as tall as the room.
    r.item(2, 0, "black_concrete")
    r.item(2, 0, "iron_block", 2)
    r.line(2, 0, 2, 0, "red_wool", 3, 5)
    r.mark("manga", 6, 11)


def mystery(r):
    # Who tripped here? The footprints end at a bookcase and the magnifying glass finds all.
    r.floor(0, 0, 12, 11, "dark_oak_planks")
    body = ((2, 4, 3, 5), (4, 4, 7, 5), (5, 2, 5, 3), (6, 2, 6, 2), (5, 6, 5, 6), (4, 7, 5, 7))
    legs = ((8, 4, 8, 4), (9, 3, 10, 3), (8, 5, 9, 5), (10, 5, 10, 6))
    for part in body + legs:
        r.floor(*part, "white_concrete")
    r.items([(2, 2), (7, 7), (10, 1)], "yellow_carpet")
    board = ("nwnnnnnwn", "nnrnnnrnn", "nnnrwrnnn", "nwrrnrrwn")
    r.picture(12, 1, 5, board, "v")
    r.items([(12, 2), (12, 5), (12, 8)], "dark_oak_planks")
    r.items([(10, 12), (9, 11), (8, 10), (4, 9), (3, 8), (2, 9), (1, 8)], "white_carpet")
    r.line(0, 6, 0, 10, "bookshelf", 1, 4)
    r.item(0, 8, "gray_wool", 2)
    r.item(0, 8, "black_wool")
    # The clock stopped at the hour of the deed.
    r.line(0, 2, 0, 2, "stripped_spruce_wood", 1, 5)
    r.item(0, 2, "gold_block", 2)
    r.item(0, 2, "white_concrete", 4)
    # Blinds keep the street out.
    for h in (2, 4):
        r.line(1, 0, 11, 0, "dark_oak_slab", h, h)
    r.line(5, 9, 7, 9, "stripped_spruce_wood")
    r.item(6, 9, "dark_oak_fence", 2)
    r.line(5, 9, 7, 9, "gold_block", 3, 5)
    r.item(6, 9, "light_blue_stained_glass", 4)
    r.item(5, 9, "lantern", 2)
    r.seat(6, 10, None, "spruce_stairs")
    r.mark("mystery", 6, 12)


def council(r):
    # The whole school lies on the table in small. The president sits below two flags.
    r.floor(0, 0, 12, 11, "polished_diorite")
    r.floor(2, 2, 10, 8, "red_terracotta")
    r.line(3, 3, 9, 7, "dark_oak_planks")
    r.line(4, 4, 8, 6, "lime_carpet", 2, 2)
    r.line(5, 4, 7, 4, "bricks", 2, 2)
    r.item(6, 4, "bricks", 3)
    r.item(6, 4, "green_carpet", 4)
    r.items([(4, 5), (8, 5)], "cherry_planks", 2)
    r.item(6, 5, "light_blue_carpet", 2)
    r.items([(5, 6), (7, 6)], "cherry_leaves", 2)
    r.seat(6, 2, r.back, "dark_oak_stairs")
    r.line(5, 1, 7, 1, "dark_oak_planks", 1, 2)
    r.line(6, 1, 6, 1, "red_wool", 2, 3)
    r.item(6, 1, "gold_block", 4)
    for v in (4, 6):
        r.seat(2, v, "west", "dark_oak_stairs")
        r.seat(10, v, "east", "dark_oak_stairs")
    for u in (4, 6, 8):
        r.seat(u, 8, None, "dark_oak_stairs")
    for pole, cloth in ((2, 3), (10, 8)):
        r.line(pole, 0, pole, 0, "dark_oak_fence", 1, 5)
        r.line(cloth, 0, cloth + 1, 0, r.accent, 4, 5)
    blossom = ("wwpppww", "pppmppp", "ppmympp", "wpppppw", "wppwppw")
    r.picture(12, 2, 5, blossom, "v")
    # Requests go into the slot and come back as files.
    r.line(0, 2, 0, 8, facing("barrel", "east"), 1, 2)
    r.items([(0, 2), (0, 4), (0, 7)], "white_carpet", 3)
    r.item(0, 5, "lantern", 3)
    r.item(12, 11, TRIM)
    r.item(12, 11, "dark_oak_slab", 2)
    r.mark("council", 6, 11)


def literature(r):
    # A castle and a ship rise from the pages of an open book. The poem has 5, 7 and 5 syllables.
    r.floor(0, 0, 12, 11, "smooth_sandstone")
    r.floor(1, 1, 11, 8, "blue_concrete")
    r.line(2, 2, 10, 7, "white_concrete")
    r.line(6, 2, 6, 7, "quartz_slab")
    for u in (3, 4, 8, 9):
        r.item(u, 7, "black_carpet", 2)
    r.items([(5, 7), (7, 7)], "red_carpet", 2)
    r.line(3, 3, 5, 5, "lime_wool", 2, 2)
    for u in (3, 5):
        r.line(u, 3, u, 3, "smooth_quartz", 3, 4)
        r.item(u, 3, "red_wool", 5)
    r.item(4, 3, "smooth_quartz", 3)
    r.item(4, 4, "brown_carpet", 3)
    r.item(3, 5, "green_wool", 3)
    r.line(7, 3, 9, 5, "light_blue_wool", 2, 2)
    r.items([(7, 5), (9, 3)], "blue_wool", 2)
    r.line(7, 4, 9, 4, "brown_wool", 3, 3)
    r.line(8, 4, 8, 4, "white_wool", 4, 5)
    r.item(9, 4, "white_wool", 4)
    poem = ("wwkakakww", "wwwwwwwww", "wkakakakw", "wwwwwwwww", "wwkakakww")
    r.picture(0, 0, 5, poem, "v")
    # A quill leans in its ink.
    r.line(12, 0, 12, 1, "black_concrete")
    r.item(12, 1, "polished_deepslate", 2)
    for v, low in ((1, 3), (2, 3), (3, 4)):
        r.line(12, v, 12, v, "white_wool", low, min(low + 1, 5))
    r.line(12, 5, 12, 9, "dark_oak_planks")
    r.items([(12, 5), (12, 9)], "lantern", 2)
    r.item(12, 7, facing("lectern", "west"), 2)
    for v in (6, 8):
        r.seat(11, v, "west", "spruce_stairs")
    for u in (3, 9):
        r.line(u, 0, u + 1, 0, "bookshelf")
    for u in (4, 6, 8):
        r.item(u, 9, ("pink_carpet", "yellow_carpet", "green_carpet")[u // 2 - 2])
    r.mark("literature", 6, 11)


CLUBS = {f.__name__: f for f in (theatre, band, photo, tea, chess, manga, mystery, council, literature)}
