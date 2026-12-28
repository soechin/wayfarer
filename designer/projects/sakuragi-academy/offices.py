"""Offices of the main building, for guests, patients, lost things and the staff.

A room is 14 blocks wide for each bay and one more for each wall that is left out.
Its first door is at U = 2 and its last door three blocks before the far wall.
"""

from components.blocks import LIGHT, facing

from .model import TRIM


def admissions(r):
    # Three clerks behind a counter. The whole campus stands on the table as a model.
    r.line(1, 0, 11, 0, facing("barrel", r.front), 1, 2)
    r.items([(1, 0), (6, 0), (11, 0)], "azalea_leaves", 3)
    r.line(1, 5, 11, 5, "dark_oak_planks")
    r.items([(4, 5), (8, 5)], "white_carpet", 2)
    for u in (2, 6, 10):
        r.seat(u, 4, r.back)
        r.item(u, 5, "lantern", 2)
    r.floor(1, 7, 11, 9, "red_terracotta")
    for v in (8, 9, 11, 12):
        r.seat(0, v, "west")
    r.line(15, 2, 26, 9, "dark_oak_planks")
    r.line(16, 3, 25, 8, "moss_block")
    r.line(20, 6, 21, 8, "smooth_stone")
    r.line(16, 8, 17, 8, "orange_terracotta")
    r.item(25, 8, "light_blue_concrete")
    r.line(19, 5, 22, 5, "bricks", 2, 2)
    r.item(20, 5, "bricks", 3)
    r.item(20, 5, "gold_block", 4)
    r.items([(17, 4), (17, 6), (24, 4), (24, 6), (19, 3), (22, 3)], "white_concrete", 2)
    r.items([(19, 7), (22, 7), (19, 8), (22, 8), (16, 3), (25, 5)], "cherry_leaves", 2)
    r.picture(28, 3, 5, ("wpwpw", "ppypp", "wpppw", "pwpwp"), "v")
    r.mark("admissions", 13, 11)


def infirmary(r):
    # Each bed has a curtain of its own. The eye chart hangs seven steps from the line.
    for u, color in ((1, "white"), (5, "light_blue"), (9, "pink")):
        r.bed(u, 2, r.back, color)
        r.item(u + 1, 1, facing("barrel", r.front))
        r.line(u + 2, 0, u + 2, 3, color + "_wool", 1, 3)
    r.item(6, 1, "lantern", 2)
    r.item(10, 1, "azalea_leaves", 2)
    r.line(13, 0, 13, 7, "white_concrete", 1, 5)
    r.line(13, 3, 13, 5, "red_concrete", 3, 3)
    r.line(13, 4, 13, 4, "red_concrete", 2, 4)
    r.line(16, 3, 19, 3, "birch_planks")
    r.seat(17, 2, r.back)
    r.seat(18, 5)
    r.item(16, 3, "white_carpet", 2)
    r.item(19, 3, "lantern", 2)
    r.line(15, 0, 15, 0, "bone_block", 1, 3)
    r.line(21, 0, 26, 0, "quartz_block")
    r.item(27, 0, "cauldron")
    r.items([(21, 0), (25, 0)], "brewing_stand", 2)
    for u, color in ((22, "red"), (23, "lime"), (24, "orange"), (26, "purple")):
        r.item(u, 0, color + "_stained_glass", 2)
    r.picture(28, 5, 5, ("wkkkw", "wkwkw", "kwkwk", "wwkww"), "v")
    r.floor(20, 6, 20, 8, "gold_block")
    r.line(27, 11, 27, 11, "iron_block", 1, 2)
    for u in (4, 5, 7, 8):
        r.seat(u, 10)
    r.item(6, 10, "brown_wool")
    r.mark("infirmary", 13, 11)


