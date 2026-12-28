"""Regenerate the city in isolation and inspect the delivered block strings."""

from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase
from xml.etree import ElementTree

from components.blocks import LIGHT
from core.build import generate
from core.project import Workspace, load
from drafting.render import draw
from export.delivery import SPAN, adjacent, other
from export.text import read
from validation.geometry import Survey, decode


class FoldedCityTest(TestCase):
    @classmethod
    def setUpClass(cls):
        temp = TemporaryDirectory()
        cls.addClassCleanup(temp.cleanup)
        cls.paths = Workspace("folded-city", Path(temp.name))
        cls.project = load(cls.paths.name)
        cls.manifest = generate(cls.project, cls.paths)
        cls.world = {}
        cls.controls = []
        for file in sorted(cls.paths.designs.glob("*.txt")):
            for body in read(file):
                batch, holes = decode(body)
                if file.name.endswith(("-controls.txt", "-gate.txt")):
                    cls.controls.append((batch, holes))
                for p, b in batch.items():
                    cls.world[p] = b
                    q = other(p, b)
                    if q:
                        cls.world[q] = b

    def test_city_delivery(self):
        m = self.manifest
        self.assertEqual(m["bounds"], [[0, 240], [0, 222], [0, 240]])
        self.assertEqual(len(self.world), m["occupied"])
        self.assertEqual({c["name"] for c in m["components"]}, set(self.project.descriptions))
        for file in self.paths.designs.glob("*.txt"):
            self.assertIn("build_design", file.read_text(encoding="utf-8").split("# build 1")[0])
        for row in m["sections"]:
            for lo, hi in row["bounds"]:
                self.assertLess(hi - lo, SPAN, row)
        draw(self.project, self.paths, m)
        sheets = list(self.paths.drawings.glob("*.svg"))
        self.assertEqual(len(sheets), 6)
        for path in sheets:
            self.assertIn("viewBox", ElementTree.parse(path).getroot().attrib)

    def test_needle_gap_and_streets(self):
        w = self.world
        self.assertEqual(w[92, 138, 143], LIGHT)
        self.assertEqual(w[92, 141, 140], LIGHT)
        for y in range(138, 142):
            for z in range(140, 144):
                if (y, z) not in {(138, 143), (141, 140)}:
                    self.assertNotIn((92, y, z), w)
        # Follow the painted avenue from the plaza, up the bend and to its top.
        y, z = 0, 239
        while (y, z) != (220, 2):
            self.assertIn((120, y, z), w)
            if z > 2 and (120, y, z - 1) in w:
                z -= 1
            else:
                y += 1
                self.assertLessEqual(y, 220)
        self.assertIn((120, y, z), w)
        parts = list(self.project.parts())
        self.assertEqual(sum(len(p.beds) for p in parts if p.name in ("sail-market", "needle-walk")), 7)
        self.assertEqual(sum(label == "mezzanine" for p in parts for label, _ in p.destinations), 18)
        self.assertIn(("headwaters", (141, 220, 5)), [m for p in parts for m in p.destinations])

    def test_long_ascent_walkable_after_each_section(self):
        survey = Survey(self.project)
        for part, file in zip(self.project.parts(), sorted(self.paths.designs.glob("*.txt")), strict=True):
            if part.name == "long-ascent":
                break
            survey.steps.update(part.steps)
            for body in read(file):
                survey.consume(body, part.name)
        else:
            self.fail("Missing long ascent")
        # Only the streets and buildings already delivered may provide access.
        for body, landing in zip(read(file), (30, 50, 70, 90), strict=True):
            blocks, _ = survey.consume(body, part.name)
            survey.steps.update({p: part.steps[p] for p in blocks if p in part.steps})
            self.assertEqual(
                {p for p in part.steps if p in survey.world},
                {p for p in part.steps if p[1] <= landing},
            )
            survey.walk()

    def test_checkpoint_sequence(self):
        # Compare every station with the translated module exercised in BuildDesignGameTest.
        self.assertEqual(len(self.controls), 9)
        for n, (x, y, z) in enumerate(((120, 1, 213), (92, 131, 40), (207, 171, 40))):
            (frame, _), (inputs, holes), (door, _) = self.controls[n * 3 : n * 3 + 3]
            self.assertEqual(len(frame), 34)
            lamp, lever = (x + 3, y + 1, z), (x + 3, y + 1, z + 1)
            self.assertEqual(frame[lamp], "redstone_lamp")
            self.assertEqual(set(adjacent(lever)).intersection(self.world), {lamp})
            self.assertEqual(holes, {(x, y, z), (x, y + 1, z)})
            self.assertEqual(door, {(x, y, z): "iron_door[facing=north]"})
            self.assertEqual(inputs, {
                (x, y, z - 1): "stone_pressure_plate",
                (x, y, z + 1): "stone_pressure_plate",
                lever: "lever[facing=south]",
            })
            for dz in (-1, 0, 1):
                floor = self.world[x, y - 1, z + dz]
                self.assertIn(floor, {"spruce_planks", "bamboo_planks", "deepslate_tiles", "gold_block"})

    def test_dry_watercourse(self):
        w = self.world
        manual = self.manifest["manual"]
        self.assertEqual([e["at"] for e in manual], [
            *(f"144..152,1,{z}" for z in range(219, 74, -6)), "144..152,220,3"
        ])
        # Each row has a solid bed, an unobstructed drop and two solid banks.
        survey = Survey(self.project)
        survey.world = w.copy()
        top = 220
        for z in range(3, 220):
            bed = next(h for h in range(top, -1, -1) if (148, h, z) in w)
            for x in range(144, 153):
                self.assertIn((x, bed, z), w)
                for y in range(bed + 1, top + 1):
                    self.assertNotIn((x, y, z), w)
                    survey.world[x, y, z] = "water"
            for x in (143, 153):
                for y in range(bed + 1, top + 1):
                    self.assertIn((x, y, z), w)
            top = bed + 1
        self.assertTrue(all((x, 1, 220) in w for x in range(143, 154)))
        # Require the same destinations and stairs with the entire stream impassable.
        for part in self.project.parts():
            survey.record(part)
        survey.walk()

    def test_unseated_plate(self):
        survey = Survey(self.project)
        survey.consume("stone at=0,0..1,1\nstone_pressure_plate at=1,1,1", "gate")
        with self.assertRaisesRegex(ValueError, "support"):
            survey.inspect()
