"""Orthographic elevations, sections, roof views and labelled floor cuts."""

from math import floor

from components.blocks import PITCH
from drafting.blocks import GRASS, limits, paint, view
from drafting.paper import INK, MUTED, PAPER, PINK, RULE, Paper

from .labels import labels as T
from .model import CFG
from .site import NAMES

ROOMS = {key.removeprefix("room."): value for key, value in T.items() if key.startswith("room.")}
# Shops in which the owner lives upstairs.
HOUSES = {"bookshop", "stationer", "uniform-shop"}
WINGS = {key: (x, z, levels) for key, x, z, levels, *_ in CFG["wings"]}
ELEVATIONS = {
    "south": (T["south elevation"], T["west to east"]),
    "north": (T["north elevation"], T["east to west"]),
    "east": (T["east elevation"], T["south to north"]),
    "west": (T["west elevation"], T["north to south"]),
}


def frame(cells):
    xs, zs = zip(*cells)
    return min(xs), min(zs), max(xs), max(zs)


def dimensions(s, x, y, w, h, cols, rows):
    # In plan the right dimension measures depth. In elevation it measures height.
    X, Y = x + w, y + h
    s.line(x, Y + 19, X, Y + 19, MUTED)
    s.line(X + 21, y, X + 21, Y, MUTED)
    for i in (x, X):
        s.line(i, Y + 4, i, Y + 25, MUTED)
        s.line(i - 5, Y + 24, i + 5, Y + 14, INK, 1.3)
    for j in (y, Y):
        s.line(X + 5, j, X + 26, j, MUTED)
        s.line(X + 16, j + 5, X + 26, j - 5, INK, 1.3)
    s.box(x + w / 2 - 24, Y + 7, 48, 24, PAPER)
    s.text(x + w / 2, Y + 25, cols, 16, INK, 600, "middle", True)
    s.text(X + 30, y + h / 2 + 5, rows, 16, INK, 600, "start", True)


def labels(sheet, part, level, cells, rect, x, y, k):
    """Only add readable names to wide rooms. Mark stair ascent separately."""
    left, top, right, bottom = rect
    for label, (i, j, z) in part.destinations:
        if (
            (j != level and not (label == "stage" and level == 0))
            or label not in ROOMS
            or not (left <= i <= right and top <= z <= bottom)
        ):
            continue
        text = ROOMS[label]
        size = min(18, max(13, int(k * 1.5)))
        width = len(text) * size + 12
        u, v = x + (i - left + 0.5) * k, y + (z - top + 0.5) * k
        sheet.box(u - width / 2, v - size * 0.7, width, size * 1.4, PAPER, opacity=0.93, rx=2)
        sheet.text(u, v + size * 0.35, text, size, INK, 600, "middle")
    treads = set()
    for (i, j, z), direction in part.steps.items():
        if j == level + 1 and direction == "north" and (i, j + 4, z - 4) in part.steps and (i, z) in cells:
            treads.add((i, z))
    for i, z in treads:
        if (i - 1, z) in treads:
            continue
        n = 1
        while (i + n, z) in treads:
            n += 1
        u, v = x + (i - left + n * 0.5) * k, y + (z - top + 0.5) * k
        sheet.line(u, v, u, v - 4.5 * k, PINK, 2.4)
        for side in (-1, 1):
            sheet.line(u, v - 4.5 * k, u + side * 0.57 * k, v - 3.5 * k, PINK, 2.4)


