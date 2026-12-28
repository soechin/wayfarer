"""Rooms of the main building for manners, music, dancing, stars and secrets."""

from components.blocks import LIGHT, PITCH, facing

from .fittings import tatami
from .model import TRIM


def etiquette(r):
    # Lessons in bowing and serving. In March the dolls of the court sit on their red steps.
    tatami(r, 28)
    for n in range(4):
        r.line(24 + n, 3, 24 + n, 9, "red_wool", 1, n + 1)
    r.line(28, 3, 28, 9, "gold_block", 1, 5)
    r.item(27, 5, "purple_wool", 5)
    r.item(27, 7, "pink_wool", 5)
    r.items([(26, 4), (26, 6), (26, 8)], "white_wool", 4)
    r.items([(25, 3), (25, 9)], "lantern", 3)
    r.items([(25, 5), (25, 7)], "red_candle", 3)
    r.items([(24, 4), (24, 8)], "cake", 2)
    r.item(24, 6, "cherry_leaves", 2)
    r.line(2, 0, 7, 0, "dark_oak_planks")
    r.line(4, 0, 4, 0, "white_wool", 2, 4)
    r.item(4, 0, "red_wool", 3)
    r.item(6, 0, "flowering_azalea_leaves", 2)
    for u, color in ((3, "red"), (8, "purple"), (13, "green")):
        r.line(u, 5, u + 1, 5, "cherry_slab")
        r.items([(u, 4), (u + 1, 6)], color + "_carpet")
    r.items([(18, 4), (18, 8)], "yellow_carpet")
    r.item(20, 6, "yellow_carpet")
    r.picture(11, 0, 4, ("ppypp", "pwppp", ".ypw.", ".ppp."))
    r.picture(17, 0, 4, ("bbwbb", "bbbsb", ".wbb.", ".bsb."))
    r.mark("etiquette", 14, 12)


def puppets(r):
    # Strings hold a prince, a princess and a dragon. New heads wait on the bench at the back.
    r.line(20, 1, 27, 11, "dark_oak_planks")
    r.line(20, 1, 20, 11, "red_wool", 5, 5)
    r.line(20, 1, 20, 2, "red_wool", 2, 4)
    r.line(20, 10, 20, 11, "red_wool", 2, 4)
    r.picture(28, 1, 5, ("sssrsssrsss", "syyassssass", "ssaaaaaaags", "ggakaakaagg", "ggaaakaaagg"), "v")
    for v, clothes, head in ((3, "blue_wool", "gold_block"), (5, "pink_wool", "yellow_wool")):
        r.item(23, v, clothes, 2)
        r.item(23, v, head, 3)
        r.line(23, v, 23, v, "iron_bars", 4, 5)
    r.line(24, 7, 24, 9, "lime_wool", 3, 3)
    r.item(24, 7, "lime_wool", 4)
    r.item(23, 7, "red_wool", 3)
    r.items([(24, 7), (24, 9)], "iron_bars", 5)
    r.item(24, 9, "iron_bars", 4)
    for n, u in enumerate((17, 14, 11)):
        for v in range(3 + n % 2, 10, 2):
            r.seat(u, v, "west", ("cherry_stairs", "spruce_stairs", "dark_oak_stairs")[n])
    r.line(1, 3, 6, 3, "oak_planks")
    for u, head in ((1, "white_wool"), (3, "orange_wool"), (4, "brown_wool"), (6, "purple_wool")):
        r.item(u, 3, head, 2)
    r.seat(3, 4)
    r.line(2, 0, 6, 0, facing("barrel", r.front))
    r.items([(2, 0), (5, 0)], "red_wool", 2)
    r.item(0, 6, facing("loom", "east"))
    r.line(0, 8, 0, 9, "bookshelf", 1, 2)
    r.mark("puppets", 14, 12)