def lost(r):
    # What nobody has fetched yet. The umbrellas are open to dry.
    goods = (
        "red_wool",
        "jukebox",
        "blue_wool",
        "pumpkin",
        "yellow_wool",
        "note_block",
        "pink_wool",
        "bookshelf",
        "white_wool",
        "melon",
        "purple_wool",
    )
    r.line(13, 0, 13, 10, "spruce_planks")
    for h in (3, 5):
        r.line(13, 0, 13, 10, "spruce_planks", h, h)
    for v in range(11):
        if v % 4 != 3:
            r.item(13, v, goods[v], 2)
        if v % 5 != 2:
            r.item(13, v, goods[(v * 3 + 5) % 11], 4)
    for u, v, color in ((2, 2, "red"), (6, 3, "yellow"), (3, 6, "light_blue"), (9, 1, "purple")):
        r.line(u, v, u, v, "birch_fence", 1, 2)
        r.line(u - 1, v, u + 1, v, color + "_wool", 3, 3)
        r.line(u, v - 1, u, v + 1, color + "_wool", 3, 3)
    r.line(5, 9, 9, 9, "oak_planks")
    r.seat(7, 8, r.back)
    r.item(5, 9, "lantern", 2)
    r.item(8, 9, "brown_wool", 2)
    r.line(0, 8, 0, 10, facing("barrel", "east"), 1, 2)
    r.items([(0, 8), (0, 10)], "black_wool", 3)
    r.mark("lost", 7, 12)


def parlour(r):
    # Guests of honour sit between the fire and a round table for tea.
    r.line(28, 4, 28, 10, "bricks", 1, 5)
    r.line(28, 6, 28, 8, "black_concrete", 1, 2)
    r.item(28, 7, LIGHT)
    r.floor(16, 2, 26, 11, "cyan_terracotta")
    r.floor(18, 4, 24, 9, "white_concrete")
    for u in range(19, 24):
        r.seat(u, 3, r.back, "dark_oak_stairs")
        if u != 21:
            r.seat(u, 10, r.front, "dark_oak_stairs")
    r.line(20, 6, 22, 7, "cherry_slab")
    r.chandelier(21, 6, 5, 5)
    r.line(26, 0, 27, 0, TRIM)
    r.items([(26, 0), (27, 0)], "flowering_azalea_leaves", 2)
    r.books(4, 0, 7, 3)
    r.line(13, 0, 13, 0, "dark_oak_planks", 1, 3)
    r.item(13, 0, "white_wool", 4)
    r.item(13, 0, "gold_block", 5)
    r.line(5, 5, 7, 6, "cherry_slab")
    r.items([(4, 5), (4, 6)], facing("cherry_stairs", "west"))
    r.items([(8, 5), (8, 6)], facing("cherry_stairs", "east"))
    r.item(6, 4, facing("cherry_stairs", r.back))
    r.picture(0, 1, 4, ("sssss", "ssgss", "ggggg"), "v")
    r.picture(0, 7, 4, ("ooyoo", "bbybb", "bbybb"), "v")
    r.mark("parlour", 12, 11)


def counselling(r):
    # Two armchairs on a round rug, a bear to hug and a tray of sand for stories.
    for u in range(3, 12):
        for v in range(2, 11):
            size = (u - 7) ** 2 + (v - 6) ** 2
            if size <= 17:
                r.floor(u, v, u, v, "pink_terracotta" if size > 8 else "white_concrete")
    r.seat(4, 6, "west", "cherry_stairs")
    r.seat(10, 6, "east", "cherry_stairs")
    r.item(7, 6, "cherry_slab")
    r.line(11, 0, 12, 1, "brown_wool", 1, 2)
    r.line(11, 0, 12, 0, "brown_wool", 3, 4)
    r.items([(11, 1), (12, 1)], "white_wool", 1)
    r.line(0, 7, 3, 10, "stripped_oak_wood")
    r.line(1, 8, 2, 9, "smooth_sandstone")
    r.item(1, 8, "azalea_leaves", 2)
    r.item(2, 9, "red_carpet", 2)
    r.picture(0, 1, 5, (".pyo.", "lpsyp", ".ymp.", "..n..", "..n.."), "v")
    r.books(4, 0, 4, 2)
    r.items([(4, 0), (7, 0)], "lantern", 3)
    r.line(13, 9, 13, 10, "cherry_planks")
    r.item(13, 9, "white_carpet", 2)
    r.mark("counselling", 7, 12)


