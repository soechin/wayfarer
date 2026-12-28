"""Walls and roofs that tell the teaching buildings apart, and roof parts for the residences."""

from math import atan2, cos, pi, sin, sqrt

from components.blocks import LIGHT, PITCH, facing, stairs
from components.roofs import hips

from .fittings import WOOLS
from .model import ROOF, TRIM, WOOD, P

WIDTH = 34
DEPTH = 22
# Wall blocks from the ground floor up. The last one also serves the floors above.
WALLS = {
    "clubs": ["cherry_planks"],
    "junior-b": ["smooth_stone"],
    "senior-a": [P["main"], P["facade"]],
    "senior-b": ["smooth_sandstone"],
}


def parapet(a, x, z, y, height=1):
    a.ring(x - WIDTH, z, x + WIDTH, z + DEPTH, "iron_bars", y + 1, height)


def stairhouse(a, x, z, y):
    a.ring(x - 3, z + 3, x + 3, z + 14, P["facade"], y + 1, 4)
    a.clear(x - 1, y + 1, z + 3, x + 1, y + 3, z + 3)
    a.tile(x - 4, z + 2, x + 4, z + 15, "polished_andesite", y + 5)
    a.lights(x - 2, z + 4, x + 2, z + 13, y + 5, 4)
    a.cover(x - 3, z + 3, x + 3, z + 14, y + 5)
    a.marker("rooftop", x, y, z + 1)


def ridge(a, near, far, start, rise, y, tile, wall, across="z"):
    """A roof with the same profile from the near to the far gable.

    Rise lists the height of the tiles for each step across the ridge.
    """

    def box(t, low, high, first, last, block):
        if across == "z":
            a.box(first, y + low, start + t, last, y + high, start + t, block)
        else:
            a.box(start + t, y + low, first, start + t, y + high, last, block)

    last = len(rise) - 1
    for t, h in enumerate(rise):
        beside = min(rise[max(0, t - 1)], rise[min(last, t + 1)], h)
        low = min(h, beside + 1)
        for end in (near, far):
            box(t, 1, h, end, end, tile if h - low or h == 1 else wall)
        box(t, low, h, near, far, tile)


def benches(a, x, z, y, offsets):
    for i in offsets:
        a.tile(x + i, z + 19, x + i + 4, z + 19, stairs("spruce", "south"), y + 1)
        for j in (i - 1, i + 5):
            a.put(x + j, y + 1, z + 19, TRIM)
            a.put(x + j, y + 2, z + 19, "azalea_leaves")


