"""The southern terminus, planters, street furniture and traffic stranded on both grids."""

from components.blocks import LIGHT, between, facing, stairs

from .model import (
    BRASS, COPPER, CREAM, GATES, INK, IVORY, PATINA, RUST, TEAL, WALL, WINDOW, attached,
)


def station():
    a = attached("terminus")
    _, x, y, z = GATES[0]
    for side in (-1, 1):
        u = x + side * 9
        # Open ticket arcades with a counter on the inside edge.
        for i in (-3, 3):
            for k in (-6, 6):
                a.box(u + i, 1, z + k, u + i, 8, z + k, CREAM)
                a.put(u + i, 6, z + k, LIGHT)
        a.box(u - 4, 1, z, u + 4, 5, z, TEAL)
        a.box(u - 2, 2, z, u + 2, 4, z, WINDOW)
        a.tile(u - 2, z + 1, u + 2, z + 1, COPPER, 1)
        a.put(u, 2, z + 1, facing("barrel", "south"))
        a.marker("ticket desk", u, y, z + 2)
        a.tile(u - 4, z - 7, u + 4, z + 7, PATINA, 8)
        a.ring(u - 4, z - 7, u + 4, z + 7, BRASS, 9)
        for i in (-3, 3):
            a.box(u + i, 9, z - 2, u + i, 15, z + 2, CREAM)
            a.put(u + i, 16, z, LIGHT)
    # A stepped barrel vault and a roundel showing the quarter turn of the road.
    for dx in between(-5, 5):
        top = 9 + (5 - abs(dx)) // 2
        a.box(x + dx, top - 1, z - 7, x + dx, top, z + 7, WINDOW)
        for k in (-7, 0, 7):
            a.box(x + dx, top - 1, z + k, x + dx, top, z + k, COPPER)
        a.box(x + dx, 5, z, x + dx, 7, z, TEAL)
    a.cover(x - 13, z - 7, x + 13, z + 7, 8, 11)
    for i in between(-6, 6):
        for j in between(-6, 6):
            d = i * i + j * j
            if d > 39:
                continue
            b = BRASS if d >= 29 else INK
            if i == -2 and -1 <= j <= 4 or j == -2 and -1 <= i <= 4 or (i, j) == (-1, -1):
                b = LIGHT
            a.put(x + i, 15 + j, z + 7, b)
    return a


def plane_tree(a, x, z):
    a.tile(x - 2, z - 2, x + 2, z + 2, "moss_block", 1)
    a.ring(x - 2, z - 2, x + 2, z + 2, TEAL, 1)
    a.box(x, 2, z, x, 7, z, "oak_log")
    for h, r in ((5, 2), (6, 3), (7, 3), (8, 2), (9, 1)):
        for i in between(-r, r):
            for j in between(-r, r):
                if abs(i) + abs(j) > r + 1 or (i == j == 0 and h <= 7):
                    continue
                a.put(x + i, h, z + j, "flowering_azalea_leaves" if (i * j + h) % 5 == 0 else "oak_leaves")


def gardens():
    a = attached("promenade")
    a.local = True
    for z, xs in (
        (231, (22, 41, 75, 94, 110, 130, 163, 192, 210, 224)),
        (217, (22, 36, 76, 90, 163, 193)),
        (179, (43, 52, 114, 130, 188, 223)),
        (158, (21, 73, 110, 136, 165, 197, 220)),
        (133, (44, 70, 110, 136, 186)),
        (110, (21, 41, 77, 98, 112, 136, 165, 201, 221)),
        (89, (43, 99, 162, 221)),
    ):
        for x in xs:
            plane_tree(a, x, z)
            a.tile(x - 1, z + 4, x + 1, z + 4, stairs("spruce", "north"), 1)
    for x in (11, 66, 114, 186, 227):
        for z in (84, 97, 119, 146, 163, 173, 199, 224, 236):
            a.put(x, 1, z, INK)
            a.box(x, 2, z, x, 5, z, "iron_bars")
            a.tile(x - 1, z, x + 1, z, COPPER, 6)
            for i in (-1, 1):
                a.put(x + i, 5, z, LIGHT)
    return a


def traffic():
    a = attached("stranded-trams")
    a.local = True
    # Wheels, headlights, windscreen and two pantographs. All use rotation-invariant blocks.
    for wall, x, s, paint in (
        (False, 60, 133, RUST), (False, 180, 193, PATINA), (False, 7, 191, COPPER),
        (False, 233, 121, TEAL), (True, 7, 141, PATINA), (True, 180, 161, RUST),
        (True, 233, 185, COPPER), (True, 138, 109, RUST), (True, 138, 192, TEAL),
    ):
        for i in between(-2, 2):
            for j in between(-8, 8):
                for d in between(1, 6):
                    b = paint
                    if d == 1:
                        if abs(j) not in (4, 5):
                            continue
                        b = INK
                    elif d in (3, 4):
                        b = CREAM if j % 4 == 0 and abs(j) != 8 else WINDOW
                    elif d == 5:
                        b = IVORY
                    elif d == 6:
                        if abs(i) > 1 or abs(j) != 4:
                            continue
                        b = TEAL
                    elif abs(i) == 1 and abs(j) == 8:
                        b = LIGHT
                    p = (x + i, s - j, WALL + d) if wall else (x + i, d, s + j)
                    a.put(*p, b)
    return a