def ballroom(r):
    # Two chandeliers above a chequered floor, a band on the stage and drapes two storeys high.
    r.gallery(58, "dark_oak_fence")
    for u in range(12, 46):
        for v in range(1, 10):
            r.floor(u, v, u, v, ("smooth_quartz", "polished_blackstone")[(u + v) % 2])
    r.items([(12, 0), (45, 0), (12, 10), (45, 10), (2, 11), (56, 5), (52, 10)], LIGHT, 0)
    for u in (21, 36):
        r.chandelier(u, 5, 9, 11)
        r.line(u - 1, 4, u + 1, 6, "gold_block", 9, 9)
    for u in (14, 29, 44):
        r.line(u - 1, 0, u + 1, 0, "red_wool", 1, 11)
    for u in (0, 58):
        for v in (0, 10):
            r.line(u, v, u, v, "quartz_pillar", 1, 11)
    r.line(0, 1, 9, 9, "dark_oak_planks")
    r.line(2, 2, 5, 4, "black_concrete", 2, 2)
    r.line(2, 2, 3, 2, "black_concrete", 3, 3)
    r.line(3, 5, 5, 5, "quartz_slab", 2, 2)
    r.item(4, 6, facing("dark_oak_stairs", r.front), 2)
    r.line(8, 2, 8, 2, "brown_wool", 2, 3)
    r.line(8, 4, 8, 4, "orange_wool", 2, 3)
    r.line(7, 7, 8, 8, "red_concrete", 2, 2)
    r.item(7, 7, "gold_block", 3)
    r.line(10, 5, 10, 6, facing("dark_oak_stairs", "west"))
    r.line(58, 1, 58, 9, "glass", 2, 8)
    for v in (1, 5, 9):
        r.line(58, v, 58, v, "gold_block", 1, 9)
    r.line(49, 1, 56, 1, TRIM)
    r.items([(49, 1), (53, 1)], "cake", 2)
    r.items([(51, 1), (55, 1)], "melon", 2)
    r.item(52, 1, "lantern", 2)
    r.item(56, 1, "pink_wool", 2)
    for u, v in ((48, 6), (54, 7)):
        r.item(u, v, "cherry_planks")
        r.item(u, v, "purple_candle" if u == 48 else "red_candle", 2)
        r.item(u - 1, v, facing("cherry_stairs", "west"))
        r.item(u + 1, v, facing("cherry_stairs", "east"))
        r.item(u, v - 1, facing("cherry_stairs", r.back))
    r.mark("ballroom", 29, 12)


def planetarium(r):
    # Night falls over the town. The Great Bear and Orion shine from the ceiling.
    for u in range(29):
        for v in range(15):
            place = r.x + u, r.y + PITCH, r.z + r.sign * v
            if r.a.blocks.get(place) != LIGHT:
                r.a.put(*place, "black_concrete")
    bear = ((3, 3), (5, 2), (8, 3), (10, 4), (10, 6), (13, 6), (13, 4))
    orion = ((19, 3), (23, 3), (20, 6), (21, 6), (23, 6), (18, 9), (24, 9))
    r.items([*bear, *orion], LIGHT, PITCH)
    r.line(0, 0, 28, 0, "blue_wool", 1, 5)
    for u in (0, 28):
        r.line(u, 0, u, 11, "blue_wool", 1, 5)
    for u in range(29):
        high = (2, 1, 3, 3, 1, 2, 4, 1, 2, 2, 1, 3)[u % 12]
        r.line(u, 0, u, 0, "black_wool", 1, high)
        if u % 5 == 2:
            r.item(u, 0, "yellow_wool", high)
    for v in range(12):
        r.line(0, v, 0, v, "black_wool", 1, (1, 2, 1, 3)[v % 4])
        r.line(28, v, 28, v, "black_wool", 1, (3, 1, 1, 2)[v % 4])
    r.floor(1, 1, 27, 11, "blue_concrete")
    for u in range(8, 21):
        for v in range(1, 12):
            if 9 <= (u - 14) ** 2 + (v - 6) ** 2 <= 14:
                r.floor(u, v, u, v, "black_concrete")
    for u in (11, 13, 15, 17):
        r.seat(u, 2, r.back, "dark_oak_stairs")
        r.seat(u, 10, r.front, "dark_oak_stairs")
    for v in (4, 6, 8):
        for u, back in ((6, "west"), (9, "west"), (19, "east"), (22, "east")):
            r.seat(u, v, back, "dark_oak_stairs")
    r.line(14, 6, 14, 6, "polished_deepslate", 1, 2)
    r.line(13, 6, 15, 6, "black_concrete", 3, 3)
    r.line(14, 5, 14, 7, "black_concrete", 3, 3)
    r.item(14, 6, LIGHT, 4)
    r.mark("planetarium", 14, 12)


