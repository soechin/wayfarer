"""Regenerate the SVG sheets using each numbered text section as geometry."""

from drafting.blocks import source, view
from validation.geometry import check

from .campus import campus
from .sheets import Sheet
from .site import NAMES, site


def atlas(folder, index, output):
    dest = output / "drawings"
    dest.mkdir(exist_ok=True)
    world = {}
    info = []
    for (n, entry, key, blocks), part in zip(source(folder, index), campus(), strict=True):
        check(entry["name"] == part.name, "Component order changed", key)
        for group in (part.blocks, part.beds, part.doors):
            for point, block in group.items():
                check(blocks.get(point) == block.split("[")[0], "Stale room metadata", key, point)
        info.append(entry)
        sheet = Sheet(n, entry, blocks, part)
        if part.name == "skybridges":
            sheet.context = view(world, "top", 6, 8)
        sheet.save(dest / (key + ".svg"))
        world.update(blocks)
    check(len(world) == index["occupied"] and len(NAMES) == len(info), "Coverage mismatch")
    for ground in (False, True):
        site(output / ("campus-ground.svg" if ground else "campus.svg"), world, info, ground)
