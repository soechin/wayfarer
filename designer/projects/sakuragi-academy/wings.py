"""Teaching bars, residence halls and covered skybridges."""

from components.blocks import LIGHT, PITCH, between, facing, stairs

from .facades import DEPTH, FACADES, WALLS, WIDTH
from .homerooms import HOMEROOMS
from .labels import names
from .model import CFG, TRIM, WOOD, P, Part
from .residences import HOUSES, balconies
from .rooms import furnish
from .signs import entrance, plate, room, storey

# Rooms west and east of the stairs on each floor. A single name fills both bays,
# and none leaves the space to the hall below. No homeroom has another as its neighbour.
PLANS = {
    "clubs": [
        (["band", "photo"], ["theatre"]),
        (["tea", "chess"], []),
        (["manga", "mystery"], ["council", "literature"]),
    ],
    "sciences": [
        (["helix"], ["elements"]),
        ([], ["chemistry", "crystals"]),
        (["physics"], ["computers", "arena"]),
        (["bakery", "insects"], ["space"]),
    ],
    "arts": [
        (["orchestra"], ["pottery", "glassworks"]),
        (["weaving", "studio"], ["atelier"]),
        (["sculpture"], ["darkroom", "animation"]),
        ([], ["monsters"]),
    ],
    "junior-a": [
        (["arrivals"], ["april", "shop"]),
        (["materials", "june"], ["games"]),
        (["study"], ["october", "records"]),
    ],
    "junior-b": [
        (["woodshop"], ["may", "repairs"]),
        (["models", "july"], ["canteen"]),
        (["nursery"], ["november", "specimens"]),
    ],
    "senior-a": [
        (["foyer"], ["september", "careers"]),
        (["saloon"], ["august", "pantry"]),
        (["press", "january"], ["dance"]),
    ],
    "senior-b": [
        (["lecture"], ["december", "seminar"]),
        ([], ["geography"]),
        (["court"], ["february", "listening"]),
    ],
    "senior-c": [
        (["haunted"], ["march", "gallery"]),
        (["cafe"], ["maze"]),
        (["concert"], ["fortune", "backstage"]),
    ],
    "dorm-maple": [
        (["hearth"], ["supper"]),
        (["reader", "tailor"], ["treehouse"]),
        (["camper"], ["painter", "musician"]),
        (["collector", "jam"], ["autumn"]),
    ],
    "dorm-pine": [
        (["bathhouse"], ["banquet"]),
        (["futons"], ["calligrapher", "karuta"]),
        (["zen"], ["bonsai", "swordsman"]),
    ],
    "dorm-iris": [
        (["aquarium"], ["laundry", "florist"]),
        (["cabin", "canopy"], ["breakfast"]),
        (["lagoon"], ["twins", "diver"]),
    ],
    "dorm-snow": [
        (["lodge"], ["skis", "mailroom"]),
        (["sleeper"], ["kotatsu", "cocoa"]),
        (["igloo", "stargazer"], ["snowball"]),
        (["exam", "messy"], ["attic"]),
    ],
}
# Objects between two doors on the corridor. Neighbours and the floors above each other differ.
SHOWCASES = {
    "science": (
        ("amethyst_block", "glass", "oxidized_copper", "glass", "gold_block"),
        ("brewing_stand", "lime_stained_glass", "brewing_stand", "orange_stained_glass", "brewing_stand"),
        ("bone_block", "dead_brain_coral_block", "glass", "bone_block", "cobweb"),
        ("iron_block", facing("end_rod", "up"), "note_block", facing("end_rod", "up"), "iron_block"),
        ("azalea_leaves", "oak_leaves", "lantern", "flowering_azalea_leaves", "azalea_leaves"),
    ),
    "arts": (
        ("orange_terracotta", "brown_terracotta", "cauldron", "red_terracotta", "pink_terracotta"),
        ("quartz_pillar", facing("carved_pumpkin", "south"), "quartz_pillar", "calcite", "quartz_pillar"),
        tuple(color + "_stained_glass" for color in ("red", "yellow", "lime", "cyan", "purple")),
        ("pink_wool", "yellow_wool", "white_wool", "light_blue_wool", "magenta_wool"),
        ("note_block", "jukebox", "lantern", "jukebox", "note_block"),
    ),
    "club": (
        ("gold_block", "bookshelf", "iron_block", "bookshelf", "gold_block"),
        ("cake", "lantern", "cake", "lantern", "cake"),
        ("smooth_quartz", "polished_deepslate", "smooth_quartz", "polished_deepslate", "smooth_quartz"),
        ("cherry_leaves", "cauldron", "flowering_azalea_leaves", "cauldron", "cherry_leaves"),
        ("target", "white_wool", "note_block", "white_wool", "target"),
    ),
}