def organ(r):
    # Pipes of quartz and gold fill one end. Light falls through coloured windows on the pews.
    glass = ("red", "orange", "yellow", "lime", "light_blue", "purple", "magenta")
    for n, u in enumerate(u + 15 * bay for bay in range(3) for u in (1, 5, 9)):
        for i in range(3):
            for h in (2, 3, 4):
                r.item(u + i, -1, glass[(n + abs(i - 1) + h) % 7] + "_stained_glass", h)
    r.line(0, 1, 5, 11, "dark_oak_planks")
    for v, high in enumerate((4, 5, 3, 4, 5, 5, 5, 4, 3, 5, 4), 1):
        r.line(0, v, 0, v, "quartz_pillar", 2, high)
        r.item(0, v, "gold_block", 2)
    for v, high in ((1, 5), (3, 4), (9, 4), (11, 5)):
        r.line(1, v, 1, v, "quartz_pillar", 2, high)
    r.line(2, 4, 2, 8, "dark_oak_planks", 2, 3)
    r.line(3, 5, 3, 7, "quartz_slab", 2, 2)
    r.item(4, 6, facing("dark_oak_stairs", "east"), 2)
    r.line(6, 6, 6, 7, facing("dark_oak_stairs", "west"))
    r.floor(7, 6, 41, 7, "red_terracotta")
    books = ("red_carpet", "blue_carpet", "green_carpet")
    for n, u in enumerate(range(13, 40, 4)):
        for v in (1, 2, 3, 4, 9, 10, 11):
            r.seat(u, v, "east", "dark_oak_stairs")
        r.line(u - 1, 3, u - 1, 4, "dark_oak_planks")
        r.item(u - 1, 3 + n % 2, books[n % 3], 2)
    for v in (4, 9):
        r.item(9, v, TRIM)
        r.item(9, v, "flowering_azalea_leaves", 2)
    r.mark("organ", 22, 7)


def clockwork(r):
    # Spare gears for the tower, a pendulum on trial and clocks that all disagree.
    metals = {"g": "gold_block", "c": "oxidized_copper", "k": "polished_blackstone", "i": "iron_block"}
    r.picture(13, 0, 5, (".ggg.", "ggkgg", "gkkkg", "ggkgg", ".ggg."), "v", metals)
    r.picture(13, 5, 4, (".c.", "cic", ".c."), "v", metals)
    r.picture(13, 8, 5, (".iii.", "iigii", "igggi", "iigii", ".iii."), "v", metals)
    r.picture(0, 2, 4, (".ccc.", "cckcc", "ckgkc", "cckcc"), "v", metals)
    for u, high, wood in ((2, 3, "dark_oak_planks"), (4, 4, "spruce_planks"), (6, 2, "birch_planks")):
        r.line(u, 0, u, 0, wood, 1, high)
        r.item(u, 0, "white_wool", high)
        r.item(u, 0, "gold_block", high - 1)
    r.item(4, 0, "black_wool", 4)
    r.line(9, 2, 9, 2, "dark_oak_fence", 4, 5)
    r.line(8, 2, 10, 2, "gold_block", 3, 3)
    r.line(4, 5, 9, 6, "oak_planks")
    r.items([(4, 5), (8, 6)], "gold_block", 2)
    r.items([(5, 6), (9, 5)], "iron_block", 2)
    r.item(6, 5, "lantern", 2)
    r.item(7, 6, "red_carpet", 2)
    r.seat(5, 7)
    r.seat(8, 4, r.back)
    r.line(0, 8, 0, 10, facing("barrel", "east"))
    r.item(0, 9, facing("stonecutter", "east"), 2)
    r.mark("clockwork", 6, 12)


def pigeons(r):
    # Every nest has its own bird, and three are out with a letter.
    r.floor(0, 0, 13, 11, "smooth_sandstone")
    birds = ("white", "gray", None, "white", "brown", "gray", "white", None)
    for v in range(12):
        for h in range(1, 6):
            if h % 2 or v % 3 == 0:
                r.item(13, v, "birch_planks", h)
            elif birds[(v + 3 * h) % 8]:
                r.item(13, v, birds[(v + 3 * h) % 8] + "_wool", h)
    for v in (3, 7):
        for u in (3, 9):
            r.line(u, v, u, v, "birch_fence", 1, 2)
        r.line(3, v, 9, v, "birch_fence", 3, 3)
    r.items([(4, 3), (6, 3), (7, 7)], "white_wool", 4)
    r.items([(8, 3), (5, 7)], "gray_wool", 4)
    r.items([(11, 1), (11, 5), (6, 1)], "hay_block")
    r.item(1, 1, "cauldron")
    r.line(0, 3, 0, 5, facing("barrel", "east"))
    r.item(0, 4, "yellow_carpet", 2)
    r.line(1, 9, 4, 9, "birch_planks")
    r.items([(1, 9), (3, 9)], "white_carpet", 2)
    r.item(4, 9, "lantern", 2)
    r.seat(2, 10)
    r.mark("pigeons", 7, 12)


