"""Teaching bars, residence halls, roof terraces and covered skybridges."""

from components.blocks import LIGHT, PITCH, between, facing, stairs

from .facades import DEPTH, FACADES, WALLS, WIDTH, benches, parapet, stairhouse
from .homerooms import HOMEROOMS
from .model import CFG, TRIM, WOOD, P, Part
from .rooms import furnish

# Rooms west and east of the stairs on each floor. A single name fills both bays,
# and none leaves the space to the lecture hall below. No homeroom has another as its neighbour.
PLANS = {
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
}
# Kinds of rooms in the other wings, repeated from the ground floor up.
PROGRAM = {
    "dorm": ["residence"] * 4,
    "club": [
        "band",
        "photo",
        "literature",
        "manga",
        "chess",
        "tea",
        "debate",
        "broadcast",
        "theatre",
        "robotics",
        "council",
        "equipment",
    ],
    "science": ["lab", "chemistry", "cookery", "lab", "informatics", "robotics", "chemistry", "lab"],
    "arts": [
        "music",
        "band",
        "theatre",
        "music",
        "atelier",
        "ceramics",
        "textiles",
        "atelier",
        "photo",
        "manga",
        "editing",
        "broadcast",
    ],
}


def plan(key, levels, use):
    """The rooms on both sides of each floor."""
    if key in PLANS:
        if len(PLANS[key]) != levels:
            raise ValueError("The plan of " + key + " does not match its floors")
        return PLANS[key]
    rooms = PROGRAM[use]
    kinds = [rooms[i % len(rooms)] for i in range(4 * levels)]
    return [(kinds[i : i + 2], kinds[i + 2 : i + 4]) for i in range(0, 4 * levels, 4)]


def terrace(a, x, z, y, color):
    parapet(a, x, z, y)
    stairhouse(a, x, z, y)
    # Tank on a broad plinth, plant room with ventilation louvres.
    a.tile(x + 22, z + 4, x + 30, z + 12, "stone_bricks", y + 1)
    for i in (-3, 3):
        for k in (-3, 3):
            a.box(x + 26 + i, y + 2, z + 8 + k, x + 26 + i, y + 4, z + 8 + k, "iron_block")
    for i in range(-4, 5):
        for k in range(-4, 5):
            if i * i + k * k <= 18:
                a.box(x + 26 + i, y + 5, z + 8 + k, x + 26 + i, y + 9, z + 8 + k, "smooth_stone")
                a.put(x + 26 + i, y + 7, z + 8 + k, color)
                a.put(x + 26 + i, y + 10, z + 8 + k, TRIM)
    for i in (-29, -23, -17):
        a.box(x + i, y + 1, z + 5, x + i + 3, y + 2, z + 10, "smooth_stone")
        a.tile(x + i + 1, z + 6, x + i + 2, z + 9, "polished_deepslate", y + 3)
    benches(a, x, z, y, (-25, -13, 10, 22))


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


def loggias(a, x, z, y):
    # Recessed, sheltered clothes-drying galleries off the residence corridor.
    for s in (-1, 1):
        u = x + 20 * s
        a.tile(u - 12, z + 23, u + 12, z + 26, "birch_planks", y)
        a.tile(u - 12, z + 26, u + 12, z + 26, "dark_oak_fence", y + 1)
        for i in (-12, 12):
            a.tile(u + i, z + 23, u + i, z + 26, "dark_oak_fence", y + 1)
        for i in (-12, 0, 12):
            a.box(u + i, y + 1, z + 26, u + i, y + 5, z + 26, "stripped_spruce_wood")
        for i in (-6, 6):
            a.clear(u + i - 1, y + 1, z + 22, u + i + 1, y + 3, z + 22)
            a.put(u + i, y + 5, z + 22, LIGHT)
            a.tile(u + i - 6, z + 25, u + i + 6, z + 25, "iron_bars", y + 4)
            for j, b in ((-3, "white_wool"), (0, "blue_wool"), (2, "pink_wool")):
                a.put(u + i + j, y + 3, z + 25, b)
                a.put(u + i + j, y + 2, z + 25, b)
        a.tile(u - 12, z + 23, u + 12, z + 26, TRIM, y + 6)
        a.marker("loggia", u, y, z + 24)
        a.cover(u - 12, z + 23, u + 12, z + 26, y + 6)


