"""One skyline in two frames. Rotate the masonry, then fit out the rooms in world coordinates."""

from dataclasses import dataclass

from components.blocks import LIGHT, PITCH, between, facing, stairs

from .haven import LOWER, UPPER, hatch
from .model import (
    BEAM, BLUE, BRASS, CLOCK, COPPER, CREAM, GATES, DECK, INK, IVORY, PATINA, RAIL, RUST, SLATE, SUN,
    TEAL, TRAIL, WALL, WINDOW, attached, workshop,
)


@dataclass(frozen=True)
class Tower:
    name: str
    x: int
    street: int  # Centre Z on the plain, floor Y on the wall
    radius: int
    floors: int  # Original storeys before the fold
    stone: str
    crown: str
    clock: bool = False

    @property
    def length(self):
        return self.floors * PITCH

    def point(self, u, v, d, fallen):
        if fallen:
            return self.x + u, self.street + self.radius - v, WALL + d
        return self.x + u, d, self.street + v


# Gaps along the canal, the meridian and the fault give long views of the two spires.
PLAIN = (
    Tower("sun-clock", CLOCK, 143, 11, 19, CREAM, PATINA, True),
    Tower("granary", 23, 89, 9, 4, RUST, COPPER),
    Tower("mint", 82, 90, 8, 6, CREAM, TEAL),
    Tower("foundry", 199, 89, 9, 5, RUST, TEAL),
    Tower("west-archive", 25, 131, 11, 12, BLUE, PATINA),
    Tower("lantern-hall", 46, 148, 7, 5, CREAM, COPPER),
    Tower("tide-house", 166, 133, 8, 7, BLUE, PATINA),
    Tower("glass-bank", 205, 133, 12, 14, IVORY, TEAL),
    Tower("exchange", 25, 189, 11, 7, CREAM, TEAL),
    Tower("kilns", 46, 202, 7, 3, RUST, COPPER),
    Tower("hotel", 79, 196, 10, 8, RUST, PATINA),
    Tower("post-office", 102, 188, 8, 4, CREAM, COPPER),
    Tower("ferry-inn", 166, 186, 8, 3, RUST, TEAL),
    Tower("observatory", 200, 194, 10, 10, BLUE, COPPER),
    Tower("signal-house", 221, 208, 7, 4, CREAM, TEAL),
)

WALL_TOWERS = (
    Tower("glass-yard", 22, 90, 10, 10, BLUE, TEAL),
    Tower("west-mill", 50, 90, 8, 7, RUST, COPPER),
    Tower("customs", 91, 90, 10, 12, CREAM, PATINA),
    Tower("flood-office", 166, 90, 8, 8, IVORY, COPPER),
    Tower("power-hall", 206, 90, 11, 16, BLUE, PATINA),
    Tower("telegraph", 31, 130, 11, 15, RUST, TEAL),
    Tower("lighthouse", 59, 130, 8, 9, IVORY, COPPER),
    Tower("moon-clock", CLOCK, 130, 11, 19, CREAM, PATINA, True),
    Tower("canal-office", 166, 130, 8, 6, BLUE, TEAL),
    Tower("east-archive", 216, 130, 9, 12, RUST, COPPER),
    Tower("aerodrome", 23, 170, 10, 8, IVORY, PATINA),
    Tower("forecast", 64, 170, 10, 17, BLUE, TEAL),
    Tower("relay", 95, 170, 8, 7, RUST, COPPER),
    Tower("cloud-bank", 207, 170, 12, 15, CREAM, PATINA),
    Tower("zenith", 40, 200, 9, 11, CREAM, PATINA),
    Tower("breakwater", 83, 200, 8, 6, BLUE, TEAL),
    Tower("sky-dock", 173, 200, 9, 13, RUST, COPPER),
    Tower("wind-house", 219, 200, 8, 7, IVORY, TEAL),
)


def dial(i, j):
    """Four faces per tower. A luminous chapter ring surrounds the stopped hands."""
    d = i * i + j * j
    if d > 90:
        return TEAL
    if d >= 72:
        return BRASS
    if d >= 56:
        return INK
    if d == 0:
        return COPPER
    if d >= 36 and (i * j == 0 or {abs(i), abs(j)} in ({3, 6}, {4, 6})):
        return INK
    if -4 <= i <= 6 and j == (abs(i) + 1) // 2:
        return INK
    return LIGHT if d >= 32 or d in (8, 9) else IVORY