def festival(r):
    # The golden shrine on its beams, the great drum and masks for the summer parade.
    for v in (4, 6):
        r.items([(4, v), (12, v)], "stripped_oak_wood")
        r.line(3, v, 13, v, "stripped_oak_wood", 2, 2)
    r.line(6, 4, 10, 6, "black_concrete", 2, 2)
    r.line(7, 4, 9, 6, "red_concrete", 3, 3)
    r.line(6, 3, 10, 7, "polished_blackstone", 4, 4)
    for u in (6, 10):
        for v in (3, 7):
            r.item(u, v, "gold_block", 4)
    r.line(7, 4, 9, 6, "gold_block", 5, 5)
    r.items([(8, 4), (8, 6)], "gold_block", 3)
    skin = (".nnn.", "nwwwn", "nwkwn", "nwwwn", ".nnn.")
    r.picture(17, 3, 5, skin)
    r.picture(17, 6, 5, skin)
    for v in (4, 5):
        r.picture(17, v, 5, (".rrr.", "rrrrr", "rrrrr", "rrrrr", ".rrr."))
    r.item(24, 3, "stripped_oak_wood", 1)
    r.picture(28, 0, 5, ("rwrwrwrwrwr", "rwrwrwrwrwr"), "v")
    r.line(28, 0, 28, 10, "dark_oak_planks", 3, 3)
    r.picture(0, 0, 4, ("w.w", "kwk", "wrw"), "v")
    r.picture(0, 4, 4, ("y.y", "rrr", "yry"), "v")
    r.picture(0, 8, 4, ("ppp", "kpk", "prp"), "v")
    for v, color in ((2, "blue"), (4, "red"), (6, "orange")):
        r.line(24, v, 27, v, color + "_wool", 1, 1)
        r.item(27, v, "white_wool")
    r.item(24, 3, "gold_block", 2)
    r.line(22, 0, 25, 0, facing("barrel", r.front), 1, 2)
    r.mark("festival", 15, 12)


def capsule(r):
    # A letter to oneself, closed for twenty years. Each box on the wall is one class.
    for u in range(3, 12):
        for v in range(1, 10):
            size = (u - 7) ** 2 + (v - 5) ** 2
            if size <= 17:
                r.floor(u, v, u, v, "gold_block" if 10 <= size else "polished_blackstone")
    r.line(6, 4, 8, 6, "polished_deepslate")
    r.line(6, 5, 8, 5, "light_blue_stained_glass", 2, 4)
    r.line(7, 4, 7, 6, "light_blue_stained_glass", 2, 4)
    r.line(7, 5, 7, 5, LIGHT, 2, 4)
    r.line(6, 5, 8, 5, "gold_block", 5, 5)
    r.line(7, 4, 7, 6, "gold_block", 5, 5)
    years = ("red", "orange", "yellow", "lime", "light_blue", "blue", "purple", "magenta", "pink", "white")
    for n in range(10):
        r.item(0, n, facing("barrel", "east"))
        r.item(0, n, years[n] + "_wool", 2)
        if n < 7:
            r.item(13, n, facing("barrel", "west"), 1)
            r.item(13, n, years[(n * 3 + 4) % 10] + "_wool", 2)
    r.line(13, 9, 13, 11, "cherry_planks")
    r.items([(13, 9), (13, 11)], "white_carpet", 2)
    r.item(13, 10, "red_candle", 2)
    r.seat(12, 10, "west")
    r.mark("capsule", 7, 11)