def washroom(a, x, z, y):
    # The eastern aisle stays open along the full length of the main stairs.
    a.box(x - 2, y + 1, z + 5, x - 2, y + 5, z + 12, TRIM)
    for k in (z + 5, z + 12):
        a.box(x - 5, y + 1, k, x - 3, y + 5, k, TRIM)
        a.put(x - 4, y + 4, k, "white_stained_glass")
    a.door(x - 4, y, z + 12, "north", material="birch")
    a.put(x - 4, y + 1, z + 6, stairs("quartz", "north"))
    a.put(x - 4, y + 2, z + 5, TRIM)
    a.put(x - 5, y + 1, z + 10, "cauldron")
    a.put(x - 6, y + 2, z + 10, "light_blue_stained_glass")
    a.put(x - 6, y + 3, z + 10, LIGHT)
    a.marker("washroom", x - 4, y, z + 9)
    plate(a, x - 3, y + 3, z + 13, "south", "sign.washroom")


def bays(a, u, y, z, wall, stripe, glass):
    """Windows on both sides of the rooms and the corridor for a pair of bays. The signs hang beside the doors."""
    for left in (u, u + 14):
        for k in (z, z + 15, z + 22):
            a.box(left + 2, y + 2, k, left + 12, y + 4, k, glass)
            a.box(left + 7, y + 2, k, left + 7, y + 4, k, wall)
            a.tile(left + 1, k, left + 13, k, stripe if k != z + 15 else WOOD, y + 1)
        for u in (left + 4, left + 10):
            a.box(u, y + 2, z + 15, u, y + 4, z + 15, wall)


