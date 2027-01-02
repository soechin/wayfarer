"""The road along the southern wall, and the shops that face the gate across it.

The shops belong to the town, so none of them looks like the school.
"""

from components.blocks import LIGHT, PITCH, between, facing, stairs
from components.roofs import hips

from .facades import ridge
from .fittings import Room
from .grounds import boughs, lamp
from .labels import labels, names
from .model import CFG, ROOF, TRIM, WOOD, P, Part
from .residences import gable, lamps
from .signs import plate

EDGE = CFG["size"] - 1
# From the wall to the south: pavement, road, pavement, shops.
NEAR = EDGE + 1, EDGE + 5
ROAD = EDGE + 6, EDGE + 18
FAR = EDGE + 19, EDGE + 23
FRONT = EDGE + 24
GATE = 250
# Half a block below the pavement, so there is a kerb without a jump.
ASPHALT = "blackstone_slab"
PAINT = "smooth_quartz_slab"
DARK = "dark_oak_planks"
# Where the shops stand. No tree of the street hides them.
SHOPS = 168, 311


def crossing(a):
    """It leads from the gate to the convenience store. Its bars lie along the road."""
    a.tile(GATE - 15, ROAD[0], GATE + 15, ROAD[1], ASPHALT)
    for z in range(ROAD[0] + 1, ROAD[1], 2):
        a.tile(GATE - 8, z, GATE + 8, z, PAINT)
    # Traffic keeps to the left and stops in front of it.
    middle = sum(ROAD) // 2
    a.tile(GATE - 13, ROAD[0] + 1, GATE - 12, middle - 1, PAINT)
    a.tile(GATE + 12, middle + 1, GATE + 13, ROAD[1] - 1, PAINT)


def bus_stop(a):
    """Beside the convenience store, with a shelter back from the pavement."""
    a.box(231, 1, FAR[0], 231, 2, FAR[0], "dark_oak_fence")
    a.put(231, 3, FAR[0], "white_concrete")
    a.put(231, 4, FAR[0], "orange_concrete")
    for z, side in ((FAR[0] - 1, "north"), (FAR[0] + 1, "south")):
        plate(a, 231, 3, z, side, "sign.bus")
    for x in (228, 234):
        for z in (FRONT, FRONT + 2):
            a.box(x, 1, z, x, 3, z, "dark_oak_fence")
    a.box(229, 1, FRONT + 2, 233, 3, FRONT + 2, "glass")
    a.tile(229, FRONT + 1, 233, FRONT + 1, stairs("spruce", "south"), 1)
    a.tile(227, FRONT - 1, 235, FRONT + 3, DARK, 4)
    a.put(231, 4, FRONT + 1, LIGHT)
    for x in range(228, 236, 2):
        a.tile(x, FRONT + 6, x, FRONT + 8, "iron_bars", 1)
    a.tile(230, FRONT + 12, 232, FRONT + 14, "moss_block")
    boughs(a, 231, FRONT + 13, 1)
    a.marker("bus stop", 231, 0, FRONT)


