"""Default drawings for projects without a custom sheet layout."""

from pathlib import Path
from tempfile import TemporaryDirectory
from xml.etree import ElementTree

from core.build import publish

from .blocks import paint, source, view
from .paper import INK, MUTED, Paper


def standard(folder, manifest, output):
    for number, entry, name, blocks in source(folder, manifest):
        title = entry["name"].replace("-", " ").title()
        sheet = Paper(1200, title)
        sheet.text(52, 63, title, 30, INK, 700)
        sheet.text(1148, 63, f"Sections {entry['first']} to {entry['last']}", 18, MUTED, 500, "end")
        for j, (axis, style) in enumerate((("top", "roof"), ("south", "elevation"))):
            cells = view(blocks, axis)
            xs, ys = zip(*cells)
            rect = min(xs), min(ys), max(xs), max(ys)
            width, height = max(xs) - min(xs) + 1, max(ys) - min(ys) + 1
            scale = min(1090 / width, 480 / height)
            y = 110 + j * 560
            sheet.line(52, y - 20, 1148, y - 20)
            label = "Top view" if axis == "top" else "South elevation"
            sheet.text(52, y + 12, f"{label}   /   {width} × {height}", 18, INK)
            x = (sheet.width - width * scale) / 2
            sheet.drawing(paint(cells, style), rect, x, y + 42, scale)
            if scale >= 4:
                sheet.grid(x, y + 42, width, height, scale)
        h = sheet.footer(1220, f"{number:02}", "Dimensions in blocks. North is up on the plan.")
        sheet.save(output / (name + ".svg"), h)


def draw(project, paths, manifest):
    with TemporaryDirectory(dir=paths.root) as tmp:
        output = Path(tmp)
        (project.draw or standard)(paths.designs, manifest, output)
        files = list(output.rglob("*.svg"))
        if not files:
            raise ValueError("No drawings produced")
        for path in files:
            root = ElementTree.parse(path).getroot()
            if root.tag != "{http://www.w3.org/2000/svg}svg" or not root.get("viewBox"):
                raise ValueError(f"Invalid SVG {path}")
        publish(output, paths.drawings)
        print(f"{paths.name} generated {len(files)} drawings")
