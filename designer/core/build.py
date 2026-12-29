"""Stage designs, validate the emitted geometry, then publish the selected project."""

import csv
import io
import json
from pathlib import Path
from tempfile import TemporaryDirectory

from core.project import SLUG
from export import text
from export.delivery import batches, bounds, encode
from validation.geometry import Survey, check


def inspect(project, folder, existing=None):
    survey = Survey(project)
    rows, additions, components = [], [], []
    names = set()
    for index, part in enumerate(project.parts(), 1):
        check(SLUG.fullmatch(part.name) and part.name not in names, "Invalid or duplicate name", part.name)
        names.add(part.name)
        name = f"{index:02}-{part.name}.txt"
        path = folder / name
        if existing is not None:
            bodies = [
                text.inscribe(
                    encode(batch, opens),
                    {p: part.signs[p] for p in batch if p in part.signs},
                    {p: part.contents[p] for p in batch if p in part.contents},
                )
                for batch, opens in batches(part, survey.world, project.batch)
            ]
            description = project.descriptions.get(part.name, "")
            path.write_text(text.render(description, bodies), encoding="utf-8")
        first = len(rows) + 1
        survey.record(part)
        expected = part.blocks | part.beds | part.doors
        check(len(expected) == len(part.blocks) + len(part.beds) + len(part.doors), "Overlapping fixtures", name)
        for n, body in enumerate(text.read(path), 1):
            data, occupied = survey.consume(body, part.name)
            check(len(data) <= project.batch, "Batch too large", name, n)
            for p, b in data.items():
                check(expected.pop(p, None) == b, name, n, p, b)
            rows.append(
                {"number": len(rows) + 1, "file": name, "build": n, "count": len(data), "bounds": bounds(occupied)}
            )
        check(not expected, name, "Incomplete geometry", len(expected))
        check(text.signs(path) == part.signs, name, "Texts of the signs")
        check(text.contents(path) == part.contents, name, "What lies in the containers")
        components.append(
            {
                "name": part.name,
                "first": first,
                "last": len(rows),
                "count": sum(r["count"] for r in rows[first - 1 :]),
            }
        )
        additions.extend({"building": part.name, "action": action, "at": at} for action, at in part.extras)
    check(rows, "No components")
    extra = {p.name for p in (existing or folder).glob("*.txt")} - {row["file"] for row in rows}
    check(not extra, "Unmatched design files. Move or rename them before renumbering", extra)
    survey.inspect()
    manifest = {
        "origin": "Northwest floor block, x east, y up, z south",
        "bounds": survey.bounds,
        "placements": sum(survey.materials.values()),
        "occupied": len(survey.world),
        "components": components,
        "sections": rows,
        "manual": additions,
    }
    csv_text = io.StringIO()
    writer = csv.writer(csv_text, lineterminator="\n")
    writer.writerow(["item", "placements"])
    writer.writerows(sorted(survey.materials.items()))
    return manifest, csv_text.getvalue()


def publish(stage, target):
    """Leave identical files (including timestamps) untouched."""
    target.mkdir(parents=True, exist_ok=True)
    for src in sorted(stage.rglob("*")):
        if src.is_file():
            dest = target / src.relative_to(stage)
            dest.parent.mkdir(exist_ok=True, parents=True)
            if not dest.exists() or src.read_bytes() != dest.read_bytes():
                src.replace(dest)


def generate(project, paths):
    with TemporaryDirectory(dir=paths.root) as tmp:
        folder = Path(tmp) / "designs"
        folder.mkdir()
        manifest, materials = inspect(project, folder, paths.designs)
        reports = Path(tmp) / "reports"
        reports.mkdir()
        (reports / "build-order.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        (reports / "materials.csv").write_text(materials, encoding="utf-8")
        publish(folder, paths.designs)
        publish(reports, paths.reports)
    return manifest


def validate(project, paths):
    manifest, materials = inspect(project, paths.designs)
    for name, data in [("build-order.json", json.dumps(manifest, indent=2) + "\n"), ("materials.csv", materials)]:
        path = paths.reports / name
        if path.exists():
            check(path.read_text(encoding="utf-8") == data, "Stale report", path)
    return manifest
