"""Orthographic projections of the actual construction files, including second halves."""

from collections import defaultdict
from functools import lru_cache
from pathlib import Path

from export.delivery import other
from export.text import read
from validation.geometry import check, decode

# Architectural drawing colours. Each swatch belongs to a specific block family.
PALETTE = {
    "df826e": "bricks",
    "ae6354": "red_terracotta polished_granite red_nether_brick_stairs red_mushroom_block red_mushroom",
    "a47860": "brown_terracotta mud_bricks brown_wool brown_bed brown_carpet brown_stained_glass brown_mushroom_block brown_mushroom podzol jungle_log",
    "f8b56c": "orange_candle orange_terracotta orange_concrete orange_wool orange_carpet pumpkin carved_pumpkin jack_o_lantern"
    " orange_bed orange_stained_glass red_sand orange_tulip",
    "e39999": "pink_terracotta",
    "426467": "dark_prismarine dark_prismarine_slab",
    "445565": "deepslate_tiles",
    "4c555e": "polished_deepslate anvil blast_furnace",
    "313e46": "polished_blackstone blackstone_slab black_candle black_concrete black_wool black_carpet black_bed",
    "939d9c": "stone stone_bricks stone_brick_slab stone_brick_wall stone_brick_stairs mossy_cobblestone",
    "a3a9a7": "polished_andesite andesite gray_wool mycelium",
    "d9d7cd": "smooth_stone",
    "e4e1d9": "polished_diorite lightning_rod",
    "f5f2e8": "calcite quartz_block quartz_slab smooth_quartz_slab quartz_pillar quartz_stairs smooth_quartz bone_block snow_block",
    "f9f9f2": "white_concrete white_wool white_carpet cobweb end_rod white_candle white_tulip mushroom_stem",
    "d1b18a": "spruce_planks spruce_slab packed_mud",
    "b38a61": "stripped_spruce_wood",
    "a57b56": "spruce_stairs spruce_fence",
    "755344": "dark_oak_planks dark_oak_fence dark_oak_stairs oak_log cherry_log dark_oak_slab spruce_log",
    "ddac67": "oak_planks stripped_oak_wood",
    "e8ca8c": "birch_planks bamboo_planks smooth_sandstone birch_fence birch_log birch_slab bamboo_fence sand shroomlight",
    "c99791": "cherry_planks cherry_slab stripped_cherry_wood cherry_stairs cherry_fence cherry_wall_sign",
    "c79350": "birch_stairs oak_stairs",
    "65a9bb": "glass white_stained_glass white_stained_glass_pane",
    "5194a7": "cyan_stained_glass light_blue_stained_glass",
    "344950": "iron_bars",
    "c4cace": "iron_block iron_door",
    "b9855b": "note_block crafting_table lectern loom cartography_table fletching_table smithing_table composter chest jukebox",
    "956245": "bookshelf",
    "997250": "barrel",
    "679ba0": "prismarine_bricks oxidized_copper cyan_terracotta cyan_concrete cyan_bed cyan_candle",
    "78b8ce": "light_blue_wool light_blue_concrete light_blue_bed light_blue_carpet",
    "416b98": "blue_candle blue_concrete blue_wool blue_carpet blue_bed cornflower blue_orchid blue_stained_glass",
    "628860": "green_candle green_terracotta green_concrete green_bed green_wool green_carpet",
    "89a86b": "lime_terracotta moss_block lime_concrete fern melon lime_wool lime_bed lime_carpet lime_stained_glass",
    "676c6a": "cauldron furnace smoker brewing_stand dispenser stonecutter",
    "f4c36e": "gold_block yellow_concrete yellow_wool yellow_carpet hay_block dandelion yellow_stained_glass yellow_bed",
    "ffedb7": "sea_lantern lantern soul_lantern",
    "ab8acc": "amethyst_block purple_bed",
    "9386ae": "purple_concrete purple_wool purple_candle purple_carpet purple_stained_glass allium",
    "d75d57": "red_concrete red_bed red_carpet red_wool red_candle poppy target red_stained_glass red_tulip enchanting_table",
    "e4e9e8": "white_bed lily_of_the_valley",
    "de949e": "pink_wool pink_concrete pink_carpet cake pink_bed pink_candle pink_tulip cactus_flower",
    "c37ca5": "magenta_concrete magenta_wool magenta_stained_glass magenta_bed magenta_carpet",
    "7c976f": "azalea_leaves azalea spruce_leaves jungle_leaves cactus",
    "609076": "oak_leaves",
    "a7b177": "flowering_azalea_leaves flowering_azalea",
    "eeafb8": "cherry_leaves",
    "865c3f": "dirt dead_brain_coral_block dead_bush",
    "db7148": "dark_oak_door birch_door",
}
COLORS = {name: "#" + color for color, names in PALETTE.items() for name in names.split()}
GRASS = "#d9e3cd"