def playground(a, x, z, y, color):
    """Junior A. A ball court and a shaded corner behind a high fence."""
    parapet(a, x, z, y, 3)
    stairhouse(a, x, z, y)
    l, r = x - 30, x - 8
    for u in range(l, r + 1):
        for k in range(z + 4, z + 19):
            if a.blocks[u, y, k] == LIGHT:
                continue
            edge = u in (l, r, (l + r) // 2) or k in (z + 4, z + 18)
            a.put(u, y, k, "white_concrete" if edge else "cyan_terracotta")
    for u in (l - 1, r + 1):
        a.box(u, y + 1, z + 11, u, y + 4, z + 11, "polished_andesite")
        a.box(u, y + 4, z + 10, u, y + 5, z + 12, "white_concrete")
    # Hopscotch leads from the stairs to the canopies.
    for n in range(7):
        for k in (z + 16, z + 18) if n % 3 == 2 else (z + 17,):
            if a.blocks[x + 8 + n, y, k] != LIGHT:
                a.put(x + 8 + n, y, k, ("yellow_concrete", "white_concrete")[n % 2])
    for u, shade in ((x + 12, color), (x + 23, "white_wool")):
        for i in (0, 7):
            for k in (z + 4, z + 11):
                a.box(u + i, y + 1, k, u + i, y + 3, k, "dark_oak_fence")
        a.tile(u, z + 4, u + 7, z + 11, shade, y + 4)
        a.tile(u + 2, z + 7, u + 5, z + 8, "birch_planks", y + 1)
        a.tile(u + 2, z + 6, u + 5, z + 6, stairs("birch", "north"), y + 1)
        a.tile(u + 2, z + 9, u + 5, z + 9, stairs("birch", "south"), y + 1)


def skylight(a, l, r, z, y):
    """A glasshouse in place of the ceiling below."""
    a.clear(l + 2, y, z + 3, r - 2, y, z + 12)
    hips(a, l, z + 1, r, z + 14, y + 1, 5, "glass")
    for u in range(l + 5, r - 4, 4):
        a.tile(u, z + 6, u, z + 9, TRIM, y + 5)
        a.put(u, y + 5, z + 7, LIGHT)


def workshop(a, x, z, y, color):
    """Junior B. A glasshouse above the nursery and a saw-tooth roof with northern light."""
    for u in (x - 27, x - 13, x + 13, x + 27):
        for k in (z, z + DEPTH):
            for floor in range(0, y, PITCH):
                a.box(u, floor + 2, k, u, floor + 4, k, "glass")
    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    l, r = x - WIDTH + 1, x - 7
    skylight(a, l, r, z, y)
    for start in (x + 8, x + 16, x + 24):
        for i in range(8):
            h = 1 + i // 2
            a.tile(start + i, z + 2, start + i, z + 20, ROOF, y + h)
            if h > 1:
                a.tile(start + i, z + 2, start + i, z + 20, ROOF, y + h - 1)
                for k in (z + 2, z + 20):
                    a.box(start + i, y + 1, k, start + i, y + h - 1, k, "smooth_stone")
        a.box(start + 7, y + 1, z + 3, start + 7, y + 3, z + 19, "glass")
        for k in (z + 4, z + 11, z + 18):
            a.put(start + 4, y + 3, k, LIGHT)
    for u in range(x - 32, x - 8, 6):
        a.tile(u, z + 18, u + 3, z + 19, color, y + 1)


def pavilions(a, x, z, y, color):
    """Senior A. Tiled hips on both ends with a small court between them."""
    for l, r in ((x - WIDTH, x - 8), (x + 8, x + WIDTH)):
        hips(a, l, z, r, z + DEPTH, y + 1, 5, ROOF)
        for u in (l + 5, r - 5):
            a.put(u, y + 6, z + 11, "gold_block")
        # Lamps in the tiles keep monsters off the roof at night.
        for u in range(l + 3, r, 5):
            for k in (z + 2, z + 11, z + 20):
                a.put(u, y + (5 if k == z + 11 else 3), k, LIGHT)
        for u in (l + 1, r - 1):
            for k in (z + 6, z + 16):
                a.put(u, y + 2, k, LIGHT)
        # A dormer in the middle of each slope faces the campus.
        c = (l + r) // 2
        for k in (z, z + DEPTH):
            a.box(c - 2, y + 1, k, c + 2, y + 3, k, P["main"])
            a.box(c - 1, y + 1, k, c + 1, y + 2, k, "glass")
            a.tile(c - 3, k, c + 3, k, TRIM, y + 4)
    for k in (z, z + DEPTH):
        a.tile(x - 7, k, x + 7, k, "iron_bars", y + 1)
    stairhouse(a, x, z, y)
    for u in (x - 6, x + 3):
        a.tile(u, z + 20, u + 3, z + 20, stairs("spruce", "south"), y + 1)
    a.tile(x - 1, z + 18, x + 1, z + 18, color, y + 1)
    a.tile(x - 1, z + 18, x + 1, z + 18, "flowering_azalea_leaves", y + 2)


def lecture_hall(a, x, z, y, color):
    """Senior B. Windows climb with the seats of the lecture hall below a copper vault."""
    l, r = x - WIDTH, x - 6
    wall = WALLS["senior-b"][0]
    a.clear(l, PITCH, z - 1, r - 1, PITCH, z - 1)
    a.box(l + 1, 1, z, r - 1, 2 * PITCH - 1, z, wall)
    for u in range(27):
        if (u - 7) % 3 == 0:
            a.box(l + 1 + u, 1, z, l + 1 + u, 2 * PITCH - 1, z, TRIM)
        else:
            sill = max(0, (u - 7) // 3) + 3
            a.box(l + 1 + u, sill, z, l + 1 + u, 2 * PITCH - 2, z, "glass")
    # The end wall carries the blackboard. Outside it shows an open book.
    a.box(l, 1, z + 1, l, 2 * PITCH - 1, z + 13, wall)
    a.box(l, 3, z + 2, l, 9, z + 12, color)
    for lo, hi in ((z + 3, z + 6), (z + 8, z + 11)):
        a.box(l, 4, lo, l, 8, hi, "white_concrete")
        for h in (5, 7):
            a.box(l, h, lo + 1, l, h, hi - 1, "polished_andesite")

    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    rise = [1 + round(4 * sqrt(1 - ((k - 11) / 11) ** 2)) for k in range(DEPTH + 1)]
    ridge(a, l, x - 8, z, rise, y, "oxidized_copper", wall)
    for u in (l, x - 8):
        a.box(u, y + 1, z + 8, u, y + 3, z + 14, "glass")
    for u in range(l + 3, x - 8, 5):
        for k in (3, 11, 19):
            a.put(u, y + rise[k], z + k, LIGHT)
    benches(a, x, z, y, (8, 17, 26))
    for u in (x + 12, x + 20, x + 28):
        a.tile(u, z + 5, u + 2, z + 11, "moss_block", y + 1)
        a.ring(u, z + 5, u + 2, z + 11, "stone_brick_slab", y + 1)
        for k in (z + 7, z + 9):
            a.put(u + 1, y + 2, k, "flowering_azalea")


def fairground(a, x, z, y, color):
    """Senior C. Cloths hang from the eaves and stalls fill the roof."""
    cloth = ("orange_wool", "yellow_wool", "white_wool", "magenta_wool")
    piers = [side * d for side in (-1, 1) for d in (6, 13, 20, 27, 34)]
    for n, d in enumerate(piers):
        for k in (z - 1, z + 23):
            if abs(d) == 6:
                continue
            for floor in range(PITCH, y, PITCH):
                a.box(x + d, floor + 1, k, x + d, floor + 5, k, cloth[(n + floor // PITCH) % 4])
    for u in range(-6, 7):
        a.box(x + u, 6, z + 25, x + u, 7, z + 25, cloth[abs(u) % 4])
    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    for n, u in enumerate((-31, -22, -13, 8, 17, 26)):
        left = x + u
        for i in (0, 5):
            a.box(left + i, y + 1, z + 5, left + i, y + 3, z + 5, "spruce_fence")
            a.box(left + i, y + 1, z + 9, left + i, y + 3, z + 9, "spruce_fence")
        for i in range(6):
            a.tile(left + i, z + 4, left + i, z + 10, cloth[n % 2] if i % 2 else "white_wool", y + 4)
        a.tile(left + 1, z + 9, left + 4, z + 9, "birch_planks", y + 1)
        a.put(left + 1, y + 2, z + 9, "lantern")
        a.put(left + 3, y + 2, z + 9, ("cake", "melon", "pumpkin")[n % 3])
        a.put(left + 2, y + 1, z + 5, facing("smoker", "south"))
        a.put(left + 3, y + 1, z + 5, facing("barrel", "south"))
    for u in (-29, -20, -11, 8, 17, 26):
        a.tile(x + u, z + 14, x + u + 3, z + 15, WOOD, y + 1)
        a.tile(x + u, z + 13, x + u + 3, z + 13, stairs("spruce", "north"), y + 1)
        a.tile(x + u, z + 16, x + u + 3, z + 16, stairs("spruce", "south"), y + 1)


def antenna(a, x, z, y, color):
    """Science. Glass tubes climb the piers and an atom marks the end wall. A dish listens to the sky."""
    liquids = ("red", "yellow", "lime", "magenta", "orange")
    for n, d in enumerate(side * d for side in (-1, 1) for d in (13, 20, 27, 34)):
        for k in (z - 1, z + 23):
            for floor in range(PITCH, y, PITCH):
                full = 1 + (n * 2 + floor // PITCH) % 4
                liquid = liquids[(n + floor // PITCH) % 5] + "_stained_glass"
                a.box(x + d, floor + 1, k, x + d, floor + full, k, liquid)
                a.box(x + d, floor + full + 1, k, x + d, floor + 5, k, "glass")
    # Three orbits around a golden nucleus.
    right, middle, center = x + WIDTH, z + 7, 12
    a.box(right, center - 6, middle - 6, right, center + 6, middle + 6, P["facade"])
    for turn in (0, pi / 3, 2 * pi / 3):
        for step in range(120):
            t = 2 * pi * step / 120
            i, j = 6.4 * cos(t), 2.3 * sin(t)
            k, h = round(i * cos(turn) - j * sin(turn)), round(i * sin(turn) + j * cos(turn))
            a.put(right, center + h, middle + k, color)
    for h, k in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        a.put(right, center + h, middle + k, "gold_block")

    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    # The bowl of the radio telescope rests on a drum. Four struts hold its receiver.
    u, k = x + 20, z + 10
    a.box(u - 2, y + 1, k - 2, u + 2, y + 2, k + 2, "polished_andesite")
    a.box(u - 1, y + 3, k - 1, u + 1, y + 3, k + 1, "iron_block")
    for i in range(-8, 9):
        for j in range(-8, 9):
            far = i * i + j * j
            if far <= 68:
                # Each column reaches down to its neighbour nearer to the middle.
                inner = max(0, far - 2 * max(abs(i), abs(j)) + 1)
                block = color if far > 52 else "white_concrete"
                a.box(u + i, y + 4 + inner // 14, k + j, u + i, y + 4 + far // 14, k + j, block)
    for i, j in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        for step in range(1, 6):
            h = y + 11 - step
            a.box(u + i * step, h, k + j * step, u + i * step, h + 1, k + j * step, "iron_bars")
    a.put(u, y + 11, k, "gold_block")
    a.put(u, y + 10, k, LIGHT)
    # Panels lean towards the southern sun.
    for start in (x - 31, x - 21):
        for k in (z + 3, z + 9):
            for step in range(4):
                for i in (0, 8):
                    a.box(start + i, y + 1, k + step, start + i, y + 4 - step, k + step, "iron_block")
                for i in range(1, 8):
                    a.put(start + i, y + 4 - step, k + step, "black_concrete" if i == 4 else "blue_concrete")
                    if step < 3:
                        a.put(start + i, y + 3 - step, k + step, "iron_block")
            a.put(start + 4, y + 1, k + 1, LIGHT)
    # A windmill turns at the corner.
    u, k = x - 30, z + 18
    a.box(u, y + 1, k, u, y + 9, k, "white_concrete")
    a.put(u, y + 9, k + 1, LIGHT)
    a.box(u, y + 10, k + 1, u, y + 13, k + 1, "white_wool")
    for side in (-1, 1):
        for i, h in ((1, 9), (1, 8), (2, 8), (2, 7), (3, 7)):
            a.put(u + side * i, y + h, k + 1, "white_wool")
    benches(a, x, z, y, (-20, 26))


def paintbox(a, x, z, y, color):
    """Arts. Paint runs down the walls, crayons stand on the roof and a golden frame holds the view."""
    paints = ("red", "orange", "yellow", "lime", "light_blue", "blue", "purple", "magenta")
    drops = (9, 4, 14, 6, 11, 3, 8, 17, 5, 12)
    left, right = x - WIDTH, x + WIDTH
    wall = P["facade"]
    edges = [(u, k) for u in range(left, right + 1) for k in (z, z + DEPTH) if (u - left) % 14 in (0, 1, 13)]
    edges += [(left, k) for k in range(z + 1, z + DEPTH)]
    for n, (u, k) in enumerate(edges):
        for h in range(y - drops[n * 3 % 10], y):
            if a.blocks.get((u, h, k)) == wall:
                a.put(u, h, k, paints[n * 3 % 8] + "_concrete")
    # The upper panes of the rooms have the colours of the paint box.
    for n, u in enumerate(range(left + 2, right - 1)):
        for k in (z, z + DEPTH):
            for floor in range(0, y, PITCH):
                if a.blocks[u, floor + 4, k] == "glass" and abs(u - x) > 6:
                    a.put(u, floor + 4, k, paints[(n // 3 + floor // 2) % 8] + "_stained_glass")

    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    crayons = [(u, k) for u in range(left, right + 1, 4) for k in (z, z + DEPTH)]
    crayons += [(u, z + d) for u in (left, right) for d in (4, 8, 14, 18)]
    for n, (u, k) in enumerate(crayons):
        # None stands in the view from the frame.
        if k == z + DEPTH and x + 14 < u < x + 24:
            continue
        paint = paints[n * 3 % 8]
        a.box(u, y + 1, k, u, y + 3, k, paint + "_concrete")
        a.put(u, y + 4, k, "birch_planks")
        a.put(u, y + 5, k, paint + "_wool")
    # The other lamps of the roof do not reach the crayon at this corner.
    a.put(right - 1, y, z + DEPTH - 1, LIGHT)
    skylight(a, left + 1, x - 7, z, y)
    # The mobile in the hall of sculpture hangs from the ridge.
    a.box(left + 6, y, z + 6, left + 6, y + 4, z + 6, "iron_bars")

    # The palette lies flat with a brush across it. From the frame one sees the park as a picture.
    for i in range(-11, 12):
        for j in range(-7, 8):
            inside = (i / 11.5) ** 2 + (j / 7.5) ** 2 <= 1 and (i + 7) ** 2 + (j - 3) ** 2 > 3
            if inside and a.blocks[x + 20 + i, y, z + 10 + j] != LIGHT:
                a.put(x + 20 + i, y, z + 10 + j, "birch_planks")
    blobs = ((-7, -3, "red"), (-2, -6, "orange"), (4, -5, "yellow"), (8, -1, "lime"), (5, 4, "blue"))
    for i, j, paint in blobs:
        a.tile(x + 19 + i, z + 10 + j, x + 21 + i, z + 11 + j, paint + "_wool", y + 1)
    a.tile(x + 14, z + 12, x + 21, z + 12, "birch_planks", y + 1)
    a.put(x + 22, y + 1, z + 12, "iron_block")
    a.tile(x + 23, z + 12, x + 25, z + 12, color, y + 1)
    for u in (x + 14, x + 24):
        a.box(u, y + 1, z + 19, u, y + 7, z + 19, "gold_block")
    for h in (1, 7):
        a.tile(x + 14, z + 19, x + 24, z + 19, "gold_block", y + h)
    benches(a, x, z, y, (-30, -20))


# Each club has a flag of three by five blocks in the letters of WOOLS.
FLAGS = {
    "tea": ("wow", "www", "ggg", "ggg", "wgw"),
    "chess": ("wkw", "kkk", "wkw", "wkw", "kkk"),
    "band": ("skk", "sks", "sks", "kks", "kks"),
    "photo": ("yyr", "kkk", "kwk", "kkk", "yyy"),
    "manga": ("ywy", "yry", "yry", "ywy", "yry"),
    "mystery": ("nnw", "wwn", "wnw", "www", "wnw"),
    "council": ("bbb", "yby", "yyy", "yyy", "bbb"),
    "literature": ("rrw", "rww", "rwr", "rwr", "krr"),
}
BLOSSOM = ("..www..", "www.www", "wwwywww", ".wwwww.", ".ww.ww.")
MASKS = (
    "rrrrrrrrrrrrr",
    "ryyyyrrrrrrrr",
    "yyyyyyrrssssr",
    "ykyykyrssssss",
    "yyyyyyrskssks",
    "kyyyykrssssss",
    "ykkkkyrssssss",
    "ryyyyrrsskkss",
    "rryyrrrskssks",
    "rrrrrrrrssssr",
    "rrrrrrrrrssrr",
)


def teapot(a, x, y, z, color):
    """A pot of six blocks' radius pours into its cup. The room inside opens to the south."""

    def girth(h):
        return 6.4 * sqrt(max(0, 1 - ((h - 4.5) / 4.9) ** 2))

    turns = [pi * n / 4 for n in (-3, -2, -1, 1, 3)]
    for i in range(-6, 7):
        for j in range(-6, 7):
            for h in range(1, 10):
                # Each layer of the wall overlaps the ones below and above it.
                hollow = min(girth(h) - 1.45, girth(max(1, h - 1)) - 0.3, girth(h + 1) - 0.3)
                if not hollow < sqrt(i * i + j * j) <= girth(h):
                    continue
                # Blossoms circle the belly between two bands.
                far = min(abs((atan2(j, i) - turn + pi) % (2 * pi) - pi) for turn in turns) * 6
                petal = far**2 + (h - 5) ** 2
                paint = "gold_block" if petal < 0.5 else "pink_wool" if petal < 3 else "white_concrete"
                a.put(x + i, y + h, z + j, color if h in (2, 8) else paint)
    a.clear(x - 1, y + 1, z + 3, x + 1, y + 3, z + 6)
    a.tile(x - 2, z - 1, x + 2, z + 1, "white_concrete", y + 10)
    a.tile(x - 1, z - 2, x + 1, z + 2, "white_concrete", y + 10)
    a.put(x, y + 11, z, "gold_block")
    a.put(x, y + 12, z, LIGHT)
    for step in range(5):
        wide = 1 if step < 2 else 0
        a.box(x + 6 + step, y + 3 + step, z - wide, x + 6 + step, y + 5 + step, z + wide, "white_concrete")
    a.tile(x - 9, z, x - 6, z, color, y + 7)
    a.box(x - 10, y + 4, z, x - 10, y + 7, z, color)
    a.tile(x - 10, z, x - 6, z, color, y + 3)

    cup = x + 11
    a.tile(cup - 2, z - 2, cup + 2, z + 2, "white_concrete", y + 1)
    a.ring(cup - 2, z - 2, cup + 2, z + 2, "white_concrete", y + 2, 2)
    a.tile(cup - 1, z - 1, cup + 1, z + 1, "orange_terracotta", y + 2)
    for i in (cup - 2, cup + 2):
        for k in (z - 2, z + 2):
            a.clear(i, y + 1, k, i, y + 3, k)
    a.box(cup, y + 3, z, cup, y + 7, z, "orange_stained_glass")

    a.tile(x - 1, z - 2, x + 1, z - 1, "cherry_planks", y + 1)
    a.put(x, y + 2, z - 1, "cake")
    a.put(x - 1, y + 2, z - 2, "lantern")
    a.put(x - 2, y + 1, z - 1, stairs("cherry", "west"))
    a.put(x + 2, y + 1, z - 1, stairs("cherry", "east"))
    a.marker("teapot", x, y, z + 1)


def clubhouse(a, x, z, y, color):
    """Clubs. An open book roofs the poets and a teapot stands on the other half."""
    south = z + DEPTH + 1
    places = [(d, floor, k) for floor in (PITCH, 2 * PITCH) for d in (-20, 20) for k in (z - 1, south)]
    for (d, floor, k), rows in zip(places, FLAGS.values(), strict=True):
        for down, row in enumerate(rows):
            # From the north one reads towards the west.
            for i, letter in enumerate(row if k == south else row[::-1], -1):
                a.put(x + d + i, floor + 5 - down, k, WOOLS[letter])
    # The masks of the theatre laugh and cry on the wall behind its stage.
    right = x + WIDTH
    for down, row in enumerate(MASKS):
        for i, letter in enumerate(row):
            a.put(right, 11 - down, z + 13 - i, WOOLS[letter])

    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    teapot(a, x - 22, y, z + 11, color)
    benches(a, x, z, y, (-32, -18))

    left = x + 7
    rise = [1 + min(t, 27 - t) * 8 // 13 for t in range(28)]
    ridge(a, z, z + DEPTH, left, rise, y, color, "white_concrete", "x")
    for t, h in enumerate(rise):
        for k in (z, z + DEPTH):
            for line in range(1, h, 2):
                a.put(left + t, y + line, k, "smooth_quartz")
        # The covers reach a little beyond the pages.
        beside = min(rise[max(0, t - 1)], rise[min(27, t + 1)], h)
        for k in (z - 1, south):
            a.box(left + t, y + min(h, beside + 1), k, left + t, y + h, k, color)
        # A golden frame and a cherry blossom decorate both of them.
        d = min(t, 27 - t)
        for k in range(1, DEPTH):
            if d in (0, 7, 13) and k in (3, 11, 19):
                a.put(left + t, y + h, z + k, LIGHT)
            elif d in (2, 11) or 2 < d < 11 and k in (1, 21):
                a.put(left + t, y + h, z + k, "gold_block")
            elif 4 <= d <= 8 and 8 <= k <= 14 and BLOSSOM[8 - d][k - 8] != ".":
                a.put(left + t, y + h, z + k, WOOLS[BLOSSOM[8 - d][k - 8]])
    a.box(left + 13, y + 2, south + 1, left + 13, y + 9, south + 1, "red_wool")


FACADES = {
    "clubs": clubhouse,
    "sciences": antenna,
    "arts": paintbox,
    "junior-a": playground,
    "junior-b": workshop,
    "senior-a": pavilions,
    "senior-b": lecture_hall,
    "senior-c": fairground,
}