def facade(t, i, d, side):
    k = abs(i)
    if t.clock and d >= t.length - 20:
        return dial(i, d - t.length + 10) if k < 10 else t.stone
    course = d % PITCH
    if d == 1 or d == t.length:
        return INK
    if k >= t.radius - 1:
        return t.stone if course else t.crown
    if k % 4 == 0:
        return BRASS if course == 0 and d % 18 == 0 else t.stone
    if course == 0:
        return t.crown
    if course in (1, 5):
        return INK if t.stone in (BLUE, RUST) else SLATE
    lit = (i // 4 * 7 + side * 5 + d // PITCH * 3 + t.x) % 11
    if lit < 3:
        return LIGHT if course == 4 and k % 4 == 2 else SUN
    return WINDOW if lit < 9 else "light_blue_stained_glass"


def shell(a, t, fallen):
    r = t.radius
    for d in between(1, t.length):
        for i in between(-r, r):
            for side, (u, v) in enumerate(((i, r), (-r, i), (-i, -r), (r, -i))):
                a.put(*t.point(u, v, d, fallen), facade(t, i, d, side))
                # Recessed windows behind projecting corner piers and a central fin.
                if abs(i) not in (0, r - 1) or d > t.length - (21 if t.clock else 3):
                    continue
                if side == 0 and fallen:
                    continue
                if abs(i) == 0 and (d <= 5 or t.stone == BLUE):
                    continue
                offsets = ((0, 1), (-1, 0), (0, -1), (1, 0))
                du, dv = offsets[side]
                b = LIGHT if d % 12 == 0 else (t.crown if i else t.stone)
                a.put(*t.point(u + du, v + dv, d, fallen), b)

    def cap(d, size, b):
        for u in between(-size, size):
            for v in between(-size, size):
                if abs(u) + abs(v) <= size + (size + 1) // 2:
                    color = LIGHT if min(abs(u), abs(v)) == 0 and d % 3 == 0 else b
                    a.put(*t.point(u, v, d, fallen), color)

    # The clock crowns share the same taper and finial in both frames.
    if t.clock:
        for h in between(1, 18):
            size = max(1, 11 - (h + 1) // 2)
            cap(t.length + h, size, BRASS if h in (2, 12, 17) else t.crown)
        for h in between(19, 24):
            a.put(*t.point(0, 0, t.length + h, fallen), LIGHT if h == 24 else BRASS)
    else:
        crown(a, t, fallen, cap)


def crown(a, t, fallen, cap):
    """Glass lanterns, stepped copper ridges, radio masts and fluted ventilators."""
    r = t.radius
    for h in (1, 2):
        cap(t.length + h, r - h, t.crown)
    if t.stone == CREAM:
        for h in between(3, 8):
            cap(t.length + h, r - 3 - (h - 3) // 2, SUN if h < 8 else BRASS)
            for sign in (-1, 1):
                for u in (-2, 2):
                    a.put(*t.point(u, sign * (r - 3 - (h - 3) // 2), t.length + h, fallen), TEAL)
        cap(t.length + 9, 2, t.crown)
    elif t.stone == RUST:
        for h in between(3, 7):
            for u in between(-r + 3, r - 3):
                for v in between(h - 7, 7 - h):
                    a.put(*t.point(u, v, t.length + h, fallen), t.crown if abs(v) == 7 - h else INK)
    elif t.stone == BLUE:
        for h in between(3, 6):
            cap(t.length + h, max(2, r - h), TEAL)
        for i, length in ((-2, 6), (0, 11), (2, 4)):
            for h in between(1, length):
                a.put(*t.point(i, 0, t.length + 6 + h, fallen), LIGHT if h == length else BRASS)
    else:
        for u in (-4, 4):
            for v in (-4, 4):
                for h in between(3, 9):
                    for offset in (-1, 0, 1):
                        a.put(*t.point(u + offset, v, t.length + h, fallen), LIGHT if h == 8 else t.crown)


def furnish(a, x, y, z, r, kind):
    """Leave both landings and the central aisle clear on every storey."""
    left, back = x - r + 2, z - r + 2
    if kind == 0:
        workshop(a, left, y, back)
        a.box(x + r - 3, y + 1, z - 2, x + r - 2, y + 1, z + 2, BEAM)
        a.put(x + r - 3, y + 2, z, "lantern")
    elif kind == 1:
        for i in (left, x + r - 2):
            a.bed(i, y + 1, back + 1, "north", "light_blue")
            a.put(i, y + 1, z + 2, facing("barrel", "south"))
    elif kind == 2:
        a.box(left, y + 1, back, left + 1, y + 3, back + 5, "bookshelf")
        a.tile(x + r - 3, z - 1, x + r - 3, z + 2, "oak_planks", y + 1)
        a.put(x + r - 2, y + 1, z, stairs("spruce", "east"))
    else:
        for i in (left, x + r - 2):
            for j in (-1, 1):
                a.put(i, y + 1, z + j, stairs("spruce", "south" if j > 0 else "north"))
            a.put(i, y + 1, z, "crafting_table")
            a.put(i, y + 2, z, "lantern")


def upright(t):
    a = attached(t.name)
    shell(a, t, False)
    x, z, r = t.x, t.street, t.radius
    for y in range(PITCH, t.length + 1, PITCH):
        a.tile(x - r + 1, z - r + 1, x + r - 1, z + r - 1, "birch_planks", y)
        a.lights(x - r + 2, z - r + 2, x + r - 2, z + r - 2, y)
    a.cover(x - r, z - r, x + r, z + r, t.length)
    for sign in (-1, 1):
        a.clear(x - 1, 1, z + sign * r, x + 1, 3, z + sign * r)
        for i in (-2, 2):
            a.box(x + i, 1, z + sign * (r + 1), x + i, 4, z + sign * (r + 1), t.crown)
        a.tile(x - 2, z + sign * (r + 1), x + 2, z + sign * (r + 1), LIGHT, 4)
    for n in range(t.floors):
        y = n * PITCH
        if n + 1 < t.floors:
            a.flight(x - 1, y, z + 3)
            for i in (-2, 2):
                a.tile(x + i, z - 2, x + i, z + 3, RAIL, y + PITCH + 1)
        furnish(a, x, y, z, r, (n + t.floors) % 4)
        a.marker("storey " + str(n + 1), x, y, z + 5)
    if t.clock:
        hatch(a, x + r, *LOWER)
    return a


def fallen(t):
    a = attached(t.name)
    a.local = True
    shell(a, t, True)
    x, y, r = t.x, t.street, t.radius
    end = WALL + t.length
    a.tile(x - r, WALL + 1, x + r, end, DECK, y)
    a.tile(x - 1, WALL + 1, x + 1, end, TRAIL, y)
    a.box(x - r, y + 1, end, x + r, y + 2 * r, end, WINDOW)
    a.box(x - r, y + 1, end, x + r, y + 1, end, t.crown)
    a.clear(x - r, y, 25, x + r, y, 29)
    for sign in (-1, 1):
        u = x + sign * r
        a.clear(min(u, u + sign), y + 1, 26, max(u, u + sign), y + 4, 28)
        for z in range(8, end - 3, 12):
            i = x + sign * (r - 2)
            a.box(i, y + 1, z, i, y + 2 * r - 1, z, t.stone)
            a.put(i, y + 3, z, LIGHT)
            a.put(i + sign, y + r, z, t.crown)
            a.put(i, y + 2 * r - 3, z, LIGHT)
            if sign > 0:
                a.box(x - r + 2, y + 2 * r - 2, z, x + r - 2, y + 2 * r - 2, z, t.crown)
    # Salvaged partitions flank the two high checkpoints. The switch area stays clear.
    for _, gx, gy, gz in GATES:
        if (gx, gy) == (x, y):
            for sign in (-1, 1):
                for i in range(5, r):
                    a.box(x + sign * i, y + 1, gz, x + sign * i, y + 4, gz, WINDOW)
            a.box(x - r + 1, y + 5, gz, x + r - 1, y + 5, gz, COPPER)
    for sign in (-1, 1):
        # Lateral windows give a view past the old roof, which now caps the south wall.
        u = x + sign * r
        a.box(u, y + 1, end - 5, u, y + 2, end - 1, WINDOW)
        a.clear(u + sign, y + 1, end - 5, u + sign, y + 2, end - 1)
        for k in range(49, end - 8, 12):
            i = x + sign * (r - 4)
            a.tile(i, k, i, k + 3, stairs("spruce", "west" if sign < 0 else "east"), y + 1)
            a.put(i, y + 1, k - 1, BEAM)
            a.put(i, y + 2, k - 1, "lantern")
    workshop(a, x - 4, y, 6)
    a.bed(x + 3, y + 1, 8, "north", "red")
    # A new mezzanine and steps under the sideways windows.
    a.tile(x - r + 1, 5, x + r - 1, 21, DECK, y + PITCH)
    a.flight(x - 1, y, 19)
    for i in (-2, 2):
        a.tile(x + i, 14, x + i, 19, RAIL, y + PITCH + 1)
    a.tile(x - r + 1, 21, x + r - 1, 21, RAIL, y + PITCH + 1)
    a.tile(x - r + 1, 5, x + r - 1, 5, RAIL, y + PITCH + 1)
    a.box(x + 4, y + PITCH + 1, 8, x + 4, y + PITCH + 2, 13, "bookshelf")
    a.marker("mezzanine", x, y + PITCH, 10)
    a.marker("refuge", x, y, 10)
    a.marker("bow window", x, y, end - 2)
    a.cover(x - r, WALL + 1, x + r, end, y + 2 * r)
    if t.clock:
        hatch(a, x + r, *UPPER)
    return a