def street():
    a = Part("south-street")
    for first, last in (NEAR, FAR):
        a.tile(0, first, EDGE, last, P["path"])
    for z in (NEAR[1], FAR[0]):
        a.tile(0, z, EDGE, z, "polished_andesite")
    a.tile(0, ROAD[0], EDGE, ROAD[1], ASPHALT)
    for z in (ROAD[0] + 1, ROAD[1] - 1):
        a.tile(0, z, EDGE, z, PAINT)
    for x in range(1, EDGE - 1, 6):
        a.tile(x, sum(ROAD) // 2, x + 2, sum(ROAD) // 2, PAINT)
    crossing(a)
    # Alleys between the shops, and the yard of the bus stop.
    for x, X, Z in ((189, 192, 13), (210, 213, 14), (225, 236, 10), (264, 269, 14), (289, 292, 14)):
        a.tile(x, FRONT, X, FRONT + Z, "stone_bricks")
    bus_stop(a)
    # Design choice. Trees and lamps take turns, ten blocks apart, and keep clear of the gate and the lamps on the wall.
    for side in (-1, 1):
        for n, d in enumerate(range(45, GATE, 20)):
            x = GATE + side * d
            for z in (NEAR[1] - 1, FAR[0] + 1):
                if z < ROAD[0] or not SHOPS[0] <= x <= SHOPS[1]:
                    a.tile(x - 1, z - 1, x + 1, z + 1, "moss_block")
                    boughs(a, x, z, n + side)
        for d in range(15, GATE, 20):
            for z in (NEAR[1], FAR[0]):
                lamp(a, GATE + side * d, z)
    a.marker("crossing", GATE, 0, sum(ROAD) // 2)
    for x in (0, EDGE):
        for z in (NEAR[0], sum(ROAD) // 2, FAR[1]):
            a.marker("street", x, 0, z)
    return a


def house(r, w, d, floor, *walls):
    """A shop with these wall blocks from the ground floor up. Returns the height of its last ceiling."""
    a, x, z = r.a, r.x, r.z
    a.tile(x, z, x + w, z + d, floor)
    for n, wall in enumerate(walls):
        y = n * PITCH
        a.ring(x, z, x + w, z + d, wall, y + 1, PITCH - 1)
        a.tile(x, z, x + w, z + d, WOOD, y + PITCH)
        a.lights(x + 3, z + 3, x + w - 2, z + d - 2, y + PITCH, 4)
    top = len(walls) * PITCH
    a.cover(x, z, x + w, z + d, top)
    a.marker(a.name, x + w // 2, 0, z + 2)
    return top


def name(a, x, *more):
    """The sign of a shop beside its door."""
    a.sign(x, 3, FRONT - 1, "north", names[a.name], *more)


def upstairs(r, w, d):
    """Stairs at the east wall to where the owner lives. Returns that room."""
    u, v = w - 3, d - 3
    r.a.flight(r.x + u, 0, r.z + v)
    home = Room(r.a, r.x, PITCH, r.z, "white")
    home.line(u - 1, v - 4, u - 1, v + 1, "dark_oak_fence")
    home.line(u, v + 1, w - 1, v + 1, "dark_oak_fence")
    home.mark("home", 8, 4)
    return home


def kitchen(home, u, v):
    """Along the back wall."""
    home.line(u, v, u + 4, v, "birch_planks")
    home.item(u + 1, v, facing("smoker", home.back))
    home.item(u + 3, v, "cauldron")
    home.item(u, v, "barrel[facing=north]", 2)


def table(r, u, v, top="spruce_slab"):
    """A low table with a cushion on each side."""
    r.line(u, v, u + 1, v, top)
    for i, j in ((u, v - 1), (u + 1, v + 1)):
        r.item(i, j, "red_carpet")


# What a chain of stores puts above its windows, from the bottom up.
STRIPES = ("white_concrete", "red_concrete", "green_concrete", "orange_concrete")
SEVEN = (
    "wwwwwww",
    "wooooow",
    "wwwwoow",
    "gggrrgg",
    "wwrrwww",
    "wwrrwww",
    "wwwwwww",
)
DRINKS = ("lime", "orange", "brown", "white", "red", "light_blue")
SNACKS = ("red", "yellow", "orange", "lime", "light_blue", "pink")


def convenience_store():
    a = Part("convenience-store")
    r = Room(a, GATE - 13, 0, FRONT, "green")
    w, d, white = 26, 15, "white_concrete"
    a.tile(r.x, r.z, r.x + w, r.z + d, "polished_diorite")
    a.ring(r.x, r.z, r.x + w, r.z + d, white, 1, 4)
    r.line(1, 0, w - 1, 0, "glass", 1, 4)
    for u in (5, 10, 16, 21):
        r.line(u, 0, u, 0, white, 1, 4)
    # The doors stand back by one block and open by themselves for whoever steps in front of them.
    r.clear(11, 0, 15, 0, 4)
    r.line(11, 1, 15, 1, "glass", 1, 2)
    r.line(11, 1, 15, 1, white, 3, 4)
    for u in (12, 14):
        a.door(r.x + u, 0, r.z + 1, "south", material="iron")
        r.items([(u, 0), (u, 2)], "stone_pressure_plate")
    a.tile(r.x, r.z, r.x + w, r.z + d, white, 5)
    a.lights(r.x + 1, r.z + 3, r.x + w - 1, r.z + d - 3, 5, 4)
    a.cover(r.x, r.z, r.x + w, r.z + d, 5)
    for y, stripe in enumerate(STRIPES, 5):
        a.ring(r.x - 1, r.z - 1, r.x + w + 1, r.z + d + 1, stripe, y)
    # Lamps in the white band light the pavement at night.
    r.items([(2, -1), (7, -1), (19, -1), (24, -1)], LIGHT, 5)
    colors = {"w": white, "o": "orange_concrete", "r": "red_concrete", "g": "green_concrete"}
    # Who reads it looks south and has the east on the left.
    r.picture(10, -2, 10, [row[::-1] for row in SEVEN], colors=colors)
    for u in (4, 20):
        r.line(u, 9, u + 2, 11, "iron_block", 6, 6)
    name(a, r.x + 10, labels["sign.branch"])
    r.items([(2, -1), (3, -1), (4, -1)], "cauldron")
    # Seats at the window, magazines and a cash machine.
    r.line(1, 1, 8, 1, "birch_planks")
    for u in (2, 4, 6, 8):
        r.seat(u, 2)
    r.line(17, 1, 23, 1, "bookshelf")
    for h, block in enumerate(("iron_block", "light_blue_concrete", "blue_concrete"), 1):
        r.item(25, 2, block, h)
    for row, v in enumerate((5, 9)):
        r.line(3, v, 15, v, TRIM)
        for u in between(3, 15):
            r.item(u, v, SNACKS[(u // 2 + 3 * row) % len(SNACKS)] + "_wool", 2)
        for u in (2, 16):
            r.line(u, v, u, v, "green_concrete", 1, 2)
    # Drinks behind glass along the back wall.
    r.line(1, 13, 17, 14, white, 1, 4)
    for u in between(2, 16):
        if u % 5 != 1:
            r.line(u, 13, u, 13, "glass", 1, 3)
            for h in (1, 2, 3):
                r.item(u, 14, DRINKS[(u // 2 + h * 2) % len(DRINKS)] + "_stained_glass", h)
        else:
            r.item(u, 13, LIGHT, 4)
    # Fried food, the till, stewed food and coffee on the counter. Ovens stand behind it.
    r.line(19, 5, 19, 11, TRIM)
    r.line(20, 5, 25, 5, TRIM)
    r.line(19, 6, 19, 7, "orange_stained_glass", 2, 2)
    r.item(19, 8, "black_concrete", 2)
    r.item(19, 10, "cauldron")
    r.item(21, 5, "polished_blackstone", 2)
    r.item(23, 5, "brewing_stand", 2)
    r.line(18, 13, 25, 14, white, 1, 4)
    r.line(21, 12, 25, 12, TRIM)
    r.items([(22, 12), (24, 12)], facing("smoker", r.back), 2)
    a.marker(a.name, GATE, 0, r.z + 7)
    return a


def bookshop():
    a = Part("bookshop")
    r = Room(a, 193, 0, FRONT, "brown")
    w, d = 16, 13
    top = house(r, w, d, "spruce_planks", "stripped_spruce_wood", "stripped_spruce_wood")
    for u in (0, 6, 9, w):
        r.line(u, 0, u, 0, DARK, 1, top)
    r.line(1, 0, w - 1, 0, DARK, 5, 5)
    for u, U in ((1, 5), (10, 15)):
        r.line(u, 0, U, 0, "glass", 2, 4)
        r.line(u, 0, U, 0, "glass", 8, 10)
    r.line(7, 0, 8, 0, "glass", 8, 10)
    for u in (7, 8):
        a.door(r.x + u, 0, r.z, "south")
    r.line(-1, -1, w + 1, -1, "dark_oak_slab", 6, 6)
    for x in (r.x, r.x + w):
        a.box(x, 8, r.z + 5, x, 9, r.z + 8, "glass")
    for u in (3, 9):
        r.line(u, d, u + 2, d, "glass", 8, 9)
    rise = gable(d + 3)
    ridge(a, r.x, r.x + w, r.z - 1, rise, top, ROOF, "stripped_spruce_wood")
    lamps(a, r.x, r.x + w, r.z - 1, rise, top, "z")
    name(a, r.x + 6)
    # Today's magazines lie on the boxes in front.
    for u, U in ((2, 4), (11, 14)):
        r.line(u, -1, U, -1, "bookshelf")
        for i in between(u, U):
            r.item(i, -1, ("red", "white", "yellow", "light_blue")[i % 4] + "_carpet", 2)
    # Shelves leave just enough room to pass between them.
    r.line(1, 2, 1, 11, "bookshelf", 1, 4)
    for u in (4, 7, 10):
        r.line(u, 3, u, 7, "bookshelf", 1, 3)
    r.line(13, 2, 15, 2, "spruce_planks")
    r.items([(13, 2), (15, 2)], "white_carpet", 2)
    r.item(14, 2, "pink_carpet", 2)
    r.line(3, 10, 8, 10, DARK)
    r.item(4, 10, "lantern", 2)
    r.item(7, 10, "black_concrete", 2)
    r.line(3, 12, 8, 12, "bookshelf", 1, 3)
    home = upstairs(r, w, d)
    # The owner reads, too.
    home.line(1, 2, 1, 7, "bookshelf", 1, 4)
    home.line(6, 1, 9, 1, "oak_planks")
    home.item(8, 1, "lantern", 2)
    home.seat(7, 2)
    table(home, 5, 6)
    home.bed(2, 10, "west", "brown")
    kitchen(home, 4, 12)
    return a


def mannequin(r, u, v, top, bottom):
    for h, block in enumerate((bottom, top, "birch_planks"), 1):
        r.item(u, v, block, h)


def uniform_shop():
    a = Part("uniform-shop")
    r = Room(a, 172, 0, FRONT, "blue")
    w, d, wall = 16, 13, "smooth_sandstone"
    top = house(r, w, d, "birch_planks", wall, wall)
    # Pale plaster with white corners and a white band between the floors.
    for u in (0, w):
        for v in (0, d):
            r.line(u, v, u, v, TRIM, 1, top - 1)
    a.ring(r.x - 1, r.z - 1, r.x + w + 1, r.z + d + 1, TRIM, 6)
    for u, U in ((1, 6), (10, 15)):
        r.line(u, 0, U, 0, "glass", 1, 4)
    a.door(r.x + 8, 0, r.z, "south")
    for u in (2, 7, 12):
        r.line(u, 0, u + 2, 0, "glass", 8, 10)
        if u < 12:
            r.line(u, d, u + 2, d, "glass", 8, 9)
    for x in (r.x, r.x + w):
        a.box(x, 8, r.z + 5, x, 9, r.z + 7, "glass")
    hips(a, r.x - 1, r.z - 1, r.x + w + 1, r.z + d + 1, top + 1, 4, "brown_terracotta")
    name(a, r.x + 7)
    # Winter and summer uniforms in the windows.
    mannequin(r, 2, 1, "blue_wool", "gray_wool")
    mannequin(r, 5, 1, "blue_wool", "blue_concrete")
    mannequin(r, 11, 1, "white_wool", "gray_wool")
    mannequin(r, 14, 1, "white_wool", "light_blue_concrete")
    # Two places to try them on, each with a curtain and a mirror.
    for v in (5, 8):
        r.line(1, v - 1, 3, v - 1, "birch_planks", 1, 3)
        r.line(1, v, 1, v + 1, "light_blue_stained_glass", 2, 3)
        r.line(3, v, 3, v + 1, "red_wool", 3, 3)
        r.line(3, v, 3, v, "red_wool", 1, 2)
    r.line(1, 10, 3, 10, "birch_planks", 1, 3)
    for u, color in enumerate(("blue", "white", "gray", "black", "red", "light_blue", "green"), 2):
        r.line(u, 12, u, 12, color + "_wool", 1, 1 + u % 3)
    r.line(7, 7, 9, 7, DARK)
    r.item(7, 7, "white_carpet", 2)
    r.item(9, 7, "black_concrete", 2)
    home = upstairs(r, w, d)
    # Here the uniforms are sewn.
    home.line(3, 1, 9, 1, "oak_planks")
    for u, color in ((4, "blue"), (6, "white"), (8, "blue")):
        home.item(u, 1, color + "_carpet", 2)
        home.seat(u, 2)
    home.item(1, 1, facing("loom", "south"))
    home.line(1, 3, 1, 5, "barrel[facing=east]", 1, 2)
    table(home, 6, 7)
    home.bed(2, 10, "west", "light_blue")
    kitchen(home, 4, 12)
    return a


PENS = ("red", "blue", "green", "black", "orange", "purple", "pink", "cyan")


def stationer():
    a = Part("stationer")
    r = Room(a, 293, 0, FRONT, "green")
    w, d = 14, 13
    top = house(r, w, d, "oak_planks", "white_concrete", "white_concrete")
    for u, U in ((1, 5), (9, 13)):
        r.line(u, 0, U, 0, "glass", 2, 4)
    for u in (3, 9):
        r.line(u, 0, u + 2, 0, "glass", 8, 10)
        r.line(u - 1, d, u + 1, d, "glass", 8, 9)
    for x in (r.x, r.x + w):
        a.box(x, 8, r.z + 5, x, 9, r.z + 7, "glass")
    a.door(r.x + 7, 0, r.z, "south")
    for u in between(0, w):
        shade = ("green" if u % 2 else "white") + "_wool"
        r.item(u, -1, shade, 5)
        r.line(u, -2, u, -2, shade, 4, 5)
    hips(a, r.x - 1, r.z - 1, r.x + w + 1, r.z + d + 1, top + 1, 4, "dark_prismarine")
    name(a, r.x + 6)
    # Pens by colour at the window, paper in the drawers and paint at the back.
    for u, U in ((1, 5), (9, 13)):
        r.line(u, 1, U, 1, "birch_planks")
        for i in between(u, U):
            r.item(i, 1, PENS[i % len(PENS)] + "_candle", 2)
    r.line(1, 4, 1, 10, facing("barrel", "east"), 1, 3)
    for v in (4, 7):
        r.line(4, v, 7, v, "birch_planks")
    r.items([(4, 4), (5, 4), (6, 7)], "white_carpet", 2)
    r.items([(7, 4), (4, 7)], "yellow_carpet", 2)
    r.line(2, 12, 8, 12, "spruce_planks")
    for u in between(2, 8):
        r.item(u, 12, ("red", "orange", "yellow", "lime", "light_blue", "blue", "purple")[u - 2] + "_concrete", 2)
    r.line(4, 10, 7, 10, DARK)
    r.item(5, 10, "black_concrete", 2)
    home = upstairs(r, w, d)
    # A family with children.
    home.line(1, 1, 5, 1, "oak_planks")
    home.items([(2, 1), (4, 1)], "white_carpet", 2)
    for u in (2, 4):
        home.seat(u, 2)
    table(home, 5, 6)
    for v, color in ((4, "lime"), (6, "yellow")):
        home.bed(2, v, "west", color)
    kitchen(home, 3, 12)
    return a


def diner():
    a = Part("diner")
    r = Room(a, 270, 0, FRONT, "red")
    w, d = 18, 14
    top = house(r, w, d, "polished_andesite", "spruce_planks")
    for u in (0, 4, 8, 11, 15, w):
        r.line(u, 0, u, 0, DARK, 1, 5)
    for u, U in ((1, 3), (5, 7), (12, 14), (16, 17)):
        r.line(u, 0, U, 0, "glass", 2, 3)
    for x in (r.x, r.x + w):
        for v in (4, 8):
            a.box(x, 2, r.z + v, x, 3, r.z + v + 1, "glass")
    for u in (9, 10):
        a.door(r.x + u, 0, r.z, "south")
    # A curtain over the door and lanterns under the eaves say that it is open.
    r.line(9, -1, 10, -1, "blue_wool", 3, 3)
    r.line(-1, -1, w + 1, -1, "dark_oak_slab", 5, 5)
    r.items([(7, -1), (12, -1)], "lantern[hanging=true]", 4)
    rise = gable(d + 5)
    ridge(a, r.x, r.x + w, r.z - 2, rise, top, ROOF, "spruce_planks")
    lamps(a, r.x, r.x + w, r.z - 2, rise, top, "z")
    name(a, r.x + 8)
    # Seats at the counter look into the kitchen.
    r.line(2, 9, 12, 9, "stripped_spruce_wood")
    for u in range(3, 13, 2):
        r.seat(u, 8, r.back, "spruce_stairs")
        r.item(u, 9, "white_carpet", 2)
    for u, block in ((3, "smoker"), (5, "smoker"), (9, "furnace")):
        r.item(u, 13, facing(block, r.back))
    r.items([(4, 13), (7, 13), (11, 13)], "cauldron")
    r.line(13, 13, 16, 13, facing("barrel", r.back), 1, 2)
    plate(a, r.x + 6, 3, r.z + 13, "north", "sign.menu")
    # Straw mats with low tables in one corner, chairs in the other.
    r.floor(13, 2, 17, 8, "bamboo_planks")
    for v in (3, 7):
        table(r, 15, v, "cherry_slab")
    for v in (2, 5):
        r.line(3, v, 4, v, "oak_planks")
        r.seat(2, v, "west")
        r.seat(5, v, "east")
    return a


def dumpling_shop():
    a = Part("dumpling-shop")
    r = Room(a, 214, 0, FRONT, "pink")
    w, d = 10, 9
    top = house(r, w, d, "spruce_planks", "birch_planks")
    for u in (0, 4, 9, w):
        r.line(u, 0, u, 0, DARK, 1, 5)
    a.door(r.x + 2, 0, r.z, "south")
    # The window where they are sold, below a red cloth.
    r.clear(5, 0, 8, 0, 3)
    r.line(5, 0, 8, 0, DARK)
    r.line(4, -1, 9, -1, "red_wool", 4, 4)
    r.items([(6, 0), (8, 0)], "cake", 2)
    for x in (r.x, r.x + w):
        a.box(x, 2, r.z + 4, x, 3, r.z + 6, "glass")
    hips(a, r.x - 1, r.z - 1, r.x + w + 1, r.z + d + 1, top + 1, 3, "mud_bricks")
    name(a, r.x + 3)
    r.line(4, -1, 5, -1, stairs("spruce", "south"))
    # Three dumplings on a skewer stand for the trade.
    r.item(10, -1, "birch_fence")
    for h, color in enumerate(("lime", "white", "pink"), 2):
        r.item(10, -1, color + "_wool", h)
    r.line(9, 2, 9, 3, facing("smoker", "west"))
    r.item(9, 4, "cauldron")
    r.line(5, 5, 9, 5, DARK)
    r.item(7, 5, "lantern", 2)
    r.line(7, 8, 9, 8, facing("barrel", r.back), 1, 2)
    for v in (4, 7):
        r.item(2, v, "cherry_slab")
        r.seat(1, v, "west", "cherry_stairs")
        r.seat(3, v, "east", "cherry_stairs")
    return a


def town():
    yield street()
    yield convenience_store()
    yield bookshop()
    yield stationer()
    yield diner()
    yield dumpling_shop()
    yield uniform_shop()