class Sheet:
    def __init__(self, n, record, blocks, part):
        self.part, self.data = part, blocks
        self.name = record["name"]
        self.title = NAMES[n - 1]
        self.code = f"A–{n:02}"
        self.paper = Paper(1680, self.title)
        self.y = 210
        self.series = 0
        self.extent = limits(blocks)
        (x, X), (y, Y), (z, Z) = self.extent
        self.plan = x, z, X, Z
        desc = T["section range"].format(**record) + f"　　 X = {x}…{X}　　Y = {y}…{Y}　　Z = {z}…{Z}"
        self.paper.header(
            self.title,
            desc,
            self.code + "   /   SAKURAGI",
            T["dimensions"].format(X - x + 1, Z - z + 1, Y - y + 1),
            T["brand"],
        )
        self.context = {}
        self.legend()

    def legend(self):
        s = self.paper
        for j, (color, label) in enumerate(
            [
                ("#334f54", T["walls"]),
                ("#59b4c2", T["glazing"]),
                ("#df723d", T["doors"]),
                ("#d8a45b", T["woodwork"]),
                ("#c87387", T["beds"]),
            ]
        ):
            x = 60 + j * 111
            s.box(x, 196, 16, 16, color)
            s.text(x + 24, 210, label, 17, INK)
        s.text(635, 210, "↑", 21, PINK, 700)
        s.text(660, 210, T["up"], 17)
        s.text(1622, 210, T["orientation"], 17, MUTED, 500, "end")
        self.y = 243

    def panel(self, offset, width, entry):
        title, ref, cells, style, rect, cap, level = entry
        s = self.paper
        self.series += 1
        left, top, right, bottom = rect
        cols, rows = right - left + 1, bottom - top + 1
        # Keep the correct aspect ratio even for a thin elevation.
        k = floor(min((width - 100) / cols, cap / rows, 26) * 1000) / 1000
        w, h = k * cols, k * rows
        x, y = offset + (width - w - 53) / 2, self.y + 74
        s.line(offset, self.y, offset + width, self.y, INK, 1.4)
        s.text(offset, self.y + 34, f"{self.series:02}", 17, PINK, 700, "start", True)
        s.text(offset + 42, self.y + 36, title, 23, INK, 700)
        s.text(offset + width, self.y + 34, ref, 16, MUTED, 500, "end")
        if style in ("elevation", "section"):
            s.box(x, y, w, h, "#eff3f0")
        elif style == "roof":
            s.box(x, y, w, h, GRASS)
        else:
            s.box(x, y, w, h, "#e9eeea")
        if self.context and style == "floor":
            faded = {p: "#ced9d7" if d > level else "#fcfbf7" for p, (d, _) in self.context.items()}
            s.drawing(faded, rect, x, y, k)
        s.drawing(paint(cells, style, level), rect, x, y, k)
        if k >= 3:
            s.grid(x, y, cols, rows, k)
        else:
            s.grid(x, y, cols, rows, k, 10, 0.18)
        s.box(x, y, w, h, "none", RULE)
        if style == "floor":
            labels(s, self.part, level, cells, rect, x, y, k)
        if style in ("elevation", "section"):
            s.line(x - 6, y + h, x + w + 6, y + h, INK, 1.8)
        dimensions(s, x, y, w, h, cols, rows)
        return h + 149

    def row(self, *entries):
        n = len(entries)
        width = (1564 - (n - 1) * 54) / n
        h = max(self.panel(58 + j * (width + 54), width, entry) for j, entry in enumerate(entries))
        self.y += round(h)

    def elevation(self, side, cap=420):
        cells = view(self.data, side)
        label, direction = ELEVATIONS[side]
        return label, direction, cells, "elevation", frame(cells), cap, 0

    def section(self, x=None, z=None):
        if x is not None:
            cells = view(self.data, "west", -x, -x)
            tag, axis = T["north-south section"], T["cut X"].format(x)
        else:
            cells = view(self.data, "south", z, z)
            tag, axis = T["east-west section"], T["cut Z"].format(z)
        return tag, axis, cells, "section", frame(cells), 440, 0

    def roof(self, title=T["roof"], cap=565, rect=None):
        cells = view(self.data)
        return title, T["highest block"], cells, "roof", rect or self.plan, cap, 0

    def floor(self, level, title, cap=580, rect=None):
        cells = view(self.data, "top", level, level + 2)
        return title, f"Y = {level}…{level + 2}", cells, "floor", rect or frame(cells), cap, level

    def buildings(self):
        key = self.name
        (l, r), _, _ = self.extent
        if key == "honkan-and-clock":
            self.row(self.elevation("south", 660))
            self.row(self.elevation("north"), self.elevation("east"))
            self.row(self.elevation("west"), self.section(x=CFG["main"]["x"]))
            self.row(self.roof())
            spec = CFG["main"]
            self.row(self.section(z=spec["z"] + 18), self.section(x=spec["x"] - 8))
            for j in range(spec["floors"]):
                self.row(self.floor(j * PITCH, T["main floor"].format(j + 1)))
            h = spec["floors"] * PITCH
            rect = spec["x"] - 11, spec["z"] + 9, spec["x"] + 11, spec["z"] + 31
            floors = [
                self.floor(
                    h + j * PITCH,
                    T["observation deck"] if j == spec["tower_flights"] else T["tower floor"].format(j + 1),
                    400,
                    rect,
                )
                for j in range(spec["tower_flights"] + 1)
            ]
            for i in range(0, len(floors), 2):
                self.row(*floors[i : i + 2])
            return
        self.row(self.elevation("south"), self.elevation("north"))
        self.row(self.elevation("west", 365), self.elevation("east", 365))
        if key in WINGS:
            x, z, stories = WINGS[key]
            self.row(self.roof(), self.section(x=x))
            self.row(self.section(z=z + 7), self.floor(stories * PITCH, T["terrace"]))
            plans = [self.floor(j * PITCH, T["floor"].format(j + 1)) for j in range(stories)]
            for j in range(0, len(plans), 2):
                self.row(*plans[j : j + 2])
        elif key == "library":
            self.row(self.roof(), self.section(x=223))
            self.row(self.section(z=100), self.floor(0, T["first floor"]))
            self.row(self.floor(6, T["second floor"]), self.floor(12, T["third floor"]))
        elif key in HOUSES:
            self.row(self.roof(), self.section(x=(l + r) // 2))
            self.row(self.floor(0, T["first floor"]), self.floor(PITCH, T["second floor"]))
        else:
            self.row(self.roof(), self.section(x=(l + r) // 2))
            self.row(self.floor(0, T["first floor"], 855))

    def exterior(self):
        key = self.name
        if key == "skybridges":
            self.row(self.floor(6, T["bridge plan"], 680, (38, 108, 462, 242)))
            self.row(
                self.floor(6, T["junior to science"], 440, (100, 121, 140, 135)),
                self.floor(6, T["arts to senior"], 440, (360, 121, 400, 135)),
            )
            self.row(
                self.floor(6, T["west bridges"], 870, (40, 119, 110, 232)),
                self.floor(6, T["east bridges"], 870, (390, 119, 460, 232)),
            )
            for label, box in [
                (T["west bridge elevation"], (77, 134, 81, 163)),
                (T["east bridge elevation"], (427, 134, 431, 163)),
            ]:
                left, north, right, south = box
                cut = {p: b for p, b in self.data.items() if left <= p[0] <= right and north <= p[2] <= south}
                cells = view(cut, "west")
                self.row((label, T["north to south"], cells, "elevation", frame(cells), 380, 0))
        elif key in ("walkways", "perimeter", "gardens"):
            self.row(self.roof(T["location plan"], 1320))
            if key == "gardens":
                self.row(
                    self.roof(T["west garden"], 520, (126, 147, 184, 187)),
                    self.roof(T["east garden"], 520, (316, 147, 374, 187)),
                )
            if key == "perimeter":
                self.row(self.roof(T["gate opening"], 300, (213, 495, 287, 500)))
        elif key == "south-street":
            self.row(self.roof(T["location plan"], 1320))
            self.row(self.roof(T["crossing"], 620, (205, 501, 295, 540)))
        elif key == "bicycle-sheds":
            self.row(self.roof(T["cycle sheds"], 260))
            self.row(
                self.roof(T["west shed"], 490, (40, 260, 110, 282)),
                self.floor(0, T["west racks"], 490, (40, 260, 110, 282)),
            )
            self.row(
                self.roof(T["east shed"], 490, (390, 260, 460, 282)),
                self.floor(0, T["east racks"], 490, (390, 260, 460, 282)),
            )
        elif key == "sakura-avenue":
            self.row(self.roof(T["tree canopies"], 1160), self.floor(0, T["walkway"], 1160))
            self.row(self.elevation("west"), self.elevation("south"))
        else:
            self.row(self.roof(T["overhead view"], 844))
            self.row(self.floor(0, T["ground layout"], 620), self.elevation("south", 350))
            self.row(self.elevation("west", 290), self.elevation("east", 290))

    def save(self, dst):
        if self.name in WINGS or self.name in {
            "library",
            "honkan-and-clock",
            "front-gate",
            "gym",
            "auditorium",
            "refectory",
            "exhibition-hall",
            "gatehouse",
            "dojo",
            "kyudo",
            "tea-house",
            "botanical-house",
            "convenience-store",
            "diner",
            "dumpling-shop",
            *HOUSES,
        }:
            self.buildings()
        else:
            self.exterior()
        note = T["sheet footer"]
        if self.context:
            note = T["bridge footer"]
        h = self.paper.footer(self.y, self.code + "    SAKURAGI ACADEMY", note)
        self.paper.save(dst, h)