def source(folder, index):
    for number, record in enumerate(index["components"], 1):
        name = record["name"]
        filename = f"{number:02}-{name}"
        voxels = {}
        rows = index["sections"][record["first"] - 1 : record["last"]]
        parts = read(folder / (filename + ".txt"))
        for row, body in zip(rows, parts, strict=True):
            batch, _ = decode(body)
            check(row["count"] == len(batch) and Path(row["file"]).stem == filename, filename)
            for p, b in batch.items():
                name = b.split("[")[0]
                check(p not in voxels, b, p)
                voxels[p] = name
                q = other(p, b)
                if q is not None:
                    check(q not in voxels, q)
                    voxels[q] = name
        yield number, record, filename, voxels


def limits(voxels):
    return tuple((min(a), max(a)) for a in zip(*voxels))


def view(voxels, axis="top", lo=None, hi=None):
    """Depth increases towards the reader. Plan axes point east and south."""
    cells = {}
    for (x, y, z), b in voxels.items():
        if axis == "top":
            i, j, d = x, z, y
        elif axis == "south":
            i, j, d = x, -y, z
        elif axis == "north":
            i, j, d = -x, -y, -z
        elif axis == "west":
            i, j, d = z, -y, -x
        elif axis == "east":
            i, j, d = -z, -y, x
        else:
            raise ValueError(axis)
        if (lo is not None and d < lo) or (hi is not None and d > hi):
            continue
        if (i, j) not in cells or d > cells[i, j][0]:
            cells[i, j] = (d, b)
    return cells


@lru_cache(None)
def tint(rgb, steps):
    val = [int(rgb[j : j + 2], 16) for j in (1, 3, 5)]
    goal = (255, 253, 247) if steps > 0 else (22, 42, 53)
    return "#" + "".join(f"{round(v + (g - v) * abs(steps) / 100):02x}" for v, g in zip(val, goal))


def plan_color(b, offset):
    if b.endswith("_door"):
        return "#df723d"
    if "glass" in b:
        return "#59b4c2"
    if offset == 0:
        return tint(COLORS.get(b, "#859293"), 48)
    if offset >= 2 and b in {
        "white_concrete",
        "bricks",
        "birch_planks",
        "quartz_pillar",
        "smooth_quartz",
        "smooth_sandstone",
        "smooth_stone",
        "stone_bricks",
        "prismarine_bricks",
        "stripped_spruce_wood",
    }:
        return "#334f54"
    if b.endswith("_stairs"):
        return "#ac724b" if b != "quartz_stairs" else "#697e84"
    if b.endswith("_bed"):
        return "#c87387"
    if b == "bookshelf":
        return "#905a42"
    if b == "barrel":
        return "#926035"
    if b == "oak_planks":
        return "#d8a45b"
    return COLORS.get(b, "#859293")


def paint(cells, style, level=0):
    """Block heights cast a short southeast shadow on roof plans."""
    tones = {}
    if style == "roof":
        shadow = {}
        for (i, j), (y, b) in cells.items():
            if y < 3:
                continue
            for t in range(1, 1 + min(10, (y + 4) // 5)):
                p = (i + (t + 1) // 2, j + t)
                h = y - 5 * (t - 1)
                if h > cells.get(p, (-1, ""))[0]:
                    shadow[p] = max(shadow.get(p, 0), 22 - t)
        for p, s in shadow.items():
            if p not in cells:
                tones[p] = tint(GRASS, s)
    for (i, j), (d, b) in cells.items():
        if style == "floor":
            c = plan_color(b, d - level)
        elif style == "section":
            c = tint(COLORS.get(b, "#859293"), -22)
        else:
            c = COLORS.get(b, "#859293")
            if style == "roof":
                depth = sum(cells.get(p, (-1, ""))[0] < d for p in ((i - 1, j), (i, j - 1)))
                delta = depth * 4 - shadow.get((i, j), 0)
                if b.endswith("leaves"):
                    delta += ((i * 23 + j * 13 + i * j) % 5 - 2) * 4
                c = tint(c, delta)
            elif style == "elevation":
                up = cells.get((i, j - 1))
                left = cells.get((i - 1, j))
                c = tint(c, -20 if up and up[0] > d else -9 if left and left[0] > d else 0)
        tones[i, j] = c
    return tones


def paths(tones, box):
    """Run-length encode cells to keep the SVG small and zoomable."""
    x, z, X, Z = box
    rows = defaultdict(list)
    for (i, j), c in tones.items():
        if x <= i <= X and z <= j <= Z:
            rows[j - z].append((i - x, c))
    pieces = defaultdict(list)
    for j, row in sorted(rows.items()):
        start = end = -2
        color = None
        for i, c in sorted(row):
            if c != color or i != end + 1:
                if color:
                    pieces[color].append(f"M{start} {j}h{end - start + 1}v1H{start}Z")
                start, color = i, c
            end = i
        if color:
            pieces[color].append(f"M{start} {j}h{end - start + 1}v1H{start}Z")
    for color, runs in sorted(pieces.items()):
        yield f'<path fill="{color}" d="{"".join(runs)}"/>'