def daycare(r):
    # The small children of the teachers have a slide, a pool of balls and a house of their own.
    paving = ("lime_terracotta", "light_blue_concrete", "orange_terracotta", "pink_terracotta")
    for u in range(14):
        for v in range(12):
            r.floor(u, v, u, v, paving[(u // 3 + v // 3 * 3) % 4])
    r.line(10, 0, 12, 1, "red_concrete", 1, 2)
    r.line(10, 0, 12, 0, "birch_fence", 3, 3)
    r.item(11, 2, "yellow_concrete")
    r.item(11, 2, facing("quartz_stairs", r.back), 2)
    r.item(11, 3, facing("quartz_stairs", r.back))
    r.item(13, 1, "yellow_concrete")
    r.line(0, 0, 5, 4, "light_blue_wool")
    balls = ("red", "yellow", "white", "orange", "purple")
    for u in range(1, 5):
        for v in range(1, 4):
            r.item(u, v, balls[(u * 2 + v) % 5] + "_carpet")
    r.line(0, 7, 3, 10, "pink_wool", 1, 2)
    r.clear(1, 8, 2, 10)
    r.line(0, 7, 3, 10, "red_wool", 3, 3)
    r.line(1, 7, 2, 9, "red_wool", 4, 4)
    for n, (u, v) in enumerate(((7, 6), (8, 6), (9, 6), (10, 7))):
        r.item(u, v, ("red_wool", "yellow_wool", "blue_wool", "lime_wool")[n])
    r.item(8, 6, "orange_wool", 2)
    r.bed(13, 9, r.back, "yellow")
    r.item(13, 10, "white_wool")
    r.item(13, 0, LIGHT, 0)
    r.mark("daycare", 7, 12)


# What lies on each desk tells the subject, or the hobby, of its teacher.
DESKS = (
    ("brewing_stand", "amethyst_block", "azalea_leaves", "iron_block", "bone_block", "soul_lantern"),
    ("bookshelf", "white_carpet", "red_candle", "black_concrete", "lantern", "cobweb"),
    ("blue_wool", "cartography_table", "gold_block", "crafting_table", "composter", "pumpkin"),
    ("note_block", "jukebox", "white_wool", "magenta_wool", "cake", "cauldron"),
    ("orange_wool", "target", "yellow_wool", "melon", "hay_block", "lime_wool"),
)


def faculty(r):
    # Thirty desks and the vice principal, who sees them all.
    r.picture(0, 1, 4, ("wrwbwgwywow", "ywowrwbwgwv", "wgwywowrwbw"), "v")
    r.line(3, 4, 3, 7, "dark_oak_planks")
    r.seat(2, 5, "west", "dark_oak_stairs")
    r.item(3, 4, "gold_block", 2)
    r.item(3, 7, "lantern", 2)
    for team, things in enumerate(DESKS):
        u = 8 + 9 * team
        r.line(u, 3, u + 1, 8, ("oak_planks", "birch_planks", "dark_oak_planks")[team % 3])
        for n, thing in enumerate(things):
            side, v = n % 2, 3 + n // 2 * 2
            r.item(u + side, v + 1, thing, 2)
            r.seat(u - 1 + 3 * side, v, "east" if side else "west")
    r.line(12, 0, 14, 0, facing("barrel", r.front), 1, 2)
    r.books(21, 0, 3, 2)
    r.line(30, 0, 32, 0, "iron_block", 1, 2)
    r.line(39, 0, 41, 0, TRIM)
    r.line(39, 0, 41, 0, "azalea_leaves", 2, 2)
    r.floor(49, 1, 57, 8, "cyan_terracotta")
    for u in range(51, 56):
        r.seat(u, 2, r.back, "dark_oak_stairs")
    for v in (4, 5, 6):
        r.seat(57, v, "east", "dark_oak_stairs")
    r.line(52, 4, 54, 5, "cherry_slab")
    r.line(58, 9, 58, 12, TRIM)
    r.item(58, 10, facing("smoker", "west"))
    r.item(58, 12, "cauldron")
    r.item(58, 9, "cake", 2)
    r.mark("faculty", 29, 11)


def conference(r):
    # An oval table around a small garden. The clocks show the time of three partner schools.
    r.floor(8, 4, 18, 8, "moss_block")
    r.line(8, 3, 18, 3, "dark_oak_planks")
    r.line(8, 9, 18, 9, "dark_oak_planks")
    for u in (6, 20):
        r.line(u, 5, u, 7, "dark_oak_planks")
    r.items([(7, 4), (7, 8), (19, 4), (19, 8)], "dark_oak_planks")
    for u in range(8, 19, 2):
        r.seat(u, 2, r.back)
        r.seat(u, 10)
        r.item(u, 3, "white_carpet", 2)
        r.item(u, 9, "white_carpet", 2)
    for v in (5, 7):
        r.seat(5, v, "west")
        r.seat(21, v, "east")
    r.item(6, 6, "lantern", 2)
    r.item(20, 6, "lantern", 2)
    r.line(13, 6, 13, 6, "cherry_log", 1, 2)
    r.line(12, 5, 14, 7, "cherry_leaves", 3, 3)
    r.item(13, 6, "cherry_leaves", 4)
    r.items([(10, 6), (16, 6)], "flowering_azalea_leaves")
    r.items([(11, 5), (15, 7)], "azalea_leaves")
    r.line(0, 0, 0, 12, "dark_oak_planks", 1, 5)
    r.picture(0, 1, 4, ("wkw", "wkk", "www"), "v")
    r.picture(0, 5, 4, ("www", "kkw", "wkw"), "v")
    r.picture(0, 9, 4, ("wwk", "wkw", "wkw"), "v")
    r.picture(28, 2, 5, ("wwwwwwwrw", "wwwwwowrw", "wwwywowrw", "wlwywowrw"), "v")
    r.mark("conference", 13, 12)


def principal(r):
    # A great desk below the flag of the school. Three principals look down from the wall.
    r.line(20, 4, 24, 4, "dark_oak_planks")
    r.items([(20, 3), (24, 3)], "dark_oak_planks")
    r.seat(22, 3, r.back, "dark_oak_stairs")
    r.item(20, 4, "gold_block", 2)
    r.item(22, 4, "white_carpet", 2)
    r.item(24, 4, "lantern", 2)
    r.seat(21, 6)
    r.seat(23, 6)
    r.picture(21, 0, 5, ("wpw", "ppp", "wpw", "www"))
    r.books(17, 0, 3, 4)
    r.books(25, 0, 4, 4)
    r.line(28, 5, 28, 5, "quartz_pillar")
    r.item(28, 5, "cherry_leaves", 2)
    r.line(28, 8, 28, 8, "quartz_pillar")
    r.item(28, 8, "azalea_leaves", 2)
    r.line(13, 0, 15, 0, TRIM)
    r.items([(13, 0), (15, 0)], "gold_block", 2)
    r.item(14, 0, "amethyst_block", 2)
    r.line(13, 0, 15, 0, "glass", 3, 3)
    r.floor(3, 3, 12, 10, "red_terracotta")
    for u in range(5, 10):
        r.seat(u, 4, r.back, "cherry_stairs")
        if u % 2:
            r.seat(u, 9, r.front, "cherry_stairs")
    r.line(5, 6, 9, 7, "cherry_slab")
    r.picture(0, 1, 5, ("aaa", "kwk", "waw", "bbb"), "v")
    r.picture(0, 5, 5, ("nnn", "kwk", "www", "kkk"), "v")
    r.picture(0, 9, 5, ("vvv", "kwk", "wrw", "ggg"), "v")
    r.mark("principal", 14, 11)


def vault(r):
    # The oldest records and the savings of the school behind a round door of steel.
    r.line(0, 7, 13, 7, "iron_block", 1, 5)
    r.line(5, 7, 9, 7, "polished_deepslate", 1, 4)
    r.clear(6, 7, 8, 7, 3)
    r.line(10, 8, 10, 10, "polished_deepslate", 1, 3)
    r.item(10, 9, "gold_block", 2)
    r.line(0, 0, 0, 5, "bookshelf", 1, 3)
    r.line(3, 1, 3, 4, "bookshelf", 1, 2)
    r.line(13, 0, 13, 5, facing("barrel", "west"), 1, 3)
    r.line(5, 0, 8, 1, "gold_block")
    r.line(6, 0, 7, 0, "gold_block", 2, 2)
    r.line(10, 2, 10, 4, "dark_oak_planks")
    r.items([(10, 2), (10, 4)], "white_carpet", 2)
    r.item(10, 3, "red_candle", 2)
    r.line(1, 10, 3, 10, "oak_planks")
    r.seat(2, 9, r.back)
    r.item(1, 10, "lantern", 2)
    r.mark("vault", 7, 4)


def printing(r):
    # Paper runs from the roll past three inks onto the pile. Tomorrow's tests are still warm.
    r.line(1, 2, 11, 4, "polished_deepslate")
    r.line(1, 2, 2, 4, "white_wool", 2, 3)
    for u, ink in ((4, "cyan_concrete"), (6, "magenta_concrete"), (8, "yellow_concrete")):
        r.line(u, 2, u, 4, ink, 2, 2)
        r.item(u, 3, "iron_block", 3)
    r.items([(10, 3), (11, 3)], "white_carpet", 2)
    for v, high in ((6, 3), (7, 1), (8, 2), (10, 1)):
        r.line(13, v, 13, v, "white_concrete", 1, high)
    r.line(12, 6, 12, 6, "white_concrete", 1, 2)
    r.line(0, 6, 0, 9, facing("barrel", "east"))
    for v, ink in ((6, "blue_wool"), (7, "magenta_wool"), (8, "yellow_wool"), (9, "black_wool")):
        r.item(0, v, ink, 2)
    r.line(4, 7, 8, 7, "oak_planks")
    r.items([(4, 7), (7, 7)], "black_carpet", 2)
    r.items([(5, 7), (8, 7)], "white_carpet", 2)
    r.item(6, 7, "lantern", 2)
    r.seat(5, 8)
    r.seat(7, 8)
    r.mark("printing", 6, 12)


def rest(r):
    # Table tennis, chairs with a view, a kitchen for soup and a bed for the last train missed.
    r.line(3, 3, 9, 6, "green_concrete")
    r.line(6, 3, 6, 6, "iron_bars", 2, 2)
    r.item(4, 5, "white_carpet", 2)
    r.line(0, 3, 0, 5, "dark_oak_planks", 2, 4)
    r.item(0, 4, "target", 3)
    for u, color in ((12, "red"), (15, "yellow"), (18, "blue")):
        r.item(u, 1, color + "_wool")
        r.seat(u, 2, r.front, "dark_oak_stairs")
    r.line(22, 0, 28, 0, TRIM)
    r.item(23, 0, facing("smoker", r.front))
    r.item(25, 0, "cauldron")
    r.item(27, 0, "cake", 2)
    r.item(22, 0, "lantern", 2)
    r.line(28, 3, 28, 3, "red_concrete", 1, 3)
    r.line(28, 4, 28, 4, "blue_concrete", 1, 3)
    r.items([(28, 3), (28, 4)], "white_stained_glass", 2)
    r.line(21, 6, 22, 7, "stripped_spruce_wood")
    r.item(21, 6, "white_carpet", 2)
    for u, v, back in ((20, 6, "west"), (20, 7, "west"), (23, 6, "east"), (23, 7, "east")):
        r.seat(u, v, back, "spruce_stairs")
    r.bed(0, 11, r.back, "light_blue")
    r.item(0, 9, facing("barrel", "east"))
    r.item(0, 9, "lantern", 2)
    r.books(26, 11, 3, 2)
    r.mark("rest", 14, 11)


OFFICES = {
    "admissions": admissions,
    "infirmary": infirmary,
    "lost": lost,
    "parlour": parlour,
    "counselling": counselling,
    "daycare": daycare,
    "faculty": faculty,
    "conference": conference,
    "principal": principal,
    "vault": vault,
    "printing": printing,
    "rest": rest,
}
