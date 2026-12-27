"""Survey sheets drawn from the emitted blocks, including the second halves of fixtures."""

from collections import defaultdict

from drafting.blocks import COLORS, source, tint, view
from drafting.paper import INK, MUTED, RULE, Paper

from .labels import labels
from .model import BRASS, COPPER, ENTRY, GATES, LEVELS, PATINA, TEAL, WINDOW
from .towers import PLAIN, WALL_TOWERS

SEA = "#13786f"
OCHRE = "#ba552d"
NAVY = "#102e37"
SKY = "#e5edea"
PAINT = COLORS | {
    COPPER: "#cb7047", PATINA: "#4ba994", BRASS: "#ecb547", TEAL: "#216461", WINDOW: "#307686",
    "cyan_terracotta": "#455662", "yellow_wool": "#f3b93a", "yellow_stained_glass": "#f8cd73",
    "smooth_sandstone": "#ead5ab", "deepslate_tiles": "#293b44", "spruce_planks": "#a96940",
    "dark_oak_planks": "#614235", "bamboo_planks": "#ffca59", "polished_andesite": "#7d9294",
    "stone_bricks": "#b4bdb9", "smooth_stone": "#d6d6c9", "light_blue_stained_glass": "#7ec8cd",
    "green_wool": "#668946", "yellow_bed": "#edb238", "orange_bed": "#de723a", "spruce_door": "#f8a541",
    "iron_door": "#dae4ec", "stone_pressure_plate": "#e58b34", "redstone_lamp": "#8f4937", "lever": "#c33421",
}


def axon(sheet, world):
    """Each visible cube face covers two triangles of the isometric lattice.

    Compare depth on triangles rather than whole blocks so that roof lines and
    the undersides of bridges clip correctly. Group by ink for a compact SVG.
    """
    visible = {}
    for (x, y, z), block in world.items():
        u, v = x - z, x + z - 2 * y
        depth = x + y + z
        color = PAINT[block]
        for delta, shade, triangles in (
            ((0, 1, 0), 9, ((0, -1, 1), (0, -1, -1))),
            ((1, 0, 0), -35, ((1, 0, -1), (0, 1, 1))),
            ((0, 0, 1), -9, ((-1, 0, 1), (0, 1, -1))),
        ):
            dx, dy, dz = delta
            if (x + dx, y + dy, z + dz) in world:
                continue
            for i, j, side in triangles:
                key = u + i, v + j, side
                if key not in visible or visible[key][0] < depth:
                    visible[key] = depth, tint(color, shade)
    groups = defaultdict(list)
    for (u, v, side), (_, color) in visible.items():
        groups[color].append(f"M{u} {v-1}l{side} 1 {-side} 1Z")
    sheet.items.append('<g transform="translate(800 837) scale(3 1.64)" stroke-width=".14" stroke-linejoin="round">')
    for color, paths in sorted(groups.items()):
        sheet.items.append(f'<path fill="{color}" stroke="{color}" d="{"".join(paths)}"/>')
    sheet.items.append("</g>")


def panorama(world, manifest, output):
    a = Paper(1600, labels["brand"])
    a.box(0, 0, 1600, 1710, SKY)
    for x in range(0, 1601, 80):
        a.line(x, 0, x, 1710, "#dae6e2")
    for y in range(0, 1710, 80):
        a.line(0, y, 1600, y, "#dae6e2")
    axon(a, world)
    a.text(70, 95, "01     /     THE FOLDED CITY", 23, SEA, 700, mono=True, spacing=2)
    a.text(65, 221, labels["title"], 112, NAVY, 800, spacing=14)
    a.line(70, 265, 530, 265, OCHRE, 5)
    a.text(70, 320, labels["tag"], 25, INK, 600)
    a.text(70, 368, "241 × 241 × 223   /   R 80", 22, MUTED, 500, mono=True)
    a.text(1530, 112, "90°", 96, OCHRE, 700, "end", True)
    a.text(1530, 150, "NW   /   SE", 18, INK, 600, "end", True)
    a.text(1530, 1520, labels["scope"].format(len(manifest["sections"]), manifest["placements"]),
           23, INK, 600, "end")
    a.text(1530, 1564, labels["dry"], 21, MUTED, 500, "end")
    a.footer(1635, "FC     /     01", labels["axon"])
    a.save(output / "01-city.svg", 1710)