def hideout(r):
    # Behind the bookshelves lies a den with a map, a pirate flag and enough cake.
    r.line(0, 9, 13, 9, "bookshelf", 1, 4)
    r.clear(6, 9, 7, 9)
    r.line(3, 11, 4, 11, "oak_planks")
    r.floor(3, 2, 10, 7, "brown_terracotta")
    r.line(0, 0, 4, 0, "stripped_spruce_wood", 1, 3)
    r.line(0, 0, 0, 5, "stripped_spruce_wood", 1, 3)
    r.line(4, 0, 4, 2, "stripped_spruce_wood", 1, 3)
    r.line(0, 0, 4, 4, "spruce_planks", 4, 4)
    r.line(4, 4, 4, 4, "spruce_fence", 1, 3)
    r.bed(2, 2, r.back, "red")
    r.item(1, 5, "lantern")
    r.picture(13, 1, 5, ("kwkwk", "kkwkk", "kwkwk"), "v")
    r.picture(13, 7, 3, ("ysn", "gsy"), "v")
    r.item(9, 0, "iron_block")
    r.item(9, 0, facing("lightning_rod", r.back), 2)
    r.seat(8, 1, r.front, "spruce_stairs")
    r.line(11, 2, 12, 3, facing("spruce_stairs", "east"))
    r.item(9, 5, facing("chest", "west"))
    r.item(10, 5, "stripped_spruce_wood")
    r.item(10, 5, "cake", 2)
    r.item(5, 5, "orange_wool")
    r.item(6, 3, "lime_wool")
    r.mark("hideout", 7, 6)


def musicbox(r):
    # Golden pins pluck a comb of steel. The dancer on the lid turns with the drum.
    r.line(1, 2, 12, 8, "dark_oak_planks")
    r.line(2, 3, 11, 5, "gold_block", 2, 4)
    for u in range(2, 12):
        for n, h in enumerate((4, 3, 2)):
            if (u * 5 + n * 3) % 7 < 3:
                r.item(u, 5, "polished_blackstone", h)
    for u in (1, 12):
        r.line(u, 4, u, 4, "iron_block", 2, 3)
    r.line(2, 7, 11, 7, "iron_block", 2, 2)
    for u in range(2, 12, 2):
        r.item(u, 7, "iron_bars", 3)
    r.item(6, 4, "pink_wool", 5)
    r.item(13, 4, "polished_deepslate", 3)
    r.line(13, 4, 13, 5, "polished_deepslate", 3, 3)
    small = ("red", "blue", "lime", "purple")
    for n, u in enumerate((1, 4, 7, 10)):
        r.item(u, 0, "spruce_planks")
        r.item(u, 0, small[n] + "_wool", 2)
        r.item(u + 1, 0, "note_block" if n % 2 else "jukebox")
    r.seat(6, 10)
    r.seat(8, 10)
    r.mark("musicbox", 7, 12)


def radio(r):
    # Blinking racks, a mast up to the ceiling and pins for every station heard so far.
    r.line(13, 0, 13, 7, "polished_deepslate", 1, 5)
    lights = ("lime", "red", "orange", "lime", "yellow", "lime")
    for v in range(8):
        for h in (2, 4):
            if (v + h) % 3:
                r.item(13, v, lights[(v * 2 + h) % 6] + "_concrete", h)
    r.line(3, 2, 3, 2, "iron_bars", 1, 5)
    r.line(1, 2, 5, 2, "iron_bars", 4, 4)
    r.line(3, 1, 3, 3, "iron_bars", 4, 4)
    r.item(3, 2, "red_concrete", 5)
    r.line(7, 3, 10, 3, "dark_oak_planks")
    r.items([(7, 3), (8, 3)], "black_concrete", 2)
    r.item(9, 3, "note_block", 2)
    r.item(10, 3, "red_candle", 2)
    r.seat(8, 4)
    r.line(7, 7, 9, 7, "dark_oak_planks")
    r.item(7, 7, "jukebox", 2)
    r.item(9, 7, "lantern", 2)
    r.seat(8, 6, r.back)
    r.picture(0, 3, 5, ("ssggssgg", "sggsrsgg", "ssgsggrs", "ssrssgss"), "v")
    r.line(7, 0, 10, 0, facing("barrel", r.front))
    r.item(8, 0, "black_wool", 2)
    r.mark("radio", 6, 12)


SALONS = {
    "etiquette": etiquette,
    "puppets": puppets,
    "ballroom": ballroom,
    "planetarium": planetarium,
    "organ": organ,
    "clockwork": clockwork,
    "pigeons": pigeons,
    "festival": festival,
    "capsule": capsule,
    "hideout": hideout,
    "musicbox": musicbox,
    "radio": radio,
}
