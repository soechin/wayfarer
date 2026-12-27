"""Unroll the street grid onto a face-connected quarter circle and its tangents."""

from math import atan2, hypot, pi, sqrt

from components.blocks import LIGHT, Part, between

from .model import (
    AVENUE, BANKS, BLUE, BRASS, CREAM, EDGE, INK, IVORY, PATINA, RADIUS, RIVER, SLATE,
    STONE, SUMMIT, TANGENT, TEAL, WALL, WINDOW, attached,
)

# The same cross streets continue on the wall. Distance is measured along the road.
STREETS = (7, 60, AVENUE, 180, 233)
CROSSINGS = (12, 72, 139, 200, 248, 304, 344, 384, 414)
MOUTH = 220


def height(z):
    offset = max(0, TANGENT - z)
    return round(RADIUS - sqrt(RADIUS**2 - offset**2))


def profile():
    """Fill the riser behind each tread, including the last one up to the wall."""
    for z in range(EDGE, WALL - 1, -1):
        if z >= TANGENT:
            yield 0, z, EDGE - z
            continue
        for y in between(height(z + 1), SUMMIT if z == WALL else height(z)):
            angle = atan2(TANGENT - z, max(0, RADIUS - y))
            yield y, z, EDGE - TANGENT + round(RADIUS * angle) + max(0, y - RADIUS)


def street(x, s):
    dx = min(abs(x - i) for i in STREETS)
    ds = min(abs(s - k) for k in CROSSINGS)
    near, far = sorted((dx, ds))
    if x in (0, EDGE) or s == 0:
        return SLATE
    if far in (6, 7) and near <= 4 and near % 2 == 0:
        return IVORY
    if near <= 4:
        if near == 4:
            return CREAM
        if near == 0 and far > 7 and (s if dx < ds else x) % 7 < 4:
            return BRASS
        return INK
    if near == 5:
        return LIGHT if (x + s) % 9 == 0 else TEAL
    if near == 6 or x % 12 == 0 or s % 12 == 0:
        return STONE
    return "smooth_stone" if (x // 12 + s // 12) % 2 else "stone_bricks"


def surface():
    a = Part("meridian")
    a.local = True
    # A ribbed back and an exposed lattice under the bend instead of solid fill.
    for x in range(0, EDGE + 1, 20):
        for z in range(WALL, TANGENT, 10):
            top = height(z)
            if top:
                a.box(x, 0, z, x + (1 if x < EDGE else 0), top - 1, z, SLATE)
                for y in range(4, top, 8):
                    a.box(max(0, x - 1), y, z, min(EDGE, x + 1), y, z, PATINA)
        a.box(x, 0, 0, x, SUMMIT, 1, INK)
    for y in range(0, SUMMIT + 1, 10):
        a.box(0, y, 1, EDGE, y, 1, TEAL)
    for y, z, s in profile():
        for x in between(0, EDGE):
            b = street(x, s)
            if BANKS[0] < x < BANKS[1] and z < MOUTH:
                b = LIGHT if (x + s) % 13 == 0 else (WINDOW if x == RIVER else TEAL)
            a.put(x, y, z, b)
    for x in between(AVENUE - 4, AVENUE + 4):
        a.step(x, 0, EDGE, "north", "stone_brick")
    return a


def canal():
    a = attached("spillway")
    a.local = True
    for x in BANKS:
        for z in between(WALL + 1, MOUTH):
            lo = height(z)
            hi = SUMMIT if z == WALL + 1 else height(z - 1)
            a.box(x, lo + 1, z, x, hi + 2, z, TEAL)
            a.put(x, hi + 2, z, LIGHT if z % 6 == 0 else PATINA)
    a.box(BANKS[0], 1, MOUTH, BANKS[1], 2, MOUTH, PATINA)
    a.box(BANKS[0], SUMMIT + 1, WALL, BANKS[1], SUMMIT + 1, WALL, PATINA)
    # Design choice. Extra rows on the flat reduce the length of each current at the cost of buckets.
    for z in range(MOUTH - 1, 72, -6):
        a.extras.append(("Fill a row with water sources", f"{RIVER-4}..{RIVER+4},{height(z)+1},{z}"))
    a.extras.append(("Release the waterfall last", f"{RIVER-4}..{RIVER+4},{SUMMIT},{WALL+1}"))
    return a


def bend():
    """Radial tram gantries. Inverse sampling leaves no holes at oblique angles."""
    a = attached("sun-arches")
    a.local = True
    for angle in (15, 30, 45, 60, 75):
        theta = angle * pi / 180
        for y in range(1, RADIUS):
            for z in range(WALL + 1, TANGENT):
                if y <= height(z):
                    continue
                rise = round(RADIUS - hypot(TANGENT - z, RADIUS - y))
                along = round((atan2(TANGENT - z, RADIUS - y) - theta) * (RADIUS - rise))
                if abs(along) > 2 or rise < 0:
                    continue
                for center in (60, 180):
                    # Two fluted pylons carry a stepped arch, a lit centre and a gold keystone.
                    for dx in between(-13, 13):
                        d = abs(dx)
                        roof = 17 + min(5, (11 - d) // 2)
                        if rise > roof or (d < 10 and rise < roof - 2):
                            continue
                        b = CREAM if abs(along) == 2 else BLUE
                        if d == 0:
                            b = BRASS if abs(along) == 2 else LIGHT
                        elif rise == roof or d == 13:
                            b = TEAL
                        elif d == 11 and abs(along) == 2:
                            b = LIGHT if rise % 6 == 0 else PATINA
                        a.put(center + dx, y, z, b)
    return a