def page(code, name, note):
    a = Paper(1480, labels[name])
    a.text(56, 59, labels["brand"], 19, SEA, 700, spacing=2)
    a.text(54, 125, labels[name], 46, NAVY, 700)
    a.text(1424, 61, f"FC    /    0{code}", 22, OCHRE, 700, "end", True)
    a.text(1424, 122, labels[note], 19, MUTED, 500, "end")
    a.line(56, 158, 1424, 158, INK, 2)
    return a


def finish(sheet, output, name, bottom, note):
    height = sheet.footer(bottom, "FC     /     " + name[:2], labels[note])
    sheet.save(output / (name + ".svg"), height)


def panel(a, world, axis, rect, x, y, scale, lo=None, hi=None, grid=0):
    cells = view(world, axis, lo, hi)
    tones = {}
    for (i, j), (d, b) in cells.items():
        c = PAINT[b]
        if axis == "top" and lo is not None and d == lo:
            c = tint(c, 20)
        if cells.get((i, j - 1), (d,))[0] > d or cells.get((i - 1, j), (d,))[0] > d:
            c = tint(c, -18)
        tones[i, j] = c
    w, h = rect[2] - rect[0] + 1, rect[3] - rect[1] + 1
    a.box(x, y, w * scale, h * scale, SKY)
    a.drawing(tones, rect, x, y, scale)
    if grid:
        a.grid(x, y, w, h, scale, grid)


def key(a, x, y, number, title, note, color=SEA):
    a.badge(x, y - 6, number, color, 17)
    a.text(x + 31, y, title, 22, INK, 700)
    a.text(x + 31, y + 33, note, 17, MUTED, 500, mono=True)


def clocks(world, output):
    a = page(2, "clocks", "clock-note")
    panel(a, world, "west", (0, -222, 240, 0), 56, 200, 4.1, -135, -76)
    for y in (0, *LEVELS, 220):
        v = 200 + (222.5 - y) * 4.1
        a.line(42, v, 56, v, SEA, 2)
        a.text(36, v + 5, y, 14, MUTED, anchor="end", mono=True)
    a.circle(56 + 142 * 4.1, 200 + 83 * 4.1, 32, "none", OCHRE, 3)
    a.text(1080, 227, labels["needles"], 23, INK, 700)
    panel(a, world, "west", (130, -152, 154, -128), 1080, 254, 13, -104, -80, 1)
    key(a, 1097, 648, 1, labels["sun-clock"], "92   138   143")
    key(a, 1097, 745, 2, labels["moon-clock"], "92   141   140")
    key(a, 1097, 842, 3, labels["balcony"], "100   130   143", OCHRE)
    a.scale(1080, 984, 40, 164)
    finish(a, output, "02-clocks", 1162, "clock-foot")


def ground(world, output):
    a = page(3, "plain", "plan-note")
    panel(a, world, "top", (0, 74, 240, 240), 64, 200, 5.6, 0, 3)
    for n, t in enumerate(PLAIN, 1):
        a.badge(64 + (t.x + 0.5) * 5.6, 200 + (t.street - 73.5) * 5.6, n, SEA)
        i, j = n - 1, (n - 1) // 5
        x, y = 82 + i % 5 * 270, 1198 + j * 57
        a.badge(x, y - 5, n, SEA)
        a.text(x + 24, y, labels[t.name], 19, INK, 600)
        a.text(x + 206, y, f"{t.floors}F", 17, MUTED, 500, "end", True)
    for x, z, num in ((ENTRY[0], 237, 16), (120, 213, 17), (127, 144, 18)):
        a.badge(64 + (x + .5) * 5.6, 200 + (z - 73.5) * 5.6, num, OCHRE)
    for i, (name, pos) in enumerate((("entrance", ENTRY), ("station", (120, 0, 213)), ("ascent", (127, 0, 144)))):
        key(a, 82 + 415 * i, 1390, 16 + i, labels[name], "   ".join(map(str, pos)), OCHRE)
    a.north(1390, 1385)
    finish(a, output, "03-streets", 1483, "plan-foot")