def wing(key, x, z, levels, color, use):
    a = Part(key)
    left, right = x - WIDTH, x + WIDTH
    stripe = color + "_concrete"
    house = HOUSES.get(key)
    walls = house.walls if house else WALLS.get(key, [P["facade"]])
    plan = PLANS[key]
    if len(plan) != levels:
        raise ValueError("The plan of " + key + " does not match its floors")
    glass = "light_blue_stained_glass" if use == "science" else house.window if house else "glass"
    top = PITCH * levels
    for y in range(0, top + 1, PITCH):
        a.tile(left, z, right, z + DEPTH, WOOD if y < top else "smooth_stone", y)
        a.tile(left + 1, z + 16, right - 1, z + 21, "polished_diorite", y)
        a.ring(left, z, right, z + DEPTH, TRIM, y)
        if y:
            a.lights(left + 3, z + 2, right - 2, z + 20, y, 4)
            for k in (z - 1, z + 23):
                a.tile(left, k, right, k, "quartz_slab", y)
    for n, sides in enumerate(plan):
        y = n * PITCH
        wall = walls[min(n, len(walls) - 1)]
        a.ring(left, z, right, z + DEPTH, wall, y + 1, 5)
        a.box(left, y + 1, z + 15, right, y + 5, z + 15, wall)
        for u in (left, x - 6, x + 6, right):
            a.box(u, y + 1, z, u, y + 5, z + 15, wall)
        for side, (u, rooms) in enumerate(zip((left, x + 6), sides, strict=True)):
            bays(a, u, y, z, wall, stripe, glass)
            if not rooms and plan[n - 1][side] == ["lecture"]:
                # A glazed gallery overlooks the hall. Its door opens on the highest seats.
                a.box(u + 1, y + 2, z + 15, u + 25, y + 4, z + 15, glass)
                a.door(u + 27, y, z + 15, "north", material="birch")
                room(a, u + 26, y + 3, z + 16, "south", "lecture", True)
                continue
            for dx in (3, 11, 17, 25):
                a.door(u + dx, y, z + 15, "north", material="birch")
            halls = rooms or plan[n - 1][side]
            for i, kind in zip((4, 18 if len(halls) == 2 else 24), halls * 2):
                room(a, u + i, y + 3, z + 16, "south", kind, not rooms)
            if len(rooms) == 2:
                a.box(u + 14, y + 1, z + 1, u + 14, y + 5, z + 14, wall)
            for i, kind in enumerate(rooms):
                start = u + 14 * i
                furnish(a, start + 1, y, z + 1, kind, color)
                if kind in HOMEROOMS:
                    a.tile(start + 5, z + 16, start + 9, z + 16, facing("barrel", "south"), y + 1)
            if use in SHOWCASES:
                for i in (0, 1):
                    a.tile(u + 14 * i + 5, z + 16, u + 14 * i + 9, z + 16, "dark_oak_planks", y + 1)
                    for d, item in enumerate(SHOWCASES[use][(n + 2 * side + i) % 5], 5):
                        a.put(u + 14 * i + d, y + 2, z + 16, item)
        for k in (z, z + 22):
            a.box(x - 5, y + 1, k, x + 5, y + 5, k, glass)
            for dx in (-6, -2, 2, 6):
                a.box(x + dx, y + 1, k, x + dx, y + 5, k, TRIM if abs(dx) == 2 else stripe)
        for u in (left, right):
            for k in (3, 9, 17):
                a.box(u, y + 2, z + k, u, y + 4, z + k + 3, glass)
            a.box(u, y + 1, z + 14, u, y + 5, z + 14, stripe)
        a.clear(x - 5, y + 1, z + 15, x + 5, y + 5, z + 15)
        if not n:
            for dx in (-4, -3, 3, 4):
                a.door(x + dx, 0, z, "south", True)
                a.door(x + dx, 0, z + DEPTH, "north", True)
            for u in (x - 2, x + 2):
                entrance(a, u, z - 1, "north")
                entrance(a, u, z + 23, "south")
            for k in (z - 3, z + 23):
                a.tile(x - 6, k, x + 6, k + 2, TRIM, 5)
                for u in (x - 6, x + 6):
                    a.box(u, 0, k + 1, u, 4, k + 1, "polished_andesite")
        # The second floor is continuous with a matching gallery on the adjacent wing.
        if n == 1:
            for wall_z, end in ((z, "north"), (z + 22, "south")):
                if (key, end) in PORTS:
                    a.clear(x + 3, y + 1, wall_z, x + 5, y + 4, wall_z)
                    k = wall_z + (-1 if end == "north" else 1)
                    a.tile(x + 2, k, x + 6, k, TRIM, y)
                    inside, side = (z + 1, "south") if end == "north" else (z + 21, "north")
                    plate(a, x + 2, y + 3, inside, side, "sign.bridge", to=names[PORTS[key, end]])
            for u, end in ((left, "west"), (right, "east")):
                if (key, end) in PORTS:
                    a.clear(u, y + 1, z + 17, u, y + 4, z + 19)
                    inside, side = (left + 1, "east") if end == "west" else (right - 1, "west")
                    plate(a, inside, y + 3, z + 21, side, "sign.bridge", to=names[PORTS[key, end]])
        a.flight(x - 1, y, z + 11)
        for u in (x - 2, x + 2):
            a.tile(u, z + 6, u, z + 11, "iron_bars", y + 7)
        washroom(a, x, z, y)
        if house and n:
            balconies(a, x, z, y, house)
        a.marker("hall", x, y, z + 18)
        storey(a, x - 6, y + 3, z + 16, "south", n + 1)
    a.cover(left, z, right, z + DEPTH, top, top + 5)
    if house:
        house.roof(a, x, z, top)
    else:
        FACADES[key](a, x, z, top, stripe)
    return a


LINKS = [
    ("junior-a", "junior-b", "south"),
    ("junior-b", "clubs", "south"),
    ("senior-a", "senior-b", "south"),
    ("senior-b", "senior-c", "south"),
    ("junior-a", "sciences", "east"),
    ("arts", "senior-a", "east"),
]
# Where the bridge on each side of a building leads to.
PORTS = {(first, direction): last for first, last, direction in LINKS}
PORTS.update({(last, "north" if side == "south" else "west"): first for first, last, side in LINKS})


def bridges():
    locations = {key: (x, z) for key, x, z, *_ in CFG["wings"]}
    a = Part("skybridges")
    for start, end, direction in LINKS:
        x, z = locations[start]
        X, Z = locations[end]
        ns = direction == "south"
        if (ns and x != X) or (not ns and z != Z):
            raise ValueError("Skybridge landings must line up")
        first, last = (z + 23, Z - 1) if ns else (x + 35, X - 35)
        center = x + 4 if ns else z + 18

        def point(t, offset=0, center=center, ns=ns):
            return (center + offset, t) if ns else (t, center + offset)

        for t in between(first, last):
            for j in range(-2, 3):
                u, k = point(t, j)
                if not ns or t not in (first, last):
                    a.put(u, 6, k, P["facade"])
                a.put(u, 11, k, LIGHT if j == 0 and t % 5 == 0 else TRIM)
                if abs(j) == 2:
                    a.put(u, 7, k, "light_blue_stained_glass")
                    if (t - first) % 7 == 3:
                        a.box(u, 0, k, u, 10, k, "polished_andesite")
        u, k = point((first + last) // 2)
        a.marker("skybridge", u, 6, k)
    return a