def bays(a, u, y, z, wall, stripe, glass):
    """Windows on both sides of the rooms and the corridor for a pair of bays."""
    for left in (u, u + 14):
        for k in (z, z + 15, z + 22):
            a.box(left + 2, y + 2, k, left + 12, y + 4, k, glass)
            a.box(left + 7, y + 2, k, left + 7, y + 4, k, wall)
            a.tile(left + 1, k, left + 13, k, stripe if k != z + 15 else WOOD, y + 1)


def wing(key, x, z, levels, color, use):
    a = Part(key)
    left, right = x - WIDTH, x + WIDTH
    stripe = color + "_concrete"
    walls = WALLS.get(key, ["birch_planks" if use == "dorm" else P["facade"]])
    glass = "light_blue_stained_glass" if use == "science" else "glass"
    top = PITCH * levels
    for y in range(0, top + 1, PITCH):
        a.tile(left, z, right, z + DEPTH, WOOD if y < top else "smooth_stone", y)
        a.tile(left + 1, z + 16, right - 1, z + 21, "polished_diorite", y)
        a.ring(left, z, right, z + DEPTH, TRIM, y)
        if y:
            a.lights(left + 3, z + 2, right - 2, z + 20, y, 4)
            for k in (z - 1, z + 23):
                a.tile(left, k, right, k, "quartz_slab", y)
    for n, sides in enumerate(plan(key, levels, use)):
        y = n * PITCH
        wall = walls[min(n, len(walls) - 1)]
        a.ring(left, z, right, z + DEPTH, wall, y + 1, 5)
        a.box(left, y + 1, z + 15, right, y + 5, z + 15, wall)
        for u in (left, x - 6, x + 6, right):
            a.box(u, y + 1, z, u, y + 5, z + 15, wall)
        for u, rooms in zip((left, x + 6), sides, strict=True):
            bays(a, u, y, z, wall, stripe, glass)
            if not rooms:
                # A glazed gallery overlooks the hall. Its door opens on the highest seats.
                a.box(u + 1, y + 2, z + 15, u + 25, y + 4, z + 15, glass)
                a.door(u + 27, y, z + 15, "north", material="birch")
                continue
            for dx in (3, 11, 17, 25):
                a.door(u + dx, y, z + 15, "north", material="birch")
            if len(rooms) == 2:
                a.box(u + 14, y + 1, z + 1, u + 14, y + 5, z + 14, wall)
            for i, kind in enumerate(rooms):
                start = u + 14 * i
                furnish(a, start + 1, y, z + 1, kind, color)
                if kind in HOMEROOMS or use not in ("class", "dorm"):
                    a.tile(start + 5, z + 16, start + 9, z + 16, facing("barrel", "south"), y + 1)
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
            for u, end in ((left, "west"), (right, "east")):
                if (key, end) in PORTS:
                    a.clear(u, y + 1, z + 17, u, y + 4, z + 19)
        a.flight(x - 1, y, z + 11)
        for u in (x - 2, x + 2):
            a.tile(u, z + 6, u, z + 11, "iron_bars", y + 7)
        washroom(a, x, z, y)
        if use == "dorm" and n:
            loggias(a, x, z, y)
        a.marker("hall", x, y, z + 18)
    a.cover(left, z, right, z + DEPTH, top, top + 5)
    FACADES.get(key, terrace)(a, x, z, top, stripe)
    return a


LINKS = [
    ("junior-a", "junior-b", "south"),
    ("junior-b", "clubs", "south"),
    ("senior-a", "senior-b", "south"),
    ("senior-b", "senior-c", "south"),
    ("junior-a", "sciences", "east"),
    ("arts", "senior-a", "east"),
]
PORTS = {(first, direction) for first, _, direction in LINKS}
PORTS.update((last, "north" if direction == "south" else "west") for _, last, direction in LINKS)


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