def galleries(world, output):
    a = page(4, "bridges", "bridge-note")
    for j, y in enumerate(reversed(LEVELS)):
        top = 201 + 366 * j
        a.text(56, top + 20, f"Y +{y:03}", 24, SEA, 700, mono=True)
        a.text(1424, top + 20, labels[f"deck-{y}"], 19, OCHRE, 600, "end")
        panel(a, world, "top", (0, 0, 240, 47), 64, top + 43, 5.6, y, y + 3)
        for t in WALL_TOWERS:
            if t.street == y:
                a.text(64 + (t.x + .5) * 5.6, top + 339, labels[t.name], 17, INK, 600, "middle")
    finish(a, output, "04-galleries", 1677, "bridge-foot")


def refuge(world, output):
    a = page(5, "haven", "haven-note")
    for j, y in enumerate((90, 130)):
        x = 56 + 466 * j
        a.text(x, 219, labels[f"deck-{y}"], 23, INK, 600)
        panel(a, world, "top", (76, 20, 138, 159), x, 248, 7, y, y + 3)
    for j, cx, z, n in ((0, 103, 143, 1), (1, 103, 65, 2), (1, 100, 143, 3)):
        a.badge(56 + 466 * j + (cx - 75.5) * 7, 248 + (z - 19.5) * 7, n, SEA, 13)
    a.text(997, 219, labels["cabin"], 23, INK, 600)
    panel(a, world, "top", (105, 45, 117, 57), 997, 248, 32, 90, 93, 1)
    for n, (name, pos) in enumerate((("sun-clock", "103   90   143"), ("moon-clock", "103   130   65"),
                                     ("balcony", "100   130   143"), ("source", "141   220   5")), 1):
        key(a, 1014, 724 + n * 100, n, labels[name], pos)
    finish(a, output, "05-refuge", 1280, "haven-foot")


def controls(world, output):
    a = page(6, "signal", "signal-note")
    a.text(57, 220, labels["front"], 24, INK, 600)
    panel(a, world, "south", (116, -4, 124, 0), 56, 253, 76, 213, 213, 1)
    a.text(795, 220, labels["wiring"], 24, INK, 600)
    panel(a, world, "top", (116, 211, 124, 215), 795, 253, 70, 1, 2, 1)
    a.text(795, 657, labels["how"], 18, MUTED)
    for i, label in enumerate(("site", "door", "plates", "switch", "lamp")):
        a.text(56 + 275 * i, 747, labels[label], 19, SEA, 700)
    for j, (name, x, y, z) in enumerate(GATES):
        v = 810 + 66 * j
        a.line(56, v - 43, 1424, v - 43, RULE)
        a.text(56, v, labels[name], 20, INK, 600)
        for i, s in enumerate((f"{x},{y+1},{z}", f"{z-1}  /  {z+1}", f"{x+3},{y+2},{z+1}", f"{x+3},{y+2},{z}")):
            a.text(331 + i * 275, v, s, 19, INK, mono=True)
    a.line(56, 997, 1424, 997, INK, 2)
    a.text(56, 1056, labels["water"], 24, OCHRE, 700)
    a.text(56, 1108, labels["trough"], 20, INK)
    a.text(56, 1155, labels["lip"], 20, INK)
    finish(a, output, "06-controls", 1212, "control-foot")


def atlas(folder, manifest, output):
    world = {}
    for _, _, _, blocks in source(folder, manifest):
        world.update(blocks)
    panorama(world, manifest, output)
    for draw in (clocks, ground, galleries, refuge, controls):
        draw(world, output)
