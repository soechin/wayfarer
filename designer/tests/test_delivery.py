"""Regression tests for export, implicit halves, support and reserved openings."""

import shutil
import subprocess
import sys
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase

from components.blocks import DIR, Part
from core.build import generate
from core.project import ROOT, Project, Workspace, load
from export.delivery import SPAN, batches, encode
from export.text import read
from validation.geometry import Survey, decode


class DeliveryTest(TestCase):
    @classmethod
    def setUpClass(cls):
        temp = TemporaryDirectory()
        cls.addClassCleanup(temp.cleanup)
        cls.paths = Workspace("sakuragi-academy", Path(temp.name) / "designer")
        cls.paths.root.mkdir()
        for name in ("designer.py", "core", "components", "projects", "drafting", "export", "validation"):
            if name.endswith(".py"):
                shutil.copyfile(ROOT / name, cls.paths.root / name)
            else:
                shutil.copytree(ROOT / name, cls.paths.root / name)
        cls.project = load(cls.paths.name)
        cls.manifest = generate(cls.project, cls.paths)

    def test_school(self):
        self.assertEqual(len(self.manifest["components"]), 37)
        self.assertEqual(len(self.manifest["sections"]), 600)
        self.assertEqual(self.manifest["placements"], 499516)
        for file in self.paths.designs.glob("*.txt"):
            text = file.read_text(encoding="utf-8")
            key = file.stem.split("-", 1)[1]
            description = self.project.descriptions[key]
            self.assertIn("build_design", description)
            self.assertTrue(
                text.startswith("".join(f"# {s}\n" for s in description.splitlines()) + "\n# build 1\n")
            )

    def test_perimeter_follows_wall_from_gate(self):
        bodies = read(self.paths.designs / "36-perimeter.txt")
        self.assertEqual(len(bodies), 28)
        # Walk the delivered wall column by column, including the turns.
        x, z = 228, 500
        visited = set()
        corners = {}
        for body in bodies:
            blocks, _ = decode(body)
            corners.update({p: b for p, b in blocks.items() if p[0] in (0, 500) and p[1] == 4 and p[2] in (0, 500)})
            columns = {(u, v) for u, _, v in blocks}
            self.assertTrue(columns.isdisjoint(visited))
            visited.update(columns)
            while columns:
                neighbours = {(x + dx, z + dz) for dx, dz in DIR.values()} & columns
                self.assertEqual(len(neighbours), 1, (x, z))
                x, z = neighbours.pop()
                columns.remove((x, z))
        self.assertEqual((x, z), (273, 500))
        self.assertEqual(len(visited), 4 * 500 - 45)
        self.assertEqual(corners[0, 4, 0], "sea_lantern")
        for x, z in ((0, 500), (500, 0), (500, 500)):
            self.assertEqual(corners[x, 4, z], "stone_brick_slab")

    def test_route_keeps_whole_runs_within_limits(self):
        wall = Part("wall")
        for i, x in enumerate((0, 1, 2, 2 + SPAN)):
            wall.runs[x, 0] = i
        for x, z in reversed(wall.runs):
            wall.box(x, 0, z, x, 1, z, "bricks")
        # The first cut is for the item limit, the second for distance.
        self.assertEqual(
            [[x for x, _, _ in group] for group, _ in batches(wall, {}, 5)],
            [[0, 0, 1, 1], [2, 2], [2 + SPAN, 2 + SPAN]],
        )
        with self.assertRaisesRegex(ValueError, "exceeds the section limits"):
            list(batches(wall, {}, 1))
        del wall.runs[0, 0]
        with self.assertRaisesRegex(ValueError, "Missing route"):
            list(batches(wall, {}, 5))

    def test_route_includes_bed_head_in_span(self):
        deck = Part("deck")
        deck.put(0, 0, 0, "stone")
        deck.bed(SPAN - 1, 1, 0, "east", "red")
        deck.runs = {(0, 0): 0, (SPAN - 1, 0): 1}
        self.assertEqual([group for group, _ in batches(deck, {}, 5)], [deck.blocks, deck.beds])
        deck.runs[SPAN - 1, 0] = 0
        with self.assertRaisesRegex(ValueError, "exceeds the section limits"):
            list(batches(deck, {}, 5))

    def test_comment_reader(self):
        with TemporaryDirectory() as tmp:
            path = Path(tmp) / "design.txt"
            path.write_text("# Notes\n# build 1: deck\n# Extra\nstone at=1,0,1\n# build 2\nstone at=1,1,1\n")
            self.assertEqual(read(path), ["stone at=1,0,1", "stone at=1,1,1"])
            path.write_text("# Directions\nstone at=1,0,1\n")
            self.assertEqual(read(path), ["stone at=1,0,1"])
            path.write_text("# build 2\nstone at=1,0,1\n")
            with self.assertRaisesRegex(ValueError, "Expected # build"):
                read(path)

    def test_translation(self):
        manifest = self.manifest
        with TemporaryDirectory() as tmp:
            folder = Path(tmp) / "translated"
            result = subprocess.run(
                [
                    sys.executable,
                    "-B",
                    str(self.paths.root / "designer.py"),
                    "section",
                    self.paths.name,
                    "--export",
                    str(folder),
                    "--origin",
                    "-250",
                    "64",
                    "-500",
                ],
                capture_output=True,
                text=True,
                check=True,
            )
            self.assertIn("0,69,-179", result.stdout)
            self.assertIn("-126..-74,65,-434..-412", result.stdout)
            outputs = sorted(folder.glob("*.txt"))
            self.assertEqual(len(outputs), len(manifest["sections"]))
            grouped = {}
            for path, row in zip(outputs, manifest["sections"], strict=True):
                key = row["file"]
                if key not in grouped:
                    grouped[key] = read(self.paths.designs / key)
                source = grouped[key][row["build"] - 1]
                planned, holes = decode(source)
                blocks, opens = decode(path.read_text())
                self.assertEqual(len(blocks), row["count"])
                self.assertEqual({(x - 250, y + 64, z - 500): b for (x, y, z), b in planned.items()}, blocks)
                self.assertEqual({(x - 250, y + 64, z - 500) for x, y, z in holes}, opens)
            single = subprocess.check_output(
                [
                    sys.executable,
                    "-B",
                    str(self.paths.root / "designer.py"),
                    "section",
                    self.paths.name,
                    "1",
                    "--origin",
                    "-250",
                    "64",
                    "-500",
                ],
                text=True,
            )
            self.assertEqual(outputs[0].read_text(), single)

    def test_hole_survives_compression(self):
        points = {(x, y, z): "bricks" for x in range(5) for y in range(3) for z in range(2)}
        doors = [(3, 1, 0), (3, 2, 0)]
        for p in doors:
            points.pop(p)
        self.assertEqual(decode(encode(points, doors)), (points, set(doors)))

    def test_unsupported(self):
        with self.assertRaisesRegex(ValueError, "unsupported section"):
            Survey(self.project).consume("stone at=0,0,0;1,1,0", "test")

    def test_plants_need_soil(self):
        for ground, plant in (("moss_block", "poppy"), ("oak_planks", "red_candle")):
            survey = Survey(Project(list, 1, 1))
            survey.consume(f"{ground} at=0,0,0\n{plant} at=0,1,0", "test")
            survey.inspect()
        survey = Survey(Project(list, 1, 1))
        survey.consume("oak_planks at=0,0,0\npoppy at=0,1,0", "test")
        with self.assertRaisesRegex(ValueError, "soil"):
            survey.inspect()

    def test_bed_head(self):
        survey = Survey(self.project)
        survey.consume("stone at=1..2,0,1\nred_bed[facing=east] at=1,1,1", "test")
        with self.assertRaisesRegex(ValueError, "collision"):
            survey.consume("stone at=2,1,1", "test")

    def test_opening(self):
        survey = Survey(self.project)
        survey.consume("stone at=1,0,1\nopen at=1,1..2,1", "test")
        with self.assertRaisesRegex(ValueError, "collision"):
            survey.consume("stone at=1,1,1", "test")

    def test_bad_directions_and_ranges(self):
        for value in ("oak_stairs at=1,0,1", "air at=1,1,1", "stone at=2..1,0,1", "stone at=1,0,1;1,0,1"):
            with self.assertRaises(ValueError):
                decode(value)
