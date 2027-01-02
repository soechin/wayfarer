"""Campus-wide sheets and the cross-reference from site symbols to construction lots."""

from drafting.blocks import GRASS, paint, view
from drafting.paper import BLUE, INK, MUTED, OCHRE, PINK, RULE, TEAL, Paper

from .labels import labels as T
from .labels import names
from .model import CFG

NAMES = list(names.values())
# Positions are in campus coordinates. A dot identifies one instance of a repeated feature.
ANCHORS = [
    (250, 493),
    (250, 414),
    (250, 333),
    (215, 270),
    (250, 224),
    (75, 122),
    (75, 175),
    (75, 228),
    (425, 122),
    (425, 175),
    (425, 228),
    (165, 122),
    (335, 122),
    (54, 32),
    (148, 32),
    (352, 32),
    (446, 32),
    (120, 129),
    (250, 101),
    (156, 218),
    (344, 218),
    (63, 329),
    (350, 331),
    (250, 30),
    (61, 78),
    (439, 78),
    (350, 77),
    (150, 77),
    (154, 330),
    (440, 331),
    (102, 425),
    (395, 415),
    (55, 270),
    (282, 490),
    (155, 167),
    (500, 248),
    (306, 368),
    (60, 512),
    (250, 531),
    (201, 530),
    (300, 530),
    (279, 531),
    (219, 528),
    (180, 530),
]
# The colour of each group of lots, its title and the number of its last lot.
GROUPS = [
    (PINK, "central axis", 5),
    (TEAL, "teaching and residences", 18),
    (BLUE, "common facilities", 28),
    (OCHRE, "sports grounds", 37),
    (PINK, "across the road", 44),
]
PITCH = 25


def group(n):
    return next(group for group in GROUPS if n <= group[2])


def link(s, n, entry):
    key = entry["name"]
    s.items.append(f'<a href="drawings/{n:02}-{key}.svg"><title>{NAMES[n - 1]}</title>')


def site(dst, world, info, ground):
    code = "S–02" if ground else "S–01"
    title = T["ground plan"] if ground else T["roof plan"]
    s = Paper(1880, title)
    desc = T["ground note"] if ground else T["roof note"]
    s.header(title, desc + T["site index note"], code + "   /   SITE", T["overall size"], T["brand"])
    x, y, unit = 92, 238, 2.5
    size, depth = CFG["size"], CFG["size"] + CFG["street"]["depth"]
    side, long = size * unit, depth * unit
    s.box(x, y, side, long, GRASS)
    cells = view(world, hi=2 if ground else None)
    tones = paint(cells, "floor" if ground else "roof")
    s.drawing(tones, (0, 0, size - 1, depth - 1), x, y, unit)
    s.box(x, y, side, long, "none", INK, 1.2)
    for j in range(0, size, 50):
        X, Y = x + (j + 0.5) * unit, y + (j + 0.5) * unit
        s.line(X, y - 8, X, y, INK, 1)
        s.line(x - 8, Y, x, Y, INK, 1)
        s.text(X, y - 17, j, 15, MUTED, 500, "middle", True)
        s.text(x - 14, Y + 5, j, 15, MUTED, 500, "end", True)
        if 0 < j < size - 1:
            s.line(X, y, X, y + long, "#839991", 0.85, "3 9")
            s.line(x, Y, x + side, Y, "#839991", 0.85, "3 9")
    s.text(58, 221, "X", 14, TEAL, 700, "end", True)
    s.text(63, 215, "→", 16, TEAL, 600)
    s.text(27, 246, "Z", 14, TEAL, 700, "middle", True)
    s.text(27, 266, "↓", 16, TEAL, 600, "middle")
    for n, (i, j) in enumerate(ANCHORS, 1):
        link(s, n, info[n - 1])
        s.badge(x + (i + 0.5) * unit, y + (j + 0.5) * unit, n, group(n)[0], 15)
        s.items.append("</a>")
    below = y + long + 33
    s.scale(x, below, 100, unit * 100)
    s.text(x + 283, below + 14, T["blocks"], 16, MUTED)
    s.text(x + side, below + 15, T["gate location"], 18, INK, 500, "end")
    s.line(1388, 211, 1388, below + 24, RULE)
    s.text(1422, 239, T["drawing directory"], 26, INK, 700)
    s.north(1800, 235)
    s.text(1423, 270, T["lot"], 16, MUTED)
    s.text(1820, 270, T["section numbers"], 16, MUTED, 500, "end")
    j = 288
    for n, entry in enumerate(info, 1):
        color, heading, last = group(n)
        if n == 1 or group(n - 1)[2] != last:
            s.line(1422, j, 1820, j, RULE)
            j += 26
            s.text(1422, j, T[heading], 17, color, 700)
            j += 24
        link(s, n, entry)
        s.box(1420, j - 17, 403, PITCH, "#ffffff", opacity=0)
        s.badge(1436, j - 4, n, color, 11.5)
        s.text(1463, j + 2, NAMES[n - 1], 18, INK, 500)
        s.text(1820, j + 1, f"{entry['first']:03} – {entry['last']:03}", 16, MUTED, 500, "end", True)
        s.items.append("</a>")
        j += PITCH + 6 * (n == last)
    assert j < below + 48
    note = T["site footer"]
    h = s.footer(below + 49, code + "    SAKURAGI ACADEMY", note)
    s.save(dst, h)
